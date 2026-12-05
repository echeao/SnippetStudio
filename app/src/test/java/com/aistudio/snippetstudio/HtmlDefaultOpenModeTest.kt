package com.aistudio.snippetstudio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.aistudio.snippetstudio.data.local.GitPreferences
import com.aistudio.snippetstudio.ui.components.resolveInitialPreviewMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * HTML 卡片默认打开方式偏好持久化与初始视图模式判定单元测试
 *
 * 验证：
 * 1. GitPreferences 中 htmlDefaultOpenPreviewFlow 默认值及持久化读写；
 * 2. resolveInitialPreviewMode 对新建/已有、HTML/Markdown/其他语言及 HTML 标签特征的边界判定。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HtmlDefaultOpenModeTest {

    @Test
    fun testHtmlDefaultOpenPreviewPreferencePersistence() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GitPreferences(context)

        // 验证默认值：true（默认直接进入网页预览，兼容历史行为）
        assertTrue("HTML 卡片默认打开方式应默认为网页预览 (true)", prefs.htmlDefaultOpenPreviewFlow.value)

        // 切换为代码查看 (false)，并校验持久化后重新实例化的读取结果
        prefs.saveHtmlDefaultOpenPreview(false)
        assertFalse("保存 false 后 Flow 状态应立即更新为 false", prefs.htmlDefaultOpenPreviewFlow.value)
        val reloadedPrefs = GitPreferences(context)
        assertFalse("重新读取 SharedPreferences 应保持为 false", reloadedPrefs.htmlDefaultOpenPreviewFlow.value)

        // 切回网页预览 (true)
        reloadedPrefs.saveHtmlDefaultOpenPreview(true)
        assertTrue("恢复保存 true 后 Flow 状态应为 true", reloadedPrefs.htmlDefaultOpenPreviewFlow.value)
    }

    @Test
    fun testResolveInitialPreviewModeForHtmlAndOtherLanguages() {
        // 1. 已有 HTML 片段遵循设置开关
        assertTrue(
            "开启默认网页预览时，已有 HTML 卡片应默认进入预览",
            resolveInitialPreviewMode(
                isExistingSnippet = true,
                category = "HTML",
                content = "<h1>Hello</h1>",
                htmlDefaultOpenPreview = true
            )
        )
        assertFalse(
            "关闭默认网页预览时，已有 HTML 卡片应默认进入代码查看",
            resolveInitialPreviewMode(
                isExistingSnippet = true,
                category = "HTML",
                content = "<h1>Hello</h1>",
                htmlDefaultOpenPreview = false
            )
        )

        // 2. 非 HTML 分类但正文包含 HTML 标签特征时也受设置控制
        assertFalse(
            "正文含 <!DOCTYPE html> 的已有片段在设置代码查看时应进入代码态",
            resolveInitialPreviewMode(
                isExistingSnippet = true,
                category = "纯文本",
                content = "<!DOCTYPE html><html><body>hi</body></html>",
                htmlDefaultOpenPreview = false
            )
        )
        assertTrue(
            "正文含 <div> 的已有片段在设置网页预览时应进入预览态",
            resolveInitialPreviewMode(
                isExistingSnippet = true,
                category = "JavaScript",
                content = "const tpl = `<div>box</div>`;",
                htmlDefaultOpenPreview = true
            )
        )

        // 3. Markdown 片段不受 HTML 开关影响，始终默认进入渲染预览（即使含 <div> 示例）
        assertTrue(
            "Markdown 片段即使正文中包含 <div> 示例，也应保持默认进入渲染预览",
            resolveInitialPreviewMode(
                isExistingSnippet = true,
                category = "Markdown",
                content = "# 文档\n```html\n<div>example</div>\n```",
                htmlDefaultOpenPreview = false
            )
        )

        // 4. 新建 HTML 片段始终进入编辑态
        assertFalse(
            "新建 HTML 片段即使默认打开方式为网页预览，也应直接进入代码编辑态",
            resolveInitialPreviewMode(
                isExistingSnippet = false,
                category = "HTML",
                content = "<h1>Draft</h1>",
                htmlDefaultOpenPreview = true
            )
        )

        // 5. 普通编程语言始终进入代码查看/编辑态
        assertFalse(
            "普通编程语言片段始终进入代码态",
            resolveInitialPreviewMode(
                isExistingSnippet = true,
                category = "Kotlin",
                content = "fun main() = println(\"hello\")",
                htmlDefaultOpenPreview = true
            )
        )
    }
}
