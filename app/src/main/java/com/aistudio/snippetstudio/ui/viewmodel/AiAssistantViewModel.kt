package com.aistudio.snippetstudio.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aistudio.snippetstudio.data.model.AiActionType
import com.aistudio.snippetstudio.data.model.AiConfig
import com.aistudio.snippetstudio.data.model.AiMessage
import com.aistudio.snippetstudio.data.repository.AiAssistantRepository
import com.aistudio.snippetstudio.data.repository.CodeBlockInfo
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.launch

/**
 * =========================================================================================
 * 架构分层：表现层 ViewModel 与状态中枢 (Presentation ViewModel Layer)
 * 模块定位：AI 伴写交互状态机、多轮对话时间线中枢与流式任务调度器
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 明确的单向数据流与状态机 (MVI/Unidirectional Data Flow)：
 *    - 维护多轮对话序列 [chatMessages]；每次用户发起动作或追问，以追加形式记录时间线；
 *    - 严格遵循 `Idle -> Streaming -> Success / Error` 状态流转契约，兼顾单轮与多轮；
 *    - 当在 UI 中点击「停止」或「重新生成」时，主动取消旧的协程 [Job]，避免多个网络连接并发竞态导致文本错乱。
 * 2. 状态类稳定性与性能保障：
 *    - 所有状态类均标注 `@Immutable`，保障在 120Hz 高刷新率的打字机流式刷新中，
 *      Compose 编译器进行极致的智能跳过（Smart Recomposition）；
 *    - 历史气泡项保持不可变，流式更新仅触发时间线末端气泡的重绘。
 * =========================================================================================
 */

/**
 * AI 流式生成状态机（单轮/即时状态指示）
 */
@Immutable
sealed class AiStreamState {
    /** 待命空闲状态 */
    data object Idle : AiStreamState()

    /**
     * 正在进行流式数据接收
     *
     * @property fullText 累计已收到的完整文本
     * @property latestChunk 最近一次收到的增量文字片段
     */
    data class Streaming(
        val fullText: String,
        val latestChunk: String
    ) : AiStreamState()

    /**
     * 流式生成完毕
     *
     * @property fullText 最终完整的 Markdown 内容
     * @property extractedCodeBlocks 从中提取出的所有围栏代码块信息列表
     */
    data class Success(
        val fullText: String,
        val extractedCodeBlocks: List<CodeBlockInfo>
    ) : AiStreamState()

    /**
     * 错误状态
     *
     * @property message 中文错误描述
     */
    data class Error(
        val message: String
    ) : AiStreamState()
}

/**
 * AI 助手 ViewModel
 */
