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
     * 底层统一振动发射器，在 Android 13+ (HyperOS) 优先走低延迟触觉通道 (USAGE_TOUCH)
     */
    private fun playEffect(effect: VibrationEffect) {
        val v = vibrator ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = android.os.VibrationAttributes.Builder()
                    .setUsage(android.os.VibrationAttributes.USAGE_TOUCH)
                    .build()
                v.vibrate(effect, attrs)
            } else {
                v.vibrate(effect)
            }
        } catch (_: Throwable) {
            try {
                v.vibrate(effect)
            } catch (_: Throwable) {}
        }
    }

    /**
     * 微刻度反馈 (Micro-Tick)
     * 适配小米17 X轴线性马达 CyberEngine：调用低幅值微刻度原生波形 (PRIMITIVE_TICK)
     * 适用于：底部导航 Dock 切换、标签切换、滑动卡扣感、下拉选择
     */
    fun tick() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.65f)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                playEffect(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                playEffect(VibrationEffect.createOneShot(8, 70))
            } else {
                runFallbackTick()
            }
        } catch (_: Throwable) {
            runFallbackTick()
        }
    }

    /**
     * 超轻量触碰微震 (Subtle Whisper)
     * 适用于：光标在代码间移动、轻微划过操作项
     */
    fun subtle() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.45f)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f)
                    .compose()
                playEffect(composition)
            } else {
                runFallbackTick()
            }
        } catch (_: Throwable) {
            runFallbackTick()
        }
    }

    /**
     * 确认/卡扣反馈 (Confirm-Click)
     * 适配小米17 X轴线性马达：调用原生干脆清晰的瞬态打击波形 (PRIMITIVE_CLICK)
     * 适用于：收藏点亮 (Star)、开关切换 (Switch)、复制到剪贴板、点击代码卡片
     */
    fun confirm() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.95f)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                playEffect(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                playEffect(VibrationEffect.createOneShot(16, 150))
            } else {
                runFallbackConfirm()
            }
        } catch (_: Throwable) {
            runFallbackConfirm()
        }
    }

    /**
     * 机械滚轮微感 (Spin Gear)
     * 适用于：连续滚动刻度、滑动吸附、切换模板轮播
     */
    fun spin() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SPIN, 0.6f)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.5f)
                    .compose()
                playEffect(composition)
            } else {
                runFallbackTick()
            }
        } catch (_: Throwable) {
            runFallbackTick()
        }
    }

    /**
     * 上升阻尼感 (Quick Rise)
     * 适用于：底部弹窗 (ModalBottomSheet) 展开、浮层上拉、FAB 新建面板升起
     */
    fun quickRise() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.75f)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 10, 20, 15)
                val amplitudes = intArrayOf(0, 80, 0, 160)
                playEffect(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                runFallbackConfirm()
            }
        } catch (_: Throwable) {
            runFallbackConfirm()
        }
    }

    /**
     * 重度质感反馈 (Heavy / Warning)
     * 适配小米17 X轴线性马达：调用深沉厚重的重度冲击原语 (PRIMITIVE_THUD)
     * 适用于：删除代码片段、清空数据、重置配置
     */
    fun heavy() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                playEffect(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                playEffect(VibrationEffect.createOneShot(32, 210))
            } else {
                runFallbackHeavy()
            }
        } catch (_: Throwable) {
            runFallbackHeavy()
        }
    }

    /**
     * 成功双连震动 (Success Double-Pulse)
     * 适用于：Git 同步成功、保存代码片段、克隆完成
     * 适配小米澎湃OS：微刻度 + 确认击打的复合双节奏
     */
    fun success() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.6f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.9f, 40)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 12, 50, 18)
                val amplitudes = intArrayOf(0, 150, 0, 220)
                playEffect(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                runFallbackConfirm()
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
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, 0.9f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 1.0f, 30)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 22, 35, 30)
                val amplitudes = intArrayOf(0, 190, 0, 230)
                playEffect(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                runFallbackHeavy()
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
