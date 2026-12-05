package com.aistudio.snippetstudio.ui.syntax

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.aistudio.snippetstudio.data.model.CodeThemeColors
import java.util.Collections
import java.util.LinkedHashMap
import java.util.regex.Pattern

/**
 * =========================================================================================
 * 架构分层：UI 语法解析与文本排版层 (Syntax & Typography Layer)
 * 模块定位：纯 Compose 高性能代码语法高亮引擎 (Pure Compose Syntax Highlighter)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 为什么不使用 WebView 渲染代码？
 *    - 移动端传统高亮方案常依赖嵌一个 WebView 跑 PrismJS / Highlight.js，
 *      但这会造成巨大的内存开销（每个 WebView ~30MB+）、跨进程通讯延迟以及列表惯性滑动时的严重掉帧。
 *    - 本引擎采用 Jetpack Compose 原生 [AnnotatedString]：
 *      直接在文本字符索引范围 [start, end) 上附加 [SpanStyle]（颜色、字重、斜体），
 *      直接交由 Android 原生 Skia / HWUI 硬件加速管线绘制，零额外 View 树层级！
 * 2. 120Hz 满帧渲染与 LRU 缓存设计 (Zero Allocation at 120Hz)：
 *    - 正则表达式分词与字符串区间切片如果发生在每一帧重组中，会导致频繁的堆内存分配与 GC 停顿；
 *    - 通过维护一个固定容量（256）的 [LinkedHashMap] 基于访问顺序（access-order）的 LRU 缓存池，
 *      结合 [HighlightKey]（哈希与长度复合键），使得列表上下飞速惯性滑动时直接命中缓存，
 *      达成每帧 0ms 极速复用。
 * =========================================================================================
 */
object SyntaxHighlighter {

    // ==========================================
    // 1. 高性能多级高亮结果 LRU 缓存 (最大缓存 256 个片段/预览)
    // 采用基元复合数据键，彻底消除每次查找字符串拼接分配开销
    // ==========================================
    private data class HighlightKey(
        val language: String,
        val themeHash: Int,
        val codeHash: Int,
        val codeLength: Int
    )

