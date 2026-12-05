package com.aistudio.snippetstudio.ui.components.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgLight
import com.aistudio.snippetstudio.ui.theme.PureOledBlack
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics

// =========================================================================================
// 架构分层：UI 组件层 (UI Presentation Component)
// 模块定位：轻量级 Compose 原生 Markdown 解析器与渲染组件 (Markdown Renderer)
//
// 【设计要旨】：
// 1. 零外部依赖：纯手写 Block 级行扫描状态机 + Inline 级 AnnotatedString 构建器；
// 2. 性能安全：只在 Success 状态一次性全量解析，Streaming 阶段保持纯文本；
// 3. 语法子集：标题(H1-H3)、加粗、斜体、行内代码、围栏代码块、无序/有序列表；
// 4. 边界规则（明确不支持以降低复杂度）：
//    - 不支持嵌套列表（第一期）
//    - 不支持列表内围栏代码块
//    - 不完整标记（如 **未闭合 ）一律 fallback 为纯文本
//    - 代码块内文本不做任何 Markdown 解析
// =========================================================================================

// ──────────────────────────────────────────────────
// 第一部分：Markdown AST 数据模型
// ──────────────────────────────────────────────────

/**
 * Markdown 文档的 Block 级基本节点
 * 每个 Block 代表文档中一个独立的结构单元（段落、标题、代码块、列表等）
 */
@Immutable
sealed class MarkdownBlock {
    /** 普通文本段落（可包含行内样式：加粗/斜体/行内代码） */
    data class Paragraph(val text: String) : MarkdownBlock()

    /** 标题（H1-H3） */
    data class Heading(val level: Int, val text: String) : MarkdownBlock()

    /** 围栏代码块（含可选的语言标签与纯代码正文） */
    data class CodeBlock(val language: String, val code: String) : MarkdownBlock()

    /** 无序列表（每个条目为纯文本，支持行内样式） */
    data class UnorderedList(val items: List<String>) : MarkdownBlock()

    /** 有序列表（每个条目为纯文本，支持行内样式） */
    data class OrderedList(val items: List<String>) : MarkdownBlock()

    /** 数据表格（含表头列与数据行矩阵，单元格支持行内样式） */
    data class Table(
        val headers: List<String>,
        val rows: List<List<String>>
    ) : MarkdownBlock()
}

// ──────────────────────────────────────────────────
// 第二部分：Block 级行扫描状态机解析器
// ──────────────────────────────────────────────────

/**
 * 将原始 Markdown 文本解析为 Block 级节点列表
 *
 * 采用逐行扫描的有限状态机架构：
 * - 正常模式：按行识别标题、列表前缀、围栏开启标记、空行段落分隔
 * - 代码块模式：遇到围栏开启后进入，直到遇到对应的闭合标记，内部文本不做任何解析
 *
 * @param markdown 原始 Markdown 文本
 * @return 按出现顺序排列的 Block 节点列表
 */
