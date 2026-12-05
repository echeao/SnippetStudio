package com.aistudio.snippetstudio.ui.syntax

import com.aistudio.snippetstudio.data.model.CodeLanguage
import io.github.rosemoe.sora.lang.EmptyLanguage
import io.github.rosemoe.sora.lang.Language
import io.github.rosemoe.sora.lang.analysis.AsyncIncrementalAnalyzeManager
import io.github.rosemoe.sora.lang.analysis.IncrementalAnalyzeManager
import io.github.rosemoe.sora.lang.completion.CompletionHelper
import io.github.rosemoe.sora.lang.completion.CompletionPublisher
import io.github.rosemoe.sora.lang.styling.CodeBlock
import io.github.rosemoe.sora.lang.styling.Span
import io.github.rosemoe.sora.lang.styling.SpanFactory
import io.github.rosemoe.sora.lang.styling.TextStyle
import io.github.rosemoe.sora.text.CharPosition
import io.github.rosemoe.sora.text.Content
import io.github.rosemoe.sora.text.ContentReference
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

/**
 * Sora-Editor 语言分析与语法高亮工厂助手
 * 为多语言提供自动缩进、智能括号配对、代码块折叠与高亮分析器
 */
object SoraLanguageHelper {

    /**
     * 根据 SnippetStudio 的 CodeLanguage 获取对应的 Language
     */
    fun createLanguage(language: CodeLanguage): Language {
        return GenericSyntaxLanguage(language)
    }
}

/**
 * 具有智能缩进、符号配对与多语言词法高亮的通用代码语言实现
 * 继承自 EmptyLanguage，拥有安全完备的默认行为
 */
class GenericSyntaxLanguage(val codeLanguage: CodeLanguage) : EmptyLanguage() {

    private val keywords: Set<String> = getKeywordsForLanguage(codeLanguage)
    private val analyzeManager: SyntaxAnalyzeManager = SyntaxAnalyzeManager(keywords, codeLanguage)

