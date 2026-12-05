package com.aistudio.snippetstudio.data.model

import io.github.rosemoe.sora.widget.CodeEditor

/**
 * 代码编辑区与查看区空格渲染显示模式枚举 (CodeWhitespaceMode)
 * 对标桌面级专业 IDE（VS Code 的 editor.renderWhitespace 配置），
 * 借助 Sora Editor 原生高性能位掩码机制精确控制不可见空白字符的绘制。
 *
 * @property id 唯一持久化序列化标识
 * @property displayName 人机界面展示名称
 * @property subtitle 模式特性与设计意图详解
 * @property vsCodeKey 对标的 VS Code 配置项属性值
 */
enum class CodeWhitespaceMode(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val vsCodeKey: String
) {
    /**
     * 关闭不可见空白字符渲染
     * 保持最纯净的代码视界，不渲染任何空格圆点或换行符
     */
    NONE(
        id = "NONE",
        displayName = "关闭 (默认)",
        subtitle = "不渲染任何空格圆点，保持代码视图纯净整洁",
        vsCodeKey = "none"
    ),

    /**
     * 边界与缩进模式 (VS Code boundary) - 移动端强烈推荐
     * 仅高亮缩进引导空格与行末多余空格，不打扰单词间的单空格阅读
     */
    BOUNDARY(
        id = "BOUNDARY",
        displayName = "边界与缩进 (推荐)",
        subtitle = "仅显示行首缩进与行末空格，不干扰单词间的单空格阅读",
        vsCodeKey = "boundary"
    ),

    /**
     * 仅选区模式 (VS Code selection)
     * 仅在光标选中选中文本区块时动态呈现空格
     */
    SELECTION(
        id = "SELECTION",
        displayName = "仅选中区域",
        subtitle = "仅在光标划选代码文本时动态显示空白指示符",
        vsCodeKey = "selection"
    ),

    /**
     * 仅行末多余空格模式 (VS Code trailing)
     * 针对性排查代码末尾冗余脏空格，辅助代码规范治理
     */
    TRAILING(
        id = "TRAILING",
        displayName = "仅行末多余空格",
        subtitle = "仅高亮行末未清理的冗余空格，排查代码格式规范",
        vsCodeKey = "trailing"
    ),

    /**
     * 全部显示模式 (VS Code all)
     * 全景渲染每一个空格（居中小圆点）与制表符（小箭头），排版一览无余
     */
    ALL(
        id = "ALL",
        displayName = "全部显示",
        subtitle = "完整呈现所有空格、缩进与制表符，对齐结构一览无余",
        vsCodeKey = "all"
    );

    /**
     * 将业务领域空格模式映射为底层 Sora Editor 的整型位掩码 (Painting Flags)
     *
     * @return 对应的位掩码 Int 整数
     */
    fun toPaintingFlags(): Int {
        return when (this) {
            NONE -> 0
            BOUNDARY -> {
                // 行首缩进 + 行尾多余空格 + 空行连续空格 (注意：FLAG_DRAW_WHITESPACE_FOR_EMPTY_LINE 依赖 LEADING 共同生效)
                CodeEditor.FLAG_DRAW_WHITESPACE_LEADING or
                    CodeEditor.FLAG_DRAW_WHITESPACE_TRAILING or
                    CodeEditor.FLAG_DRAW_WHITESPACE_FOR_EMPTY_LINE
            }
            SELECTION -> {
                // 仅选区可见
                CodeEditor.FLAG_DRAW_WHITESPACE_IN_SELECTION
            }
            TRAILING -> {
                // 仅行尾多余空格
                CodeEditor.FLAG_DRAW_WHITESPACE_TRAILING
            }
            ALL -> {
                // 全部空格：行首缩进 + 词间空格 + 行尾空格 + 空行空格
                CodeEditor.FLAG_DRAW_WHITESPACE_LEADING or
                    CodeEditor.FLAG_DRAW_WHITESPACE_INNER or
                    CodeEditor.FLAG_DRAW_WHITESPACE_TRAILING or
                    CodeEditor.FLAG_DRAW_WHITESPACE_FOR_EMPTY_LINE
            }
        }
    }

    /**
     * 快捷单键循环切换下一个常用模式：
     * 常用体验路径：关闭 (NONE) -> 边界缩进 (BOUNDARY) -> 全部显示 (ALL) -> 关闭 (NONE)
     */
    fun cycleNext(): CodeWhitespaceMode {
        return when (this) {
            NONE -> BOUNDARY
            BOUNDARY -> ALL
            ALL -> NONE
            SELECTION -> ALL
            TRAILING -> ALL
        }
    }

    companion object {
        /**
         * 容错安全反序列化：避免异常值或历史脏数据导致 Crash
         *
         * @param id 模式字符串标识
         * @return 对应的枚举实例，解析失败时优雅降级为 NONE
         */
        fun fromId(id: String?): CodeWhitespaceMode {
            if (id.isNullOrBlank()) return NONE
            return entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: NONE
        }
    }
}
