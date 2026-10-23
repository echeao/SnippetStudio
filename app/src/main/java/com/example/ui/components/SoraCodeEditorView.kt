package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.view.MotionEvent
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.model.CodeFontType
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeWhitespaceMode
import com.example.ui.syntax.SoraLanguageHelper
import com.example.ui.syntax.SoraThemeHelper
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
 * @param onContentChange 代码文本实时变更回调（仅编辑模式生效）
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
    onContentChange: ((String) -> Unit)? = null,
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

    AndroidView<CodeEditor>(
        factory = { ctx: Context ->
            CodeEditor(ctx).apply {
                // 1. 核心字体与排版（支持用户自选字体）
                val targetTypeface = codeFont.toAndroidTypeface(ctx)
                typefaceText = targetTypeface
                typefaceLineNumber = targetTypeface
                setTextSize(fontSizeSp)
                setLineSpacing(0f, 1.25f)
                setTabWidth(4)

                // 2. 高级 IDE 辅助特性
                isLineNumberEnabled = true
                setPinLineNumber(true)
                isHighlightCurrentLine = !isReadOnly
                isHighlightBracketPair = true
                setBlockLineEnabled(true) // 缩进对齐参考线
                isWordwrap = isWordWrap // 控制横向滚动或自动折行
                nonPrintablePaintingFlags = whitespaceMode.toPaintingFlags() // 🌟 空格与不可见字符渲染模式 (VS Code 风格)

                // 3. 配色方案与语言词法引擎
                this.colorScheme = colorScheme
                setEditorLanguage(editorLanguage)

                // 4. 读写模式设置
                isEditable = !isReadOnly

                // 5. 初始代码正文
                setText(content)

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
                // 🚀 流畅度优化：采用 250ms 防抖合并策略。
                // 原实现每逢击键同步回调 `text.toString()`（对超长代码是逐键 O(n) 全量拷贝），
                // 并驱动整个编辑 Dialog 逐键重组。现仅在用户输入静默 250ms 后统一发布一次全文，
                // 快速连击 N 键时 Compose 重组次数从 N 次降为 1 次，120Hz 键入满帧无 GC 抖动。
                if (!isReadOnly && onContentChange != null) {
                    val contentChangeCallback = onContentChange
                    val uiHandler = android.os.Handler(android.os.Looper.getMainLooper())
                    var pendingFlush: java.lang.Runnable? = null
                    subscribeEvent(ContentChangeEvent::class.java) { _: ContentChangeEvent, _: Unsubscribe ->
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

            // 响应只读状态切换
            val targetEditable = !isReadOnly
            if (editor.isEditable != targetEditable) {
                editor.isEditable = targetEditable
                editor.isHighlightCurrentLine = targetEditable
            }

            // 响应自动折行状态切换
            if (editor.isWordwrap != isWordWrap) {
                editor.isWordwrap = isWordWrap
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
                try {
                    val maxLine = (editor.lineCount - 1).coerceAtLeast(0)
                    val safeLine = curLine.coerceIn(0, maxLine)
                    val safeCol = curCol.coerceIn(0, editor.text.getLine(safeLine).length)
                    editor.setSelection(safeLine, safeCol)
                } catch (_: Exception) {}
            }
        },
        onRelease = { editor ->
            // 【生命周期安全管理】：当编辑器组件离开 Compose 组合树时，显式调用 release()
            // 及时注销内部事件监听器并释放后台词法分析线程与大文本缓冲区，杜绝内存泄漏
            editor.release()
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
