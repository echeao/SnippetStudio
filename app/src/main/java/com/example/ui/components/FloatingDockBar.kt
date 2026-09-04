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
                .border(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(33.dp)
                ),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
            shadowElevation = 14.dp
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                // 顶部微光晶体高光线 (Specular Glass Hairline)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .align(Alignment.TopCenter)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f),
                                    Color.Transparent
                                )
                            )
                        )
                )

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
