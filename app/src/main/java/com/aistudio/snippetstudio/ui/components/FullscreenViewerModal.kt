package com.aistudio.snippetstudio.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.rememberCoroutineScope
import com.aistudio.snippetstudio.ui.util.HyperOsSpringSpecs
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.aistudio.snippetstudio.data.model.CodeFontType
import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.CodeThemes
import com.aistudio.snippetstudio.data.model.CodeWhitespaceMode
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import io.github.rosemoe.sora.widget.CodeEditor
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * 经典斜向鼠标指针矢量图标（纯 Canvas 高性能无锯齿绘制，还原桌面级光标形态，使用 drawWithCache 缓存 Path 路径）
 */
@Composable
private fun MousePointerIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    androidx.compose.foundation.layout.Spacer(
        modifier = modifier.drawWithCache {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.16f, size.height * 0.10f)
                lineTo(size.width * 0.44f, size.height * 0.90f)
                lineTo(size.width * 0.58f, size.height * 0.58f)
                lineTo(size.width * 0.90f, size.height * 0.44f)
                close()
            }
            onDrawBehind {
                drawPath(path = path, color = tint)
            }
        }
    )
}

/**
 * Xiaomi 17 旗舰级标准：极致沉浸大视界全屏代码阅读与原地编辑组件 (FullscreenViewerModal)
 *
 * 【架构设计与全屏沉浸技术解析】
 * 1. 【100% 满屏无界穿透 (Edge-to-Edge Pure Canvas)】：
 *    彻底去除顶部任何厚重视窗盖板与状态栏空白隔离带，代码画布从屏幕第 0 像素起笔铺展至最底沿；
 * 2. 【灵动岛悬浮小胶囊 (Dynamic Island System)】：
 *    - 收起态：以中央前置微孔摄像头为绝对几何中轴，包裹硬件盲区，左右分别集成展翼入口与全屏退出；
 *    - 展翼态：轻触触发流体微弹簧，向两侧水滴延展成双翼操控岛，左翼聚焦编辑与折行，右翼聚焦渲染与复制；
 * 3. 【Dialog Insets 系统级物理自愈】：
 *    针对 Android 原生系统在 `decorFitsSystemWindows = false` 的 Dialog 中 `imePadding` 失效的缺陷，
 *    通过 `ViewTreeObserver` 监听 DecorView 物理可见窗口高度差，实现软键盘弹起与小白条双轨自愈；
 * 4. 【零 GC 与 120Hz 满帧硬件流体动效】：
 *    通过 [Modifier.graphicsLayer] 在 GPU 复合渲染通道内执行 `translationY` 与 `scale`，
 *    完全规避频繁的测量重排 (Relayout/Measure)，保障 120Hz 高刷新率下的绝对丝滑。
 *
 * @param snippet 当前全屏检视的代码片段数据载体
 * @param initialThemeType 初始代码高亮主题（来自卡片模式或全局偏好设置）
 * @param initialIsPreview 是否初始进入富文本/网页渲染预览
 * @param initialIsDesktopMode 网页预览模式下是否默认激活 1280px 桌面视口
 * @param isWordWrap 是否激活代码自动换行（关闭时横向滚动）
 * @param onToggleWordWrap 换行开关回调，若为空则默认持久化存入 [GitPreferences]
 * @param onDismiss 退出全屏视窗回调
 * @param onEdit 唤起完整编辑向导回调
 * @param onSave 原地编辑完成后的原子落盘持久化回调
 * @param onToggleStar 收藏状态切换回调
 * @param onSyncGit 触发 Git 同步回调
 * @param onToast 界面轻量提示吐司回调
 */
