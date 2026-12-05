package com.aistudio.snippetstudio.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropGlass
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.HyperOsSpringSpecs
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics

/**
 * 澎湃级联悬浮菜单项数据模型 (HyperOS 4 Cascading Popover Menu)
 */
data class CascadingMenuItem(
    val id: String,
    val title: String,
    val subtitle: String? = null,
    val icon: ImageVector,
    val badgeDotColor: Color? = null,
    val subItems: List<CascadingSubOption> = emptyList(),
    val customSubContent: (@Composable (onCloseSub: () -> Unit, onCloseAll: () -> Unit) -> Unit)? = null,
    val onClick: (() -> Unit)? = null
)

data class CascadingSubOption(
    val id: String,
    val label: String,
    val isSelected: Boolean = false,
    val swatchBg: Color? = null,
    val swatchDot: Color? = null,
    val onSelect: () -> Unit
)

data class CascadingQuickIconAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val isHighlighted: Boolean = false,
    val highlightColor: Color = Color.Unspecified,
    val onClick: () -> Unit
)

/**
 * HyperOS 4 拟态毛玻璃微晶卡片容器 (HyperOsGlassCard)
 *
 * 复刻澎湃 OS 4 原生悬浮菜单质感：
 * - 半透明深邃暗晶 / 暖阳微透白瓷底板；
 * - 顶部高光受光面 + 底部柔光渗透的 Specular Rim 极细描边；
 * - 24dp 连续大圆角与柔和环境投影。
 */
@Composable
fun HyperOsGlassCard(
    isDark: Boolean,
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = modifier.hyperOsBackdropGlass(
            shape = shape,
            isDark = isDark,
            blurRadius = 26.dp,
            tintAlphaLight = 0.88f,
            tintAlphaDark = 0.78f,
            shadowElevation = if (isDark) 18.dp else 22.dp
        ),
        content = content
    )
}

/**
 * 澎湃 OS 4 风格右上角级联毛玻璃悬浮菜单 (HyperOsCascadingMenu)
 *
 * 交互特征（精准还原小米笔记双层叠影菜单）：
 * 1. 从右上角锚点 `TransformOrigin(1f, 0f)` 弹性展开，几乎不遮挡主屏/代码正文；
 * 2. 点击带子菜单的行后，一级主卡平滑微缩至 `0.95f`、压暗并施加 Android 12+ 原生 GPU 模糊，
 *    二级子卡从原位顺滑弹开，附带顶部 `^` 返回收起行与选中 `✓` 高亮；
 * 3. 返回键支持渐进回退（先收二级子卡，再收一级主卡）。
 */
