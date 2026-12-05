package com.aistudio.snippetstudio.data.model

import androidx.compose.ui.graphics.Color

/**
 * =========================================================================================
 * 架构分层：数据模型层 (Data Model Layer)
 * 模块定位：主题套装联动包数据结构 (Theme Bundle)
 *
 * 【设计理念】：
 * 主题套装将品牌配色、环境氛围、代码高亮三个维度的最佳搭配封装为一个整体，
 * 用户一键选择即可获得经过精心设计的整体视觉体验，无需逐项手动调整。
 *
 * @property id 套装唯一标识（用于持久化）
 * @property displayName 套装展示名称
 * @property description 套装风格描述
 * @property colorTheme 品牌配色方案
 * @property atmosphereTheme 环境流光氛围
 * @property codeTheme 代码语法高亮主题
 * @property previewPrimary 套装主色预览
 * @property previewSecondary 套装辅色预览
 * @property tags 标签描述（如「深夜」「清新」「商务」）
 * =========================================================================================
 */
data class ThemeBundle(
    val id: String,
    val displayName: String,
    val description: String,
    val colorTheme: AppColorTheme,
    val atmosphereTheme: AtmosphereTheme,
    val codeTheme: CodeThemeType,
    val previewPrimary: Color,
    val previewSecondary: Color,
    val tags: List<String> = emptyList()
) {
    companion object {
        /**
         * 官方精选主题套装预设列表
         * 每个套装均经过深浅模式双态验证与 OLED 节能原则校验
         */
        val PRESETS: List<ThemeBundle> = listOf(
            ThemeBundle(
                id = "neon_night",
                displayName = "霓虹深夜",
                description = "电光青科技感，Tokyo Night 深色代码，赛博氛围",
                colorTheme = AppColorTheme.NEON_GEEK,
                atmosphereTheme = AtmosphereTheme.CYBER,
                codeTheme = CodeThemeType.TOKYO_NIGHT,
                previewPrimary = Color(0xFF06B6D4),
                previewSecondary = Color(0xFF3B82F6),
                tags = listOf("深夜", "极客", "科技")
            ),
            ThemeBundle(
                id = "morning_coral",
                displayName = "晨曦橙光",
                description = "珊瑚暖橙，Clean Light 代码，落日暖氛",
                colorTheme = AppColorTheme.CORAL_FLAME,
                atmosphereTheme = AtmosphereTheme.SUNSET,
                codeTheme = CodeThemeType.CLEAN_LIGHT,
                previewPrimary = Color(0xFFF97316),
                previewSecondary = Color(0xFFF43F5E),
                tags = listOf("活力", "晨曦", "温暖")
            ),
            ThemeBundle(
                id = "forest_zen",
                displayName = "林泉极简",
                description = "翡翠清新，Monokai 代码，林泉碧翠氛围",
                colorTheme = AppColorTheme.EMERALD_ZEN,
                atmosphereTheme = AtmosphereTheme.FOREST,
                codeTheme = CodeThemeType.MONOKAI,
                previewPrimary = Color(0xFF10B981),
                previewSecondary = Color(0xFF06B6D4),
                tags = listOf("清新", "自然", "极简")
            ),
            ThemeBundle(
                id = "pure_geek",
                displayName = "纯粹极客",
                description = "纯黑背景，商务蓝，绝对省电零光晕",
                colorTheme = AppColorTheme.BUSINESS_BLUE,
                atmosphereTheme = AtmosphereTheme.PURE_BLACK,
                codeTheme = CodeThemeType.TOKYO_NIGHT,
                previewPrimary = Color(0xFF2563EB),
                previewSecondary = Color(0xFF4F46E5),
                tags = listOf("省电", "专注", "极简")
            ),
            ThemeBundle(
                id = "sakura_dawn",
                displayName = "樱花黎明",
                description = "粉紫柔美，晨曦薄暮氛围，个性浪漫",
                colorTheme = AppColorTheme.SAKURA_PINK,
                atmosphereTheme = AtmosphereTheme.DAWN,
                codeTheme = CodeThemeType.CLEAN_LIGHT,
                previewPrimary = Color(0xFFEC4899),
                previewSecondary = Color(0xFFA855F7),
                tags = listOf("浪漫", "柔美", "个性")
            )
        )
    }
}
