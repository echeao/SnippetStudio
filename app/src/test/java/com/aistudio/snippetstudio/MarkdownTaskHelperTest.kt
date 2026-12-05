package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.ui.markdown.MarkdownTaskHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MarkdownTaskHelper 单元测试：验证任务列表行精准识别、切换与跨平台换行符保护
 */
class MarkdownTaskHelperTest {

    @Test
    fun testTaskLineRecognition() {
        assertTrue(MarkdownTaskHelper.isTaskLine("- [ ] 待办事项"))
        assertTrue(MarkdownTaskHelper.isTaskLine("- [x] 已完成事项"))
        assertTrue(MarkdownTaskHelper.isTaskLine("- [X] 大写已完成事项"))
        assertTrue(MarkdownTaskHelper.isTaskLine("  * [ ] 缩进待办事项"))
        assertTrue(MarkdownTaskHelper.isTaskLine("+ [x] 加号前缀事项"))

        assertFalse(MarkdownTaskHelper.isTaskLine("- 普通无序列表"))
        assertFalse(MarkdownTaskHelper.isTaskLine("1. 有序列表"))
        assertFalse(MarkdownTaskHelper.isTaskLine("普通段落包含 [ ] 方括号"))
    }

    @Test
    fun testToggleTaskCheckStatus() {
        val markdown = """
            # 我的任务看板
            - [ ] 第一项任务
            - [x] 第二项已完成
              * [ ] 第三项缩进任务
            最后一行普通文字
        """.trimIndent()

        // 1. 将第一项任务切换为勾选 (line 1)
        val step1 = MarkdownTaskHelper.toggleTaskAtLine(markdown, 1, isChecked = true)
        val expected1 = """
            # 我的任务看板
            - [x] 第一项任务
            - [x] 第二项已完成
              * [ ] 第三项缩进任务
            最后一行普通文字
        """.trimIndent()
        assertEquals(expected1, step1)

        // 2. 将第二项任务取消勾选 (line 2)
        val step2 = MarkdownTaskHelper.toggleTaskAtLine(step1, 2, isChecked = false)
        val expected2 = """
            # 我的任务看板
            - [x] 第一项任务
            - [ ] 第二项已完成
              * [ ] 第三项缩进任务
            最后一行普通文字
        """.trimIndent()
        assertEquals(expected2, step2)

        // 3. 将第三项缩进任务勾选 (line 3)
        val step3 = MarkdownTaskHelper.toggleTaskAtLine(step2, 3, isChecked = true)
        val expected3 = """
            # 我的任务看板
            - [x] 第一项任务
            - [ ] 第二项已完成
              * [x] 第三项缩进任务
            最后一行普通文字
        """.trimIndent()
        assertEquals(expected3, step3)
    }

    @Test
    fun testPreserveWindowsCrlf() {
        val crlfMarkdown = "# 标题\r\n- [ ] 任务1\r\n- [ ] 任务2"
        val toggled = MarkdownTaskHelper.toggleTaskAtLine(crlfMarkdown, 1, true)
        val expected = "# 标题\r\n- [x] 任务1\r\n- [ ] 任务2"
        assertEquals(expected, toggled)
        assertTrue("必须保留 CRLF 换行符", toggled.contains("\r\n"))
    }

    @Test
    fun testOutOfBoundsAndNonTaskLine() {
        val markdown = "# 标题\n- [ ] 任务1"
        // 越界行号
        assertEquals(markdown, MarkdownTaskHelper.toggleTaskAtLine(markdown, 10, true))
        assertEquals(markdown, MarkdownTaskHelper.toggleTaskAtLine(markdown, -1, true))
        // 目标行非任务项（第 0 行是标题）
        assertEquals(markdown, MarkdownTaskHelper.toggleTaskAtLine(markdown, 0, true))
    }
}
