package com.aistudio.snippetstudio.ui.components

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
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
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.SoftAmbientShadowWarm
import com.aistudio.snippetstudio.ui.theme.SoftSpotShadowWarm
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.HyperOsSpringSpecs
import com.aistudio.snippetstudio.ui.util.bouncyClickable

/**
 * 旗舰级悬浮微晶多功能导航底栏 (FloatingDockBar)
 *
 * 【架构设计与现代 Android 教学定位】
 * 遵循现代移动系统（iOS Dynamic Island / HyperOS Dock）的人机交互美学：
 * 1. **悬浮微晶气泡形态 (Floating Capsule Surface)**：
 *    - 摒弃传统铺满底部的生硬底栏，采用带 0.75dp 迎光微晶高光切边的药丸形浮动容器；
 *    - 高度贴合现代全面屏手机手势横条 (Home Bar)，自动向上抬升避让 `WindowInsets.navigationBars`；
 * 2. **临界阻尼物理流体游标 (Critically Damped Pill)**：
 *    - Tab 切换指示药丸采用 [HyperOsSpringSpecs.DockPill]，实现零超调（Zero Overshoot）极速流动吸附；
 *    - 距离目标点 0.5px 时及时进入休眠收敛，辅助 120Hz LTPO 降频至 1Hz 深度节电；
 * 3. **集成核心全局新建入口 (Add FAB Integration)**：
 *    - 居中或顺手集成核心快捷新建按钮，支持单击新建与长按打开模板快捷面板。
 *
 * @param activeTab 当前激活选中的 Tab 索引（0: 仪表盘, 1: 文件库, 2: Git同步, 3: 设置）
 * @param onTabSelected 选中目标 Tab 触发回调
 * @param onAddClick 单击快速新建按钮回调
 * @param onAddLongClick 长按新建按钮回调
 * @param hasSyncUpdate 是否存在未同步的远端新提交（在 Git 同步 Tab 显示小蓝点 Badge）
 * @param modifier 外部布局修饰符
 * @param isDarkTheme 是否处于深色模式
 */
