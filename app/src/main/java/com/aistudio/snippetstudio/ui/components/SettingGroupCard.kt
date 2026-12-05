package com.aistudio.snippetstudio.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.CardShapeLarge
import com.aistudio.snippetstudio.ui.theme.hyperNoteCardSurface
import com.aistudio.snippetstudio.ui.theme.tactileCardSurface

/**
 * 设置页面分组小标题
 * 遵循 12~13sp 优雅灰阶加粗规范，提供明确清晰但内敛克制的视觉分组
 * 白昼模式采用沉稳高级的石板灰蓝 (Slate 700)，暗夜模式采用微晶冰蓝灰，将视觉重心归还卡片本体
 */
@Composable
fun SettingSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null
) {
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    // 跟随当前全局主题次级文字色，消除硬编码冷石板灰在暖纸感底色上的色温偏差
    val headerColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (isDark) 0.85f else 0.88f)

    Text(
        text = title,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = headerColor,
        letterSpacing = 0.4.sp,
        modifier = modifier.padding(start = 6.dp, top = 18.dp, bottom = 6.dp)
    )
}

/**
 * 设置页面内嵌分组大卡片 (SettingGroupCard)
 *
 * 【架构设计与现代 Android 教学定位】
 * 遵循 iOS 与 HyperOS 的 Grouped Inset List 设计范式：
 * 1. **全应用统一触感卡片表面系统 (Tactile Card Surface System)**：
 *    - 纯白温润浮雕基底，在白昼模式下彻底去除生硬的 1px 机械细边框；
 *    - 24dp 旗舰级超椭圆连续大圆角，与主屏 SnippetCard 维持严格的全局视觉韵律；
 * 2. **漫反射环境暖调微阴影**：
 *    - 消除传统 Android 灰色粗糙投影，呈现更通透温润的层次浮空感；
 * 3. **槽位设计 (Slot API)**：
 *    - 接受 `@Composable ColumnScope.() -> Unit` 内容插槽，支持内嵌 [SettingRowItem]、
 *      [SettingSwitchRow] 与 [SettingDivider] 无缝组合。
 *
 * @param modifier 外部布局修饰符
 * @param isDarkTheme 是否处于深色主题
 * @param content 卡片内部子项插槽作用域
 */
@Composable
fun SettingGroupCard(
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)

    val groupShape = remember { RoundedCornerShape(18.dp) }
    Surface(
        shape = groupShape,
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .hyperNoteCardSurface(
                isDark = isDark,
                shape = groupShape
            ),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            content = content
        )
    }
}

/**
 * 危险破坏性操作专属微晶卡片容器 (Danger Zone Glass)
 * 浅粉红微晶雾面 + 警示红微晶渐变边框，提供强烈的视觉隔离与防误触警示
 */
@Composable
fun DangerGroupCard(
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)

    val dangerBorderBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    BrandRose.copy(alpha = 0.40f),
                    BrandRose.copy(alpha = 0.15f),
                    Color.Transparent
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White,
                    BrandRose.copy(alpha = 0.35f),
                    Color(0xFFFFE4E6)
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    val dangerSurfaceBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0x28EF4444),
                    Color(0x18151D2A)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFAFDF2F2),
                    Color(0xEEFFF5F5)
                )
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(dangerSurfaceBrush)
            .border(
                width = 1.dp,
                brush = dangerBorderBrush,
                shape = RoundedCornerShape(20.dp)
            ),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            content = content
        )
    }
}

/**
 * 设置项果冻微晶 Squircle 图标微徽章
 * 统一委托给全局规范组件 AppIconBadge，保持 45° 迎光切边高光与 0 GC 性能
 */
@Composable
fun SettingSquircleBadge(
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    AppIconBadge(
        icon = icon,
        tint = tint,
        containerColor = containerColor,
        size = IconBadgeSize.REGULAR,
        modifier = modifier
    )
}

/**
 * 通用单行设置项 (Icon + Label + Subtitle + Trailing Content)
 * 标准行高 ~56dp，支持可点击反馈及自定义尾部视图
 */
