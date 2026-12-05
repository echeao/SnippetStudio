package com.aistudio.snippetstudio.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.view.MotionEvent
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.aistudio.snippetstudio.data.model.CodeFontType
import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.CodeWhitespaceMode
import com.aistudio.snippetstudio.ui.syntax.SoraLanguageHelper
import com.aistudio.snippetstudio.ui.syntax.SoraThemeHelper
import io.github.rosemoe.sora.event.ContentChangeEvent
import io.github.rosemoe.sora.event.Unsubscribe
import io.github.rosemoe.sora.lang.Language
import io.github.rosemoe.sora.widget.CodeEditor
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

/**
 * 基于 Sora Editor (rosemoe.sora-editor) 的高性能原生代码查看与编辑器封装组件
 * 专为超长代码（成千上万行）与高刷新率设计，具备极佳的滑动流畅度与毫秒级即时语法高亮能力。
 *
 * @param content 代码文本正文
 * @param language 编程语言（用于语法分词与智能缩进）
 * @param themeType 代码主题配色方案
 * @param codeFont 代码字体类型（支持等宽、无衬线、衬线等）
 * @param isDarkTheme 是否暗夜深色模式
 * @param isReadOnly 是否为只读模式（Viewer 查看器模式设为 true，Editor 模式设为 false）
 * @param isNotePaperMode 是否启用笔记轻量排版模式（保留左侧行号显示，隐藏代码缩进参考线、自动折行并适当扩大行距，适用于 Markdown 笔记）
 * @param onContentChange 代码文本实时变更回调（仅编辑模式生效，250ms 防抖合并）
 * @param onEmptyStateChange 编辑器文本空/非空状态瞬时变化回调（同步触发，零延迟用于占位提示显隐）
 * @param onEditorReady 编辑器对象准备完毕回调（可供外部执行 redo/undo/insert 等交互操作）
 * @param modifier Compose Modifier 布局修饰符
 * @param fontSizeSp 代码字号大小 (sp)
 */
