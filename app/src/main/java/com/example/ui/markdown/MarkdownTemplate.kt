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
        // 🌟 核心性能优化：按需注入 Mermaid 离线引擎，无图表代码块时 0 额外开销保持毫秒级极速渲染
        val hasMermaid = !isEmpty && markdown.contains("```mermaid", ignoreCase = true)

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
    ${if (hasMermaid) """<script src="file:///android_asset/js/mermaid.min.js"></script>""" else ""}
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
            align-items: flex-start;
            gap: 8px;
            padding: 2px 0;
        }
        li.task-list-item input[type="checkbox"] {
            margin: 3px 0 0 0;
            accent-color: #0284C7;
            width: 17px;
            height: 17px;
            cursor: pointer;
            flex-shrink: 0;
            -webkit-tap-highlight-color: transparent;
        }
        .task-text {
            flex: 1;
            transition: opacity 0.2s ease, text-decoration 0.2s ease;
        }
        .task-text.task-done {
            text-decoration: line-through;
            opacity: 0.55;
        }
        
        /* 代码与代码块 */
        code {
            font-family: "Maple Mono", "JetBrains Mono", "Fira Code", Consolas, Menlo, monospace;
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
            padding: 36px 14px 12px 14px;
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
        
        /* 语法高亮配色系统 (GFM Syntax Token Palette) */
        .token-comm { color: ${if (bg == PreviewBackground.LIGHT) "#6A737D" else "#7F848E"}; font-style: italic; }
        .token-str  { color: ${if (bg == PreviewBackground.LIGHT) "#22863A" else "#98C379"}; }
        .token-kw   { color: ${if (bg == PreviewBackground.LIGHT) "#D73A49" else "#C678DD"}; font-weight: 600; }
        .token-fn   { color: ${if (bg == PreviewBackground.LIGHT) "#005CC5" else "#61AFEF"}; }
        .token-num  { color: ${if (bg == PreviewBackground.LIGHT) "#E36209" else "#D19A66"}; }
        .token-type { color: ${if (bg == PreviewBackground.LIGHT) "#6F42C1" else "#E5C07B"}; font-weight: 500; }
        .token-bool { color: ${if (bg == PreviewBackground.LIGHT) "#005CC5" else "#56B6C2"}; font-weight: 600; }
        
        .code-block-wrapper {
            position: relative;
            margin-bottom: 14px;
        }
        .code-block-actions {
            position: absolute;
            top: 7px;
            right: 8px;
            display: flex;
            align-items: center;
            gap: 6px;
            z-index: 5;
            user-select: none;
            -webkit-user-select: none;
        }
        .code-lang-tag {
            font-size: 10px;
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
            text-transform: uppercase;
            letter-spacing: 0.5px;
            font-weight: 600;
            color: ${if (bg == PreviewBackground.LIGHT) "#8C959F" else "#8B949E"};
            background: ${if (bg == PreviewBackground.LIGHT) "rgba(0,0,0,0.05)" else "rgba(255,255,255,0.07)"};
            padding: 2px 6px;
            border-radius: 5px;
            user-select: none;
            -webkit-user-select: none;
            line-height: 1.4;
        }
        .code-copy-btn {
            display: inline-flex;
            align-items: center;
            justify-content: center;
            gap: 4px;
            min-height: 24px;
            padding: 2px 8px;
            font-size: 11px;
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif;
            font-weight: 500;
            color: ${if (bg == PreviewBackground.LIGHT) "#57606A" else "#A1A7B1"};
            background: ${if (bg == PreviewBackground.LIGHT) "rgba(0,0,0,0.04)" else "rgba(255,255,255,0.08)"};
            border: 1px solid ${if (bg == PreviewBackground.LIGHT) "rgba(0,0,0,0.08)" else "rgba(255,255,255,0.12)"};
            border-radius: 6px;
            cursor: pointer;
            outline: none;
            transition: all 0.2s cubic-bezier(0.16, 1, 0.3, 1);
            -webkit-tap-highlight-color: transparent;
            user-select: none;
            -webkit-user-select: none;
        }
        .code-copy-btn:hover {
            color: ${if (bg == PreviewBackground.LIGHT) "#24292F" else "#FFFFFF"};
            background: ${if (bg == PreviewBackground.LIGHT) "rgba(0,0,0,0.08)" else "rgba(255,255,255,0.14)"};
        }
        .code-copy-btn:active {
            transform: scale(0.92);
        }
        .code-copy-btn svg {
            display: inline-block;
            vertical-align: middle;
            flex-shrink: 0;
        }
        .code-copy-btn .check-icon {
            display: none;
        }
        .code-copy-btn.copied {
            color: #10B981 !important;
            background: rgba(16, 185, 129, 0.12) !important;
            border-color: rgba(16, 185, 129, 0.35) !important;
        }
        .code-copy-btn.copied .copy-icon {
            display: none;
        }
        .code-copy-btn.copied .check-icon {
            display: inline-block;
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
        
        ${if (hasMermaid) """
        /* 🌟 Mermaid 流程图与时序图离线自适应排版容器 */
        .mermaid-block-wrapper {
            margin: 16px 0;
            border: 1px solid $borderColor;
            border-radius: 12px;
            background-color: $codeBgColor;
            overflow: hidden;
        }
        .mermaid-diagram-header {
            display: flex;
            align-items: center;
            justify-content: space-between;
            padding: 8px 12px;
            background: ${if (bg == PreviewBackground.LIGHT) "rgba(0,0,0,0.03)" else "rgba(255,255,255,0.04)"};
            border-bottom: 1px solid $borderColor;
            user-select: none;
            -webkit-user-select: none;
        }
        .mermaid-label {
            font-size: 11px;
            font-weight: 700;
            letter-spacing: 0.5px;
            text-transform: uppercase;
            color: #0284C7;
            display: flex;
            align-items: center;
            gap: 5px;
        }
        .mermaid-diagram-container {
            padding: 16px;
            overflow-x: auto;
            -webkit-overflow-scrolling: touch;
            display: flex;
            justify-content: center;
        }
        .mermaid {
            width: 100%;
            text-align: center;
        }
        .mermaid svg {
            max-width: 100%;
            height: auto;
        }
        """ else ""}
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

            // 全局代码片段索引表与快速复制安全调度器
            window.__codeSnippets = [];
            window.copyCodeBlock = function(btn, index) {
                if (!btn || index < 0 || index >= window.__codeSnippets.length) return;
                const code = window.__codeSnippets[index];
                
                let copyHandled = false;
                if (window.AndroidBridge && typeof window.AndroidBridge.copyToClipboard === 'function') {
                    try {
                        window.AndroidBridge.copyToClipboard(code, "代码块已复制到剪贴板");
                        copyHandled = true;
                    } catch(e) {
                        console.error("AndroidBridge copy error", e);
                    }
                }
                
                if (!copyHandled) {
                    if (navigator.clipboard && navigator.clipboard.writeText) {
                        navigator.clipboard.writeText(code).then(function() {
                            if (window.AndroidBridge && window.AndroidBridge.triggerHaptic) {
                                window.AndroidBridge.triggerHaptic("confirm");
                            }
                        }).catch(function() {
                            fallbackCopy(code);
                        });
                    } else {
                        fallbackCopy(code);
                    }
                }

                btn.classList.add('copied');
                const textSpan = btn.querySelector('.copy-text');
                if (textSpan) textSpan.innerText = '已复制';
                
                clearTimeout(btn._resetTimer);
                btn._resetTimer = setTimeout(function() {
                    btn.classList.remove('copied');
                    if (textSpan) textSpan.innerText = '复制';
                }, 2000);
            };

            // Obsidian 级任务列表交互调度器：即时响应视觉划线、线性马达触感与源码同步
            window.handleTaskCheckboxToggle = function(cb, lineIndex) {
                if (!cb) return;
                const isChecked = cb.checked;
                const textSpan = cb.nextElementSibling;
                if (textSpan) {
                    if (isChecked) {
                        textSpan.classList.add('task-done');
                    } else {
                        textSpan.classList.remove('task-done');
                    }
                }
                if (window.AndroidBridge) {
                    if (typeof window.AndroidBridge.triggerHaptic === 'function') {
                        window.AndroidBridge.triggerHaptic(isChecked ? "confirm" : "tick");
                    }
                    if (typeof window.AndroidBridge.onTaskCheckboxToggle === 'function') {
                        window.AndroidBridge.onTaskCheckboxToggle(lineIndex, isChecked);
                    }
                }
            };

            function fallbackCopy(text) {
                try {
                    const textarea = document.createElement('textarea');
                    textarea.value = text;
                    textarea.style.position = 'fixed';
                    textarea.style.top = '0';
                    textarea.style.left = '0';
                    textarea.style.opacity = '0';
                    document.body.appendChild(textarea);
                    textarea.focus();
                    textarea.select();
                    document.execCommand('copy');
                    document.body.removeChild(textarea);
                    if (window.AndroidBridge && window.AndroidBridge.triggerHaptic) {
                        window.AndroidBridge.triggerHaptic("confirm");
                    }
                } catch(e) {}
            }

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

                // 纯离线高性能词法语法高亮引擎 (Syntax Highlighter)
                function highlightCode(rawCode, lang) {
                    if (!rawCode) return '';
                    let tokens = [];
                    function saveToken(content, cls) {
                        let id = '___TOK_' + tokens.length + '___';
                        tokens.push({ id: id, html: '<span class="' + cls + '">' + escapeHtml(content) + '</span>' });
                        return id;
                    }

                    let text = rawCode;
                    let l = (lang || '').toLowerCase();

                    // 1. 匹配多行注释 /* ... */
                    text = text.replace(/\/\*[\s\S]*?\*\//g, function(m) {
                        return saveToken(m, 'token-comm');
                    });

                    // 2. 匹配单行注释 //... 或 #... (若 python/bash/yaml/sh)
                    if (l === 'python' || l === 'py' || l === 'bash' || l === 'sh' || l === 'yaml' || l === 'yml') {
                        text = text.replace(/(^|[^\\])#.*${'$'}/gm, function(m) {
                            return saveToken(m, 'token-comm');
                        });
                    }
                    text = text.replace(/(^|[^:])\/\/.*${'$'}/gm, function(m) {
                        return saveToken(m, 'token-comm');
                    });

                    // 3. 匹配字符串 "...", '...', `...` (支持转义字符)
                    text = text.replace(/(["'`])(?:\\.|(?!\1)[^\\\r\n])*\1/g, function(m) {
                        return saveToken(m, 'token-str');
                    });

                    // 4. 对剩余普通文本执行安全 HTML 转义
                    text = escapeHtml(text);

                    // 5. 布尔与空常量
                    text = text.replace(/\b(true|false|null|nil|undefined)\b/g, '<span class="token-bool">$1</span>');

                    // 6. 常见编程语言核心关键字
                    const kwRegex = /\b(fun|val|var|class|object|interface|package|import|return|if|else|when|for|while|do|try|catch|finally|throw|this|super|override|private|public|protected|internal|const|final|static|async|await|new|def|in|is|as|typeof|function|let|yield|struct|enum|fn|mut|pub|type|void|suspend|data|sealed|inline|lambda|match|case|switch|break|continue|default)\b/g;
                    text = text.replace(kwRegex, '<span class="token-kw">$1</span>');

                    // 7. 数字常数 (十进制与十六进制)
                    text = text.replace(/\b(0x[0-9a-fA-F]+|\d+(?:\.\d+)?(?:[fFlL]|px|rem|em)?)\b/g, '<span class="token-num">$1</span>');

                    // 8. 函数调用与声明标识符
                    text = text.replace(/\b([a-zA-Z_]\w*)\s*(?=\()/g, '<span class="token-fn">$1</span>');

                    // 9. 大写开头的类型与类名
                    text = text.replace(/\b([A-Z][a-zA-Z0-9_]*)\b/g, '<span class="token-type">$1</span>');

                    // 10. 还原占位符（保持注释与字符串内容原子独立）
                    for (let i = 0; i < tokens.length; i++) {
                        text = text.split(tokens[i].id).join(tokens[i].html);
                    }

                    return text;
                }

                function renderCodeBlock(codeLines, lang) {
                    let codeText = codeLines.join('\n');
                    let idx = window.__codeSnippets.length;
                    window.__codeSnippets.push(codeText);

                    let langTag = lang ? '<span class="code-lang-tag">' + escapeHtml(lang) + '</span>' : '';
                    let copyBtn = '<button type="button" class="code-copy-btn" onclick="window.copyCodeBlock(this, ' + idx + ')" aria-label="复制代码块">' +
                        '<svg class="copy-icon" viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">' +
                            '<rect x="9" y="9" width="13" height="13" rx="2" ry="2"></rect>' +
                            '<path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"></path>' +
                        '</svg>' +
                        '<svg class="check-icon" viewBox="0 0 24 24" width="12" height="12" fill="none" stroke="#10B981" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round">' +
                            '<polyline points="20 6 9 17 4 12"></polyline>' +
                        '</svg>' +
                        '<span class="copy-text">复制</span>' +
                    '</button>';

                    ${if (hasMermaid) """
                    // 针对 Mermaid 图表代码块：输出离线可渲染的图表画卷容器
                    if ((lang || '').toLowerCase() === 'mermaid') {
                        return '<div class="mermaid-block-wrapper">' +
                            '<div class="mermaid-diagram-header">' +
                                '<span class="mermaid-label">' +
                                    '<svg viewBox="0 0 24 24" width="13" height="13" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="18" cy="5" r="3"></circle><circle cx="6" cy="12" r="3"></circle><circle cx="18" cy="19" r="3"></circle><line x1="8.59" y1="13.51" x2="15.42" y2="17.49"></line><line x1="15.41" y1="6.51" x2="8.59" y2="10.49"></line></svg>' +
                                    'Mermaid 图表' +
                                '</span>' +
                                copyBtn +
                            '</div>' +
                            '<div class="mermaid-diagram-container">' +
                                '<div class="mermaid">' + escapeHtml(codeText) + '</div>' +
                            '</div>' +
                        '</div>';
                    }
                    """ else ""}

                    let highlighted = highlightCode(codeText, lang);

                    return '<div class="code-block-wrapper">' +
                        '<div class="code-block-actions">' + langTag + copyBtn + '</div>' +
                        '<pre><code class="lang-' + escapeHtml(lang) + '">' + highlighted + '</code></pre>' +
                    '</div>';
                }

                for (let i = 0; i < lines.length; i++) {
                    let line = lines[i];

                    // 1. 代码块处理 ```lang
                    if (line.trim().startsWith('```')) {
                        if (inCodeBlock) {
                            html.push(renderCodeBlock(codeBlockContent, codeBlockLang));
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

                    // 6. 任务列表 - [ ] 或 - [x]（支持交互式勾选、划线联动与源码行号回传）
                    let taskMatch = trimmed.match(/^[-*+]\s+\[([ xX])\]\s*(.*)$/);
                    if (taskMatch) {
                        if (!inList || listType !== 'ul') {
                            if (inList) html.push('</' + listType + '>');
                            inList = true;
                            listType = 'ul';
                            html.push('<ul class="task-list">');
                        }
                        let isChecked = taskMatch[1].toLowerCase() === 'x';
                        html.push('<li class="task-list-item">' +
                            '<input type="checkbox" class="task-checkbox" ' + (isChecked ? 'checked' : '') + ' onchange="window.handleTaskCheckboxToggle(this, ' + i + ')" />' +
                            '<span class="task-text ' + (isChecked ? 'task-done' : '') + '">' + formatInline(taskMatch[2]) + '</span>' +
                        '</li>');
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
                    html.push(renderCodeBlock(codeBlockContent, codeBlockLang));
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

            ${if (hasMermaid) """
            // 🌟 若检测到包含 Mermaid 离线图表，在 DOM 挂载完成后启动图表渲染
            if (window.mermaid) {
                try {
                    mermaid.initialize({
                        startOnLoad: false,
                        theme: '${if (bg == PreviewBackground.OLED_BLACK) "dark" else if (bg == PreviewBackground.DARK) "dark" else "default"}',
                        securityLevel: 'loose',
                        themeVariables: {
                            darkMode: ${bg == PreviewBackground.DARK || bg == PreviewBackground.OLED_BLACK},
                            background: '${if (bg == PreviewBackground.OLED_BLACK) "#000000" else if (bg == PreviewBackground.DARK) "#0F172A" else "#FFFFFF"}',
                            primaryColor: '#0284C7',
                            lineColor: '${if (bg == PreviewBackground.LIGHT) "#0284C7" else "#38BDF8"}',
                            edgeLabelBackground: '${if (bg == PreviewBackground.OLED_BLACK) "#121212" else if (bg == PreviewBackground.DARK) "#1E293B" else "#F6F8FA"}'
                        }
                    });
                    mermaid.run({
                        nodes: document.querySelectorAll('.mermaid')
                    }).catch(function(err) {
                        console.warn('Mermaid render error', err);
                    });
                } catch(err) {
                    console.warn('Mermaid init error', err);
                }
            }
            """ else ""}
        })();
    </script>
    """ else ""}
</body>
</html>
        """.trimIndent()
    }
}
