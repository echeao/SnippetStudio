package com.example.ui.syntax

import com.example.data.model.CodeLanguage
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
class GenericSyntaxLanguage(private val codeLanguage: CodeLanguage) : EmptyLanguage() {

    private val keywords: Set<String> = getKeywordsForLanguage(codeLanguage)

    override fun getAnalyzeManager(): IncrementalAnalyzeManager<*, *> {
        return SyntaxAnalyzeManager(keywords, codeLanguage)
    }

    override fun requireAutoComplete(
        content: ContentReference,
        position: CharPosition,
        publisher: CompletionPublisher,
        extraArguments: android.os.Bundle
    ) {
        val prefix = CompletionHelper.computePrefix(content, position) { it.isJavaIdentifierPart() }
        if (prefix.isNotEmpty()) {
            keywords.filter { it.startsWith(prefix, ignoreCase = true) }.take(8).forEach { kw ->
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

    override fun getIndentAdvance(content: ContentReference, line: Int, column: Int): Int {
        val text = content.getLine(line)
        val trimmed = text.substring(0, column.coerceAtMost(text.length)).trimEnd()
        return if (trimmed.endsWith("{") || trimmed.endsWith("(") || trimmed.endsWith("[") || trimmed.endsWith(":")) {
            4
        } else {
            0
        }
    }

    override fun useTab(): Boolean = false

    companion object {
        private fun getKeywordsForLanguage(lang: CodeLanguage): Set<String> {
            return when (lang) {
                CodeLanguage.KOTLIN -> setOf(
                    "as", "break", "class", "continue", "do", "else", "false", "for", "fun",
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
                    "html", "head", "body", "div", "span", "p", "a", "button", "script", "style", "meta", "title", "link"
                )
                CodeLanguage.CSS -> setOf(
                    "display", "position", "flex", "grid", "background", "color", "margin", "padding", "border", "font"
                )
                CodeLanguage.JSON -> setOf("true", "false", "null")
                CodeLanguage.SHELL -> setOf("echo", "if", "then", "else", "fi", "for", "in", "do", "done", "exit", "cd")
                else -> emptySet()
            }
        }
    }
}

/**
 * 跨行词法分析状态
 */
data class LineState(val inMultiLineComment: Boolean)

/**
 * 异步增量词法分析器管理器
 */
class SyntaxAnalyzeManager(
    private val keywords: Set<String>,
    private val language: CodeLanguage
) : AsyncIncrementalAnalyzeManager<LineState, Span>() {

    override fun getInitialState(): LineState {
        return LineState(inMultiLineComment = false)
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

    override fun computeBlocks(text: Content, delegate: CodeBlockAnalyzeDelegate): List<CodeBlock> {
        val blocks = mutableListOf<CodeBlock>()
        val stack = mutableListOf<Int>()
        for (i in 0 until text.lineCount) {
            val line = text.getLine(i)
            for (col in line.indices) {
                val ch = line[col]
                if (ch == '{' || ch == '[' || (ch == '(' && line.length > 50)) {
                    stack.add(i)
                } else if ((ch == '}' || ch == ']' || ch == ')') && stack.isNotEmpty()) {
                    val startLine = stack.removeAt(stack.size - 1)
                    if (i > startLine) {
                        val block = CodeBlock()
                        block.startLine = startLine
                        block.endLine = i
                        blocks.add(block)
                    }
                }
            }
        }
        return blocks
    }

    override fun tokenizeLine(
        line: CharSequence,
        state: LineState?,
        lineIndex: Int
    ): IncrementalAnalyzeManager.LineTokenizeResult<LineState, Span> {
        val spans = mutableListOf<Span>()
        val text = line.toString()
        if (text.isEmpty()) {
            return IncrementalAnalyzeManager.LineTokenizeResult(LineState(false), spans)
        }

        var inMultiComment = state?.inMultiLineComment ?: false
        var index = 0
        val len = text.length

        while (index < len) {
            if (inMultiComment) {
                val endIdx = text.indexOf("*/", index)
                if (endIdx != -1) {
                    spans.add(SpanFactory.obtain(index, TextStyle.makeStyle(EditorColorScheme.COMMENT)))
                    index = endIdx + 2
                    inMultiComment = false
                } else {
                    spans.add(SpanFactory.obtain(index, TextStyle.makeStyle(EditorColorScheme.COMMENT)))
                    index = len
                }
                continue
            }

            // 单行注释
            if (text.startsWith("//", index) || (language == CodeLanguage.PYTHON || language == CodeLanguage.SHELL) && text[index] == '#' || language == CodeLanguage.SQL && text.startsWith("--", index)) {
                spans.add(SpanFactory.obtain(index, TextStyle.makeStyle(EditorColorScheme.COMMENT)))
                break
            }

            // 多行注释开始 /*
            if (text.startsWith("/*", index)) {
                spans.add(SpanFactory.obtain(index, TextStyle.makeStyle(EditorColorScheme.COMMENT)))
                val endIdx = text.indexOf("*/", index + 2)
                if (endIdx != -1) {
                    index = endIdx + 2
                } else {
                    inMultiComment = true
                    index = len
                }
                continue
            }

            // 字符串
            val ch = text[index]
            if (ch == '"' || ch == '\'' || ch == '`') {
                val startQuote = ch
                spans.add(SpanFactory.obtain(index, TextStyle.makeStyle(EditorColorScheme.LITERAL)))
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

            // 注解 / 标签
            if (ch == '@' && index + 1 < len && text[index + 1].isLetter()) {
                spans.add(SpanFactory.obtain(index, TextStyle.makeStyle(EditorColorScheme.ATTRIBUTE_NAME)))
                while (index < len && (text[index].isLetterOrDigit() || text[index] == '_' || text[index] == '@')) {
                    index++
                }
                continue
            }

            // 标识符或关键字
            if (ch.isLetter() || ch == '_' || ch == '$') {
                val wordStart = index
                while (index < len && (text[index].isLetterOrDigit() || text[index] == '_' || text[index] == '$' || text[index] == '-')) {
                    index++
                }
                val word = text.substring(wordStart, index)
                if (word in keywords || (language == CodeLanguage.SQL && word.uppercase() in keywords)) {
                    spans.add(SpanFactory.obtain(wordStart, TextStyle.makeStyle(EditorColorScheme.KEYWORD)))
                } else if (word.firstOrNull()?.isUpperCase() == true) {
                    // 类名/类型
                    spans.add(SpanFactory.obtain(wordStart, TextStyle.makeStyle(EditorColorScheme.FUNCTION_NAME)))
                } else if (index < len && text[index] == '(') {
                    // 函数调用
                    spans.add(SpanFactory.obtain(wordStart, TextStyle.makeStyle(EditorColorScheme.FUNCTION_NAME)))
                } else {
                    spans.add(SpanFactory.obtain(wordStart, TextStyle.makeStyle(EditorColorScheme.TEXT_NORMAL)))
                }
                continue
            }

            // 数字
            if (ch.isDigit()) {
                val numStart = index
                while (index < len && (text[index].isLetterOrDigit() || text[index] == '.')) {
                    index++
                }
                spans.add(SpanFactory.obtain(numStart, TextStyle.makeStyle(EditorColorScheme.LITERAL)))
                continue
            }

            // 标点符号与括号
            if (ch in "{}()[]<>=!+-*/&|:;,.") {
                spans.add(SpanFactory.obtain(index, TextStyle.makeStyle(EditorColorScheme.OPERATOR)))
                index++
                continue
            }

            index++
        }

        return IncrementalAnalyzeManager.LineTokenizeResult(LineState(inMultiComment), spans)
    }
}
