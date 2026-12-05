package com.aistudio.snippetstudio.ui.components

import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandPurple
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropGlass
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.HyperOsSpringSpecs
import com.aistudio.snippetstudio.ui.util.CardTransitionAnchor
import com.aistudio.snippetstudio.ui.util.LocalTransitionAnchorRecorder
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class RadialCreateAction(
    val id: String,
    val shortLabel: String,
    val fullLabel: String,
    val badgeText: String?,
    val icon: ImageVector?,
    val accentColor: Color,
    val angleDeg: Double,
    val showClipboardDot: Boolean = false,
    val isActiveToggle: Boolean = false,
    val onExecute: () -> Unit
)

private fun shortBadgeForLanguage(lang: CodeLanguage): String = when (lang) {
    CodeLanguage.KOTLIN -> "KT"
    CodeLanguage.JAVASCRIPT -> "JS"
    CodeLanguage.TYPESCRIPT -> "TS"
    CodeLanguage.PYTHON -> "PY"
    CodeLanguage.HTML -> "</>"
    CodeLanguage.SQL -> "SQL"
    CodeLanguage.JSON -> "{}"
    CodeLanguage.PROMPT -> "AI"
    else -> lang.extension.uppercase().take(4).ifBlank { "CODE" }
}

private fun shortLabelForLanguage(lang: CodeLanguage): String = when (lang) {
    CodeLanguage.TYPESCRIPT -> "TS"
    CodeLanguage.JAVASCRIPT -> "JS"
    CodeLanguage.MARKDOWN -> "笔记"
    else -> lang.displayName.take(6)
}

/**
 * HyperOS 4 扇形弧光创作按钮 (Radial Create FAB — Xiaomi 17 拇指舒适区精调版)
 *
 * 针对 Xiaomi 17 紧凑屏右手拇指舒适扇区重新校准：
 * 1. 【舒适位抬升】：主「+」按钮从贴死右下角抬升至 `end = 24dp, bottom = navBarBottom + 36dp`，拇指零蜷曲；
 * 2. 【无遮挡大弧距】：内环半径扩至 `142dp`（4 枚气泡 28° 等距分布，弦距 68.8dp），彻底杜绝文字与气泡叠压；
 * 3. 【同源双环无缝展开】：点击「更多」不再突兀弹出矩形窗口，而是在同一圆心顺滑绽放外环 5 枚高频语言与新建文件夹气泡（`R2 = 216dp`，完整落于右手拇指覆盖区内）；
 * 4. 【单击 + 一指划选双通道】：单击切换展开，或按住「+」向左上直接划过气泡磁吸放大 + 表冠刻度震动，松手直达。
 */
