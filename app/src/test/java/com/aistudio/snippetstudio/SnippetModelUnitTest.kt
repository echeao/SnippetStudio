package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.model.AppThemeMode
import com.aistudio.snippetstudio.data.model.SnippetEntity
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 代码片段模型与主题枚举基础单元测试
 */
class SnippetModelUnitTest {

  @Test
  fun appThemeMode_hasExpectedValues() {
    assertEquals("跟随系统", AppThemeMode.SYSTEM.displayName)
    assertEquals("明亮白昼", AppThemeMode.LIGHT.displayName)
    assertEquals("暗夜深色", AppThemeMode.DARK.displayName)
    assertEquals(3, AppThemeMode.entries.size)
  }

  @Test
  fun snippetEntity_safeGitFileName_supportsChineseAndFallbacks() {
    // 纯中文标题：应保持中文并拼接 .md，不再退化为 snippet_47.md
    val chineseMarkdown = SnippetEntity(
      id = 47,
      title = "这是一个测试文件",
      category = "Markdown",
      content = ""
    )
    assertEquals("这是一个测试文件.md", chineseMarkdown.safeGitFileName)

    // 中英文混合与 Kotlin 语言
    val mixedKotlin = SnippetEntity(
      id = 88,
      title = "Kotlin测试片段",
      category = "Kotlin",
      content = ""
    )
    assertEquals("Kotlin测试片段.kt", mixedKotlin.safeGitFileName)

    // 纯特殊符号过滤后为空时，优雅退化为 snippet_ID
    val symbolsOnly = SnippetEntity(
      id = 99,
      title = "!@#$%^&*",
      category = "Python",
      content = ""
    )
    assertEquals("snippet_99.py", symbolsOnly.safeGitFileName)
  }
}
