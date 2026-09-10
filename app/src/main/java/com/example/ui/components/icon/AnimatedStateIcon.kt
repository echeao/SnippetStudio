package com.example.ui.components.icon

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.rememberAppHaptics

/**
 * 120Hz 硬件加速双态过渡图标 (AnimatedStateIcon)
 *
 * 专为复制 (Copy ➔ Check)、收藏 (Unstarred ➔ Starred)、开关状态打造的高性能动效组件：
 * 1. 【GPU 图层零重排】：全程由 Modifier.graphicsLayer 控制 scale 与 rotationZ，不触发布局 Measure/Layout 阶段；
 * 2. 【仿生微弹簧 (Physical Spring)】：采用阻尼弹簧模拟机械按压回弹手感；
 * 3. 【CyberEngine 触觉卡扣】：状态突变时（如复制成功）自动激发 haptics.confirm() 机械质感震动；
 * 4. 【48dp 防误触安全热区】：支持直接挂载 onClick 事件，自动铺垫符合 Xiaomi 17 规范的 48dp 最小安全触控区与 Q 弹微压触感；
 * 5. 【双模态语义兼容】：无缝兼容 targetState/isActive、idleIcon/inactiveIcon、idleTint/inactiveTint 别名调用。
 */
@Composable
fun AnimatedStateIcon(
    activeIcon: ImageVector,
    activeTint: Color,
    modifier: Modifier = Modifier,
    targetState: Boolean = false,
    isActive: Boolean = targetState,
    idleIcon: ImageVector? = null,
    inactiveIcon: ImageVector? = null,
    idleTint: Color? = null,
    inactiveTint: Color? = null,
    iconSize: Dp = 20.dp,
    triggerHapticOnActive: Boolean = true,
    contentDescription: String? = null,
    onClick: (() -> Unit)? = null
) {
    val haptics = rememberAppHaptics()
    val effectiveState = if (isActive != targetState) isActive else targetState
    val effectiveIdleIcon = inactiveIcon ?: idleIcon ?: activeIcon
    val effectiveIdleTint = inactiveTint ?: idleTint ?: activeTint

    // 状态切换时触发仿生触感
    LaunchedEffect(effectiveState) {
        if (effectiveState && triggerHapticOnActive) {
            haptics.confirm()
        }
    }

    // 弹簧动画参数
    val scale by animateFloatAsState(
        targetValue = if (effectiveState) 1.12f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "icon_scale_spring"
    )

    val rotation by animateFloatAsState(
        targetValue = if (effectiveState) 0f else -12f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "icon_rotation_spring"
    )

    val currentIcon = if (effectiveState) activeIcon else effectiveIdleIcon
    val currentTint = if (effectiveState) activeTint else effectiveIdleTint

    val iconBoxContent = @Composable {
        Icon(
            imageVector = currentIcon,
            contentDescription = contentDescription,
            tint = currentTint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = rotation
                }
        )
    }

    if (onClick != null) {
        Box(
            modifier = modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                .bouncyClickable(
                    hapticStyle = HapticStyle.TICK,
                    scaleDown = 0.90f,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            iconBoxContent()
        }
    } else {
        Box(
            modifier = modifier.size(iconSize),
            contentAlignment = Alignment.Center
        ) {
            iconBoxContent()
        }
    }
}
