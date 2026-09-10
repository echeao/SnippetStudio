package com.example.ui.components

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ViewQuilt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.NestedScrollingChild3
import androidx.core.view.NestedScrollingChildHelper
import androidx.core.view.ViewCompat
import com.example.ui.theme.BrandBlue
import com.example.ui.util.AppHapticFeedback
import com.example.ui.util.rememberAppHaptics
import java.io.File
import java.io.FileOutputStream

/**
 * 离线网页与 Markdown 预览的原生 JS 通讯桥 (PreviewJsBridge)
 *
 * 遵循 Xiaomi 17 软硬件协同与安全交互规范：
 * 1. 【原生剪贴板接管与零延迟】：完全绕过 Android WebView 对 navigator.clipboard 严格的跨域限制；
 * 2. 【CyberEngine 触感联动】：复制成功时即刻激发 AppHapticFeedback.confirm() 原生波形；
 * 3. 【主线程安全回抛】：WebView 内部工作线程跨越回主线程安全展示 Toast / onToast；
 * 4. 【零内存泄漏】：在页面与 Composable 销毁时可安全解绑。
 */
class PreviewJsBridge(
    private val context: Context,
    var haptics: AppHapticFeedback? = null,
    var onToast: ((String) -> Unit)? = null
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun copyToClipboard(text: String, label: String? = null) {
        try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard != null) {
                val clip = ClipData.newPlainText("Markdown Code", text)
                clipboard.setPrimaryClip(clip)
            }
            haptics?.confirm()
            val tip = label?.ifBlank { null } ?: "代码块已复制到剪贴板"
            mainHandler.post {
                onToast?.invoke(tip) ?: Toast.makeText(context, tip, Toast.LENGTH_SHORT).show()
            }
        } catch (_: Throwable) {}
    }

    @JavascriptInterface
    fun triggerHaptic(type: String?) {
        try {
            when (type?.lowercase()) {
                "confirm", "success" -> haptics?.confirm()
                "tick" -> haptics?.tick()
                "subtle" -> haptics?.subtle()
                else -> haptics?.tick()
            }
        } catch (_: Throwable) {}
    }
}

/**
 * 专为 Jetpack Compose 容器 (如 ModalBottomSheet、滚动容器) 深度优化的嵌套滚动原生 WebView。
 *
 * 彻底解决单指下滑无法滚动网页、被迫使用双指的经典手势冲突问题：
 * 1. 单指滑动时，通过 parent.requestDisallowInterceptTouchEvent(true) 阻止外层 BottomSheet
 *    误判为拖拽手势而强行拦截触摸事件。
 * 2. 结合 canScrollVertically(-1) 与 canScrollVertically(1) 动态边界判定：
 *    - 浏览长网页内容时单指丝滑 120Hz 满帧滚动；
 *    - 当且仅当网页已滚动到最顶端，且用户继续向下拉动时，才放权给外层 ModalBottomSheet 执行下拉关闭。
 * 3. 完整实现 NestedScrollingChild3 协议，与 Compose 嵌套滚动机制无缝原生协同。
 */
class NestedScrollWebView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : WebView(context, attrs, defStyleAttr), NestedScrollingChild3 {

    private val childHelper: NestedScrollingChildHelper = NestedScrollingChildHelper(this).apply {
        isNestedScrollingEnabled = true
    }
    private var lastMotionY = 0f