fun parseMarkdown(markdown: String): List<MarkdownBlock> {
    val blocks = mutableListOf<MarkdownBlock>()
    val lines = markdown.lines()

    // 状态变量
    var inCodeBlock = false            // 当前是否处于围栏代码块内部
    var codeLanguage = ""              // 当前代码块的语言标签
    val codeLines = mutableListOf<String>()  // 当前代码块累积的行内容

    // 段落/列表/表格累积缓冲区
    val paragraphBuffer = mutableListOf<String>()  // 当前段落累积的行
    var listItems = mutableListOf<String>()          // 当前列表累积的条目
    var isOrderedList = false                        // 当前列表是否为有序列表
    val tableLines = mutableListOf<String>()         // 当前表格累积的行

    // 辅助函数：将段落缓冲区刷出为 Paragraph Block
    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            val text = paragraphBuffer.joinToString("\n").trim()
            if (text.isNotBlank()) {
                blocks.add(MarkdownBlock.Paragraph(text))
            }
            paragraphBuffer.clear()
        }
    }

    // 辅助函数：将列表缓冲区刷出为 List Block
    fun flushList() {
        if (listItems.isNotEmpty()) {
            if (isOrderedList) {
                blocks.add(MarkdownBlock.OrderedList(listItems.toList()))
            } else {
                blocks.add(MarkdownBlock.UnorderedList(listItems.toList()))
            }
            listItems = mutableListOf()
        }
    }

    // 辅助函数：将表格缓冲区刷出为 Table Block
    fun flushTable() {
        if (tableLines.size >= 2) {
            val firstLine = tableLines[0]
            val secondLine = tableLines[1]
            val isSecondDivider = secondLine.trim().let {
                it.startsWith("|") && it.contains("-") && it.replace(Regex("[|\\-\\s:]"), "").isEmpty()
            }
            fun parseCells(rowLine: String): List<String> {
                val clean = rowLine.trim().removePrefix("|").removeSuffix("|")
                return clean.split("|").map { it.trim() }
            }
            if (isSecondDivider) {
                val headers = parseCells(firstLine)
                val rows = tableLines.drop(2).map { parseCells(it) }
                if (headers.isNotEmpty()) {
                    blocks.add(MarkdownBlock.Table(headers = headers, rows = rows))
                }
            } else {
                tableLines.forEach { paragraphBuffer.add(it) }
                flushParagraph()
            }
        } else if (tableLines.isNotEmpty()) {
            tableLines.forEach { paragraphBuffer.add(it) }
            flushParagraph()
        }
        tableLines.clear()
    }

    for (line in lines) {
        // 状态一：代码块模式 — 只检测闭合标记
        if (inCodeBlock) {
            if (line.trimStart().startsWith("```")) {
                // 围栏闭合：刷出代码块
                blocks.add(
                    MarkdownBlock.CodeBlock(
                        language = codeLanguage,
                        code = codeLines.joinToString("\n").trimEnd()
                    )
                )
                codeLines.clear()
                inCodeBlock = false
            } else {
                codeLines.add(line)
            }
            continue
        }

        // 状态二：正常模式 — 逐行识别

        val trimmed = line.trimStart()

        // 2a. 表格行检测（以 | 开头且以 | 结尾）
        if (trimmed.startsWith("|") && trimmed.endsWith("|")) {
            flushParagraph()
            flushList()
            tableLines.add(trimmed)
            continue
        } else if (tableLines.isNotEmpty()) {
            flushTable()
        }

        // 2b. 围栏代码块开启 ```language
        if (trimmed.startsWith("```")) {
            flushParagraph()
            flushList()
            inCodeBlock = true
            codeLanguage = trimmed.removePrefix("```").trim()
            continue
        }

        // 2c. 标题行 # / ## / ###
        val headingMatch = HEADING_REGEX.matchEntire(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            flushList()
            val level = headingMatch.groups[1]!!.value.length.coerceIn(1, 3)
            val text = headingMatch.groups[2]!!.value.trim()
            blocks.add(MarkdownBlock.Heading(level, text))
            continue
        }

        // 2d. 无序列表条目 - / * / +
        val unorderedMatch = UNORDERED_LIST_REGEX.matchEntire(trimmed)
        if (unorderedMatch != null) {
            flushParagraph()
            // 如果之前是有序列表，先刷出
            if (listItems.isNotEmpty() && isOrderedList) {
                flushList()
            }
            isOrderedList = false
            listItems.add(unorderedMatch.groups[1]!!.value.trim())
            continue
        }

        // 2e. 有序列表条目 1. / 2.
        val orderedMatch = ORDERED_LIST_REGEX.matchEntire(trimmed)
        if (orderedMatch != null) {
            flushParagraph()
            // 如果之前是无序列表，先刷出
            if (listItems.isNotEmpty() && !isOrderedList) {
                flushList()
            }
            isOrderedList = true
            listItems.add(orderedMatch.groups[1]!!.value.trim())
            continue
        }

        // 2f. 空行 — 段落分隔符
        if (trimmed.isBlank()) {
            flushParagraph()
            flushList()
            continue
        }

        // 2g. 普通文本行 — 累积到段落缓冲区
        // 先将前面的列表刷出（列表后跟文本表示列表结束）
        flushList()
        paragraphBuffer.add(trimmed)
    }

    // 扫描结束后刷出残留缓冲
    if (inCodeBlock && codeLines.isNotEmpty()) {
        // 未闭合的代码块 — graceful fallback：仍然作为代码块输出
        blocks.add(
            MarkdownBlock.CodeBlock(
                language = codeLanguage,
                code = codeLines.joinToString("\n").trimEnd()
            )
        )
    }
    flushTable()
    flushParagraph()
    flushList()

    return blocks
}

