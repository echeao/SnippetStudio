package com.example.ui.viewmodel

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AiActionType
import com.example.data.model.AiConfig
import com.example.data.repository.AiAssistantRepository
import com.example.data.repository.CodeBlockInfo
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
 * 模块定位：AI 伴写交互状态机与流式任务调度器
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 明确的单向数据流与状态机 (MVI/Unidirectional Data Flow)：
 *    - 严格遵循 `Idle -> Streaming -> Success / Error` 状态流转契约；
 *    - 当在 UI 中点击「停止」或「重新生成」时，主动取消旧的协程 [Job]，避免多个网络连接并发竞态导致文本错乱。
 * 2. 状态类稳定性：
 *    - 所有状态类均标注 `@Immutable`，保障在 120Hz 高刷新率的打字机流式刷新中，
 *      Compose 编译器进行极致的智能跳过（Smart Recomposition）。
 * =========================================================================================
 */

/**
 * AI 流式生成状态机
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
     * 触发特定 AI 动作（解释、重构、排错、注释或自由提问）
     */
    fun executeAction(
        action: AiActionType,
        code: String,
        language: String,
        extraPrompt: String = ""
    ) {
        // 先中断上一个正在执行的任务
        stopStreaming()

        textBuffer.clear()
        streamStartTime = System.currentTimeMillis()

        activeJob = viewModelScope.launch {
            repository.streamPrompt(action, code, language, extraPrompt)
                .onStart {
                    _streamState.value = AiStreamState.Streaming(fullText = "", latestChunk = "")
                }
                .catch { throwable ->
                    _streamState.value = AiStreamState.Error(
                        message = throwable.localizedMessage ?: "AI 响应异常，请检查网络或配置"
                    )
                }
                .onCompletion { cause ->
                    if (cause == null) {
                        val full = textBuffer.toString()
                        val blocks = repository.extractAllCodeBlocks(full)
                        _streamState.value = AiStreamState.Success(
                            fullText = full,
                            extractedCodeBlocks = blocks
                        )
                    }
                }
                .collect { chunk ->
                    textBuffer.append(chunk)
                    _streamState.value = AiStreamState.Streaming(
                        fullText = textBuffer.toString(),
                        latestChunk = chunk
                    )
                }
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
                _streamState.value = AiStreamState.Success(
                    fullText = partial,
                    extractedCodeBlocks = blocks
                )
            } else {
                _streamState.value = AiStreamState.Idle
            }
        }
        activeJob = null
    }

    /**
     * 重置状态机回退至待命空闲态
     */
    fun reset() {
        stopStreaming()
        textBuffer.clear()
        _streamState.value = AiStreamState.Idle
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
