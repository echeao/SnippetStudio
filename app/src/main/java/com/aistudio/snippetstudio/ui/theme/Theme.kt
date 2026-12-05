package com.aistudio.snippetstudio.ui.theme

import android.app.Activity
import android.os.Build
import com.aistudio.snippetstudio.data.model.AppColorTheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * 暗色主题配色系统 (Dark Color Scheme)
 * 专门针对 OLED / AMOLED 屏幕（如小米 17 全等深 LTPO 屏幕）调优：
 * 1. 深度暗黑背景：贴合 Pure Black 视觉基调，促使 OLED 自发光像素深度关断，显著降低高刷下的整机功耗。
 * 2. 高对比度主色：使用 BrandCyan 作为高亮强调色，与深黑底色形成 WCAG AAA 级可读对比度。
 * 3. 柔和容器色：避免大面积高饱和度色块刺眼，提升暗光环境下长时间编码阅读的舒适度。
 */
private val DarkColorScheme = darkColorScheme(
    // 核心主色：用于悬浮按钮、选中状态滑块及高优先级引导控件
    primary = BrandCyan,
    // 主色之上的内容着色：深蓝黑色，保障在亮青色背景上的清晰视觉反差
    onPrimary = Color(0xFF00354E),
    // 主色弱化容器色：用于激活状态的选项胶囊或轻量级按钮底色
    primaryContainer = Color(0xFF0E384D),
    // 主色弱化容器之上的文字着色：淡蓝白高亮
    onPrimaryContainer = Color(0xFFCEF1FC),
    // 次级辅助色：采用科技紫，用于次级操作、代码标签或辅助徽章
    secondary = BrandPurple,
    // 次级辅助色内容着色
    onSecondary = Color.White,
    // 次级辅助色弱化容器
    secondaryContainer = Color(0xFF3B2766),
    onSecondaryContainer = Color(0xFFEADBFF),
    // 三级强调色：琥珀金，常用于告警指示、收藏徽标或高亮重点
    tertiary = BrandAmber,
    onTertiary = Color(0xFF452B00),
    // 应用程序根背景：深邃暗夜底色，适配 OLED 屏幕物理特性
    background = DarkBgMain,
    // 根背景上的主要文本着色：高透明度反白字
    onBackground = DarkTextPrimary,
    // 列表项卡片、对话框主表面材质底色
    surface = DarkSurfaceCard,
    // 卡片表面上的主要文本色
    onSurface = DarkTextPrimary,
    // 卡片嵌套内胆、次级抬升表面底色（如代码块展示背景）
    surfaceVariant = DarkSurfaceElevated,
    // 次级抬升表面上的次级文本色
    onSurfaceVariant = DarkTextSecondary,
    // 卡片物理边缘描边色：极细微的半透明线框，提供立体层级而不割裂画面
    outline = DarkBorderSubtle,
    // 错误与危险操作强调色：玫瑰红
    error = BrandRose
)

/**
 * 亮色主题配色系统 (Light Color Scheme)
 * 专为明亮环境与户外强光场景设计：
 * 1. 视网膜护眼底色：采用低刺激的高级灰白底色，避免刺眼眩光。
 * 2. 商务科技蓝：使用稳定且可读性强的 BrandBlue 作为主色调。
 */
private val LightColorScheme = lightColorScheme(
    // 亮色核心主色：商务科技蓝
    primary = BrandBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF475569),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE2E8F0),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = BrandAmber,
    onTertiary = Color.White,
    background = LightBgMain,
    onBackground = LightTextPrimary,
    surface = Color(0xFFFFFFFF),
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = LightTextSecondary,
    outline = LightCardBorder,
    error = BrandRose
)

// ─────────────────────────────────────────────────────────
// HyperOS 4 暖阳纸感方案 (HyperWarm Light & Dark)
// 浅色为温润暖纸白 + 琥珀金；暗色严格锁定 OLED 纯黑 + 中性炭黑卡
// ─────────────────────────────────────────────────────────
private val HyperWarmDarkScheme = darkColorScheme(
    primary = Color(0xFFFFB536),
    onPrimary = Color(0xFF2B1900),
    primaryContainer = Color(0xFF3A280A),
    onPrimaryContainer = Color(0xFFFFE4B5),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF18181B),
    secondaryContainer = Color(0xFF27272A),
    onSecondaryContainer = Color(0xFFF4F4F5),
    tertiary = BrandAmber,
    onTertiary = Color(0xFF452B00),
    background = PureOledBlack,
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF18181A),
    onSurface = Color(0xFFF4F4F5),
    surfaceVariant = Color(0xFF222225),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0x18FFFFFF),
    error = BrandRose
)

private val HyperWarmLightScheme = lightColorScheme(
    primary = Color(0xFFEA9612),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF78350F),
    secondary = Color(0xFF787774),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEFEEE9),
    onSecondaryContainer = Color(0xFF1C1C1E),
    tertiary = Color(0xFFF5A623),
    onTertiary = Color.White,
    background = Color(0xFFF7F6F2),
    onBackground = Color(0xFF1C1C1E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFEFEEE9),
    onSurfaceVariant = Color(0xFF6E6D6A),
    outline = Color(0x1F1C1C1E),
    error = BrandRose
)

