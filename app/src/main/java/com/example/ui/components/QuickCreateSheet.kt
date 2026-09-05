package com.example.ui.components

import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.core.view.WindowCompat
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CodeLanguage
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.P3ElectricBlue
import com.example.ui.theme.P3NeonCyan
import com.example.ui.util.HapticStyle
import com.example.ui.util.QuickSnippetSource
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import kotlinx.coroutines.launch

/**
 * 极速创建代码草稿模型
 */
data class QuickCreateDraft(
    val source: QuickSnippetSource,
    val title: String,
    val category: String,
    val content: String,
    val isStarred: Boolean = false,
    val tags: String = ""
)

/**
 * 极速归档微晶底抽屉 (QuickCreateSheet)
 *
 * 核心设计：
 * 1. 统一接入剪贴板探测与外部应用系统分享（ACTION_SEND），提供 3 秒极速归档体验；
 * 2. 贴合 Xiaomi 17 OLED 纯黑美学与 P3 广色域边框，迎光微晶高光切边；
 * 3. 启发式语言高亮显示与一键横向纠偏；
 * 4. 提供「⚡ 极速保存」直接入库与「✏️ 详细编辑」深入全屏编辑器双出口；
 * 5. 外部分享场景支持「保存后返回上一应用」选项。
 */
