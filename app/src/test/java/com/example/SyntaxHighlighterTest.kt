package com.example

import com.example.data.model.CodeLanguage
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.ui.syntax.SyntaxHighlighter
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxHighlighterTest {

    @Test
    fun testKotlinHighlighting() {
        val code = """
            fun main() {
                val greeting = "Hello, World!"
                println(greeting)
            }
        """.trimIndent()
        val theme = CodeThemes.getTheme(CodeThemeType.TOKYO_NIGHT)
        val annotated = SyntaxHighlighter.highlight(code, "Kotlin", theme)
        assertNotNull(annotated)
        assertTrue(annotated.text.contains("fun main()"))
    }

    @Test
    fun testJavaScriptHighlighting() {
        val code = """
            async function fetchData(url) {
                const response = await fetch(url);
                return response.json();
            }
        """.trimIndent()
        val theme = CodeThemes.getTheme(CodeThemeType.GITHUB_DARK)
        val annotated = SyntaxHighlighter.highlight(code, "JavaScript", theme)
        assertNotNull(annotated)
        assertTrue(annotated.text.contains("async function"))
    }

    @Test
    fun testMarkdownHighlighting() {
        val doc = """
            # Title
            **Bold text** and `code inline`
        """.trimIndent()
        val theme = CodeThemes.getTheme(CodeThemeType.MONOKAI)
        val annotated = SyntaxHighlighter.highlight(doc, "Markdown", theme)
        assertNotNull(annotated)
        assertTrue(annotated.text.contains("# Title"))
    }

    @Test
    fun testJavaHighlighting() {
        val code = """
            public class SnippetRecord {
                private final Long id;
                public SnippetRecord(Long id) {
                    this.id = id;
                }
            }
        """.trimIndent()
        val theme = CodeThemes.getTheme(CodeThemeType.NORD)
        val annotated = SyntaxHighlighter.highlight(code, "Java", theme)
        assertNotNull(annotated)
        assertTrue(annotated.text.contains("public class SnippetRecord"))
    }

    @Test
    fun testHtmlHighlighting() {
        val code = """
            <!DOCTYPE html>
            <html>
            <body>
                <h1>Hello World</h1>
            </body>
            </html>
        """.trimIndent()
        val theme = CodeThemes.getTheme(CodeThemeType.CLEAN_LIGHT)
        val annotated = SyntaxHighlighter.highlight(code, "HTML", theme)
        assertNotNull(annotated)
        assertTrue(annotated.text.contains("<h1>Hello World</h1>"))
    }

    @Test
    fun testSupportedLanguagesEnum() {
        assertTrue(CodeLanguage.entries.isNotEmpty())
        val kt = CodeLanguage.fromDisplayName("Kotlin")
        assertTrue(kt == CodeLanguage.KOTLIN)
        val java = CodeLanguage.fromDisplayName("Java")
        assertTrue(java == CodeLanguage.JAVA)
        val html = CodeLanguage.fromDisplayName("HTML")
        assertTrue(html == CodeLanguage.HTML)
    }

    @Test
    fun testCodeFormatterHtml() {
        val flatHtml = "<!DOCTYPE html><html><head><title>Test</title><style>.card{background:#fff;padding:20px;}</style></head><body><div class=\"card\"><h2>Title</h2><p>Content</p></div></body></html>"
        val formatted = com.example.ui.syntax.CodeFormatter.format(flatHtml, CodeLanguage.HTML)
        assertTrue(formatted.contains("<html>"))
        assertTrue(formatted.contains("    <head>"))
        assertTrue(formatted.contains("        <title>Test</title>"))
        assertTrue(formatted.contains("        <div class=\"card\">"))
        assertTrue(formatted.contains("            <h2>Title</h2>"))
        assertTrue(formatted.contains("        </div>"))
        assertTrue(formatted.contains("    </body>"))
        assertTrue(formatted.contains("</html>"))
    }

    @Test
    fun testCodeFormatterJson() {
        val flatJson = """{"id":1,"name":"SnippetStudio","tags":["kotlin","android"]}"""
        val formatted = com.example.ui.syntax.CodeFormatter.format(flatJson, CodeLanguage.JSON)
        assertTrue(formatted.contains("\"id\""))
        assertTrue(formatted.contains("\"name\""))
        assertTrue(formatted.contains("SnippetStudio"))
        assertTrue(formatted.contains("\n"))
    }

    @Test
    fun testCodeFormatterCss() {
        val flatCss = ".btn { background: #2563eb; color: white; padding: 10px 20px; }"
        val formatted = com.example.ui.syntax.CodeFormatter.format(flatCss, CodeLanguage.CSS)
        assertTrue(formatted.contains(".btn {"))
        assertTrue(formatted.contains("    background: #2563eb;"))
        assertTrue(formatted.contains("}"))
    }
}
