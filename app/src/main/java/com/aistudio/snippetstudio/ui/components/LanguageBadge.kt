package com.aistudio.snippetstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable

/**
 * 编程语言视觉规格数据结构 (LanguageVisualSpec)
 *
 * 规范化定义每种语言的标准品牌主色、次色渐变以及官方标准矢量图标，
 * 彻底告别旧有字符缩写（GlyphText）与粗制滥造的简陋感。
 */
data class LanguageVisualSpec(
    val primaryColor: Color,
    val secondaryColor: Color,
    val icon: ImageVector
) {
    companion object {
        /**
         * 根据语言分类名称解析其对应的官方精细矢量规格
         *
         * @param category 语言标识（如 kotlin, python, js, markdown 等）
         * @return 对应的语言视觉规格实体
         */
        fun resolve(category: String): LanguageVisualSpec {
            return when (category.trim().lowercase()) {
                "html", "xml", "web", "html/web" -> LanguageVisualSpec(
                    primaryColor = Color(0xFFE44D26), // 官方 HTML5 标志暖橙红
                    secondaryColor = Color(0xFFF16529),
                    icon = AppIcons.Language.Html
                )
                "markdown", "md", "article" -> LanguageVisualSpec(
                    primaryColor = Color(0xFF8B5CF6), // 经典 Markdown 极客紫罗兰
                    secondaryColor = Color(0xFF6D28D9),
                    icon = AppIcons.Language.Markdown
                )
                "css", "style" -> LanguageVisualSpec(
                    primaryColor = Color(0xFF264DE4), // 官方 CSS3 标志深海湛蓝
                    secondaryColor = Color(0xFF1572B6),
                    icon = AppIcons.Language.Css
                )
                "json", "data" -> LanguageVisualSpec(
                    primaryColor = Color(0xFFEAB308), // JSON 经典明暖金黄
                    secondaryColor = Color(0xFFCA8A04),
                    icon = AppIcons.Language.Json
                )
                "shell", "sh", "bash", "zsh", "terminal" -> LanguageVisualSpec(
                    primaryColor = Color(0xFF10B981), // 极客终端翠绿
                    secondaryColor = Color(0xFF059669),
                    icon = AppIcons.Language.Shell
                )
                "javascript", "js" -> LanguageVisualSpec(
                    primaryColor = Color(0xFFF59E0B), // 官方 JS 经典暖黄
                    secondaryColor = Color(0xFFD97706),
                    icon = AppIcons.Language.JavaScript
                )
                "typescript", "ts" -> LanguageVisualSpec(
                    primaryColor = Color(0xFF3178C6), // 官方 TS 微软湛蓝
                    secondaryColor = Color(0xFF1D4ED8),
                    icon = AppIcons.Language.TypeScript
                )
                "kotlin", "kt" -> LanguageVisualSpec(
                    primaryColor = Color(0xFF7F52FF), // 官方 JetBrains Kotlin 紫
                    secondaryColor = Color(0xFFC711E1),
                    icon = AppIcons.Language.Kotlin
                )
                "python", "py" -> LanguageVisualSpec(
                    primaryColor = Color(0xFF38BDF8), // 官方 Python 科技青天蓝
                    secondaryColor = Color(0xFF0284C7),
                    icon = AppIcons.Language.Python
                )
                "java" -> LanguageVisualSpec(
                    primaryColor = Color(0xFFEA580C), // 经典 Java 暖咖焦糖橙
                    secondaryColor = Color(0xFFC2410C),
                    icon = AppIcons.Language.Java
                )
                "rust", "rs" -> LanguageVisualSpec(
                    primaryColor = Color(0xFFF97316), // 官方 Rust 炽热锈红橙
                    secondaryColor = Color(0xFFC2410C),
                    icon = AppIcons.Language.Rust
                )
                "go", "golang" -> LanguageVisualSpec(
                    primaryColor = Color(0xFF00ADD8), // 官方 Go 青空蔚蓝
                    secondaryColor = Color(0xFF0284C7),
                    icon = AppIcons.Language.Go
                )
                "sql", "database", "db", "storage" -> LanguageVisualSpec(
                    primaryColor = Color(0xFF0284C7), // 数据库深沉岩石蓝
                    secondaryColor = Color(0xFF0369A1),
                    icon = AppIcons.Language.Sql
                )
                "prompt", "ai" -> LanguageVisualSpec(
                    primaryColor = Color(0xFF059669), // AI 灵感翡翠魔法绿
                    secondaryColor = Color(0xFF047857),
                    icon = AppIcons.Language.Prompt
                )
                else -> LanguageVisualSpec(
                    primaryColor = Color(0xFF64748B), // 未知/通用代码文件板岩灰蓝
                    secondaryColor = Color(0xFF475569),
                    icon = AppIcons.Language.Unknown
                )
            }
        }
    }
}

/**
 * 提取兼容的单色值（供文字小标签、外框描边等场景复用）
 */
