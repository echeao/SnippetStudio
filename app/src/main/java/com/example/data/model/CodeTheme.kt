package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class CodeThemeType(val displayName: String) {
    TOKYO_NIGHT("Tokyo Night"),
    GITHUB_DARK("GitHub Dark"),
    NORD("Nord"),
    MONOKAI("Monokai"),
    CLEAN_LIGHT("Clean Light")
}

data class CodeThemeColors(
    val background: Color,
    val gutterBackground: Color,
    val foreground: Color,
    val lineNumbers: Color,
    val keyword: Color,
    val string: Color,
    val function: Color,
    val comment: Color,
    val number: Color,
    val type: Color,
    val variable: Color,
    val punctuation: Color,
    val tag: Color,
    val attribute: Color
)

object CodeThemes {
    val TokyoNight = CodeThemeColors(
        background = Color(0xFF1E2430),
        gutterBackground = Color(0xFF161B24),
        foreground = Color(0xFFE2E8F0),
        lineNumbers = Color(0xFF64748B),
        keyword = Color(0xFF7AA2F7),
        string = Color(0xFF9ECE6A),
        function = Color(0xFF7DCFFF),
        comment = Color(0xFF6272A4),
        number = Color(0xFFFF9E64),
        type = Color(0xFFBB9AF7),
        variable = Color(0xFFE0AF68),
        punctuation = Color(0xFF89DDFF),
        tag = Color(0xFFF472B6),
        attribute = Color(0xFF2AC3DE)
    )

    val GitHubDark = CodeThemeColors(
        background = Color(0xFF0D1117),
        gutterBackground = Color(0xFF161B22),
        foreground = Color(0xFFC9D1D9),
        lineNumbers = Color(0xFF8B949E),
        keyword = Color(0xFFFF7B72),
        string = Color(0xFFA5D6FF),
        function = Color(0xFFD2A8FF),
        comment = Color(0xFF8B949E),
        number = Color(0xFF79C0FF),
        type = Color(0xFFFFA657),
        variable = Color(0xFF7EE787),
        punctuation = Color(0xFFC9D1D9),
        tag = Color(0xFF7EE787),
        attribute = Color(0xFF79C0FF)
    )

    val Nord = CodeThemeColors(
        background = Color(0xFF2E3440),
        gutterBackground = Color(0xFF242933),
        foreground = Color(0xFFECEFF4),
        lineNumbers = Color(0xFF616E88),
        keyword = Color(0xFF81A1C1),
        string = Color(0xFFA3BE8C),
        function = Color(0xFF88C0D0),
        comment = Color(0xFF616E88),
        number = Color(0xFFB48EAD),
        type = Color(0xFF8FBCBB),
        variable = Color(0xFFD8DEE9),
        punctuation = Color(0xFF81A1C1),
        tag = Color(0xFFBF616A),
        attribute = Color(0xFFEBCB8B)
    )

    val Monokai = CodeThemeColors(
        background = Color(0xFF272822),
        gutterBackground = Color(0xFF1E1F1C),
        foreground = Color(0xFFF8F8F2),
        lineNumbers = Color(0xFF90908A),
        keyword = Color(0xFFF92672),
        string = Color(0xFFE6DB74),
        function = Color(0xFFA6E22E),
        comment = Color(0xFF75715E),
        number = Color(0xFFAE81FF),
        type = Color(0xFF66D9EF),
        variable = Color(0xFFFD971F),
        punctuation = Color(0xFFF8F8F2),
        tag = Color(0xFFF92672),
        attribute = Color(0xFFA6E22E)
    )

    val CleanLight = CodeThemeColors(
        background = Color(0xFFF8FAFC),
        gutterBackground = Color(0xFFF1F5F9),
        foreground = Color(0xFF1E293B),
        lineNumbers = Color(0xFF94A3B8),
        keyword = Color(0xFF2563EB),
        string = Color(0xFF16A34A),
        function = Color(0xFF7C3AED),
        comment = Color(0xFF64748B),
        number = Color(0xFFEA580C),
        type = Color(0xFF0D9488),
        variable = Color(0xFF0F172A),
        punctuation = Color(0xFF475569),
        tag = Color(0xFFDC2626),
        attribute = Color(0xFF9333EA)
    )

    fun getTheme(type: CodeThemeType): CodeThemeColors {
        return when (type) {
            CodeThemeType.TOKYO_NIGHT -> TokyoNight
            CodeThemeType.GITHUB_DARK -> GitHubDark
            CodeThemeType.NORD -> Nord
            CodeThemeType.MONOKAI -> Monokai
            CodeThemeType.CLEAN_LIGHT -> CleanLight
        }
    }
}
