package com.aistudio.snippetstudio.data.model

import androidx.compose.runtime.Immutable
import com.aistudio.snippetstudio.data.repository.CodeBlockInfo
import java.util.UUID

/**
 * =========================================================================================
 * 架构分层：业务模型层 (Domain Model Layer)
 * 模块定位：AI 多轮对话会话时间线消息抽象
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 状态不可变性保证 (@Immutable)：
 *    - 在 Jetpack Compose 120Hz 高刷新率架构下，消息列表必须具备强不可变性；
 *    - 标注 `@Immutable` 使得 [androidx.compose.foundation.lazy.LazyColumn] 能进行极致的
 *      跳过重组（Smart Recomposition），避免上屏历史气泡在流式接收时频繁重绘。
 * 2. 角色区分：
 *    - [AiMessage.User]：代表用户发送的快捷指令胶囊或自定义追问内容；
 *    - [AiMessage.Assistant]：代表大模型助手生成的流式/最终富文本回复与代码块集合。
 * =========================================================================================
 */
@Immutable
sealed class AiMessage {
    /** 消息全局唯一随机 UUID 标识符，供 LazyColumn key 使用 */
    abstract val id: String

    /** 消息生成毫秒时间戳 */
    abstract val timestamp: Long

    /**
     * 用户提问或动作指令消息实体
     *
     * @property id 唯一消息标识
     * @property timestamp 发送时间戳
     * @property text 提问文本或动作标题
     * @property action 触发的快捷胶囊动作类型（若是点击胶囊触发）
     * @property codeSnippet 本轮对话附带的上下文代码切片（若是第一轮或附带代码）
     */
    data class User(
        override val id: String = UUID.randomUUID().toString(),
        override val timestamp: Long = System.currentTimeMillis(),
        val text: String,
        val action: AiActionType? = null,
        val codeSnippet: String? = null
    ) : AiMessage()

    /**
     * AI 伴写助手回复消息实体
     *
     * @property id 唯一消息标识
     * @property timestamp 开始生成时间戳
     * @property content 回复的 Markdown 富文本（流式接收中为当前累计文本，完成后为最终全量文本）
     * @property isStreaming 是否正处于打字机流式接收中
     * @property extractedCodeBlocks 从 Markdown 中提取的围栏代码块结构化列表
     * @property errorMessage 异常错误提示（若网络断开或鉴权失败）
     * @property durationSeconds 本次生成总耗时（秒）
     */
    data class Assistant(
        override val id: String = UUID.randomUUID().toString(),
        override val timestamp: Long = System.currentTimeMillis(),
        val content: String,
        val isStreaming: Boolean = false,
        val extractedCodeBlocks: List<CodeBlockInfo> = emptyList(),
        val errorMessage: String? = null,
        val durationSeconds: Long? = null
    ) : AiMessage()
}
