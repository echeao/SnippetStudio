package com.aistudio.snippetstudio.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * SnippetStudio 全应用统一触感卡片表面系统 (Tactile Card Surface System)
 *
 * 核心规范设计哲学：
 * 1. 消除生硬硬边：白昼模式下彻底去除 1px 灰色生硬描边，转为多层柔和漫反射环境阴影 (Soft Diffused Shadows)；
 * 2. 纯白温润浮雕：卡片基底采用纯白微浮雕 (Pure Ceramic White)，与晨曦微暖底色形成自然高级反差；
 * 3. 严格分级圆角：Level 1 大卡片统一 24dp 超椭圆；Level 2 紧凑/折叠卡片统一 20dp；Level 3 搜索岛统一 18dp；
 * 4. 暗夜纯黑自愈：暗夜模式下无缝契合 Xiaomi 17 OLED Pure Black 0 功耗像素关断与纳米微切边；
 * 5. 120Hz 零 GC 内存抖动：所有形状与颜色句柄均静态常驻，滑动阶段零临时对象生成。
 */

// =========================================================
// 1. 全应用统一四级圆角分级 (4-Level Corner Radius Hierarchy)
// =========================================================
val CardRadiusIsland = 28.dp     // Level 1: 四周闭合悬浮浮岛 (Bottom Sheets / Floating Islands)
val CardRadiusLarge = 20.dp      // Level 2: 主体独立卡片与分组卡 (SnippetCard, SettingGroupCard, DangerGroupCard, EmptyCard)
val CardRadiusMedium = 16.dp     // Level 3: 紧凑条目与内嵌控件 (CompactSnippetCard, QuickActionTile, SegmentedControl)
val CardRadiusSmall = 16.dp      // Level 3: 搜索与输入内嵌容器 (Search / Input Containers)
val CardRadiusPill = 999.dp      // Level 4: 物理药丸与微型徽标 (LanguageBadge, FilterChips, CountPill, AppToast)

val CardShapeIsland = RoundedCornerShape(CardRadiusIsland)
val CardShapeLarge = RoundedCornerShape(CardRadiusLarge)
val CardShapeMedium = RoundedCornerShape(CardRadiusMedium)
val CardShapeSmall = RoundedCornerShape(CardRadiusSmall)
val CardShapePill = RoundedCornerShape(CardRadiusPill)

// =========================================================
// 2. 漫反射环境光阴影色温系统 (Ambient Soft Shadows)
// =========================================================
// 晨曦暖调微温漫反射环境阴影色 (Warm Amber Mist)
val SoftAmbientShadowWarm = Color(0x1CC5B4A6)
val SoftSpotShadowWarm = Color(0x0EC5B4A6)

// 暗夜沉浸阴影
val DarkAmbientShadow = Color(0x60000000)
val DarkSpotShadow = Color(0x40000000)

// =========================================================
// HyperOS 4 笔记化极简净面设计令牌 (HyperNote Clean Tokens)
// =========================================================
val HyperNoteBgLight = Color(0xFFF7F6F2)
val HyperNoteSurfaceLight = Color(0xFFFFFFFF)
val HyperNoteSurfaceDark = Color(0xFF18181A)
val HyperNoteBorderLight = Color(0x0D000000)
val HyperNoteBorderDark = Color(0x14FFFFFF)
val HyperNoteSearchBgLight = Color(0xFFEFEEE9)
val HyperNoteSearchBgDark = Color(0xFF222225)
val HyperNoteSubtleBgLight = Color(0xFFF3F2EE)
val HyperNoteSubtleBgDark = Color(0xFF222225)

/**
 * 🌟 Apple Pro Display XDR 级 45° 迎光纳米微晶高光切边画刷 (静态单例，120Hz 零 GC)
 * 左上角迎光面呈现 0.5px 微高光折射，右下角背光面自然隐入 OLED 纯黑，极具物理材质折射感
 */
val DarkSpecularBorderBrush = Brush.linearGradient(
    colors = listOf(
        Color(0x38FFFFFF), // 顶部/左上迎光微晶高光
        Color(0x16FFFFFF),
        Color(0x0AFFFFFF),
        Color(0x02000000)  // 底部背光自然融入纯黑
    ),
    start = androidx.compose.ui.geometry.Offset.Zero,
    end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
)

// =========================================================
// 3. 全应用统一卡片材质修饰符 (HyperNote Unified Card Surface)
// =========================================================
/**
 * 统一卡片材质（收束为 HyperOS 极简净面体系，保持既有调用点向后兼容）
 */
fun Modifier.tactileCardSurface(
    isDark: Boolean,
    shape: Shape = CardShapeLarge,
    elevation: Dp = 0.dp
): Modifier = this
    .then(
        if (!isDark && elevation > 0.dp) {
            Modifier.shadow(
                elevation = elevation.coerceAtMost(3.dp),
                shape = shape,
                clip = false,
                ambientColor = SoftAmbientShadowWarm,
                spotColor = SoftSpotShadowWarm
            )
        } else {
            Modifier
        }
    )
    .clip(shape)
    .background(if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight)
    .then(
        if (isDark) {
            Modifier.border(
                width = 0.5.dp,
                color = HyperNoteBorderDark,
                shape = shape
            )
        } else {
            Modifier
        }
    )

/**
 * HyperOS 4 原生笔记风格极简净面卡片修饰符 (HyperNote Clean Surface)
 *
 * 设计要点：
 * 1. 浅色模式：纯白底板自然浮现于暖纸感背景（#F7F6F2）之上，零重阴影与繁复描边；
 * 2. 暗色模式：温润深炭（#18181A）配合极淡 0.5dp 中性微轮廓，无缝贴合 #000000 OLED 纯黑关断背景；
 * 3. 120Hz 零 GC 分配：所有色值静态常量常驻，列表滑动阶段不产生任何临时 Brush/Color 对象。
 */
fun Modifier.hyperNoteCardSurface(
    isDark: Boolean,
    shape: Shape = CardShapeLarge
): Modifier = this
    .clip(shape)
    .background(if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight)
    .then(
        if (isDark) {
            Modifier.border(
                width = 0.5.dp,
                color = HyperNoteBorderDark,
                shape = shape
            )
        } else {
            Modifier
        }
    )

/**
 * 全应用统一悬浮浮岛表面修饰符 (Floating Detached Island Surface)
 * 专用于 28dp 四周闭合悬浮弹窗与底抽屉，杜绝冷蓝渐变与重阴影
 */
fun Modifier.floatingIslandSurface(
    isDark: Boolean,
    shape: Shape = CardShapeIsland
): Modifier = this
    .clip(shape)
    .background(if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight)
    .then(
        if (isDark) {
            Modifier.border(
                width = 0.6.dp,
                color = HyperNoteBorderDark,
                shape = shape
            )
        } else {
            Modifier
        }
    )

/**
 * 全应用统一代码预览槽与内胆容器材质 (Porcelain Gutter Surface)
 */
fun Modifier.tactileGutterSurface(
    isDark: Boolean,
    shape: Shape = RoundedCornerShape(16.dp)
): Modifier = this
    .clip(shape)
    .background(
        if (isDark) DarkCodeGutter else PorcelainCodeGutter
    )
    .then(
        if (isDark) {
            Modifier.border(0.5.dp, Color(0x12FFFFFF), shape)
        } else {
            Modifier.border(0.5.dp, Color(0x08000000), shape)
        }
    )
