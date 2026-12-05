package com.aistudio.snippetstudio.data.repository

import com.aistudio.snippetstudio.data.local.AiPreferences
import com.aistudio.snippetstudio.data.model.AiActionType
import com.aistudio.snippetstudio.data.model.AiConfig
import com.aistudio.snippetstudio.data.model.AiMessage
import com.aistudio.snippetstudio.data.remote.ai.AiStreamClient
import com.aistudio.snippetstudio.data.remote.ai.ChatMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

/**
 * =========================================================================================
 * 架构分层：业务仓库层 (Repository Layer)
 * 模块定位：AI 智能伴写中枢仓库与提示词 (Prompt) 模板工程引擎
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 提示词工程 (Prompt Engineering) 最佳实践：
 *    - 移动端视口紧凑，系统级指令明确要求模型杜绝无谓的礼貌套话（如“好的，下面是为您修改的代码...”），
 *      直接切入技术本质，代码块强制规范标明编程语言（如 ```kotlin ... ```）；
 *    - 严格根据 [AiActionType] 动态组装针对性系统角色引导与用户上下文。
 * 2. 差异提取辅助算法：
 *    - 内置正则分析器，可一键从 AI 生成的流式 Markdown 富文本中精准剔除自然语言解释，
 *      只提取最核心的纯代码块，为全屏编辑器的原地无缝采纳提供结构化支持。
 * =========================================================================================
 */
