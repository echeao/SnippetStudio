package com.aistudio.snippetstudio.data.remote.ai

import com.aistudio.snippetstudio.data.model.AiConfig
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

/**
 * =========================================================================================
 * 架构分层：远程网络通信层 (Remote Network Layer)
 * 模块定位：零额外臃肿依赖的轻量级大模型 SSE (Server-Sent Events) 流式请求客户端
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 严格遵循《依赖克制原则》：
 *    - 严禁盲目引入第三方大型 AI 客户端包装库；
 *    - 直接复用项目中现有的 [OkHttpClient] 与 Moshi，自研基于标准 SSE 协议与 Kotlin [Flow]
 *      的长连接字符流传输引擎，保持 APK 体积完全零膨胀。
 * 2. 协程感知的资源自动释放 (Cooperative Cancellation)：
 *    - 在读取 SSE 字符流的 `while` 循环中，严格检测 `currentCoroutineContext().isActive`；
 *    - 一旦用户点击「停止生成」或退出浮岛弹窗，外部协程取消，通过 `use` 块透明关闭底层网络输入流，
 *      立即终止网络传输与电量消耗，让 Xiaomi 17 屏幕及时降频至 1Hz 节能。
 * 3. 稳健的增量分包解析：
 *    - 兼容以 `data: ` 或 `data:` 开头的标准及非标准 SSE 推送格式；
 *    - 捕获 `[DONE]` 终止符标志并优雅退出。
 * =========================================================================================
 */
class AiStreamClient(
    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build(),
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
) {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val requestAdapter = moshi.adapter(ChatCompletionRequest::class.java)
    private val chunkAdapter = moshi.adapter(ChatCompletionChunk::class.java)
    private val errorAdapter = moshi.adapter(AiApiErrorResponse::class.java)
    private val responseAdapter = moshi.adapter(ChatCompletionResponse::class.java)

    /**
     * 发起 SSE 流式对话请求，向外发射实时增量文本片段
     *
     * @param config 包含 Base URL、API Key 与模型标识的配置
     * @param messages 上下文历史消息列表
     * @param temperature 采样发散度
     * @return 连续发射增量文本的冷流 [Flow]
     */
    fun streamChat(
        config: AiConfig,
        messages: List<ChatMessage>,
        temperature: Float = config.temperature
    ): Flow<String> = flow {
        if (!config.isReady) {
            throw IllegalArgumentException("AI 伴写服务未配置或未填写 API Key，请先前往「设置」页面完成配置。")
        }

        val url = buildEndpointUrl(config.effectiveBaseUrl)
        val requestBodyData = ChatCompletionRequest(
            model = config.modelName.trim(),
            messages = messages,
            stream = true,
            temperature = temperature,
            maxTokens = config.maxTokens
        )
        val jsonString = requestAdapter.toJson(requestBodyData)

        val request = Request.Builder()
            .url(url)
            .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
            .addHeader("Accept", "text/event-stream")
            .addHeader("Content-Type", "application/json")
            .post(jsonString.toRequestBody(jsonMediaType))
            .build()

        val call = okHttpClient.newCall(request)

        // 注册取消监听：一旦协程被取消，立即切断底层 OkHttp 调用
        currentCoroutineContext()[kotlinx.coroutines.Job]?.invokeOnCompletion {
            if (!call.isCanceled()) {
                call.cancel()
            }
        }

        call.execute().use { response ->
            if (!response.isSuccessful) {
                val errorBody = response.body?.string()
                val parsedError = try {
                    if (!errorBody.isNullOrBlank()) errorAdapter.fromJson(errorBody)?.error?.message else null
                } catch (_: Exception) {
                    null
                }
                val errorMessage = parsedError ?: errorBody ?: "HTTP 状态码: ${response.code}"
                throw IllegalStateException("AI 服务端返回错误 (${response.code}): $errorMessage")
            }

            val body = response.body ?: throw IllegalStateException("AI 服务端响应体为空")
            val inputStream = body.byteStream()
            val reader = BufferedReader(InputStreamReader(inputStream, StandardCharsets.UTF_8))

            var line: String? = null
            while (currentCoroutineContext().isActive && reader.readLine().also { line = it } != null) {
                val currentLine = line?.trim() ?: continue
                if (currentLine.isEmpty() || currentLine.startsWith(":")) {
                    // SSE 心跳或注释行，跳过
                    continue
                }

                if (currentLine.startsWith("data:")) {
                    val dataContent = currentLine.removePrefix("data:").trim()
                    if (dataContent == "[DONE]") {
                        // 服务端推送结束标志
                        break
                    }

                    try {
                        val chunk = chunkAdapter.fromJson(dataContent)
                        val deltaText = chunk?.choices?.firstOrNull()?.delta?.content
                        if (!deltaText.isNullOrEmpty()) {
                            emit(deltaText)
                        }
                    } catch (_: Exception) {
                        // 局部 JSON 片段解析容错，跳过破损数据帧，保证流式连续性
                    }
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * 针对指定配置进行轻量级连通性探测（握手测试）
     * 发送极简单次请求以验证 API Key 与 Base URL 的有效性
     *
     * @param config 待测试配置实体
     * @return 成功返回模型应答文本，失败返回包含中文说明的 Result
     */
    suspend fun testConnection(config: AiConfig): Result<String> = withContext(Dispatchers.IO) {
        if (config.apiKey.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("请先填写有效的 API Key 后再进行连接测试。"))
        }

        try {
            val url = buildEndpointUrl(config.effectiveBaseUrl)
            val testRequest = ChatCompletionRequest(
                model = config.modelName.trim(),
                messages = listOf(
                    ChatMessage(role = "user", content = "Hi, reply 'OK' if you can read this.")
                ),
                stream = false,
                temperature = 0.1f,
                maxTokens = 10
            )

            val request = Request.Builder()
                .url(url)
                .addHeader("Authorization", "Bearer ${config.apiKey.trim()}")
                .addHeader("Content-Type", "application/json")
                .post(requestAdapter.toJson(testRequest).toRequestBody(jsonMediaType))
                .build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val rawBody = response.body?.string()
                    val parsedError = try {
                        if (!rawBody.isNullOrBlank()) errorAdapter.fromJson(rawBody)?.error?.message else null
                    } catch (_: Exception) {
                        null
                    }
                    val msg = parsedError ?: rawBody ?: "HTTP 状态码: ${response.code}"
                    return@withContext Result.failure(IllegalStateException("连接失败 (${response.code}): $msg"))
                }

                val body = response.body?.string() ?: ""
                val res = responseAdapter.fromJson(body)
                val reply = res?.choices?.firstOrNull()?.message?.content?.trim() ?: "握手成功"
                Result.success("连接成功！模型响应: $reply")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 规范化拼接完整的 chat/completions 路由
     */
    private fun buildEndpointUrl(baseUrl: String): String {
        val trimmed = baseUrl.trim()
        val base = if (trimmed.endsWith("/")) trimmed else "$trimmed/"
        return if (base.endsWith("chat/completions/")) {
            base.removeSuffix("/")
        } else if (base.endsWith("chat/completions")) {
            base
        } else {
            "${base}chat/completions"
        }
    }
}