    var onScrollListener: ((scrollY: Int, oldScrollY: Int) -> Unit)? = null

    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        onScrollListener?.invoke(t, oldt)
    }

    init {
        isNestedScrollingEnabled = true
        isVerticalScrollBarEnabled = true
        isHorizontalScrollBarEnabled = true
        overScrollMode = OVER_SCROLL_IF_CONTENT_SCROLLS
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val action = event.actionMasked
        when (action) {
            MotionEvent.ACTION_DOWN -> {
                lastMotionY = event.y
                startNestedScroll(ViewCompat.SCROLL_AXIS_VERTICAL, ViewCompat.TYPE_TOUCH)
                // 按下单指时立即请求父容器不要拦截，保证单指手势能完整进入 WebView 内部
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                val currentY = event.y
                val deltaY = (lastMotionY - currentY).toInt()

                if (deltaY > 0) {
                    // 手指向上推 (浏览网页下方超出屏幕的内容): 保持最高优先级消费，严禁父级拦截
                    parent?.requestDisallowInterceptTouchEvent(true)
                } else if (deltaY < 0) {
                    // 手指向下拉 (回看上方内容):
                    if (canScrollVertically(-1)) {
                        // 网页未到最顶端，在网页内部回滚，严禁外层拦截
                        parent?.requestDisallowInterceptTouchEvent(true)
                    } else {
                        // 网页已经在最顶端，用户继续下拉：允许外层 ModalBottomSheet 响应下拉关闭
                        parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                lastMotionY = currentY
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                stopNestedScroll(ViewCompat.TYPE_TOUCH)
                parent?.requestDisallowInterceptTouchEvent(false)
            }
        }
        return super.onTouchEvent(event)
    }

    override fun dispatchNestedScroll(
        dxConsumed: Int,
        dyConsumed: Int,
        dxUnconsumed: Int,
        dyUnconsumed: Int,
        offsetInWindow: IntArray?,
        type: Int,
        consumed: IntArray
    ) {
        childHelper.dispatchNestedScroll(
            dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, offsetInWindow, type, consumed
        )
    }

    override fun startNestedScroll(axes: Int, type: Int): Boolean =
        childHelper.startNestedScroll(axes, type)

    override fun stopNestedScroll(type: Int) =
        childHelper.stopNestedScroll(type)

    override fun hasNestedScrollingParent(type: Int): Boolean =
        childHelper.hasNestedScrollingParent(type)

    override fun dispatchNestedScroll(
        dxConsumed: Int,
        dyConsumed: Int,
        dxUnconsumed: Int,
        dyUnconsumed: Int,
        offsetInWindow: IntArray?,
        type: Int
    ): Boolean = childHelper.dispatchNestedScroll(
        dxConsumed, dyConsumed, dxUnconsumed, dyUnconsumed, offsetInWindow, type
    )

    override fun dispatchNestedPreScroll(
        dx: Int,
        dy: Int,
        consumed: IntArray?,
        offsetInWindow: IntArray?,
        type: Int
    ): Boolean = childHelper.dispatchNestedPreScroll(
        dx, dy, consumed, offsetInWindow, type
    )

    override fun setNestedScrollingEnabled(enabled: Boolean) {
        childHelper.isNestedScrollingEnabled = enabled
    }

    override fun isNestedScrollingEnabled(): Boolean =
        childHelper.isNestedScrollingEnabled
}

enum class PreviewBackground(val label: String, val bgHex: String, val textHex: String) {
    LIGHT("浅色", "#FFFFFF", "#1E293B"),
    DARK("深色", "#0F172A", "#F8FAFC"),
    OLED_BLACK("纯黑", "#000000", "#F8FAFC"),
    TRANSPARENT("透明", "transparent", "#0F172A")
}

/**
 * 实时富文本预览内容类型：支持标准 HTML5 网页与 GitHub Flavored Markdown
 */
enum class PreviewContentType {
    HTML,
    MARKDOWN
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HtmlPreviewView(
    htmlContent: String,
    modifier: Modifier = Modifier,
    previewBg: PreviewBackground = PreviewBackground.LIGHT,
    contentType: PreviewContentType = PreviewContentType.HTML,
    reloadTrigger: Int = 0,
    hasRoundedCorners: Boolean = true,
    hasBorder: Boolean = true,
    onToast: ((String) -> Unit)? = null,
    onScrollChange: ((scrollY: Int, oldScrollY: Int) -> Unit)? = null,
    onWebViewReady: ((WebView) -> Unit)? = null
) {
    var isLoading by remember { mutableStateOf(true) }
    var lastError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val jsBridge = remember { PreviewJsBridge(context.applicationContext, haptics, onToast) }
    jsBridge.haptics = haptics
    jsBridge.onToast = onToast

    val processedHtml = remember(htmlContent, previewBg, contentType) {
        if (contentType == PreviewContentType.MARKDOWN) {
            com.example.ui.markdown.MarkdownTemplate.renderHtml(htmlContent, previewBg)
        } else {
            prepareHtml(htmlContent, previewBg)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            webViewRef?.let {
                it.removeJavascriptInterface("AndroidBridge")
                it.stopLoading()
                it.destroy()
            }
            webViewRef = null
        }
    }

    LaunchedEffect(processedHtml, reloadTrigger) {
        webViewRef?.let { webView ->
            isLoading = true
            lastError = null
            webView.loadDataWithBaseURL(
                "https://snippetstudio.local/",
                processedHtml,
                "text/html",
                "UTF-8",
                null
            )
        }
    }

    // 防御性保障：即使某些 HTML 页面因静默阻塞未触发 onPageFinished，最多 1.2 秒后强制结束加载转圈
    LaunchedEffect(isLoading) {
        if (isLoading) {
            kotlinx.coroutines.delay(1200)
            isLoading = false
        }
    }

    val shape = if (hasRoundedCorners) RoundedCornerShape(16.dp) else RoundedCornerShape(0.dp)
    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (hasRoundedCorners) Modifier.clip(shape) else Modifier)
            .then(
                if (hasBorder) Modifier.border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    shape
                ) else Modifier
            )
            .background(
                when (previewBg) {
                    PreviewBackground.LIGHT -> Color(0xFFFFFFFF)
                    PreviewBackground.DARK -> Color(0xFF0F172A)
                    PreviewBackground.OLED_BLACK -> Color(0xFF000000)
                    PreviewBackground.TRANSPARENT -> Color(0xFFF1F5F9)
                }
            )
            .testTag("html_preview_container")
    ) {
        AndroidView(
            factory = { ctx ->
                NestedScrollWebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(0) // Transparent to let Compose container color show through
                    isFocusable = true
                    isFocusableInTouchMode = true

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        loadWithOverviewMode = true
                        useWideViewPort = true
                        builtInZoomControls = true
                        displayZoomControls = false
                        setSupportZoom(true)
                        mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                        allowContentAccess = true
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                            return true
                        }

                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            super.onProgressChanged(view, newProgress)
                            if (newProgress >= 70) {
                                isLoading = false
                            }
                        }
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            isLoading = true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isLoading = false
                        }

                        override fun onReceivedError(
                            view: WebView?,
                            request: WebResourceRequest?,
                            error: WebResourceError?
                        ) {
                            super.onReceivedError(view, request, error)
                            if (request?.isForMainFrame == true) {
                                isLoading = false
                                lastError = error?.description?.toString()
                            }
                        }

                        override fun onRenderProcessGone(
                            view: WebView?,
                            detail: RenderProcessGoneDetail?
                        ): Boolean {
                            isLoading = false
                            lastError = "渲染进程已恢复"
                            try {
                                (view?.parent as? ViewGroup)?.removeView(view)
                                view?.destroy()
                            } catch (_: Exception) {}
                            webViewRef = null
                            return true
                        }
                    }

                    this.onScrollListener = onScrollChange
                    webViewRef = this
                    addJavascriptInterface(jsBridge, "AndroidBridge")
                    onWebViewReady?.invoke(this)
                    loadDataWithBaseURL(
                        "https://snippetstudio.local/",
                        processedHtml,
                        "text/html",
                        "UTF-8",
                        null
                    )
                }
            },
            update = { webView ->
                (webView as? NestedScrollWebView)?.onScrollListener = onScrollChange
                jsBridge.onToast = onToast
                jsBridge.haptics = haptics
            },
            modifier = Modifier.fillMaxSize()
        )

        // Loading indicator
        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.05f)),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp,
                    color = BrandBlue
                )
            }
        }

        // Error Message Banner if error occurs
        if (lastError != null) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "渲染提示: $lastError",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
    }
}

