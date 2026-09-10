package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Html
import androidx.compose.material.icons.filled.Javascript
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import com.example.ui.components.icon.AppIcons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 编程语言视觉规格说明 (LanguageVisualSpec)
 * 定义每种语言的主题色、渐变画刷、语义图标或专用等宽品牌缩写字符，
 * 彻底消除全量回退单一默认 Code 图标的简陋感。
 */
sealed class LanguageVisualSpec {
    abstract val primaryColor: Color
    abstract val secondaryColor: Color

    data class VectorIcon(
        override val primaryColor: Color,
        override val secondaryColor: Color,
        val icon: ImageVector
    ) : LanguageVisualSpec()

    data class GlyphText(
        override val primaryColor: Color,
        override val secondaryColor: Color,
        val glyph: String,
        val textColor: Color? = null
    ) : LanguageVisualSpec()

    companion object {
        /**
         * 根据语言分类名称解析其视觉规格（方案 1：Raycast / Linear 极简代码符号体系）
         */
        fun resolve(category: String): LanguageVisualSpec {
            return when (category.trim().lowercase()) {
                "html", "xml", "web", "html/web" -> GlyphText(
                    primaryColor = Color(0xFF2563EB),
                    secondaryColor = Color(0xFF1D4ED8),
                    glyph = "</>"
                )
                "markdown", "md", "article" -> GlyphText(
                    primaryColor = Color(0xFF8B5CF6),
                    secondaryColor = Color(0xFF6D28D9),
                    glyph = "M↓"
                )
                "css", "style" -> GlyphText(
                    primaryColor = Color(0xFFEC4899),
                    secondaryColor = Color(0xFFBE185D),
                    glyph = "{ }"
                )
                "json", "data" -> GlyphText(
                    primaryColor = Color(0xFFEAB308),
                    secondaryColor = Color(0xFFCA8A04),
                    glyph = "{:}"
                )
                "shell", "sh", "bash", "zsh", "terminal" -> GlyphText(
                    primaryColor = Color(0xFF10B981),
                    secondaryColor = Color(0xFF059669),
                    glyph = "\$_"
                )
                "javascript", "js" -> GlyphText(
                    primaryColor = Color(0xFFF59E0B),
                    secondaryColor = Color(0xFFD97706),
                    glyph = "JS"
                )
                "typescript", "ts" -> GlyphText(
                    primaryColor = Color(0xFF3B82F6),
                    secondaryColor = Color(0xFF1D4ED8),
                    glyph = "TS"
                )
                "kotlin", "kt" -> GlyphText(
                    primaryColor = Color(0xFF8B5CF6),
                    secondaryColor = Color(0xFFEC4899),
                    glyph = "KT"
                )
                "python", "py" -> GlyphText(
                    primaryColor = Color(0xFF10B981),
                    secondaryColor = Color(0xFF047857),
                    glyph = ">>>"
                )
                "java" -> VectorIcon(
                    primaryColor = Color(0xFFEA580C),
                    secondaryColor = Color(0xFFC2410C),
                    icon = Icons.Default.Coffee
                )
                "rust", "rs" -> GlyphText(
                    primaryColor = Color(0xFFF97316),
                    secondaryColor = Color(0xFFC2410C),
                    glyph = "rs!"
                )
                "go", "golang" -> GlyphText(
                    primaryColor = Color(0xFF06B6D4),
                    secondaryColor = Color(0xFF0284C7),
                    glyph = "GO"
                )
                "sql", "database", "db", "storage" -> GlyphText(
                    primaryColor = Color(0xFF0284C7),
                    secondaryColor = Color(0xFF0369A1),
                    glyph = "SQL"
                )
                "prompt", "ai" -> VectorIcon(
                    primaryColor = Color(0xFF059669),
                    secondaryColor = Color(0xFF047857),
                    icon = Icons.Default.AutoAwesome
                )
                else -> GlyphText(
                    primaryColor = Color(0xFF38BDF8),
                    secondaryColor = Color(0xFF0284C7),
                    glyph = "</>"
                )
            }
        }
    }
}

