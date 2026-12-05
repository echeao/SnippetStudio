package com.aistudio.snippetstudio.data.model

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * 🌟 应用全景环境流光氛围主题预设 (AtmosphereTheme)
 *
 * 融合 Xiaomi 17 全等深 120Hz LTPO 屏幕特性与 HyperOS 悬浮美学：
 * 1. 严格控制微光 Alpha 阈值在 0.06f ~ 0.22f 黄金微光区间，保障卡片可读性与 WCAG 对比度；
 * 2. 双态（Light / Dark）互锁映射，深浅模式无缝自适应；
 * 3. 包含专为 OLED 打造的 PURE_BLACK 纯粹极客模式（100% 像素关断，极致节能）。
 */
enum class AtmosphereTheme(
    val displayName: String,
    val description: String,
    val previewPrimary: Color,
    val previewSecondary: Color
) {
    /**
     * 纯净纸感（默认） - HyperOS 笔记极简暖纸留白与 OLED 纯黑，零光晕干扰
     */
    HYPER_CLEAN(
        displayName = "纯净纸感",
        description = "HyperOS 笔记暖纸留白与 OLED 纯黑",
        previewPrimary = Color(0xFFF7F6F2),
        previewSecondary = Color(0xFFF5A623)
    ),

    /**
     * 晨曦薄暮 - 紫粉淡雅晨光，温润通透
     */
    DAWN(
        displayName = "晨曦薄暮",
        description = "紫粉淡雅晨光，温润通透",
        previewPrimary = Color(0xFFC084FC),
        previewSecondary = Color(0xFFF472B6)
    ),

    /**
     * 赛博深潜 - 冰川湖蓝与霓虹青，极客科技未来感
     */
    CYBER(
        displayName = "赛博深潜",
        description = "冰川湖蓝与霓虹青，科技深邃",
        previewPrimary = Color(0xFF06B6D4),
        previewSecondary = Color(0xFF3B82F6)
    ),

    /**
     * 纯粹极客 - 100% 绝对纯黑，零杂色光晕，极致省电
     */
    PURE_BLACK(
        displayName = "纯粹极客",
        description = "绝对纯黑像素关断，极致省电",
        previewPrimary = Color(0xFF0F172A),
        previewSecondary = Color(0xFF334155)
    ),

    /**
     * 落日暖杏 - 珊瑚金橙与柔粉晚霞，温润柔和防蓝光
     */
    SUNSET(
        displayName = "落日暖杏",
        description = "珊瑚金橙与柔粉晚霞，温润护眼",
        previewPrimary = Color(0xFFFB923C),
        previewSecondary = Color(0xFFF43F5E)
    ),

    /**
     * 林泉碧翠 - 清新薄荷与幽深冷翠，长时间注视舒缓放松
     */
    FOREST(
        displayName = "林泉碧翠",
        description = "薄荷冷翠与幽深松针，清新舒缓",
        previewPrimary = Color(0xFF10B981),
        previewSecondary = Color(0xFF059669)
    ),

    /**
     * 极光紫幻 - 深邃北极紫罗兰与霓虹蔷薇，梦幻奇异感
     */
    AURORA(
        displayName = "极光紫幻",
        description = "深邃北极紫罗兰与霓虹蔷薇，梦幻奇异",
        previewPrimary = Color(0xFFA855F7),
        previewSecondary = Color(0xFFEC4899)
    ),

    /**
     * 深海墨渊 - 午夜靛蓝与幽暗海军蓝，沉稳专注极客风
     */
    DEEP_OCEAN(
        displayName = "深海墨渊",
        description = "午夜靛蓝与幽暗深海蓝，沉稳专注极客",
        previewPrimary = Color(0xFF3730A3),
        previewSecondary = Color(0xFF1E40AF)
    );

    /**
     * 获取当前氛围主题对应的全景背景渐变画刷 (Brush)
     *
     * 【Xiaomi 17 & OLED 硬件调教原则】：
     * - 当 [isDark] 为 true 时，底部与中间色彩大量收敛至 `#000000` (PureOledBlack)，
     *   确保在 1.5K LTPO 原色屏上发光二极管完全处于熄灭断电状态，实现极致电量节省；
     * - 当选定 [PURE_BLACK] 极客模式时，即使在非渐变区域也强制完全关断，彻底消除边缘泛光。
     *
     * @param isDark 当前系统/应用是否处于暗黑深色模式
     * @return 适用于 `Modifier.background()` 的 [Brush.verticalGradient] 线性垂直渐变画刷
     */
    fun getBackgroundBrush(isDark: Boolean): Brush {
        return if (isDark) {
            when (this) {
                HYPER_CLEAN -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF000000),
                        Color(0xFF000000)
                    )
                )
                DAWN -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF060910),
                        Color(0xFF000000),
                        Color(0xFF000000)
                    )
                )
                CYBER -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF030D18),
                        Color(0xFF01060D),
                        Color(0xFF000000)
                    )
                )
                PURE_BLACK -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF000000),
                        Color(0xFF000000)
                    )
                )
                SUNSET -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF120B09),
                        Color(0xFF070403),
                        Color(0xFF000000)
                    )
                )
                FOREST -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF040F0A),
                        Color(0xFF020704),
                        Color(0xFF000000)
                    )
                )
                AURORA -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF0D0818), // 顶部深邃紫罗兰黑
                        Color(0xFF040208),
                        Color(0xFF000000)  // 底部 OLED 纯黑关断
                    )
                )
                DEEP_OCEAN -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFF060B18), // 顶部午夜靛蓝
                        Color(0xFF020508),
                        Color(0xFF000000)  // 底部 OLED 纯黑关断
                    )
                )
            }
        } else {
            when (this) {
                HYPER_CLEAN -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF7F6F2), // HyperOS 笔记温润暖纸白底，彻底去除杂色与冷灰工业感
                        Color(0xFFF7F6F2)
                    )
                )
                DAWN -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF3EFFC), // 顶部淡薰衣草薄紫晨光
                        Color(0xFFF9F7F4), // 中部奶霜微白
                        Color(0xFFFDF3EA)  // 底部浅杏晨阳暖白
                    )
                )
                CYBER -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEFF8FB), // 顶部淡天青微冰蓝
                        Color(0xFFF6FAF9), // 中部通透微白
                        Color(0xFFE9F5F6)  // 底部浅海盐青
                    )
                )
                PURE_BLACK -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF8FAFC),
                        Color(0xFFF1F5F9),
                        Color(0xFFE2E8F0)
                    )
                )
                SUNSET -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFDF3EB), // 顶部柔暖橙
                        Color(0xFFFAF7F2), // 中部白瓷
                        Color(0xFFFDF0ED)  // 底部淡柔杏
                    )
                )
                FOREST -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEFF8F2), // 顶部极浅林泉绿
                        Color(0xFFF7FAF8), // 中部透亮白
                        Color(0xFFEAF5EE)  // 底部薄荷竹青
                    )
                )
                AURORA -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFF5F0FD), // 顶部浅紫薰衣草
                        Color(0xFFFAF7FE), // 中部微白
                        Color(0xFFF0EBF8)  // 底部淡粉紫尾
                    )
                )
                DEEP_OCEAN -> Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFEEF2FF), // 顶部浅靛蓝
                        Color(0xFFF5F7FF), // 中部微白
                        Color(0xFFE8EEFF)  // 底部浅海军蓝
                    )
                )
            }
        }
    }

    /**
     * 获取全景背景顶部右上角环境弥散微光光晕颜色 (Top Orb Color)
     *
     * 【WCAG 对比度安全规范】：
     * - Alpha 严格钳制在 0.08f ~ 0.12f 微光阈值，杜绝高饱和度光晕冲淡前景卡片上的白色文字
     *
     * @param isDark 是否处于深色模式
     * @return 携带预设 Alpha 通道的 [Color]，纯黑模式下为 [Color.Transparent]
     */
    fun getTopOrbColor(isDark: Boolean): Color {
        return if (isDark) {
            when (this) {
                HYPER_CLEAN -> Color.Transparent // 纯净纸感零光晕干扰，彻底释放 LTPO 1Hz 节能
                DAWN -> Color(0xFF00E5FF).copy(alpha = 0.10f) // P3 霓虹青
                CYBER -> Color(0xFF06B6D4).copy(alpha = 0.12f) // 赛博电光青
                PURE_BLACK -> Color.Transparent // 纯黑彻底关断
                SUNSET -> Color(0xFFEA580C).copy(alpha = 0.11f) // 火珀暗橙
                FOREST -> Color(0xFF10B981).copy(alpha = 0.10f) // 冷翠微光
                AURORA -> Color(0xFFA855F7).copy(alpha = 0.11f)    // P3 极光紫微光
                DEEP_OCEAN -> Color(0xFF6366F1).copy(alpha = 0.10f) // 星云靛蓝微光
            }
        } else {
            when (this) {
                HYPER_CLEAN -> Color.Transparent // 浅色纯净留白零光球
                DAWN -> Color(0x38C084FC) // 浅色薄紫
                CYBER -> Color(0x3238BDF8) // 浅色天蓝
                PURE_BLACK -> Color.Transparent
                SUNSET -> Color(0x35FB923C) // 珊瑚暖橙
                FOREST -> Color(0x3034D399) // 林泉翡翠
                AURORA -> Color(0x32A855F7)    // 浅色紫幻
                DEEP_OCEAN -> Color(0x306366F1) // 浅色靛蓝
            }
        }
    }

    /**
     * 获取全景背景底部左下角环境弥散微光光晕颜色 (Bottom Orb Color)
     * 与顶部光晕形成冷暖互补或同色系渐变呼应
     *
     * @param isDark 是否处于深色模式
     * @return 携带预设 Alpha 通道的 [Color]，纯黑模式下为 [Color.Transparent]
     */
    fun getBottomOrbColor(isDark: Boolean): Color {
        return if (isDark) {
            when (this) {
                HYPER_CLEAN -> Color.Transparent // 纯净纸感零光晕干扰
                DAWN -> Color(0xFF2979FF).copy(alpha = 0.09f) // 电光蓝
                CYBER -> Color(0xFF0284C7).copy(alpha = 0.10f) // 深海冷蓝
                PURE_BLACK -> Color.Transparent // 纯黑彻底关断
                SUNSET -> Color(0xFFE11D48).copy(alpha = 0.09f) // 晚霞微红
                FOREST -> Color(0xFF059669).copy(alpha = 0.08f) // 幽深松绿
                AURORA -> Color(0xFFEC4899).copy(alpha = 0.09f)    // 蔷薇粉微芒
                DEEP_OCEAN -> Color(0xFF1D4ED8).copy(alpha = 0.08f) // 深海钴蓝底光
            }
        } else {
            when (this) {
                HYPER_CLEAN -> Color.Transparent // 浅色纯净留白零光球
                DAWN -> Color(0x28F9A8D4) // 浅色暖杏
                CYBER -> Color(0x262DD4BF) // 浅色薄荷青
                PURE_BLACK -> Color.Transparent
                SUNSET -> Color(0x28F43F5E) // 柔玫瑰粉
                FOREST -> Color(0x26A7F3D0) // 晨露浅苔
                AURORA -> Color(0x26EC4899)    // 浅色蔷薇
                DEEP_OCEAN -> Color(0x243B82F6) // 浅色海蓝
            }
        }
    }
}
