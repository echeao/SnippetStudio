package com.example.ui.syntax

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.example.data.model.CodeThemeColors
import java.util.regex.Pattern

object SyntaxHighlighter {

    private val KOTLIN_KEYWORDS = setOf(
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

    private val JS_KEYWORDS = setOf(
        "abstract", "arguments", "await", "boolean", "break", "byte", "case", "catch",
        "char", "class", "const", "continue", "debugger", "default", "delete", "do",
        "double", "else", "enum", "eval", "export", "extends", "false", "final", "finally",
        "float", "for", "function", "goto", "if", "implements", "import", "in", "instanceof",
        "int", "interface", "let", "long", "native", "new", "null", "package", "private",
        "protected", "public", "return", "short", "static", "super", "switch", "synchronized",
        "this", "throw", "throws", "transient", "true", "try", "typeof", "var", "void",
        "volatile", "while", "with", "yield", "async", "from", "of"
    )

    private val PYTHON_KEYWORDS = setOf(
        "False", "None", "True", "and", "as", "assert", "async", "await", "break", "class",
        "continue", "def", "del", "elif", "else", "except", "finally", "for", "from", "global",
        "if", "import", "in", "is", "lambda", "nonlocal", "not", "or", "pass", "raise",
        "return", "try", "while", "with", "yield", "self"
    )

    private val SQL_KEYWORDS = setOf(
        "SELECT", "FROM", "WHERE", "AND", "OR", "NOT", "ORDER", "BY", "GROUP", "HAVING",
        "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "CREATE", "TABLE", "INDEX",
        "DROP", "ALTER", "ADD", "COLUMN", "PRIMARY", "KEY", "FOREIGN", "REFERENCES", "JOIN",
        "INNER", "LEFT", "RIGHT", "OUTER", "ON", "AS", "DISTINCT", "COUNT", "SUM", "AVG",
        "MIN", "MAX", "LIMIT", "OFFSET", "UNION", "ALL", "CASE", "WHEN", "THEN", "ELSE",
        "END", "NULL", "IS", "LIKE", "IN", "BETWEEN", "EXISTS", "AUTOINCREMENT", "DEFAULT"
    )

    private val RUST_KEYWORDS = setOf(
        "as", "break", "const", "continue", "crate", "else", "enum", "extern", "false", "fn",
        "for", "if", "impl", "in", "let", "loop", "match", "mod", "move", "mut", "pub",
        "ref", "return", "self", "Self", "static", "struct", "super", "trait", "true",
        "type", "unsafe", "use", "where", "while", "async", "await", "dyn"
    )

    private val GO_KEYWORDS = setOf(
        "break", "default", "func", "interface", "select", "case", "defer", "go", "map",
        "struct", "chan", "else", "goto", "package", "switch", "const", "fallthrough",
        "if", "range", "type", "continue", "for", "import", "return", "var", "nil", "true", "false"
    )

    private val JAVA_KEYWORDS = setOf(
        "abstract", "assert", "boolean", "break", "byte", "case", "catch", "char", "class",
        "const", "continue", "default", "do", "double", "else", "enum", "extends", "final",
        "finally", "float", "for", "goto", "if", "implements", "import", "instanceof", "int",
        "interface", "long", "native", "new", "package", "private", "protected", "public",
        "return", "short", "static", "strictfp", "super", "switch", "synchronized", "this",
        "throw", "throws", "transient", "try", "void", "volatile", "while", "record",
        "sealed", "permits", "yield", "var", "non-sealed", "true", "false", "null"
    )

    fun highlight(
        code: String,
        language: String,
        theme: CodeThemeColors
    ): AnnotatedString {
        if (code.isEmpty()) return AnnotatedString("")

        return when (language.lowercase()) {
            "html", "xml", "svg" -> highlightHtml(code, theme)
            "markdown", "md" -> highlightMarkdown(code, theme)
            "javascript", "js", "typescript", "ts" -> highlightGenericCode(code, JS_KEYWORDS, theme, true)
            "kotlin", "kt" -> highlightGenericCode(code, KOTLIN_KEYWORDS, theme, true)
            "java" -> highlightGenericCode(code, JAVA_KEYWORDS, theme, true)
            "python", "py" -> highlightPython(code, theme)
            "sql" -> highlightSql(code, theme)
            "rust", "rs" -> highlightGenericCode(code, RUST_KEYWORDS, theme, true)
            "go" -> highlightGenericCode(code, GO_KEYWORDS, theme, true)
            "prompt", "ai" -> highlightPrompt(code, theme)
            "json" -> highlightJson(code, theme)
            "css", "scss" -> highlightCss(code, theme)
            else -> highlightGenericCode(code, KOTLIN_KEYWORDS + JS_KEYWORDS + JAVA_KEYWORDS, theme, false)
        }
    }

    private fun highlightGenericCode(
        code: String,
        keywords: Set<String>,
        theme: CodeThemeColors,
        matchAnnotations: Boolean
    ): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // 1. Comments (single-line & multi-line)
        val commentPattern = Pattern.compile("(//.*?$|/\\*.*?\\*/)", Pattern.MULTILINE or Pattern.DOTALL)
        val commentMatcher = commentPattern.matcher(code)
        while (commentMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    commentMatcher.start(),
                    commentMatcher.end(),
                    SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
                )
            )
        }

        // 2. Strings & template literals
        val stringPattern = Pattern.compile("(\"(?:\\\\\"|[^\"])*\"|'(?:\\\\'|[^'])*'|`[\\s\\S]*?`)")
        val stringMatcher = stringPattern.matcher(code)
        while (stringMatcher.find()) {
            if (!isInsideSpan(stringMatcher.start(), spans)) {
                spans.add(
                    AnnotatedSpan(
                        stringMatcher.start(),
                        stringMatcher.end(),
                        SpanStyle(color = theme.string)
                    )
                )
            }
        }

        // 3. Annotations (@...)
        if (matchAnnotations) {
            val annoPattern = Pattern.compile("(@[a-zA-Z0-9_]+)")
            val annoMatcher = annoPattern.matcher(code)
            while (annoMatcher.find()) {
                if (!isInsideSpan(annoMatcher.start(), spans)) {
                    spans.add(
                        AnnotatedSpan(
                            annoMatcher.start(),
                            annoMatcher.end(),
                            SpanStyle(color = theme.type, fontWeight = FontWeight.SemiBold)
                        )
                    )
                }
            }
        }

        // 4. Numbers
        val numPattern = Pattern.compile("\\b(\\d+(\\.\\d+)?([fFlL]|u|U)?|0x[0-9a-fA-F]+)\\b")
        val numMatcher = numPattern.matcher(code)
        while (numMatcher.find()) {
            if (!isInsideSpan(numMatcher.start(), spans)) {
                spans.add(
                    AnnotatedSpan(
                        numMatcher.start(),
                        numMatcher.end(),
                        SpanStyle(color = theme.number)
                    )
                )
            }
        }

        // 5. Function calls & declarations (name(...))
        val funcPattern = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\s*(?=\\()")
        val funcMatcher = funcPattern.matcher(code)
        while (funcMatcher.find()) {
            val word = funcMatcher.group(1) ?: continue
            val start = funcMatcher.start(1)
            val end = funcMatcher.end(1)
            if (!isInsideSpan(start, spans) && word !in keywords) {
                spans.add(
                    AnnotatedSpan(
                        start,
                        end,
                        SpanStyle(color = theme.function, fontWeight = FontWeight.Medium)
                    )
                )
            }
        }

        // 6. Keywords
        val wordPattern = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\b")
        val wordMatcher = wordPattern.matcher(code)
        while (wordMatcher.find()) {
            val word = wordMatcher.group(1) ?: continue
            val start = wordMatcher.start(1)
            val end = wordMatcher.end(1)
            if (!isInsideSpan(start, spans)) {
                if (word in keywords) {
                    spans.add(
                        AnnotatedSpan(
                            start,
                            end,
                            SpanStyle(color = theme.keyword, fontWeight = FontWeight.Bold)
                        )
                    )
                } else if (word.firstOrNull()?.isUpperCase() == true) {
                    // Type or Class
                    spans.add(
                        AnnotatedSpan(
                            start,
                            end,
                            SpanStyle(color = theme.type)
                        )
                    )
                }
            }
        }

        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun highlightPython(code: String, theme: CodeThemeColors): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // Comments
        val commentPattern = Pattern.compile("(#.*?$)", Pattern.MULTILINE)
        val commentMatcher = commentPattern.matcher(code)
        while (commentMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    commentMatcher.start(),
                    commentMatcher.end(),
                    SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
                )
            )
        }

        // Docstrings & strings
        val stringPattern = Pattern.compile("(\"\"\"[\\s\\S]*?\"\"\"|'''[\\s\\S]*?'''|\"(?:\\\\\"|[^\"])*\"|'(?:\\\\'|[^'])*')")
        val stringMatcher = stringPattern.matcher(code)
        while (stringMatcher.find()) {
            if (!isInsideSpan(stringMatcher.start(), spans)) {
                spans.add(
                    AnnotatedSpan(
                        stringMatcher.start(),
                        stringMatcher.end(),
                        SpanStyle(color = theme.string)
                    )
                )
            }
        }

        // Numbers
        val numPattern = Pattern.compile("\\b(\\d+(\\.\\d+)?)\\b")
        val numMatcher = numPattern.matcher(code)
        while (numMatcher.find()) {
            if (!isInsideSpan(numMatcher.start(), spans)) {
                spans.add(
                    AnnotatedSpan(
                        numMatcher.start(),
                        numMatcher.end(),
                        SpanStyle(color = theme.number)
                    )
                )
            }
        }

        // Keywords & functions
        val wordPattern = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\b")
        val wordMatcher = wordPattern.matcher(code)
        while (wordMatcher.find()) {
            val word = wordMatcher.group(1) ?: continue
            val start = wordMatcher.start(1)
            val end = wordMatcher.end(1)
            if (!isInsideSpan(start, spans)) {
                if (word in PYTHON_KEYWORDS) {
                    spans.add(
                        AnnotatedSpan(
                            start,
                            end,
                            SpanStyle(color = theme.keyword, fontWeight = FontWeight.Bold)
                        )
                    )
                } else if (word.firstOrNull()?.isUpperCase() == true) {
                    spans.add(AnnotatedSpan(start, end, SpanStyle(color = theme.type)))
                }
            }
        }

        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun highlightHtml(code: String, theme: CodeThemeColors): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // Comments <!-- ... -->
        val commentPattern = Pattern.compile("(<!--[\\s\\S]*?-->)")
        val commentMatcher = commentPattern.matcher(code)
        while (commentMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    commentMatcher.start(),
                    commentMatcher.end(),
                    SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
                )
            )
        }

        // Tag brackets & names <tag, </tag, >
        val tagPattern = Pattern.compile("(</?[a-zA-Z0-9-]+|/?>)")
        val tagMatcher = tagPattern.matcher(code)
        while (tagMatcher.find()) {
            if (!isInsideSpan(tagMatcher.start(), spans)) {
                spans.add(
                    AnnotatedSpan(
                        tagMatcher.start(),
                        tagMatcher.end(),
                        SpanStyle(color = theme.tag, fontWeight = FontWeight.SemiBold)
                    )
                )
            }
        }

        // Attributes (name="value")
        val attrPattern = Pattern.compile("([a-zA-Z0-9-_:]+)\\s*=\\s*(\"[^\"]*\"|'[^']*')")
        val attrMatcher = attrPattern.matcher(code)
        while (attrMatcher.find()) {
            val attrNameStart = attrMatcher.start(1)
            val attrNameEnd = attrMatcher.end(1)
            val attrValStart = attrMatcher.start(2)
            val attrValEnd = attrMatcher.end(2)

            if (!isInsideSpan(attrNameStart, spans)) {
                spans.add(AnnotatedSpan(attrNameStart, attrNameEnd, SpanStyle(color = theme.attribute)))
            }
            if (!isInsideSpan(attrValStart, spans)) {
                spans.add(AnnotatedSpan(attrValStart, attrValEnd, SpanStyle(color = theme.string)))
            }
        }

        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun highlightMarkdown(code: String, theme: CodeThemeColors): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // Headers: # ...
        val headerPattern = Pattern.compile("^(#{1,6}\\s+.*?)$", Pattern.MULTILINE)
        val headerMatcher = headerPattern.matcher(code)
        while (headerMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    headerMatcher.start(),
                    headerMatcher.end(),
                    SpanStyle(color = theme.keyword, fontWeight = FontWeight.Bold)
                )
            )
        }

        // Code blocks: ``` ... ```
        val codeBlockPattern = Pattern.compile("(```[\\s\\S]*?```|`[^`]+`)")
        val codeBlockMatcher = codeBlockPattern.matcher(code)
        while (codeBlockMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    codeBlockMatcher.start(),
                    codeBlockMatcher.end(),
                    SpanStyle(color = theme.string, fontFamily = FontFamily.Monospace)
                )
            )
        }

        // Bold **text**
        val boldPattern = Pattern.compile("(\\*\\*.*?\\*\\*|__.*?__)")
        val boldMatcher = boldPattern.matcher(code)
        while (boldMatcher.find()) {
            if (!isInsideSpan(boldMatcher.start(), spans)) {
                spans.add(
                    AnnotatedSpan(
                        boldMatcher.start(),
                        boldMatcher.end(),
                        SpanStyle(color = theme.type, fontWeight = FontWeight.Bold)
                    )
                )
            }
        }

        // Links [title](url)
        val linkPattern = Pattern.compile("\\[([^\\]]+)\\]\\(([^)]+)\\)")
        val linkMatcher = linkPattern.matcher(code)
        while (linkMatcher.find()) {
            if (!isInsideSpan(linkMatcher.start(), spans)) {
                spans.add(
                    AnnotatedSpan(
                        linkMatcher.start(),
                        linkMatcher.end(),
                        SpanStyle(color = theme.function)
                    )
                )
            }
        }

        // List bullets
        val listPattern = Pattern.compile("^(\\s*[-*+]|\\s*\\d+\\.)\\s+", Pattern.MULTILINE)
        val listMatcher = listPattern.matcher(code)
        while (listMatcher.find()) {
            if (!isInsideSpan(listMatcher.start(), spans)) {
                spans.add(
                    AnnotatedSpan(
                        listMatcher.start(),
                        listMatcher.end(),
                        SpanStyle(color = theme.number, fontWeight = FontWeight.Bold)
                    )
                )
            }
        }

        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun highlightSql(code: String, theme: CodeThemeColors): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // Comments -- ...
        val commentPattern = Pattern.compile("(--.*?$|/\\*.*?\\*/)", Pattern.MULTILINE or Pattern.DOTALL)
        val commentMatcher = commentPattern.matcher(code)
        while (commentMatcher.find()) {
            spans.add(AnnotatedSpan(commentMatcher.start(), commentMatcher.end(), SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)))
        }

        // Strings
        val strPattern = Pattern.compile("('(?:''|[^'])*')")
        val strMatcher = strPattern.matcher(code)
        while (strMatcher.find()) {
            if (!isInsideSpan(strMatcher.start(), spans)) {
                spans.add(AnnotatedSpan(strMatcher.start(), strMatcher.end(), SpanStyle(color = theme.string)))
            }
        }

        // Keywords
        val wordPattern = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\b")
        val wordMatcher = wordPattern.matcher(code)
        while (wordMatcher.find()) {
            val word = wordMatcher.group(1)?.uppercase() ?: continue
            val start = wordMatcher.start(1)
            val end = wordMatcher.end(1)
            if (!isInsideSpan(start, spans)) {
                if (word in SQL_KEYWORDS) {
                    spans.add(AnnotatedSpan(start, end, SpanStyle(color = theme.keyword, fontWeight = FontWeight.Bold)))
                }
            }
        }

        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun highlightPrompt(code: String, theme: CodeThemeColors): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // Role / Section directives: Role:, System:, User:, Assistant:, Guidelines:, etc.
        val directivePattern = Pattern.compile("^(#+\\s+.*|Role:|System:|User:|Assistant:|Objective:|Guidelines:|Constraints:|Input:?|Output:?)", Pattern.MULTILINE or Pattern.CASE_INSENSITIVE)
        val directiveMatcher = directivePattern.matcher(code)
        while (directiveMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    directiveMatcher.start(),
                    directiveMatcher.end(),
                    SpanStyle(color = theme.keyword, fontWeight = FontWeight.Bold)
                )
            )
        }

        // Variables / Placeholders: {{var}}, <placeholder>, [param]
        val varPattern = Pattern.compile("(\\{\\{[^}]+\\}\\}|<[a-zA-Z0-9_ -]+>|\\[[a-zA-Z0-9_ -]+\\])")
        val varMatcher = varPattern.matcher(code)
        while (varMatcher.find()) {
            if (!isInsideSpan(varMatcher.start(), spans)) {
                spans.add(AnnotatedSpan(varMatcher.start(), varMatcher.end(), SpanStyle(color = theme.type, fontWeight = FontWeight.SemiBold)))
            }
        }

        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun highlightJson(code: String, theme: CodeThemeColors): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // Keys: "key":
        val keyPattern = Pattern.compile("(\"[^\"]+\")\\s*:")
        val keyMatcher = keyPattern.matcher(code)
        while (keyMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    keyMatcher.start(1),
                    keyMatcher.end(1),
                    SpanStyle(color = theme.keyword, fontWeight = FontWeight.SemiBold)
                )
            )
        }

        // String values: : "value"
        val strPattern = Pattern.compile(":\\s*(\"[^\"]*\")")
        val strMatcher = strPattern.matcher(code)
        while (strMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    strMatcher.start(1),
                    strMatcher.end(1),
                    SpanStyle(color = theme.string)
                )
            )
        }

        // Numbers, booleans, null
        val literalPattern = Pattern.compile("\\b(true|false|null|-?\\d+(\\.\\d+)?)\\b")
        val literalMatcher = literalPattern.matcher(code)
        while (literalMatcher.find()) {
            if (!isInsideSpan(literalMatcher.start(), spans)) {
                val text = literalMatcher.group(1) ?: continue
                val color = if (text in listOf("true", "false", "null")) theme.type else theme.number
                spans.add(AnnotatedSpan(literalMatcher.start(), literalMatcher.end(), SpanStyle(color = color)))
            }
        }

        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun highlightCss(code: String, theme: CodeThemeColors): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // Comments /* ... */
        val commentPattern = Pattern.compile("(/\\*[\\s\\S]*?\\*/)")
        val commentMatcher = commentPattern.matcher(code)
        while (commentMatcher.find()) {
            spans.add(AnnotatedSpan(commentMatcher.start(), commentMatcher.end(), SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)))
        }

        // Properties (e.g. background-color:)
        val propPattern = Pattern.compile("([a-zA-Z0-9-_]+)\\s*:")
        val propMatcher = propPattern.matcher(code)
        while (propMatcher.find()) {
            if (!isInsideSpan(propMatcher.start(1), spans)) {
                spans.add(AnnotatedSpan(propMatcher.start(1), propMatcher.end(1), SpanStyle(color = theme.keyword)))
            }
        }

        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun isInsideSpan(index: Int, spans: List<AnnotatedSpan>): Boolean {
        return spans.any { index >= it.start && index < it.end }
    }

    private fun buildAnnotatedStringFromSpans(
        code: String,
        spans: List<AnnotatedSpan>,
        defaultColor: androidx.compose.ui.graphics.Color
    ): AnnotatedString {
        return buildAnnotatedString {
            append(code)
            addStyle(SpanStyle(color = defaultColor), 0, code.length)
            for (span in spans.sortedBy { it.start }) {
                val start = span.start.coerceIn(0, code.length)
                val end = span.end.coerceIn(0, code.length)
                if (start < end) {
                    addStyle(span.style, start, end)
                }
            }
        }
    }

    private data class AnnotatedSpan(val start: Int, val end: Int, val style: SpanStyle)
}
