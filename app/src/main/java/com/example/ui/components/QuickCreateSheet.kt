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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import com.example.ui.util.AppleSpringSpecs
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
import com.example.ui.components.icon.AppIcons
import com.example.ui.components.icon.AnimatedStateIcon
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
 * 极速创建代码草稿数据载荷 (QuickCreateDraft)
 *
 * @property source 代码片段抓取来源（剪贴板嗅探、系统 Intent 分享、主屏浮动按钮等）
 * @property title 启发式提取或用户输入的默认标题
 * @property category 语法推断的语言分类（如 Kotlin、Python、Markdown）
 * @property content 代码原始文本
 * @property isStarred 初始是否标星收藏
 * @property tags 关联标签字符串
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
 * 【架构设计与现代 Android 教学定位】
 * 作为移动端最高频的资产碎片捕获入口，本组件实现了一站式的闪电归档交互：
 * 1. **系统级 Intent 分享与剪贴板双通道接入**：
 *    - 响应 Android 原生 `Intent.ACTION_SEND` 外部调用，以及前台 resume 时的智能剪贴板代码特征探测；
 *    - 配合启发式嗅探引擎，自动提取首行多级标题或首行代码作为默认标题，识别语言类型；
 * 2. **3 秒极速归档流 (Fast Path vs Deep Path)**：
 *    - **极速入库 (Fast Path)**：一键「⚡ 极速保存」，无需打开笨重的编辑器，直接写入 Room 数据库并同步物理文件，
 *      如果是外部应用分享唤起，支持保存后自动调用 `finish()` 优雅返回前序宿主应用；
 *    - **深度编辑 (Deep Path)**：一键「✏️ 详细编辑」，携当前草稿状态平滑过渡下钻至全屏编辑器。
 * 3. **Xiaomi 17 屏幕美学与阻尼手势**：
 *    - 贴合 Xiaomi 17 OLED 纯黑美学，四周采用 P3 广色域流光迎光切边；
 *    - 支持跟手下拉滑脱手势与 [AppleSpringSpecs] 物理动量退场。
 *
 * @param draft 外部传入的草稿数据载荷
 * @param onDismiss 关闭抽屉取消创建回调
 * @param onSave 确认保存回调（提供回传调用宿主标识 returnToCaller）
 * @param onOpenInFullEditor 下钻进入全功能全屏代码编辑器回调
 * @param isDarkTheme 是否处于深色主题（null 则根据背景辉度自适应）
 */
