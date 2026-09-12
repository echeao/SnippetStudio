package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.example.ui.components.icon.AppIcons
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.SoftAmbientShadowWarm
import com.example.ui.theme.SoftSpotShadowWarm
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable

@Composable
fun FloatingDockBar(
    activeTab: Int,
    onTabSelected: (Int) -> Unit,
    onAddClick: () -> Unit,
    onAddLongClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null
) {
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)

    // 🌟 1. 45° 迎光微晶高光切边描边（与卡片语言高度协同）
    val specularBorderBrush = androidx.compose.runtime.remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.32f), // 左上角高光切边
                    Color.White.copy(alpha = 0.12f),
                    Color(0x18FFFFFF),
                    Color(0x08000000)
                ),
                start = androidx.compose.ui.geometry.Offset.Zero,
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White,       // 迎光纯白切边高光
                    Color(0xFFE2E8F0), // 极细冷调浅石板线，与上方卡片高度统一
                    Color(0xFFE2E8F0)  // 闭环利落轮廓，0 黑色脏泥
                ),
                start = androidx.compose.ui.geometry.Offset.Zero,
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    // 🌟 2. 极光微晶雾面渐变基底（防穿透叠印精调：高遮蔽率 + 微晶呼吸感）
    val frostedDockBrush = androidx.compose.runtime.remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF131A26), // 🌟 100% alpha 深黑微晶，彻底遮蔽底层滚动文字叠印
                    Color(0xFF0C111C)  // 100% 纯粹夜色基底
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF), // 🌟 100% alpha 纯净白瓷实体遮蔽，彻底消灭下方卡片文字透出叠印
                    Color(0xFFFAF8F5)  // 100% 晨曦奶白微晶质感，温润融入白昼背景
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        val dockShape = remember { RoundedCornerShape(33.dp) }
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = if (isDark) 0.dp else 6.dp,
                    shape = dockShape,
                    clip = false,
                    ambientColor = SoftAmbientShadowWarm,
                    spotColor = SoftSpotShadowWarm
                )
                .clip(dockShape)
                .background(frostedDockBrush)
                .then(
                    if (isDark) {
                        Modifier.border(
                            width = 1.dp,
                            brush = specularBorderBrush,
                            shape = dockShape
                        )
                    } else {
                        Modifier // 白昼模式完全剔除生硬描边
                    }
                ),
            color = Color.Transparent,
            shadowElevation = 0.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                val totalWidth = maxWidth
                val slotWidth = totalWidth / 5
                val itemSize = 46.dp

                // 映射当前 Tab 到 5 个槽位中的对应索引 (0, 1, [FAB=2], 3, 4)
                val targetSlotIndex = when (activeTab) {
                    0 -> 0
                    1 -> 1
                    2 -> 3
                    3 -> 4
                    else -> 0
                }

                val targetOffset = slotWidth * targetSlotIndex + (slotWidth - itemSize) / 2
                val density = androidx.compose.ui.platform.LocalDensity.current
                val targetOffsetPx = with(density) { targetOffset.toPx() }

                // 遵循 Apple WWDC Fluid Interfaces 铁律：
                // 内部指示标位移严格使用临界阻尼 (dampingRatio = 1.0f)，刚度提升至 StiffnessMedium，
                // 绝对无超调晃动 (Zero Overshoot)，在 120Hz+ LTPO 屏上 160ms 极速干脆吸附到位，零拖沓迟滞！
                // 核心优化：改用非委托 State，在 graphicsLayer 内部读取，彻底杜绝动画帧引发 Dock 栏整体重组！
                val animatedPillOffsetState = animateFloatAsState(
                    targetValue = targetOffsetPx,
                    animationSpec = spring(
                        dampingRatio = 1.0f,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "dock_indicator_spring_px"
                )

                val primaryColor = MaterialTheme.colorScheme.primary
                val pillRadialBrush = remember(primaryColor) {
                    Brush.radialGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.24f),
                            primaryColor.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                }
                val pillBorderBrush = remember(primaryColor) {
                    Brush.verticalGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.50f),
                            primaryColor.copy(alpha = 0.15f)
                        )
                    )
                }
                val fabGlowBrush = remember {
                    Brush.radialGradient(
                        listOf(
                            Color(0x384F46E5),
                            Color.Transparent
                        )
                    )
                }
                val fabBgBrush = remember {
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF4F46E5), Color(0xFF6366F1))
                    )
                }

                // 极具质感的平滑滑动背景游标 (Apple Fluid Jelly Stretch + Specular Rim + 全硬件加速图层)
                Box(
                    modifier = Modifier
                        .size(itemSize)
                        .graphicsLayer {
                            val currentX = animatedPillOffsetState.value
                            val remainingDist = kotlin.math.abs(targetOffsetPx - currentX)
                            // 🌟 Apple Fluid Jelly Stretch 物理果冻微形变：
                            // 高速移动中顺着位移方向自然微拉伸（scaleX +12%），垂直轻微微压缩（scaleY -6%）
                            // 接近目标位置时平顺收缩归位，100% 运行于 GPU 图层，零 GC 堆内存开销
                            val stretchX = (1f + (remainingDist / 380f)).coerceIn(1f, 1.12f)
                            val squishY = (1f - (remainingDist / 760f)).coerceIn(0.94f, 1f)
                            translationX = currentX
                            scaleX = stretchX
                            scaleY = squishY
                        }
                        .clip(CircleShape)
                        .background(pillRadialBrush)
                        .border(
                            width = 1.dp,
                            brush = pillBorderBrush,
                            shape = CircleShape
                        )
                )

                // 5 个槽位交互项
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tab 0: Dashboard
                    DockSlot(slotWidth = slotWidth) {
                        DockItem(
                            selected = activeTab == 0,
                            activeIcon = AppIcons.Nav.Dashboard.filled,
                            inactiveIcon = AppIcons.Nav.Dashboard.outlined,
                            contentDescription = "代码空间",
                            testTag = "nav_tab_dashboard",
                            onClick = { onTabSelected(0) }
                        )
                    }

                    // Tab 1: Files
                    DockSlot(slotWidth = slotWidth) {
                        DockItem(
                            selected = activeTab == 1,
                            activeIcon = AppIcons.Nav.Files.filled,
                            inactiveIcon = AppIcons.Nav.Files.outlined,
                            contentDescription = "文件仓库",
                            testTag = "nav_tab_files",
                            onClick = { onTabSelected(1) }
                        )
                    }

                    // Center Floating Add Button with Bouncy Spring Physics & Tactile Snap
                    DockSlot(slotWidth = slotWidth) {
                        Box(
                            contentAlignment = Alignment.Center
                        ) {
                            // 🌟 Xiaomi 17 HyperOS 柔光场（彻底消除常驻无休止的 infiniteRepeatable 动画，完全释放 120Hz LTPO 降频至 1Hz 节能）
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(fabGlowBrush)
                            )

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .shadow(10.dp, CircleShape, spotColor = Color(0x384F46E5), ambientColor = SoftAmbientShadowWarm)
                                    .clip(CircleShape)
                                    .background(fabBgBrush)
                                    .bouncyClickable(
                                        scaleDown = 0.90f,
                                        hapticStyle = HapticStyle.DUAL_PHASE, // 🌟 Apple 实体按键双段微动：按下微下沉，抬手清脆卡扣回弹
                                        onLongClick = onAddLongClick,
                                        onClick = onAddClick
                                    )
                                    .testTag("fab_create_snippet"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = AppIcons.Nav.Create,
                                    contentDescription = "新建代码片段",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }

                    // Tab 2: Git Sync
                    DockSlot(slotWidth = slotWidth) {
                        DockItem(
                            selected = activeTab == 2,
                            activeIcon = AppIcons.Nav.GitSync.filled,
                            inactiveIcon = AppIcons.Nav.GitSync.outlined,
                            contentDescription = "Git 同步",
                            testTag = "nav_tab_git_sync",
                            onClick = { onTabSelected(2) }
                        )
                    }

                    // Tab 3: Settings
                    DockSlot(slotWidth = slotWidth) {
                        DockItem(
                            selected = activeTab == 3,
                            activeIcon = AppIcons.Nav.Settings.filled,
                            inactiveIcon = AppIcons.Nav.Settings.outlined,
                            contentDescription = "设置",
                            testTag = "nav_tab_settings",
                            onClick = { onTabSelected(3) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockSlot(
    slotWidth: androidx.compose.ui.unit.Dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier.size(width = slotWidth, height = 64.dp),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun DockItem(
    selected: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    val tintColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        animationSpec = tween(180),
        label = "dock_tint"
    )

    val iconScale by animateFloatAsState(
        targetValue = if (selected) 1.08f else 1.0f,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = Spring.StiffnessMediumLow),
        label = "dock_icon_scale"
    )

    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .bouncyClickable(
                scaleDown = 0.92f,
                hapticStyle = HapticStyle.SELECTION_TICK, // 🌟 Apple Watch 表冠级极轻透高频微刻度
                onClick = onClick
            )
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = if (selected) activeIcon else inactiveIcon,
            contentDescription = contentDescription,
            tint = tintColor,
            modifier = Modifier
                .size(22.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
    }
}
