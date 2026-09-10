package com.example.ui.components.icon

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress

/**
 * 图标徽章标准化尺寸阶梯 (IconBadgeSize)
 *
 * 规范化 Xiaomi 17 紧凑视口下各层级尺寸：
 * - MICRO: 内联辅助、微标签 (Icon 14dp, 容器 22dp, R角 6dp)
 * - SMALL: 卡片次级操作、表单辅助 (Icon 16dp, 容器 30dp, R角 9dp)
 * - REGULAR: 黄金常用尺寸、列表主要项、编辑器工具 (Icon 20dp, 容器 38dp, R角 12dp)
 * - LARGE: 页面标题级、FAB、关键状态卡 (Icon 24dp, 容器 46dp, R角 15dp)
 * - HERO: 数据大屏看板、展示大标 (Icon 32dp, 容器 58dp, R角 18dp)
 */
enum class IconBadgeSize(
    val iconSize: Dp,
    val containerSize: Dp,
    val cornerRadius: Dp
) {
    MICRO(iconSize = 14.dp, containerSize = 22.dp, cornerRadius = 6.dp),
    SMALL(iconSize = 16.dp, containerSize = 30.dp, cornerRadius = 9.dp),
    REGULAR(iconSize = 20.dp, containerSize = 38.dp, cornerRadius = 12.dp),
    LARGE(iconSize = 24.dp, containerSize = 46.dp, cornerRadius = 15.dp),
    HERO(iconSize = 32.dp, containerSize = 58.dp, cornerRadius = 18.dp);

    companion object {
        val Micro get() = MICRO
        val Small get() = SMALL
        val Regular get() = REGULAR
        val Large get() = LARGE
        val Hero get() = HERO
    }
}

/**
 * 全应用统一微晶 Squircle 高光图标徽章 (AppIconBadge)
 *
 * 核心美学与渲染规范：
 * 1. 【45° 迎光微晶切边 (Specular Rim)】：双 Pass 线性高光描边，暗夜模式透亮通透，白昼模式纯净如切面白玉，0 系统阴影脏泥；
 * 2. 【晶内焦散柔光场 (Subsurface Glow)】：基于 tint 主题色柔和漫反射，营造科技极客微发光质感；
 * 3. 【零 GC 垃圾分发】：Brush 全量由 remember 缓存，滚动与重绘时 0 临时对象分配；
 * 4. 【48dp 防误触安全热区】：若提供 onClick，外层自动铺垫无感知 48dp 触控热区并绑定 CyberEngine 线性马达触感。
 */
@Composable
fun AppIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: IconBadgeSize = IconBadgeSize.REGULAR,
    containerColor: Color? = null,
    isDarkTheme: Boolean? = null,
    onClick: (() -> Unit)? = null,
    hapticStyle: HapticStyle = HapticStyle.TICK,
    contentDescription: String? = null
) {
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)

    // 默认微晶容器色：暗夜下为半透深色微晶，白昼下为极浅透亮微晶
    val effectiveContainerColor = remember(containerColor, tint, isDark) {
        containerColor ?: if (isDark) {
            tint.copy(alpha = 0.14f)
        } else {
            tint.copy(alpha = 0.10f)
        }
    }

    // 45° 迎光微晶高光切边描边画刷 (0 GC 缓存)
    val specularBorderBrush = remember(isDark, tint) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.45f), // 左上角晶体强反光
                    tint.copy(alpha = 0.25f),        // 色调渗透
                    Color.Transparent                // 右下角渐隐消融
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f), // 迎光切角纯白微光
                    tint.copy(alpha = 0.22f),
                    tint.copy(alpha = 0.08f)
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    val shape = remember(size.cornerRadius) { RoundedCornerShape(size.cornerRadius) }

    // 实体徽章渲染盒
    val badgeBox: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(size.containerSize)
                .clip(shape)
                .background(effectiveContainerColor)
                .border(
                    width = 0.8.dp,
                    brush = specularBorderBrush,
                    shape = shape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(size.iconSize)
            )
        }
    }

    // 若具备点击事件，强制注入 48dp 最小防误触触控安全热区，并挂载 Q 弹微压动效
    if (onClick != null) {
        Box(
            modifier = modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .bouncyClickable(
                    hapticStyle = hapticStyle,
                    scaleDown = 0.93f,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            badgeBox()
        }
    } else {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            badgeBox()
        }
    }
}