// ─────────────────────────────────────────────────────────
// 珊瑚橙焰 深色方案 (Coral Flame Dark)
// 背景强制锁定 PureOledBlack，确保 OLED 像素完全关断节能
// ─────────────────────────────────────────────────────────
private val CoralFlameDarkScheme = darkColorScheme(
    primary = CoralPrimary,
    onPrimary = Color(0xFF4A1500),
    primaryContainer = CoralContainer,
    onPrimaryContainer = CoralOnContainer,
    secondary = CoralSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF7F1D1D),
    onSecondaryContainer = Color(0xFFFFDAD6),
    tertiary = BrandAmber,
    onTertiary = Color(0xFF452B00),
    background = PureOledBlack,         // 🔴 OLED 纯黑强制锁定
    onBackground = DarkTextPrimary,
    surface = Color(0xFF1A0B06),
    onSurface = DarkTextPrimary,
    surfaceVariant = Color(0xFF261410),
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderSubtle,
    error = BrandRose
)

// 珊瑚橙焰 浅色方案
private val CoralFlameLightScheme = lightColorScheme(
    primary = CoralPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFDBC2),
    onPrimaryContainer = Color(0xFF4A1500),
    secondary = CoralSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD6),
    onSecondaryContainer = Color(0xFF7F1D1D),
    tertiary = BrandAmber,
    onTertiary = Color.White,
    background = LightBgMain,
    onBackground = LightTextPrimary,
    surface = Color(0xFFFFFFFF),
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFF5F0ED),
    onSurfaceVariant = LightTextSecondary,
    outline = LightCardBorder,
    error = BrandRose
)

// ─────────────────────────────────────────────────────────
// 翡翠极简 深色方案 (Emerald Zen Dark)
// ─────────────────────────────────────────────────────────
private val EmeraldZenDarkScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color(0xFF003824),
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = EmeraldSecondary,
    onSecondary = Color(0xFF003544),
    secondaryContainer = Color(0xFF004D5E),
    onSecondaryContainer = Color(0xFFBDE9F5),
    tertiary = BrandAmber,
    onTertiary = Color(0xFF452B00),
    background = PureOledBlack,         // 🔴 OLED 纯黑强制锁定
    onBackground = DarkTextPrimary,
    surface = Color(0xFF071410),
    onSurface = DarkTextPrimary,
    surfaceVariant = Color(0xFF101F1A),
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderSubtle,
    error = BrandRose
)

// 翡翠极简 浅色方案
private val EmeraldZenLightScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFA7F3D0),
    onPrimaryContainer = Color(0xFF003824),
    secondary = EmeraldSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCBF3FA),
    onSecondaryContainer = Color(0xFF003544),
    tertiary = BrandAmber,
    onTertiary = Color.White,
    background = LightBgMain,
    onBackground = LightTextPrimary,
    surface = Color(0xFFFFFFFF),
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFEEF9F4),
    onSurfaceVariant = LightTextSecondary,
    outline = LightCardBorder,
    error = BrandRose
)

// ─────────────────────────────────────────────────────────
// 商务蓝钻 深色方案 (Business Blue Dark)
// ─────────────────────────────────────────────────────────
private val BusinessBlueDarkScheme = darkColorScheme(
    primary = BusinessPrimary,
    onPrimary = Color(0xFF001A4A),
    primaryContainer = BusinessContainer,
    onPrimaryContainer = BusinessOnContainer,
    secondary = BusinessSecondary,
    onSecondary = Color(0xFF1E1465),
    secondaryContainer = Color(0xFF2D227A),
    onSecondaryContainer = Color(0xFFE0DEFF),
    tertiary = BrandAmber,
    onTertiary = Color(0xFF452B00),
    background = PureOledBlack,         // 🔴 OLED 纯黑强制锁定
    onBackground = DarkTextPrimary,
    surface = Color(0xFF07090F),
    onSurface = DarkTextPrimary,
    surfaceVariant = Color(0xFF0F1428),
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderSubtle,
    error = BrandRose
)

// 商务蓝钻 浅色方案
private val BusinessBlueLightScheme = lightColorScheme(
    primary = BusinessPrimary,
    onPrimary = Color.White,
    primaryContainer = BusinessOnContainer,
    onPrimaryContainer = BusinessContainer,
    secondary = BusinessSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0DEFF),
    onSecondaryContainer = Color(0xFF1E1465),
    tertiary = BrandAmber,
    onTertiary = Color.White,
    background = LightBgMain,
    onBackground = LightTextPrimary,
    surface = Color(0xFFFFFFFF),
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFF0F4FF),
    onSurfaceVariant = LightTextSecondary,
    outline = LightCardBorder,
    error = BrandRose
)