@Composable
fun QuickCreateSheet(
    draft: QuickCreateDraft,
    onDismiss: () -> Unit,
    onSave: (title: String, category: String, content: String, isStarred: Boolean, tags: String, returnToCaller: Boolean) -> Unit,
    onOpenInFullEditor: (QuickCreateDraft) -> Unit,
    isDarkTheme: Boolean? = null
) {
    // 注入触觉反馈调度器：用于刻度切换 (tick)、确认 (confirm) 与成功 (success) 触感反馈
    val haptics = rememberAppHaptics()
    // 动态判断深浅色主题：优先取显式传参，否则根据当前 Surface 背景的亮度自适应反转
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)

    // 用户可编辑的草稿标题状态，以外部传入的 draft.title 为初始值
    var currentTitle by remember(draft) { mutableStateOf(draft.title) }
    // 用户可切换的代码分类状态（如 Kotlin、Python 等）
    var currentCategory by remember(draft) { mutableStateOf(draft.category) }
    // 收藏星标状态
    var isStarred by remember(draft) { mutableStateOf(draft.isStarred) }
    // 外部分享特有标志：是否在保存完成后自动 finish 宿主页面返回第三方前台应用
    var returnToCaller by remember { mutableStateOf(draft.source == QuickSnippetSource.EXTERNAL_SHARE) }

    // 代码文本度量指标：缓存行列表，避免在每次重组时重复分割大文本字符串
    val lines = remember(draft.content) { draft.content.lines() }
    val lineCount = lines.size
    val charCount = draft.content.length
    // 计算 UTF-8 字节数并格式化为 KB 标签
    val byteSizeKb = String.format("%.1f", draft.content.toByteArray(Charsets.UTF_8).size / 1024f)

    // 智能预览支持检测：判断当前语言是否为 Markdown 格式
    val isMarkdown = remember(currentCategory) {
        currentCategory.equals("Markdown", ignoreCase = true)
    }
    // 智能预览支持检测：判断当前语言是否为 HTML 或包含典型 HTML 标记
    val isHtml = remember(currentCategory, draft.content) {
        currentCategory.equals("HTML", ignoreCase = true) ||
            draft.content.contains("<html", ignoreCase = true) ||
            draft.content.contains("<!DOCTYPE", ignoreCase = true) ||
            draft.content.contains("<div", ignoreCase = true)
    }
    // 标记当前代码是否具备富文本渲染预览能力
    val isPreviewable = isMarkdown || isHtml
    // 预览模式切换开关：true 为富文本网页排版，false 为原生带行号等宽代码
    var isPreviewMode by remember(currentCategory) { mutableStateOf(false) }

    // Xiaomi 17 屏幕美学：45° 迎光微晶高光切边描边（暗色采用半透白高光，亮色采用优雅金属过渡）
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

    // 主底板与卡片背景色槽位：深色下完全贴合 Xiaomi 17 OLED 极致低功耗冷黑 (#0C111C)
    val surfaceBg = if (isDark) Color(0xFF0C111C) else Color(0xFFFFFFFF)
    val cardBg = if (isDark) Color(0xFF131A26) else Color(0xFFF1F5F9)

    // 🌟 物理动量引擎核心控制器：0f = 屏幕底部隐退状态，1f = 悬浮就位展开
    val animProgress = remember { Animatable(0f) }
    // 🌟 Apple Design 1:1 跟手拖拽物理位移控制器与速度追踪器（毫秒级高精姿态解算）
    val dragOffsetY = remember { Animatable(0f) }
    val velocityTracker = remember { VelocityTracker() }
    val coroutineScope = rememberCoroutineScope()
    // 退场互锁状态：防止重复触发关闭动画导致协程竞态冲突
    var isDismissing by remember { mutableStateOf(false) }

    // 🚀 挂载后立即激发流体入场动画（Xiaomi 17 120Hz LTPO 满帧渲染，动画结束后LTPO降频至1Hz）
    LaunchedEffect(Unit) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = AppleSpringSpecs.SheetSpring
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
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val floatingBottomPadding = maxOf(navBarBottom + 12.dp, 16.dp)

    // 🚀 零重组遮罩：遮罩透明度完全在绘制阶段（drawBehind）消费 Animatable 状态，
    // 拖拽/入场每一帧不再触发整个 Sheet 的组合阶段重执行（120Hz 满帧零 GC）
    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val progress = animProgress.value
                val dragY = dragOffsetY.value.coerceAtLeast(0f)
                val dragFactor = (1f - (dragY / 700f)).coerceIn(0f, 1f)
                val maskAlpha = (0.55f * progress * dragFactor).coerceIn(0f, 0.55f)
                drawRect(Color.Black.copy(alpha = maskAlpha))
            }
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
                        val dragY = dragOffsetY.value
                        val totalTranslationY = (1f - progress) * 180.dp.toPx() + dragY
                        translationY = totalTranslationY
                        val baseScale = 0.93f + 0.07f * progress
                        val dragScaleMod = if (dragY > 0f) {
                            (1f - (dragY / 1400f)).coerceIn(0.92f, 1f)
                        } else {
                            (1f + (-dragY / 1800f)).coerceIn(1f, 1.03f)
                        }
                        scaleX = baseScale * dragScaleMod
                        scaleY = baseScale * dragScaleMod
                        val dragAlphaFactor = (1f - (dragY.coerceAtLeast(0f) / 700f)).coerceIn(0f, 1f)
                        alpha = progress.coerceIn(0f, 1f) * dragAlphaFactor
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
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 22.dp)
                ) {
                    // 🌟 1. Apple WWDC 专属顶部手势安全抓取区（包含居中胶囊条与标题行）
                    // 专用于 1:1 跟手下拉关闭与动量投射，彻底隔离下方代码框的垂直滚动，杜绝手势劫持！
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        velocityTracker.resetTracking()
                                    },
                                    onDragEnd = {
                                        val velocityY = velocityTracker.calculateVelocity().y
                                        coroutineScope.launch {
                                            val currentY = dragOffsetY.value
                                            val thresholdPx = 90.dp.toPx()
                                            // 🌟 Apple 动量投射：瞬时速度 > 1200px/s 或下滑超过 90dp 时顺畅飞出关闭
                                            if (velocityY > 1200f || currentY > thresholdPx) {
                                                haptics.tick()
                                                isDismissing = true
                                                dragOffsetY.animateTo(
                                                    targetValue = 600.dp.toPx(),
                                                    animationSpec = AppleSpringSpecs.SheetSpring,
                                                    initialVelocity = velocityY
                                                )
                                                onDismiss()
                                            } else {
                                                // 未达到阈值，以 Apple WWDC 标准弹簧平顺吸附归位
                                                dragOffsetY.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = AppleSpringSpecs.SheetSpring,
                                                    initialVelocity = velocityY
                                                )
                                            }
                                        }
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        velocityTracker.addPosition(change.uptimeMillis, change.position)
                                        coroutineScope.launch {
                                            val current = dragOffsetY.value
                                            val newTarget = if (current + dragAmount < 0f) {
                                                // 向上越界施加 Apple 物理橡皮筋弹性阻尼 (Rubber-banding)
                                                val over = -(current + dragAmount)
                                                val maxOverPx = 36.dp.toPx()
                                                val damped = (over * 0.22f).coerceAtMost(maxOverPx)
                                                -damped
                                            } else {
                                                current + dragAmount
                                            }
                                            dragOffsetY.snapTo(newTarget)
                                        }
                                    }
                                )
                            }
                    ) {
                        // 🌟 Apple WWDC 居中触感胶囊拖拽指示条 (Tactile Drag Handle)
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(top = 2.dp, bottom = 12.dp)
                                .width(36.dp)
                                .height(4.5.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isDark) Color.White.copy(alpha = 0.24f) else Color.Black.copy(alpha = 0.16f)
                                )
                        )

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
                                            AppIcons.Action.Paste.outlined
                                        else
                                            AppIcons.Action.Share.outlined,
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
                                imageVector = AppIcons.Action.Close,
                                contentDescription = "关闭",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 🌟 3. 智能提取标题输入框（集成无衬底极简 BasicTextField 与星标收藏微动效）
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = cardBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            // 编辑铅笔图标
                            Icon(
                                imageVector = AppIcons.Action.Edit.outlined,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            // 原生 BasicTextField：避免 OutlinedTextField 默认多余 padding，构建紧凑单手流式输入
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
                                // 占位符装饰盒：内容为空时呈现引导提示语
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

                            // 收藏星标状态切换按钮：集成 AnimatedStateIcon 物理弹簧缩放动效
                            AnimatedStateIcon(
                                isActive = isStarred,
                                activeIcon = AppIcons.Action.Star.filled,
                                inactiveIcon = AppIcons.Action.Star.outlined,
                                activeTint = BrandAmber,
                                inactiveTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                contentDescription = "星标收藏",
                                iconSize = 18.dp,
                                onClick = {
                                    isStarred = !isStarred
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // 🌟 4. 智能语言识别与快速横向纠偏切片 (Language Chip Carousel)
                    // 允许用户单指滑动并一键纠正启发式推断的语言分类，触感协同 tick 刻度
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CodeLanguage.entries.forEach { lang ->
                            val isSelected = lang.displayName.equals(currentCategory, ignoreCase = true)
                            // 选中时采用主题色高亮反白，未选中时采用半透明次级背景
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

                            // 独立胶囊切片：内嵌下压弹性缩放与微震反馈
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
                                            imageVector = AppIcons.Action.Check,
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

                                    // 双模切换胶囊按钮（源码 vs 预览）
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
                                                imageVector = if (isPreviewMode) AppIcons.Editor.Code.outlined else AppIcons.Editor.Preview.outlined,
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
                                        showModeSwitcher = false,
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
                                        // 步骤 A：行号列渲染 —— 限制最大展示 60 行，避免大文件在此轻量卡片内创建过多 Text 节点导致卡顿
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
                                                    // 强制指定 16sp 行高，确保与右侧源码各行保持绝对像素级水平对齐
                                                    lineHeight = 16.sp
                                                )
                                            }
                                        }

                                        // 步骤 B：源码正文 —— 采用等宽 Monospace 字体呈现代码原本缩进与排版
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

                            // 步骤 C：底部统计胶囊条 —— 实时显示当前文本总行数、字符统计与大小度量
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
                        // 次操作分支：深入下钻进入全功能代码编辑器
                        OutlinedButton(
                            onClick = {
                                // 触发上升微震原语，暗示界面即将下沉进入深层全屏编辑
                                haptics.quickRise()
                                dismissWithAnimation {
                                    // 将当前草稿中用户可能已修改的标题、语言与星标状态合并透传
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
                                imageVector = AppIcons.Action.Edit.outlined,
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

                        // 主操作分支：极速保存（3秒内闪电落盘入库）
                        val saveGradient = remember {
                            // 科技感蓝青流光双色渐变
                            Brush.linearGradient(colors = listOf(BrandBlue, BrandCyan))
                        }

                        Button(
                            onClick = {
                                // 触发成功触感反馈，强化保存仪式感
                                haptics.success()
                                dismissWithAnimation {
                                    // 若用户未输入标题，则自动采用兜底命名：{语言}_{时间戳末4位}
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
                                imageVector = AppIcons.Editor.FastBolt.outlined,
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
