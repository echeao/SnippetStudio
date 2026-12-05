package com.aistudio.snippetstudio.ui.components.icon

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
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics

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
    // 步骤一：多参数别名兼容性裁决（支持老代码 targetState 与新规范 isActive）
    val haptics = rememberAppHaptics()
    val effectiveState = if (isActive != targetState) isActive else targetState
    val effectiveIdleIcon = inactiveIcon ?: idleIcon ?: activeIcon
    val effectiveIdleTint = inactiveTint ?: idleTint ?: activeTint

    // 步骤二：状态跃迁至激活态时激发物理线性马达触觉反馈
    LaunchedEffect(effectiveState) {
        if (effectiveState && triggerHapticOnActive) {
            // 触发类似机械按键卡扣的微震动，增强操作确定性
            haptics.confirm()
        }
    }

    // 步骤三：仿生物理弹簧缩放动效（激活态轻微膨胀 1.12 倍后回弹至 1.0）
    val scale by animateFloatAsState(
        targetValue = if (effectiveState) 1.12f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy, // 中等弹性阻尼，产生轻微回弹
            stiffness = Spring.StiffnessLow                // 较低刚度，使动画柔和富有弹性
        ),
        label = "icon_scale_spring"
    )

    // 步骤四：仿生微扭转角度动效（未激活态微倾斜 -12 度，激活时回正至 0 度）
    val rotation by animateFloatAsState(
        targetValue = if (effectiveState) 0f else -12f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "icon_rotation_spring"
    )

    // 步骤五：根据当前激活状态选择对应图标与色值
    val currentIcon = if (effectiveState) activeIcon else effectiveIdleIcon
    val currentTint = if (effectiveState) activeTint else effectiveIdleTint

    // 步骤六：矢量图标绘制闭包（全程绑定 Modifier.graphicsLayer 规避 Measure/Layout 耗时重排）
    val iconBoxContent = @Composable {
        Icon(
            imageVector = currentIcon,
            contentDescription = contentDescription,
            tint = currentTint,
            modifier = Modifier
                .size(iconSize)
                // 关键性能优化点：所有缩放与旋转直接在 GPU RenderNode 变换矩阵上执行
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = rotation
                }
        )
    }

    // 步骤七：根据是否存在外部点击监听，分别包装为触控热区容器或纯展示容器
    if (onClick != null) {
        // 分支 A：具有交互点击行为，强制铺设 48dp 最小触控热区（防止在小米 17 高分辨率窄边框上误触或漏点）
        Box(
            modifier = modifier
                .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                // 附加按压回弹 0.90x 与轻微轻击触感 (TICK)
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
        // 分支 B：纯状态展示图标，尺寸与图标自身精准贴合
        Box(
            modifier = modifier.size(iconSize),
            contentAlignment = Alignment.Center
        ) {
            iconBoxContent()
        }
    }
}
