package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable

@Composable
fun FloatingDockBar(
    activeTab: Int,
    onTabSelected: (Int) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = androidx.compose.foundation.isSystemInDarkTheme()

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
                    Color(0xF2131A26), // 95% alpha 深黑微晶雾面，强力遮蔽底层滚动文字叠印
                    Color(0xEB0C111C)  // 92% alpha
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFEFFFFFF), // 99.5% alpha 迎光纯净白，彻底杜绝底层卡片文字穿透叠印
                    Color(0xF4F8FAFD)  // 96% alpha 极净微晶透白，保留光泽与呼吸感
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
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(33.dp))
                .background(frostedDockBrush)
                .border(
                    width = 1.dp,
                    brush = specularBorderBrush,
                    shape = RoundedCornerShape(33.dp)
                ),
            color = Color.Transparent,
            shadowElevation = 0.dp // 彻底置为 0.dp，消灭左右两端半圆和四周由 Android 硬件阴影管线投射的黑脏圈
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
                // 内部指示标位移严格使用临界阻尼 (dampingRatio = 1.0f)，从当前值平滑过渡至目标，
                // 绝对无超调晃动 (Zero Overshoot)，在 120Hz+ LTPO 屏上迅速收敛并允许屏幕降频节能
                val animatedPillOffsetPx by animateFloatAsState(
                    targetValue = targetOffsetPx,
                    animationSpec = spring(
                        dampingRatio = 1.0f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "dock_indicator_spring_px"
                )

                // 极具质感的平滑滑动背景游标 (Apple Specular Rim + 全硬件加速图层)
                Box(
                    modifier = Modifier
                        .size(itemSize)
                        .graphicsLayer {
                            translationX = animatedPillOffsetPx
                        }
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.24f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.06f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                )
                            ),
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
                            activeIcon = Icons.Filled.GridView,
                            inactiveIcon = Icons.Outlined.GridView,
                            contentDescription = "代码空间",
                            testTag = "nav_tab_dashboard",
                            onClick = { onTabSelected(0) }
                        )
                    }

                    // Tab 1: Files
                    DockSlot(slotWidth = slotWidth) {
                        DockItem(
                            selected = activeTab == 1,
                            activeIcon = Icons.Filled.FolderOpen,
                            inactiveIcon = Icons.Outlined.FolderOpen,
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
                            // Xiaomi 17 HyperOS Dynamic Breathing Glow Ring (GPU 合成层驱动，避免重复创建 Brush 分配垃圾)
                            val fabPulseTransition = rememberInfiniteTransition(label = "fab_pulse_ring")
                            val fabPulseScale by fabPulseTransition.animateFloat(
                                initialValue = 0.96f,
                                targetValue = 1.15f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1600, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "fab_pulse_scale"
                            )
                            val fabPulseAlpha by fabPulseTransition.animateFloat(
                                initialValue = 0.30f,
                                targetValue = 0.05f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(1600, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "fab_pulse_alpha"
                            )
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .graphicsLayer {
                                        scaleX = fabPulseScale
                                        scaleY = fabPulseScale
                                        alpha = fabPulseAlpha
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(
                                                BrandCyan,
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )

                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .shadow(12.dp, CircleShape, spotColor = BrandBlue.copy(alpha = 0.55f))
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(BrandBlue, BrandCyan)
                                        )
                                    )
                                    .bouncyClickable(
                                        scaleDown = 0.90f,
                                        hapticStyle = HapticStyle.QUICK_RISE, // 触发小米澎湃OS上升阻尼触感
                                        onClick = onAddClick
                                    )
                                    .testTag("fab_create_snippet"),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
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
                            activeIcon = Icons.Filled.CloudSync,
                            inactiveIcon = Icons.Outlined.CloudSync,
                            contentDescription = "Git 同步",
                            testTag = "nav_tab_git_sync",
                            onClick = { onTabSelected(2) }
                        )
                    }

                    // Tab 3: Settings
                    DockSlot(slotWidth = slotWidth) {
                        DockItem(
                            selected = activeTab == 3,
                            activeIcon = Icons.Filled.Settings,
                            inactiveIcon = Icons.Outlined.Settings,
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
                hapticStyle = HapticStyle.TICK,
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