@Composable
fun FullscreenViewerModal(
    snippet: SnippetEntity,
    initialThemeType: CodeThemeType,
    codeFont: CodeFontType = CodeFontType.SYSTEM_MONOSPACE,
    initialIsPreview: Boolean = false,
    initialIsDesktopMode: Boolean = false,
    isWordWrap: Boolean = false,
    onToggleWordWrap: (() -> Unit)? = null,
    whitespaceMode: CodeWhitespaceMode = CodeWhitespaceMode.NONE,
    onDismiss: () -> Unit,
    onEdit: (SnippetEntity) -> Unit = {},
    onSave: ((id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit)? = null,
    onToggleStar: (Long) -> Unit = {},
    onSyncGit: (SnippetEntity) -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val preferences = remember { com.aistudio.snippetstudio.data.local.GitPreferences(context) }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current

    // =======================================================================
    // 状态机层：管理原地全屏编辑、文本变更缓存与 Sora 编辑器句柄
    // =======================================================================
    var isEditingMode by remember { mutableStateOf(false) }
    var currentContent by remember(snippet.content) { mutableStateOf(snippet.content) }
    var lastSavedContent by remember(snippet.id, snippet.content) { mutableStateOf(snippet.content) }
    var editorInstance by remember { mutableStateOf<CodeEditor?>(null) }

    // 智能语言类型推断：区分 Markdown 文档、HTML 网页与普通编程语言源码
    val isMarkdownSnippet = remember(snippet.category) {
        snippet.category.equals("Markdown", ignoreCase = true)
    }

    val isHtmlSnippet = remember(snippet.category, currentContent) {
        snippet.category.equals("HTML", ignoreCase = true) ||
            currentContent.contains("<html", ignoreCase = true) ||
            currentContent.contains("<!DOCTYPE", ignoreCase = true) ||
            currentContent.contains("<div", ignoreCase = true)
    }

    // 决定是否允许激活 WebView/CommonMark 富文本渲染引擎
    val isPreviewSupported = isHtmlSnippet || isMarkdownSnippet

    var isPreviewActive by remember(snippet.id) {
        mutableStateOf(if (isPreviewSupported) initialIsPreview else false)
    }
    // 记录进入全屏编辑前是否处于渲染预览态，保存或退出编辑时自动还原至最新预览
    var wasPreviewBeforeEdit by remember(snippet.id) { mutableStateOf(false) }

    // 实时同步 Sora 编辑器正文（绕过 250ms 防抖），并在内容变化时写回外层状态
    val syncFromEditor: () -> String = {
        if (!isPreviewActive) {
            editorInstance?.let { ed ->
                try {
                    val latestText = ed.text.toString()
                    if (latestText != currentContent) {
                        currentContent = latestText
                    }
                } catch (_: Exception) {}
            }
        }
        currentContent
    }

    val commitIfChanged: (Boolean) -> Unit = { forceSave ->
        val latest = syncFromEditor()
        if (forceSave || latest != lastSavedContent) {
            lastSavedContent = latest
            onSave?.invoke(
                snippet.id,
                snippet.title,
                snippet.category,
                latest,
                snippet.isStarred,
                snippet.tags
            )
        }
    }

    // 切入预览分支时释放已卸载的 Sora 编辑器引用，避免持有已 release 的旧实例
    DisposableEffect(isPreviewActive) {
        if (isPreviewActive) {
            editorInstance = null
        }
        onDispose { }
    }

    // 桌面视口模式状态（与卡片查看器保持双向联通，支持 1280px 桌面仿真）
    var isDesktopMode by remember(snippet.id) {
        mutableStateOf(initialIsDesktopMode)
    }

    // 暗黑主题与预览底色环境自适应（支持 AUTO_FOLLOW 自动跟随宿主明暗外观）
    val isDarkTheme = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }
    val effectiveThemeType = remember(initialThemeType, isDarkTheme) {
        initialThemeType.resolve(isDarkTheme)
    }
    val themeColors = remember(effectiveThemeType, isDarkTheme) {
        CodeThemes.getTheme(effectiveThemeType, isDarkTheme)
    }
    val defaultPreviewBg = remember(isDarkTheme, effectiveThemeType) {
        if (isDarkTheme || effectiveThemeType != CodeThemeType.CLEAN_LIGHT) {
            PreviewBackground.DARK
        } else {
            PreviewBackground.LIGHT
        }
    }
    var previewBg by remember(defaultPreviewBg) { mutableStateOf(defaultPreviewBg) }
    var reloadPreviewTrigger by remember { mutableStateOf(0) }

    // 灵动岛交互状态机：管理小胶囊收起态与展开展翼态、以及列表滚动是否处于顶部边缘
    var isIslandExpanded by remember { mutableStateOf(false) }
    var isAtTop by remember { mutableStateOf(true) }

    // 全屏专属悬浮轻量气泡 Toast 动画状态机（延迟 2.2 秒自动消隐）
    var modalToastMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(modalToastMessage) {
        if (modalToastMessage != null) {
            delay(2200)
            modalToastMessage = null
        }
    }
    val showModalToast: (String) -> Unit = { msg ->
        modalToastMessage = msg
    }

    // =======================================================================
    // Xiaomi 17 物理级视窗进退场动力学（HyperOS 弹簧物理引擎）
    // 进场：从底部 240dp 伴随微小缩放弹性上升；退场：高速紧致下潜收起
    // =======================================================================
    val coroutineScope = rememberCoroutineScope()
    var isExiting by remember { mutableStateOf(false) }
    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = HyperOsSpringSpecs.WindowEnter
        )
    }

    // 封装带有流畅收退动画的退出逻辑，退出前先同步并保存未落盘的编辑正文，避免丢字
    val dismissWithAnimation: () -> Unit = remember(onDismiss) {
        {
            if (!isExiting) {
                isExiting = true
                commitIfChanged(false)
                keyboardController?.hide()
                coroutineScope.launch {
                    haptics.subtle()
                    animProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = HyperOsSpringSpecs.WindowExit
                    )
                    onDismiss()
                }
            }
        }
    }

    // 系统返回手势拦截：优先收起灵动岛展翼 -> 保存并退出编辑态 -> 执行带物理动画的退出
    BackHandler {
        if (isIslandExpanded) {
            haptics.tick()
            isIslandExpanded = false
        } else if (isEditingMode) {
            haptics.confirm()
            val hadChanges = syncFromEditor() != lastSavedContent
            commitIfChanged(false)
            isEditingMode = false
            keyboardController?.hide()
            if (wasPreviewBeforeEdit && isPreviewSupported) {
                isPreviewActive = true
            }
            showModalToast(if (hadChanges) "已保存并退出编辑模式" else "已退出编辑模式")
        } else {
            dismissWithAnimation()
        }
    }

    // =======================================================================
    // 沉浸式 Dialog 根视窗装配
    // 覆盖默认宽度约束与 Decor 贴合，使内部 Jetpack Compose 画卷触达全屏幕真实边界
    // =======================================================================
    Dialog(
        onDismissRequest = {
            if (!isEditingMode) dismissWithAnimation()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val isDarkCanvas = effectiveThemeType != CodeThemeType.CLEAN_LIGHT && !(isPreviewSupported && isPreviewActive && previewBg == PreviewBackground.LIGHT)
        val density = androidx.compose.ui.platform.LocalDensity.current

        // 🌟 核心自愈机制：实时捕获 Dialog Window 真实物理软键盘高度
        // 原因解析：Compose 原生 imePadding 在自定义 Dialog 下常因 DecorView 属性覆盖导致值为 0，
        // 此处通过双轨监听（OnGlobalLayoutListener 测算高度差 + setOnApplyWindowInsetsListener）实现彻底自愈
        var imeBottomInsetDp by remember { mutableStateOf(0.dp) }
        var navBottomInsetDp by remember { mutableStateOf(0.dp) }

        // 配置 Dialog Window 真全屏穿透并挂载 Insets 监听
        val view = LocalView.current
        DisposableEffect(view, isDarkCanvas) {
            var parent = view.parent
            var insetsControllerRef: WindowInsetsControllerCompat? = null
            var layoutListenerRef: ViewTreeObserver.OnGlobalLayoutListener? = null
            var targetDecorView: View? = null

            // 向上递归查找宿主 Dialog 的 Window 实例
            while (parent != null) {
                if (parent is DialogWindowProvider) {
                    val window = parent.window
                    val decorView = window.decorView
                    targetDecorView = decorView

                    // 铺满硬件窗口物理像素，清除背景暗化与黑色遮罩
                    window.setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    window.setDimAmount(0f)
                    window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    @Suppress("DEPRECATION")
                    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                    @Suppress("DEPRECATION")
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT

                    // 隐藏状态栏图标，沉浸式沉底，同时跟随画布深浅动态切换导航栏图标色调
                    val insetsController = WindowCompat.getInsetsController(window, decorView)
                    insetsControllerRef = insetsController
                    insetsController.isAppearanceLightStatusBars = !isDarkCanvas
                    insetsController.isAppearanceLightNavigationBars = !isDarkCanvas

                    insetsController.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    insetsController.hide(WindowInsetsCompat.Type.statusBars())

                    // 突破前置挖孔屏显示限制（Display Cutout 允许绘制到刘海与微孔区域）
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        window.attributes = window.attributes.apply {
                            layoutInDisplayCutoutMode =
                                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        }
                    }

                    // 实时双轨更新软键盘与导航条高度：优先使用 WindowInsetsCompat，降级采用可见区域高度差比对
                    fun updateInsets() {
                        val rootInsets = ViewCompat.getRootWindowInsets(decorView)
                        val imePx = rootInsets?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
                        val navPx = rootInsets?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
                        if (imePx > 0) {
                            imeBottomInsetDp = with(density) { imePx.toDp() }
                        } else {
                            val rect = Rect()
                            decorView.getWindowVisibleDisplayFrame(rect)
                            val heightDiff = decorView.rootView.height - rect.bottom
                            val heightDiffDp = with(density) { heightDiff.toDp() }
                            imeBottomInsetDp = if (heightDiffDp > 100.dp) heightDiffDp else 0.dp
                        }
                        if (navPx > 0) {
                            navBottomInsetDp = with(density) { navPx.toDp() }
                        }
                    }

                    // 挂载系统 Insets 变更事件回调
                    ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets ->
                        val imePx = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
                        val navPx = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                        imeBottomInsetDp = with(density) { imePx.toDp() }
                        if (navPx > 0) {
                            navBottomInsetDp = with(density) { navPx.toDp() }
                        }
                        insets
                    }

                    // 挂载全局布局观察器，防止在第三方输入法或分屏切换时丢失键盘事件
                    val layoutListener = ViewTreeObserver.OnGlobalLayoutListener {
                        updateInsets()
                    }
                    layoutListenerRef = layoutListener
                    decorView.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
                    updateInsets()
                    break
                }
                parent = parent.parent
            }
            onDispose {
                insetsControllerRef?.show(WindowInsetsCompat.Type.statusBars())
                layoutListenerRef?.let { listener ->
                    targetDecorView?.viewTreeObserver?.removeOnGlobalLayoutListener(listener)
                }
            }
        }

        // 退场动画一开始就恢复状态栏，使 insets 重排与退场位移同步完成，
        // 而不是等 Dialog 销毁（onDispose）后才突然弹出造成撕裂
        LaunchedEffect(isExiting) {
            if (isExiting) {
                var p = view.parent
                while (p != null) {
                    if (p is DialogWindowProvider) {
                        WindowCompat.getInsetsController(p.window, p.window.decorView)
                            .show(WindowInsetsCompat.Type.statusBars())
                        break
                    }
                    p = p.parent
                }
            }
        }

        // 视口背景色调动态选取：支持 OLED 纯黑极度省电关断像素
        val canvasBg = if (isPreviewSupported && isPreviewActive) {
            when (previewBg) {
                PreviewBackground.LIGHT -> Color(0xFFFFFFFF)
                PreviewBackground.DARK -> HyperNoteSurfaceDark
                PreviewBackground.OLED_BLACK -> Color(0xFF000000)
                PreviewBackground.TRANSPARENT -> Color.Transparent
            }
        } else {
            themeColors.background
        }

        // 🌟 首行代码安全避让区：
        // 1. 查看模式：回顶保留 44dp 留白避让小胶囊，上滑时走 120Hz graphicsLayer 满屏穿透画卷；
        // 2. 编辑模式：固定物理 padding(top = 44.dp)，确保光标聚焦与输入时首行代码永远清晰坐落于小胶囊正下方！
        val isKeyboardVisible = imeBottomInsetDp > 0.dp
        // 键盘收起时：保底留出 20.dp 全面屏手势小白条专属沉浸底座，彻底托起按键；
        // 键盘弹起时：手势小白条已被软键盘覆盖，底座高度归 0，符号栏严丝合缝紧贴键盘顶沿。
        val gestureBottomPadding = if (isKeyboardVisible) 0.dp else maxOf(navBottomInsetDp, 20.dp)

        val targetCanvasOffsetPx = if (isAtTop && !isEditingMode) with(density) { 44.dp.toPx() } else 0f
        val canvasTranslationYState = animateFloatAsState(
            targetValue = targetCanvasOffsetPx,
            animationSpec = spring(
                dampingRatio = 1.0f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "canvas_translation_y"
        )

        // 🌟 核心视口：真正 100% 满屏代码画卷 (Pure Bleed-to-Edge Canvas + GPU 物理流体展开与圆角微缩消融)
        val transitionCardShape = remember { RoundedCornerShape(28.dp) }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val rawProgress = animProgress.value
                    val clamped = rawProgress.coerceIn(0f, 1f)
                    // 进/退场统一走轻盈位移 + 0.92f <-> 1.0f 微缩 + 缓存圆角裁剪 + 非线性淡出，杜绝硬切消失
                    translationY = (1f - rawProgress) * 120.dp.toPx()
                    val s = 0.92f + 0.08f * rawProgress
                    scaleX = s
                    scaleY = s
                    shape = transitionCardShape
                    clip = clamped < 0.995f
                    alpha = if (isExiting) {
                        ((clamped - 0.08f) / 0.92f).coerceIn(0f, 1f)
                    } else {
                        (clamped * 1.35f).coerceIn(0f, 1f)
                    }
                }
                .background(canvasBg)
                .testTag("fullscreen_viewer_container")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(bottom = imeBottomInsetDp)
            ) {
                // 1. 核心代码/HTML画卷区：硬件加速图层隔离，编辑模式物理避让 44dp
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(top = if (isEditingMode) 44.dp else 0.dp)
                        .graphicsLayer {
                            translationY = if (isEditingMode) 0f else canvasTranslationYState.value
                        }
                ) {
                    if (isPreviewSupported && isPreviewActive) {
                        HtmlPreviewView(
                            htmlContent = currentContent,
                            previewBg = previewBg,
                            contentType = if (isMarkdownSnippet) PreviewContentType.MARKDOWN else PreviewContentType.HTML,
                            isDesktopMode = isDesktopMode,
                            onDesktopModeChange = { isDesktopMode = it },
                            reloadTrigger = reloadPreviewTrigger,
                            hasRoundedCorners = false,
                            hasBorder = false,
                            onScrollChange = { scrollY, oldScrollY ->
                                val diff = scrollY - oldScrollY
                                if (diff > 10) {
                                    isAtTop = false
                                    if (isIslandExpanded) isIslandExpanded = false
                                } else if (scrollY <= 4) {
                                    isAtTop = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    bottom = if (isEditingMode) 0.dp else 16.dp
                                ),
                            onToast = onToast,
                            onTaskToggle = { lineIndex, isChecked ->
                                val updated = com.aistudio.snippetstudio.ui.markdown.MarkdownTaskHelper.toggleTaskAtLine(
                                    content = currentContent,
                                    targetLineIndex = lineIndex,
                                    isChecked = isChecked
                                )
                                if (updated != currentContent) {
                                    currentContent = updated
                                    editorInstance?.setText(updated)
                                    onSave?.invoke(
                                        snippet.id,
                                        snippet.title,
                                        snippet.category,
                                        updated,
                                        snippet.isStarred,
                                        snippet.tags
                                    )
                                }
                            }
                        )
                    } else {
                        val codeLang = remember(snippet.category) {
                            CodeLanguage.fromDisplayName(snippet.category)
                        }

                        SoraCodeEditorView(
                            content = currentContent,
                            language = codeLang,
                            themeType = effectiveThemeType,
                            codeFont = codeFont,
                            isDarkTheme = effectiveThemeType != CodeThemeType.CLEAN_LIGHT,
                            isReadOnly = !isEditingMode,
                            isWordWrap = isWordWrap,
                            whitespaceMode = whitespaceMode,
                            hasBorder = false,
                            hasRoundedCorners = false,
                            isNotePaperMode = false,
                            onContentChange = { newText ->
                                currentContent = newText
                            },
                            onEditorReady = { editor ->
                                editorInstance = editor
                                if (isEditingMode) {
                                    editor.requestFocus()
                                }
                                // 原生 SoraCodeEditor 滚动联动：上滑归零，回顶恢复44dp首行缓冲
                                editor.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                                    val diff = scrollY - oldScrollY
                                    if (diff > 10) {
                                        isAtTop = false
                                        if (isIslandExpanded) isIslandExpanded = false
                                    } else if (scrollY <= 4) {
                                        isAtTop = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(
                                    bottom = if (isEditingMode) 0.dp else 16.dp,
                                    start = 4.dp,
                                    end = 4.dp
                                )
                        )
                    }
                }

                // =======================================================================
                // 步骤 2：原地全屏编辑专用输入辅助符号条 (Symbol Accessory Bar)
                // 在进入编辑态时贴合软键盘顶部浮现，透传与画布明暗同步的 EditorChromePalette
                // =======================================================================
                if (isEditingMode) {
                    val hostPrimary = MaterialTheme.colorScheme.primary
                    val isCodeCanvasDark = effectiveThemeType != CodeThemeType.CLEAN_LIGHT
                    val editorChrome = remember(isCodeCanvasDark, isDarkTheme, hostPrimary) {
                        if (!isCodeCanvasDark) {
                            val resolvedAccent = if (!isDarkTheme) hostPrimary else Color(0xFFD97706)
                            EditorChromePalette(
                                background = Color.White,
                                primaryText = Color(0xFF18181B),
                                secondaryText = Color(0xFF3F3F46),
                                mutedText = Color(0xFF6B7280),
                                placeholderText = Color(0xFF9CA3AF),
                                divider = Color(0x1818181B),
                                pillBg = Color(0xFFF3F2EE),
                                pillBorder = Color(0x1818181B),
                                barBg = Color(0xFFF4F3EF),
                                keyBg = Color.White,
                                keyBorder = Color(0x1A18181B),
                                menuBg = Color.White,
                                menuBorder = Color(0x1A18181B),
                                accent = resolvedAccent,
                                onAccent = Color.White
                            )
                        } else {
                            val resolvedAccent = if (isDarkTheme) hostPrimary else Color(0xFFFFB536)
                            EditorChromePalette(
                                background = Color.Black,
                                primaryText = Color(0xFFF4F4F5),
                                secondaryText = Color(0xFFD4D4D8),
                                mutedText = Color(0xFFA1A1AA),
                                placeholderText = Color(0xFF71717A),
                                divider = Color(0x24FFFFFF),
                                pillBg = Color(0xFF1F2024),
                                pillBorder = Color(0x28FFFFFF),
                                barBg = Color(0xFF141518),
                                keyBg = Color(0xFF23252A),
                                keyBorder = Color(0x26FFFFFF),
                                menuBg = Color(0xFF1C1D21),
                                menuBorder = Color(0x28FFFFFF),
                                accent = resolvedAccent,
                                onAccent = Color(0xFF2B1900)
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = editorChrome.barBg
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 顶部微晶分割线（清晰界定代码画卷与输入辅助区域）
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.6.dp)
                                    .background(editorChrome.divider)
                            )

                            // 快捷按键行（最小高度 48dp 自适应大字号，传入 snippet.category 启用 Markdown 专属符号）
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                CodeSymbolAccessoryBar(
                                    category = snippet.category,
                                    chrome = editorChrome,
                                    // 快速插入符号：优先向底层 Sora 文本引擎精确光标位置插入，降级向文本末尾追加
                                    onInsertSymbol = { sym ->
                                        haptics.tick()
                                        editorInstance?.let { editor ->
                                            try {
                                                editor.insertText(sym, sym.length)
                                            } catch (_: Exception) {
                                                currentContent += sym
                                            }
                                        } ?: run {
                                            currentContent += sym
                                        }
                                    },
                                    // 触发 Sora 编辑器内置历史快照撤销
                                    onUndo = {
                                        haptics.tick()
                                        try {
                                            if (editorInstance?.canUndo() == true) {
                                                editorInstance?.undo()
                                            } else {
                                                showModalToast("已无更早撤销历史")
                                            }
                                        } catch (_: Exception) {}
                                    },
                                    // 触发 Sora 编辑器内置历史快照重做
                                    onRedo = {
                                        haptics.tick()
                                        try {
                                            if (editorInstance?.canRedo() == true) {
                                                editorInstance?.redo()
                                            } else {
                                                showModalToast("已无重做历史")
                                            }
                                        } catch (_: Exception) {}
                                    },
                                    // 收起软键盘手势触发
                                    onHideKeyboard = {
                                        haptics.tick()
                                        keyboardController?.hide()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // 全面屏手势横条沉浸底座（仅在键盘收起时垫高 20dp，手势小白条安坐于此，绝不遮挡按键）
                            if (gestureBottomPadding > 0.dp) {
                                Spacer(modifier = Modifier.height(gestureBottomPadding))
                            }
                        }
                    }
                }
            }

            // =======================================================================
            // 步骤 3：灵动岛单行超薄展翼控制中枢 (Dynamic Island System)
            // 顶部居中吸顶悬浮，完美遮蔽前置微孔摄像头，兼顾极简美感与丰富控制维度
            // =======================================================================
            val islandTopOffset = 5.dp

            DynamicIslandSystem(
                isExpanded = isIslandExpanded,
                isEditingMode = isEditingMode,
                snippet = snippet,
                isPreviewSupported = isPreviewSupported,
                isPreviewActive = isPreviewActive,
                isWordWrap = isWordWrap,
                topPadding = islandTopOffset,
                // 灵动岛展开/收起切换，配合 spin 触感反馈
                onToggleExpand = {
                    haptics.spin()
                    isIslandExpanded = !isIslandExpanded
                },
                // 退出全屏视窗并带下潜物理动效
                onExitFullscreen = {
                    haptics.tick()
                    dismissWithAnimation()
                },
                // 编辑态与查看态切换：进入编辑态时强制关闭预览锁定，退出编辑态时同步正文并还原预览
                onToggleEditMode = {
                    haptics.confirm()
                    if (isEditingMode) {
                        commitIfChanged(true)
                        isEditingMode = false
                        isIslandExpanded = false
                        keyboardController?.hide()
                        if (wasPreviewBeforeEdit && isPreviewSupported) {
                            isPreviewActive = true
                        }
                        showModalToast("已成功保存修改")
                    } else {
                        wasPreviewBeforeEdit = isPreviewActive
                        isPreviewActive = false
                        isEditingMode = true
                        isIslandExpanded = false
                        showModalToast("已进入全屏编辑模式")
                    }
                },
                // 全文一键复制到系统剪贴板，自动识别当前查看模式的文本语义
                onCopyCode = {
                    haptics.confirm()
                    val latest = syncFromEditor()
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText(if (isMarkdownSnippet) "Markdown Text" else "Code Snippet", latest)
                    clipboard.setPrimaryClip(clip)
                    isIslandExpanded = false
                    showModalToast(if (isMarkdownSnippet && isPreviewActive) "已成功复制 Markdown 全文" else "已成功复制完整代码")
                },
                // 自动折行 / 横向滚动模式切换与持久化偏好同步
                onToggleWordWrap = {
                    haptics.tick()
                    val next = !isWordWrap
                    if (onToggleWordWrap != null) {
                        onToggleWordWrap()
                    } else {
                        preferences.saveIsWordWrap(next)
                    }
                    showModalToast(if (next) "已开启自动折行" else "已切换横向滚动")
                },
                // 预览态与代码态切换：编辑态切回预览前先保存最新文本并退出编辑态
                onTogglePreview = {
                    haptics.tick()
                    val targetPreview = !isPreviewActive
                    if (targetPreview && isEditingMode) {
                        commitIfChanged(false)
                        isEditingMode = false
                        keyboardController?.hide()
                    }
                    isPreviewActive = targetPreview
                    isIslandExpanded = false
                },
                isDesktopMode = isDesktopMode,
                // 1280px 桌面视口与移动视口切换
                onToggleDesktopMode = {
                    haptics.tick()
                    isDesktopMode = !isDesktopMode
                    showModalToast(if (isDesktopMode) "已切换至电脑桌面视口 (1280px)" else "已切换至手机移动视口")
                },
                modifier = Modifier.align(Alignment.TopCenter)
            )

            // 全屏独立 Dialog 视窗内置顶部气泡提示（避免被独立 Dialog Window 遮挡底层宿主 Toast）
            AppToast(
                message = modalToastMessage,
                onDismiss = { modalToastMessage = null },
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }
}

/**
 * Xiaomi 17 灵动岛单行流体展翼系统 (Dynamic Island Wings System - 方案 C & B 融合)
 *
 * 收起态：居中黑色小胶囊（126dp × 36dp），左侧鼠标光标，中间包覆摄像头，右侧退出
 * 展翼态：单行水平向两侧水滴延展（320dp × 40dp），左翼收起与语言微Chip，中央摄像头隐匿，右翼微胶囊快捷操作
 */
@Composable
private fun DynamicIslandSystem(
    isExpanded: Boolean,
    isEditingMode: Boolean,
    snippet: SnippetEntity,
    isPreviewSupported: Boolean,
    isPreviewActive: Boolean,
    isWordWrap: Boolean,
    topPadding: androidx.compose.ui.unit.Dp,
    onToggleExpand: () -> Unit,
    onExitFullscreen: () -> Unit,
    onToggleEditMode: () -> Unit,
    onCopyCode: () -> Unit,
    onToggleWordWrap: () -> Unit,
    onTogglePreview: () -> Unit,
    isDesktopMode: Boolean = false,
    onToggleDesktopMode: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // 单一物理弹簧进度驱动灵动岛尺寸插值 + 静态 CircleShape（零逐帧 Shape 分配）
    val islandProgress by animateFloatAsState(
        targetValue = if (isExpanded) 1f else 0f,
        animationSpec = HyperOsSpringSpecs.IslandWing,
        label = "island_expand_progress"
    )
    val clampedProgress = islandProgress.coerceIn(0f, 1.05f)
    val islandWidth = (126f + (320f - 126f) * clampedProgress).dp
    val islandHeight = (36f + (40f - 36f) * clampedProgress).dp
    val islandShape = CircleShape

    // 🌟 黑曜石流体暗晶双层渐变（86% ~ 95% 深邃暗晶，滚动时背后彩色代码透出霓虹流光，100% 锁死硬件微孔隐形）
    val obsidianBackgroundBrush = remember {
        Brush.verticalGradient(
            colors = listOf(
                Color(0xDB131722), // 顶部黑曜石流体深空暗晶色 (86% 不透明度)
                Color(0xF5080A0F)  // 底部近纯黑凝润沉淀 (96% 不透明度)
            )
        )
    }

    // 🌟 Apple Specular Rim 顶级天光物理双色反光描边（模拟精细切割打磨的悬浮弧面黑水晶镜片）
    val specularRimBrush = remember(isExpanded) {
        Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isExpanded) 0.38f else 0.30f), // 顶部 Apple 级清脆金属天光反光
                Color.White.copy(alpha = if (isExpanded) 0.12f else 0.06f)  // 底部环境柔弱反射
            )
        )
    }

    Box(
        modifier = modifier
            .padding(top = topPadding)
            .size(islandWidth, islandHeight)
            .shadow(
                elevation = if (isExpanded) 14.dp else 8.dp,
                shape = islandShape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.75f)
            )
            .clip(islandShape)
            .background(obsidianBackgroundBrush)
            .border(
                width = 0.85.dp,
                brush = specularRimBrush,
                shape = islandShape
            )
            .testTag("dynamic_island_container")
    ) {
        AnimatedContent(
            targetState = isExpanded,
            transitionSpec = {
                fadeIn(tween(durationMillis = 150, delayMillis = 35)) togetherWith
                    fadeOut(tween(durationMillis = 90))
            },
            label = "dynamic_island_content"
        ) { expanded ->
        if (!expanded) {
            // 🌟 方案C默认形态：灵动岛精致收起态小胶囊 (Compact Island Pill)
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() }
                    ) {
                        onToggleExpand()
                    }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 左侧：鼠标图标 (轻触展开单行展翼，微透晶体圆形底座)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .bouncyPress(scaleDown = 0.85f)
                        .clickable {
                            onToggleExpand()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    MousePointerIcon(
                        tint = Color.White.copy(alpha = 0.95f),
                        modifier = Modifier.size(15.dp)
                    )
                }

                // 中间：前置摄像头绝对几何避让区（让硬件微孔完全隐匿在黑曜石底座内）
                Spacer(modifier = Modifier.width(36.dp))

                // 右侧：退出全屏图标 (微透晶体圆形底座)
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .bouncyPress(scaleDown = 0.85f)
                        .clickable {
                            onExitFullscreen()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Editor.FullscreenExit.outlined,
                        contentDescription = "退出全屏",
                        tint = Color.White.copy(alpha = 0.95f),
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        } else {
            // 🌟 方案 B 展翼形态：以中央物理摄像头为绝对盲区，左右黄金对称排布
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp)
            ) {
                // 【左翼】：收起按钮 + 原地编辑 + 代码折行
                Row(
                    modifier = Modifier.align(Alignment.CenterStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // 收起按钮：微透晶体圆形键
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(0.6.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                            .bouncyPress(scaleDown = 0.85f)
                            .clickable { onToggleExpand() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Close,
                            contentDescription = "收起",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    // 1. 原地编辑 / 完成保存
                    WingMiniAction(
                        label = if (isEditingMode) "完成" else "编辑",
                        icon = if (isEditingMode) AppIcons.Action.Check else AppIcons.Action.Edit.outlined,
                        accentColor = if (isEditingMode) Color(0xFF10B981) else Color(0xFF3B82F6),
                        isPrimary = isEditingMode,
                        onClick = onToggleEditMode
                    )

                    // 2. 预览态桌面模式切换 / 代码态自动折行切换（左翼平衡位，彻底消除右翼拥挤）
                    val isHtmlSnippetType = remember(snippet.category) {
                        snippet.category.equals("HTML", ignoreCase = true)
                    }
                    if (isPreviewActive && isHtmlSnippetType) {
                        WingMiniAction(
                            label = if (isDesktopMode) "桌面" else "移动",
                            icon = if (isDesktopMode) AppIcons.Editor.Desktop.filled else AppIcons.Editor.Mobile.outlined,
                            accentColor = if (isDesktopMode) Color(0xFF38BDF8) else Color(0xFF94A3B8),
                            isPrimary = isDesktopMode,
                            onClick = onToggleDesktopMode
                        )
                    } else {
                        WingMiniAction(
                            label = if (isWordWrap) "单行" else "折行",
                            icon = AppIcons.Editor.WrapText,
                            accentColor = if (isWordWrap) Color(0xFFF59E0B) else Color(0xFF94A3B8),
                            isPrimary = false,
                            onClick = onToggleWordWrap
                        )
                    }
                }

                // 【中央】：前置摄像头绝对几何避让纯黑区（严格居中，硬件微孔完美隐匿于 44dp 绝对盲区中）
                Spacer(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .width(44.dp)
                )

                // 【右翼】：源码/预览 + 复制 + 退出全屏（与左翼完全对齐平衡）
                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // 3. HTML / Markdown 源码与渲染预览切换（若支持预览）
                    if (isPreviewSupported) {
                        WingMiniAction(
                            label = if (isPreviewActive) "源码" else "预览",
                            icon = if (isPreviewActive) AppIcons.Editor.Code.outlined else AppIcons.Editor.Preview.outlined,
                            accentColor = Color(0xFFA855F7),
                            isPrimary = false,
                            onClick = onTogglePreview
                        )
                    }

                    // 4. 复制代码
                    WingMiniAction(
                        label = "复制",
                        icon = AppIcons.Action.Copy.outlined,
                        accentColor = Color(0xFF38BDF8),
                        isPrimary = false,
                        onClick = onCopyCode
                    )

                    // 5. 退出全屏独立按钮（带微透晶体底衬）
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEF4444).copy(alpha = 0.15f))
                            .border(0.6.dp, Color(0xFFEF4444).copy(alpha = 0.35f), CircleShape)
                            .bouncyPress(scaleDown = 0.85f)
                            .clickable { onExitFullscreen() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Editor.FullscreenExit.outlined,
                            contentDescription = "退出全屏",
                            tint = Color(0xFFF87171),
                            modifier = Modifier.size(15.5.dp)
                        )
                    }
                }
            }
        }
        }
    }
}

