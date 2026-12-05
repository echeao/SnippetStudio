package com.aistudio.snippetstudio.ui.syntax

import com.aistudio.snippetstudio.data.model.CodeLanguage
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

/**
 * =========================================================================================
 * 架构分层：算法引擎与语法处理层 (Syntax & Formatting Layer)
 * 模块定位：零外部依赖轻量多语言代码美化与缩进格式化器 (Code Beautifier & Indentation Formatter)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 移动端轻量格式化原则：
 *    - 桌面端常用的 Prettier / clang-format 等工具依赖数十兆的本地二进制或 Node.js 环境，
 *      无法且不适合直接内嵌到 Android 原生应用中；
 *    - 本格式化器完全基于 Android 原生标准库与括号栈计数（Bracket Counter）算法，
 *      针对不同语法形态（大括号语言、JSON 树、HTML/XML 标签闭合、SQL 关键字大写）实现极简重排。
 * 2. 绝对数据安全与无损容灾原则 (Data Integrity Guard)：
 *    - 无论格式化解析过程中遇到任何非预期符号或嵌套异常，统一采取「安全兜底」机制：
 *      返回原始代码，绝对不允许因排版逻辑抛异常而破坏或裁减用户的珍贵代码内容！
 * =========================================================================================
 */
object CodeFormatter {

    /**
     * 根据目标编程语言对代码进行智能格式化
     *
     * @param code 原始代码文本
     * @param language 代码所属语言类型 [CodeLanguage]
     * @param indentSpaces 每次缩进空格数（默认为 4）
     * @return 格式化与规范缩进后的代码
     */
    fun format(code: String, language: CodeLanguage, indentSpaces: Int = 4): String {
        val trimmed = code.trim()
        if (trimmed.isEmpty()) return code

        return try {
            when (language) {
                CodeLanguage.JSON -> formatJson(trimmed, indentSpaces)
                CodeLanguage.HTML -> formatHtml(trimmed, indentSpaces)
                CodeLanguage.CSS -> formatCss(trimmed, indentSpaces)
                CodeLanguage.JAVASCRIPT,
                CodeLanguage.TYPESCRIPT,
                CodeLanguage.KOTLIN,
                CodeLanguage.JAVA -> formatBraceLanguage(trimmed, indentSpaces)
                CodeLanguage.PYTHON -> formatPython(trimmed)
                CodeLanguage.SQL -> formatSql(trimmed, indentSpaces)
                else -> formatBraceLanguage(trimmed, indentSpaces)
            }
        } catch (_: Exception) {
            // 异常时安全回退原始文本，保证绝对不损坏用户代码
            code
        }
    }

    /**
     * JSON 代码格式化
     * 将紧凑/单行 JSON 规范展开为 4 格缩进层级
     */
    fun formatJson(jsonStr: String, indentSpaces: Int = 4): String {
        return try {
            val tokener = JSONTokener(jsonStr)
            when (val obj = tokener.nextValue()) {
                is JSONObject -> obj.toString(indentSpaces)
                is JSONArray -> obj.toString(indentSpaces)
                else -> formatBraceLanguage(normalizeJsonBraces(jsonStr), indentSpaces)
            }
        } catch (_: Exception) {
            formatBraceLanguage(normalizeJsonBraces(jsonStr), indentSpaces)
        }
    }

    private fun normalizeJsonBraces(jsonStr: String): String {
        return jsonStr
            .replace("{", "{\n")
            .replace("}", "\n}")
            .replace("[", "[\n")
            .replace("]", "\n]")
            .replace(",", ",\n")
    }

    /**
     * HTML 标签流格式化
     * 1. 自动在标签边界拆行（支持单行压缩 HTML 拆解）
     * 2. 独立格式化内嵌 <style> 样式块
     * 3. 计算标签嵌套深度并生成标准 4 格阶梯缩进
     */
    fun formatHtml(htmlStr: String, indentSpaces: Int = 4): String {
        val indentUnit = " ".repeat(indentSpaces)
        
        // 1. 预处理：在标签边界插入换行符，将同行多标签拆分为独立行（避免破坏属性内的 >）
        val preSplit = htmlStr
            .replace(Regex(">\\s*<"), ">\n<")
            .replace(Regex("(?i)<style>"), "<style>\n")
            .replace(Regex("(?i)</style>"), "\n</style>")

        val lines = preSplit.lines()
        val sb = StringBuilder()
        var currentIndent = 0
        var inStyle = false
        val styleBuffer = StringBuilder()

        val voidTags = setOf(
            "area", "base", "br", "col", "embed", "hr", "img", "input",
            "link", "meta", "param", "source", "track", "wbr"
        )

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            // 检查是否进入 <style> 样式块
            if (line.startsWith("<style", ignoreCase = true)) {
                sb.append(indentUnit.repeat(currentIndent)).append(line).append("\n")
                if (!line.contains("</style>", ignoreCase = true)) {
                    inStyle = true
                    styleBuffer.clear()
                    currentIndent++
                }
                continue
            }

            // 检查是否退出 </style> 样式块
            if (inStyle && line.startsWith("</style>", ignoreCase = true)) {
                inStyle = false
                // 对 styleBuffer 内收集的 CSS 进行专业格式化并按当前层级缩进
                val formattedCss = formatCss(styleBuffer.toString(), indentSpaces)
                for (cssLine in formattedCss.lines()) {
                    if (cssLine.isNotBlank()) {
                        sb.append(indentUnit.repeat(currentIndent)).append(cssLine).append("\n")
                    }
                }
                currentIndent = (currentIndent - 1).coerceAtLeast(0)
                sb.append(indentUnit.repeat(currentIndent)).append(line).append("\n")
                continue
            }

            // 在 <style> 块内部累加 CSS 内容
            if (inStyle) {
                styleBuffer.append(line).append("\n")
                continue
            }

            // 闭合标签 </tag> 自身层级先行回退
            val isClosingTag = line.startsWith("</") && line.endsWith(">")
            if (isClosingTag) {
                currentIndent = (currentIndent - 1).coerceAtLeast(0)
            }

            // 写入带当前缩进的代码行
            sb.append(indentUnit.repeat(currentIndent)).append(line).append("\n")

            // 判断是否为起始容器标签以递增下一行缩进
            if (!isClosingTag && line.startsWith("<") && line.endsWith(">")) {
                val isDoctype = line.startsWith("<!DOCTYPE", ignoreCase = true)
                val isComment = line.startsWith("<!--")
                val isSelfClosing = line.endsWith("/>")

                val tagNameMatch = Regex("^<([a-zA-Z0-9]+)").find(line)
                val tagName = tagNameMatch?.groupValues?.get(1)?.lowercase() ?: ""
                val isVoidTag = tagName in voidTags
                val isSingleLinePair = tagName.isNotEmpty() && line.contains("</$tagName>", ignoreCase = true)

                if (!isDoctype && !isComment && !isSelfClosing && !isVoidTag && !isSingleLinePair) {
                    currentIndent++
                }
            }
        }