// ─────────────────────────────────────────────────────────
// 樱花粉紫 深色方案 (Sakura Pink Dark)
// ─────────────────────────────────────────────────────────
private val SakuraPinkDarkScheme = darkColorScheme(
    primary = SakuraPrimary,
    onPrimary = Color(0xFF5A0028),
    primaryContainer = SakuraContainer,
    onPrimaryContainer = SakuraOnContainer,
    secondary = SakuraSecondary,
    onSecondary = Color(0xFF3B0764),
    secondaryContainer = Color(0xFF5B21B6),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = BrandAmber,
    onTertiary = Color(0xFF452B00),
    background = PureOledBlack,         // 🔴 OLED 纯黑强制锁定
    onBackground = DarkTextPrimary,
    surface = Color(0xFF130810),
    onSurface = DarkTextPrimary,
    surfaceVariant = Color(0xFF1E0E1C),
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkBorderSubtle,
    error = BrandRose
)

// 樱花粉紫 浅色方案
private val SakuraPinkLightScheme = lightColorScheme(
    primary = SakuraPrimary,
    onPrimary = Color.White,
    primaryContainer = SakuraOnContainer,
    onPrimaryContainer = SakuraContainer,
    secondary = SakuraSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3E8FF),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = BrandAmber,
    onTertiary = Color.White,
    background = LightBgMain,
    onBackground = LightTextPrimary,
    surface = Color(0xFFFFFFFF),
    onSurface = LightTextPrimary,
    surfaceVariant = Color(0xFFFDF2F8),
    onSurfaceVariant = LightTextSecondary,
    outline = LightCardBorder,
    error = BrandRose
)

/**
 * 应用程序全局设计主题入口 (MyApplicationTheme)
 * 整合 Material 3 规范与 SnippetStudio 专属视觉调优：
 * - 集中注入自定义字体排版 Typography
 * - 动态接管 Android 系统状态栏与导航栏的前景色反差
 * - 提供可选的 Android 12+ Material You 动态壁纸取色适配
 * - 支持 5 大品牌配色主题自由切换与 OLED 像素纯黑关断
 *
 * @param darkTheme 是否启用暗黑模式，默认根据系统当前全局外观自动侦测
 * @param dynamicColor 是否启用 Android 12+ (API 31) Material You 动态色彩壁纸提取，默认设为 false 以维系定制科技感设计调性
 * @param colorTheme 全局品牌配色方案枚举，默认采用霓虹极客 (NEON_GEEK)
 * @param content 挂载在当前主题上下文下的 Compose UI 组件树
 */
@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    colorTheme: AppColorTheme = AppColorTheme.HYPER_WARM,
    content: @Composable () -> Unit,
) {
    // 步骤一：根据系统版本与配置裁决当前激活的 ColorScheme
    val colorScheme = when {
        // 分支 A：用户主动开启动态颜色且系统版本在 Android 12 (API 31) 及以上
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            // 提取基于壁纸的动态配色
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        // 分支 B：根据用户选择的品牌主题与深浅模式匹配 ColorScheme
        darkTheme -> when (colorTheme) {
            AppColorTheme.HYPER_WARM -> HyperWarmDarkScheme
            AppColorTheme.NEON_GEEK -> DarkColorScheme
            AppColorTheme.CORAL_FLAME -> CoralFlameDarkScheme
            AppColorTheme.EMERALD_ZEN -> EmeraldZenDarkScheme
            AppColorTheme.BUSINESS_BLUE -> BusinessBlueDarkScheme
            AppColorTheme.SAKURA_PINK -> SakuraPinkDarkScheme
        }
        // 分支 C：浅色模式
        else -> when (colorTheme) {
            AppColorTheme.HYPER_WARM -> HyperWarmLightScheme
            AppColorTheme.NEON_GEEK -> LightColorScheme
            AppColorTheme.CORAL_FLAME -> CoralFlameLightScheme
            AppColorTheme.EMERALD_ZEN -> EmeraldZenLightScheme
            AppColorTheme.BUSINESS_BLUE -> BusinessBlueLightScheme
            AppColorTheme.SAKURA_PINK -> SakuraPinkLightScheme
        }
    }

    // 步骤二：利用 SideEffect 在界面重绘时同步配置沉浸式系统栏外观
    val view = LocalView.current
    // 在 Android Studio 布局预览器 (EditMode) 中不执行真实 Window 操作，防止预览崩溃
    if (!view.isInEditMode) {
        SideEffect {
            // 获取承载当前 Compose 视图的宿主 Activity Window 引用
            val window = (view.context as? Activity)?.window
            if (window != null) {
                // 使用 AndroidX WindowCompat 统一控制器兼容控制状态栏和导航栏图标颜色
                val insetsController = WindowCompat.getInsetsController(window, view)
                // 当处于暗黑模式时，将系统栏文字图标反转为白色浅色（isAppearanceLight = false）；浅色模式反之为深色
                insetsController.isAppearanceLightStatusBars = !darkTheme
                insetsController.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    // 步骤三：将配置完毕的配色方案与字体排版通过 MaterialTheme 注入整个组件子树 CompositionLocal
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