@Composable
fun SettingRowItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconContainerColor: Color = iconTint.copy(alpha = 0.12f),
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    showChevron: Boolean = true,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    // 步骤一：根据 onClick 是否提供，动态装配微回弹点击修饰符与机械触觉
    val clickModifier = if (onClick != null) {
        Modifier.bouncyClickable(
            scaleDown = 0.985f,           // 0.985x 微小缩放，营造沉稳高级感
            hapticStyle = HapticStyle.TICK, // 激发刻度感轻震
            onClick = onClick
        )
    } else {
        Modifier
    }

    // 步骤二：单行水平两端对齐容器（左右边距 16dp，垂直内边距 13dp）
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(clickModifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // 步骤三：左侧内容区（图标微徽章 + 标题与副标题纵向排版）
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            // 左侧图标徽章按需渲染
            if (icon != null) {
                SettingSquircleBadge(
                    icon = icon,
                    tint = iconTint,
                    containerColor = iconContainerColor
                )
                Spacer(modifier = Modifier.width(13.dp))
            }

            // 文本信息列
            Column(modifier = Modifier.weight(1f)) {
                // 主标题文字
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                // 副标题说明文字
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        // 步骤四：右侧尾部内容区（可自定义挂载 Badge/Switch/Text，以及导航小箭头）
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (trailingContent != null) {
                trailingContent()
            }
            // 导航前向箭头指示器 (Chevron)
            if (showChevron) {
                if (trailingContent != null) {
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Icon(
                    imageVector = AppIcons.Action.Forward,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

/**
 * 集成 Material 3 物理 Switch 开关的单行设置项 (SettingSwitchRow)
 * 支持整行点击联动触发开关翻转与触感原语
 */
@Composable
fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    iconContainerColor: Color = iconTint.copy(alpha = 0.12f),
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 11.dp),
    enabled: Boolean = true
) {
    // 步骤一：外层整行点击包装（点击行任意位置均能切换开关，并触发 CONFIRM 机械卡扣震动）
    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(
                enabled = enabled,
                scaleDown = 0.985f,
                hapticStyle = HapticStyle.CONFIRM,
                onClick = { onCheckedChange(!checked) }
            )
            .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (icon != null) {
                SettingSquircleBadge(
                    icon = icon,
                    tint = iconTint,
                    containerColor = iconContainerColor
                )
                Spacer(modifier = Modifier.width(13.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        color = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            // 激活态轨道与滑块全面跟随当前主题主色与对比前景色，消除硬编码电光蓝割裂感
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

/**
 * 优雅的内嵌分割线（左侧默认缩进 65dp 与图标右侧文字基准线严格绝对对齐，彻底消除锯齿）
 */
@Composable
fun SettingDivider(
    modifier: Modifier = Modifier,
    insetStart: Dp = 65.dp
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = insetStart, end = 16.dp)
            .height(0.8.dp)
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    )
}

/**
 * 紧凑型胶囊药丸分段选择器 (Segmented Control)
 * 遵循 Xiaomi 17 渲染铁律：采用 graphicsLayer 进行硬件图层位移，规避 Measure/Layout 重布局阶段；
 * 配合物理弹簧曲线与触觉微刻度反馈。
 */
@Composable
fun <T> AppSegmentedControl(
    items: List<T>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    itemLabel: (T) -> String = { it.toString() },
    itemIcon: ((T) -> ImageVector?)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val totalWidth = maxWidth
            val segmentWidth = totalWidth / items.size.coerceAtLeast(1)

            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = 600f),
                label = "SegmentIndicator"
            )

            // 选中的悬浮胶囊滑块：采用 graphicsLayer 实现 120Hz 硬件满帧平滑位移
            Box(
                modifier = Modifier
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = indicatorOffset.toPx()
                    }
                    .padding(3.dp)
                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(9.dp))
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(
                        0.8.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                        RoundedCornerShape(9.dp)
                    )
            )

            // 文本和图标交互层
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val icon = itemIcon?.invoke(item)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(9.dp))
                            .bouncyClickable(
                                scaleDown = 0.96f,
                                hapticStyle = HapticStyle.SELECTION_TICK,
                                onClick = {
                                    if (selectedIndex != index) {
                                        onItemSelected(index)
                                    }
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            if (icon != null) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                            }
                            Text(
                                text = itemLabel(item),
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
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

/**
 * 设置项极客微晶数据芯片 (SettingChipBadge)
 * 具备 45° 迎光切边高光质感与等宽/加粗展示，为片段统计、落盘状态、代码字体标签提供统一高规格呈现
 */
@Composable
fun SettingChipBadge(
    text: String,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.primary,
    containerColor: Color = tint.copy(alpha = 0.12f),
    icon: ImageVector? = null,
    isMonospace: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
        border = androidx.compose.foundation.BorderStroke(
            0.8.dp,
            tint.copy(alpha = 0.22f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(11.dp)
                )
            }
            Text(
                text = text,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = if (isMonospace) FontFamily.Monospace else FontFamily.Default,
                color = tint,
                maxLines = 1
            )
        }
    }
}

/**
 * 旗舰硬件协同认证微晶微胶囊 (HardwareSpecBadge)
 * 专为 Snapdragon 8 至尊版与 CyberEngine 等旗舰硬件认证设计
 * 具备极细 0.6dp 微切边、低饱和磨砂背景与专属发光指示微圆点，彻底消除塑料边框感
 */
@Composable
fun HardwareSpecBadge(
    text: String,
    indicatorColor: Color,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null
) {
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val bgColor = if (isDark) Color(0x18FFFFFF) else Color(0x0C0F172A)
    val borderColor = if (isDark) Color(0x28FFFFFF) else Color(0x1A0F172A)
    val textColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF475569)

    Surface(
        shape = RoundedCornerShape(7.dp),
        color = bgColor,
        border = androidx.compose.foundation.BorderStroke(0.6.dp, borderColor),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.5.dp)
        ) {
            // 微晶核心指示点
            Box(
                modifier = Modifier
                    .size(4.5.dp)
                    .clip(CircleShape)
                    .background(indicatorColor)
            )
            Text(
                text = text,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                fontFamily = FontFamily.Monospace,
                color = textColor,
                maxLines = 1,
                letterSpacing = (-0.1).sp
            )
        }
    }
}