    override fun getAnalyzeManager(): IncrementalAnalyzeManager<*, *> {
        return analyzeManager
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GenericSyntaxLanguage) return false
        return codeLanguage == other.codeLanguage
    }

    override fun hashCode(): Int {
        return codeLanguage.hashCode()
    }

    /**
     * 智能代码补全请求调度
     *
     * 【实现步骤】：
     * 1. 提取光标前缀：通过 Sora CompletionHelper 提取光标所在位置左侧的标识符子串；
     * 2. 关键字前缀匹配：在当前语言的 keywords 词库中进行不区分大小写匹配；
     * 3. 结果集限制：取最多 8 个高相关性候选项，避免单手小屏输入时弹窗遮挡编辑区域；
     * 4. 发布补全项目：将匹配项转换为 SimpleCompletionItem 推送给编辑器的自动补全发布器。
     */
    override fun requireAutoComplete(
        content: ContentReference,
        position: CharPosition,
        publisher: CompletionPublisher,
        extraArguments: android.os.Bundle
    ) {
        // 步骤一：提取光标当前所在单词的前缀部分
        val prefix = CompletionHelper.computePrefix(content, position) { it.isJavaIdentifierPart() }
        if (prefix.isNotEmpty()) {
            // 步骤二：在前缀树/集合中筛选匹配当前前缀的关键字
            keywords.filter { it.startsWith(prefix, ignoreCase = true) }
                .take(8) // 步骤三：限制展示数量，优化 UI 渲染响应速度
                .forEach { kw ->
                    // 步骤四：构造补全条目并发布
                    publisher.addItem(
                        io.github.rosemoe.sora.lang.completion.SimpleCompletionItem(
                            kw,
                            "关键字 ($kw)",
                            prefix.length,
                            kw
                        )
                    )
                }
        }
    }

    /**
     * 自动换行缩进深度计算器 (Auto-Indent Engine)
     * 针对回车换行时自动推导下一行的制表符/空格偏移量
     *
     * 【实现步骤】：
     * 1. 获取换行前所在行在光标之前的有效文本内容，去除末尾空白；
     * 2. 分支一：检查是否以通用块级开启符（`{`、`(`、`[` 或 Python 的 `:`）结尾，若匹配则返回 +4 空格缩进；
     * 3. 分支二：针对 HTML 语言特殊处理——检测成对出现的标签（排除自闭合标签 `/>`、闭合标签 `</`、Doctype 及 void 元素如 `<br>`、`<img>`），符合条件则返回 +4 空格缩进；
     * 4. 分支三：默认保持原有缩进量（返回 0 增量）。
     */
    override fun getIndentAdvance(content: ContentReference, line: Int, column: Int): Int {
        // 步骤一：提取光标截断前的文本并去除行尾空格
        val text = content.getLine(line)
        val trimmed = text.substring(0, column.coerceAtMost(text.length)).trimEnd()

        // 步骤二：通用大括号、中括号、圆括号及 Python 冒号结尾自动增加一级缩进 (4 空格)
        if (trimmed.endsWith("{") || trimmed.endsWith("(") || trimmed.endsWith("[") || trimmed.endsWith(":")) {
            return 4
        }

        // 步骤三：HTML 特殊标签回车缩进感知
        if (codeLanguage == CodeLanguage.HTML && trimmed.endsWith(">")) {
            val isClosing = trimmed.startsWith("</")
            val isSelfClosing = trimmed.endsWith("/>")
            val isDoctype = trimmed.startsWith("<!", ignoreCase = true)
            // 排除闭合标签、自闭合标签与文档类型声明
            if (!isClosing && !isSelfClosing && !isDoctype) {
                val tagMatch = Regex("<([a-zA-Z0-9]+)[^>]*>$").find(trimmed)
                val tagName = tagMatch?.groupValues?.get(1)?.lowercase() ?: ""
                // HTML5 规定的 void 空元素（不能包含子节点，换行无需缩进）
                val voidTags = setOf("area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr")
                if (tagName.isNotEmpty() && tagName !in voidTags && !trimmed.contains("</$tagName>", ignoreCase = true)) {
                    return 4
                }
            }
        }

        // 步骤四：未命中缩进递增条件，保持原有对齐
        return 0
    }

    /**
     * 制表符策略：强制使用 4 个软空格（Soft Tab），禁止物理 `\t` 制表符，
     * 彻底解决不同编辑器与 Git 平台展示代码时缩进参差不齐的问题。
     */
    override fun useTab(): Boolean = false

    companion object {
        fun getKeywordsForLanguage(lang: CodeLanguage): Set<String> {
            return when (lang) {
                CodeLanguage.KOTLIN -> setOf(
                    "as", "as?", "break", "class", "continue", "do", "else", "false", "for", "fun",
                    "if", "in", "!in", "interface", "is", "!is", "null", "object", "package", "return",
                    "super", "this", "throw", "true", "try", "typealias", "val", "var", "when", "while",
                    "by", "catch", "constructor", "delegate", "dynamic", "field", "file", "finally",
                    "get", "import", "init", "param", "property", "receiver", "set", "setparam", "where",
                    "actual", "abstract", "annotation", "companion", "const", "crossinline", "data",
                    "enum", "expect", "external", "final", "infix", "inline", "inner", "internal",
                    "lateinit", "noinline", "open", "operator", "out", "override", "private", "protected",
                    "public", "reified", "sealed", "suspend", "tailrec", "vararg"
                )
                CodeLanguage.JAVASCRIPT -> setOf(
                    "abstract", "arguments", "await", "boolean", "break", "byte", "case", "catch",
                    "char", "class", "const", "continue", "debugger", "default", "delete", "do",
                    "double", "else", "enum", "eval", "export", "extends", "false", "final", "finally",
                    "float", "for", "function", "goto", "if", "implements", "import", "in", "instanceof",
                    "int", "interface", "let", "long", "native", "new", "null", "package", "private",
                    "protected", "public", "return", "short", "static", "super", "switch", "synchronized",
                    "this", "throw", "throws", "transient", "true", "try", "typeof", "var", "void",
                    "volatile", "while", "with", "yield", "async", "from", "of"
                )
                CodeLanguage.TYPESCRIPT -> setOf(
                    "abstract", "any", "as", "asserts", "async", "await", "boolean", "break", "case", "catch",
                    "class", "const", "constructor", "continue", "debugger", "declare", "default", "delete",
                    "do", "else", "enum", "export", "extends", "false", "finally", "for", "from", "function",
                    "get", "if", "implements", "import", "in", "infer", "instanceof", "interface", "is",
                    "keyof", "let", "module", "namespace", "never", "new", "null", "number", "object",
                    "of", "override", "package", "private", "protected", "public", "readonly", "return",
                    "satisfies", "set", "static", "string", "super", "switch", "symbol", "this", "throw",
                    "true", "try", "type", "typeof", "undefined", "unique", "unknown", "var", "void", "while",
                    "with", "yield"
                )
                CodeLanguage.JAVA -> setOf(
                    "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
                    "const", "continue", "default", "do", "double", "else", "enum", "extends", "final",
                    "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int",
                    "interface", "long", "native", "new", "package", "private", "protected", "public",
                    "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
                    "throw", "throws", "transient", "try", "void", "volatile", "while", "record",
                    "sealed", "permits", "yield", "var", "true", "false", "null"
                )
                CodeLanguage.PYTHON -> setOf(
                    "False", "None", "True", "and", "as", "assert", "async", "await", "break", "class",
                    "continue", "def", "del", "elif", "else", "except", "finally", "for", "from", "global",
                    "if", "import", "in", "is", "lambda", "nonlocal", "not", "or", "pass", "raise",
                    "return", "try", "while", "with", "yield", "self"
                )
                CodeLanguage.SQL -> setOf(
                    "SELECT", "FROM", "WHERE", "AND", "OR", "NOT", "ORDER", "BY", "GROUP", "HAVING",
                    "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "CREATE", "TABLE", "INDEX",
                    "DROP", "ALTER", "ADD", "COLUMN", "PRIMARY", "KEY", "FOREIGN", "REFERENCES", "JOIN",
                    "INNER", "LEFT", "RIGHT", "OUTER", "ON", "AS", "DISTINCT", "COUNT", "SUM", "AVG",
                    "MIN", "MAX", "LIMIT", "OFFSET", "UNION", "ALL", "CASE", "WHEN", "THEN", "ELSE",
                    "END", "NULL", "IS", "LIKE", "IN", "BETWEEN", "EXISTS", "DEFAULT"
                )
                CodeLanguage.RUST -> setOf(
                    "as", "break", "const", "continue", "crate", "else", "enum", "extern", "false", "fn",
                    "for", "if", "impl", "in", "let", "loop", "match", "mod", "move", "mut", "pub",
                    "ref", "return", "self", "Self", "static", "struct", "super", "trait", "true",
                    "type", "unsafe", "use", "where", "while", "async", "await", "dyn"
                )
                CodeLanguage.GO -> setOf(
                    "break", "default", "func", "interface", "select", "case", "defer", "go", "map",
                    "struct", "chan", "else", "goto", "package", "switch", "const", "fallthrough",
                    "if", "range", "type", "continue", "for", "import", "return", "var", "nil", "true", "false"
                )
                CodeLanguage.PROMPT -> setOf(
                    "Role", "System", "User", "Assistant", "Objective", "Guidelines", "Constraints", "Input", "Output"
                )
                CodeLanguage.HTML -> setOf(
                    "html", "head", "body", "title", "meta", "link", "style", "script",
                    "div", "span", "p", "h1", "h2", "h3", "h4", "h5", "h6", "a", "button",
                    "input", "form", "label", "select", "option", "textarea", "table", "thead",
                    "tbody", "tr", "th", "td", "ul", "ol", "li", "nav", "header", "footer",
                    "section", "article", "aside", "main", "img", "svg", "path", "circle", "rect",
                    "code", "pre", "blockquote", "hr", "br", "strong", "b", "em", "i", "iframe"
                )
                CodeLanguage.CSS -> setOf(
                    "display", "position", "flex", "grid", "background", "background-color", "color",
                    "font", "font-family", "font-size", "font-weight", "line-height", "margin",
                    "padding", "border", "border-radius", "box-shadow", "text-align", "opacity",
                    "transform", "transition", "animation", "cursor", "z-index", "overflow",
                    "align-items", "justify-content", "flex-direction", "gap", "width", "height",
                    "min-width", "max-width", "min-height", "max-height", "backdrop-filter"
                )
                CodeLanguage.JSON -> setOf("true", "false", "null")
                CodeLanguage.SHELL -> setOf("echo", "if", "then", "else", "elif", "fi", "for", "in", "do", "done", "exit", "cd", "export", "set")
                else -> emptySet()
            }
        }
    }
}

