package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.screens.settings.buildExportMarkdown
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 设置页 Markdown 全量导出工具单元测试：
 * 校验空列表导出、多语言代码块围栏与元信息头格式
 */
class SettingsExportHelperTest {

    @Test
    fun testBuildExportMarkdownEmptyList() {
        val md = buildExportMarkdown(emptyList())
        assertTrue(md.contains("# Snippet Studio 代码资产导出合集"))
        assertTrue(md.contains("共包含 0 个代码片段"))
    }

    @Test
    fun testBuildExportMarkdownWithSnippets() {
        val snippets = listOf(
            SnippetEntity(
                id = 1L,
                title = "协程防抖工具",
                category = "Kotlin",
                content = "fun debounce() = Unit",
                tags = "Coroutines,Utils",
                isStarred = true
            ),
            SnippetEntity(
                id = 2L,
                title = "极简脚本",
                category = "Python",
                content = "print('ok')",
                tags = "",
                isStarred = false
            )
        )

        val md = buildExportMarkdown(snippets)
        assertTrue(md.contains("共包含 2 个代码片段"))
        assertTrue(md.contains("协程防抖工具"))
        assertTrue(md.contains("```kotlin"))
        assertTrue(md.contains("fun debounce() = Unit"))
        assertTrue(md.contains("```python"))
        assertTrue(md.contains("print('ok')"))
    }
}