@Composable
fun RadialCreateFab(
    visible: Boolean,
    isDark: Boolean,
    recentCodeLanguage: CodeLanguage,
    navBarBottom: Dp,
    onCreateMarkdown: () -> Unit,
    onCreateCode: (CodeLanguage) -> Unit,
    onClipboardQuickCreate: () -> Unit,
    onCreateFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptics = rememberAppHaptics()
    val coroutineScope = rememberCoroutineScope()
    val anchorRecorder = LocalTransitionAnchorRecorder.current

    var isOpen by remember { mutableStateOf(false) }
    var isOuterRingExpanded by remember { mutableStateOf(false) }
    var hoveredIndex by remember { mutableIntStateOf(-1) }
    var hasClipboardText by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (!visible && (isOpen || isOuterRingExpanded)) {
            isOpen = false
            isOuterRingExpanded = false
            hoveredIndex = -1
        }
    }

    LaunchedEffect(isOpen) {
        if (isOpen) {
            hasClipboardText = try {
                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                cm?.hasPrimaryClip() == true &&
                    cm.primaryClipDescription?.hasMimeType("text/*") == true
            } catch (_: Throwable) {
                false
            }
        } else {
            isOuterRingExpanded = false
            hoveredIndex = -1
        }
    }

    BackHandler(enabled = isOpen) {
        haptics.subtle()
        if (isOuterRingExpanded) {
            isOuterRingExpanded = false
        } else {
            isOpen = false
            hoveredIndex = -1
        }
    }

    val primaryColor = MaterialTheme.colorScheme.primary
    val recentCodeBadge = remember(recentCodeLanguage) { shortBadgeForLanguage(recentCodeLanguage) }
    val recentCodeLabel = remember(recentCodeLanguage) { shortLabelForLanguage(recentCodeLanguage) }

    // 外环 4 种补充常用语言（自动排除内环已占用的 recentCodeLanguage，绝不重复）
    val outerLanguages = remember(recentCodeLanguage) {
        listOf(
            CodeLanguage.HTML,
            CodeLanguage.KOTLIN,
            CodeLanguage.PYTHON,
            CodeLanguage.PROMPT,
            CodeLanguage.JSON,
            CodeLanguage.SQL
        ).filter { it != recentCodeLanguage }.take(4)
    }

    // 使用 rememberUpdatedState 包装外部回调，避免 pointerInput 与 remember 闭包捕获陈旧状态
    val latestOnCreateMarkdown by rememberUpdatedState(onCreateMarkdown)
    val latestOnCreateCode by rememberUpdatedState(onCreateCode)
    val latestOnClipboardQuickCreate by rememberUpdatedState(onClipboardQuickCreate)
    val latestOnCreateFolder by rememberUpdatedState(onCreateFolder)

    // 内环 4 枚核心槽位（92°, 120°, 148°, 176° — 严格 28° 等分，零文字遮挡）
    val innerActions = remember(recentCodeLanguage, primaryColor, hasClipboardText, recentCodeBadge, recentCodeLabel, isOuterRingExpanded) {
        listOf(
            RadialCreateAction(
                id = "markdown",
                shortLabel = "笔记",
                fullLabel = "新建 Markdown 笔记",
                badgeText = "MD",
                icon = null,
                accentColor = primaryColor,
                angleDeg = 92.0,
                onExecute = { latestOnCreateMarkdown() }
            ),
            RadialCreateAction(
                id = "recent_code",
                shortLabel = recentCodeLabel,
                fullLabel = "新建 ${recentCodeLanguage.displayName}",
                badgeText = recentCodeBadge,
                icon = null,
                accentColor = BrandBlue,
                angleDeg = 120.0,
                onExecute = { latestOnCreateCode(recentCodeLanguage) }
            ),
            RadialCreateAction(
                id = "clipboard",
                shortLabel = "剪贴板",
                fullLabel = "剪贴板极速归档",
                badgeText = null,
                icon = AppIcons.Action.Paste.outlined,
                accentColor = BrandEmerald,
                angleDeg = 148.0,
                showClipboardDot = hasClipboardText,
                onExecute = { latestOnClipboardQuickCreate() }
            ),
            RadialCreateAction(
                id = "more",
                shortLabel = if (isOuterRingExpanded) "收起" else "更多",
                fullLabel = if (isOuterRingExpanded) "收起更多类型" else "展开更多语言与文件夹",
                badgeText = null,
                // 展开外环时切换为实心四宫格激活态 + 主题主色高亮，彻底消除与右下角主「×」按钮撞脸的视觉冲突
                icon = if (isOuterRingExpanded) AppIcons.Nav.Dashboard.filled else AppIcons.Nav.Dashboard.outlined,
                accentColor = primaryColor,
                angleDeg = 176.0,
                isActiveToggle = isOuterRingExpanded,
                onExecute = {
                    isOuterRingExpanded = !isOuterRingExpanded
                }
            )
        )
    }

    // 外环 5 枚同源扇形气泡（92°, 113°, 134°, 155°, 176° — 21° 等分，半径 216dp 弦距 78.7dp，零重叠且全在拇指舒适区）
    val outerAccents = remember { listOf(BrandAmber, BrandCyan, BrandBlue, BrandRose) }
    val outerActions = remember(outerLanguages) {
        val langAngles = listOf(92.0, 113.0, 134.0, 155.0)
        val langItems = outerLanguages.mapIndexed { idx, lang ->
            RadialCreateAction(
                id = "outer_lang_${lang.name.lowercase()}",
                shortLabel = shortLabelForLanguage(lang),
                fullLabel = "新建 ${lang.displayName}",
                badgeText = shortBadgeForLanguage(lang),
                icon = null,
                accentColor = outerAccents[idx % outerAccents.size],
                angleDeg = langAngles[idx],
                onExecute = { latestOnCreateCode(lang) }
            )
        }
        langItems + RadialCreateAction(
            id = "outer_folder",
            shortLabel = "文件夹",
            fullLabel = "新建文件夹",
            badgeText = null,
            icon = AppIcons.Action.CreateFolder.outlined,
            accentColor = BrandPurple,
            angleDeg = 176.0,
            onExecute = { latestOnCreateFolder() }
        )
    }

    // Xiaomi 17 拇指舒适区几何标定
    val fabEndPadding = 24.dp
    val fabBottomPadding = navBarBottom + 36.dp
    val innerRadiusPx = with(density) { 120.dp.toPx() }
    val outerRadiusPx = with(density) { 184.dp.toPx() }
    val dragActivatePx = with(density) { 14.dp.toPx() }
    val minCaptureDistPx = with(density) { 52.dp.toPx() }
    val maxBubbleCapturePx = with(density) { 54.dp.toPx() }

    val innerOffsetsPx = remember(innerRadiusPx) {
        innerActions.map { action ->
            val rad = action.angleDeg * PI / 180.0
            Offset(
                x = (cos(rad) * innerRadiusPx).toFloat(),
                y = -(sin(rad) * innerRadiusPx).toFloat()
            )
        }
    }

    val outerOffsetsPx = remember(outerRadiusPx) {
        outerActions.map { action ->
            val rad = action.angleDeg * PI / 180.0
            Offset(
                x = (cos(rad) * outerRadiusPx).toFloat(),
                y = -(sin(rad) * outerRadiusPx).toFloat()
            )
        }
    }

    // 全部气泡独立错峰进度（0 重组 GPU 驱动）
    val innerProgress = remember { List(4) { Animatable(0f) } }
    val outerProgress = remember { List(5) { Animatable(0f) } }
    val fabPressScale = remember { Animatable(1f) }
    val scrimAlphaState = animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 480f),
        label = "radial_scrim_alpha"
    )
    val fabIconRotationState = animateFloatAsState(
        targetValue = if (isOpen) 45f else 0f,
        animationSpec = spring(dampingRatio = 0.76f, stiffness = 520f),
        label = "radial_fab_rotation"
    )

    LaunchedEffect(isOpen) {
        if (isOpen) {
            innerProgress.forEachIndexed { index, anim ->
                launch {
                    delay(index * 20L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = 460f,
                            visibilityThreshold = 0.002f
                        )
                    )
                }
            }
        } else {
            innerProgress.forEach { anim ->
                launch {
                    anim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 140)
                    )
                }
            }
        }
    }

    LaunchedEffect(isOpen, isOuterRingExpanded) {
        if (isOpen && isOuterRingExpanded) {
            outerProgress.forEachIndexed { index, anim ->
                launch {
                    delay(index * 18L)
                    anim.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = 440f,
                            visibilityThreshold = 0.002f
                        )
                    )
                }
            }
        } else {
            outerProgress.forEach { anim ->
                launch {
                    anim.animateTo(
                        targetValue = 0f,
                        animationSpec = tween(durationMillis = 130)
                    )
                }
            }
        }
    }

    var fabCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    // 始终通过 rememberUpdatedState 访问最新槽位列表，杜绝 pointerInput 划选命中陈旧闭包
    val latestInnerActions by rememberUpdatedState(innerActions)
    val latestOuterActions by rememberUpdatedState(outerActions)
    val latestAnchorRecorder by rememberUpdatedState(anchorRecorder)

    fun triggerInnerActionAt(index: Int) {
        val action = latestInnerActions.getOrNull(index) ?: return
        if (action.id == "more") {
            haptics.quickRise()
            isOuterRingExpanded = !isOuterRingExpanded
            hoveredIndex = -1
            return
        }
        val offsetPx = innerOffsetsPx.getOrNull(index) ?: Offset.Zero
        fabCoords?.takeIf { it.isAttached }?.let { coords ->
            val c = coords.boundsInWindow().center + offsetPx; val half = 28f * density.density; latestAnchorRecorder?.invoke(CardTransitionAnchor(boundsInWindow = Rect(c.x - half, c.y - half, c.x + half, c.y + half), cornerRadiusDp = 28f, snippetId = null))
        }
        isOpen = false
        isOuterRingExpanded = false
        hoveredIndex = -1
        action.onExecute()
    }

    fun triggerOuterActionAt(index: Int) {
        val action = latestOuterActions.getOrNull(index) ?: return
        val offsetPx = outerOffsetsPx.getOrNull(index) ?: Offset.Zero
        fabCoords?.takeIf { it.isAttached }?.let { coords ->
            val c = coords.boundsInWindow().center + offsetPx; val half = 28f * density.density; latestAnchorRecorder?.invoke(CardTransitionAnchor(boundsInWindow = Rect(c.x - half, c.y - half, c.x + half, c.y + half), cornerRadiusDp = 28f, snippetId = null))
        }
        isOpen = false
        isOuterRingExpanded = false
        hoveredIndex = -1
        action.onExecute()
    }

    // 使用 derivedStateOf 隔离布尔可见性阈值，防止 120Hz 动画浮点进度每帧触发整棵 RadialCreateFab 重组
    val showScrim by remember { derivedStateOf { isOpen || scrimAlphaState.value > 0.01f } }
    val showOuterBubbles = remember(outerProgress) {
        outerProgress.map { anim ->
            derivedStateOf { (isOpen && isOuterRingExpanded) || anim.value > 0.01f }
        }
    }
    val showInnerBubbles = remember(innerProgress) {
        innerProgress.map { anim ->
            derivedStateOf { isOpen || anim.value > 0.01f }
        }
    }
    // 缓存最后一个非空悬停项，保证提示胶囊在 AnimatedVisibility 退场期间平滑淡出而不闪灭
    var cachedHoveredAction by remember { mutableStateOf<RadialCreateAction?>(null) }
    val currentHoveredAction = innerActions.getOrNull(hoveredIndex)
    if (currentHoveredAction != null) {
        cachedHoveredAction = currentHoveredAction
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. 轻度全屏暗幕遮罩
        if (showScrim) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        // 适度减轻浅色暗幕压迫感，保持 HyperOS 暖米白界面通透度
                        alpha = scrimAlphaState.value * if (isDark) 0.48f else 0.24f
                    }
                    .background(Color.Black)
                    .then(
                        if (isOpen) {
                            Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    haptics.subtle()
                                    isOpen = false
                                    isOuterRingExpanded = false
                                    hoveredIndex = -1
                                }
                            )
                        } else {
                            Modifier
                        }
                    )
            )
        }

        // 2. 一指划选时的浮动清晰中文提示胶囊（悬停气泡时浮于最外环上方，永不被拇指遮挡）
        AnimatedVisibility(
            visible = isOpen && hoveredIndex in innerActions.indices,
            enter = fadeIn(tween(100)) + scaleIn(initialScale = 0.92f, animationSpec = spring(dampingRatio = 1f, stiffness = 560f)),
            exit = fadeOut(tween(90)) + scaleOut(targetScale = 0.92f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = fabEndPadding, bottom = fabBottomPadding + if (isOuterRingExpanded) 252.dp else 188.dp)
        ) {
            val activeAction = currentHoveredAction ?: cachedHoveredAction
            if (activeAction != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight,
                    shadowElevation = 8.dp,
                    modifier = Modifier.border(
                        0.75.dp,
                        activeAction.accentColor.copy(alpha = 0.45f),
                        RoundedCornerShape(16.dp)
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(activeAction.accentColor)
                        )
                        Text(
                            text = activeAction.fullLabel,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // 3.1 外环 5 枚同源扇形气泡（点击「更多」后原地顺滑绽放，取代割裂的矩形弹窗）
        if (visible) {
            outerActions.forEachIndexed { index, action ->
                val anim = outerProgress[index]
                val targetOffset = outerOffsetsPx[index]
                if (showOuterBubbles[index].value) {
                    RadialBubbleItem(
                        action = action,
                        bubbleSize = 50.dp,
                        isDark = isDark,
                        isHovered = false,
                        progressProvider = { anim.value },
                        hoverScaleProvider = { 1f },
                        startOffsetPx = innerOffsetsPx.last(), // 从「更多」圆心顺滑向外绽放
                        targetOffsetPx = targetOffset,
                        enabled = isOpen && isOuterRingExpanded,
                        onClick = {
                            triggerOuterActionAt(index)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = fabEndPadding, bottom = fabBottomPadding)
                    )
                }
            }
        }

        // 3.2 内环 4 枚核心扇形气泡（R = 142dp，严格零遮挡）
        if (visible) {
            innerActions.forEachIndexed { index, action ->
                val anim = innerProgress[index]
                val targetOffset = innerOffsetsPx[index]
                val isHovered = hoveredIndex == index
                val hoverScaleState = animateFloatAsState(
                    targetValue = if (isHovered) 1.18f else 1.0f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 560f),
                    label = "radial_hover_scale_$index"
                )

                if (showInnerBubbles[index].value) {
                    RadialBubbleItem(
                        action = action,
                        bubbleSize = 52.dp,
                        isDark = isDark,
                        isHovered = isHovered || action.isActiveToggle,
                        progressProvider = { anim.value },
                        hoverScaleProvider = { hoverScaleState.value },
                        startOffsetPx = Offset.Zero,
                        targetOffsetPx = targetOffset,
                        enabled = isOpen,
                        onClick = {
                            triggerInnerActionAt(index)
                        },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = fabEndPadding, bottom = fabBottomPadding)
                    )
                }
            }
        }

        // 3.3 右下角舒适区核心「+」主按钮：单击展开扇形 + 按住一指划选直达
        AnimatedVisibility(
            visible = visible,
            enter = scaleIn(initialScale = 0.80f, animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f)) + fadeIn(tween(150)),
            exit = scaleOut(targetScale = 0.78f, animationSpec = spring(dampingRatio = 1.0f, stiffness = 520f)) + fadeOut(tween(120)),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = fabEndPadding, bottom = fabBottomPadding)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .onGloballyPositioned { coords -> fabCoords = coords }
                    .graphicsLayer {
                        val s = fabPressScale.value
                        scaleX = s
                        scaleY = s
                    }
                    .shadow(
                        elevation = if (isDark) 5.dp else 9.dp,
                        shape = CircleShape,
                        spotColor = primaryColor.copy(alpha = 0.34f),
                        ambientColor = Color.Black.copy(alpha = 0.16f)
                    )
                    .clip(CircleShape)
                    .background(
                        if (isOpen) {
                            if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
                        } else {
                            primaryColor
                        }
                    )
                    .then(
                        if (isOpen) {
                            Modifier.border(
                                width = 1.dp,
                                color = if (isDark) HyperNoteBorderDark else HyperNoteBorderLight,
                                shape = CircleShape
                            )
                        } else {
                            Modifier
                        }
                    )
                    .semantics {
                        role = Role.Button
                        onClick(label = "新建代码或笔记") {
                            isOpen = !isOpen
                            true
                        }
                    }
                    .pointerInput(innerOffsetsPx, dragActivatePx, minCaptureDistPx, maxBubbleCapturePx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downPos = down.position
                            var dragOpenedMenu = false
                            var movedBeyondSlop = false
                            var gestureCancelled = false

                            coroutineScope.launch {
                                fabPressScale.animateTo(0.90f, HyperOsSpringSpecs.BouncyTactile)
                            }

                            val holdJob = coroutineScope.launch {
                                delay(155L)
                                if (!isOpen) {
                                    isOpen = true
                                    dragOpenedMenu = true
                                    haptics.quickRise()
                                }
                            }

                            try {
                                while (true) {
                                    val event = awaitPointerEvent()
                                    val change = event.changes.firstOrNull { it.id == down.id }
                                    if (change == null) {
                                        // 触点丢失（被系统打断或取消），禁止误触发创建
                                        gestureCancelled = true
                                        break
                                    }
                                    if (change.isConsumed) {
                                        gestureCancelled = true
                                        break
                                    }
                                    if (!change.pressed) {
                                        break
                                    }
                                    val delta = change.position - downPos
                                    val dist = hypot(delta.x, delta.y)

                                    if (!movedBeyondSlop && dist > dragActivatePx) {
                                        movedBeyondSlop = true
                                        holdJob.cancel()
                                        if (!isOpen) {
                                            isOpen = true
                                            dragOpenedMenu = true
                                            haptics.quickRise()
                                        } else {
                                            dragOpenedMenu = true
                                        }
                                    }

                                    if (dragOpenedMenu && isOpen) {
                                        change.consume()
                                        val candidate = if (dist >= minCaptureDistPx) {
                                            var bestIdx = -1
                                            var bestDist = Float.MAX_VALUE
                                            innerOffsetsPx.forEachIndexed { idx, slotOffset ->
                                                val d = hypot(delta.x - slotOffset.x, delta.y - slotOffset.y)
                                                if (d < bestDist && d <= maxBubbleCapturePx) {
                                                    bestDist = d
                                                    bestIdx = idx
                                                }
                                            }
                                            bestIdx
                                        } else {
                                            -1
                                        }
                                        if (candidate != hoveredIndex) {
                                            hoveredIndex = candidate
                                            if (candidate != -1) {
                                                haptics.selectionTick()
                                            }
                                        }
                                    }
                                }
                            } finally {
                                holdJob.cancel()
                                coroutineScope.launch {
                                    fabPressScale.animateTo(1f, HyperOsSpringSpecs.BouncyTactile)
                                }
                            }

                            if (gestureCancelled) {
                                // 手势被系统边缘返回/弹窗打断，仅静默复位不触发业务动作
                                hoveredIndex = -1
                                if (dragOpenedMenu) {
                                    isOpen = false
                                    isOuterRingExpanded = false
                                }
                            } else if (dragOpenedMenu) {
                                val chosen = hoveredIndex
                                if (chosen in latestInnerActions.indices) {
                                    haptics.confirm()
                                    triggerInnerActionAt(chosen)
                                } else {
                                    haptics.subtle()
                                    isOpen = false
                                    isOuterRingExpanded = false
                                    hoveredIndex = -1
                                }
                            } else {
                                if (isOpen) {
                                    haptics.subtle()
                                    isOpen = false
                                    isOuterRingExpanded = false
                                    hoveredIndex = -1
                                } else {
                                    haptics.quickRise()
                                    isOpen = true
                                }
                            }
                        }
                    }
                    .testTag("fab_create_snippet")
            ) {
                Icon(
                    imageVector = AppIcons.Nav.Create,
                    contentDescription = if (isOpen) "收起创作菜单" else "展开快速创作菜单",
                    tint = if (isOpen) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            rotationZ = fabIconRotationState.value
                        }
                )
            }
        }
    }
}

