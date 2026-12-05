package com.aistudio.snippetstudio.ui.markdown

/**
 * =========================================================================================
 * 架构分层：富文本与 Markdown 交互层 (Markdown Interaction Layer)
 * 模块定位：GFM 交互式任务列表行定位与状态修改辅助器 (Interactive Task List Helper)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. WebView 混合交互与双向状态同步 (WebView JSBridge)：
 *    - 用户在 Markdown 预览视窗中点击待办复选框 `<input type="checkbox">` 时，
 *      通过自定义 `@JavascriptInterface` 原生桥接将触发事件与物理行号派发给 Android 原生层；
 *    - 如果直接对整篇 Markdown 进行正则匹配替换，若存在多条内容相同的待办项（例如多个 "- [ ] 待定"），
 *      会造成全局误翻转！
 *    - 解决方案：基于行索引 [targetLineIndex] 精确原地修改目标行字符串，并保持源文件的换行符（CRLF/LF），
 *      实现零破坏性的文档原子就地更新。
 * =========================================================================================
 */
object MarkdownTaskHelper {

    // 任务列表匹配正则：捕获组 1 为前缀（包含缩进与标记符 -/*/+ 及空格），捕获组 2 为状态（空格/x/X），捕获组 3 为后续正文
    private val TASK_LINE_REGEX = Regex("""^(\s*[-*+]\s+)\[([ xX])\](\s*.*)$""")

    /**
     * 将指定行号处的任务列表复选框状态切换为选中 (x) 或未选中 ( )
     *
     * @param content 原始 Markdown 完整文本
     * @param targetLineIndex 目标任务在文本中的行索引（从 0 开始）
     * @param isChecked 期望的勾选状态（true 为勾选 [x]，false 为取消勾选 [ ]）
     * @return 切换状态后的完整 Markdown 文本。若行号越界或该行非任务列表，则安全返回原文本
     */
    fun toggleTaskAtLine(content: String, targetLineIndex: Int, isChecked: Boolean): String {
        if (content.isEmpty() || targetLineIndex < 0) return content

        // 识别文本原有的换行风格
        val isCrlf = content.contains("\r\n")
        val delimiter = if (isCrlf) "\r\n" else "\n"
        val lines = content.split(delimiter).toMutableList()

        if (targetLineIndex >= lines.size) return content

        val targetLine = lines[targetLineIndex]
        val match = TASK_LINE_REGEX.matchEntire(targetLine)

        if (match != null) {
            val prefix = match.groupValues[1]
            val rest = match.groupValues[3]
            val newCheckMark = if (isChecked) "x" else " "
            lines[targetLineIndex] = "$prefix[$newCheckMark]$rest"
            return lines.joinToString(delimiter)
        }

        return content
    }

    /**
     * 判断某一行文本是否为 GFM 任务列表项
     */
    fun isTaskLine(line: String): Boolean {
        return TASK_LINE_REGEX.matches(line)
    }

    /**
     * 获取指定行任务的勾选状态
     * @return true 表示已勾选 [x]，false 表示未勾选 [ ]，null 表示该行不是任务列表
     */
    fun isLineChecked(line: String): Boolean? {
        val match = TASK_LINE_REGEX.matchEntire(line) ?: return null
        return match.groupValues[2].equals("x", ignoreCase = true)
    }
}
