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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.WrapText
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

    // 统一的黑曜石深邃磨砂毛玻璃质感（收起和展开完全一致，不随浅色系统主题跳变为刺眼白底）
    val glassBg = Color(0xF2141A24)
    val glassBorder = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val isDarkCanvas = initialThemeType != CodeThemeType.CLEAN_LIGHT && !(isHtmlSnippet && isPreviewActive && previewBg == PreviewBackground.LIGHT)

        // 配置 Dialog Window 实现真正的 100% 满屏无界绘制，穿透状态栏和刘海
        val view = LocalView.current
        DisposableEffect(view, isDarkCanvas) {
            var parent = view.parent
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
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT

                    // 针对小米17（HyperOS）状态栏及虚拟/手势导航条的深浅色适配
                    val insetsController = WindowCompat.getInsetsController(window, window.decorView)
                    insetsController.isAppearanceLightStatusBars = !isDarkCanvas
                    insetsController.isAppearanceLightNavigationBars = !isDarkCanvas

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
            onDispose {}
        }

        val canvasBg = if (isHtmlSnippet && isPreviewActive) {
            when (previewBg) {
                PreviewBackground.LIGHT -> Color(0xFFF8FAFC)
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
            // 核心视图区：完全无界满屏
            if (isHtmlSnippet && isPreviewActive) {
                HtmlPreviewView(
                    htmlContent = snippet.content,
                    previewBg = previewBg,
                    reloadTrigger = reloadPreviewTrigger,
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = 54.dp)
                        .navigationBarsPadding(),
                    onToast = onToast
                )
            } else {
                val codeLang = remember(snippet.category) {
                    com.example.data.model.CodeLanguage.fromDisplayName(snippet.category)
                }
                // 去除卡片圆角和内凹边框，浑然一体的真全屏代码画卷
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
                        .statusBarsPadding()
                        .padding(top = 54.dp)
                        .navigationBarsPadding()
                )
            }

            // 方案 1：极简悬浮黑曜石控制胶囊 (展开态，纤薄精致仅 42dp)
            AnimatedVisibility(
                visible = isChromeVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp, start = 12.dp, end = 12.dp)
                    .widthIn(max = 620.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = glassBg,
                    shadowElevation = 8.dp,
                    border = glassBorder
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // 左侧：返回键 + 标题与轻量信息
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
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
                                    .height(14.dp)
                                    .background(Color.White.copy(alpha = 0.2f))
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = snippet.title,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.95f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            // 语言微型胶囊标
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color(0xFF3B82F6).copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = snippet.category,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF93C5FD),
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            Text(
                                text = "· ${snippet.lineCount}行",
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.55f),
                                maxLines = 1
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // 右侧：仅保留全屏预览真正需要的核心操作
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // HTML 模式切换药丸（源码 vs 预览）
                            if (isHtmlSnippet) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isPreviewActive) Color(0xFF2563EB).copy(alpha = 0.45f) else Color.White.copy(alpha = 0.12f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isPreviewActive) Color(0xFF60A5FA).copy(alpha = 0.6f) else Color.White.copy(alpha = 0.15f)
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
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPreviewActive) Icons.Default.Code else Icons.Default.Preview,
                                            contentDescription = if (isPreviewActive) "源码" else "预览",
                                            tint = if (isPreviewActive) Color(0xFF93C5FD) else Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = if (isPreviewActive) "看源码" else "看网页",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isPreviewActive) Color(0xFF93C5FD) else Color.White.copy(alpha = 0.85f)
                                        )
                                    }
                                }

                                if (isPreviewActive) {
                                    IconButton(
                                        onClick = {
                                            haptics.tick()
                                            reloadPreviewTrigger++
                                            onToast("已重新渲染网页")
                                        },
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(CircleShape)
                                            .testTag("fullscreen_btn_refresh_preview")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Refresh,
                                            contentDescription = "刷新网页",
                                            tint = Color.White.copy(alpha = 0.75f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(2.dp))
                            }

                            // 代码自动折行开关（移动端阅读长行极其有用）
                            if (!isPreviewActive) {
                                IconButton(
                                    onClick = {
                                        haptics.tick()
                                        isWordWrap = !isWordWrap
                                        onToast(if (isWordWrap) "已开启自动折行" else "已开启长行横向滚动")
                                    },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .testTag("fullscreen_btn_word_wrap")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.WrapText,
                                        contentDescription = "自动折行",
                                        tint = if (isWordWrap) Color(0xFF60A5FA) else Color.White.copy(alpha = 0.75f),
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }

                            // 一键复制全部代码
                            IconButton(
                                onClick = {
                                    haptics.success()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("code", snippet.content)
                                    clipboard.setPrimaryClip(clip)
                                    onToast("代码已复制到剪贴板")
                                },
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .testTag("fullscreen_btn_copy")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = "复制全部代码",
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }

                            // 收起进入纯净阅读模式
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    isChromeVisible = false
                                    onToast("已进入纯净阅读模式，轻触顶部胶囊展开")
                                },
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .testTag("fullscreen_btn_hide_chrome")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = "收起控制栏",
                                    tint = Color.White.copy(alpha = 0.75f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 方案 2：微型极简悬浮胶囊（收起态，同款黑曜石深色毛玻璃，无缝契合）
            AnimatedVisibility(
                visible = !isChromeVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = glassBg,
                    shadowElevation = 6.dp,
                    border = glassBorder,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.tick()
                            isChromeVisible = true
                        }
                        .testTag("fullscreen_zero_chrome_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onDismiss()
                            },
                            modifier = Modifier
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

                        Spacer(modifier = Modifier.width(3.dp))

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(11.dp)
                                .background(Color.White.copy(alpha = 0.25f))
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            text = if (isHtmlSnippet && isPreviewActive) "无界纯净预览" else snippet.title,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 180.dp)
                        )

                        Spacer(modifier = Modifier.width(3.dp))

                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "展开工具栏",
                            tint = Color.White.copy(alpha = 0.7f),
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}