class AiAssistantRepository(
    private val preferences: AiPreferences,
    private val client: AiStreamClient = AiStreamClient()
) {

    /**
     * 响应式配置状态流
     */
    val aiConfigFlow: StateFlow<AiConfig> = preferences.aiConfigFlow

    /**
     * 获取当前即时配置快照
     */
    val currentConfig: AiConfig
        get() = preferences.aiConfigFlow.value

    /**
     * 发起特定动作的流式 AI 伴写请求
     *
     * @param action 动作类型（解释、重构、排错、注释、自定义指令）
     * @param code 当前上下文代码（选区或全文）
     * @param language 代码所属编程语言
     * @param extraPrompt 用户自拟附加提示词或要求
     * @return 发射流式文本分片的 [Flow]
     */
    fun streamPrompt(
        action: AiActionType,
        code: String,
        language: String,
        extraPrompt: String = ""
    ): Flow<String> {
        val config = currentConfig
        val systemPrompt = buildSystemPrompt(action, language)
        val userPrompt = buildUserPrompt(action, code, language, extraPrompt)

        val messages = listOf(
            ChatMessage(role = "system", content = systemPrompt),
            ChatMessage(role = "user", content = userPrompt)
        )

        return client.streamChat(
            config = config,
            messages = messages,
            temperature = config.temperature
        )
    }

    /**
     * 发起支持多轮历史记忆的连续会话流式请求
     *
     * @param history 已发生的历史消息序列
     * @param code 当前上下文代码（选区或全文）
     * @param language 代码所属编程语言
     * @param maxContextTurns 滑动窗口最大保留消息轮数（默认最近 6 条）
     * @return 发射流式文本分片的 [Flow]
     */
    fun streamConversation(
        history: List<AiMessage>,
        code: String,
        language: String,
        maxContextTurns: Int = 6
    ): Flow<String> {
        val config = currentConfig
        val systemPrompt = buildSystemPromptForConversation(code, language)

        val windowMessages = if (history.size > maxContextTurns) {
            history.takeLast(maxContextTurns)
        } else {
            history
        }

        val requestMessages = mutableListOf<ChatMessage>()
        requestMessages.add(ChatMessage(role = "system", content = systemPrompt))

        windowMessages.forEach { msg ->
            when (msg) {
                is AiMessage.User -> {
                    val promptText = if (msg.action != null && msg.action != AiActionType.CUSTOM_PROMPT) {
                        "【${msg.action.title}】 ${msg.text}"
                    } else {
                        msg.text
                    }
                    if (promptText.isNotBlank()) {
                        requestMessages.add(ChatMessage(role = "user", content = promptText))
                    }
                }
                is AiMessage.Assistant -> {
                    if (msg.content.isNotBlank() && msg.errorMessage == null) {
                        requestMessages.add(ChatMessage(role = "assistant", content = msg.content))
                    }
                }
            }
        }

        return client.streamChat(
            config = config,
            messages = requestMessages,
            temperature = config.temperature
        )
    }

    /**
     * 构建多轮对话专用的系统指令（融合当前代码上下文与追问约束）
     */
    private fun buildSystemPromptForConversation(code: String, language: String): String {
        return buildString {
            appendLine("你是一名嵌入在移动端代码管理工具（SnippetStudio）中的专业代码助手。")
            appendLine("当前处理的编程语言为: $language。")
            if (code.isNotBlank()) {
                appendLine("【当前正在编辑的参考代码上下文 ($language)】：")
                appendLine("```${language.lowercase()}")
                appendLine(code)
                appendLine("```")
                appendLine()
            }
            appendLine("【输出规则约束】：")
            appendLine("1. 严禁冗长无意义的寒暄，直接给出关键分析、代码或追问答复；")
            appendLine("2. 若提供代码，必须使用标准 Markdown 代码块包裹，并明确声明语言标识（例如 ```${language.lowercase()} ... ```）；")
            appendLine("3. 所有文字解释一律使用规范专业的简体中文；")
            appendLine("4. 在连续追问场景下，请基于前文探讨与用户最新要求给出优化后的代码或针对性解释。")
        }
    }

    /**
     * 执行连接握手测试
     */
    suspend fun testConnection(): Result<String> {
        return client.testConnection(currentConfig)
    }

    /**
     * 构建系统级系统指令
     */
    private fun buildSystemPrompt(action: AiActionType, language: String): String {
        return buildString {
            appendLine("你是一名嵌入在移动端代码管理工具（SnippetStudio）中的专业代码助手。")
            appendLine("当前处理的编程语言为: $language。")
            appendLine("【输出规则约束】：")
            appendLine("1. 严禁冗长无意义的寒暄，直接给出关键分析或重构结果；")
            appendLine("2. 若提供代码，必须使用标准 Markdown 代码块包裹，并明确声明语言标识（例如 ```${language.lowercase()} ... ```）；")
            appendLine("3. 所有文字解释一律使用规范专业的简体中文；")
            appendLine("4. ${action.systemPromptInstruction}")
        }
    }

    /**
     * 构建用户上下文与指令
     */
    private fun buildUserPrompt(
        action: AiActionType,
        code: String,
        language: String,
        extraPrompt: String
    ): String {
        return buildString {
            if (extraPrompt.isNotBlank()) {
                appendLine("【用户特别要求】：")
                appendLine(extraPrompt.trim())
                appendLine()
            }

            if (code.isNotBlank()) {
                appendLine("【参考代码上下文 ($language)】：")
                appendLine("```${language.lowercase()}")
                appendLine(code)
                appendLine("```")
                appendLine()
            }

            when (action) {
                AiActionType.EXPLAIN -> appendLine("请对上述代码进行深度逻辑分析与复杂度评估。")
                AiActionType.REFACTOR -> appendLine("请重构并优化上述代码，输出优化后的完整代码及要点。")
                AiActionType.FIX_BUG -> appendLine("请指出上述代码中的 Bug 或隐患，并输出修正后的代码。")
                AiActionType.ADD_COMMENTS -> appendLine("请为上述代码补充规范详尽的中文注释。")
                AiActionType.GENERATE_UNIT_TEST -> appendLine("请为上述代码生成完整可运行的单元测试用例，覆盖正常路径、边界条件与异常场景。")
                AiActionType.CUSTOM_PROMPT -> {
                    if (extraPrompt.isBlank() && code.isNotBlank()) {
                        appendLine("请对上述代码进行分析。")
                    }
                }
            }
        }
    }

    /**
     * 实例代理方法：从 AI 输出的 Markdown 文本中提取首个代码块（向后兼容）
     */
    fun extractCodeBlock(markdown: String): String? = Companion.extractCodeBlock(markdown)

    /**
     * 实例代理方法：从 AI 输出的 Markdown 文本中提取全部代码块（含语言标签）
     */
    fun extractAllCodeBlocks(markdown: String): List<CodeBlockInfo> = Companion.extractAllCodeBlocks(markdown)

    companion object {
        /** 围栏代码块正则：捕获语言标签（可选）与代码正文 */
        private val CODE_BLOCK_REGEX = Regex("```([a-zA-Z0-9_-]*)\\s*\\n([\\s\\S]*?)```")

        /**
         * 从 AI 输出的 Markdown 文本中自动解析提取首个代码块（向后兼容）
         *
         * @param markdown AI 生成的原始 Markdown 字符串
         * @return 纯净的代码正文，若未找到代码块则返回 null
         */
        fun extractCodeBlock(markdown: String): String? {
            val match = CODE_BLOCK_REGEX.find(markdown)
            return match?.groups?.get(2)?.value?.trimEnd()
        }

        /**
         * 从 AI 输出的 Markdown 文本中提取全部围栏代码块
         * 保留每个代码块的语言标签与纯代码正文，供 UI 层逐块渲染操作按钮
         *
         * @param markdown AI 生成的原始 Markdown 字符串
         * @return 按出现顺序排列的代码块信息列表，空列表表示无围栏代码块
         */
        fun extractAllCodeBlocks(markdown: String): List<CodeBlockInfo> {
            return CODE_BLOCK_REGEX.findAll(markdown).map { match ->
                CodeBlockInfo(
                    language = match.groups[1]?.value?.trim().orEmpty(),
                    code = match.groups[2]?.value?.trimEnd().orEmpty()
                )
            }.toList()
        }
    }
}

/**
 * AI 生成内容中提取的单个代码块信息
 *
 * @property language 代码块声明的编程语言标签（可能为空字符串表示未声明）
 * @property code 纯净的代码正文（不含围栏标记）
 */
data class CodeBlockInfo(
    val language: String,
    val code: String
)
