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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.SnippetEntity
import com.example.ui.util.rememberAppHaptics
import kotlinx.coroutines.delay

/**
 * 真正沉浸式全屏预览与代码阅读组件
 *
 * 特性：
 * 1. 真正的全屏无界展示：打通系统状态栏与导航栏，彻底消除窗口化边框、圆角与留白割裂感。
 * 2. 一体化黑曜石毛玻璃悬浮胶囊：收起与展开状态共享统一的高级质感与深色调，杜绝颜色突兀跳变。
 * 3. 极度克制的功能集：仅保留全屏阅读/预览核心交互（退出、标题语言信息、HTML/代码切换、代码折行、一键复制、极简隐退）。
 */
@Composable
fun FullscreenViewerModal(
    snippet: SnippetEntity,
    initialThemeType: CodeThemeType,
    initialIsPreview: Boolean = false,
    onDismiss: () -> Unit,
    onEdit: (SnippetEntity) -> Unit = {},
    onToggleStar: (Long) -> Unit = {},
    onSyncGit: (SnippetEntity) -> Unit = {},
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val themeColors = remember(initialThemeType) { CodeThemes.getTheme(initialThemeType) }

    val isHtmlSnippet = remember(snippet.category, snippet.content) {
        snippet.category.equals("HTML", ignoreCase = true) ||
            snippet.content.contains("<html", ignoreCase = true) ||
            snippet.content.contains("<!DOCTYPE", ignoreCase = true) ||
            snippet.content.contains("<div", ignoreCase = true)
    }

    var isPreviewActive by remember(snippet.id) {
        mutableStateOf(if (isHtmlSnippet) initialIsPreview else false)
    }

    var isChromeVisible by remember { mutableStateOf(true) }
    var isWordWrap by remember { mutableStateOf(false) }
    var previewBg by remember { mutableStateOf(PreviewBackground.LIGHT) }
    var reloadPreviewTrigger by remember { mutableStateOf(0) }

    // 默认在无操作一段时间后自动弱化常驻感（仅在网页预览模式开启温和隐退）
    LaunchedEffect(isChromeVisible, isPreviewActive) {
        if (isChromeVisible && isPreviewActive) {
            delay(4500)
            isChromeVisible = false
        }
    }

    BackHandler {
        onDismiss()
    }

    // 统一的黑曜石纯黑底色，使 OLED 前摄挖孔完美融入灵动岛体，无任何色差
    val islandBg = Color(0xFF000000)
    val islandBorder = BorderStroke(1.dp, Color(0x33FFFFFF))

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val isDarkCanvas = initialThemeType != CodeThemeType.CLEAN_LIGHT && !(isHtmlSnippet && isPreviewActive && previewBg == PreviewBackground.LIGHT)

        // 配置 Dialog Window 实现真正的 100% 满屏无界绘制，穿透状态栏和刘海，并真隐藏状态栏（沉浸模式）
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

                    // 针对小米17（HyperOS 3）真隐藏状态栏与手势条沉浸式适配
                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                    insetsControllerRef = insetsController
                    insetsController.isAppearanceLightStatusBars = !isDarkCanvas
                    insetsController.isAppearanceLightNavigationBars = !isDarkCanvas

                    // 轻扫短暂显示后自动再次隐藏（BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE）
                    insetsController.systemBarsBehavior =
                        WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    // 彻底真隐藏状态栏（真正无界全屏）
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
                // 退出全屏时稳妥恢复状态栏显示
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasBg)
                .testTag("fullscreen_viewer_container")
        ) {
            // 核心视图区：真正 100% 无界满屏渲染（Full Bleed），彻底去除任何死区与强制下推
            if (isHtmlSnippet && isPreviewActive) {
                HtmlPreviewView(
                    htmlContent = snippet.content,
                    previewBg = previewBg,
                    reloadTrigger = reloadPreviewTrigger,
                    hasRoundedCorners = false,
                    hasBorder = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding(),
                    onToast = onToast
                )
            } else {
                val codeLang = remember(snippet.category) {
                    com.example.data.model.CodeLanguage.fromDisplayName(snippet.category)
                }
                // 去除卡片圆角和边框，浑然一体的真全屏代码画卷
                // 顶部留足避让灵动岛与前摄的安全上边距（展开态56dp，纯净收起态48dp），第一行代码绝不与灵动岛重叠！
                SoraCodeEditorView(
                    content = snippet.content,
                    language = codeLang,
                    themeType = initialThemeType,
                    isDarkTheme = initialThemeType != CodeThemeType.CLEAN_LIGHT,
                    isReadOnly = true,
                    isWordWrap = isWordWrap,
                    hasBorder = false,
                    hasRoundedCorners = false,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = if (isChromeVisible) 56.dp else 48.dp)
                        .navigationBarsPadding()
                )
            }

            // 方案 B：小米 HyperOS 3 / iOS 风格·黑曜石多维控制岛 (展开态)
            // 纯黑底色浑然一体包裹前摄挖孔，正中央 48dp 为镜头避让禁区，两侧羽翼严格对称约束在屏幕半区
            AnimatedVisibility(
                visible = isChromeVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 7.dp, start = 8.dp, end = 8.dp)
                    .widthIn(max = 640.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = islandBg,
                    shadowElevation = 12.dp,
                    border = islandBorder
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val halfWidth = maxWidth / 2
                        // 正中央 48dp 挖孔镜头禁入保留区（Camera Sanctuary）：纯黑空槽，绝对不放置任何文字或图标！
                        val wingMaxWidth = (halfWidth - 26.dp).coerceAtLeast(80.dp)

                        // 1. 中央前摄挖孔避让槽（严格居中于屏幕中心线）
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(width = 48.dp, height = 36.dp)
                        )

                        // 2. 左侧羽翼：返回键 + 分割线 + 标题 + 语言标（严格约束在屏幕左半区，永不侵入中线）
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .widthIn(max = wingMaxWidth)
                        ) {
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    onDismiss()
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .testTag("fullscreen_btn_exit_top")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "退出全屏",
                                    tint = Color.White.copy(alpha = 0.95f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(2.dp))

                            Box(
                                modifier = Modifier
                                    .width(1.dp)
                                    .height(13.dp)
                                    .background(Color.White.copy(alpha = 0.22f))
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            Text(
                                text = snippet.title,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.95f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF3B82F6).copy(alpha = 0.3f)
                            ) {
                                Text(
                                    text = snippet.category,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF93C5FD),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        }

                        // 3. 右侧羽翼：核心操作药丸组（严格约束在屏幕右半区，永不侵入中线）
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .widthIn(max = wingMaxWidth)
                        ) {
                            // HTML 模式切换药丸（源码 vs 预览）
                            if (isHtmlSnippet) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isPreviewActive) Color(0xFF2563EB).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.12f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isPreviewActive) Color(0xFF60A5FA).copy(alpha = 0.7f) else Color.White.copy(alpha = 0.18f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable {
                                            haptics.tick()
                                            isPreviewActive = !isPreviewActive
                                        }
                                        .testTag("fullscreen_btn_toggle_view")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPreviewActive) Icons.Default.Code else Icons.Default.Preview,
                                            contentDescription = if (isPreviewActive) "源码" else "预览",
                                            tint = if (isPreviewActive) Color(0xFF93C5FD) else Color.White.copy(alpha = 0.9f),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = if (isPreviewActive) "源码" else "预览",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isPreviewActive) Color(0xFF93C5FD) else Color.White.copy(alpha = 0.9f)
                                        )
                                    }
                                }

                                if (isPreviewActive) {
                                    IconButton(
                                        onClick = {
                                            haptics.tick()
                                            reloadPreviewTrigger++
                                            showModalToast("已重新渲染网页")
                                        },
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .testTag("fullscreen_btn_refresh_preview")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "刷新网页",
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                            }

                            // 代码自动折行开关
                            if (!isPreviewActive) {
                                IconButton(
                                    onClick = {
                                        haptics.tick()
                                        isWordWrap = !isWordWrap
                                        showModalToast(if (isWordWrap) "已开启自动折行" else "已开启长行横向滚动")
                                    },
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .testTag("fullscreen_btn_word_wrap")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.WrapText,
                                        contentDescription = "自动折行",
                                        tint = if (isWordWrap) Color(0xFF60A5FA) else Color.White.copy(alpha = 0.8f),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }

                            // 一键复制代码
                            IconButton(
                                onClick = {
                                    haptics.success()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("code", snippet.content)
                                    clipboard.setPrimaryClip(clip)
                                    showModalToast("代码已复制到剪贴板")
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .testTag("fullscreen_btn_copy")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "复制全部代码",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }

                            // 收起进入灵动岛胶囊常驻模式
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    isChromeVisible = false
                                    showModalToast("已进入纯净阅读模式，轻触灵动岛展开")
                                },
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .testTag("fullscreen_btn_hide_chrome")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = "收起控制栏",
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 方案 B：HyperOS 3 灵动岛微型呼吸胶囊（常驻收起态）
            // 纯黑底色浑然一体包裹前摄挖孔，正中央 40dp 专留给前摄镜头，左侧退出圆标，右侧展开微标，绝对无文字被挖孔遮挡！
            AnimatedVisibility(
                visible = !isChromeVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 7.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = islandBg,
                    shadowElevation = 10.dp,
                    border = islandBorder,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.tick()
                            isChromeVisible = true
                        }
                        .testTag("fullscreen_zero_chrome_pill")
                ) {
                    Box(
                        modifier = Modifier
                            .width(108.dp)
                            .height(36.dp)
                            .padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        // 左翼：极速退出全屏微按钮
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onDismiss()
                            },
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .size(24.dp)
                                .clip(CircleShape)
                                .testTag("fullscreen_btn_exit_top_mini")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "退出全屏",
                                tint = Color.White.copy(alpha = 0.95f),
                                modifier = Modifier.size(14.dp)
                            )
                        }

                        // 正中央：专属于打孔摄像头的 40dp 纯黑禁区！严禁任何文字在此居中！
                        Box(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .size(width = 40.dp, height = 30.dp)
                        )

                        // 右翼：展开提示微标
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "展开灵动岛",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // 灵动岛下方专属悬浮气泡通知（保证无论在何时弹出，都绝对安全悬浮于灵动岛和前摄下方，顶边距 56dp）
            AnimatedVisibility(
                visible = modalToastMessage != null,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xF40A0F1A),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.4f)),
                    shadowElevation = 8.dp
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
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = modalToastMessage ?: "",
                            fontSize = 11.5.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
