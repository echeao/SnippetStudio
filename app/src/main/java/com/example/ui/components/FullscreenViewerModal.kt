package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Preview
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * 径向扇形菜单项数据结构
 */
private data class RadialMenuItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val tintColor: Color,
    val badgeText: String? = null,
    val onClick: () -> Unit
)

/**
 * Xiaomi 17 旗舰级标准：极致沉浸大视界全屏代码阅读与原地编辑组件
 *
 * 核心创新架构：
 * 1. 【物理挖孔绝对避让】：采用真实物理开孔（displayCutout）计算安全下沿，彻底解决全屏隐藏状态栏后顶栏压在摄像头上的问题；
 * 2. 【滚动联动浮动标题栏】：居中悬浮毛玻璃，向上滑动自然隐去，向下滑动顺滑浮现；
 * 3. 【无界扇形菜单展开层】：解绑尺寸锁，扇形菜单子项拥有完整自由宽度，文字微标签与彩色微球 100% 饱满渲染；
 * 4. 【主悬浮胶囊绝对锁定】：以右下角为物理坐标基准，无论展开收起绝对不发生位移漂移；
 * 5. 【原地全屏编辑】：全屏下点击编辑直接原地激活光标并升起键盘与符号栏，保存后原地恢复！
 */
@Composable
fun FullscreenViewerModal(
    snippet: SnippetEntity,
    initialThemeType: CodeThemeType,
    initialIsPreview: Boolean = false,
    onDismiss: () -> Unit,
    onEdit: (SnippetEntity) -> Unit = {},
    onSave: ((id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit)? = null,
    onToggleStar: (Long) -> Unit = {},
    onSyncGit: (SnippetEntity) -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val themeColors = remember(initialThemeType) { CodeThemes.getTheme(initialThemeType) }

    // 编辑状态机
    var isEditingMode by remember { mutableStateOf(false) }
    var currentContent by remember(snippet.content) { mutableStateOf(snippet.content) }
    var editorInstance by remember { mutableStateOf<CodeEditor?>(null) }

    val isHtmlSnippet = remember(snippet.category, currentContent) {
        snippet.category.equals("HTML", ignoreCase = true) ||
            currentContent.contains("<html", ignoreCase = true) ||
            currentContent.contains("<!DOCTYPE", ignoreCase = true) ||
            currentContent.contains("<div", ignoreCase = true)
    }

    var isPreviewActive by remember(snippet.id) {
        mutableStateOf(if (isHtmlSnippet) initialIsPreview else false)
    }

    var isWordWrap by remember { mutableStateOf(false) }
    var previewBg by remember { mutableStateOf(PreviewBackground.LIGHT) }
    var reloadPreviewTrigger by remember { mutableStateOf(0) }

    // 🌟 顶部浮动标题栏显隐状态（支持滚动感知联动）
    var isHeaderVisible by remember { mutableStateOf(true) }

    // 扇形菜单展开状态
    var isMenuExpanded by remember { mutableStateOf(false) }

    // 胶囊闲置呼吸隐退（用户专注阅读代码时变淡为 30% 透明度）
    var isCapsuleDimmed by remember { mutableStateOf(false) }
    LaunchedEffect(isMenuExpanded, isEditingMode) {
        if (!isMenuExpanded && !isEditingMode) {
            isCapsuleDimmed = false
            delay(3800)
            isCapsuleDimmed = true
        } else {
            isCapsuleDimmed = false
        }
    }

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

    BackHandler {
        if (isMenuExpanded) {
            haptics.tick()
            isMenuExpanded = false
        } else if (isEditingMode) {
            haptics.confirm()
            isEditingMode = false
            showModalToast("已退出编辑模式")
        } else {
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isEditingMode) onDismiss()
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val isDarkCanvas = initialThemeType != CodeThemeType.CLEAN_LIGHT && !(isHtmlSnippet && isPreviewActive && previewBg == PreviewBackground.LIGHT)

        // 配置 Dialog Window 真全屏穿透并彻底隐藏状态栏
        val view = LocalView.current
        DisposableEffect(view, isDarkCanvas) {
            var parent = view.parent
            var insetsControllerRef: WindowInsetsControllerCompat? = null
            while (parent != null) {
                if (parent is DialogWindowProvider) {
                    val window = parent.window
                    window.setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    window.setDimAmount(0f)
                    window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    @Suppress("DEPRECATION")
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT

                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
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
                    break
                }
                parent = parent.parent
            }
            onDispose {
                insetsControllerRef?.show(WindowInsetsCompat.Type.statusBars())
            }
        }

        val canvasBg = if (isHtmlSnippet && isPreviewActive) {
            when (previewBg) {
                PreviewBackground.LIGHT -> Color(0xFFFFFFFF)
                PreviewBackground.DARK -> Color(0xFF0F172A)
                PreviewBackground.TRANSPARENT -> Color.Transparent
            }
        } else {
            themeColors.background
        }

        // 🌟 计算真实的物理前摄挖孔避让高度（状态栏即便软件隐藏，物理挖孔硬件高度也绝对稳固保留）
        val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val topCutoutSafePadding = max(max(cutoutTop, statusBarTop), 36.dp) + 8.dp
        // 动态计算顶部留白：当顶栏随着上滑隐藏时，顶部留白平滑缩小为仅保留防挖孔物理安全距离；顶栏浮现时展开留白给顶栏
        val codeCanvasTopPadding by androidx.compose.animation.core.animateDpAsState(
            targetValue = if (isHeaderVisible && !isEditingMode) topCutoutSafePadding + 52.dp else topCutoutSafePadding + 4.dp,
            animationSpec = androidx.compose.animation.core.spring(stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow),
            label = "codeCanvasTopPadding"
        )

        // 🌟 核心视图：真正 100% 满屏代码画布
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasBg)
                .testTag("fullscreen_viewer_container")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding()
            ) {
                // 1. 核心代码/HTML画卷区（通过 topCutoutSafePadding 彻底避开前摄挖孔与大圆角吃字）
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (isHtmlSnippet && isPreviewActive) {
                        HtmlPreviewView(
                            htmlContent = currentContent,
                            previewBg = previewBg,
                            reloadTrigger = reloadPreviewTrigger,
                            hasRoundedCorners = false,
                            hasBorder = false,
                            onScrollChange = { scrollY, oldScrollY ->
                                val diff = scrollY - oldScrollY
                                if (diff > 14 && isHeaderVisible) {
                                    isHeaderVisible = false
                                } else if (diff < -14 && !isHeaderVisible) {
                                    isHeaderVisible = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = codeCanvasTopPadding),
                            onToast = onToast
                        )
                    } else {
                        val codeLang = remember(snippet.category) {
                            CodeLanguage.fromDisplayName(snippet.category)
                        }

                        // 真全屏代码编辑器：支持原地从只读模式切换到编辑模式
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
                                // 原生 View 滚动联动监听：滚动超过阈值时控制顶栏显隐
                                editor.setOnScrollChangeListener { _, _, scrollY, _, oldScrollY ->
                                    val diff = scrollY - oldScrollY
                                    if (diff > 14 && isHeaderVisible) {
                                        isHeaderVisible = false
                                    } else if (diff < -14 && !isHeaderVisible) {
                                        isHeaderVisible = true
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = codeCanvasTopPadding, start = 4.dp, end = 4.dp)
                        )
                    }

                    // 专属气泡 Toast 浮标
                    androidx.compose.animation.AnimatedVisibility(
                        visible = modalToastMessage != null,
                        enter = fadeIn() + slideInVertically { -it },
                        exit = fadeOut() + slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = topCutoutSafePadding + 56.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDarkCanvas) Color(0xF0182234) else Color(0xF2F1F5F9),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
                            shadowElevation = 6.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = modalToastMessage ?: "",
                                    fontSize = 12.sp,
                                    color = if (isDarkCanvas) Color.White else Color(0xFF0F172A),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }

                // 2. 原地全屏编辑时的底部辅助符号条（跟随软键盘弹起）
                if (isEditingMode) {
                    CodeSymbolAccessoryBar(
                        onInsertSymbol = { sym ->
                            haptics.tick()
                            editorInstance?.let { editor ->
                                editor.insertText(sym, sym.length)
                            }
                        },
                        onUndo = {
                            haptics.tick()
                            editorInstance?.undo()
                        },
                        onRedo = {
                            haptics.tick()
                        },
                        onHideKeyboard = {
                            haptics.tick()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isDarkCanvas) Color(0xFF0F172A) else Color(0xFFF1F5F9))
                    )
                }
            }

            // 🌟 3. 顶部滚动联动浮动标题栏 (Floating Glass Header)
            // 采用 topCutoutSafePadding 严格避开前摄挖孔与物理大圆角，向上滑动自然收起，向下滑动顺滑浮现
            androidx.compose.animation.AnimatedVisibility(
                visible = isHeaderVisible && !isEditingMode,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topCutoutSafePadding, start = 16.dp, end = 16.dp)
                    .fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (isDarkCanvas) Color(0xEE1E293B) else Color(0xF5FFFFFF),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (isDarkCanvas) Color(0x3338BDF8) else Color(0x22000000)
                    ),
                    shadowElevation = 8.dp,
                    modifier = Modifier.height(44.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 返回按钮
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .bouncyPress(scaleDown = 0.88f)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "退出全屏",
                                tint = if (isDarkCanvas) Color.White.copy(alpha = 0.95f) else Color.Black.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        // 细分割线
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(14.dp)
                                .background(
                                    if (isDarkCanvas) Color.White.copy(alpha = 0.2f) else Color.Black.copy(alpha = 0.15f)
                                )
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        // 代码标题（粗体加黑，长文本从容展示）
                        Text(
                            text = snippet.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkCanvas) Color.White else Color(0xFF0F172A),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        // 语言高亮 Chip
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color(0xFF3B82F6).copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = snippet.category,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF3B82F6),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            // 🌟 4. 展开菜单时的半透明遮罩背景（点击任意空白处收起菜单）
            val menuProgress by animateFloatAsState(
                targetValue = if (isMenuExpanded) 1f else 0f,
                animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                label = "radial_menu_progress"
            )

            if (menuProgress > 0.01f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.45f * menuProgress))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            haptics.tick()
                            isMenuExpanded = false
                        }
                )
            }

            // 🌟 5. 径向扇形展开菜单 (Radial Fan Arc Menu) 与主悬浮胶囊
            // 采用全屏自由测量覆盖层，解绑尺寸死锁，标签与图标饱满显示，主球严格锁定在右下角
            RadialArcCapsuleOverlay(
                isExpanded = isMenuExpanded,
                expandProgress = menuProgress,
                isEditingMode = isEditingMode,
                isCapsuleDimmed = isCapsuleDimmed,
                isDarkCanvas = isDarkCanvas,
                isHtmlSnippet = isHtmlSnippet,
                isPreviewActive = isPreviewActive,
                isWordWrap = isWordWrap,
                onToggleExpand = {
                    if (isEditingMode) {
                        // 编辑模式下，主按钮充当“完成保存”
                        haptics.confirm()
                        onSave?.invoke(
                            snippet.id,
                            snippet.title,
                            snippet.category,
                            currentContent,
                            snippet.isStarred,
                            snippet.tags
                        )
                        isEditingMode = false
                        showModalToast("✨ 已成功保存修改")
                    } else {
                        // 阅读模式下，切换扇形菜单展开/收起
                        haptics.spin()
                        isCapsuleDimmed = false
                        isMenuExpanded = !isMenuExpanded
                    }
                },
                onExitFullscreen = {
                    haptics.tick()
                    isMenuExpanded = false
                    onDismiss()
                },
                onEnterEditMode = {
                    haptics.confirm()
                    isMenuExpanded = false
                    isEditingMode = true
                    showModalToast("已进入全屏编辑模式")
                },
                onCopyCode = {
                    haptics.confirm()
                    isMenuExpanded = false
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("Code Snippet", currentContent)
                    clipboard.setPrimaryClip(clip)
                    showModalToast("已成功复制完整代码")
                },
                onToggleWordWrap = {
                    haptics.tick()
                    isWordWrap = !isWordWrap
                    showModalToast(if (isWordWrap) "已开启自动折行" else "已切换横向滚动")
                },
                onTogglePreview = {
                    haptics.tick()
                    isPreviewActive = !isPreviewActive
                    isMenuExpanded = false
                }
            )
        }
    }
}

