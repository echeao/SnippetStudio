package com.aistudio.snippetstudio.ui.util

import android.content.Context
import android.os.Build
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Xiaomi 17 & HyperOS 3 旗舰级仿生触觉反馈引擎 (Tactile Haptic Engine 2.0)
 *
 * 深度结合高通骁龙旗舰芯片与 CyberEngine 超宽频 X 轴线性马达，
 * 采用原生硬件 Composition 硬件波形合成器与 Android 13+ USAGE_TOUCH 低延迟硬件通道，
 * 彻底消除传统 Android 振动的散、沉、拖尾与延迟，
 * 打造媲美 Apple Taptic Engine 的清脆、实体、紧致与毫秒级急刹制动质感。
 */
class AppHapticFeedback(
    private val context: Context,
    private val composeHaptics: androidx.compose.ui.hapticfeedback.HapticFeedback
) {
    companion object {
        /**
         * 全局仿生触觉总闸开关（默认开启）
         * 贯穿 Xiaomi 17 底层马达与 Compose Fallback 通道，与本地持久化偏好强实时同步。
         * 若置为 false，全应用内所有触觉原语（按键微动、阻尼、刻度、成功/错误脉冲）均实现零开销物理静音。
         */
        @Volatile
        var isGlobalHapticsEnabled: Boolean = true

        /**
         * 静态预构建 USAGE_TOUCH 触控低延迟硬件通道属性（零 GC 分配，直通硬件内核中断）
         */
        val STATIC_TOUCH_ATTRIBUTES: VibrationAttributes? by lazy {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                try {
                    VibrationAttributes.Builder()
                        .setUsage(VibrationAttributes.USAGE_TOUCH)
                        .build()
                } catch (_: Throwable) {
                    null
                }
            } else {
                null
            }
        }
    }

    /**
     * 硬件振动器单例服务（API 31+ 优先走 VibratorManager）
     */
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
     * 硬件原语支持性探针缓存（API 30+ 检查设备是否原生支持 Rich Haptics 原语）
     */
    private val isPrimitiveSupported: Boolean by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && vibrator != null) {
            try {
                vibrator?.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                ) ?: false
            } catch (_: Throwable) {
                false
            }
        } else {
            false
        }
    }

    // =========================================================================
    // 🌟 Xiaomi 17 专属预编译硬件波形 (Pre-compiled Vibration Primitives)
    // 彻底消除每次触碰现场 new Builder() 与 JNI 动态解析耗时，达到 0ms 零延迟跟手与极致急刹
    // =========================================================================

    private val precompiledLowTickEffect: VibrationEffect? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isPrimitiveSupported) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.35f)
                    .compose()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.32f)
                    .compose()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect.createOneShot(3, 35)
            } else null
        } catch (_: Throwable) { null }
    }

    private val precompiledTickEffect: VibrationEffect? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f)
                    .compose()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect.createOneShot(4, 50)
            } else null
        } catch (_: Throwable) { null }
    }

    private val precompiledClickEffect: VibrationEffect? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.62f)
                    .compose()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect.createOneShot(6, 90)
            } else null
        } catch (_: Throwable) { null }
    }

    private val precompiledPressDownEffect: VibrationEffect? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isPrimitiveSupported) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.25f)
                    .compose()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.22f)
                    .compose()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect.createOneShot(3, 30)
            } else null
        } catch (_: Throwable) { null }
    }

    private val precompiledReleaseUpEffect: VibrationEffect? by lazy {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.52f)
                    .compose()
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                VibrationEffect.createOneShot(5, 75)
            } else null
        } catch (_: Throwable) { null }
    }

    /**
     * 纳秒级高频防堆积节流时间戳（毫秒），杜绝短周期内多源并发震动引起的马达泛音共振与拖沓
     */
    private var lastHapticTimestamp = 0L

    /**
     * 底层统一触觉发射中枢
     * 在 Android 13+ (HyperOS 3) 优先配置预编译 USAGE_TOUCH 直通硬件内核中断，消除与 GPU 渲染脱节的延迟
     */
    @Suppress("DEPRECATION")
    private fun playEffect(effect: VibrationEffect) {
        if (!isGlobalHapticsEnabled) return
        val v = vibrator ?: return
        try {
            val touchAttrs = STATIC_TOUCH_ATTRIBUTES
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && touchAttrs != null) {
                v.vibrate(effect, touchAttrs)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                @Suppress("DEPRECATION")
                val audioAttrs = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(android.media.AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .build()
                v.vibrate(effect, audioAttrs)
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
     * 极速节流门禁与单次震动仲裁器：
     * 默认 45ms 黄金窗口内静默同类/次级震动，彻底消除内外层重复触发导致的双重“打嗝”连震；
     * 对连续滑动微刻度则放宽至 24ms 保持跟手丝滑。
     */
    private fun shouldThrottle(minIntervalMs: Long = 45L): Boolean {
        val now = SystemClock.uptimeMillis()
        if (now - lastHapticTimestamp < minIntervalMs) {
            return true
        }
        lastHapticTimestamp = now
        return false
    }

    // =========================================================================
    // 🌟 核心原语体系 1：轻量微刻度与滚轮级反馈 (Micro-Ticks)
    // =========================================================================

    /**
     * 极清脆微刻度反馈 (Selection Micro-Tick)
     * 模拟 Apple Watch 旋转数字表冠 (Digital Crown) 与 iOS 滚轮选择器，晶莹、透亮、极短（<3ms）
     * 适用于：底部 Dock 切换、分类标签滑动卡扣、刻度选择
     */
    fun selectionTick(isGestureScroll: Boolean = false) {
        if (!isGlobalHapticsEnabled) return
        if (isGestureScroll && shouldThrottle(minIntervalMs = 24L)) return
        val effect = precompiledLowTickEffect
        if (effect != null) {
            playEffect(effect)
        } else {
            runFallbackTick()
        }
    }

    /**
     * 兼容既有调用的微刻度（已自动路由至 selectionTick）
     */
    fun tick() = selectionTick()

    /**
     * 超轻低语级触碰微震 (Subtle Whisper)
     * 适用于：光标在代码行间移动、搜索框一键清除、滑过次级操作按钮
     */
    fun subtle() {
        if (!isGlobalHapticsEnabled) return
        if (shouldThrottle(minIntervalMs = 28L)) return
        val effect = precompiledLowTickEffect
        if (effect != null) {
            playEffect(effect)
        } else {
            runFallbackTick()
        }
    }

    /**
     * 轻度物理打击 (Light Impact)
     * 类似轻触金属壳体或按下轻型微动开关，干脆无余震
     * 适用于：普通胶囊按钮点击、卡片轻按
     */
    fun lightImpact() {
        if (!isGlobalHapticsEnabled) return
        val effect = precompiledTickEffect
        if (effect != null) {
            playEffect(effect)
        } else {
            runFallbackConfirm()
        }
    }

    /**
     * 中度机械卡扣打击 (Medium Impact / Confirm)
     * 模拟经典机械轴体触底或微动开关吸合，清脆有力
     * 适用于：点亮星标收藏 (Star)、开关切换 (Switch)、点击核心代码卡片
     */
    fun mediumImpact() {
        if (!isGlobalHapticsEnabled) return
        val effect = precompiledClickEffect
        if (effect != null) {
            playEffect(effect)
        } else {
            runFallbackConfirm()
        }
    }

    /**
     * 兼容既有调用的 confirm（自动路由至 mediumImpact）
     */
    fun confirm() = mediumImpact()

    /**
     * 重度质感冲击 (Heavy Impact)
     * 采用紧致的高能瞬态卡扣与硬件急刹制动，沉稳深邃且绝不散乱轰鸣
     * 适用于：删除代码片段、清空数据资产、危险确认
     */
    fun heavy() {
        if (!isGlobalHapticsEnabled) return
        if (shouldThrottle(minIntervalMs = 50L)) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.78f)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                playEffect(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                playEffect(VibrationEffect.createOneShot(10, 150))
            } else {
                runFallbackHeavy()
            }
        } catch (_: Throwable) {
            runFallbackHeavy()
        }
    }

    // =========================================================================
    // 🌟 核心原语体系 3：真实实体微动按键双段触感 (Dual-Phase Key Switches)
    // =========================================================================

    /**
     * 实体按键下压阶段 (Down-Stroke Pre-Click)
     * 当手指触碰到控件表面并按下的瞬态，发射轻柔微压感（类似手指压下弹簧前段）
     */
    fun pressDown() {
        if (!isGlobalHapticsEnabled) return
        val effect = precompiledPressDownEffect
        if (effect != null) {
            playEffect(effect)
        } else {
            runFallbackTick()
        }
    }

    /**
     * 实体按键回弹卡扣阶段 (Up-Stroke Release Snap)
     * 当用户手指松开或触发确认点击瞬间，发射清脆回弹微动声波，完整复刻机械按键的爽脆闭环
     */
    fun releaseUp() {
        if (!isGlobalHapticsEnabled) return
        val effect = precompiledReleaseUpEffect
        if (effect != null) {
            playEffect(effect)
        } else {
            runFallbackConfirm()
        }
    }

    // =========================================================================
    // 🌟 核心原语体系 4：复合情感化机械跳闸 (Composite Rhythms)
    // =========================================================================

    /**
     * 经典 18ms 黄金机械双联卡扣 (Success Double-Pulse)
     * 升级 Apple 经典“笃-哒”双连卡扣：前段清脆刻度 (0.32f) -> 精确 18ms 黄金紧凑间隔 -> 后段实体打击 (0.58f)
     * 节奏紧密一体，无迟滞拖尾，如精工相机快门瞬间咬合
     * 适用于：Git 同步成功、代码片段保存成功、复制到剪贴板成功
     */
    fun success() {
        if (!isGlobalHapticsEnabled) return
        if (shouldThrottle(minIntervalMs = 90L)) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.32f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.58f, 18)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 6, 18, 10)
                val amplitudes = intArrayOf(0, 60, 0, 130)
                playEffect(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                runFallbackConfirm()
            }
        } catch (_: Throwable) {
            runFallbackConfirm()
        }
    }

    /**
     * 机械警报急刹脉冲 (Warning / Alert Pulse)
     * 适用于：未保存退出警告、危险操作提示
     */
    fun warning() {
        if (!isGlobalHapticsEnabled) return
        if (shouldThrottle(minIntervalMs = 80L)) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.55f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.42f, 18)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 8, 18, 6)
                val amplitudes = intArrayOf(0, 100, 0, 60)
                playEffect(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                runFallbackConfirm()
            }
        } catch (_: Throwable) {
            runFallbackConfirm()
        }
    }

    /**
     * 故障受控三联短刹击打 (Error Alert)
     * 3 次递减的高频紧凑敲击，严肃警告但绝不产生漫无目的的低频泛音与松散空腔共振
     * 适用于：Git 鉴权失败、语法校验报错、写入磁盘失败
     */
    fun error() {
        if (!isGlobalHapticsEnabled) return
        if (shouldThrottle(minIntervalMs = 120L)) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_FALL, 0.70f)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.55f, 20)
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.35f, 20)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 10, 20, 8, 20, 6)
                val amplitudes = intArrayOf(0, 140, 0, 90, 0, 60)
                playEffect(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                runFallbackHeavy()
            }
        } catch (_: Throwable) {
            runFallbackHeavy()
        }
    }

    // =========================================================================
    // 🌟 核心原语体系 5：手势流体动力学与阻尼张力 (Fluid Motion & Friction)
    // =========================================================================

    /**
     * 橡皮筋手势拉伸张力阻尼 (Rubber-Banding Stretch Friction)
     * 当用户拉拽卡片超出阈值时，随着 [stretchRatio] (0.0f ~ 1.0f) 增加，动态调制微震幅值，
     * 让手指真实感受到弹簧内部金属晶格被拉扯时越来越紧的物理张力感！
     */
    fun dragFriction(stretchRatio: Float) {
        if (!isGlobalHapticsEnabled) return
        if (shouldThrottle(minIntervalMs = 38L)) return
        val clampedRatio = stretchRatio.coerceIn(0f, 1f)
        val amplitude = 0.20f + clampedRatio * 0.30f // 动态映射 0.20f -> 0.50f，更紧致细腻
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isPrimitiveSupported) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, amplitude)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, amplitude)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                playEffect(VibrationEffect.createOneShot(3, (amplitude * 100).toInt().coerceAtLeast(25)))
            } else {
                runFallbackTick()
            }
        } catch (_: Throwable) {
            runFallbackTick()
        }
    }

    /**
     * 机械滚轮微感 (Spin Gear)
     * 适用于：连续滚动刻度、滑动吸附、切换模板轮播
     */
    fun spin() {
        if (!isGlobalHapticsEnabled) return
        if (shouldThrottle(minIntervalMs = 26L)) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && isPrimitiveSupported) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SPIN, 0.38f)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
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
     * 升起阻尼感 (Quick Rise)
     * 适用于：底部微晶抽屉展开、浮层上拉、FAB 新建面板升起
     */
    fun quickRise() {
        if (!isGlobalHapticsEnabled) return
        if (shouldThrottle(minIntervalMs = 50L)) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_QUICK_RISE, 0.52f)
                    .compose()
                playEffect(composition)
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 6, 14, 10)
                val amplitudes = intArrayOf(0, 50, 0, 100)
                playEffect(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                runFallbackConfirm()
            }
        } catch (_: Throwable) {
            runFallbackConfirm()
        }
    }

    /**
     * 开关切换非对称吸附 (Switch Toggle Engagement)
     * [checked] = true 为开：触发微阻尼上升卡入；false 为关：触发微回弹滑落
     */
    fun switchToggle(checked: Boolean) {
        if (!isGlobalHapticsEnabled) return
        if (shouldThrottle(minIntervalMs = 40L)) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && isPrimitiveSupported) {
                val primitive = if (checked) {
                    VibrationEffect.Composition.PRIMITIVE_QUICK_RISE
                } else {
                    VibrationEffect.Composition.PRIMITIVE_QUICK_FALL
                }
                val composition = VibrationEffect.startComposition()
                    .addPrimitive(primitive, if (checked) 0.55f else 0.45f)
                    .compose()
                playEffect(composition)
            } else {
                mediumImpact()
            }
        } catch (_: Throwable) {
            runFallbackConfirm()
        }
    }

    // =========================================================================
    // 优雅保底通道 (Fallback Handlers)
    // =========================================================================

    private fun runFallbackTick() {
        if (!isGlobalHapticsEnabled) return
        try {
            composeHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } catch (_: Throwable) {}
    }

    private fun runFallbackConfirm() {
        if (!isGlobalHapticsEnabled) return
        try {
            composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
        } catch (_: Throwable) {}
    }

    private fun runFallbackHeavy() {
        if (!isGlobalHapticsEnabled) return
        try {
            composeHaptics.performHapticFeedback(HapticFeedbackType.LongPress)
        } catch (_: Throwable) {}
    }
}

/**
 * Compose 作用域内便捷获取统一仿生触觉反馈引擎实例
 */
@Composable
fun rememberAppHaptics(): AppHapticFeedback {
    val context = LocalContext.current
    val composeHaptics = LocalHapticFeedback.current
    return remember(context, composeHaptics) {
        AppHapticFeedback(context, composeHaptics)
    }
}