/**
 * 灵动展翼微晶磨砂操作按键 (Frosted Acrylic Micro-Action Pill)
 * 采用 Apple Specular Rim 拟态光照与亚克力微透高光，兼具轻薄晶莹与实体微动开关质感
 */
@Composable
private fun WingMiniAction(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chipShape = RoundedCornerShape(12.dp)

    // 晶体背景渐变：Primary 态呈现高饱和流体渐变，常规态呈现微透高光磨砂
    val backgroundBrush = remember(isPrimary, accentColor) {
        if (isPrimary) {
            Brush.verticalGradient(
                colors = listOf(
                    accentColor,
                    accentColor.copy(alpha = 0.82f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.10f),
                    Color.White.copy(alpha = 0.04f)
                )
            )
        }
    }

    // 微光拟态描边：顶部受光反射、底部柔光渗透
    val borderBrush = remember(isPrimary, accentColor) {
        if (isPrimary) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.40f),
                    Color.White.copy(alpha = 0.10f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.45f),
                    accentColor.copy(alpha = 0.15f)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .heightIn(min = 28.dp)
            .clip(chipShape)
            .background(backgroundBrush)
            .border(
                width = 0.75.dp,
                brush = borderBrush,
                shape = chipShape
            )
            .bouncyPress(scaleDown = 0.90f)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isPrimary) Color.White else accentColor,
                modifier = Modifier.size(12.5.dp)
            )
            Spacer(modifier = Modifier.width(3.5.dp))
            Text(
                text = label,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isPrimary) Color.White else Color(0xFFF4F4F5),
                maxLines = 1
            )
        }
    }
}


