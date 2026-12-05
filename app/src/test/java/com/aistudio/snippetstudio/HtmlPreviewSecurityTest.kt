package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.ui.components.guessPreviewAssetMimeType
import com.aistudio.snippetstudio.ui.components.isBlockedPreviewNavigationScheme
import com.aistudio.snippetstudio.ui.components.resolveSafePreviewAssetPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * HtmlPreviewView WebView 安全边界单元测试：
 * 校验虚拟安全域资产路径解析、目录穿越阻断、危险协议拦截与 MIME 映射
 */
class HtmlPreviewSecurityTest {

    @Test
    fun testValidVirtualAssetPathResolved() {
        val resolved = resolveSafePreviewAssetPath(
            scheme = "https",
            host = "appassets.androidplatform.net",
            path = "/assets/js/mermaid.min.js"
        )
        assertEquals("js/mermaid.min.js", resolved)
        assertEquals("application/javascript", guessPreviewAssetMimeType(resolved!!))
    }

    @Test
    fun testPathTraversalAndUntrustedHostsRejected() {
        // 阻断父目录穿越
        assertNull(
            resolveSafePreviewAssetPath(
                scheme = "https",
                host = "appassets.androidplatform.net",
                path = "/assets/js/../../databases/snippet_studio_database"
            )
        )
        // 阻断反斜杠穿越
        assertNull(
            resolveSafePreviewAssetPath(
                scheme = "https",
                host = "appassets.androidplatform.net",
                path = "/assets/js\\..\\secret.xml"
            )
        )
        // 阻断非安全域或非 HTTPS 协议
        assertNull(
            resolveSafePreviewAssetPath(
                scheme = "http",
                host = "appassets.androidplatform.net",
                path = "/assets/js/mermaid.min.js"
            )
        )
        assertNull(
            resolveSafePreviewAssetPath(
                scheme = "https",
                host = "evil.example.com",
                path = "/assets/js/mermaid.min.js"
            )
        )
    }

    @Test
    fun testBlockedNavigationSchemes() {
        assertTrue(isBlockedPreviewNavigationScheme("file"))
        assertTrue(isBlockedPreviewNavigationScheme("FILE"))
        assertTrue(isBlockedPreviewNavigationScheme("content"))
        assertTrue(isBlockedPreviewNavigationScheme("intent"))
        assertTrue(isBlockedPreviewNavigationScheme("javascript"))

        assertFalse(isBlockedPreviewNavigationScheme("https"))
        assertFalse(isBlockedPreviewNavigationScheme("http"))
        assertFalse(isBlockedPreviewNavigationScheme(null))
    }
}
