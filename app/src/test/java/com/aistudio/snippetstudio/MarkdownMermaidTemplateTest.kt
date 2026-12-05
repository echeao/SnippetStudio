package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.ui.components.PreviewBackground
import com.aistudio.snippetstudio.ui.markdown.MarkdownTemplate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * MarkdownTemplate Mermaid 离线渲染集成测试：
 * 验证包含与不包含 Mermaid 语法时的按需脚本注入与 DOM 结构生成
 */
class MarkdownMermaidTemplateTest {

    @Test
    fun testMermaidScriptInjectedWhenMermaidBlockPresent() {
        val markdown = """
            # 架构图设计
            
            ```mermaid
            graph TD
                A[用户请求] --> B(网关服务)
                B --> C{鉴权验证}
                C -->|通过| D[业务处理]
                C -->|拒绝| E[返回403]
            ```
            
            普通正文说明。
        """.trimIndent()

        val html = MarkdownTemplate.renderHtml(markdown, PreviewBackground.LIGHT)

        // 1. 验证按需引入了虚拟安全域下的本地 assets 离线脚本（禁止回退至 file://）
        assertTrue(
            "必须通过虚拟安全域引入离线 mermaid.min.js 脚本",
            html.contains("https://appassets.androidplatform.net/assets/js/mermaid.min.js")
        )
        assertFalse("不应再使用不安全的 file:///android_asset 协议", html.contains("file:///android_asset"))

        // 2. 验证输出了 Mermaid 图表容器与样式类
        assertTrue("必须包含 mermaid-block-wrapper 容器", html.contains("mermaid-block-wrapper"))
        assertTrue("必须包含 mermaid 画布类", html.contains("<div class=\"mermaid\">"))
        assertTrue("必须包含 Mermaid 图表标签", html.contains("Mermaid 图表"))

        // 3. 验证图表内容被正确注入
        assertTrue("必须包含节点 A 内容", html.contains("用户请求"))
        assertTrue("必须包含节点 D 内容", html.contains("业务处理"))

        // 4. 验证初始化与启动代码已挂载
        assertTrue("必须包含 mermaid.initialize", html.contains("mermaid.initialize"))
        assertTrue("必须包含 mermaid.run", html.contains("mermaid.run"))
    }

    @Test
    fun testMermaidScriptNotLoadedWhenNoMermaidBlock() {
        val regularMarkdown = """
            # 纯文本 Markdown
            - [ ] 任务 1
            - [x] 任务 2
            
            ```kotlin
            fun hello() = "world"
            ```
        """.trimIndent()

        val html = MarkdownTemplate.renderHtml(regularMarkdown, PreviewBackground.DARK)

        // 普通 Markdown 严禁冗余加载 3MB 的 Mermaid 脚本，以保持毫秒级冷启动与轻量化
        assertFalse("普通 Markdown 绝不注入 mermaid.min.js", html.contains("mermaid.min.js"))
        assertFalse("普通 Markdown 不应包含 mermaid 容器", html.contains("mermaid-block-wrapper"))
    }

    @Test
    fun testMermaidThemeAdaptation() {
        val markdown = """
            ```mermaid
            sequenceDiagram
                Alice->>Bob: Hello
            ```
        """.trimIndent()

        // OLED 纯黑模式
        val oledHtml = MarkdownTemplate.renderHtml(markdown, PreviewBackground.OLED_BLACK)
        assertTrue("OLED 纯黑模式应使用 dark 主题", oledHtml.contains("theme: 'dark'"))
        assertTrue("OLED 纯黑背景色应为 #000000", oledHtml.contains("#000000"))

        // 浅色模式
        val lightHtml = MarkdownTemplate.renderHtml(markdown, PreviewBackground.LIGHT)
        assertTrue("浅色模式应使用 default 主题", lightHtml.contains("theme: 'default'"))
    }
}
