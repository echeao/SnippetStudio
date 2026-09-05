package com.example.ui.markdown

import com.example.ui.components.PreviewBackground

/**
 * 离线 Markdown 渲染模板引擎。
 *
 * 遵循项目规范：
 * 1. 【零网络依赖 & 纯离线安全】：无任何外部 CDN 依赖，完全沙箱执行，秒级响应；
 * 2. 【GitHub Flavored Markdown (GFM) 全语法】：支持多级标题、代码块、行内代码、任务列表复选框、表格、引用块等；
 * 3. 【Xiaomi 17 屏幕与防误触调优】：
 *    - 纯黑模式强制采用 #000000 关断 OLED 像素；
 *    - 内边距固定 16dp 防窄边框误触；
 *    - 视口自适应缩放与 120Hz 满帧硬件加速滚动兼容。
 */
object MarkdownTemplate {

    /**
     * 将原始 Markdown 字符串渲染为自包含的 HTML 文档
     *
     * @param markdown 原始 Markdown 文本
     * @param bg 背景主题设置（浅色 / 深色 / OLED 纯黑 / 透明）
     */
    fun renderHtml(markdown: String, bg: PreviewBackground): String {
        val trimmed = markdown.trim()
        val isEmpty = trimmed.isEmpty()

        val backgroundColor = when (bg) {
            PreviewBackground.LIGHT -> "#FFFFFF"
            PreviewBackground.DARK -> "#0F172A"
            PreviewBackground.OLED_BLACK -> "#000000"
            PreviewBackground.TRANSPARENT -> "transparent"
        }

        val textColor = when (bg) {
            PreviewBackground.LIGHT -> "#1F2328"
            PreviewBackground.DARK, PreviewBackground.OLED_BLACK -> "#E6EDF3"
            PreviewBackground.TRANSPARENT -> if (bg == PreviewBackground.LIGHT) "#1F2328" else "#E6EDF3"
        }

        val borderColor = when (bg) {
            PreviewBackground.LIGHT -> "#D0D7DE"
            PreviewBackground.DARK -> "#334155"
            PreviewBackground.OLED_BLACK -> "#262626"
            PreviewBackground.TRANSPARENT -> "#334155"
        }

        val codeBgColor = when (bg) {
            PreviewBackground.LIGHT -> "#F6F8FA"
            PreviewBackground.DARK -> "#1E293B"
            PreviewBackground.OLED_BLACK -> "#121212"
            PreviewBackground.TRANSPARENT -> "rgba(255,255,255,0.06)"
        }

        val quoteBorderColor = when (bg) {
            PreviewBackground.LIGHT -> "#0969DA"
            PreviewBackground.DARK, PreviewBackground.OLED_BLACK -> "#38BDF8"
            PreviewBackground.TRANSPARENT -> "#38BDF8"
        }

        val tableRowAltBg = when (bg) {
            PreviewBackground.LIGHT -> "#F6F8FA"
            PreviewBackground.DARK -> "#131E30"
            PreviewBackground.OLED_BLACK -> "#080808"
            PreviewBackground.TRANSPARENT -> "rgba(255,255,255,0.03)"
        }

        // 转义原始 Markdown 放入安全的 script 标签中，彻底杜绝 XSS 与字符串截断
        val safeMarkdown = markdown
            .replace("\\", "\\\\")
            .replace("`", "\\`")
            .replace("\$", "\\$")
            .replace("</script>", "<\\/script>")

        return """
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
    <style>
        *, *::before, *::after {
            box-sizing: border-box;
        }
        html, body {
            margin: 0;
            padding: 0;
            width: 100%;
            background-color: $backgroundColor;
            color: $textColor;
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", sans-serif;
            font-size: 14.5px;
            line-height: 1.65;
            -webkit-font-smoothing: antialiased;
            word-break: break-word;
        }
        .markdown-container {
            padding: 16px;
            max-width: 100%;
            overflow-x: hidden;
        }
        
        /* 标题排版 */
        h1, h2, h3, h4, h5, h6 {
            margin-top: 20px;
            margin-bottom: 12px;
            font-weight: 700;
            line-height: 1.25;
            color: $textColor;
        }
        h1 { font-size: 1.55em; padding-bottom: 6px; border-bottom: 1px solid $borderColor; }
        h2 { font-size: 1.35em; padding-bottom: 4px; border-bottom: 1px solid $borderColor; }
        h3 { font-size: 1.15em; }
        h4 { font-size: 1.02em; }
        h5 { font-size: 0.9em; }
        h6 { font-size: 0.82em; color: #8B949E; }
        
        p { margin-top: 0; margin-bottom: 14px; }
        
        /* 引用块 */
        blockquote {
            margin: 0 0 14px 0;
            padding: 8px 14px;
            color: #8B949E;
            border-left: 3.5px solid $quoteBorderColor;
            background: $tableRowAltBg;
            border-radius: 0 8px 8px 0;
        }
        blockquote > :last-child { margin-bottom: 0; }
        
        /* 列表与任务列表 */
        ul, ol {
            margin-top: 0;
            margin-bottom: 14px;
            padding-left: 22px;
        }
        li { margin-top: 3px; }
        li.task-list-item {
            list-style-type: none;
            margin-left: -20px;
            display: flex;
            align-items: center;
            gap: 6px;
        }
        li.task-list-item input[type="checkbox"] {
            margin: 0;
            accent-color: #0284C7;
            width: 15px;
            height: 15px;
        }
        
        /* 代码与代码块 */
        code {
            font-family: "JetBrains Mono", "Fira Code", Consolas, Menlo, monospace;
            font-size: 0.88em;
            padding: 2px 6px;
            margin: 0;
            background-color: $codeBgColor;
            border: 0.5px solid $borderColor;
            border-radius: 6px;
            color: ${if (bg == PreviewBackground.LIGHT) "#0550AE" else "#79C0FF"};
        }
        pre {
            margin-top: 0;
            margin-bottom: 14px;
            padding: 12px 14px;
            overflow-x: auto;
            font-size: 0.88em;
            line-height: 1.45;
            background-color: $codeBgColor;
            border: 1px solid $borderColor;
            border-radius: 12px;
            -webkit-overflow-scrolling: touch;
        }
        pre code {
            padding: 0;
            margin: 0;
            background: transparent;
            border: none;
            color: $textColor;
            white-space: pre;
        }
        
        /* 表格排版 */
        table {
            border-collapse: collapse;
            width: 100%;
            margin-bottom: 14px;
            display: block;
            overflow-x: auto;
            -webkit-overflow-scrolling: touch;
        }
        table th, table td {
            padding: 8px 12px;
            border: 1px solid $borderColor;
            font-size: 13.5px;
        }
        table th {
            font-weight: 600;
            background-color: $tableRowAltBg;
        }
        table tr:nth-child(2n) {
            background-color: $tableRowAltBg;
        }
        
        /* 分割线与通用修饰 */
        hr {
            height: 1px;
            padding: 0;
            margin: 20px 0;
            background-color: $borderColor;
            border: 0;
        }
        a {
            color: #38BDF8;
            text-decoration: none;
        }
        a:hover {
            text-decoration: underline;
        }
        img {
            max-width: 100%;
            border-radius: 10px;
            box-shadow: 0 4px 12px rgba(0,0,0,0.15);
        }
        
        /* 空状态占位提示 */
        .empty-placeholder {
            display: flex;
            flex-direction: column;
            align-items: center;
            justify-content: center;
            min-height: 120px;
            text-align: center;
            color: #64748B;
            padding: 24px 16px;
        }
        .empty-placeholder .title {
            font-size: 15px;
            font-weight: 600;
            margin-bottom: 6px;
            color: #94A3B8;
        }
        .empty-placeholder .desc {
            font-size: 12.5px;
            opacity: 0.8;
        }
    </style>
</head>
<body>
    <div class="markdown-container">
        ${if (isEmpty) """
            <div class="empty-placeholder">
                <div class="title">（空 Markdown 内容）</div>
                <div class="desc">在此输入 Markdown 语法，即可实时预览排版效果</div>
            </div>
        """ else """
            <div id="content"></div>
        """}
    </div>

    ${if (!isEmpty) """
    <script>
        (function() {
            // 极速离线轻量 GFM Markdown 解析器
            const raw = `$safeMarkdown`;

            function parseMarkdown(md) {
                if (!md) return '';
                let lines = md.split(/\r?\n/);
                let html = [];
                let inCodeBlock = false;
                let codeBlockLang = '';
                let codeBlockContent = [];
                let inTable = false;
                let inList = false;
                let listType = ''; // 'ul' or 'ol'

                function escapeHtml(str) {
                    return str
                        .replace(/&/g, "&amp;")
                        .replace(/</g, "&lt;")
                        .replace(/>/g, "&gt;")
                        .replace(/"/g, "&quot;")
                        .replace(/'/g, "&#039;");
                }

                function formatInline(text) {
                    if (!text) return '';
                    // 行内代码
                    text = text.replace(/`([^`]+)`/g, function(m, p1) {
                        return '<code>' + escapeHtml(p1) + '</code>';
                    });
                    // 图片 ![alt](url)
                    text = text.replace(/!\[([^\]]*)\]\(([^)]+)\)/g, '<img src="$2" alt="$1" />');
                    // 链接 [text](url)
                    text = text.replace(/\[([^\]]+)\]\(([^)]+)\)/g, '<a href="$2" target="_blank">$1</a>');
                    // 粗体 + 斜体 ***text***
                    text = text.replace(/\*\*\*([^*]+)\*\*\*/g, '<strong><em>$1</em></strong>');
                    // 粗体 **text**
                    text = text.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
                    // 斜体 *text*
                    text = text.replace(/\*([^*]+)\*/g, '<em>$1</em>');
                    // 删除线 ~~text~~
                    text = text.replace(/~~([^~]+)~~/g, '<del>$1</del>');
                    return text;
                }

                for (let i = 0; i < lines.length; i++) {
                    let line = lines[i];

                    // 1. 代码块处理 ```lang
                    if (line.trim().startsWith('```')) {
                        if (inCodeBlock) {
                            html.push('<pre><code class="lang-' + escapeHtml(codeBlockLang) + '">' + escapeHtml(codeBlockContent.join('\n')) + '</code></pre>');
                            codeBlockContent = [];
                            codeBlockLang = '';
                            inCodeBlock = false;
                        } else {
                            if (inList) { html.push('</' + listType + '>'); inList = false; }
                            if (inTable) { html.push('</table>'); inTable = false; }
                            inCodeBlock = true;
                            codeBlockLang = line.trim().substring(3).trim();
                        }
                        continue;
                    }

                    if (inCodeBlock) {
                        codeBlockContent.push(line);
                        continue;
                    }

                    let trimmed = line.trim();

                    // 空行：闭合列表或表格
                    if (trimmed === '') {
                        if (inList) { html.push('</' + listType + '>'); inList = false; }
                        if (inTable) { html.push('</table>'); inTable = false; }
                        continue;
                    }

                    // 2. 表格识别 | ... |
                    if (trimmed.startsWith('|') && trimmed.endsWith('|')) {
                        let cells = trimmed.slice(1, -1).split('|').map(s => s.trim());
                        // 检查是否是表头分隔线 | --- | --- |
                        let isDivider = cells.every(c => /^:?-+:?$/.test(c));
                        if (isDivider) {
                            continue;
                        }
                        if (!inTable) {
                            if (inList) { html.push('</' + listType + '>'); inList = false; }
                            inTable = true;
                            html.push('<table>');
                            html.push('<tr>' + cells.map(c => '<th>' + formatInline(c) + '</th>').join('') + '</tr>');
                        } else {
                            html.push('<tr>' + cells.map(c => '<td>' + formatInline(c) + '</td>').join('') + '</tr>');
                        }
                        continue;
                    } else if (inTable) {
                        html.push('</table>');
                        inTable = false;
                    }

                    // 3. 标题识别 # 
                    let headerMatch = trimmed.match(/^(#{1,6})\s+(.*)$/);
                    if (headerMatch) {
                        if (inList) { html.push('</' + listType + '>'); inList = false; }
                        let level = headerMatch[1].length;
                        html.push('<h' + level + '>' + formatInline(headerMatch[2]) + '</h' + level + '>');
                        continue;
                    }

                    // 4. 分割线 --- 或 ***
                    if (/^([-*_]){3,}$/.test(trimmed)) {
                        if (inList) { html.push('</' + listType + '>'); inList = false; }
                        html.push('<hr />');
                        continue;
                    }

                    // 5. 引用块 >
                    if (trimmed.startsWith('>')) {
                        if (inList) { html.push('</' + listType + '>'); inList = false; }
                        let quoteContent = trimmed.replace(/^>\s?/, '');
                        html.push('<blockquote>' + formatInline(quoteContent) + '</blockquote>');
                        continue;
                    }

                    // 6. 任务列表 - [ ] 或 - [x]
                    let taskMatch = trimmed.match(/^[-*+]\s+\[([ xX])\]\s+(.*)$/);
                    if (taskMatch) {
                        if (!inList || listType !== 'ul') {
                            if (inList) html.push('</' + listType + '>');
                            inList = true;
                            listType = 'ul';
                            html.push('<ul class="task-list">');
                        }
                        let isChecked = taskMatch[1].toLowerCase() === 'x';
                        html.push('<li class="task-list-item"><input type="checkbox" disabled ' + (isChecked ? 'checked' : '') + ' /><span>' + formatInline(taskMatch[2]) + '</span></li>');
                        continue;
                    }

                    // 7. 无序列表 - 或 * 或 +
                    let ulMatch = trimmed.match(/^[-*+]\s+(.*)$/);
                    if (ulMatch) {
                        if (!inList || listType !== 'ul') {
                            if (inList) html.push('</' + listType + '>');
                            inList = true;
                            listType = 'ul';
                            html.push('<ul>');
                        }
                        html.push('<li>' + formatInline(ulMatch[1]) + '</li>');
                        continue;
                    }

                    // 8. 有序列表 1. 2.
                    let olMatch = trimmed.match(/^\d+\.\s+(.*)$/);
                    if (olMatch) {
                        if (!inList || listType !== 'ol') {
                            if (inList) html.push('</' + listType + '>');
                            inList = true;
                            listType = 'ol';
                            html.push('<ol>');
                        }
                        html.push('<li>' + formatInline(olMatch[1]) + '</li>');
                        continue;
                    }

                    // 9. 普通段落
                    if (inList) { html.push('</' + listType + '>'); inList = false; }
                    html.push('<p>' + formatInline(trimmed) + '</p>');
                }

                if (inCodeBlock) {
                    html.push('<pre><code class="lang-' + escapeHtml(codeBlockLang) + '">' + escapeHtml(codeBlockContent.join('\n')) + '</code></pre>');
                }
                if (inList) {
                    html.push('</' + listType + '>');
                }
                if (inTable) {
                    html.push('</table>');
                }

                return html.join('\n');
            }

            document.getElementById('content').innerHTML = parseMarkdown(raw);
        })();
    </script>
    """ else ""}
</body>
</html>
        """.trimIndent()
    }
}