@Composable
private fun RadialBubbleItem(
    action: RadialCreateAction,
    bubbleSize: Dp,
    isDark: Boolean,
    isHovered: Boolean,
    progressProvider: () -> Float,
    hoverScaleProvider: () -> Float,
    startOffsetPx: Offset,
    targetOffsetPx: Offset,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bubbleBg = if (isHovered) {
        action.accentColor
    } else if (isDark) {
        HyperNoteSurfaceDark
    } else {
        HyperNoteSurfaceLight
    }
    val contentTint = if (isHovered) Color.White else action.accentColor
    val borderColor = if (isHovered) {
        action.accentColor
    } else {
        action.accentColor.copy(alpha = if (isDark) 0.42f else 0.28f)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                layout(placeable.width, placeable.height) {
                    val p = progressProvider()
                    val clamped = p.coerceIn(0f, 1.15f)
                    val curX = startOffsetPx.x + (targetOffsetPx.x - startOffsetPx.x) * clamped
                    val curY = startOffsetPx.y + (targetOffsetPx.y - startOffsetPx.y) * clamped
                    // 像素级同心圆对齐：纯圆球中心与主 FAB (54dp) 中心严格重合
                    val deltaHalf = (bubbleSize.toPx() - 54.dp.toPx()) / 2f
                    val tx = (curX + deltaHalf).roundToInt()
                    val ty = (curY + deltaHalf).roundToInt()
                    placeable.placeWithLayer(tx, ty) {
                        val hoverS = hoverScaleProvider()
                        val s = (0.35f + 0.65f * clamped) * hoverS
                        scaleX = s
                        scaleY = s
                        alpha = (p * 1.45f).coerceIn(0f, 1f)
                    }
                }
            }
    ) {
        val bubbleVisualMod = if (isHovered) {
            Modifier
                .size(bubbleSize)
                .shadow(
                    elevation = 11.dp,
                    shape = CircleShape,
                    clip = false,
                    spotColor = action.accentColor.copy(alpha = 0.48f),
                    ambientColor = Color.Black.copy(alpha = 0.16f)
                )
                .clip(CircleShape)
                .background(bubbleBg)
                .border(1.1.dp, borderColor, CircleShape)
        } else {
            Modifier
                .size(bubbleSize)
                .hyperOsBackdropGlass(
                    shape = CircleShape,
                    isDark = isDark,
                    blurRadius = 16.dp,
                    tintAlphaLight = 0.56f,
                    tintAlphaDark = 0.54f,
                    shadowElevation = if (isDark) 5.dp else 8.dp,
                    enableLiquidSheen = true,
                    accentRimColor = action.accentColor
                )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = bubbleVisualMod
                .bouncyClickable(
                    enabled = enabled,
                    scaleDown = 0.90f,
                    hapticStyle = HapticStyle.CONFIRM,
                    onClick = onClick
                )
                .testTag("radial_action_${action.id}")
        ) {
            if (action.icon != null) {
                Icon(
                    imageVector = action.icon,
                    contentDescription = action.fullLabel,
                    tint = contentTint,
                    modifier = Modifier.size(22.dp)
                )
            } else if (action.badgeText != null) {
                Text(
                    text = action.badgeText,
                    fontSize = when {
                        action.badgeText.length >= 4 -> 11.5.sp
                        action.badgeText.length == 3 -> 13.sp
                        else -> 15.sp
                    },
                    fontWeight = FontWeight.ExtraBold,
                    color = contentTint,
                    letterSpacing = (-0.4).sp
                )
            }
        }

        if (action.showClipboardDot && !isHovered) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer {
                        translationX = (-3).dp.toPx()
                        translationY = 3.dp.toPx()
                    }
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(action.accentColor)
                    .border(1.4.dp, bubbleBg, CircleShape)
            )
        }
    }
}
