package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.diff.DiffLineType
import com.aistudio.snippetstudio.ui.diff.GitDiffEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Git 散列算法与 LCS 行级 Diff 引擎单元测试
 */
class GitSyncDiffEngineTest {

    @Test
    fun testComputeGitBlobSha_standardGitHashObject() {
        // 标准测试：对于内容 "hello\n"，Git 规格为 SHA-1("blob 6\0hello\n")
        // "blob 6\0hello\n" 的 SHA-1 是 b6fc4c620b67d95f953a5c1c1230aaab5db5a1b0
        // Git 权威标准：Pro Git 教程中 "hello\n" 对应的 Blob SHA 为 ce013625030ba8dba906f756967f9e9ca394464a
        val content = "hello\n"
        val calculatedSha = SnippetEntity.computeGitBlobSha(content)
        assertEquals("ce013625030ba8dba906f756967f9e9ca394464a", calculatedSha)
    }

    @Test
    fun testComputeGitBlobSha_emptyContent() {
        // 空内容的 blob: "blob 0\0" -> e69de29bb2d1d6434b8b29ae775ad8c2e48c5391 (Git 著名空树指纹)
        val calculatedSha = SnippetEntity.computeGitBlobSha("")
        assertEquals("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391", calculatedSha)
    }

    @Test
    fun testGitDiffEngine_identicalTexts() {
        val text = "fun main() {\n    println(\"Hello\")\n}"
        val result = GitDiffEngine.computeDiff(text, text)

        assertEquals(0, result.additionsCount)
        assertEquals(0, result.deletionsCount)
        assertEquals(3, result.lines.size)
        assertTrue(result.lines.all { it.type == DiffLineType.UNCHANGED })
    }

    @Test
    fun testGitDiffEngine_additionAndDeletion() {
        val oldText = "val a = 1\nval b = 2\nval c = 3"
        val newText = "val a = 1\nval b = 20\nval c = 3\nval d = 4"

        val result = GitDiffEngine.computeDiff(oldText, newText)

        // 预期：
        // a = 1 (UNCHANGED)
        // b = 2 (DELETED)
        // b = 20 (ADDED)
        // c = 3 (UNCHANGED)
        // d = 4 (ADDED)
        assertEquals(2, result.additionsCount)
        assertEquals(1, result.deletionsCount)

        val types = result.lines.map { it.type }
        assertEquals(
            listOf(
                DiffLineType.UNCHANGED,
                DiffLineType.DELETED,
                DiffLineType.ADDED,
                DiffLineType.UNCHANGED,
                DiffLineType.ADDED
            ),
            types
        )
    }

    @Test
    fun testGitDiffEngine_emptyOldText() {
        val oldText = ""
        val newText = "line 1\nline 2"

        val result = GitDiffEngine.computeDiff(oldText, newText)
        assertEquals(2, result.additionsCount)
        assertEquals(0, result.deletionsCount)
        assertTrue(result.lines.all { it.type == DiffLineType.ADDED })
    }

    @Test
    fun testGitDiffEngine_emptyNewText() {
        val oldText = "line 1\nline 2"
        val newText = ""

        val result = GitDiffEngine.computeDiff(oldText, newText)
        assertEquals(0, result.additionsCount)
        assertEquals(2, result.deletionsCount)
        assertTrue(result.lines.all { it.type == DiffLineType.DELETED })
    }

    @Test
    fun testComputeGitBlobSha_crlfNormalization() {
        // 验证 CRLF (Windows) 与 LF (Linux/Git) 的 SHA 一致性
        val crlfText = "hello\r\n"
        val lfText = "hello\n"
        val shaCrlf = SnippetEntity.computeGitBlobSha(crlfText)
        val shaLf = SnippetEntity.computeGitBlobSha(lfText)

        assertEquals("ce013625030ba8dba906f756967f9e9ca394464a", shaCrlf)
        assertEquals(shaLf, shaCrlf)
    }

    @Test
    fun testGitDiffEngine_prefixAndSuffixStripping() {
        // 构建大量首尾相同行，验证双指针剪枝算法的正确性与行号映射
        val prefix = (1..50).map { "prefix line $it" }
        val suffix = (1..50).map { "suffix line $it" }

        val oldLines = prefix + listOf("old middle line") + suffix
        val newLines = prefix + listOf("new middle line A", "new middle line B") + suffix

        val oldText = oldLines.joinToString("\n")
        val newText = newLines.joinToString("\n")

        val result = GitDiffEngine.computeDiff(oldText, newText)

        assertEquals(2, result.additionsCount)
        assertEquals(1, result.deletionsCount)
        assertEquals(103, result.lines.size) // 50 prefix + 1 deleted + 2 added + 50 suffix

        // 验证变动行的行号
        val deletedLine = result.lines.first { it.type == DiffLineType.DELETED }
        val addedLines = result.lines.filter { it.type == DiffLineType.ADDED }

        assertEquals(51, deletedLine.oldLineNumber)
        assertEquals("old middle line", deletedLine.text)

        assertEquals(51, addedLines[0].newLineNumber)
        assertEquals("new middle line A", addedLines[0].text)
        assertEquals(52, addedLines[1].newLineNumber)
        assertEquals("new middle line B", addedLines[1].text)
    }
}
