package com.example.ui.util

import android.content.Context
import android.os.Build
import android.os.CombinedVibration
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * 旗舰级触觉反馈引擎 (Tactile Haptic Engine)
 * 结合系统级精密马达波形 (VibrationEffect) 与 Compose LocalHapticFeedback，
 * 为每一次交互注入清脆、拟物且极具高级感的机械阻尼质感。
 */
class AppHapticFeedback(
    private val context: Context,
    private val composeHaptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    private val vibrator: Vibrator? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vibratorManager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * 微刻度反馈 (Micro-Tick: 8ms)
     * 适用于：底部导航 Dock 切换、标签切换、滑动卡扣感、下拉选择
     */
    fun tick() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                    ?: runFallbackTick()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(10, 80))
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } catch (_: Throwable) {
            runFallbackTick()
        }
    }

    /**
     * 确认/卡扣反馈 (Confirm-Click: 16ms)
     * 适用于：收藏点亮 (Star)、开关切换 (Switch)、复制到剪贴板、点击代码卡片
     */
    fun confirm() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
                    ?: runFallbackConfirm()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(18, 160))
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (_: Throwable) {
            runFallbackConfirm()
        }
    }

    /**
     * 重度质感反馈 (Heavy / Warning: 35ms)
     * 适用于：删除代码片段、清空数据、重置配置
     */
    fun heavy() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
                    ?: runFallbackHeavy()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(35, 220))
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (_: Throwable) {
            runFallbackHeavy()
        }
    }

    /**
     * 成功双连震动 (Success Double-Pulse)
     * 适用于：Git 同步成功、保存代码片段、克隆完成
     */
    fun success() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 15, 60, 20)
                val amplitudes = intArrayOf(0, 160, 0, 230)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (_: Throwable) {
            runFallbackConfirm()
        }
    }

    /**
     * 警告/错误脉冲 (Error Alert)
     * 适用于：Token 验证失败、格式错误
     */
    fun error() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 25, 40, 35)
                val amplitudes = intArrayOf(0, 200, 0, 240)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
        } catch (_: Throwable) {
            runFallbackHeavy()
        }
    }

    private fun runFallbackTick() {
        try {
            composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } catch (_: Throwable) {}
    }

    private fun runFallbackConfirm() {
        try {
            composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
        } catch (_: Throwable) {}
    }

    private fun runFallbackHeavy() {
        try {
            composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
        } catch (_: Throwable) {}
    }
}

/**
 * Compose 作用域内便捷获取统一触觉反馈实例
 */
@Composable
fun rememberAppHaptics(): AppHapticFeedback {
    val context = LocalContext.current
    val composeHaptics = LocalHapticFeedback.current
    return remember(context, composeHaptics) {
        AppHapticFeedback(context, composeHaptics)
    }
}