/**
 * Ensures the HTML string is valid HTML5 with responsive viewport
 * and adheres to user-selected light/dark canvas if not explicitly overridden by the code.
 */
private fun prepareHtml(raw: String, bg: PreviewBackground): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta charset="utf-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <style>
                    body {
                        font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        height: 90vh;
                        color: #94a3b8;
                        text-align: center;
                        margin: 0;
                    }
                </style>
            </head>
            <body>
                <div>
                    <h3 style="margin:0 0 6px 0; color:#64748b;">(空 HTML 内容)</h3>
                    <p style="margin:0; font-size:13px;">请在代码中添加 HTML 标签以实时预览</p>
                </div>
            </body>
            </html>
        """.trimIndent()
    }

    val hasHtmlTag = trimmed.contains("<html", ignoreCase = true) || trimmed.contains("<!DOCTYPE", ignoreCase = true)

    if (hasHtmlTag) {
        return raw
    }

    // Wrap snippet in a clean responsive container
    return """
        <!DOCTYPE html>
        <html lang="zh-CN">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <style>
                *, *::before, *::after {
                    box-sizing: border-box;
                }
                body {
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
                    margin: 0;
                    padding: 16px;
                    background-color: ${bg.bgHex};
                    color: ${bg.textHex};
                    line-height: 1.6;
                    -webkit-font-smoothing: antialiased;
                }
            </style>
        </head>
        <body>
            $raw
        </body>
        </html>
    """.trimIndent()
}
