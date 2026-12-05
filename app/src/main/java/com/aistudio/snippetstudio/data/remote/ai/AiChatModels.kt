package com.aistudio.snippetstudio.data.remote.ai

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * =========================================================================================
 * 架构分层：远程网络数据传输对象层 (Remote DTO Layer)
 * 模块定位：OpenAI 兼容协议（DeepSeek / OpenAI）对话与 SSE 流式响应数据模型
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 行业标准协议对齐 (OpenAI Chat Completions API)：
 *    - 当前大模型服务商（包括 DeepSeek、OpenAI、Kimi、Moonshot、通义千问等）全面对齐
 *      `/v1/chat/completions` REST 规范；
 *    - 请求支持 `stream: true` 开启 Server-Sent Events (SSE) 长连接，实现逐字打字机流式输出；
 *    - 单个请求体通过 [ChatCompletionRequest] 发送，流式切片通过 [ChatCompletionChunk] 接收。
 * 2. 编译期零反射代码生成 (@JsonClass)：
 *    - 标注 `@JsonClass(generateAdapter = true)`，由 KSP 编译器生成高速 `JsonAdapter`，
 *      在 120Hz 高刷新率的流式解析循环中杜绝反射开销与 GC 停顿。
 * =========================================================================================
 */

/**
 * 对话消息元组
 *
 * @property role 角色标识：`system`（系统预设提示）、`user`（用户输入）、`assistant`（AI 回复）
 * @property content 消息文本内容
 */
@JsonClass(generateAdapter = true)
data class ChatMessage(
    val role: String,
    val content: String
)

/**
 * 对话补全请求体 (/v1/chat/completions)
 *
 * @property model 模型名称标识（如 "deepseek-chat"、"gpt-4o-mini"）
 * @property messages 上下文对话消息历史
 * @property stream 是否开启 SSE 流式数据传输
 * @property temperature 采样发散度 (0.0 ~ 1.0)
 * @property maxTokens 最大允许生成的 Token 数量
 */
@JsonClass(generateAdapter = true)
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessage>,
    val stream: Boolean = true,
    val temperature: Float = 0.3f,
    @param:Json(name = "max_tokens")
    val maxTokens: Int? = null
)

/**
 * SSE 流式数据传输分块实体 (Server-Sent Event Chunk)
 *
 * @property id 本次流式传输的唯一请求标识 ID
 * @property choices 生成选项分支列表（通常包含当前增量 Delta 片段）
 */
@JsonClass(generateAdapter = true)
data class ChatCompletionChunk(
    val id: String? = null,
    val choices: List<ChatChunkChoice>? = null
)

/**
 * 流式切片分支
 *
 * @property index 分支序号
 * @property delta 增量变化内容
 * @property finishReason 生成终止原因（`stop` 表示正常完结，`length` 表示达到长度上限）
 */
@JsonClass(generateAdapter = true)
data class ChatChunkChoice(
    val index: Int? = null,
    val delta: ChatChunkDelta? = null,
    @param:Json(name = "finish_reason")
    val finishReason: String? = null
)

/**
 * 流式增量内容负载
 *
 * @property role 角色（通常仅在第一个 Chunk 出现）
 * @property content 增量文本字符串片段
 */
@JsonClass(generateAdapter = true)
data class ChatChunkDelta(
    val role: String? = null,
    val content: String? = null
)

/**
 * 非流式单次完整响应实体（主要用于连通性探测验证）
 *
 * @property id 唯一响应 ID
 * @property choices 生成结果列表
 */
@JsonClass(generateAdapter = true)
data class ChatCompletionResponse(
    val id: String? = null,
    val choices: List<ChatChoice>? = null
)

/**
 * 非流式单次结果分支
 *
 * @property message 最终生成的完整消息实体
 * @property finishReason 结束原因
 */
@JsonClass(generateAdapter = true)
data class ChatChoice(
    val message: ChatMessage? = null,
    @param:Json(name = "finish_reason")
    val finishReason: String? = null
)

/**
 * 服务端异常错误包装实体
 *
 * @property error 详细错误载荷
 */
@JsonClass(generateAdapter = true)
data class AiApiErrorResponse(
    val error: AiApiErrorDetail? = null
)

/**
 * 服务端异常明细
 *
 * @property message 错误说明描述（如 API Key 无效、超出余额等）
 * @property type 错误分类
 * @property code 错误状态码
 */
@JsonClass(generateAdapter = true)
data class AiApiErrorDetail(
    val message: String? = null,
    val type: String? = null,
    val code: String? = null
)
