package com.aistudio.snippetstudio.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.CodeFontType

import androidx.compose.ui.text.style.LineHeightStyle

/**
 * 针对旗舰设备（如高分辨率、高刷新率屏幕）量身调优的微排版体系
 * 结合现代几何无衬线字体与精密等宽代码字体，建立清晰的信息阶梯
 */
val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.2.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.2.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.5.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

/**
 * 激光级垂直对齐的基线与行距裁切标准（消除不同字体与字号缩放下的半像素行高差）
 */
val CodeLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None
)

/**
 * 专业级代码与技术徽章等宽字体样式定义
 */
object CodeTypography {
    val codePreview = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp,
        lineHeightStyle = CodeLineHeightStyle,
        letterSpacing = 0.sp
    )

    fun getCodePreviewStyle(fontType: CodeFontType): TextStyle {
        return codePreview.copy(
            fontFamily = fontType.toFontFamily(),
            fontWeight = fontType.toFontWeight(),
            lineHeightStyle = CodeLineHeightStyle
        )
    }

    val lineNumber = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.5.sp,
        lineHeight = 18.sp,
        lineHeightStyle = CodeLineHeightStyle,
        letterSpacing = 0.sp
    )

    val tagMonospace = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.2.sp
    )

    /**
     * 等宽数字排版样式 (Tabular Figures)
     * 启用 OpenType "tnum" 属性，使 0-9 所有数字占居完全相同宽度，消灭时间戳与数值跳变抖动
     */
    val tabularNumbers = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontFeatureSettings = "tnum"
    )
}

/**
 * 扩展函数：为任意 TextStyle 快捷注入等宽数字 (Tabular Figures)
 * 彻底消除时间戳、计数值、进度与行号跳变时的横向抖动
 */
fun TextStyle.withTabularNumbers(): TextStyle = this.copy(
    fontFeatureSettings = if (this.fontFeatureSettings.isNullOrEmpty()) "tnum" else "${this.fontFeatureSettings}, tnum"
)


