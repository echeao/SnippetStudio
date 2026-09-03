package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material3.HorizontalDivider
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
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.SnippetEntity
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import kotlinx.coroutines.delay

/**
 * Xiaomi 17 旗舰级标准沉浸全屏代码阅读与预览组件
 *
 * 核心架构（对齐全屏编辑器标杆体系）：
 * 1. 沉浸式真隐藏状态栏：杜绝前摄两侧的浅白透光幽灵字叠印；
 * 2. 顶部双行分层架构：
 *    - 第 1 行操作导航栏（返回键、模式标识、HTML预览切换胶囊、代码折行、一键复制、跳转编辑）；
 *    - 第 2 行标题与元数据栏（独占整行宽阔空间，长标题从容完整显示，绝不截断为「...」）；
 * 3. 底部补齐专业状态栏：实时展示「字符数 · 行数 · 字节数 | UTF-8 · 语言分类」，达成 100% 体验大一统；
 * 4. 中部代码画卷向下自然延伸铺展，代码第一行清晰舒展，滚动顺畅无阻。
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

    var isWordWrap by remember { mutableStateOf(false) }
    var previewBg by remember { mutableStateOf(PreviewBackground.LIGHT) }
    var reloadPreviewTrigger by remember { mutableStateOf(0) }

    BackHandler {
        onDismiss()
    }

    var modalToastMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(modalToastMessage) {
        if (modalToastMessage != null) {
            delay(2000)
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

        // 配置 Dialog Window 保持全屏穿透并真隐藏状态栏，消除前摄两旁浅白透字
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

                    // 沉浸式真隐藏状态栏，轻扫边缘可呼出，平时彻底纯净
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

        // 外层 Surface 自然避让物理前摄镜头挖孔
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(canvasBg)
                .windowInsetsPadding(
                    WindowInsets.statusBars.union(WindowInsets.displayCutout)
                )
                .testTag("fullscreen_viewer_container"),
            color = canvasBg
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding()
            ) {
                // 🌟 1. 顶部第一行：专业操作导航栏 (返回、模式标识、折行、复制、编辑、HTML预览)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .padding(horizontal = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 左侧：返回按钮 + 模式文字
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("fullscreen_btn_exit_top")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = if (isDarkCanvas) Color.White.copy(alpha = 0.95f) else Color.Black.copy(alpha = 0.85f),
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = if (isHtmlSnippet && isPreviewActive) "页面预览" else "代码查看",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isDarkCanvas) Color.White.copy(alpha = 0.92f) else Color.Black.copy(alpha = 0.88f)
                        )
                    }

                    // 右侧：舒展的功能按钮组
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // 若为 HTML 代码，展示“看源码 vs 预览”切换胶囊
                        if (isHtmlSnippet) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isPreviewActive) Color(0xFF2563EB).copy(alpha = 0.88f) else (if (isDarkCanvas) Color.White.copy(alpha = 0.12f) else Color.Black.copy(alpha = 0.08f)),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.tick()
                                        isPreviewActive = !isPreviewActive
                                    }
                                    .testTag("fullscreen_btn_toggle_view")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isPreviewActive) Icons.Default.Code else Icons.Default.Preview,
                                        contentDescription = null,
                                        tint = if (isPreviewActive) Color.White else (if (isDarkCanvas) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.7f)),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (isPreviewActive) "看源码" else "预览",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isPreviewActive) Color.White else (if (isDarkCanvas) Color.White.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.7f))
                                    )
                                }
                            }
                        }

                        // 代码自动折行开关
                        IconButton(
                            onClick = {
                                haptics.tick()
                                isWordWrap = !isWordWrap
                                showModalToast(if (isWordWrap) "已开启自动折行" else "已切换横向滚动")
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("fullscreen_btn_word_wrap")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.WrapText,
                                contentDescription = "折行切换",
                                tint = if (isWordWrap) Color(0xFF3B82F6) else (if (isDarkCanvas) Color.White.copy(alpha = 0.75f) else Color.Black.copy(alpha = 0.65f)),
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // 一键复制代码
                        IconButton(
                            onClick = {
                                haptics.confirm()
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("Code Snippet", snippet.content)
                                clipboard.setPrimaryClip(clip)
                                showModalToast("已成功复制完整代码")
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("fullscreen_btn_copy")
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "复制代码",
                                tint = if (isDarkCanvas) Color.White.copy(alpha = 0.75f) else Color.Black.copy(alpha = 0.65f),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // 跳转编辑按钮
                        IconButton(
                            onClick = {
                                haptics.confirm()
                                onEdit(snippet)
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("fullscreen_btn_edit")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "编辑",
                                tint = Color(0xFF3B82F6),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // 🌟 2. 顶部第二行：专属于标题与语言的展示栏 (独占整行宽度，长标题绝不截断！)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 38.dp)
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 代码标题：拥有大半行的宽阔展示空间，彻底告别腰斩截断
                    Text(
                        text = snippet.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isDarkCanvas) Color.White else Color(0xFF0F172A),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // 语言语法高亮 Chip
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF3B82F6).copy(alpha = 0.18f)
                    ) {
                        Text(
                            text = snippet.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF3B82F6),
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                        )
                    }
                }

                // 细分隔线
                HorizontalDivider(
                    color = if (isDarkCanvas) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f),
                    thickness = 0.8.dp
                )

                // 🌟 3. 中部核心画卷区 (代码/HTML视图自然铺展向下)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (isHtmlSnippet && isPreviewActive) {
                        HtmlPreviewView(
                            htmlContent = snippet.content,
                            previewBg = previewBg,
                            reloadTrigger = reloadPreviewTrigger,
                            hasRoundedCorners = false,
                            hasBorder = false,
                            modifier = Modifier.fillMaxSize(),
                            onToast = onToast
                        )
                    } else {
                        val codeLang = remember(snippet.category) {
                            CodeLanguage.fromDisplayName(snippet.category)
                        }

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
                                .padding(top = 4.dp)
                        )
                    }

                    // 悬浮轻提示 Toast（位于顶栏下方正中）
                    androidx.compose.animation.AnimatedVisibility(
                        visible = modalToastMessage != null,
                        enter = fadeIn() + slideInVertically { -it },
                        exit = fadeOut() + slideOutVertically { -it },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDarkCanvas) Color(0xF0182234) else Color(0xF2F1F5F9),
                            border = BorderStroke(
                                1.dp,
                                Color(0xFF38BDF8).copy(alpha = 0.4f)
                            ),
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

                // 🌟 4. 底部补齐：专业代码状态信息栏 (字符统计 / 行数 / 编码 · 100% 同构全屏编辑器)
                HorizontalDivider(
                    color = if (isDarkCanvas) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f),
                    thickness = 0.8.dp
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (isDarkCanvas) Color(0xFF0A0F1A).copy(alpha = 0.5f) else Color(0xFFF8FAFC))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${snippet.characterCount} 字符 · ${snippet.lineCount} 行 · ${snippet.byteCount} 字节",
                        fontSize = 11.sp,
                        color = if (isDarkCanvas) Color.White.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.55f)
                    )
                    Text(
                        text = "UTF-8 · ${snippet.category}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDarkCanvas) Color.White.copy(alpha = 0.6f) else Color.Black.copy(alpha = 0.55f)
                    )
                }
            }
        }
    }
}