@Composable
fun QuickCreateSheet(
    draft: QuickCreateDraft,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, content: String, isStarred: Boolean, tags: String, returnToCaller: Boolean) -> Unit,
    onOpenInFullEditor: (QuickCreateDraft) -> Unit,
    isDarkTheme: Boolean? = null
) {
    val haptics = rememberAppHaptics()
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)

    var currentTitle by remember(draft) { mutableStateOf(draft.title) }
    var currentCategory by remember(draft) { mutableStateOf(draft.category) }
    var isStarred by remember(draft) { mutableStateOf(draft.isStarred) }
    var returnToCaller by remember { mutableStateOf(draft.source == QuickSnippetSource.EXTERNAL_SHARE) }

    val lines = remember(draft.content) { draft.content.lines() }
    val lineCount = lines.size
    val charCount = draft.content.length
    val byteSizeKb = String.format("%.1f", draft.content.toByteArray(Charsets.UTF_8).size / 1024f)

    val isMarkdown = remember(currentCategory) {
        currentCategory.equals("Markdown", ignoreCase = true)
    }
    val isHtml = remember(currentCategory, draft.content) {
        currentCategory.equals("HTML", ignoreCase = true) ||
            draft.content.contains("<html", ignoreCase = true) ||
            draft.content.contains("<!DOCTYPE", ignoreCase = true) ||
            draft.content.contains("<div", ignoreCase = true)
    }
    val isPreviewable = isMarkdown || isHtml
    var isPreviewMode by remember(currentCategory) { mutableStateOf(false) }

    // 45° 迎光微晶高光切边描边
    val specularBorderBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.32f),
                    Color.White.copy(alpha = 0.10f),
                    Color(0x15FFFFFF),
                    Color(0x05000000)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White,
                    Color(0xFFE2E8F0),
                    Color(0xFFCBD5E1)
                )
            )
        }
    }

    val surfaceBg = if (isDark) Color(0xFF0C111C) else Color(0xFFFFFFFF)
    val cardBg = if (isDark) Color(0xFF131A26) else Color(0xFFF1F5F9)

    // 🌟 物理动量引擎核心控制器：0f = 屏幕底部隐退状态，1f = 悬浮就位展开
    val animProgress = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    var isDismissing by remember { mutableStateOf(false) }

    // 🚀 挂载后立即激发流体入场动画（Xiaomi 17 120Hz LTPO 满帧渲染，动画结束后LTPO降频至1Hz）
    LaunchedEffect(Unit) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.80f, // 黄金阻尼，微过冲回弹，赋予实体微晶质量感
                stiffness = 380f      // 高响应度刚度，约 220ms 满帧就位
            )
        )
    }

    // 统一退场动效接管函数：先播放向下滑入消失与遮罩渐隐，动画完成后执行对应业务回调
    val dismissWithAnimation: (onEndAction: () -> Unit) -> Unit = remember(isDismissing) {
        { onEndAction ->
            if (!isDismissing) {
                isDismissing = true
                coroutineScope.launch {
                    animProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = 0.92f, // 紧致阻尼，无多余晃动快速收敛
                            stiffness = 520f      // 极速下潜退出，干脆利落
                        )
                    )
                    onEndAction()
                }
            }
        }
    }

    // 🌟 拦截物理返回键与全面屏边缘手势返回：优先播放物理回落动效退场
    BackHandler(enabled = !isDismissing) {
        dismissWithAnimation(onDismiss)
    }

    // 🌟 协调暗色微晶遮罩下的状态栏明暗质感
    val view = LocalView.current
    DisposableEffect(view, isDark) {
        val window = (view.context as? Activity)?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        val originalLightStatus = insetsController?.isAppearanceLightStatusBars
        // 暗色微晶遮罩下状态栏图标呈清晰纯白色
        insetsController?.isAppearanceLightStatusBars = false
        onDispose {
            if (originalLightStatus != null) {
                insetsController.isAppearanceLightStatusBars = originalLightStatus
            }
        }
    }

    // 动态计算手势横条与系统导航栏高度
    // 遵循 Xiaomi 17 & HyperOS 全面屏与大 R 角规范：
    // 1. 采用同窗原生全景浮层架构 (In-Window Overlay)，与宿主 Activity 共享同一个 Edge-to-Edge Window；
    // 2. 55% 暗色微晶遮罩从屏幕物理底边 100% 贯穿至微孔屏最顶端，彻底从根源上消灭原生 DialogWindow 带来的状态栏白色块！
    // 3. 优化微晶浮岛底部悬浮高度：保持手势横条上方 12dp 黄金呼吸留白，兼顾完全隐藏手势条时的 16dp 安全边距；
    // 4. 显式注入 Surface(shape = RoundedCornerShape(32.dp))，确保阴影与微晶背景完全同心闭合。
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val floatingBottomPadding = maxOf(navBarBottom + 12.dp, 16.dp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f * animProgress.value))
            .clickable(enabled = !isDismissing) {
                dismissWithAnimation(onDismiss)
            },
        contentAlignment = Alignment.BottomCenter
    ) {
            Surface(
                shape = RoundedCornerShape(32.dp),
                modifier = Modifier
                    .widthIn(max = 412.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .imePadding()
                    .padding(bottom = floatingBottomPadding)
                    .graphicsLayer {
                        // 🚀 120Hz 满帧零 GC：纯 GPU 阶段位移、缩放与透明度变换，不触发 Compose Measure/Layout
                        val progress = animProgress.value
                        translationY = (1f - progress) * 180.dp.toPx()
                        scaleX = 0.93f + 0.07f * progress
                        scaleY = 0.93f + 0.07f * progress
                        alpha = progress.coerceIn(0f, 1f)
                    }
                    .clickable(enabled = false) {} // 拦截内部点击冒泡
                    .border(
                        width = 1.dp,
                        brush = specularBorderBrush,
                        shape = RoundedCornerShape(32.dp)
                    ),
                color = surfaceBg,
                shadowElevation = 20.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 22.dp)
                ) {

                    // 🌟 2. 标题行与来源指示徽标
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 来源感知小药丸
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (draft.source == QuickSnippetSource.CLIPBOARD)
                                    P3NeonCyan.copy(alpha = 0.15f)
                                else
                                    P3ElectricBlue.copy(alpha = 0.15f)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (draft.source == QuickSnippetSource.CLIPBOARD)
                                            Icons.Default.ContentPaste
                                        else
                                            Icons.Default.Share,
                                        contentDescription = null,
                                        tint = if (draft.source == QuickSnippetSource.CLIPBOARD)
                                            P3NeonCyan
                                        else
                                            P3ElectricBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = draft.source.displayName,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (draft.source == QuickSnippetSource.CLIPBOARD)
                                            P3NeonCyan
                                        else
                                            P3ElectricBlue
                                    )
                                }
                            }

                            Text(
                                text = "快速归档",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = { dismissWithAnimation(onDismiss) },
                            enabled = !isDismissing,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "关闭",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 🌟 3. 智能提取标题输入框
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            BasicTextField(
                                value = currentTitle,
                                onValueChange = { currentTitle = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_quick_title"),
                                decorationBox = { innerTextField ->
                                    if (currentTitle.isEmpty()) {
                                        Text(
                                            text = "片段名称...",
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                        )
                                    }
                                    innerTextField()
                                }
                            )

                            // 星标按钮
                            IconButton(
                                onClick = {
                                    haptics.confirm()
                                    isStarred = !isStarred
                                },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "星标收藏",
                                    tint = if (isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 🌟 4. 智能语言识别与快速横向纠偏切片 (Language Chip Carousel)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CodeLanguage.entries.forEach { lang ->
                            val isSelected = lang.displayName.equals(currentCategory, ignoreCase = true)
                            val chipBg = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            }
                            val chipText = if (isSelected) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }

                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = chipBg,
                                modifier = Modifier
                                    .bouncyPress(scaleDown = 0.94f)
                                    .clickable {
                                        if (!isSelected) {
                                            haptics.tick()
                                            currentCategory = lang.displayName
                                        }
                                    }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                    }
                                    Text(
                                        text = lang.displayName,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = chipText
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 🌟 5. 微缩代码预览与指标面板 (Micro Preview Box，支持源码与 Markdown/HTML 双模切换)
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = cardBg),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 当属于 Markdown 或 HTML 时，展示顶部模式切换胶囊
                            if (isPreviewable) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isMarkdown) "Markdown 排版" else "HTML 网页排版",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isPreviewMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier
                                            .bouncyPress(scaleDown = 0.90f)
                                            .clickable {
                                                haptics.tick()
                                                isPreviewMode = !isPreviewMode
                                            }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isPreviewMode) Icons.Default.Code else Icons.Default.Preview,
                                                contentDescription = null,
                                                tint = if (isPreviewMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (isPreviewMode) "查看源码" else "渲染预览",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPreviewMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f),
                                    thickness = 0.5.dp
                                )
                            }

                            // 内容展示区：若处于预览模式则呈现轻量 HtmlPreviewView，否则呈现经典带行号代码文本
                            if (isPreviewable && isPreviewMode) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(150.dp)
                                        .clip(RoundedCornerShape(bottomStart = 10.dp, bottomEnd = 10.dp))
                                ) {
                                    HtmlPreviewView(
                                        htmlContent = draft.content,
                                        previewBg = if (isDark) PreviewBackground.OLED_BLACK else PreviewBackground.LIGHT,
                                        contentType = if (isMarkdown) PreviewContentType.MARKDOWN else PreviewContentType.HTML,
                                        hasRoundedCorners = false,
                                        hasBorder = false,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            } else {
                                // 微缩代码内容（限制高度且支持垂直滑动）
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 60.dp, max = 150.dp)
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row {
                                        // 行号列
                                        Column(
                                            horizontalAlignment = Alignment.End,
                                            modifier = Modifier.padding(end = 10.dp)
                                        ) {
                                            for (i in 1..minOf(lineCount, 60)) {
                                                Text(
                                                    text = "$i",
                                                    fontSize = 11.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }

                                        // 代码文本
                                        Text(
                                            text = draft.content,
                                            fontSize = 11.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                            lineHeight = 16.sp
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                thickness = 0.5.dp
                            )

                            // 底部指标统计条
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$lineCount 行 · $charCount 字符 · $byteSizeKb KB",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                    fontFamily = FontFamily.Monospace
                                )

                                Text(
                                    text = currentCategory,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    // 🌟 6. 外部分享特有：保存后返回上一应用开关
                    if (draft.source == QuickSnippetSource.EXTERNAL_SHARE) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "保存后自动返回上一应用",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Switch(
                                checked = returnToCaller,
                                onCheckedChange = {
                                    haptics.tick()
                                    returnToCaller = it
                                },
                                modifier = Modifier.size(width = 42.dp, height = 24.dp),
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 🌟 7. 双主干操作按钮组（同心圆角 18dp 与卡片 32dp 圆弧呼吸嵌套）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 次操作：进入全屏详细编辑
                        OutlinedButton(
                            onClick = {
                                haptics.quickRise()
                                dismissWithAnimation {
                                    onOpenInFullEditor(
                                        draft.copy(
                                            title = currentTitle,
                                            category = currentCategory,
                                            isStarred = isStarred
                                        )
                                    )
                                }
                            },
                            enabled = !isDismissing,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .bouncyPress(scaleDown = 0.94f)
                                .testTag("btn_quick_detailed_edit")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "详细编辑",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        // 主操作：极速入库保存
                        val saveGradient = remember {
                            Brush.linearGradient(colors = listOf(BrandBlue, BrandCyan))
                        }

                        Button(
                            onClick = {
                                haptics.success()
                                dismissWithAnimation {
                                    onSave(
                                        currentTitle.ifBlank { "${currentCategory}_${System.currentTimeMillis().toString().takeLast(4)}" },
                                        currentCategory,
                                        draft.content,
                                        isStarred,
                                        currentCategory,
                                        returnToCaller
                                    )
                                }
                            },
                            enabled = !isDismissing,
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            modifier = Modifier
                                .weight(1.35f)
                                .heightIn(min = 46.dp)
                                .shadow(6.dp, RoundedCornerShape(18.dp), spotColor = BrandBlue.copy(alpha = 0.4f))
                                .background(saveGradient, RoundedCornerShape(18.dp))
                                .bouncyPress(scaleDown = 0.94f)
                                .testTag("btn_quick_save_direct")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "极速保存",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
        }
    }
}