    private val highlightCache: MutableMap<HighlightKey, AnnotatedString> = Collections.synchronizedMap(
        object : LinkedHashMap<HighlightKey, AnnotatedString>(128, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<HighlightKey, AnnotatedString>?): Boolean {
                return size > 256
            }
        }
    )

    // ==========================================
    // 2. 各编程语言关键字集合 (常量化)
    // ==========================================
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

    // ==========================================
    // 3. 静态预编译正则表达式 (消除运行时动态编译)
    // ==========================================
    private val PATTERN_GENERIC_COMMENT = Pattern.compile("(//.*?$|/\\*.*?\\*/)", Pattern.MULTILINE or Pattern.DOTALL)
    private val PATTERN_GENERIC_STRING = Pattern.compile("(\"(?:\\\\\"|[^\"])*\"|'(?:\\\\'|[^'])*'|`[\\s\\S]*?`)")
    private val PATTERN_ANNOTATION = Pattern.compile("(@[a-zA-Z0-9_]+)")
    private val PATTERN_NUMBER = Pattern.compile("\\b(\\d+(\\.\\d+)?([fFlL]|u|U)?|0x[0-9a-fA-F]+)\\b")
    private val PATTERN_FUNC_CALL = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\s*(?=\\()")
    private val PATTERN_WORD = Pattern.compile("\\b([a-zA-Z_][a-zA-Z0-9_]*)\\b")

    private val PATTERN_PYTHON_COMMENT = Pattern.compile("(#.*?$)", Pattern.MULTILINE)
    private val PATTERN_PYTHON_STRING = Pattern.compile("(\"\"\"[\\s\\S]*?\"\"\"|'''[\\s\\S]*?'''|\"(?:\\\\\"|[^\"])*\"|'(?:\\\\'|[^'])*')")
    private val PATTERN_PYTHON_NUMBER = Pattern.compile("\\b(\\d+(\\.\\d+)?)\\b")

    private val PATTERN_HTML_COMMENT = Pattern.compile("(<!--[\\s\\S]*?-->)")
    private val PATTERN_HTML_TAG = Pattern.compile("(</?[a-zA-Z0-9-]+|/?>)")
    private val PATTERN_HTML_ATTR = Pattern.compile("([a-zA-Z0-9-_:]+)\\s*=\\s*(\"[^\"]*\"|'[^']*')")

    private val PATTERN_MD_HEADER = Pattern.compile("^(#{1,6}\\s+.*?)$", Pattern.MULTILINE)
    private val PATTERN_MD_CODE = Pattern.compile("(```[\\s\\S]*?```|`[^`]+`)")
    private val PATTERN_MD_BOLD = Pattern.compile("(\\*\\*.*?\\*\\*|__.*?__)")
    private val PATTERN_MD_LINK = Pattern.compile("\\[([^\\]]+)\\]\\(([^)]+)\\)")
    private val PATTERN_MD_LIST = Pattern.compile("^(\\s*[-*+]|\\s*\\d+\\.)\\s+", Pattern.MULTILINE)

    private val PATTERN_SQL_COMMENT = Pattern.compile("(--.*?$|/\\*.*?\\*/)", Pattern.MULTILINE or Pattern.DOTALL)
    private val PATTERN_SQL_STRING = Pattern.compile("('(?:''|[^'])*')")

    private val PATTERN_PROMPT_DIRECTIVE = Pattern.compile("^(#+\\s+.*|Role:|System:|User:|Assistant:|Objective:|Guidelines:|Constraints:|Input:?|Output:?)", Pattern.MULTILINE or Pattern.CASE_INSENSITIVE)
    private val PATTERN_PROMPT_VAR = Pattern.compile("(\\{\\{[^}]+\\}\\}|<[a-zA-Z0-9_ -]+>|\\[[a-zA-Z0-9_ -]+\\])")

    private val PATTERN_JSON_KEY = Pattern.compile("(\"[^\"]+\")\\s*:")
    private val PATTERN_JSON_STR = Pattern.compile(":\\s*(\"[^\"]*\")")
    private val PATTERN_JSON_LITERAL = Pattern.compile("\\b(true|false|null|-?\\d+(\\.\\d+)?)\\b")

    private val PATTERN_CSS_COMMENT = Pattern.compile("(/\\*[\\s\\S]*?\\*/)")
    private val PATTERN_CSS_PROP = Pattern.compile("([a-zA-Z0-9-_]+)\\s*:")

    /**
     * 对代码文本进行语法高亮分析并生成带样式的 AnnotatedString
     * 自动查验与写入 LRU 缓存
     */
    fun highlight(
        code: String,
        language: String,
        theme: CodeThemeColors
    ): AnnotatedString {
        // 步骤 1：空文本快速旁路，避免无效的分词与缓存查找
        if (code.isEmpty()) return AnnotatedString("")

        // 步骤 2：构造唯一复合缓存键（采用语言小写、主题 Hash、代码正文 Hash、代码长度四个基元字段，
        // 彻底杜绝使用字符串拼接如 "${lang}_${hash}" 产生的临时堆内存分配开销，保障 120Hz 惯性滑动 0 GC 暂停）
        val cacheKey = HighlightKey(
            language = language.lowercase(),
            themeHash = theme.hashCode(),
            codeHash = code.hashCode(),
            codeLength = code.length
        )
        // 步骤 3：探测 LRU 缓存池
        val cached = highlightCache[cacheKey]
        if (cached != null) {
            return cached
        }

        // 步骤 4：缓存未命中，根据编程语言类型分发进入对应的专用语法着色器
        val result = when (language.lowercase()) {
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

        // 步骤 5：将分析完成的高亮样式树存入 LRU 缓存池（容量超 256 时自动淘汰最久未访问条目）
        highlightCache[cacheKey] = result
        return result
    }

    /**
     * 清理所有高亮缓存（例如在主题批量切换或内存紧张时调用）
     */
    fun clearCache() {
        highlightCache.clear()
    }

    private fun highlightGenericCode(
        code: String,
        keywords: Set<String>,
        theme: CodeThemeColors,
        matchAnnotations: Boolean
    ): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // 步骤 1：优先扫描匹配注释（单行 // 与多行块级注释）
        // 原理：注释享有最高语法优先权，注释内部即便包含关键字或字符串引号也绝不能被次级高亮拆散
        val commentMatcher = PATTERN_GENERIC_COMMENT.matcher(code)
        while (commentMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    commentMatcher.start(),
                    commentMatcher.end(),
                    SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
                )
            )
        }

        // 步骤 2：扫描字符串与模版字面量（双引号、单引号、反引号）
        // 关键防御：调用 isInsideSpan 检查当前字符串起始位置是否已落在注释内部，若是则跳过
        val stringMatcher = PATTERN_GENERIC_STRING.matcher(code)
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

        // 步骤 3：扫描注解（如 Kotlin 的 @Composable, @OptIn 等）
        if (matchAnnotations) {
            val annoMatcher = PATTERN_ANNOTATION.matcher(code)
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

        // 步骤 4：扫描十进制、浮点数与十六进制数字字面量
        val numMatcher = PATTERN_NUMBER.matcher(code)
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

        // 步骤 5：扫描函数调用与声明（利用正向预查零宽断言匹配紧跟括号的标识符）
        val funcMatcher = PATTERN_FUNC_CALL.matcher(code)
        while (funcMatcher.find()) {
            val word = funcMatcher.group(1) ?: continue
            val start = funcMatcher.start(1)
            val end = funcMatcher.end(1)
            // 函数名不得与语言保留关键字冲突（例如 if (true) 这里的 if 不能被误认成函数）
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

        // 步骤 6：扫描保留关键字与首字母大写的类型/类名
        val wordMatcher = PATTERN_WORD.matcher(code)
        while (wordMatcher.find()) {
            val word = wordMatcher.group(1) ?: continue
            val start = wordMatcher.start(1)
            val end = wordMatcher.end(1)
            if (!isInsideSpan(start, spans)) {
                if (word in keywords) {
                    // 步骤 6.1：匹配保留关键字（加粗并使用主题关键字色）
                    spans.add(
                        AnnotatedSpan(
                            start,
                            end,
                            SpanStyle(color = theme.keyword, fontWeight = FontWeight.Bold)
                        )
                    )
                } else if (word.firstOrNull()?.isUpperCase() == true) {
                    // 步骤 6.2：根据大驼峰约定匹配类名、接口或泛型类型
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

        // 步骤 7：调用底层渲染装配器，输出 Compose 原生带样式的 AnnotatedString
        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun highlightPython(code: String, theme: CodeThemeColors): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // 1. 注释
        val commentMatcher = PATTERN_PYTHON_COMMENT.matcher(code)
        while (commentMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    commentMatcher.start(),
                    commentMatcher.end(),
                    SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
                )
            )
        }

        // 2. 多行与单行字符串
        val stringMatcher = PATTERN_PYTHON_STRING.matcher(code)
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

        // 3. 数字
        val numMatcher = PATTERN_PYTHON_NUMBER.matcher(code)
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

        // 4. 关键字与函数/类型
        val wordMatcher = PATTERN_WORD.matcher(code)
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

        // 1. HTML 注释
        val commentMatcher = PATTERN_HTML_COMMENT.matcher(code)
        while (commentMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    commentMatcher.start(),
                    commentMatcher.end(),
                    SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)
                )
            )
        }

        // 2. 标签名称
        val tagMatcher = PATTERN_HTML_TAG.matcher(code)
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

        // 3. 属性名与属性值
        val attrMatcher = PATTERN_HTML_ATTR.matcher(code)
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

        // 1. 标题
        val headerMatcher = PATTERN_MD_HEADER.matcher(code)
        while (headerMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    headerMatcher.start(),
                    headerMatcher.end(),
                    SpanStyle(color = theme.keyword, fontWeight = FontWeight.Bold)
                )
            )
        }

        // 2. 代码块
        val codeBlockMatcher = PATTERN_MD_CODE.matcher(code)
        while (codeBlockMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    codeBlockMatcher.start(),
                    codeBlockMatcher.end(),
                    SpanStyle(color = theme.string, fontFamily = FontFamily.Monospace)
                )
            )
        }

        // 3. 粗体
        val boldMatcher = PATTERN_MD_BOLD.matcher(code)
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

        // 4. 链接
        val linkMatcher = PATTERN_MD_LINK.matcher(code)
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

        // 5. 列表符号
        val listMatcher = PATTERN_MD_LIST.matcher(code)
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

        // 1. 注释
        val commentMatcher = PATTERN_SQL_COMMENT.matcher(code)
        while (commentMatcher.find()) {
            spans.add(AnnotatedSpan(commentMatcher.start(), commentMatcher.end(), SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)))
        }

        // 2. 字符串
        val strMatcher = PATTERN_SQL_STRING.matcher(code)
        while (strMatcher.find()) {
            if (!isInsideSpan(strMatcher.start(), spans)) {
                spans.add(AnnotatedSpan(strMatcher.start(), strMatcher.end(), SpanStyle(color = theme.string)))
            }
        }

        // 3. 关键字
        val wordMatcher = PATTERN_WORD.matcher(code)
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

        // 1. Prompt 指令角色前缀
        val directiveMatcher = PATTERN_PROMPT_DIRECTIVE.matcher(code)
        while (directiveMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    directiveMatcher.start(),
                    directiveMatcher.end(),
                    SpanStyle(color = theme.keyword, fontWeight = FontWeight.Bold)
                )
            )
        }

        // 2. 插值占位变量 {{var}}, <tag>, [param]
        val varMatcher = PATTERN_PROMPT_VAR.matcher(code)
        while (varMatcher.find()) {
            if (!isInsideSpan(varMatcher.start(), spans)) {
                spans.add(AnnotatedSpan(varMatcher.start(), varMatcher.end(), SpanStyle(color = theme.type, fontWeight = FontWeight.SemiBold)))
            }
        }

        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun highlightJson(code: String, theme: CodeThemeColors): AnnotatedString {
        val spans = mutableListOf<AnnotatedSpan>()

        // 1. 属性名
        val keyMatcher = PATTERN_JSON_KEY.matcher(code)
        while (keyMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    keyMatcher.start(1),
                    keyMatcher.end(1),
                    SpanStyle(color = theme.keyword, fontWeight = FontWeight.SemiBold)
                )
            )
        }

        // 2. 属性值字符串
        val strMatcher = PATTERN_JSON_STR.matcher(code)
        while (strMatcher.find()) {
            spans.add(
                AnnotatedSpan(
                    strMatcher.start(1),
                    strMatcher.end(1),
                    SpanStyle(color = theme.string)
                )
            )
        }

        // 3. 字面量
        val literalMatcher = PATTERN_JSON_LITERAL.matcher(code)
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

        // 1. 注释
        val commentMatcher = PATTERN_CSS_COMMENT.matcher(code)
        while (commentMatcher.find()) {
            spans.add(AnnotatedSpan(commentMatcher.start(), commentMatcher.end(), SpanStyle(color = theme.comment, fontStyle = FontStyle.Italic)))
        }

        // 2. CSS 属性
        val propMatcher = PATTERN_CSS_PROP.matcher(code)
        while (propMatcher.find()) {
            if (!isInsideSpan(propMatcher.start(1), spans)) {
                spans.add(AnnotatedSpan(propMatcher.start(1), propMatcher.end(1), SpanStyle(color = theme.keyword)))
            }
        }

        return buildAnnotatedStringFromSpans(code, spans, theme.foreground)
    }

    private fun isInsideSpan(index: Int, spans: List<AnnotatedSpan>): Boolean {
        // 步骤 1：倒序遍历区间（时间局部性优化）
        // 原理：后扫描出的注解、字符串或关键字通常位于文本后方，逆序遍历可在 O(1) 首次循环中高概率直接击中，极大缩短扫描判定链
        for (i in spans.indices.reversed()) {
            val span = spans[i]
            // 步骤 2：左闭右开区间判定 [start, end)
            if (index >= span.start && index < span.end) {
                return true
            }
        }
        return false
    }

    private fun buildAnnotatedStringFromSpans(
        code: String,
        spans: MutableList<AnnotatedSpan>,
        defaultColor: androidx.compose.ui.graphics.Color
    ): AnnotatedString {
        // 步骤 1：按照字符起始索引升序排列，确保底层 Skia 文本排版引擎按顺序应用 Span
        spans.sortBy { it.start }
        return buildAnnotatedString {
            // 步骤 2：附加全量原始代码纯文本
            append(code)
            // 步骤 3：为整个字符串应用默认前景色（根据当前 Light/Dark/OLED 主题前景色渲染）
            addStyle(SpanStyle(color = defaultColor), 0, code.length)
            val spanCount = spans.size
            // 步骤 4：循环遍历所有 Span 区间并应用高亮样式
            for (i in 0 until spanCount) {
                val span = spans[i]
                // 步骤 4.1：区间安全约束，防止正则越界引发 StringIndexOutOfBoundsException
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