/**
 * 提取兼容的单色值（供文字小标签、外框描边等复用）
 */
fun getLanguageColor(category: String): Color {
    return LanguageVisualSpec.resolve(category).primaryColor
}

/**
 * 兼容旧有 ImageVector 调用
 */
fun getLanguageIcon(category: String): ImageVector {
    return when (val spec = LanguageVisualSpec.resolve(category)) {
        is LanguageVisualSpec.VectorIcon -> spec.icon
        is LanguageVisualSpec.GlyphText -> AppIcons.Editor.Code.outlined
    }
}

/**
 * 语言果冻微晶立体徽章组件 (LanguageBadge) - Raycast / Linear 现代轻质感版
 * 适配 120Hz LTPO 渲染铁律，采用自适应极淡微晶透光雾面与原生代码符号体系，
 * 彻底消除浓厚油漆块与死白剪影。
 */
@Composable
fun LanguageBadge(
    category: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    cornerRadius: Dp = (size.value * 0.305f).dp,
    customColor: Color? = null
) {
    val baseSpec = remember(category) { LanguageVisualSpec.resolve(category) }
    val spec = remember(baseSpec, customColor) {
        if (customColor != null) {
            when (baseSpec) {
                is LanguageVisualSpec.VectorIcon -> baseSpec.copy(
                    primaryColor = customColor,
                    secondaryColor = customColor
                )
                is LanguageVisualSpec.GlyphText -> baseSpec.copy(
                    primaryColor = customColor,
                    secondaryColor = customColor,
                    textColor = customColor
                )
            }
        } else {
            baseSpec
        }
    }
    val isDark = MaterialTheme.colorScheme.surface.let {
        it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
    }

    // 🌟 方案 1 (Raycast/Linear 高透微晶雾面)：
    // 浅色模式下采用 14%~7% 极淡主题色微晶半透渐变底座，告别 100% 浓烈塑料色块感；
    // 暗夜模式下保持 24%~14% 深邃透明度，实现浑然天成的呼吸感。
    val badgeBrush = remember(spec, isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    spec.primaryColor.copy(alpha = 0.24f),
                    spec.secondaryColor.copy(alpha = 0.14f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    spec.primaryColor.copy(alpha = 0.14f),
                    spec.secondaryColor.copy(alpha = 0.07f)
                )
            )
        }
    }

    val specularBorderBrush = remember(spec, isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.32f),
                    spec.primaryColor.copy(alpha = 0.38f),
                    Color(0x10FFFFFF)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.90f),
                    spec.primaryColor.copy(alpha = 0.30f),
                    spec.primaryColor.copy(alpha = 0.15f)
                )
            )
        }
    }

    val iconSize = (size.value * 0.50f).dp
    val badgeShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    // 🌟 柔和弥散光晕微晕场，轻柔自然
    val shadowElevation = remember(size) { ((size.value * 0.10f).coerceIn(2f, 4.5f)).dp }

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = shadowElevation,
                shape = badgeShape,
                ambientColor = spec.primaryColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                spotColor = spec.primaryColor.copy(alpha = if (isDark) 0.30f else 0.18f)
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
        when (spec) {
            is LanguageVisualSpec.VectorIcon -> {
                Icon(
                    imageVector = spec.icon,
                    contentDescription = category,
                    tint = spec.primaryColor,
                    modifier = Modifier.size(iconSize)
                )
            }
            is LanguageVisualSpec.GlyphText -> {
                val glyphLen = spec.glyph.length
                val dynamicFontSize = when {
                    glyphLen >= 3 -> (size.value * 0.30f).sp
                    glyphLen == 2 -> (size.value * 0.35f).sp
                    else -> (size.value * 0.38f).sp
                }
                Text(
                    text = spec.glyph,
                    color = spec.textColor ?: spec.primaryColor,
                    fontSize = dynamicFontSize,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = (-0.5).sp
                )
            }
        }
    }
}
