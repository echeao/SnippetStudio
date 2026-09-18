package com.example.ui.components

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
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ui.util.HyperOsSpringSpecs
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
import com.example.ui.components.icon.AppIcons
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
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.SnippetEntity
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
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
 * Xiaomi 17 旗舰级标准：极致沉浸大视界全屏代码阅读与原地编辑组件
 *
 * 核心创新架构：
 * 1. 【100% 满屏无界穿透】：彻底去除顶部任何盖板空白区域，代码画布从屏幕第 0 像素铺展至边缘；
 * 2. 【灵动岛小胶囊 (图一收起态)】：居中横跨包裹前置微孔摄像头，左侧鼠标图标、右侧退出图标，微孔完美融入纯黑；
 * 3. 【灵动岛操作大卡片 (图二展开态)】：轻触流体弹簧展开深色操作大卡片，内嵌编辑、复制、折行、预览等核心操作；
 * 4. 【极简无杂质】：彻底移除右下角悬浮按钮，纯粹如画卷。
 */
@Composable
fun FullscreenViewerModal(
    snippet: SnippetEntity,
    initialThemeType: CodeThemeType,
    initialIsPreview: Boolean = false,
    initialIsDesktopMode: Boolean = false,
    isWordWrap: Boolean = false,
    onToggleWordWrap: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onEdit: (SnippetEntity) -> Unit = {},
    onSave: ((id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit)? = null,
    onToggleStar: (Long) -> Unit = {},
    onSyncGit: (SnippetEntity) -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val preferences = remember { com.example.data.local.GitPreferences(context) }
    val keyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val themeColors = remember(initialThemeType) { CodeThemes.getTheme(initialThemeType) }

    // 编辑状态机
    var isEditingMode by remember { mutableStateOf(false) }
    var currentContent by remember(snippet.content) { mutableStateOf(snippet.content) }
    var editorInstance by remember { mutableStateOf<CodeEditor?>(null) }

    val isMarkdownSnippet = remember(snippet.category) {
        snippet.category.equals("Markdown", ignoreCase = true)
    }

    val isHtmlSnippet = remember(snippet.category, currentContent) {
        snippet.category.equals("HTML", ignoreCase = true) ||
            currentContent.contains("<html", ignoreCase = true) ||
            currentContent.contains("<!DOCTYPE", ignoreCase = true) ||
            currentContent.contains("<div", ignoreCase = true)
    }

    val isPreviewSupported = isHtmlSnippet || isMarkdownSnippet

    var isPreviewActive by remember(snippet.id) {
        mutableStateOf(if (isPreviewSupported) initialIsPreview else false)
    }

    // 桌面视口模式状态（与卡片查看器保持双向联通）
    var isDesktopMode by remember(snippet.id) {
        mutableStateOf(initialIsDesktopMode)
    }

    val isDarkTheme = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }
    val defaultPreviewBg = remember(isDarkTheme, initialThemeType) {
        if (isDarkTheme || initialThemeType != CodeThemeType.CLEAN_LIGHT) {
            PreviewBackground.DARK
        } else {
            PreviewBackground.LIGHT
        }
    }
    var previewBg by remember(defaultPreviewBg) { mutableStateOf(defaultPreviewBg) }
    var reloadPreviewTrigger by remember { mutableStateOf(0) }

    // 🌟 灵动岛展开状态（方案C：默认进入全屏呈现精致小胶囊，按需轻触呼出展翼）
    var isIslandExpanded by remember { mutableStateOf(false) }
    var isAtTop by remember { mutableStateOf(true) }

    // 专属轻量气泡 Toast
    var modalToastMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(modalToastMessage) {
        if (modalToastMessage != null) {
            delay(2200)
            modalToastMessage = null
        }
    }
    val showModalToast: (String) -> Unit = { msg ->
        modalToastMessage = msg
        onToast(msg)
    }

    // 🌟 Xiaomi 17 物理级视窗进退场流体动效体系 (进场轻回弹展开，退场紧致下潜)
    val coroutineScope = rememberCoroutineScope()
    var isExiting by remember { mutableStateOf(false) }
    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = HyperOsSpringSpecs.WindowEnter
        )
    }

    val dismissWithAnimation: () -> Unit = remember(onDismiss) {
        {
            if (!isExiting) {
                isExiting = true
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

    BackHandler {
        if (isIslandExpanded) {
            haptics.tick()
            isIslandExpanded = false
        } else if (isEditingMode) {
            haptics.confirm()
            isEditingMode = false
            showModalToast("已退出编辑模式")
        } else {
            dismissWithAnimation()
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isEditingMode) dismissWithAnimation()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val isDarkCanvas = initialThemeType != CodeThemeType.CLEAN_LIGHT && !(isPreviewSupported && isPreviewActive && previewBg == PreviewBackground.LIGHT)
        val density = androidx.compose.ui.platform.LocalDensity.current

        // 🌟 核心自愈：实时捕获 Dialog Window 真实物理软键盘高度（彻底解决 Compose 全屏沉浸 Dialog 下 imePadding 恒为 0 的系统级缺陷）
        var imeBottomInsetDp by remember { mutableStateOf(0.dp) }
        var navBottomInsetDp by remember { mutableStateOf(0.dp) }

        // 配置 Dialog Window 真全屏穿透并挂载 Insets 监听
        val view = LocalView.current
        DisposableEffect(view, isDarkCanvas) {
            var parent = view.parent
            var insetsControllerRef: WindowInsetsControllerCompat? = null
            var layoutListenerRef: ViewTreeObserver.OnGlobalLayoutListener? = null
            var targetDecorView: View? = null

            while (parent != null) {
                if (parent is DialogWindowProvider) {
                    val window = parent.window
                    val decorView = window.decorView
                    targetDecorView = decorView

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

                    val insetsController = WindowCompat.getInsetsController(window, decorView)
                    insetsControllerRef = insetsController
                    insetsController.isAppearanceLightStatusBars = !isDarkCanvas
                    insetsController.isAppearanceLightNavigationBars = !isDarkCanvas

                    insetsController.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    insetsController.hide(WindowInsetsCompat.Type.statusBars())

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        window.attributes = window.attributes.apply {
                            layoutInDisplayCutoutMode =
                                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        }
                    }

                    // 实时双轨更新软键盘与导航条高度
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

                    ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets ->
                        val imePx = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
                        val navPx = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                        imeBottomInsetDp = with(density) { imePx.toDp() }
                        if (navPx > 0) {
                            navBottomInsetDp = with(density) { navPx.toDp() }
                        }
                        insets
                    }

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

        val canvasBg = if (isPreviewSupported && isPreviewActive) {
            when (previewBg) {
                PreviewBackground.LIGHT -> Color(0xFFFFFFFF)
                PreviewBackground.DARK -> Color(0xFF0F172A)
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
        val canvasTranslationY by animateFloatAsState(
            targetValue = targetCanvasOffsetPx,
            animationSpec = spring(
                dampingRatio = 1.0f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "canvas_translation_y"
        )

        // 🌟 核心视口：真正 100% 满屏代码画卷 (Pure Bleed-to-Edge Canvas + GPU 物理流体展开下潜)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val progress = animProgress.value
                    // Xiaomi 17 物理流体展开与下潜：进场时由 0.92f 展开至 1.0f，Y 轴由 240dp 回弹归位；退场时高阻尼顺滑下潜
                    translationY = (1f - progress) * 240.dp.toPx()
                    scaleX = 0.92f + 0.08f * progress
                    scaleY = 0.92f + 0.08f * progress
                    alpha = progress.coerceIn(0f, 1f)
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
                            translationY = if (isEditingMode) 0f else canvasTranslationY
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
                                val updated = com.example.ui.markdown.MarkdownTaskHelper.toggleTaskAtLine(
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
                            themeType = initialThemeType,
                            isDarkTheme = initialThemeType != CodeThemeType.CLEAN_LIGHT,
                            isReadOnly = !isEditingMode,
                            isWordWrap = isWordWrap,
                            hasBorder = false,
                            hasRoundedCorners = false,
                            onContentChange = { newText ->
                                currentContent = newText
                            },
                            onEditorReady = { editor ->
                                editorInstance = editor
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

                // 2. 原地全屏编辑时的底部辅助符号条（适配软键盘自适应与全面屏小白条双态安全底座）
                if (isEditingMode) {
                    val barBg = if (isDarkCanvas) Color(0xFF0F172A) else Color(0xFFF1F5F9)
                    val dividerColor = if (isDarkCanvas) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = barBg
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 顶部微晶分割线（清晰界定代码画卷与输入辅助区域）
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.6.dp)
                                    .background(dividerColor)
                            )

                            // 刚性 44dp 快捷按键行（32dp 独立按键居中呈现，上下各留 6dp 呼吸感，绝不被任何键盘或父级压缩）
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                CodeSymbolAccessoryBar(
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
                                    onUndo = {
                                        haptics.tick()
                                        try {
                                            if (editorInstance?.canUndo() == true) {
                                                editorInstance?.undo()
                                            } else {
                                                Toast.makeText(context, "已无更早撤销历史", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (_: Exception) {}
                                    },
                                    onRedo = {
                                        haptics.tick()
                                        try {
                                            if (editorInstance?.canRedo() == true) {
                                                editorInstance?.redo()
                                            } else {
                                                Toast.makeText(context, "已无重做历史", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (_: Exception) {}
                                    },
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

            // 🌟 3. 灵动岛交互体系 (Dynamic Island System - 单行超薄展翼流)
            val islandTopOffset = 5.dp

            DynamicIslandSystem(
                isExpanded = isIslandExpanded,
                isEditingMode = isEditingMode,
                snippet = snippet,
                isPreviewSupported = isPreviewSupported,
                isPreviewActive = isPreviewActive,
                isWordWrap = isWordWrap,
                topPadding = islandTopOffset,
                onToggleExpand = {
                    haptics.spin()
                    isIslandExpanded = !isIslandExpanded
                },
                onExitFullscreen = {
                    haptics.tick()
                    dismissWithAnimation()
                },
                onToggleEditMode = {
                    haptics.confirm()
                    if (isEditingMode) {
                        onSave?.invoke(
                            snippet.id,
                            snippet.title,
                            snippet.category,
                            currentContent,
                            snippet.isStarred,
                            snippet.tags
                        )
                        isEditingMode = false
                        isIslandExpanded = false
                        showModalToast("✨ 已成功保存修改")
                    } else {
                        isEditingMode = true
                        isIslandExpanded = false
                        showModalToast("已进入全屏编辑模式")
                    }
                },
                onCopyCode = {
                    haptics.confirm()
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText(if (isMarkdownSnippet) "Markdown Text" else "Code Snippet", currentContent)
                    clipboard.setPrimaryClip(clip)
                    isIslandExpanded = false
                    showModalToast(if (isMarkdownSnippet && isPreviewActive) "已成功复制 Markdown 全文" else "已成功复制完整代码")
                },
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
                onTogglePreview = {
                    haptics.tick()
                    isPreviewActive = !isPreviewActive
                    isIslandExpanded = false
                },
                isDesktopMode = isDesktopMode,
                onToggleDesktopMode = {
                    haptics.tick()
                    isDesktopMode = !isDesktopMode
                    showModalToast(if (isDesktopMode) "已切换至电脑桌面视口 (1280px)" else "已切换至手机移动视口")
                },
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
    // 动态尺寸与圆角弹性插值：从 126dp 单行横向拉长至 320dp，高度仅轻微变动为 40dp
    val islandWidth by animateDpAsState(
        targetValue = if (isExpanded) 320.dp else 126.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "island_width"
    )
    val islandHeight by animateDpAsState(
        targetValue = if (isExpanded) 40.dp else 36.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "island_height"
    )
    val islandCorner by animateDpAsState(
        targetValue = if (isExpanded) 20.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 420f),
        label = "island_corner"
    )

    val islandShape = RoundedCornerShape(islandCorner)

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
        if (!isExpanded) {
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
            .height(28.dp)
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
            modifier = Modifier.padding(horizontal = 5.dp),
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
                color = if (isPrimary) Color.White else Color(0xFFF1F5F9),
                maxLines = 1
            )
        }
    }
}