@Composable
fun FloatingDockBar(
    activeTab: Int,
    onTabSelected: (Int) -> Unit,
    onAddClick: () -> Unit,
    onAddLongClick: (() -> Unit)? = null,
    hasSyncUpdate: Boolean = false,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null
) {
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // 🌟 1. 顶部 0.75dp 迎光微晶高光切边（与上方卡片语言高度协同）
    val specularBorderBrush = androidx.compose.runtime.remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.28f), // 左上角高光切边
                    Color.White.copy(alpha = 0.10f),
                    Color(0x18FFFFFF),
                    Color(0x06000000)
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

    // 🌟 2. 极光微晶雾面渐变基底（100% 实体高遮蔽率：彻底消灭下方卡片文字透出叠印）
    val frostedDockBrush = androidx.compose.runtime.remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF131A26), // 🌟 100% alpha 深黑微晶，彻底遮蔽底层滚动文字叠印
                    Color(0xFF0C111C)  // 100% 纯粹夜色基底，贴合 Xiaomi 17 OLED 黑色阶
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFFFFFF), // 🌟 100% alpha 纯净白瓷实体遮蔽，彻底消灭下方卡片文字透出叠印
                    Color(0xFFF9FAFB)  // 100% 晨曦奶白微晶质感，温润融入白昼背景
                )
            )
        }
    }

    val dockContentHeight = 58.dp
    val fabSize = 40.dp

    // 顶部平滑微圆角：呼应屏幕与卡片曲率，两侧与底部完全平铺贴实
    val dockShape = remember {
        RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = 0.dp,
            bottomEnd = 0.dp
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .wrapContentHeight(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // 🌟 1. 通宽稳固贴底底座（消除两侧半圆局促感与悬空白缝，自然沉浸手机手势条）
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(dockContentHeight + navBarBottom)
                .shadow(
                    elevation = if (isDark) 0.dp else 10.dp,
                    shape = dockShape,
                    clip = false,
                    ambientColor = SoftAmbientShadowWarm,
                    spotColor = SoftSpotShadowWarm
                )
                .clip(dockShape)
                .background(frostedDockBrush)
                .border(
                    width = 0.75.dp,
                    brush = specularBorderBrush,
                    shape = dockShape
                ),
            color = Color.Transparent,
            shadowElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dockContentHeight),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val totalWidth = maxWidth
                    val slotWidth = totalWidth / 5
                    val itemSize = 42.dp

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

                    // 遵循 Xiaomi 17 & HyperOS 澎湃原装级物理动效铁律：
                    // 游标指示标位移严格使用临界阻尼 (dampingRatio = 1.0f，刚度 500f，能效阈值 0.5px)，
                    // 绝对零超调晃动 (Zero Overshoot)，在 120Hz LTPO 屏上如磁吸般干脆吸附到位，静止后屏幕立即 1Hz 节能降频
                    val animatedPillOffsetState = animateFloatAsState(
                        targetValue = targetOffsetPx,
                        animationSpec = HyperOsSpringSpecs.DockPill,
                        label = "dock_indicator_spring_px"
                    )

                    val primaryColor = MaterialTheme.colorScheme.primary
                    // 🌟 底栏微调预检升级：消灭生硬大蓝圈，采用超轻柔透光微晕，极简克制不抢戏
                    val pillRadialBrush = remember(primaryColor, isDark) {
                        Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = if (isDark) 0.16f else 0.09f),
                                primaryColor.copy(alpha = if (isDark) 0.04f else 0.02f),
                                Color.Transparent
                            )
                        )
                    }

                    // 极具质感的平滑滑动背景游标 (HyperOS 流体张力水滴 + GPU 硬件加速图层)
                    Box(
                        modifier = Modifier
                            .size(itemSize)
                            .graphicsLayer {
                                val currentX = animatedPillOffsetState.value
                                val remainingDist = kotlin.math.abs(targetOffsetPx - currentX)
                                // 🌟 物理面积守恒水滴张力拉伸算法：
                                // 在跨 Tab 滑行过程中沿运动轴延展，垂直轴依据面积守恒自然微量压缩，回弹归位即刻无缝复原
                                val stretchFactor = (remainingDist / 320f).coerceIn(0f, 0.16f)
                                val stretchX = 1f + stretchFactor
                                val squishY = (1f / kotlin.math.sqrt(stretchX)).coerceIn(0.92f, 1f)
                                translationX = currentX
                                scaleX = stretchX
                                scaleY = squishY
                            }
                            .clip(CircleShape)
                            .background(pillRadialBrush)
                    )

                    // 5 个槽位交互项 (中间 Slot 2 留空给微凸加号按钮)
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tab 0: Dashboard
                        DockSlot(slotWidth = slotWidth, height = dockContentHeight) {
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
                        DockSlot(slotWidth = slotWidth, height = dockContentHeight) {
                            DockItem(
                                selected = activeTab == 1,
                                activeIcon = AppIcons.Nav.Files.filled,
                                inactiveIcon = AppIcons.Nav.Files.outlined,
                                contentDescription = "文件仓库",
                                testTag = "nav_tab_files",
                                onClick = { onTabSelected(1) }
                            )
                        }

                        // Slot 2: 方案 A 齐平内嵌高奢微晶新建按键（绝对水平居中对齐，零破形凸起，重塑纯净秩序）
                        // 交互设计：
                        // - 单击触发快速新建代码片段；长按触发模板快捷微晶抽屉面板；
                        // - 触感体系：结合 Xiaomi 17 CyberEngine X 轴马达 HapticStyle.DUAL_PHASE 双相确认触感。
                        DockSlot(slotWidth = slotWidth, height = dockContentHeight) {
                            val fabBgBrush = remember(isDark) {
                                if (isDark) {
                                    Brush.linearGradient(
                                        colors = listOf(BrandBlue, Color(0xFF4F46E5)),
                                        start = androidx.compose.ui.geometry.Offset.Zero,
                                        end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                    )
                                } else {
                                    Brush.linearGradient(
                                        colors = listOf(BrandBlue, Color(0xFF4338CA)),
                                        start = androidx.compose.ui.geometry.Offset.Zero,
                                        end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(fabSize)
                                    .shadow(
                                        elevation = if (isDark) 0.dp else 4.dp,
                                        shape = CircleShape,
                                        spotColor = BrandBlue.copy(alpha = 0.35f),
                                        ambientColor = SoftAmbientShadowWarm
                                    )
                                    .clip(CircleShape)
                                    .background(fabBgBrush)
                                    .border(
                                        width = 0.8.dp,
                                        color = if (isDark) Color(0x33FFFFFF) else Color(0x40FFFFFF),
                                        shape = CircleShape
                                    )
                                    .bouncyClickable(
                                        scaleDown = 0.90f,
                                        hapticStyle = HapticStyle.DUAL_PHASE,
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
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        // Tab 2: Git Sync
                        DockSlot(slotWidth = slotWidth, height = dockContentHeight) {
                            DockItem(
                                selected = activeTab == 2,
                                activeIcon = AppIcons.Nav.GitSync.filled,
                                inactiveIcon = AppIcons.Nav.GitSync.outlined,
                                contentDescription = "Git 同步",
                                testTag = "nav_tab_git_sync",
                                showBadge = hasSyncUpdate,
                                onClick = { onTabSelected(2) }
                            )
                        }

                        // Tab 3: Settings
                        DockSlot(slotWidth = slotWidth, height = dockContentHeight) {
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

                // 底部系统手势指示条留白区（确保 Android 系统手势小白条自然沉浸其中）
                Spacer(modifier = Modifier.height(navBarBottom))
            }
        }
    }
}

/**
 * 单个底栏槽位容器，实现绝对 1/5 屏幕等宽居中定位
 *
 * @param slotWidth 槽位固定宽度
 * @param height 槽位高度
 * @param content 槽位内部装载的 Composable 元素
 */
@Composable
private fun DockSlot(
    slotWidth: androidx.compose.ui.unit.Dp,
    height: androidx.compose.ui.unit.Dp = 58.dp,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier.size(width = slotWidth, height = height),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * 带有弹性缩放与色调渐变过渡的单个 Dock 导航项
 *
 * @param selected 当前项是否处于激活选中状态
 * @param activeIcon 激活时呈现的填充型矢量图标
 * @param inactiveIcon 未激活时呈现的线框型矢量图标
 * @param contentDescription 无障碍屏幕朗读描述
 * @param testTag UI 自动化测试定位标识
 * @param showBadge 是否在右上角显示微晶提示小蓝点
 * @param onClick 单击切换导航回调
 */
@Composable
private fun DockItem(
    selected: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    contentDescription: String,
    testTag: String,
    showBadge: Boolean = false,
    onClick: () -> Unit
) {
    val tintColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 500f),
        label = "dock_tint"
    )

    val iconScaleState = animateFloatAsState(
        targetValue = if (selected) 1.10f else 1.0f,
        animationSpec = HyperOsSpringSpecs.DockIconBounce,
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
                    val s = iconScaleState.value
                    scaleX = s
                    scaleY = s
                }
        )

        // 🌟 Xiaomi 17 纯净微晶呼吸小蓝点（指示远端存在新提交）
        if (showBadge && !selected) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer {
                        translationX = (-6).dp.toPx()
                        translationY = 6.dp.toPx()
                    }
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(BrandCyan)
                    .border(
                        width = 1.2.dp,
                        color = MaterialTheme.colorScheme.surface,
                        shape = CircleShape
                    )
            )
        }
    }
}