        return sb.toString().trimEnd()
    }

    /**
     * CSS 样式代码美化
     * 将紧凑选择器与 CSS 属性拆行为标准多行阶梯缩进
     */
    fun formatCss(cssStr: String, indentSpaces: Int = 4): String {
        val indentUnit = " ".repeat(indentSpaces)
        
        // 预处理拆行：在大括号与分号后断行
        val normalized = cssStr
            .replace("{", "{\n")
            .replace("}", "\n}\n")
            .replace(";", ";\n")

        val sb = StringBuilder()
        var currentIndent = 0

        for (rawLine in normalized.lines()) {
            val line = rawLine.trim()
            if (line.isEmpty()) continue

            if (line.startsWith("}")) {
                currentIndent = (currentIndent - 1).coerceAtLeast(0)
            }

            sb.append(indentUnit.repeat(currentIndent)).append(line).append("\n")

            if (line.endsWith("{")) {
                currentIndent++
            }
        }

        return sb.toString().trimEnd()
    }

    /**
     * 通用大括号语言（JavaScript, Kotlin, Java, C/C++）格式化
     * 在大括号与语句边界规范分行与阶梯缩进
     */
    fun formatBraceLanguage(code: String, indentSpaces: Int = 4): String {
        val indentUnit = " ".repeat(indentSpaces)
        val sb = StringBuilder()
        val lines = code.lines()
        var currentIndent = 0

        for (rawLine in lines) {
            val line = rawLine.trim()
            if (line.isEmpty()) {
                sb.append("\n")
                continue
            }

            var closeCount = 0
            if (line.startsWith("}") || line.startsWith("]") || line.startsWith(")")) {
                closeCount++
            }

            val renderIndent = (currentIndent - closeCount).coerceAtLeast(0)
            sb.append(indentUnit.repeat(renderIndent)).append(line).append("\n")

            val openBraces = line.count { it == '{' || it == '[' }
            val closeBraces = line.count { it == '}' || it == ']' }
            currentIndent = (currentIndent + openBraces - closeBraces).coerceAtLeast(0)
        }

        return sb.toString().trimEnd()
    }

    /**
     * Python 代码智能清理（移除冗余尾随空白，规范空行）
     */
    private fun formatPython(code: String): String {
        val sb = StringBuilder()
        for (line in code.lines()) {
            sb.append(line.trimEnd()).append("\n")
        }
        return sb.toString().trimEnd()
    }

    /**
     * SQL 语句规范化分行与关键字对齐
     */
    fun formatSql(sqlStr: String, indentSpaces: Int = 4): String {
        val indentUnit = " ".repeat(indentSpaces)
        val keywords = listOf(
            "SELECT", "FROM", "WHERE", "GROUP BY", "ORDER BY", "HAVING",
            "LEFT JOIN", "RIGHT JOIN", "INNER JOIN", "JOIN", "ON", "LIMIT",
            "INSERT INTO", "VALUES", "UPDATE", "SET", "DELETE FROM"
        )

        var formatted = sqlStr.trim()
        for (kw in keywords) {
            val regex = Regex("\\b$kw\\b", RegexOption.IGNORE_CASE)
            formatted = formatted.replace(regex, "\n$kw")
        }

        val sb = StringBuilder()
        var inSubQuery = 0
        for (line in formatted.lines()) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue

            if (trimmed.startsWith(")")) {
                inSubQuery = (inSubQuery - 1).coerceAtLeast(0)
            }

            sb.append(indentUnit.repeat(inSubQuery)).append(trimmed).append("\n")

            if (trimmed.endsWith("(")) {
                inSubQuery++
            }
        }

        return sb.toString().trimEnd()
    }
}