/** 标题行正则：匹配 1~3 个 # 后跟空格和文本 */
private val HEADING_REGEX = Regex("^(#{1,3})\\s+(.+)$")

/** 无序列表正则：匹配 - / * / + 前缀 */
private val UNORDERED_LIST_REGEX = Regex("^[-*+]\\s+(.+)$")

/** 有序列表正则：匹配数字. 前缀 */
private val ORDERED_LIST_REGEX = Regex("^\\d+\\.\\s+(.+)$")

// ──────────────────────────────────────────────────
// 第三部分：Inline 级 AnnotatedString 构建器
// ──────────────────────────────────────────────────

/**
 * 将包含行内 Markdown 样式的文本转换为 Compose AnnotatedString
 *
 * 支持的行内样式：
 * - `**加粗**` → FontWeight.Bold
 * - `*斜体*` → FontStyle.Italic
 * - `` `行内代码` `` → Monospace + 背景色
 *
 * 解析顺序：行内代码 > 加粗 > 斜体（优先级从高到低）
 * 不完整标记自动 fallback 为纯文本
 *
 * @param text 包含行内 Markdown 样式的原始文本
 * @param baseColor 正文基础颜色
 * @param codeBackground 行内代码背景颜色
 */
@Composable
fun buildInlineMarkdown(
    text: String,
    baseColor: Color,
    codeBackground: Color
): AnnotatedString {
    return remember(text, baseColor, codeBackground) {
        buildAnnotatedString {
            var i = 0
            while (i < text.length) {
                when {
                    // 行内代码 `code`
                    text[i] == '`' && !text.isEscaped(i) -> {
                        val closeIdx = text.indexOf('`', i + 1)
                        if (closeIdx != -1) {
                            withStyle(
                                SpanStyle(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    background = codeBackground,
                                    color = baseColor
                                )
                            ) {
                                // 行内代码前后各加一个细空格提升可读性
                                append(" ${text.substring(i + 1, closeIdx)} ")
                            }
                            i = closeIdx + 1
                        } else {
                            // 未闭合 — fallback 为普通字符
                            append(text[i])
                            i++
                        }
                    }

                    // 加粗 **bold**
                    text.startsWith("**", i) && !text.isEscaped(i) -> {
                        val closeIdx = text.indexOf("**", i + 2)
                        if (closeIdx != -1) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor)) {
                                append(text.substring(i + 2, closeIdx))
                            }
                            i = closeIdx + 2
                        } else {
                            // 未闭合 — 输出原始 **
                            append("**")
                            i += 2
                        }
                    }

                    // 斜体 *italic*（必须排在加粗之后判断）
                    text[i] == '*' && !text.isEscaped(i) -> {
                        val closeIdx = text.indexOf('*', i + 1)
                        if (closeIdx != -1 && closeIdx > i + 1) {
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = baseColor)) {
                                append(text.substring(i + 1, closeIdx))
                            }
                            i = closeIdx + 1
                        } else {
                            append(text[i])
                            i++
                        }
                    }

                    // 普通字符
                    else -> {
                        append(text[i])
                        i++
                    }
                }
            }
        }
    }
}

/**
 * 辅助扩展：检查指定位置的字符是否被反斜杠转义
 */
private fun String.isEscaped(index: Int): Boolean {
    return index > 0 && this[index - 1] == '\\'
}

// ──────────────────────────────────────────────────
// 第四部分：@Composable 渲染组件
// ──────────────────────────────────────────────────

