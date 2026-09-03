package com.example.ui.util

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer

/**
 * 触觉触感类型选项（深度适配小米17 CyberEngine X轴马达原生物理波形）
 */
enum class HapticStyle {
    NONE,
    TICK,
    SUBTLE,
    CONFIRM,
    SPIN,
    QUICK_RISE,
    HEAVY,
    SUCCESS
}

/**
 * 物理弹簧微动效修饰符 (Physics-based Bouncy Press Modifier)
 * 当用户按压组件时，以逼真的质量与阻尼将组件微缩（如 0.95x），
 * 松手时伴随弹簧物理学回弹（Spring Physics），赋予组件生动的机械手感。
 */
fun Modifier.bouncyPress(
    scaleDown: Float = 0.95f,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val isPressed by source.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bouncy_press_scale"
    )

    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * 整合了物理弹簧按压反馈 + 机械触觉震动 + 无缝无多余水波纹毛刺的点击扩展
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    scaleDown: Float = 0.95f,
    hapticStyle: HapticStyle = HapticStyle.TICK,
    onClick: () -> Unit
): Modifier = composed {
    val haptics = rememberAppHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) scaleDown else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "bouncy_clickable_scale"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null, // 使用物理缩放作为主触控形变反馈，避免与原生水波纹冲突
            enabled = enabled,
            onClick = {
                when (hapticStyle) {
                    HapticStyle.TICK -> haptics.tick()
                    HapticStyle.SUBTLE -> haptics.subtle()
                    HapticStyle.CONFIRM -> haptics.confirm()
                    HapticStyle.SPIN -> haptics.spin()
                    HapticStyle.QUICK_RISE -> haptics.quickRise()
                    HapticStyle.HEAVY -> haptics.heavy()
                    HapticStyle.SUCCESS -> haptics.success()
                    HapticStyle.NONE -> Unit
                }
                onClick()
            }
        )
}
