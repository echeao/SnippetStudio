package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.components.SnippetActionCallbacks
import com.aistudio.snippetstudio.ui.components.SnippetActionSheetHost
import com.aistudio.snippetstudio.ui.components.SnippetActionSheetRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 卡片快捷操作浮岛宿主状态机单元测试：
 * 验证同 token 相等请求去重、不同 token 切换、isActiveToken 防竞态与 clearIfMatches 防误清
 */
class SnippetActionSheetHostTest {

    private fun sampleSnippet(id: Long, title: String = "Demo") = SnippetEntity(
        id = id,
        title = title,
        category = "Kotlin",
        content = "fun main() {}",
        createdAt = 1000L,
        updatedAt = 1000L
    )

    private fun emptyCallbacks() = SnippetActionCallbacks(
        onDismissRequest = {},
        onCopySnippet = {},
        onToggleStar = {},
        onRename = {},
        onMoveToFolder = {},
        onDelete = {}
    )

    @Test
    fun testShowDeduplicatesIdenticalRequestInstance() {
        val host = SnippetActionSheetHost()
        val token = Any()
        val callbacks = emptyCallbacks()
        val snippet = sampleSnippet(1L)

        val first = SnippetActionSheetRequest(
            token = token,
            snippet = snippet,
            isDarkTheme = true,
            hasExportLocalFolder = false,
            hasSyncGit = true,
            callbacks = callbacks
        )
        val equalCopy = first.copy()

        host.show(first)
        assertSame(first, host.activeRequest)

        // 相等请求再次 show 不应替换引用，避免触发顶层宿主冗余重组
        host.show(equalCopy)
        assertSame(first, host.activeRequest)
    }

    @Test
    fun testIsActiveTokenAndClearIfMatchesPreventRace() {
        val host = SnippetActionSheetHost()
        val tokenA = Any()
        val tokenB = Any()
        val reqA = SnippetActionSheetRequest(
            token = tokenA,
            snippet = sampleSnippet(1L, "A"),
            isDarkTheme = false,
            hasExportLocalFolder = false,
            hasSyncGit = false,
            callbacks = emptyCallbacks()
        )
        val reqB = SnippetActionSheetRequest(
            token = tokenB,
            snippet = sampleSnippet(2L, "B"),
            isDarkTheme = true,
            hasExportLocalFolder = true,
            hasSyncGit = true,
            callbacks = emptyCallbacks()
        )

        host.show(reqA)
        assertTrue(host.isActiveToken(tokenA))
        assertFalse(host.isActiveToken(tokenB))

        // 切换到新浮岛 B 后，旧浮岛 A 的延迟回调或 dispose 均不得影响 B
        host.show(reqB)
        assertFalse(host.isActiveToken(tokenA))
        assertTrue(host.isActiveToken(tokenB))

        host.clearIfMatches(tokenA)
        assertEquals(2L, host.activeRequest?.snippet?.id)

        // 仅当匹配当前 token B 时才真正清空
        host.clearIfMatches(tokenB)
        assertNull(host.activeRequest)
        assertFalse(host.isActiveToken(tokenB))
    }
}