class AiAssistantViewModel(
    private val repository: AiAssistantRepository
) : ViewModel() {

    // 🌟 多轮对话消息时间线状态流
    private val _chatMessages = MutableStateFlow<List<AiMessage>>(emptyList())
    val chatMessages: StateFlow<List<AiMessage>> = _chatMessages.asStateFlow()

    // 🌟 兼容性单轮流式状态流
    private val _streamState = MutableStateFlow<AiStreamState>(AiStreamState.Idle)
    val streamState: StateFlow<AiStreamState> = _streamState.asStateFlow()

    val aiConfigFlow: StateFlow<AiConfig> = repository.aiConfigFlow

    private var activeJob: Job? = null
    private val textBuffer = StringBuilder()

    /**
     * 流式生成开始时间戳（毫秒），用于 UI 层计算生成耗时
     * 作为独立字段暴露，避免每个 Streaming 状态实例都携带不变的时间戳
     */
    var streamStartTime: Long = 0L
        private set

    /**
     * 触发特定 AI 动作（解释、重构、排错、注释、生成测试或自定义提问）
     */
    fun executeAction(
        action: AiActionType,
        code: String,
        language: String,
        extraPrompt: String = ""
    ) {
        val userPrompt = if (extraPrompt.isNotBlank()) {
            extraPrompt.trim()
        } else {
            action.title
        }
        sendMessage(
            userText = userPrompt,
            code = code,
            language = language,
            action = action
        )
    }

    /**
     * 发送多轮对话消息（支持首轮动作与后续连续自由追问）
     *
     * @param userText 用户输入的追问文本或动作指令
     * @param code 当前上下文代码（选区或全文）
     * @param language 代码所属编程语言
     * @param action 若是由快捷胶囊触发则携带具体动作类型
     */
    fun sendMessage(
        userText: String,
        code: String,
        language: String,
        action: AiActionType? = null
    ) {
        if (userText.isBlank()) return

        // 先中断上一个正在执行的任务
        stopStreaming()

        textBuffer.clear()
        streamStartTime = System.currentTimeMillis()

        // 构造用户消息实体
        val userMsg = AiMessage.User(
            text = userText,
            action = action,
            codeSnippet = if (_chatMessages.value.isEmpty()) code else null
        )

        // 构造 AI 助手初始占位流式消息实体
        val assistantMsg = AiMessage.Assistant(
            content = "",
            isStreaming = true
        )

        // 追加至会话时间线
        val updatedList = _chatMessages.value.toMutableList().apply {
            add(userMsg)
            add(assistantMsg)
        }
        _chatMessages.value = updatedList

        activeJob = viewModelScope.launch {
            var lastUiUpdateTime = 0L
            repository.streamConversation(
                history = updatedList.dropLast(1), // 排除刚创建的空白 Assistant 占位项
                code = code,
                language = language
            )
                .onStart {
                    _streamState.value = AiStreamState.Streaming(fullText = "", latestChunk = "")
                }
                .catch { throwable ->
                    val errorMsg = throwable.localizedMessage ?: "AI 响应异常，请检查网络或配置"
                    _streamState.value = AiStreamState.Error(message = errorMsg)
                    updateLastAssistantMessage { current ->
                        current.copy(
                            isStreaming = false,
                            errorMessage = errorMsg
                        )
                    }
                }
                .onCompletion { cause ->
                    if (cause == null) {
                        val full = textBuffer.toString()
                        val blocks = repository.extractAllCodeBlocks(full)
                        val elapsedSeconds = (System.currentTimeMillis() - streamStartTime) / 1000
                        _streamState.value = AiStreamState.Success(
                            fullText = full,
                            extractedCodeBlocks = blocks
                        )
                        updateLastAssistantMessage { current ->
                            current.copy(
                                content = full,
                                isStreaming = false,
                                extractedCodeBlocks = blocks,
                                durationSeconds = elapsedSeconds
                            )
                        }
                    }
                }
                .collect { chunk ->
                    textBuffer.append(chunk)
                    val now = System.currentTimeMillis()
                    // 🌟 Xiaomi 17 性能调校：以 40ms 帧率节奏向 UI 管道推流（25 FPS 视力级打字流畅感），
                    // 彻底消灭密集字符脉冲爆发引发的过度重组与高频全量列表深拷贝 GC 压力
                    if (now - lastUiUpdateTime >= 40L) {
                        lastUiUpdateTime = now
                        val currentFull = textBuffer.toString()
                        _streamState.value = AiStreamState.Streaming(
                            fullText = currentFull,
                            latestChunk = chunk
                        )
                        updateLastAssistantMessage { current ->
                            current.copy(
                                content = currentFull,
                                isStreaming = true
                            )
                        }
                    }
                }
        }
    }

    /**
     * 辅助函数：原子性局部更新时间线中最后一个 AI 消息
     */
    private inline fun updateLastAssistantMessage(transform: (AiMessage.Assistant) -> AiMessage.Assistant) {
        val currentList = _chatMessages.value
        if (currentList.isNotEmpty() && currentList.last() is AiMessage.Assistant) {
            val lastItem = currentList.last() as AiMessage.Assistant
            val modifiedList = currentList.toMutableList()
            modifiedList[modifiedList.lastIndex] = transform(lastItem)
            _chatMessages.value = modifiedList
        }
    }

    /**
     * 主动停止当前流式生成任务
     */
    fun stopStreaming() {
        if (activeJob?.isActive == true) {
            activeJob?.cancel()
            val partial = textBuffer.toString()
            if (partial.isNotBlank()) {
                val blocks = repository.extractAllCodeBlocks(partial)
                val elapsedSeconds = (System.currentTimeMillis() - streamStartTime) / 1000
                _streamState.value = AiStreamState.Success(
                    fullText = partial,
                    extractedCodeBlocks = blocks
                )
                updateLastAssistantMessage { current ->
                    current.copy(
                        content = partial,
                        isStreaming = false,
                        extractedCodeBlocks = blocks,
                        durationSeconds = elapsedSeconds
                    )
                }
            } else {
                _streamState.value = AiStreamState.Idle
                // 🌟 若在首字到达前被主动取消，将末尾占位项更新为明确的已停止提示，杜绝残留孤儿 User 提问气泡
                updateLastAssistantMessage { current ->
                    current.copy(
                        content = "*(已停止生成)*",
                        isStreaming = false,
                        durationSeconds = (System.currentTimeMillis() - streamStartTime) / 1000
                    )
                }
            }
        }
        activeJob = null
    }

    /**
     * 原地重试或重新生成最后一条回复 (Retry / Regenerate)
     *
     * 【容灾与交互闭环】：
     * 当遇到偶发网络断连、API 异常或用户对最后一次回答不满意时，一键自动提取最后一次提问的指令、
     * 选区上下文与 Prompt，原地丢弃出错回答并重新向 AI 大模型发起对话，提升移动端弱网操作弹性。
     *
     * @param fallbackCode 若首轮历史中未持久化代码切片，则采用传入的当前编辑器代码保底
     * @param language 代码所属编程语言
     * @return 若成功找到可重试的消息并触发则返回 true，历史为空或无对应提问则返回 false
     */
    fun retryLastMessage(
        fallbackCode: String = "",
        language: String = ""
    ): Boolean {
        stopStreaming()

        val currentList = _chatMessages.value
        if (currentList.isEmpty()) return false

        // 寻找时间线中最后一个用户提问气泡
        val lastUserIndex = currentList.indexOfLast { it is AiMessage.User }
        if (lastUserIndex < 0) return false

        val lastUserMsg = currentList[lastUserIndex] as AiMessage.User
        val targetCode = lastUserMsg.codeSnippet ?: fallbackCode
        val userPrompt = lastUserMsg.text
        val action = lastUserMsg.action

        // 将时间线截断至该提问项之前（丢弃这轮未完成/出错的对话项），重新发起请求
        _chatMessages.value = currentList.subList(0, lastUserIndex)

        sendMessage(
            userText = userPrompt,
            code = targetCode,
            language = language,
            action = action
        )
        return true
    }

    /**
     * 重置并清空整个多轮会话历史
     */
    fun clearConversation() {
        stopStreaming()
        textBuffer.clear()
        _chatMessages.value = emptyList()
        _streamState.value = AiStreamState.Idle
    }

    /**
     * 重置状态机回退至待命空闲态（向后兼容方法）
     */
    fun reset() {
        clearConversation()
    }

    /**
     * 连通性测试
     */
    fun testConnection(onResult: (isSuccess: Boolean, message: String) -> Unit) {
        viewModelScope.launch {
            val result = repository.testConnection()
            result.fold(
                onSuccess = { onResult(true, it) },
                onFailure = { onResult(false, it.localizedMessage ?: "握手失败") }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopStreaming()
    }
}
