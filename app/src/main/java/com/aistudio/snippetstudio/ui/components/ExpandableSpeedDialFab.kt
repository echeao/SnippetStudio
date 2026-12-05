package com.aistudio.snippetstudio.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable

/**
 * 展开式快捷悬浮菜单项数据载荷 (SpeedDialAction)
 *
 * @property id 动作唯一标识，兼做自动化 UI 测试的 testTag 锚点
 * @property label 右侧/左侧气泡中展示的文字说明
 * @property icon 小悬浮圆形按钮内部渲染的矢量图标
 * @property badge 可选的微型徽标（如数量或“NEW”提示）
 * @property iconTint 图标前景色覆盖
 * @property containerColor 子按钮背景底色覆盖
 * @property onClick 点击此子操作项时的业务回调
 */
data class SpeedDialAction(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val badge: String? = null,
    val iconTint: Color? = null,
    val containerColor: Color? = null,
    val onClick: () -> Unit
)

/**
 * 现代展开式 Speed Dial 悬浮操作菜单 (ExpandableSpeedDialFab)
 *
 * 【核心微交互与动画管线设计】：
 * 1. 主图标顺滑旋转：展开时主 FAB 图标从 0 度顺时针旋转至 135 度，视觉上形成由加号/筛选向“关闭叉号”的无缝形变；
 * 2. 半透明遮罩层防穿透 (Scrim Layer)：菜单展开时全屏铺设 35% 暗黑半透明背景，点击任意空白处立即收起菜单；
 * 3. 级联入场退场动效：子操作项采用 淡入(Fade) + 垂直弹性滑动(Slide) + 缩放(Scale) 三合一进场动画；
 * 4. 触觉联动：点击子项时自动调用线性马达 CONFIRM 触感并联动收起菜单。
 */
@Composable
fun ExpandableSpeedDialFab(
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    actions: List<SpeedDialAction>,
    modifier: Modifier = Modifier,
    mainFabIcon: ImageVector = AppIcons.Action.Filter.outlined
) {
    // 步骤一：主按钮图标旋转角状态计算（展开时旋转 135 度）
    val rotation by animateFloatAsState(
        targetValue = if (isExpanded) 135f else 0f,
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "fab_rotation"
    )

    Box(modifier = modifier) {
        // 步骤二：全屏遮罩层——捕获外部点击实现快速关闭，且不展示任何涟漪指示器
        if (isExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.35f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null, // 无水波纹，保持纯净遮罩感
                        onClick = onToggleExpanded
                    )
            )
        }

        // 步骤三：右下角对齐的操作列表与主悬浮按钮垂直列
        Column(
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 28.dp, end = 20.dp) // 遵守小米 17 边缘 20dp 防误触边距
        ) {
            // 步骤四：子操作项级联展开入场与收起退场容器
            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn(tween(180)) + slideInVertically(tween(220)) { it / 2 } + scaleIn(tween(220)),
                exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 2 } + scaleOut(tween(180))
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 步骤五：循环渲染各个子功能操作按钮
                    actions.forEachIndexed { index, action ->
                        SpeedDialActionItem(
                            action = action,
                            onItemClick = {
                                // 点击后先收起折叠菜单，再执行实际动作
                                onToggleExpanded()
                                action.onClick()
                            },
                            testTag = "speed_dial_item_${action.id}"
                        )
                    }
                }
            }

            // 步骤六：核心主 FAB 悬浮按钮（56dp 标准尺寸）
            FloatingActionButton(
                onClick = onToggleExpanded,
                shape = CircleShape,
                // 展开时切换为表面反色，收起时呈现品牌蓝
                containerColor = if (isExpanded) MaterialTheme.colorScheme.onSurface else BrandBlue,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 6.dp,
                    pressedElevation = 10.dp
                ),
                modifier = Modifier
                    .size(56.dp)
                    .testTag("speed_dial_main_fab")
            ) {
                // 步骤七：承载旋转动画的主图标
                Icon(
                    imageVector = if (isExpanded) AppIcons.Action.Close else mainFabIcon,
                    contentDescription = if (isExpanded) "收起菜单" else "展开功能菜单",
                    modifier = Modifier
                        .size(24.dp)
                        .graphicsLayer {
                            // 🚀 零重组：旋转角在 GPU 变换阶段消费，动画期间不重建 Modifier 链
                            rotationZ = rotation
                        }
                )
            }
        }
    }
}

/**
 * 快捷悬浮子操作项组件 (SpeedDialActionItem)
 * 包含左侧文字气泡与右侧圆形微型 FAB
 */
@Composable
private fun SpeedDialActionItem(
    action: SpeedDialAction,
    onItemClick: () -> Unit,
    testTag: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End,
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            // 步骤一：集成弹性点击动效与物理触感反馈
            .bouncyClickable(
                scaleDown = 0.94f,
                hapticStyle = HapticStyle.CONFIRM,
                onClick = onItemClick
            )
            .padding(4.dp)
            .testTag(testTag)
    ) {
        // 步骤二：操作说明文字气泡（毛玻璃半透明 Surface）
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
            shadowElevation = 3.dp,
            modifier = Modifier.padding(end = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                // 主操作文本
                Text(
                    text = action.label,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // 步骤三：徽标 Badge 按需渲染（如标签计数或状态提示）
                if (!action.badge.isNullOrBlank()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = action.badge,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // 步骤四：右侧微型圆形动作按钮 (42dp)
        SmallFloatingActionButton(
            onClick = onItemClick,
            shape = CircleShape,
            containerColor = action.containerColor ?: MaterialTheme.colorScheme.surfaceVariant,
            contentColor = action.iconTint ?: MaterialTheme.colorScheme.onSurfaceVariant,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
            modifier = Modifier.size(42.dp)
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.label,
                tint = action.iconTint ?: MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
        }
    }
}
