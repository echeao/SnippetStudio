package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.model.AiActionType
import com.aistudio.snippetstudio.data.model.AiConfig
import com.aistudio.snippetstudio.data.model.AiProvider
import com.aistudio.snippetstudio.data.remote.ai.ChatCompletionChunk
import com.aistudio.snippetstudio.data.remote.ai.ChatCompletionRequest
import com.aistudio.snippetstudio.data.remote.ai.ChatMessage
import com.aistudio.snippetstudio.data.repository.AiAssistantRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * =========================================================================================
 * 架构分层：单元测试层 (Unit Test Layer)
 * 模块定位：AI 智能伴写中枢与数据协议单元测试
 * =========================================================================================
 */
class AiAssistantUnitTest {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun testAiConfig_effectiveBaseUrl() {
        val deepseekConfig = AiConfig(
            provider = AiProvider.DEEPSEEK,
            apiKey = "sk-test"
        )
        assertEquals("https://api.deepseek.com/v1/", deepseekConfig.effectiveBaseUrl)
        assertTrue(deepseekConfig.isReady)

        val customConfig = AiConfig(
            provider = AiProvider.CUSTOM,
            customBaseUrl = "http://192.168.1.100:11434/v1",
            apiKey = "ollama"
        )
        assertEquals("http://192.168.1.100:11434/v1/", customConfig.effectiveBaseUrl)

        val emptyKeyConfig = AiConfig(apiKey = "")
        assertFalse(emptyKeyConfig.isReady)
    }

    @Test
    fun testChatCompletionRequest_jsonSerialization() {
        val adapter = moshi.adapter(ChatCompletionRequest::class.java)
        val request = ChatCompletionRequest(
            model = "deepseek-chat",
            messages = listOf(
                ChatMessage(role = "system", content = "You are a Kotlin expert."),
                ChatMessage(role = "user", content = "Explain Flow.")
            ),
            stream = true,
            temperature = 0.2f,
            maxTokens = 2048
        )

        val json = adapter.toJson(request)
        assertTrue(json.contains("\"model\":\"deepseek-chat\""))
        assertTrue(json.contains("\"stream\":true"))
        assertTrue(json.contains("\"max_tokens\":2048"))
    }

    @Test
    fun testChatCompletionChunk_jsonDeserialization() {
        val adapter = moshi.adapter(ChatCompletionChunk::class.java)
        val sampleChunkJson = """
            {
              "id": "chatcmpl-12345",
              "choices": [
                {
                  "index": 0,
                  "delta": {
                    "content": " fun main() {"
                  },
                  "finish_reason": null
                }
              ]
            }
        """.trimIndent()

        val chunk = adapter.fromJson(sampleChunkJson)
        assertNotNull(chunk)
        assertEquals("chatcmpl-12345", chunk?.id)
        val deltaContent = chunk?.choices?.firstOrNull()?.delta?.content
        assertEquals(" fun main() {", deltaContent)
    }

    @Test
    fun testExtractCodeBlock_fromMarkdown() {

        val markdownText = """
            这是一段分析解释：
            下面是优化后的 Kotlin 代码：
            ```kotlin
            fun fibonacci(n: Int): Int {
                return if (n <= 1) n else fibonacci(n - 1) + fibonacci(n - 2)
            }
            ```
            优化要点说明：
            1. 修复了边界条件
        """.trimIndent()

        val extracted = AiAssistantRepository.extractCodeBlock(markdownText)
        assertNotNull(extracted)
        assertTrue(extracted!!.contains("fun fibonacci(n: Int): Int"))
        assertFalse(extracted.contains("这是一段分析解释"))

        val noCodeMarkdown = "这里没有任何代码块。"
        assertNull(AiAssistantRepository.extractCodeBlock(noCodeMarkdown))
    }

    @Test
    fun testAiActionType_instructions() {
        for (action in AiActionType.entries) {
            assertTrue(action.title.isNotBlank())
            assertTrue(action.description.isNotBlank())
            assertTrue(action.systemPromptInstruction.isNotBlank())
        }
    }
}