@Composable
fun HyperOsCascadingMenu(
    visible: Boolean,
    isDark: Boolean,
    topAnchorPadding: Dp,
    endAnchorPadding: Dp = 16.dp,
    menuWidth: Dp = 214.dp,
    quickActions: List<CascadingQuickIconAction> = emptyList(),
    items: List<CascadingMenuItem>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    var activeSubItemId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(visible) {
        if (visible) {
            // 每次重新打开菜单时复位二级子菜单状态，避免关闭退场瞬间一级菜单反向弹回闪烁
            activeSubItemId = null
        }
    }

    BackHandler(enabled = visible) {
        haptics.subtle()
        if (activeSubItemId != null) {
            activeSubItemId = null
        } else {
            onDismiss()
        }
    }

    val activeSubIndex = remember(activeSubItemId, items) {
        items.indexOfFirst { it.id == activeSubItemId }
    }
    val activeSubItem = items.getOrNull(activeSubIndex)
    val hasSubOpen = activeSubItem != null
    // 缓存最后一个非空二级子菜单项与偏移量，确保 AnimatedVisibility 退场动画期间内容完整淡出而不闪灭
    var cachedSubItem by remember { mutableStateOf<CascadingMenuItem?>(null) }
    var cachedSubMenuTopOffsetDp by remember { mutableStateOf(0.dp) }
    val quickHeaderOffsetDp = if (quickActions.isNotEmpty()) 54.dp else 0.dp
    val subMenuTopOffsetDp = if (activeSubIndex >= 0) {
        (8.dp + quickHeaderOffsetDp + (activeSubIndex * 56).dp).coerceAtMost(184.dp)
    } else {
        cachedSubMenuTopOffsetDp
    }
    if (activeSubItem != null) {
        cachedSubItem = activeSubItem
        cachedSubMenuTopOffsetDp = subMenuTopOffsetDp
    }

    val parentScaleXState = animateFloatAsState(
        targetValue = if (hasSubOpen) 0.935f else 1f,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 480f),
        label = "cascading_parent_scale_x"
    )
    val parentScaleYState = animateFloatAsState(
        targetValue = if (hasSubOpen) 0.965f else 1f,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 480f),
        label = "cascading_parent_scale_y"
    )
    val parentContentAlphaState = animateFloatAsState(
        targetValue = if (hasSubOpen) 0.46f else 1f,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 480f),
        label = "cascading_parent_content_alpha"
    )

    val textPrimary = if (isDark) Color(0xFFF4F4F5) else Color(0xFF18181B)
    val textSecondary = if (isDark) Color(0xFFA1A1AA) else Color(0xFF6B7280)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.07f)
    val accentColor = MaterialTheme.colorScheme.primary

    Box(modifier = modifier.fillMaxSize()) {
        // 1. 轻柔背景暗幕遮罩（点击任意空白处关闭）
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(130))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(if (isDark) Color.Black.copy(alpha = 0.24f) else Color.Transparent)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            haptics.subtle()
                            if (activeSubItemId != null) {
                                activeSubItemId = null
                            } else {
                                onDismiss()
                            }
                        }
                    )
            )
        }

        // 2. 右上角锚点级联毛玻璃浮层
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(150)) + scaleIn(
                initialScale = 0.86f,
                transformOrigin = TransformOrigin(1f, 0f),
                animationSpec = HyperOsSpringSpecs.WindowEnter
            ),
            exit = fadeOut(tween(120)) + scaleOut(
                targetScale = 0.88f,
                transformOrigin = TransformOrigin(1f, 0f),
                animationSpec = tween(130)
            ),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = topAnchorPadding, end = endAnchorPadding)
        ) {
            Box(contentAlignment = Alignment.TopCenter) {
                // 2.1 一级主菜单卡（展开二级子卡时对称居中微缩退居后层，保持文字清晰微淡而不糊成脏斑）
                HyperOsGlassCard(
                    isDark = isDark,
                    modifier = Modifier
                        .width(menuWidth)
                        .graphicsLayer {
                            scaleX = parentScaleXState.value
                            scaleY = parentScaleYState.value
                            transformOrigin = TransformOrigin(0.5f, 0f)
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (hasSubOpen) {
                                    haptics.subtle()
                                    activeSubItemId = null
                                }
                            }
                        )
                        .testTag("hyperos_cascading_menu_root")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (hasSubOpen) Color.Black.copy(alpha = if (isDark) 0.14f else 0.025f)
                                else Color.Transparent
                            )
                            .graphicsLayer {
                                alpha = parentContentAlphaState.value
                            }
                            .padding(vertical = 8.dp)
                    ) {
                        // 可选顶部紧凑快捷图标条（编辑页：标星 / 复制 / 排版 / 全屏）
                        if (quickActions.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                quickActions.forEach { action ->
                                    val activeTint = if (action.highlightColor != Color.Unspecified) {
                                        action.highlightColor
                                    } else {
                                        accentColor
                                    }
                                    val tileBg = if (action.isHighlighted) {
                                        activeTint.copy(alpha = if (isDark) 0.22f else 0.14f)
                                    } else {
                                        if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
                                    }
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(tileBg)
                                            .bouncyClickable(
                                                enabled = !hasSubOpen,
                                                scaleDown = 0.92f,
                                                hapticStyle = HapticStyle.TICK,
                                                onClick = {
                                                    onDismiss()
                                                    action.onClick()
                                                }
                                            )
                                            .testTag("cascading_quick_${action.id}")
                                    ) {
                                        Icon(
                                            imageVector = action.icon,
                                            contentDescription = action.label,
                                            tint = if (action.isHighlighted) activeTint else textPrimary,
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(
                                color = dividerColor,
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }

                        // 一级菜单项列表
                        items.forEachIndexed { idx, item ->
                            val hasSub = item.subItems.isNotEmpty() || item.customSubContent != null
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .bouncyClickable(
                                        enabled = !hasSubOpen,
                                        scaleDown = 0.97f,
                                        hapticStyle = HapticStyle.TICK,
                                        onClick = {
                                            if (hasSub) {
                                                activeSubItemId = item.id
                                            } else {
                                                onDismiss()
                                                item.onClick?.invoke()
                                            }
                                        }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 9.dp)
                                    .testTag("cascading_item_${item.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        tint = textPrimary.copy(alpha = 0.88f),
                                        modifier = Modifier.size(19.dp)
                                    )
                                    if (item.badgeDotColor != null) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .graphicsLayer {
                                                    translationX = 3.dp.toPx()
                                                    translationY = (-3).dp.toPx()
                                                }
                                                .size(6.5.dp)
                                                .clip(CircleShape)
                                                .background(item.badgeDotColor)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(13.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (!item.subtitle.isNullOrBlank()) {
                                        Spacer(modifier = Modifier.height(1.dp))
                                        Text(
                                            text = item.subtitle,
                                            fontSize = 11.5.sp,
                                            color = textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                if (hasSub) {
                                    Icon(
                                        imageVector = AppIcons.Action.Forward,
                                        contentDescription = "展开子选项",
                                        tint = textSecondary.copy(alpha = 0.55f),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                            if (idx < items.lastIndex && item.id == "sort") {
                                HorizontalDivider(
                                    color = dividerColor,
                                    thickness = 0.6.dp,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                // 2.2 二级级联子菜单卡（完美复刻小米笔记原位叠层展开 + ^ 收起头 + ✓ 选中勾）
                AnimatedVisibility(
                    visible = hasSubOpen,
                    enter = fadeIn(tween(140)) + expandVertically(
                        expandFrom = Alignment.Top,
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 480f)
                    ) + scaleIn(
                        initialScale = 0.94f,
                        transformOrigin = TransformOrigin(0.5f, 0f),
                        animationSpec = spring(dampingRatio = 0.86f, stiffness = 480f)
                    ),
                    exit = fadeOut(tween(110)) + shrinkVertically(
                        shrinkTowards = Alignment.Top,
                        animationSpec = tween(120)
                    ),
                    modifier = Modifier.padding(top = subMenuTopOffsetDp)
                ) {
                    val sub = activeSubItem ?: cachedSubItem
                    if (sub != null) {
                        HyperOsGlassCard(
                            isDark = isDark,
                            modifier = Modifier
                                .width(menuWidth)
                                .heightIn(max = 360.dp)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {}
                                )
                                .testTag("hyperos_cascading_submenu_${sub.id}")
                        ) {
                            // 子菜单头部：图标 + 标题 + 副标题 + 向上收起箭头 ^
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClickable(
                                        scaleDown = 0.98f,
                                        hapticStyle = HapticStyle.SUBTLE,
                                        onClick = { activeSubItemId = null }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 13.dp)
                            ) {
                                Icon(
                                    imageVector = sub.icon,
                                    contentDescription = null,
                                    tint = textPrimary.copy(alpha = 0.88f),
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = sub.title,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = textPrimary
                                    )
                                    if (!sub.subtitle.isNullOrBlank()) {
                                        Text(
                                            text = sub.subtitle,
                                            fontSize = 11.5.sp,
                                            color = textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = AppIcons.Action.ArrowUp,
                                    contentDescription = "返回上级菜单",
                                    tint = textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            HorizontalDivider(
                                color = dividerColor,
                                thickness = 0.6.dp,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .verticalScroll(rememberScrollState())
                                    .padding(vertical = 6.dp)
                            ) {
                                if (sub.customSubContent != null) {
                                    sub.customSubContent.invoke(
                                        { activeSubItemId = null },
                                        {
                                            onDismiss()
                                        }
                                    )
                                } else {
                                    sub.subItems.forEach { option ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 46.dp)
                                                .bouncyClickable(
                                                    scaleDown = 0.97f,
                                                    hapticStyle = HapticStyle.CONFIRM,
                                                    onClick = {
                                                        option.onSelect()
                                                        onDismiss()
                                                    }
                                                )
                                                .padding(horizontal = 18.dp, vertical = 10.dp)
                                                .testTag("cascading_sub_${option.id}")
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                if (option.swatchBg != null) {
                                                    Box(
                                                        contentAlignment = Alignment.Center,
                                                        modifier = Modifier
                                                            .size(16.dp)
                                                            .clip(CircleShape)
                                                            .background(option.swatchBg)
                                                            .border(0.6.dp, dividerColor, CircleShape)
                                                    ) {
                                                        if (option.swatchDot != null) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(6.dp)
                                                                    .clip(CircleShape)
                                                                    .background(option.swatchDot)
                                                            )
                                                        }
                                                    }
                                                }
                                                Text(
                                                    text = option.label,
                                                    fontSize = 14.5.sp,
                                                    fontWeight = if (option.isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (option.isSelected) accentColor else textPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            if (option.isSelected) {
                                                Icon(
                                                    imageVector = AppIcons.Action.Check,
                                                    contentDescription = "已选中",
                                                    tint = accentColor,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 级联子菜单内嵌原生 Switch 开关行（供编辑页「自动折行」等布尔配置使用）
 */
@Composable
fun CascadingSubSwitchRow(
    title: String,
    checked: Boolean,
    isDark: Boolean,
    onToggle: () -> Unit
) {
    val textPrimary = if (isDark) Color(0xFFF4F4F5) else Color(0xFF18181B)
    val accent = MaterialTheme.colorScheme.primary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(
                scaleDown = 0.98f,
                hapticStyle = HapticStyle.TICK,
                onClick = onToggle
            )
            .padding(horizontal = 18.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = textPrimary
        )
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = if (isDark) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.14f),
                uncheckedBorderColor = Color.Transparent
            ),
            modifier = Modifier.graphicsLayer {
                scaleX = 0.80f
                scaleY = 0.80f
            }
        )
    }
}

/**
 * 澎湃 OS 4 锚点浮出轻菜单项数据模型 (HyperOsAnchorMenuItem)
 *
 * @param id 菜单项唯一标识（用于 testTag）
 * @param title 菜单项展示标题
 * @param icon 左侧 18dp 矢量图标
 * @param tint 自定义图标/高亮色；为 [Color.Unspecified] 时跟随主题默认色
 * @param isDestructive 是否为破坏性操作（如删除），置为 true 时自动采用 [BrandRose] 警示红
 * @param dividerBefore 是否在该项上方绘制极细缩进分隔线
 * @param onClick 点击触发业务回调
 */
data class HyperOsAnchorMenuItem(
    val id: String,
    val title: String,
    val icon: ImageVector,
    val tint: Color = Color.Unspecified,
    val isDestructive: Boolean = false,
    val dividerBefore: Boolean = false,
    val onClick: () -> Unit
)

/**
 * 澎湃 OS 4 风格锚点浮出轻菜单 (HyperOsAnchorMenu)
 *
 * 设计特征（与顶部 [HyperOsCascadingMenu] 保持 100% 视觉同源）：
 * 1. 复用 [HyperOsGlassCard] 22dp 连续圆角、微透暖白/暗晶玻璃底板与柔和投影，无全屏黑幕压暗；
 * 2. 自定义 [PopupPositionProvider] 智能对齐触发按钮右缘，下方空间不足时自动向上翻转展开防裁切；
 * 3. 外层预留投影安全缓冲区避免 Android Popup 窗口边缘截断阴影，并伴随临界阻尼弹性微缩进场。
 */
@Composable
fun HyperOsAnchorMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    isDark: Boolean,
    items: List<HyperOsAnchorMenuItem>,
    menuWidth: Dp = 192.dp
) {
    if (!expanded || items.isEmpty()) return

    val density = LocalDensity.current
    val shadowBufferH = 12.dp
    val shadowBufferV = 10.dp
    val edgeMarginPx = with(density) { 12.dp.roundToPx() }
    val verticalGapPx = with(density) { 4.dp.roundToPx() }
    val shadowBufferHPx = with(density) { shadowBufferH.roundToPx() }
    val shadowBufferVPx = with(density) { shadowBufferV.roundToPx() }
    val bottomSafePx = with(density) { 24.dp.roundToPx() }

    // 记录实际展开方向（向下 vs 向上翻转），用于精准对齐缩放锚点 TransformOrigin
    var expandUpward by remember { mutableStateOf(false) }

    val positionProvider = remember(edgeMarginPx, verticalGapPx, shadowBufferHPx, shadowBufferVPx, bottomSafePx) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                // 水平位置：让卡片视觉右缘与按钮右缘对齐（补偿外层阴影缓冲区）
                val desiredX = anchorBounds.right - (popupContentSize.width - shadowBufferHPx)
                val maxX = (windowSize.width - popupContentSize.width - edgeMarginPx + shadowBufferHPx)
                    .coerceAtLeast(edgeMarginPx - shadowBufferHPx)
                val x = desiredX.coerceIn(edgeMarginPx - shadowBufferHPx, maxX)

                // 垂直位置：优先下方展开；若贴近屏幕底部则自动翻转至按钮上方
                val belowY = anchorBounds.bottom + verticalGapPx - shadowBufferVPx
                val fitsBelow = (belowY + popupContentSize.height - shadowBufferVPx) <= (windowSize.height - bottomSafePx)
                val y = if (fitsBelow) {
                    expandUpward = false
                    belowY
                } else {
                    expandUpward = true
                    val aboveY = anchorBounds.top - popupContentSize.height + shadowBufferVPx - verticalGapPx
                    aboveY.coerceAtLeast(edgeMarginPx - shadowBufferVPx)
                }
                return IntOffset(x, y)
            }
        }
    }

    val textPrimary = if (isDark) Color(0xFFF4F4F5) else Color(0xFF18181B)
    val iconMuted = if (isDark) Color(0xFFD4D4D8) else Color(0xFF3F3F46)
    val dividerColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)

    // 每次展开驱动单次临界阻尼弹性微缩进场
    val visibleState = remember { MutableTransitionState(false) }.apply {
        targetState = true
    }

    Popup(
        popupPositionProvider = positionProvider,
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(
            focusable = true,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        AnimatedVisibility(
            visibleState = visibleState,
            enter = scaleIn(
                animationSpec = HyperOsSpringSpecs.WindowEnter,
                initialScale = 0.88f,
                transformOrigin = if (expandUpward) TransformOrigin(0.92f, 1f) else TransformOrigin(0.92f, 0f)
            ) + fadeIn(animationSpec = tween(durationMillis = 120))
        ) {
            // 预留阴影渲染缓冲区，避免 Popup 窗口边界硬裁切柔和投影
            Box(
                modifier = Modifier.padding(horizontal = shadowBufferH, vertical = shadowBufferV)
            ) {
                HyperOsGlassCard(
                    isDark = isDark,
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.width(menuWidth)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp)
                    ) {
                        items.forEach { item ->
                            if (item.dividerBefore) {
                                HorizontalDivider(
                                    thickness = 0.6.dp,
                                    color = dividerColor,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                                )
                            }

                            val itemTextColor = when {
                                item.isDestructive -> BrandRose
                                item.tint != Color.Unspecified -> textPrimary
                                else -> textPrimary
                            }
                            val itemIconColor = when {
                                item.isDestructive -> BrandRose
                                item.tint != Color.Unspecified -> item.tint
                                else -> iconMuted
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyClickable(
                                        scaleDown = 0.96f,
                                        hapticStyle = if (item.isDestructive) HapticStyle.SUBTLE else HapticStyle.TICK,
                                        onClick = {
                                            onDismissRequest()
                                            item.onClick()
                                        }
                                    )
                                    .padding(horizontal = 16.dp, vertical = 11.dp)
                                    .testTag("anchor_menu_${item.id}")
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = itemIconColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = item.title,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = itemTextColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 代码片段统一 HyperOS 4 锚点浮出轻菜单 (SnippetAnchorMenu)
 *
 * 供单列卡片 [SnippetCard]、双列瀑布流、紧凑卡片 [CompactSnippetCard] 与目录树 [ExplorerTreeView] 共享：
 * - 统一 192dp 轻巧锚点浮出体验，自动按需挂载「同步至云端」「导出到本地」等可选操作项；
 * - 内置剪贴板写入与触感反馈，彻底消除各视图重复样板代码。
 */
@Composable
fun SnippetAnchorMenu(
    expanded: Boolean,
    snippet: SnippetEntity,
    isDark: Boolean,
    onDismissRequest: () -> Unit,
    onCopySnippet: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: (() -> Unit)? = null,
    onMoveToFolder: (() -> Unit)? = null,
    onExportLocalFolder: (() -> Unit)? = null,
    onSyncGit: (() -> Unit)? = null,
    onDelete: () -> Unit,
    menuWidth: Dp = 192.dp
) {
    if (!expanded) return

    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    val items = remember(
        snippet.id,
        snippet.isStarred,
        snippet.content,
        onRename != null,
        onMoveToFolder != null,
        onExportLocalFolder != null,
        onSyncGit != null
    ) {
        buildList {
            add(
                HyperOsAnchorMenuItem(
                    id = "snippet_copy",
                    title = "复制代码",
                    icon = AppIcons.Action.Copy.outlined,
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("code", snippet.content)
                        clipboard.setPrimaryClip(clip)
                        haptics.success()
                        onCopySnippet()
                    }
                )
            )
            add(
                HyperOsAnchorMenuItem(
                    id = "snippet_star",
                    title = if (snippet.isStarred) "取消收藏" else "星标收藏",
                    icon = if (snippet.isStarred) AppIcons.Action.Star.filled else AppIcons.Action.Star.outlined,
                    tint = if (snippet.isStarred) BrandAmber else Color.Unspecified,
                    onClick = onToggleStar
                )
            )
            onSyncGit?.let { syncAction ->
                add(
                    HyperOsAnchorMenuItem(
                        id = "snippet_sync",
                        title = "推送同步",
                        icon = AppIcons.Cloud.CloudSync.outlined,
                        onClick = syncAction
                    )
                )
            }
            onRename?.let { renameAction ->
                add(
                    HyperOsAnchorMenuItem(
                        id = "snippet_rename",
                        title = "重命名",
                        icon = AppIcons.Action.Rename.outlined,
                        onClick = renameAction
                    )
                )
            }
            onMoveToFolder?.let { moveAction ->
                add(
                    HyperOsAnchorMenuItem(
                        id = "snippet_move",
                        title = "移动至文件夹",
                        icon = AppIcons.Settings.Folder.outlined,
                        onClick = moveAction
                    )
                )
            }
            onExportLocalFolder?.let { exportAction ->
                add(
                    HyperOsAnchorMenuItem(
                        id = "snippet_export",
                        title = "导出到本地",
                        icon = AppIcons.Action.Export.outlined,
                        onClick = exportAction
                    )
                )
            }
            add(
                HyperOsAnchorMenuItem(
                    id = "snippet_delete",
                    title = "删除",
                    icon = AppIcons.Action.Delete.outlined,
                    isDestructive = true,
                    dividerBefore = true,
                    onClick = onDelete
                )
            )
        }
    }

    HyperOsAnchorMenu(
        expanded = true,
        onDismissRequest = onDismissRequest,
        isDark = isDark,
        items = items,
        menuWidth = menuWidth
    )
}
