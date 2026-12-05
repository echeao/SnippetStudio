package com.aistudio.snippetstudio.ui.theme

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode

/**
 * 全局色彩系统与设计令牌定义 (Color Tokens)
 *
 * 【架构设计与现代 Android 教学定位】
 * 专为现代旗舰屏幕（特别是 Xiaomi 17 全等深 120Hz LTPO 原色屏）量身定制的色彩工程体系：
 * 1. **DCI-P3 广色域高动态色调**：
 *    - 采用 [P3NeonCyan]、[P3ElectricBlue]、[P3VibrantPurple] 等高饱和度色彩；
 * 2. **OLED 硬件级纯黑断电 ([PureOledBlack])**：
 *    - 色值 `#000000` 强制 AMOLED 屏幕发光二极管完全关断下电，实现真正的 0 功耗与无限对比度；
 * 3. **WCAG AA 级高对比度文本可读性**：
 *    - 浅色模式文本与深色模式文本在各自背景上的对比度均 >= 4.5:1，保护开发者夜间阅码视力；
 * 4. **晨曦奶油与亚克力流光渐变**：
 *    - 融合玻璃拟态 (Glassmorphism) 与微质感阴影，营造低反光、不刺眼的现代 IDE 界面氛围。
 */

// ==========================================
// 旗舰级品牌色彩系统 (Brand & Accent Tokens)
// ==========================================
val BrandBlue = Color(0xFF2563EB)
val BrandBlueLight = Color(0xFF3B82F6)
val BrandBlueGlow = Color(0x402563EB)
val BrandCyan = Color(0xFF06B6D4)
val BrandCyanGlow = Color(0x3306B6D4)
val BrandPurple = Color(0xFF8B5CF6)
val BrandAmber = Color(0xFFF59E0B)
val BrandEmerald = Color(0xFF10B981)
val BrandRose = Color(0xFFF43F5E)

// ==========================================
// 旗舰暗色模式 (OLED Pure & Deep Slate Surfaces)
// 专为高端 AMOLED 屏幕深度定制，对比度与省电兼顾
// ==========================================
val PureOledBlack = Color(0xFF000000) // Xiaomi 17 OLED 像素完全关断纯黑，发光二极管 0 功耗
val DarkBgMain = Color(0xFF07090E)
val DarkSurfaceCard = Color(0xFF101623)
val DarkSurfaceGutter = Color(0xFF0C101A)
val DarkSurfaceElevated = Color(0xFF172033)
val DarkBorderSubtle = Color(0x24FFFFFF)
val DarkBorderFocused = Color(0x4D38BDF8)

// Xiaomi 17 DCI-P3 广色域荧光增强色
val P3NeonCyan = Color(0xFF00F2FE)
val P3ElectricBlue = Color(0xFF38BDF8)
val P3VibrantPurple = Color(0xFFA855F7)

// 符合 WCAG AA 级高对比度的文本体系
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFFA5B4CB)
val DarkTextMuted = Color(0xFF718096)

// ==========================================
// 旗舰浅色模式 (Chalk White & Frosted Slate)
// ==========================================
val LightBgMain = Color(0xFFF8FAFC)
val LightBgGradientStart = Color(0xFFFFFFFF)
val LightBgGradientMid = Color(0xFFF1F5F9)
val LightBgGradientEnd = Color(0xFFE2E8F0)
val LightCardBg = Color(0xFFFFFFFF)
val LightCardBorder = Color(0x2664748B)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF475569)
val LightTextMuted = Color(0xFF64748B)

// ==========================================
// 亚克力玻璃渐变与氛围流光 (Acrylic & Glass)
// ==========================================
val GlassGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFAFFFFFF),
        Color(0xEEF8FAFC)
    )
)

val DarkGlassGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xF0141D2E),
        Color(0xFA0B0F19)
    )
)

val DarkBackgroundGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF0D1322),
        Color(0xFF07090E),
        Color(0xFF04060A)
    )
)

val OledDarkBackgroundGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF060910),
        Color(0xFF000000),
        Color(0xFF000000)
    )
)

// ==========================================
// 晨曦奶油 (Warm Soft UI) 核心系统色盘
// ==========================================
val PorcelainCodeGutter = Color(0xFFF5F4F0) // 浅色白瓷微灰护眼代码槽内胆
val DarkCodeGutter = Color(0xFF0A0D15)      // 暗夜深邃黑曜石代码槽内胆

// 马卡龙低饱和生活化点缀色
val PastelPeachBg = Color(0xFFFFE4E6)
val PastelPeachText = Color(0xFFE11D48)
val PastelMintBg = Color(0xFFDCFCE7)
val PastelMintText = Color(0xFF059669)
val PastelHoneyBg = Color(0xFFFEF3C7)
val PastelHoneyText = Color(0xFFD97706)
val PastelLavenderBg = Color(0xFFEDE9FE)
val PastelLavenderText = Color(0xFF7C3AED)
val PastelSkyBg = Color(0xFFE0F2FE)
val PastelSkyText = Color(0xFF0284C7)

val LightBackgroundGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFF3EFFC), // 顶部淡薰衣草薄紫晨光
        Color(0xFFF9F7F4), // 中部奶霜微白，保障代码卡片高清晰阅读
        Color(0xFFFDF3EA)  // 底部浅杏晨阳暖白，自然包裹悬浮底栏
    )
)

val BrandHeroGradient = Brush.linearGradient(
    colors = listOf(
        Color(0xFF2563EB),
        Color(0xFF7C3AED)
    )
)

val PulseGreenBg = Color(0x1F10B981)
val PulseGreenText = Color(0xFF059669)

// ==========================================
// 珊瑚橙焰主题专属色彩令牌 (Coral Flame Theme Tokens)
// ==========================================
val CoralPrimary = Color(0xFFF97316)        // 主橙色
val CoralPrimaryDark = Color(0xFFEA580C)    // 深橙主色
val CoralSecondary = Color(0xFFF43F5E)      // 玫瑰辅助
val CoralContainer = Color(0xFF7C2D12)      // 深色容器
val CoralOnContainer = Color(0xFFFFDBC2)    // 深色容器内文本

// ==========================================
// 翡翠极简主题专属色彩令牌 (Emerald Zen Theme Tokens)
// ==========================================
val EmeraldPrimary = Color(0xFF10B981)      // 翡翠主色
val EmeraldSecondary = Color(0xFF06B6D4)    // 冷翠辅助
val EmeraldContainer = Color(0xFF064E3B)    // 深色容器
val EmeraldOnContainer = Color(0xFFA7F3D0)  // 深色容器内文本

// ==========================================
// 商务蓝钻主题专属色彩令牌 (Business Blue Theme Tokens)
// ==========================================
val BusinessPrimary = Color(0xFF2563EB)     // 商务蓝主色
val BusinessSecondary = Color(0xFF4F46E5)   // 靛蓝辅助
val BusinessContainer = Color(0xFF1E3A8A)   // 深色容器
val BusinessOnContainer = Color(0xFFDBEAFE) // 深色容器内文本

// ==========================================
// 樱花粉紫主题专属色彩令牌 (Sakura Pink Theme Tokens)
// ==========================================
val SakuraPrimary = Color(0xFFEC4899)       // 樱花粉主色
val SakuraSecondary = Color(0xFFA855F7)     // 紫罗兰辅助
val SakuraContainer = Color(0xFF831843)     // 深色容器
val SakuraOnContainer = Color(0xFFFCE7F3)   // 深色容器内文本

private const val SHIMMER_PERIOD_PX = 600f

/**
 * 旗舰级微光骨架屏共享状态 (Shimmer State)
 *
 * 【零 GC 契约】：[brush] 以 [TileMode.Repeated] 预记忆，全生命周期仅分配一次；
 * [currentOffset] 仅允许在 Draw 阶段（drawBehind / graphicsLayer）读取，
 * 绝不在组合期消费，从而杜绝每帧 Brush 分配与骨架屏整体重组。
 */
@Stable
class ShimmerState internal constructor(
    private val offsetState: State<Float>,
    val brush: Brush,
    val periodPx: Float
) {
    /**
     * 当前微光扫掠的平移偏移标量（供 Draw 阶段消费，零组合重组）
     */
    val currentOffset: Float
        get() = offsetState.value
}

/**
 * 旗舰级微光骨架屏动效状态工厂 (Shimmer Brush for Skeleton Loading)
 *
 * 多个骨架占位块应共享同一 [ShimmerState] 实例，将无限动画合并为单一调度管线。
 * 采用 [LinearEasing] 配合 [TileMode.Repeated]，使微光扫掠在跨越周期边界时保持速度与加速度守恒，
 * 消除非线性缓动在接缝处的突兀顿挫感。
 */
@Composable
fun rememberShimmerState(isDark: Boolean): ShimmerState {
    val transition = rememberInfiniteTransition(label = "shimmer_infinite")
    val offset = transition.animateFloat(
        initialValue = 0f,
        targetValue = SHIMMER_PERIOD_PX,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    val brush = remember(isDark) {
        // 暖阳纸感 & 中性炭黑骨架扫光色板：消除旧版冷灰蓝在暖纸白卡片上的突兀偏色
        val colors = if (isDark) {
            listOf(
                Color(0xFF1E1E22),
                Color(0xFF2B2B31),
                Color(0xFF1E1E22)
            )
        } else {
            listOf(
                Color(0xFFECEAE4),
                Color(0xFFF6F5F0),
                Color(0xFFECEAE4)
            )
        }
        Brush.linearGradient(
            colors = colors,
            start = Offset.Zero,
            end = Offset(x = SHIMMER_PERIOD_PX, y = SHIMMER_PERIOD_PX),
            tileMode = TileMode.Repeated
        )
    }

    return remember(offset, brush) {
        ShimmerState(offsetState = offset, brush = brush, periodPx = SHIMMER_PERIOD_PX)
    }
}