fun getLanguageColor(category: String): Color {
    return LanguageVisualSpec.resolve(category).primaryColor
}

/**
 * 获取对应语言官方标准 ImageVector 矢量图标
 */
fun getLanguageIcon(category: String): ImageVector {
    return LanguageVisualSpec.resolve(category).icon
}

/**
 * 编程语言果冻微晶立体徽章组件 (LanguageBadge)
 *
 * 【架构设计与现代 Android 教学定位】
 * 借鉴 Raycast 与 Linear 的顶级设计美学，彻底重构传统开发工具中简陋的代码分类图标：
 * 1. **官方标准矢量规范字典 ([LanguageVisualSpec])**：
 *    - 维护各主流语言（Kotlin、Python、TypeScript、Rust、Go、SQL、Markdown 等）的官方精确色板与矢量图标，
 *      告别单调字符缩写与死白剪影；
 * 2. **自适应极淡微晶透光雾面 (Frosted Glass Surface)**：
 *    - 浅色模式采用 13%~6% 极低透明度微晶渐变底座，绝不造成视觉噪点；
 *    - 暗夜模式采用 22%~12% 深邃渐变，配合 45° 迎光微晶切边高光；
 * 3. **连续圆角几何比例算法**：
 *    - 默认采用 `size * 0.305f` 黄金比例计算圆角半宽，呈现类苹果 Squircle（超椭圆）温润视觉。
 *
 * @param category 代码片段的语言分类字符串
 * @param modifier 外部布局修饰符
 * @param size 徽章正方形边长大小（默认 36dp）
 * @param cornerRadius 徽章圆角半径（默认基于黄金比例动态求值）
 * @param customColor 外部覆盖自定义色彩（可为 null）
 * @param onClick 可选的点击事件监听（传入即自动挂载微弹性按压动效）
 * @param hapticStyle 点击触发的震动风格
 */
@Composable
fun LanguageBadge(
    category: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    cornerRadius: Dp = (size.value * 0.305f).dp,
    customColor: Color? = null,
    onClick: (() -> Unit)? = null,
    hapticStyle: HapticStyle = HapticStyle.TICK
) {
    val baseSpec = remember(category) { LanguageVisualSpec.resolve(category) }
    val spec = remember(baseSpec, customColor) {
        if (customColor != null) {
            baseSpec.copy(
                primaryColor = customColor,
                secondaryColor = customColor
            )
        } else {
            baseSpec
        }
    }
    val isDark = MaterialTheme.colorScheme.surface.let {
        it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
    }

    // 🌟 方案 1 (Xiaomi 17 高透微晶雾面)：
    // 浅色模式下采用 13%~6% 极淡主题色微晶半透渐变底座，告别 100% 浓烈塑料色块感；
    // 暗夜模式下保持 22%~12% 深邃透明度，实现浑然天成的通透呼吸感。
    val badgeBrush = remember(spec, isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    spec.primaryColor.copy(alpha = 0.22f),
                    spec.secondaryColor.copy(alpha = 0.12f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    spec.primaryColor.copy(alpha = 0.13f),
                    spec.secondaryColor.copy(alpha = 0.06f)
                )
            )
        }
    }

    // 45° 迎光微晶高光切边描边画刷
    val specularBorderBrush = remember(spec, isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.40f),
                    spec.primaryColor.copy(alpha = 0.32f),
                    Color(0x08FFFFFF)
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.92f),
                    spec.primaryColor.copy(alpha = 0.28f),
                    spec.primaryColor.copy(alpha = 0.12f)
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    val iconSize = (size.value * 0.52f).dp
    val badgeShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    // 柔和弥散光晕微晕场，轻柔自然
    val shadowElevation = remember(size) { ((size.value * 0.08f).coerceIn(1.5f, 4.0f)).dp }

    // 徽章微晶渲染实体
    val badgeBoxContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .size(size)
                .shadow(
                    elevation = shadowElevation,
                    shape = badgeShape,
                    ambientColor = spec.primaryColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                    spotColor = spec.primaryColor.copy(alpha = if (isDark) 0.26f else 0.15f)
                )
                .clip(badgeShape)
                .background(badgeBrush)
                .border(
                    width = 0.75.dp,
                    brush = specularBorderBrush,
                    shape = badgeShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = spec.icon,
                contentDescription = category,
                tint = spec.primaryColor,
                modifier = Modifier.size(iconSize)
            )
        }
    }

    // 若具备点击交互，外层注入 44dp 触控安全热区并挂载 Q 弹微压动效；展示态保持绝对零负载静态以保证 LTPO 1Hz 降频
    if (onClick != null) {
        Box(
            modifier = modifier
                .sizeIn(minWidth = 44.dp, minHeight = 44.dp)
                .bouncyClickable(
                    hapticStyle = hapticStyle,
                    scaleDown = 0.94f,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            badgeBoxContent()
        }
    } else {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            badgeBoxContent()
        }
    }
}
