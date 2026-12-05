package com.aistudio.snippetstudio.ui.components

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
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import java.util.Locale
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
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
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
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.util.AppHapticFeedback
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import java.io.File
import java.io.FileOutputStream

/**
 * 电脑端桌面视口与 User-Agent 模拟常量 (Desktop Mode Constants)
 * 用于在移动设备上高保真模拟 1280px 标准 PC 宽屏排版与 Chromium 桌面环境
 */
const val DESKTOP_USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/128.0.0.0 Safari/537.36"
const val DESKTOP_VIEWPORT_WIDTH = 1280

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
    var onToast: ((String) -> Unit)? = null,
    var onTaskToggle: ((lineIndex: Int, isChecked: Boolean) -> Unit)? = null
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun copyToClipboard(text: String, label: String? = null) {
        try {
            // 步骤 1：调用 Android 原生系统剪贴板服务（完全避开 Chromium 内核 navigator.clipboard 跨域安全限制）
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            if (clipboard != null) {
                val clip = ClipData.newPlainText("Markdown Code", text)
                clipboard.setPrimaryClip(clip)
            }
            // 步骤 2：激发 Xiaomi 17 CyberEngine X 轴线性马达 confirm 确认级清脆触感
            haptics?.confirm()
            // 步骤 3：跨线程回抛 - JSBridge 回调工作在 Chromium 专有 Binder 线程，必须通过 Handler 抛回主线程显示 UI Toast
            val tip = label?.ifBlank { null } ?: "代码块已复制到剪贴板"
            mainHandler.post {
                onToast?.invoke(tip) ?: Toast.makeText(context, tip, Toast.LENGTH_SHORT).show()
            }
        } catch (_: Throwable) {}
    }

    @JavascriptInterface
    fun triggerHaptic(type: String?) {
        try {
            // 步骤 1：解析前端网页 JS 发起的触觉振动语义类型
            when (type?.lowercase()) {
                "confirm", "success" -> haptics?.confirm()
                "tick" -> haptics?.tick()
                "subtle" -> haptics?.subtle()
                else -> haptics?.tick()
            }
        } catch (_: Throwable) {}
    }

    @JavascriptInterface
    fun onTaskCheckboxToggle(lineIndex: Int, isChecked: Boolean) {
        // 步骤 1：前端 Markdown 任务清单复选框被点击，安全切回主线程通知 ViewModel
        mainHandler.post {
            onTaskToggle?.invoke(lineIndex, isChecked)
        }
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
                // 步骤 1：手指按下瞬间，记录初始坐标 Y 并声明启动垂直方向的嵌套滑动
                lastMotionY = event.y
                startNestedScroll(ViewCompat.SCROLL_AXIS_VERTICAL, ViewCompat.TYPE_TOUCH)
                // 步骤 1.1：关键防误触 - 按下时立即请求父级容器（如 Compose ModalBottomSheet）不要拦截事件，
                // 确保后续的 MOVE 移动手势能够完整进入 WebView 内部，实现单指顺滑滑动
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                // 步骤 2：计算手指在垂直轴上的滑动位移 deltaY (上推为正，下拉为负)
                val currentY = event.y
                val deltaY = (lastMotionY - currentY).toInt()

                if (deltaY > 0) {
                    // 步骤 2A：手指向上推（浏览网页下方内容）：
                    // WebView 拥有最高优先级消费事件，坚决阻止外层父级容器拦截
                    parent?.requestDisallowInterceptTouchEvent(true)
                } else if (deltaY < 0) {
                    // 步骤 2B：手指向下拉（回看网页上方内容）：
                    // 动态边界协商：调用 canScrollVertically(-1) 检测网页自身是否还能向上滚动
                    if (canScrollVertically(-1)) {
                        // 网页未到最顶端，在网页内部滚动，阻止外层父级拦截
                        parent?.requestDisallowInterceptTouchEvent(true)
                    } else {
                        // 🌟 网页已经到达绝对最顶端，此时用户继续向下拉动：
                        // 主动放权给父级 (parent?.requestDisallowInterceptTouchEvent(false))，
                        // 让外层的 ModalBottomSheet 顺畅接管下拉手势以执行关闭抽屉操作！
                        parent?.requestDisallowInterceptTouchEvent(false)
                    }
                }
                lastMotionY = currentY
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                // 步骤 3：手指抬起或事件取消，释放嵌套滚动与父级拦截限制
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

/**
 * 现代离线富文本与网页实时渲染沙箱组件 (HtmlPreviewView)
 *
 * 【架构设计与现代 Android 教学定位】
 * 解决移动开发中复杂富媒体排版的高效融合：
 * 1. **双内容引擎 (PreviewContentType)**：
 *    - HTML：完整沙箱隔离执行 CSS3、SVG、Canvas 与 JS 代码；
 *    - Markdown：集成暗黑/浅色优雅样式表，自动转换标准 GFM 规范并对代码块添加一键复制按钮；
 * 2. **Obsidian 级无感任务防重载 (Anti-Flicker State Caching)**：
 *    - 在 WebView 内部点击任务复选框时，拦截 `loadDataWithBaseURL` 触发的全页面白屏重绘，
 *      通过内存指纹跳过重复加载，保证 120Hz 满帧与滚动绝对锚定；
 * 3. **PC 桌面 1280px 与移动端双视口模拟**：
 *    - 动态切换 User-Agent 与 Viewport meta 标签，实现高精度 PC 网页排版还原。
 *
 * @param htmlContent HTML 源码或原始 Markdown 文本
 * @param modifier 布局修饰符
 * @param previewBg 渲染容器底色方案（包含 OLED 纯黑省电背景）
 * @param contentType 内容语法类型（HTML / MARKDOWN）
 * @param isDesktopMode 是否启用桌面级 1280px 宽屏排版模拟
 * @param onDesktopModeChange 桌面视口切换回调
 * @param showModeSwitcher 是否显示视口切换指示浮动条
 * @param reloadTrigger 外部强制触发 WebView 重新加载计数器
 * @param hasRoundedCorners 是否裁切圆角
 * @param hasBorder 是否包裹细边框
 * @param onToast 界面提示分发
 * @param onScrollChange 滚动偏移量监听回调
 * @param onWebViewReady 底层原生 WebView 实例就绪回调
 * @param onTaskToggle Markdown 任务清单复选框交互勾选回调
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun HtmlPreviewView(
    htmlContent: String,
    modifier: Modifier = Modifier,
    previewBg: PreviewBackground = PreviewBackground.LIGHT,
    contentType: PreviewContentType = PreviewContentType.HTML,
    isDesktopMode: Boolean = false,
    onDesktopModeChange: ((Boolean) -> Unit)? = null,
    showModeSwitcher: Boolean = true,
    reloadTrigger: Int = 0,
    hasRoundedCorners: Boolean = true,
    hasBorder: Boolean = true,
    onToast: ((String) -> Unit)? = null,
    onScrollChange: ((scrollY: Int, oldScrollY: Int) -> Unit)? = null,
    onWebViewReady: ((WebView) -> Unit)? = null,
    onTaskToggle: ((lineIndex: Int, isChecked: Boolean) -> Unit)? = null
) {
    var isLoading by remember { mutableStateOf(true) }
    var lastError by remember { mutableStateOf<String?>(null) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    // 桌面视口模式：支持外部受控与内部自管理兼容双模态
    var internalDesktopMode by remember(isDesktopMode) { mutableStateOf(isDesktopMode) }
    val effectiveDesktopMode = if (onDesktopModeChange != null) isDesktopMode else internalDesktopMode

    // 🌟 Obsidian 级任务勾选无感防重载缓存：记录由 WebView 内部点击生成的最新源码，
    // 当外部数据库与状态更新将相同内容传回时跳过 loadDataWithBaseURL，保证滚动位置不跳动且 120Hz 丝滑操作
    var lastInternalToggledContent by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val jsBridge = remember {
        PreviewJsBridge(
            context = context.applicationContext,
            haptics = haptics,
            onToast = onToast,
            onTaskToggle = { lineIndex, isChecked ->
                if (contentType == PreviewContentType.MARKDOWN) {
                    val updated = com.aistudio.snippetstudio.ui.markdown.MarkdownTaskHelper.toggleTaskAtLine(htmlContent, lineIndex, isChecked)
                    lastInternalToggledContent = updated
                }
                onTaskToggle?.invoke(lineIndex, isChecked)
            }
        )
    }
    jsBridge.haptics = haptics
    jsBridge.onToast = onToast
    jsBridge.onTaskToggle = { lineIndex, isChecked ->
        if (contentType == PreviewContentType.MARKDOWN) {
            val updated = com.aistudio.snippetstudio.ui.markdown.MarkdownTaskHelper.toggleTaskAtLine(htmlContent, lineIndex, isChecked)
            lastInternalToggledContent = updated
        }
        onTaskToggle?.invoke(lineIndex, isChecked)
    }

    val toggleDesktopMode: (Boolean) -> Unit = { targetMode ->
        haptics.tick()
        internalDesktopMode = targetMode
        onDesktopModeChange?.invoke(targetMode)
        val tip = if (targetMode) "已切换至电脑桌面视口 (1280px)" else "已切换至手机移动视口"
        onToast?.invoke(tip) ?: Toast.makeText(context, tip, Toast.LENGTH_SHORT).show()
    }

    val processedHtml = remember(htmlContent, previewBg, contentType, effectiveDesktopMode) {
        if (contentType == PreviewContentType.MARKDOWN) {
            com.aistudio.snippetstudio.ui.markdown.MarkdownTemplate.renderHtml(htmlContent, previewBg)
        } else {
            prepareHtml(htmlContent, previewBg, effectiveDesktopMode)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            val targetWebView = webViewRef
            webViewRef = null
            if (targetWebView != null) {
                // 步骤 1：同步轻量解绑桥接与监听器并立即隐身，阻断残留回调
                (targetWebView as? NestedScrollWebView)?.onScrollListener = null
                targetWebView.removeJavascriptInterface("AndroidBridge")
                targetWebView.stopLoading()
                targetWebView.visibility = View.GONE
                // 步骤 2：将重耗时的 Chromium WebView.destroy()（典型耗时 15~50ms）推迟至当前退场落位帧渲染完毕后执行，
                // 避免在 120Hz 动画最后一帧阻塞主线程产生掉帧毛刺
                Handler(Looper.getMainLooper()).post {
                    (targetWebView.parent as? ViewGroup)?.removeView(targetWebView)
                    targetWebView.destroy()
                }
            }
        }
    }

    // 当内容、刷新计数或桌面模式切换时重新加载数据
    LaunchedEffect(processedHtml, reloadTrigger, effectiveDesktopMode) {
        webViewRef?.let { webView ->
            // 若当前内容变更正是来源于复选框在当前 WebView 内部点击生成的更新，则跳过重载，
            // 前端 JS DOM 已经原地执行了视觉划线与勾选动画，无需整页刷新，保证 120Hz 丝滑且滚动条不跳跃
            if (htmlContent == lastInternalToggledContent) {
                lastInternalToggledContent = null
                return@LaunchedEffect
            }
            lastInternalToggledContent = null

            isLoading = true
            lastError = null
            // 实时动态应用 PC 桌面端 / 移动端 User-Agent 与全景缩放排版
            webView.settings.userAgentString = if (effectiveDesktopMode) DESKTOP_USER_AGENT else null
            webView.settings.useWideViewPort = true
            webView.settings.loadWithOverviewMode = true
            webView.loadDataWithBaseURL(
                PREVIEW_VIRTUAL_ASSETS_BASE_URL,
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
                    PreviewBackground.DARK -> HyperNoteSurfaceDark
                    PreviewBackground.OLED_BLACK -> Color(0xFF000000)
                    PreviewBackground.TRANSPARENT -> HyperNoteSubtleBgLight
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
                        userAgentString = if (effectiveDesktopMode) DESKTOP_USER_AGENT else null
                        // 安全收紧：禁用混合内容、本地文件与 ContentProvider 访问，杜绝不可信 HTML 越权读取沙盒文件
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                        allowContentAccess = false
                        allowFileAccess = false
                    }

                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                            if (consoleMessage != null && consoleMessage.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                                android.util.Log.e("HtmlPreviewView", "WebView JS Error: ${consoleMessage.message()} (source: ${consoleMessage.sourceId()}:${consoleMessage.lineNumber()})")
                            }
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
                        override fun shouldInterceptRequest(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): WebResourceResponse? {
                            // 仅将虚拟安全域下的本地只读 assets 映射至 APK assets，防止开放 file:// 协议
                            val safeAssetPath = resolveSafePreviewAssetPath(request?.url)
                            if (safeAssetPath != null) {
                                return try {
                                    val stream = context.assets.open(safeAssetPath)
                                    WebResourceResponse(
                                        guessPreviewAssetMimeType(safeAssetPath),
                                        "UTF-8",
                                        stream
                                    )
                                } catch (_: Exception) {
                                    null
                                }
                            }
                            return super.shouldInterceptRequest(view, request)
                        }

                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            // 阻断 file://、content://、intent:// 等本地或跨应用危险协议跳转
                            if (isBlockedPreviewNavigationScheme(request?.url?.scheme)) {
                                return true
                            }
                            return super.shouldOverrideUrlLoading(view, request)
                        }

                        override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                            super.onPageStarted(view, url, favicon)
                            isLoading = true
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            isLoading = false
                            // 若为桌面模式，动态注入 JS 视口补丁，确保动态 SPA 应用和复杂 Grid 不塌缩
                            if (effectiveDesktopMode) {
                                view?.evaluateJavascript(
                                    """
                                    (function() {
                                        try {
                                            var vp = document.querySelector('meta[name="viewport"]');
                                            if (!vp) {
                                                vp = document.createElement('meta');
                                                vp.name = 'viewport';
                                                document.head.appendChild(vp);
                                            }
                                            vp.setAttribute('content', 'width=1280, initial-scale=0.3, minimum-scale=0.1, maximum-scale=3.0, user-scalable=yes');
                                            document.documentElement.style.minWidth = '1280px';
                                            document.body.style.minWidth = '1280px';
                                        } catch(e) {}
                                    })();
                                    """.trimIndent(),
                                    null
                                )
                            }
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
                        PREVIEW_VIRTUAL_ASSETS_BASE_URL,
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
                jsBridge.onTaskToggle = { lineIndex, isChecked ->
                    if (contentType == PreviewContentType.MARKDOWN) {
                        val updated = com.aistudio.snippetstudio.ui.markdown.MarkdownTaskHelper.toggleTaskAtLine(htmlContent, lineIndex, isChecked)
                        lastInternalToggledContent = updated
                    }
                    onTaskToggle?.invoke(lineIndex, isChecked)
                }
                val targetUa = if (effectiveDesktopMode) DESKTOP_USER_AGENT else null
                if (webView.settings.userAgentString != targetUa) {
                    webView.settings.userAgentString = targetUa
                }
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

        // 🌟 Xiaomi 17 极客悬浮微晶切换胶囊 (Floating Preview Mode Capsule)
        // 允许用户在右上角零层级快速切换“移动端 (392px)”与“电脑桌面端 (1280px)”
        if (showModeSwitcher && contentType == PreviewContentType.HTML) {
            PreviewModeCapsule(
                isDesktopMode = effectiveDesktopMode,
                onToggle = toggleDesktopMode,
                modifier = Modifier.align(Alignment.TopEnd)
            )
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
                        imageVector = AppIcons.Cloud.Error.outlined,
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
 * 悬浮微晶视口模式切换胶囊 (PreviewModeCapsule)
 * 采用 Apple & HyperOS 拟态磨砂微透晶体设计，贴合单手操作流线
 */
@Composable
private fun PreviewModeCapsule(
    isDesktopMode: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .padding(top = 10.dp, end = 10.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(0.6.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(18.dp)),
        color = Color(0xDD0F172A),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // 移动端移动视口按键
            CapsuleToggleItem(
                label = "移动",
                icon = AppIcons.Editor.Mobile.select(!isDesktopMode),
                isActive = !isDesktopMode,
                onClick = { if (isDesktopMode) onToggle(false) }
            )

            // 电脑端桌面视口按键 (1280px)
            CapsuleToggleItem(
                label = "桌面",
                icon = AppIcons.Editor.Desktop.select(isDesktopMode),
                isActive = isDesktopMode,
                onClick = { if (!isDesktopMode) onToggle(true) }
            )
        }
    }
}

