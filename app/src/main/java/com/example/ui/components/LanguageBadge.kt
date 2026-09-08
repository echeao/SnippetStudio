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
        val textColor: Color = Color.White
    ) : LanguageVisualSpec()

    companion object {
        /**
         * 根据语言分类名称解析其视觉规格
         */
        fun resolve(category: String): LanguageVisualSpec {
            return when (category.trim().lowercase()) {
                "kotlin", "kt" -> GlyphText(
                    primaryColor = Color(0xFF8B5CF6),
                    secondaryColor = Color(0xFFEC4899),
                    glyph = "KT"
                )
                "javascript", "js" -> GlyphText(
                    primaryColor = Color(0xFFF59E0B),
                    secondaryColor = Color(0xFFD97706),
                    glyph = "JS",
                    textColor = Color(0xFF1E293B)
                )
                "typescript", "ts" -> GlyphText(
                    primaryColor = Color(0xFF3B82F6),
                    secondaryColor = Color(0xFF1D4ED8),
                    glyph = "TS"
                )
                "go", "golang" -> GlyphText(
                    primaryColor = Color(0xFF06B6D4),
                    secondaryColor = Color(0xFF0284C7),
                    glyph = "GO"
                )
                "python", "py" -> GlyphText(
                    primaryColor = Color(0xFF10B981),
                    secondaryColor = Color(0xFF047857),
                    glyph = "PY"
                )
                "java" -> VectorIcon(
                    primaryColor = Color(0xFFEA580C),
                    secondaryColor = Color(0xFFC2410C),
                    icon = Icons.Default.Coffee
                )
                "sql" -> VectorIcon(
                    primaryColor = Color(0xFF0284C7),
                    secondaryColor = Color(0xFF0369A1),
                    icon = Icons.Default.Storage
                )
                "json" -> VectorIcon(
                    primaryColor = Color(0xFFEAB308),
                    secondaryColor = Color(0xFFCA8A04),
                    icon = Icons.Default.DataObject
                )
                "css" -> VectorIcon(
                    primaryColor = Color(0xFFEC4899),
                    secondaryColor = Color(0xFFBE185D),
                    icon = Icons.Default.Palette
                )
                "shell", "sh", "bash", "zsh" -> VectorIcon(
                    primaryColor = Color(0xFF10B981),
                    secondaryColor = Color(0xFF059669),
                    icon = Icons.Default.Terminal
                )
                "rust", "rs" -> VectorIcon(
                    primaryColor = Color(0xFFF97316),
                    secondaryColor = Color(0xFFC2410C),
                    icon = Icons.Default.Build
                )
                "markdown", "md" -> VectorIcon(
                    primaryColor = Color(0xFF8B5CF6),
                    secondaryColor = Color(0xFF6D28D9),
                    icon = Icons.AutoMirrored.Filled.Article
                )
                "prompt", "ai" -> VectorIcon(
                    primaryColor = Color(0xFF059669),
                    secondaryColor = Color(0xFF047857),
                    icon = Icons.Default.AutoAwesome
                )
                "html", "xml" -> VectorIcon(
                    primaryColor = Color(0xFF2563EB),
                    secondaryColor = Color(0xFF1E40AF),
                    icon = Icons.Default.Html
                )
                else -> VectorIcon(
                    primaryColor = Color(0xFF38BDF8),
                    secondaryColor = Color(0xFF0284C7),
                    icon = Icons.Default.Code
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
        is LanguageVisualSpec.GlyphText -> Icons.Default.Code
    }
}

/**
 * 语言果冻微晶立体徽章组件 (LanguageBadge)
 * 适配 120Hz LTPO 渲染铁律，采用自适应双模渲染（语义矢量图标与微晶品牌字形），
 * 支持 0.75dp 迎光微晶高光切边与广色域渐变底板。
 */
@Composable
fun LanguageBadge(
    category: String,
    modifier: Modifier = Modifier,
    size: Dp = 36.dp,
    cornerRadius: Dp = (size.value * 0.305f).dp
) {
    val spec = remember(category) { LanguageVisualSpec.resolve(category) }

    // 🌟 120Hz 零 GC 性能守则：记忆并复用底板渐变与反光描边
    val badgeBrush = remember(spec) {
        Brush.verticalGradient(
            colors = listOf(
                spec.primaryColor.copy(alpha = 0.92f),
                spec.secondaryColor
            )
        )
    }

    val specularBorderBrush = remember(spec) {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.65f),
                spec.primaryColor.copy(alpha = 0.25f),
                Color.Transparent
            )
        )
    }

    val iconSize = (size.value * 0.50f).dp
    val fontSize = (size.value * 0.36f).sp
    val badgeShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    // 🌟 与图三模板卡片 (ShortcutCard) 高奢质感对齐：同色系弥散柔光场，随尺寸等比微缩
    val shadowElevation = remember(size) { (size.value * 0.12f).coerceIn(3f, 6f).dp }

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = shadowElevation,
                shape = badgeShape,
                ambientColor = spec.primaryColor.copy(alpha = 0.28f),
                spotColor = spec.primaryColor.copy(alpha = 0.42f)
            )
            .clip(badgeShape)
            .background(badgeBrush)
            .border(
                width = 0.8.dp,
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
                    tint = Color.White,
                    modifier = Modifier.size(iconSize)
                )
            }
            is LanguageVisualSpec.GlyphText -> {
                Text(
                    text = spec.glyph,
                    color = spec.textColor,
                    fontSize = fontSize,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = (-0.5).sp
                )
            }
        }
    }
}
