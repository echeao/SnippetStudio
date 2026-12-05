package com.aistudio.snippetstudio.data.model

import androidx.compose.ui.graphics.Color

/**
 * =========================================================================================
 * 架构分层：数据模型层 (Data Model Layer)
 * 模块定位：应用全局品牌配色方案枚举 (App Brand Color Theme)
 *
 * 【设计原则】：
 * 1. 每套配色方案提供双态（深色 / 浅色）ColorScheme 标识名称，具体 ColorScheme 定义在 Theme.kt 中；
 * 2. 深色方案 background 强制锁定 #000000 (PureOledBlack)，确保 Xiaomi 17 OLED 像素完全关断；
 * 3. 提供预览色用于设置页色板选择器渲染，无需实例化完整 ColorScheme。
 * =========================================================================================
 *
 * @property displayName UI 展示名称
 * @property description 风格描述文案
 * @property previewPrimary 主色预览色（用于设置页色板选择器）
 * @property previewSecondary 辅助色预览色
 */
enum class AppColorTheme(
    val displayName: String,
    val description: String,
    val previewPrimary: Color,
    val previewSecondary: Color
) {
    /**
     * 暖阳纸感（默认）- HyperOS 4 笔记暖纸白与琥珀金，轻盈舒展
     */
    HYPER_WARM(
        displayName = "暖阳纸感",
        description = "HyperOS 4 笔记暖纸白与琥珀金，轻盈舒展",
        previewPrimary = Color(0xFFF5A623),
        previewSecondary = Color(0xFFF7F6F2)
    ),

    /**
     * 霓虹极客 - 电光青与科技紫，深夜编码极客主题
     */
    NEON_GEEK(
        displayName = "霓虹极客",
        description = "电光青与科技紫，深夜旗舰感默认主题",
        previewPrimary = Color(0xFF06B6D4),
        previewSecondary = Color(0xFF8B5CF6)
    ),

    /**
     * 珊瑚橙焰 - 热烈橙红与玫瑰金，活力张扬个性风格
     */
    CORAL_FLAME(
        displayName = "珊瑚橙焰",
        description = "珊瑚橙与玫瑰金，活力热情个性风格",
        previewPrimary = Color(0xFFF97316),
        previewSecondary = Color(0xFFF43F5E)
    ),

    /**
     * 翡翠极简 - 清新薄荷绿与冷翠，自然生机清爽日系
     */
    EMERALD_ZEN(
        displayName = "翡翠极简",
        description = "薄荷冷翠与翡翠绿，清新自然日系极简",
        previewPrimary = Color(0xFF10B981),
        previewSecondary = Color(0xFF06B6D4)
    ),

    /**
     * 商务蓝钻 - 稳重商务蓝与靛蓝，专业正式高端感
     */
    BUSINESS_BLUE(
        displayName = "商务蓝钻",
        description = "商务蓝与靛蓝，专业正式高端质感",
        previewPrimary = Color(0xFF2563EB),
        previewSecondary = Color(0xFF4F46E5)
    ),

    /**
     * 樱花粉紫 - 柔和粉嫩与淡紫，个性浪漫少女风
     */
    SAKURA_PINK(
        displayName = "樱花粉紫",
        description = "樱花粉与淡紫罗兰，浪漫柔美个性风",
        previewPrimary = Color(0xFFEC4899),
        previewSecondary = Color(0xFFA855F7)
    )
}
