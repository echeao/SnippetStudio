package com.example

import com.example.data.model.AppThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ExampleUnitTest {
  @Test
  fun addition_isCorrect() {
    assertEquals(4, 2 + 2)
  }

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
    val chineseMarkdown = com.example.data.model.SnippetEntity(
      id = 47,
      title = "这是一个测试文件",
      category = "Markdown",
      content = ""
    )
    assertEquals("这是一个测试文件.md", chineseMarkdown.safeGitFileName)

    // 中英文混合与 Kotlin 语言
    val mixedKotlin = com.example.data.model.SnippetEntity(
      id = 88,
      title = "Kotlin测试片段",
      category = "Kotlin",
      content = ""
    )
    assertEquals("Kotlin测试片段.kt", mixedKotlin.safeGitFileName)

    // 纯特殊符号过滤后为空时，优雅退化为 snippet_ID
    val symbolsOnly = com.example.data.model.SnippetEntity(
      id = 99,
      title = "!@#$%^&*",
      category = "Python",
      content = ""
    )
    assertEquals("snippet_99.py", symbolsOnly.safeGitFileName)
  }
}