/**
 * 跨行词法分析状态
 * 记录跨行多行注释、HTML 注释、内嵌 style 代码块及 Markdown 围栏代码块状态
 */
data class LineState(
    val inMultiLineComment: Boolean = false,
    val inHtmlComment: Boolean = false,
    val inStyleBlock: Boolean = false,
    val inCodeFence: Boolean = false
)

/**
 * 异步增量词法分析器管理器
 * 支持 HTML 标签/属性、内嵌 CSS 属性/选择器/Hex色彩、JSON 键值以及通用语言语法着色
 */
class SyntaxAnalyzeManager(
    private val keywords: Set<String>,
    private val language: CodeLanguage
) : AsyncIncrementalAnalyzeManager<LineState, Span>() {

    override fun getInitialState(): LineState {
        return LineState(inMultiLineComment = false, inHtmlComment = false, inStyleBlock = false)
    }

    override fun stateEquals(state1: LineState?, state2: LineState?): Boolean {
        return state1 == state2
    }

    override fun generateSpansForLine(
        result: IncrementalAnalyzeManager.LineTokenizeResult<LineState, Span>
    ): MutableList<Span> {
        val tokens = result.tokens
        return if (tokens != null) {
            tokens.toMutableList()
        } else {
            mutableListOf()
        }
    }

    /**
     * 计算可折叠代码块层级结构 (Code Folding Blocks Engine)
     * 基于括号匹配的轻量栈算法：
     * 1. 扫描每一行中的成对符号（大括号 `{}`、中括号 `[]` 及长行圆括号 `()`）；
     * 2. 遇到开启符号压入行号栈；
     * 3. 遇到闭合符号弹出栈顶行号，若跨越多行则生成一个折叠 CodeBlock，挂载到编辑器左侧折叠槽。
     */
    override fun computeBlocks(text: Content, delegate: CodeBlockAnalyzeDelegate): List<CodeBlock> {
        val blocks = mutableListOf<CodeBlock>()
        // 存储开启符号所在行号的单调栈
        val stack = mutableListOf<Int>()
        
        // 步骤一：遍历全文所有文本行
        for (i in 0 until text.lineCount) {
            val line = text.getLine(i)
            // 步骤二：逐字符扫描括号符号
            for (col in line.indices) {
                val ch = line[col]
                // 开启符号：记录起始行号入栈
                if (ch == '{' || ch == '[' || (ch == '(' && line.length > 50)) {
                    stack.add(i)
                } else if ((ch == '}' || ch == ']' || ch == ')') && stack.isNotEmpty()) {
                    // 闭合符号：弹出匹配的起始行号
                    val startLine = stack.removeAt(stack.size - 1)
                    // 步骤三：跨行结构才生成折叠块，同行内的小括号不触发折叠
                    if (i > startLine) {
                        val block = CodeBlock()
                        block.startLine = startLine
                        block.endLine = i
                        blocks.add(block)
                    }
                }
            }
        }
        // 步骤四：返回所有可折叠块供编辑器渲染左侧折叠小三角
        return blocks
    }

    override fun tokenizeLine(
        line: CharSequence,
        state: LineState?,
        lineIndex: Int
    ): IncrementalAnalyzeManager.LineTokenizeResult<LineState, Span> {
        val text = line.toString()
        // Markdown 文档使用专用轻量分词器，避免 URL 中的 // 或正文的 /*、缩写引号误伤为灰色注释/字符串
        if (language == CodeLanguage.MARKDOWN) {
            return tokenizeMarkdownLine(text, state)
        }

        val spans = mutableListOf<Span>()
        if (text.isEmpty()) {
            return IncrementalAnalyzeManager.LineTokenizeResult(
                LineState(
                    inMultiLineComment = state?.inMultiLineComment ?: false,
                    inHtmlComment = state?.inHtmlComment ?: false,
                    inStyleBlock = state?.inStyleBlock ?: false
                ),
                spans
            )
        }

        fun addSpan(column: Int, type: Int) {
            if (spans.isNotEmpty() && spans.last().column == column) {
                spans.removeAt(spans.size - 1)
            }
            spans.add(SpanFactory.obtain(column, TextStyle.makeStyle(type)))
        }

        // 核心基准 Span：确保第 0 列拥有基准 TEXT_NORMAL 样式，前导缩进空格绝不被行渲染器吞并或左对齐折叠
        addSpan(0, EditorColorScheme.TEXT_NORMAL)

        var inMultiComment = state?.inMultiLineComment ?: false
        var inHtmlComment = state?.inHtmlComment ?: false
        var inStyle = state?.inStyleBlock ?: (language == CodeLanguage.CSS)
        var index = 0
        val len = text.length

        while (index < len) {
            // 1. 处理 HTML 跨行注释 <!-- ... -->
            if (inHtmlComment) {
                val endIdx = text.indexOf("-->", index)
                if (endIdx != -1) {
                    addSpan(index, EditorColorScheme.COMMENT)
                    index = endIdx + 3
                    inHtmlComment = false
                } else {
                    addSpan(index, EditorColorScheme.COMMENT)
                    index = len
                }
                continue
            }

            // 2. 处理通用跨行多行注释 /* ... */
            if (inMultiComment) {
                val endIdx = text.indexOf("*/", index)
                if (endIdx != -1) {
                    addSpan(index, EditorColorScheme.COMMENT)
                    index = endIdx + 2
                    inMultiComment = false
                } else {
                    addSpan(index, EditorColorScheme.COMMENT)
                    index = len
                }
                continue
            }

            // 3. HTML 注释起始 <!--
            if ((language == CodeLanguage.HTML || !inStyle) && text.startsWith("<!--", index)) {
                addSpan(index, EditorColorScheme.COMMENT)
                val endIdx = text.indexOf("-->", index + 4)
                if (endIdx != -1) {
                    index = endIdx + 3
                } else {
                    inHtmlComment = true
                    index = len
                }
                continue
            }

            // 4. 通用单行注释 // 或 # (Python/Shell) 或 -- (SQL)
            if (text.startsWith("//", index) ||
                ((language == CodeLanguage.PYTHON || language == CodeLanguage.SHELL) && text[index] == '#') ||
                (language == CodeLanguage.SQL && text.startsWith("--", index))
            ) {
                addSpan(index, EditorColorScheme.COMMENT)
                break
            }

            // 5. 通用多行注释起始 /*
            if (text.startsWith("/*", index)) {
                addSpan(index, EditorColorScheme.COMMENT)
                val endIdx = text.indexOf("*/", index + 2)
                if (endIdx != -1) {
                    index = endIdx + 2
                } else {
                    inMultiComment = true
                    index = len
                }
                continue
            }

            // 6. DOCTYPE 声明 (HTML <!DOCTYPE ...>)
            if (language == CodeLanguage.HTML && text.startsWith("<!DOCTYPE", index, ignoreCase = true)) {
                val endIdx = text.indexOf('>', index)
                val targetEnd = if (endIdx != -1) endIdx + 1 else len
                addSpan(index, EditorColorScheme.KEYWORD)
                index = targetEnd
                continue
            }

            // 7. <style> 与 </style> 标签切换
            if (language == CodeLanguage.HTML) {
                if (text.startsWith("<style", index, ignoreCase = true)) {
                    addSpan(index, EditorColorScheme.HTML_TAG)
                    val endTag = text.indexOf('>', index)
                    index = if (endTag != -1) endTag + 1 else index + 6
                    inStyle = true
                    continue
                } else if (text.startsWith("</style>", index, ignoreCase = true)) {
                    addSpan(index, EditorColorScheme.HTML_TAG)
                    index += 8
                    inStyle = false
                    continue
                }
            }

            // 8. HTML 标签匹配 (在非 style 块下且语言为 HTML)
            if (language == CodeLanguage.HTML && !inStyle) {
                // 闭合标签 </tag>
                if (text.startsWith("</", index)) {
                    val tagEnd = findTagEnd(text, index + 2)
                    addSpan(index, EditorColorScheme.HTML_TAG)
                    index = tagEnd
                    continue
                }
                // 起始/自闭合标签 <tag ...>
                if (text[index] == '<' && index + 1 < len && (text[index + 1].isLetter() || text[index + 1] == '!')) {
                    val tagEnd = findTagEnd(text, index + 1)
                    addSpan(index, EditorColorScheme.HTML_TAG)
                    index = tagEnd
                    continue
                }
            }

            val c = text[index]

            // 9. 字符串与模板字面量 ("..." 或 '...' 或 `...`)
            if (c == '"' || c == '\'' || c == '`') {
                val startQuote = c
                val stringColor = if (language == CodeLanguage.HTML && !inStyle) {
                    EditorColorScheme.ATTRIBUTE_VALUE
                } else {
                    EditorColorScheme.LITERAL
                }
                addSpan(index, stringColor)
                var closeIdx = index + 1
                while (closeIdx < len) {
                    if (text[closeIdx] == '\\') {
                        closeIdx += 2
                        continue
                    }
                    if (text[closeIdx] == startQuote) {
                        closeIdx++
                        break
                    }
                    closeIdx++
                }
                index = closeIdx.coerceAtMost(len)
                continue
            }

            // 10. CSS 十六进制颜色代码 (#ffffff, #38bdf8, #fff)
            if (inStyle && c == '#' && index + 1 < len && isHexDigit(text[index + 1])) {
                val hexStart = index
                index++
                while (index < len && isHexDigit(text[index])) {
                    index++
                }
                addSpan(hexStart, EditorColorScheme.LITERAL)
                continue
            }

            // 11. CSS 类名选择器 (.card, .btn)
            if (inStyle && c == '.' && index + 1 < len && (text[index + 1].isLetter() || text[index + 1] == '_')) {
                val classStart = index
                index++
                while (index < len && (text[index].isLetterOrDigit() || text[index] == '-' || text[index] == '_')) {
                    index++
                }
                addSpan(classStart, EditorColorScheme.FUNCTION_NAME)
                continue
            }

            // 12. 注解符号 (@Composable, @Override)
            if (c == '@' && index + 1 < len && text[index + 1].isLetter()) {
                addSpan(index, EditorColorScheme.ATTRIBUTE_NAME)
                while (index < len && (text[index].isLetterOrDigit() || text[index] == '_' || text[index] == '@')) {
                    index++
                }
                continue
            }

            // 13. 单词（关键字、CSS属性、HTML属性名、函数名、普通文本）
            if (c.isLetter() || c == '_' || c == '$') {
                val wordStart = index
                while (index < len && (text[index].isLetterOrDigit() || text[index] == '_' || text[index] == '$' || text[index] == '-')) {
                    index++
                }
                val word = text.substring(wordStart, index)

                // 检查是否为 HTML 属性 (后接 =)
                var peek = index
                while (peek < len && text[peek].isWhitespace()) peek++
                val isHtmlAttr = (language == CodeLanguage.HTML && !inStyle && peek < len && text[peek] == '=')

                // 检查是否为 CSS 属性 (后接 :)
                val isCssProp = (inStyle && peek < len && text[peek] == ':')

                // 检查是否为函数调用 (后接 ()
                val isFuncCall = (peek < len && text[peek] == '(')

                if (isHtmlAttr) {
                    addSpan(wordStart, EditorColorScheme.ATTRIBUTE_NAME)
                } else if (isCssProp || word in keywords || (language == CodeLanguage.SQL && word.uppercase() in keywords)) {
                    addSpan(wordStart, EditorColorScheme.KEYWORD)
                } else if (isFuncCall) {
                    addSpan(wordStart, EditorColorScheme.FUNCTION_NAME)
                } else if (word.firstOrNull()?.isUpperCase() == true) {
                    addSpan(wordStart, EditorColorScheme.FUNCTION_NAME)
                } else if (inStyle && (word.endsWith("px") || word.endsWith("rem") || word.endsWith("vh") || word.endsWith("vw") || word.endsWith("deg") || word.endsWith("ms") || word.endsWith("s"))) {
                    addSpan(wordStart, EditorColorScheme.LITERAL)
                } else {
                    addSpan(wordStart, EditorColorScheme.TEXT_NORMAL)
                }
                continue
            }

            // 14. 数字 (包括 CSS 尺寸数值如 16px, 1.5, 80vh)
            if (c.isDigit()) {
                val numStart = index
                while (index < len && (text[index].isLetterOrDigit() || text[index] == '.' || text[index] == '%')) {
                    index++
                }
                addSpan(numStart, EditorColorScheme.LITERAL)
                continue
            }

            // 15. 运算符与标点符号
            if (isOperatorChar(c)) {
                val opStyle = if ((c == '<' || c == '>') && language == CodeLanguage.HTML && !inStyle) {
                    EditorColorScheme.HTML_TAG
                } else {
                    EditorColorScheme.OPERATOR
                }
                addSpan(index, opStyle)
                index++
                continue
            }

            // 16. 空格与其他符号
            index++
        }

        return IncrementalAnalyzeManager.LineTokenizeResult(
            LineState(inMultiLineComment = inMultiComment, inHtmlComment = inHtmlComment, inStyleBlock = inStyle),
            spans
        )
    }

    /**
     * Markdown 专用轻量级词法分词器
     *
     * 仅对真正属于 Markdown 语义的块级/行内标记着色，其余文本均严格归属 [EditorColorScheme.TEXT_NORMAL]，
     * 防止网址协议斜杠、路径通配符或英文缩写单引号、中文标点被误染成低对比度灰色。
     */
    private fun tokenizeMarkdownLine(
        text: String,
        state: LineState?
    ): IncrementalAnalyzeManager.LineTokenizeResult<LineState, Span> {
        val inFence = state?.inCodeFence ?: false
        val spans = mutableListOf<Span>()
        if (text.isEmpty()) {
            return IncrementalAnalyzeManager.LineTokenizeResult(
                LineState(inCodeFence = inFence),
                spans
            )
        }

        fun addSpan(column: Int, type: Int) {
            if (column < 0 || column > text.length) return
            if (spans.isNotEmpty()) {
                val lastCol = spans.last().column
                if (column < lastCol) return
                if (column == lastCol) {
                    spans.removeAt(spans.size - 1)
                }
            }
            spans.add(SpanFactory.obtain(column, TextStyle.makeStyle(type)))
        }

        // 基准 Span：确保第 0 列永远以清晰正文色起笔
        addSpan(0, EditorColorScheme.TEXT_NORMAL)

        val trimmed = text.trim()

        // 1. 围栏代码块边界（``` 或 ~~~）：整行关键字高亮并翻转多行围栏状态
        if (trimmed.startsWith("```") || trimmed.startsWith("~~~")) {
            addSpan(0, EditorColorScheme.KEYWORD)
            return IncrementalAnalyzeManager.LineTokenizeResult(
                LineState(inCodeFence = !inFence),
                spans
            )
        }

        // 2. 围栏代码块内部：整行使用字面量着色，不按 // 或 /* 当注释
        if (inFence) {
            addSpan(0, EditorColorScheme.LITERAL)
            return IncrementalAnalyzeManager.LineTokenizeResult(
                LineState(inCodeFence = true),
                spans
            )
        }

        val len = text.length
        var lead = 0
        while (lead < len && (text[lead] == ' ' || text[lead] == '\t')) {
            lead++
        }

        // 3. 多级标题行（允许前导缩进，1~6 个 # 且后接空白）
        if (lead < len && text[lead] == '#') {
            var hashEnd = lead
            while (hashEnd < len && text[hashEnd] == '#') {
                hashEnd++
            }
            val hashCount = hashEnd - lead
            if (hashCount in 1..6 && hashEnd < len && text[hashEnd].isWhitespace()) {
                addSpan(lead, EditorColorScheme.KEYWORD)
                return IncrementalAnalyzeManager.LineTokenizeResult(LineState(inCodeFence = false), spans)
            }
        }

        // 4. 引用块（> 开头）
        if (lead < len && text[lead] == '>') {
            addSpan(lead, EditorColorScheme.COMMENT)
            return IncrementalAnalyzeManager.LineTokenizeResult(LineState(inCodeFence = false), spans)
        }

        // 5. 水平分割线（--- / *** / ___，至少 3 个同类字符）
        if (isMarkdownRule(trimmed)) {
            addSpan(0, EditorColorScheme.OPERATOR)
            return IncrementalAnalyzeManager.LineTokenizeResult(LineState(inCodeFence = false), spans)
        }

        // 6. 行首列表与任务复选框前缀高亮，并在标记结束后立即切回 TEXT_NORMAL
        var idx = lead
        val bulletPrefixEnd = detectMarkdownListPrefixEnd(text, lead)
        if (bulletPrefixEnd > lead) {
            addSpan(lead, EditorColorScheme.KEYWORD)
            idx = bulletPrefixEnd
            if (idx < len) {
                addSpan(idx, EditorColorScheme.TEXT_NORMAL)
            }
        }

        // 7. 行内语法扫描：行内代码 `...`、粗体 **...** / __...__、链接 [text](url)
        while (idx < len) {
            val ch = text[idx]

            // 7.1 行内代码 `...`
            if (ch == '`') {
                val close = text.indexOf('`', idx + 1)
                if (close != -1) {
                    addSpan(idx, EditorColorScheme.LITERAL)
                    idx = close + 1
                    if (idx < len) addSpan(idx, EditorColorScheme.TEXT_NORMAL)
                    continue
                }
            }

            // 7.2 粗体 **...** 或 __...__
            if ((ch == '*' || ch == '_') && idx + 1 < len && text[idx + 1] == ch) {
                val marker = if (ch == '*') "**" else "__"
                val close = text.indexOf(marker, idx + 2)
                if (close != -1) {
                    addSpan(idx, EditorColorScheme.FUNCTION_NAME)
                    idx = close + 2
                    if (idx < len) addSpan(idx, EditorColorScheme.TEXT_NORMAL)
                    continue
                }
            }

            // 7.3 Markdown 超链接 [label](url)
            if (ch == '[') {
                val labelClose = text.indexOf(']', idx + 1)
                if (labelClose != -1 && labelClose + 1 < len && text[labelClose + 1] == '(') {
                    val urlClose = text.indexOf(')', labelClose + 2)
                    if (urlClose != -1) {
                        addSpan(idx, EditorColorScheme.ATTRIBUTE_NAME)
                        addSpan(labelClose + 1, EditorColorScheme.COMMENT)
                        idx = urlClose + 1
                        if (idx < len) addSpan(idx, EditorColorScheme.TEXT_NORMAL)
                        continue
                    }
                }
            }

            idx++
        }

        return IncrementalAnalyzeManager.LineTokenizeResult(LineState(inCodeFence = false), spans)
    }

    /**
     * 检测 Markdown 水平分割线（--- / *** / ___）
     */
    private fun isMarkdownRule(trimmed: String): Boolean {
        if (trimmed.length < 3) return false
        val first = trimmed[0]
        if (first != '-' && first != '*' && first != '_') return false
        var symbolCount = 0
        for (c in trimmed) {
            if (c == first) {
                symbolCount++
            } else if (!c.isWhitespace()) {
                return false
            }
        }
        return symbolCount >= 3
    }

    /**
     * 检测 Markdown 行首无序列表、有序列表或任务列表前缀的结束列索引；未命中则返回 [start]
     */
    private fun detectMarkdownListPrefixEnd(text: String, start: Int): Int {
        val len = text.length
        if (start >= len) return start

        // 无序列表及任务清单：- [ ] / - [x] / - / * / +
        val first = text[start]
        if ((first == '-' || first == '*' || first == '+') && start + 1 < len && text[start + 1] == ' ') {
            var end = start + 2
            while (end < len && text[end] == ' ') end++
            if (end + 2 < len && text[end] == '[' && text[end + 2] == ']' &&
                (text[end + 1] == ' ' || text[end + 1] == 'x' || text[end + 1] == 'X')
            ) {
                end += 3
                if (end < len && text[end] == ' ') end++
            }
            return end
        }

        // 有序列表：1. / 12.
        if (first.isDigit()) {
            var p = start
            while (p < len && text[p].isDigit()) p++
            if (p < len && (text[p] == '.' || text[p] == ')') && p + 1 < len && text[p + 1] == ' ') {
                return p + 2
            }
        }
        return start
    }

    private fun isOperatorChar(c: Char): Boolean {
        return c == '<' || c == '>' || c == '{' || c == '}' || c == '(' || c == ')' ||
            c == '[' || c == ']' || c == '=' || c == '!' || c == '+' || c == '-' ||
            c == '*' || c == '/' || c == '&' || c == '|' || c == ':' || c == ';' ||
            c == ',' || c == '.'
    }

    private fun findTagEnd(text: String, start: Int): Int {
        var i = start
        val len = text.length
        while (i < len && (text[i].isLetterOrDigit() || text[i] == '-' || text[i] == '_')) {
            i++
        }
        return i
    }

    private fun isHexDigit(c: Char): Boolean {
        return (c in '0'..'9') || (c in 'a'..'f') || (c in 'A'..'F')
    }
}