/**
 * 径向扇形悬浮胶囊全覆盖系统 (Radial Arc Capsule Overlay)
 *
 * 架构特点：
 * 1. 采用自由测量全屏覆盖层，彻底消除子元素被强制裁剪压缩的 Bug；
 * 2. 主悬浮球严格锚定在右下角（距右 20dp、距底 26dp），绝无任何位移漂移；
 * 3. 扇形菜单微球向左上方（175° ~ 270°）弧形展开；
 * 4. 每个微球左侧伴随独立微胶囊文字标签，错落排布，无重叠、图标清晰完整展现。
 */
@Composable
private fun BoxScope.RadialArcCapsuleOverlay(
    isExpanded: Boolean,
    expandProgress: Float,
    isEditingMode: Boolean,
    isCapsuleDimmed: Boolean,
    isDarkCanvas: Boolean,
    isHtmlSnippet: Boolean,
    isPreviewActive: Boolean,
    isWordWrap: Boolean,
    onToggleExpand: () -> Unit,
    onExitFullscreen: () -> Unit,
    onEnterEditMode: () -> Unit,
    onCopyCode: () -> Unit,
    onToggleWordWrap: () -> Unit,
    onTogglePreview: () -> Unit
) {
    // 扇形弹射半径：加大至 118dp，确保弧长充裕，各个微单元之间留有大片呼吸空间
    val fanRadiusDp = 118.dp
    val density = androidx.compose.ui.platform.LocalDensity.current
    val fanRadiusPx = with(density) { fanRadiusDp.toPx() }

    // 构建扇形菜单项列表（精炼双字标签，极致紧凑高级）
    val menuItems = remember(isHtmlSnippet, isPreviewActive, isWordWrap) {
        mutableListOf<RadialMenuItem>().apply {
            // 1. 退出全屏 (正上方)
            add(
                RadialMenuItem(
                    id = "exit",
                    label = "退出",
                    icon = Icons.Default.FullscreenExit,
                    tintColor = Color(0xFFEF4444),
                    onClick = onExitFullscreen
                )
            )
            // 2. 原地编辑 (斜上)
            add(
                RadialMenuItem(
                    id = "edit",
                    label = "编辑",
                    icon = Icons.Default.Edit,
                    tintColor = Color(0xFF3B82F6),
                    onClick = onEnterEditMode
                )
            )
            // 3. 一键复制 (斜左上)
            add(
                RadialMenuItem(
                    id = "copy",
                    label = "复制",
                    icon = Icons.Default.ContentCopy,
                    tintColor = Color(0xFF10B981),
                    onClick = onCopyCode
                )
            )
            // 4. 代码折行 (左偏上)
            add(
                RadialMenuItem(
                    id = "wrap",
                    label = if (isWordWrap) "单行" else "折行",
                    icon = Icons.AutoMirrored.Filled.WrapText,
                    tintColor = if (isWordWrap) Color(0xFF3B82F6) else Color(0xFFF59E0B),
                    badgeText = if (isWordWrap) "ON" else null,
                    onClick = onToggleWordWrap
                )
            )
            // 5. 若为 HTML 代码，加入源码/预览切换 (正左方)
            if (isHtmlSnippet) {
                add(
                    RadialMenuItem(
                        id = "preview",
                        label = if (isPreviewActive) "源码" else "预览",
                        icon = if (isPreviewActive) Icons.Default.Code else Icons.Default.Preview,
                        tintColor = Color(0xFF8B5CF6),
                        onClick = onTogglePreview
                    )
                )
            }
        }
    }

    // 角度分布：向左上方（第二象限 170° ~ 270°）均匀扇形舒展
    val count = menuItems.size
    val startAngleDeg = 270.0 // 正上方 (exit)
    val endAngleDeg = 170.0   // 正左方
    val stepAngleDeg = if (count > 1) (endAngleDeg - startAngleDeg) / (count - 1) else 0.0

    // 胶囊透明度动画
    val capsuleAlpha by animateFloatAsState(
        targetValue = if (isCapsuleDimmed) 0.35f else 1.0f,
        label = "capsule_alpha"
    )

    // 胶囊背景色
    val capsuleBg by animateColorAsState(
        targetValue = if (isEditingMode) {
            Color(0xFF2563EB)
        } else if (isDarkCanvas) {
            Color(0xEE1E293B)
        } else {
            Color(0xF5FFFFFF)
        },
        label = "capsule_bg"
    )

    // 🌟 外层容器充满屏幕右下角区域，允许子项自由向外展开，绝不限制子项宽度！
    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(end = 20.dp, bottom = if (isEditingMode) 56.dp else 26.dp)
    ) {
        // 🌟 A. 扇形弹射微单元（图上文下一体化径向单元，彻底消灭横向挤压与相撞重叠！）
        if (expandProgress > 0.01f) {
            menuItems.forEachIndexed { index, item ->
                val angleDeg = startAngleDeg + index * stepAngleDeg
                val angleRad = angleDeg * (PI / 180.0)
                val offsetX = (fanRadiusPx * cos(angleRad) * expandProgress).roundToInt()
                val offsetY = (fanRadiusPx * sin(angleRad) * expandProgress).roundToInt()

                // 以右下角主球为锚点，向左上方施加圆弧位移，每个子项自身是垂直图文对齐
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset { IntOffset(offsetX, offsetY) }
                        .scale(0.3f + 0.7f * expandProgress)
                        .alpha(expandProgress)
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() }
                        ) {
                            item.onClick()
                        }
                        .testTag("radial_item_${item.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // 1. 上方：彩色发光圆形功能微球
                    Surface(
                        shape = CircleShape,
                        color = if (isDarkCanvas) Color(0xF41E293B) else Color(0xF9FFFFFF),
                        border = BorderStroke(1.2.dp, item.tintColor.copy(alpha = 0.55f)),
                        shadowElevation = 8.dp,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .bouncyPress(scaleDown = 0.86f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                tint = item.tintColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // 2. 下方：极简微胶囊文字标签（图文自洽居中，绝对不向外侧伸出，彻底杜绝重叠！）
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDarkCanvas) Color(0xF20F172A) else Color(0xF8FFFFFF),
                        border = BorderStroke(0.8.dp, item.tintColor.copy(alpha = 0.35f)),
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = item.label,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkCanvas) Color.White.copy(alpha = 0.95f) else Color(0xFF0F172A),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 🌟 B. 核心主悬浮胶囊按钮 (严格锁定在右下角，绝无位移漂移)
        val rotationDegree by animateFloatAsState(
            targetValue = if (isExpanded) 45f else 0f,
            animationSpec = spring(dampingRatio = 0.75f, stiffness = 450f),
            label = "fab_rotation"
        )

        Surface(
            shape = RoundedCornerShape(26.dp),
            color = capsuleBg.copy(alpha = capsuleAlpha),
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = if (isEditingMode) {
                        listOf(Color(0xFF60A5FA), Color(0xFF2563EB))
                    } else if (isDarkCanvas) {
                        listOf(Color(0x5538BDF8), Color(0x22FFFFFF))
                    } else {
                        listOf(Color(0x33000000), Color(0x15000000))
                    }
                )
            ),
            shadowElevation = if (isCapsuleDimmed) 4.dp else 10.dp,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .size(if (isEditingMode) 104.dp else 52.dp, 52.dp)
                .clip(RoundedCornerShape(26.dp))
                .bouncyPress(scaleDown = 0.90f)
                .clickable {
                    onToggleExpand()
                }
                .testTag("fullscreen_capsule_fab")
        ) {
            if (isEditingMode) {
                // 编辑态：高亮药丸形态「✓ 完成保存」
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "保存修改",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "完成保存",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else {
                // 阅读态：精致灵动微球（图标清晰饱满）
                Box(
                    modifier = Modifier.size(52.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.Close else Icons.Default.Menu,
                        contentDescription = "工具菜单",
                        tint = if (isDarkCanvas) Color.White else Color(0xFF0F172A),
                        modifier = Modifier
                            .size(22.dp)
                            .rotate(rotationDegree)
                    )
                }
            }
        }
    }
}