/**
 * 微晶胶囊单项微动开关
 */
@Composable
private fun CapsuleToggleItem(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val activeBg = BrandBlue.copy(alpha = 0.32f)
    val inactiveBg = Color.Transparent

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isActive) activeBg else inactiveBg)
            .then(
                if (isActive) Modifier.border(
                    0.6.dp,
                    BrandBlue.copy(alpha = 0.7f),
                    RoundedCornerShape(14.dp)
                ) else Modifier
            )
            .bouncyPress(scaleDown = 0.90f)
            .clickable(onClick = onClick)
            .padding(horizontal = 7.5.dp, vertical = 3.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) Color.White else Color.White.copy(alpha = 0.65f),
                modifier = Modifier.size(12.5.dp)
            )
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isActive) Color.White else Color.White.copy(alpha = 0.65f)
            )
        }
    }
}

/**
 * Ensures the HTML string is valid HTML5 with responsive or desktop viewport
 * and adheres to user-selected light/dark canvas if not explicitly overridden by the code.
 */
private fun prepareHtml(
    raw: String,
    bg: PreviewBackground,
    isDesktopMode: Boolean = false
): String {
    val trimmed = raw.trim()
    // 步骤 1：若 HTML 内容为空，输出居中居中的离线引导提示骨架页面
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

    // 步骤 2：若用户输入的代码本身已经是一个完整的标准 HTML 页面结构
    if (hasHtmlTag) {
        if (!isDesktopMode) {
            // 步骤 2.1：移动端普通视口，尊重用户原生编写的全部样式，直接原汁原味透传
            return raw
        }
        // 步骤 2.2：桌面模式（Desktop Mode）动态注入：
        // 动态接管用户网页原本可能存在的移动端 <meta name="viewport">，将其强制重写为 1280px 宽屏视口，
        // 同时注入全局 CSS min-width: 1280px，确保 PC 端复杂 Grid/Flex 排版在手机小屏上完整舒展而不被强行挤压变形
        val desktopMeta = """<meta name="viewport" content="width=1280, initial-scale=0.3, minimum-scale=0.1, maximum-scale=3.0, user-scalable=yes">"""
        val desktopStyle = """<style>html, body { min-width: 1280px !important; }</style>"""

        val viewportRegex = Regex("""<meta\s+[^>]*name=["']viewport["'][^>]*>""", RegexOption.IGNORE_CASE)
        return if (viewportRegex.containsMatchIn(raw)) {
            raw.replace(viewportRegex, "$desktopMeta\n$desktopStyle")
        } else {
            val headRegex = Regex("""<head[^>]*>""", RegexOption.IGNORE_CASE)
            if (headRegex.containsMatchIn(raw)) {
                raw.replaceFirst(headRegex, "$0\n$desktopMeta\n$desktopStyle")
            } else {
                "$desktopMeta\n$desktopStyle\n$raw"
            }
        }
    }

    // 步骤 3：用户输入的仅是一个局部的 HTML 代码片段（如单个 <div>、<canvas>、<button> 等）
    // 自动为片段包裹完整响应式/桌面 HTML5 容器骨架，注入暗黑/浅色画布底色与高质感字体排版
    val viewportContent = if (isDesktopMode) {
        "width=1280, initial-scale=0.3, minimum-scale=0.1, maximum-scale=3.0, user-scalable=yes"
    } else {
        "width=device-width, initial-scale=1.0"
    }

    val minWidthStyle = if (isDesktopMode) "html, body { min-width: 1280px !important; }" else ""

    return """
        <!DOCTYPE html>
        <html lang="zh-CN">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="$viewportContent">
            <style>
                *, *::before, *::after {
                    box-sizing: border-box;
                }
                $minWidthStyle
                body {
                    font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, "Helvetica Neue", Arial, sans-serif;
                    margin: 0;
                    padding: ${if (isDesktopMode) "24px" else "16px"};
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

/**
 * WebView 离线静态资产虚拟安全域（遵循 Android 官方 WebViewAssetLoader 同源约定，零额外依赖）
 */
internal const val PREVIEW_VIRTUAL_ASSETS_HOST = "appassets.androidplatform.net"
internal const val PREVIEW_VIRTUAL_ASSETS_PREFIX = "/assets/"
internal const val PREVIEW_VIRTUAL_ASSETS_BASE_URL = "https://$PREVIEW_VIRTUAL_ASSETS_HOST$PREVIEW_VIRTUAL_ASSETS_PREFIX"

/**
 * 解析并校验虚拟安全域下的本地 APK assets 相对路径，阻断任意路径穿越（如 `..`、`\` 或空字节）
 *
 * @param uri WebView 拦截到的请求 Uri
 * @return 合法的 assets 相对路径（例如 `js/mermaid.min.js`）；非安全域或非法路径返回 null
 */
internal fun resolveSafePreviewAssetPath(uri: Uri?): String? {
    if (uri == null) return null
    return resolveSafePreviewAssetPath(
        scheme = uri.scheme,
        host = uri.host,
        path = uri.path
    )
}

/**
 * 纯函数版本的安全资产路径校验（便于 JVM 单元测试直接验证边界场景）
 */
internal fun resolveSafePreviewAssetPath(
    scheme: String?,
    host: String?,
    path: String?
): String? {
    if (!scheme.equals("https", ignoreCase = true)) return null
    if (!host.equals(PREVIEW_VIRTUAL_ASSETS_HOST, ignoreCase = true)) return null
    if (path.isNullOrEmpty() || !path.startsWith(PREVIEW_VIRTUAL_ASSETS_PREFIX)) return null

    val relativePath = path.removePrefix(PREVIEW_VIRTUAL_ASSETS_PREFIX)
    if (relativePath.isBlank()) return null
    if (relativePath.startsWith("/") || relativePath.contains("\\") || relativePath.contains('\u0000')) {
        return null
    }
    // 逐段校验路径，彻底杜绝 `..` 或 `.` 目录穿越
    val segments = relativePath.split("/")
    if (segments.any { it.isEmpty() || it == "." || it == ".." }) {
        return null
    }
    return relativePath
}

/**
 * 判断导航协议是否属于应被 WebView 阻断的本地或跨应用危险协议
 */
internal fun isBlockedPreviewNavigationScheme(scheme: String?): Boolean {
    if (scheme.isNullOrBlank()) return false
    return when (scheme.lowercase(Locale.ROOT)) {
        "file", "content", "intent", "android-app", "javascript" -> true
        else -> false
    }
}

/**
 * 根据本地静态资产扩展名推断响应 MIME 类型
 */
internal fun guessPreviewAssetMimeType(assetPath: String): String {
    return when (assetPath.substringAfterLast('.', "").lowercase(Locale.ROOT)) {
        "js", "mjs" -> "application/javascript"
        "css" -> "text/css"
        "html", "htm" -> "text/html"
        "json" -> "application/json"
        "svg" -> "image/svg+xml"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "webp" -> "image/webp"
        "woff2" -> "font/woff2"
        "woff" -> "font/woff"
        "ttf" -> "font/ttf"
        else -> "application/octet-stream"
    }
}