@SuppressLint("ClickableViewAccessibility")
@Composable
fun SoraCodeEditorView(
    content: String,
    language: CodeLanguage,
    themeType: CodeThemeType,
    isDarkTheme: Boolean,
    codeFont: CodeFontType = CodeFontType.SYSTEM_MONOSPACE,
    isReadOnly: Boolean = false,
    isWordWrap: Boolean = false,
    whitespaceMode: CodeWhitespaceMode = CodeWhitespaceMode.NONE,
    hasBorder: Boolean = true,
    hasRoundedCorners: Boolean = true,
    isNotePaperMode: Boolean = false,
    onContentChange: ((String) -> Unit)? = null,
    onEmptyStateChange: ((Boolean) -> Unit)? = null,
    onEditorReady: ((CodeEditor) -> Unit)? = null,
    modifier: Modifier = Modifier,
    fontSizeSp: Float = 13.5f
) {
    val colorScheme: EditorColorScheme = remember(themeType, isDarkTheme) {
        SoraThemeHelper.createColorScheme(themeType, isDarkTheme)
    }

    val editorLanguage: Language = remember(language) {
        SoraLanguageHelper.createLanguage(language)
    }

    // Markdown 笔记模式下保持左侧行号可见，仅隐藏代码缩进竖线与括号高亮、开启自动折行并采用更舒展的行距
    val effectiveLineNumber = true
    val effectiveBlockLine = !isNotePaperMode
    val effectiveWordWrap = isNotePaperMode || isWordWrap
    val effectiveLineSpacingMultiplier = if (isNotePaperMode) 1.38f else 1.25f
    val latestOnEmptyStateChange by rememberUpdatedState(onEmptyStateChange)

    AndroidView<CodeEditor>(
        factory = { ctx: Context ->
            CodeEditor(ctx).apply {
                // 1. 核心字体与排版（支持用户自选字体与纸感/代码双态行距）
                val targetTypeface = codeFont.toAndroidTypeface(ctx)
                typefaceText = targetTypeface
                typefaceLineNumber = targetTypeface
                setTextSize(fontSizeSp)
                setLineSpacing(0f, effectiveLineSpacingMultiplier)
                setTabWidth(4)

                // 2. 高级 IDE 辅助特性（Markdown 纸感写作自动隐藏行号与缩进导轨）
                isLineNumberEnabled = effectiveLineNumber
                setPinLineNumber(effectiveLineNumber)
                isHighlightCurrentLine = !isReadOnly
                isHighlightBracketPair = !isNotePaperMode
                setBlockLineEnabled(effectiveBlockLine) // 缩进对齐参考线
                isWordwrap = effectiveWordWrap // 控制横向滚动或自动折行
                nonPrintablePaintingFlags = whitespaceMode.toPaintingFlags() // 🌟 空格与不可见字符渲染模式 (VS Code 风格)

                // 3. 配色方案与语言词法引擎
                this.colorScheme = colorScheme
                setEditorLanguage(editorLanguage)

                // 4. 读写模式设置
                isEditable = !isReadOnly

                // 5. 初始代码正文，并立即同步一次初始空态
                setText(content)
                latestOnEmptyStateChange?.invoke(content.isEmpty())

                // 6. 拦截父层手势：彻底杜绝上级容器（BottomSheet/滑动布局）抢占滑动事件导致代码无法滚动或误关闭
                setOnTouchListener { v, event ->
                    when (event.actionMasked) {
                        MotionEvent.ACTION_DOWN -> {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_MOVE -> {
                            v.parent?.requestDisallowInterceptTouchEvent(true)
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            v.parent?.requestDisallowInterceptTouchEvent(false)
                        }
                    }
                    false
                }

                // 7. 监听文本实时变更
                // 🚀 流畅度优化：正文文本采用 250ms 防抖合并；而空态判定（onEmptyStateChange）同步实时派发，
                // 彻底消除“输入第一个字符时占位符延迟 250ms 才消失造成字符重叠”的观感瑕疵。
                if (!isReadOnly && (onContentChange != null || onEmptyStateChange != null)) {
                    val contentChangeCallback = onContentChange
                    val uiHandler = android.os.Handler(android.os.Looper.getMainLooper())
                    var pendingFlush: java.lang.Runnable? = null
                    var lastReportedEmpty = content.isEmpty()
                    subscribeEvent(ContentChangeEvent::class.java) { _: ContentChangeEvent, _: Unsubscribe ->
                        val nowEmpty = this.text.length == 0
                        if (nowEmpty != lastReportedEmpty) {
                            lastReportedEmpty = nowEmpty
                            latestOnEmptyStateChange?.invoke(nowEmpty)
                        }
                        if (contentChangeCallback != null) {
                            val flush = pendingFlush ?: java.lang.Runnable {
                                pendingFlush = null
                                contentChangeCallback(this.text.toString())
                            }
                            if (pendingFlush == null) {
                                pendingFlush = flush
                            }
                            uiHandler.removeCallbacks(flush)
                            uiHandler.postDelayed(flush, 250L)
                        }
                    }
                }

                onEditorReady?.invoke(this)
            }
        },
        update = { editor: CodeEditor ->
            // 响应主题切换
            if (editor.colorScheme != colorScheme) {
                editor.colorScheme = colorScheme
            }

            // 响应语言切换（必须增加相等性判断，防止 Compose 重组时高频重置词法分析器导致高亮失效）
            if (editor.editorLanguage != editorLanguage) {
                editor.setEditorLanguage(editorLanguage)
            }

            // 响应纸感写作模式切换（行号、缩进参考线、括号匹配与行距）
            if (editor.isLineNumberEnabled != effectiveLineNumber) {
                editor.isLineNumberEnabled = effectiveLineNumber
                editor.setPinLineNumber(effectiveLineNumber)
            }
            if (editor.isBlockLineEnabled != effectiveBlockLine) {
                editor.setBlockLineEnabled(effectiveBlockLine)
            }
            if (editor.isHighlightBracketPair != !isNotePaperMode) {
                editor.isHighlightBracketPair = !isNotePaperMode
            }
            if (editor.lineSpacingMultiplier != effectiveLineSpacingMultiplier) {
                editor.setLineSpacing(0f, effectiveLineSpacingMultiplier)
            }

            // 响应只读状态切换
            val targetEditable = !isReadOnly
            if (editor.isEditable != targetEditable) {
                editor.isEditable = targetEditable
                editor.isHighlightCurrentLine = targetEditable
            }

            // 响应自动折行状态切换
            if (editor.isWordwrap != effectiveWordWrap) {
                editor.isWordwrap = effectiveWordWrap
            }

            // 响应空格与不可见空白字符模式切换（比对位掩码，只在变动时刷新原生画布，零 GC 临时开销）
            val targetFlags = whitespaceMode.toPaintingFlags()
            if (editor.nonPrintablePaintingFlags != targetFlags) {
                editor.nonPrintablePaintingFlags = targetFlags
            }

            // 响应字体排版实时切换
            val targetTypeface = codeFont.toAndroidTypeface(editor.context)
            if (editor.typefaceText != targetTypeface) {
                editor.typefaceText = targetTypeface
                editor.typefaceLineNumber = targetTypeface
            }

            // 仅在外部内容发生显著非用户输入变更时同步文本（避免每次重组调用 toString() 产生长字符串对象）
            val editorContent = editor.text
            if (editorContent.length != content.length || !editorContent.contentEquals(content)) {
                val currentCursor = editor.cursor
                val curLine = currentCursor.leftLine
                val curCol = currentCursor.leftColumn
                editor.setText(content)
                latestOnEmptyStateChange?.invoke(content.isEmpty())
                try {
                    val maxLine = (editor.lineCount - 1).coerceAtLeast(0)
                    val safeLine = curLine.coerceIn(0, maxLine)
                    val safeCol = curCol.coerceIn(0, editor.text.getLine(safeLine).length)
                    editor.setSelection(safeLine, safeCol)
                } catch (_: Exception) {}
            }
        },
        onRelease = { editor ->
            // 【生命周期安全管理 + 120Hz 退场防卡顿】：
            // 1. 立即摘除触摸监听器阻断残余事件；
            // 2. 将较重的词法分析器与文本缓冲区释放 (editor.release()) 投递至下一主线程空闲周期执行，
            //    避免与浏览/编辑页退场落位帧抢占主线程造成掉帧毛刺，同时确保零内存泄漏。
            editor.setOnTouchListener(null)
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                editor.release()
            }
        },
        modifier = modifier
            .fillMaxSize()
            .then(
                if (hasRoundedCorners) Modifier.clip(RoundedCornerShape(16.dp)) else Modifier
            )
            .then(
                if (hasBorder) Modifier.border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    RoundedCornerShape(16.dp)
                ) else Modifier
            )
    )
}