/**
 * Markdown 富文本渲染组件
 *
 * 将解析后的 MarkdownBlock 列表渲染为原生 Compose UI。
 * 组件本身**不持有滚动状态**，由外部容器管理滚动，
 * 为第二期气泡流嵌入预留扩展性。
 *
 * @param markdownText 原始 Markdown 文本（内部自动缓存解析结果）
 * @param onCopyCode 复制代码块回调
 * @param onInsertCode 插入代码块到编辑器光标处回调
 * @param onReviewCode 审阅替换代码块回调（呼起 Diff 弹窗）
 * @param modifier 外部传入的 Modifier
 */
@Composable
fun MarkdownContent(
    markdownText: String,
    onCopyCode: (code: String) -> Unit,
    onInsertCode: (code: String) -> Unit,
    onReviewCode: (code: String) -> Unit,
    modifier: Modifier = Modifier,
    onToast: ((String) -> Unit)? = null
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val textColor = MaterialTheme.colorScheme.onSurface
    val accentColor = MaterialTheme.colorScheme.primary
    val inlineCodeBg = if (isDark) HyperNoteSearchBgDark else HyperNoteSearchBgLight
    val codeBlockBg = if (isDark) PureOledBlack else HyperNoteSubtleBgLight

    // 缓存解析结果：只在 markdownText 变化时重新解析
    val blocks = remember(markdownText) { parseMarkdown(markdownText) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (block in blocks) {
            when (block) {
                is MarkdownBlock.Heading -> {
                    val fontSize = when (block.level) {
                        1 -> 18.sp
                        2 -> 16.sp
                        else -> 14.5.sp
                    }
                    Text(
                        text = block.text,
                        fontSize = fontSize,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        lineHeight = fontSize * 1.4f
                    )
                }

                is MarkdownBlock.Paragraph -> {
                    Text(
                        text = buildInlineMarkdown(block.text, textColor, inlineCodeBg),
                        fontSize = 13.sp,
                        lineHeight = 20.sp,
                        color = textColor
                    )
                }

                is MarkdownBlock.CodeBlock -> {
                    CodeBlockPanel(
                        language = block.language,
                        code = block.code,
                        backgroundColor = codeBlockBg,
                        isDark = isDark,
                        onCopy = { onCopyCode(block.code) },
                        onInsert = { onInsertCode(block.code) },
                        onReview = { onReviewCode(block.code) },
                        onToast = onToast
                    )
                }

                is MarkdownBlock.UnorderedList -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for (item in block.items) {
                            Row(modifier = Modifier.padding(start = 8.dp)) {
                                Text(
                                    text = "•",
                                    fontSize = 13.sp,
                                    color = accentColor,
                                    modifier = Modifier.width(16.dp)
                                )
                                Text(
                                    text = buildInlineMarkdown(item, textColor, inlineCodeBg),
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = textColor
                                )
                            }
                        }
                    }
                }

                is MarkdownBlock.OrderedList -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        for ((index, item) in block.items.withIndex()) {
                            Row(modifier = Modifier.padding(start = 8.dp)) {
                                Text(
                                    text = "${index + 1}.",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = accentColor,
                                    modifier = Modifier.width(20.dp)
                                )
                                Text(
                                    text = buildInlineMarkdown(item, textColor, inlineCodeBg),
                                    fontSize = 13.sp,
                                    lineHeight = 20.sp,
                                    color = textColor
                                )
                            }
                        }
                    }
                }

                is MarkdownBlock.Table -> {
                    MarkdownTable(
                        table = block,
                        textColor = textColor,
                        inlineCodeBg = inlineCodeBg,
                        isDark = isDark
                    )
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────
// 第五部分（追加）：原生轻量表格渲染组件
// ──────────────────────────────────────────────────

/**
 * 原生 Markdown 数据表格组件
 *
 * 将结构化的 Table Block 渲染为带精致微晶边框、表头加权背景与行内富文本的高级数据表。
 * 支持横向滚动避免多列文本挤压换行。
 *
 * @param table 解析得到的表格数据实体
 * @param textColor 基础正文颜色
 * @param inlineCodeBg 行内代码块底色
 * @param isDark 是否处于暗色主题
 * @param modifier 外部修饰符
 */
@Composable
fun MarkdownTable(
    table: MarkdownBlock.Table,
    textColor: Color,
    inlineCodeBg: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isDark) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.08f)
    val headerBg = if (isDark) Color.White.copy(alpha = 0.07f) else HyperNoteSearchBgLight
    val tableBg = if (isDark) HyperNoteSubtleBgDark else HyperNoteSubtleBgLight
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(tableBg)
            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
            .horizontalScroll(rememberScrollState())
    ) {
        // 1. 表头行
        Row(
            modifier = Modifier
                .background(headerBg)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            table.headers.forEachIndexed { index, header ->
                Box(
                    modifier = Modifier
                        .widthIn(min = 90.dp, max = 240.dp)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = header,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor
                    )
                }
            }
        }

        // 2. 数据行
        table.rows.forEachIndexed { rowIndex, row ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(dividerColor)
            )
            Row(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEachIndexed { colIndex, cell ->
                    Box(
                        modifier = Modifier
                            .widthIn(min = 90.dp, max = 240.dp)
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = buildInlineMarkdown(cell, textColor, inlineCodeBg),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp,
                            color = textColor
                        )
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────
// 第五部分：独立代码块面板组件
// ──────────────────────────────────────────────────

/**
 * 代码块独立面板
 *
 * 渲染围栏代码块为带语言标签和操作按钮的专业代码面板。
 * 操作按钮采用纯图标（无文字）避免窄屏溢出。
 *
 * 布局结构：
 * ┌──────────────────────────────────────┐
 * │ Kotlin                    📋 ⬇️ 🔄  │  ← 语言标签 + 纯图标操作按钮
 * ├──────────────────────────────────────┤
 * │ fun hello() {                        │
 * │     println("Hello")                 │  ← Monospace 等宽代码区
 * │ }                                    │
 * └──────────────────────────────────────┘
 *
 * @param language 代码块声明的编程语言标签
 * @param code 纯代码正文
 * @param backgroundColor 面板背景色
 * @param isDark 是否暗色主题
 * @param onCopy 复制代码回调
 * @param onInsert 插入到光标处回调
 * @param onReview 审阅替换回调
 */
@Composable
fun CodeBlockPanel(
    language: String,
    code: String,
    backgroundColor: Color,
    isDark: Boolean,
    onCopy: () -> Unit,
    onInsert: () -> Unit,
    onReview: () -> Unit,
    onToast: ((String) -> Unit)? = null
) {
    val haptics = rememberAppHaptics()
    val context = LocalContext.current
    val accentColor = MaterialTheme.colorScheme.primary
    val borderColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(backgroundColor)
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
    ) {
        // 顶部操作栏：语言标签 + 纯图标按钮
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 语言标签
            Text(
                text = language.ifBlank { "code" },
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = accentColor,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(accentColor.copy(alpha = 0.12f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )

            // 纯图标操作按钮组（紧凑排列，避免窄屏溢出）
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                // 复制
                IconButton(
                    onClick = {
                        haptics.confirm()
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Code", code)
                        clipboard.setPrimaryClip(clip)
                        onToast?.invoke("已复制代码") ?: Toast.makeText(context, "已复制代码", Toast.LENGTH_SHORT).show()
                        onCopy()
                    },
                    modifier = Modifier
                        .size(28.dp)
                        .bouncyPress(scaleDown = 0.88f)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Copy.outlined,
                        contentDescription = "复制代码",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // 插入到光标处
                IconButton(
                    onClick = {
                        haptics.confirm()
                        onInsert()
                    },
                    modifier = Modifier
                        .size(28.dp)
                        .bouncyPress(scaleDown = 0.88f)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.ArrowDown,
                        contentDescription = "插入到光标处",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // 审阅替换
                IconButton(
                    onClick = {
                        haptics.tick()
                        onReview()
                    },
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.12f))
                        .bouncyPress(scaleDown = 0.88f)
                ) {
                    Icon(
                        imageVector = AppIcons.Cloud.Sync.outlined,
                        contentDescription = "审阅并替换",
                        tint = accentColor,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }

        // 代码正文区（等宽字体 + 水平滚动防截断）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
        ) {
            Text(
                text = code,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 18.sp,
                color = if (isDark) Color(0xFFE4E4E7) else Color(0xFF1C1C1E)
            )
        }
    }
}
