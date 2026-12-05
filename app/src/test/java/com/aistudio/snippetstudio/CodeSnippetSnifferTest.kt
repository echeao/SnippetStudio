package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.ui.syntax.CodeSnippetSniffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 智能代码语法特征嗅探器单元测试
 */
class CodeSnippetSnifferTest {

    @Test
    fun testDetectLanguageByExtensionHint() {
        val snippet = CodeSnippetSniffer.sniff(
            rawText = "println('hello')",
            fileExtensionHint = "kt"
        )
        assertEquals(CodeLanguage.KOTLIN, snippet.language)
    }

    @Test
    fun testDetectJson() {
        val json = """
            {
              "name": "SnippetStudio",
              "version": 1.0,
              "enabled": true
            }
        """.trimIndent()
        val snippet = CodeSnippetSniffer.sniff(json)
        assertEquals(CodeLanguage.JSON, snippet.language)
    }

    @Test
    fun testDetectHtml() {
        val html = """
            <!DOCTYPE html>
            <html lang="zh">
            <body>
                <div class="card">Hello Snippet</div>
            </body>
            </html>
        """.trimIndent()
        val snippet = CodeSnippetSniffer.sniff(html)
        assertEquals(CodeLanguage.HTML, snippet.language)
    }

    @Test
    fun testDetectSqlAndTableTitle() {
        val sql = """
            -- 用户信息数据表
            CREATE TABLE users (
                id INTEGER PRIMARY KEY,
                name TEXT NOT NULL
            );
        """.trimIndent()
        val snippet = CodeSnippetSniffer.sniff(sql)
        assertEquals(CodeLanguage.SQL, snippet.language)
        assertEquals("用户信息数据表", snippet.title)
    }

    @Test
    fun testDetectKotlinAndFunctionTitle() {
        val ktCode = """
            package com.example.service
            
            import kotlinx.coroutines.flow.Flow
            
            fun calculateMetrics(data: List<Int>): Int {
                val sum = data.sum()
                return sum
            }
        """.trimIndent()
        val snippet = CodeSnippetSniffer.sniff(ktCode)
        assertEquals(CodeLanguage.KOTLIN, snippet.language)
        assertEquals("calculateMetrics()", snippet.title)
    }

    @Test
    fun testDetectPythonAndCommentTitle() {
        val pyCode = """
            # 自动化备份工具脚本
            import os
            import sys
            
            def run_backup():
                print("Starting backup...")
        """.trimIndent()
        val snippet = CodeSnippetSniffer.sniff(pyCode)
        assertEquals(CodeLanguage.PYTHON, snippet.language)
        assertEquals("自动化备份工具脚本", snippet.title)
    }

    @Test
    fun testDetectRust() {
        val rustCode = """
            use std::collections::HashMap;
            
            fn main() {
                let mut map = HashMap::new();
                map.insert("key", 42);
                println!("Result: {:?}", map);
            }
        """.trimIndent()
        val snippet = CodeSnippetSniffer.sniff(rustCode)
        assertEquals(CodeLanguage.RUST, snippet.language)
        assertEquals("main()", snippet.title)
    }

    @Test
    fun testDetectShell() {
        val shCode = """
            #!/usr/bin/env bash
            echo "Building package..."
            sudo chmod +x build.sh
            ./build.sh
        """.trimIndent()
        val snippet = CodeSnippetSniffer.sniff(shCode)
        assertEquals(CodeLanguage.SHELL, snippet.language)
    }

    @Test
    fun testDetectTypeScript() {
        val tsByExt = CodeSnippetSniffer.sniff(
            rawText = "const a = 1;",
            fileExtensionHint = "ts"
        )
        assertEquals(CodeLanguage.TYPESCRIPT, tsByExt.language)

        val tsContent = """
            export interface UserPayload {
                readonly id: string;
                readonly token: string;
            }
            export type UserResult = Promise<UserPayload>;
        """.trimIndent()
        val snippet = CodeSnippetSniffer.sniff(tsContent)
        assertEquals(CodeLanguage.TYPESCRIPT, snippet.language)
    }
}
