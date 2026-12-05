package com.aistudio.snippetstudio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.GitConfig
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.PulseGreenBg
import com.aistudio.snippetstudio.ui.theme.PulseGreenText
import androidx.compose.ui.graphics.luminance
import com.aistudio.snippetstudio.ui.theme.CardShapeLarge
import com.aistudio.snippetstudio.ui.theme.tactileCardSurface

/**
 * 仪表盘核心资产概览巨幕看板 (StorageOverviewHero)
 *
 * 【架构设计与现代 Android 教学定位】
 * 借鉴现代 Bento Grid（便当盒风格）设计语言：
 * 1. **核心数据资产即时呈现**：
 *    - 呈现代码片段总数、星标珍藏数、涵盖编程语言格式种类；
 * 2. **云端 Git 拓扑微光指示徽章 (Pulse Glow Badge)**：
 *    - 绿色呼吸微光表示云端已连接并处于待命/就绪状态，灰色表示未配置脱机工作；
 * 3. **双重主题可靠性感知 (Theme Double-Check)**：
 *    - 结合显式传入主题与 MaterialTheme surface 辉度双重校验，防止切主题瞬态出现色彩脱节。
 *
 * @param totalCount 当前本地存储的代码片段总数
 * @param starredCount 标星收藏的代码总数
 * @param formatsCount 涵盖的不同语言分类总数
 * @param gitConfig 当前生效的 Git 远端配置实体
 * @param modifier 外部布局修饰符
 * @param isDarkTheme 是否处于深色主题
 */
@Composable
fun StorageOverviewHero(
    totalCount: Int,
    starredCount: Int,
    formatsCount: Int,
    gitConfig: GitConfig,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null
) {
    // 步骤一：双重主题感知裁决——优先使用显式注入，结合 MaterialTheme surface 辉度做防脱节兜底
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)

    // 步骤二：拟物浮雕卡片底板包装
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .tactileCardSurface(
                isDark = isDark,
                shape = CardShapeLarge,
                elevation = 5.dp
            ),
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp)
        ) {
            // 步骤三：头部状态栏（左侧存储概览图标+标题，右侧 Git/本地就绪指示徽标）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左侧标题徽章组合
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AppIconBadge(
                        icon = AppIcons.Settings.Storage.outlined,
                        tint = MaterialTheme.colorScheme.primary,
                        size = IconBadgeSize.SMALL,
                        isDarkTheme = isDark
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "数据洞察概览",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                // 步骤四：静态微光指示徽章（根据 Git Token 认证状态切换天蓝或翠绿，无常驻无限动画确保 LTPO 1Hz 降频）
                val badgeBg = if (gitConfig.isAuthenticated) Color(0x1F38BDF8) else PulseGreenBg
                val badgeColor = if (gitConfig.isAuthenticated) BrandCyan else BrandEmerald
                val badgeTextColor = if (gitConfig.isAuthenticated) BrandCyan else PulseGreenText

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    // 状态圆点
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    // 状态说明文字
                    Text(
                        text = if (gitConfig.isAuthenticated) "Git 云同步就绪" else "本地 SQLite 毫秒级",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeTextColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 步骤五：Bento Grid 风格三联微水晶统计卡片（全部片段、星标收藏、语言种类）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 指标 1：本地全部代码片段总数
                GlowMetricItem(
                    label = "全部片段",
                    subLabel = "Snippets",
                    value = totalCount.toString(),
                    accentColor = BrandBlue,
                    icon = AppIcons.Editor.Code.outlined,
                    isDarkTheme = isDark,
                    modifier = Modifier.weight(1f)
                )
                // 指标 2：已标星珍藏的代码片段数
                GlowMetricItem(
                    label = "星标收藏",
                    subLabel = "Starred",
                    value = starredCount.toString(),
                    accentColor = BrandAmber,
                    icon = AppIcons.Action.Star.outlined,
                    isDarkTheme = isDark,
                    modifier = Modifier.weight(1f)
                )
                // 指标 3：当前涵盖的编程语言格式种类
                GlowMetricItem(
                    label = "语言种类",
                    subLabel = "Languages",
                    value = formatsCount.toString(),
                    accentColor = BrandEmerald,
                    icon = AppIcons.Settings.Palette.outlined,
                    isDarkTheme = isDark,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

/**
 * 具有 45° 高光切边与右上角弥散焦散柔光场的微水晶指标卡片
 * 模拟精细光学玻璃质感
 */
@Composable
private fun GlowMetricItem(
    label: String,
    subLabel: String,
    value: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null
) {
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)

    // 步骤一：45 度迎光切边微高光线着色器计算（强调色与白色半透明复合渐变）
    val borderBrush = androidx.compose.runtime.remember(isDark, accentColor) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.35f),
                    Color.White.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White,
                    accentColor.copy(alpha = 0.40f),
                    Color(0xFFE2E8F0) // 浅石板微轮廓，边界清晰可辨
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    // 步骤二：垂直双色玻璃质感底色着色器
    val itemBgBrush = androidx.compose.runtime.remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0x4D1A2333),
                    Color(0x33101726)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0x90FFFFFF),
                    Color(0x55F8FAFD)
                )
            )
        }
    }

    // 步骤三：圆角微晶 Surface 容器
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(itemBgBrush)
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(16.dp)
            ),
        color = Color.Transparent,
        shadowElevation = 0.dp // 重置为 0.dp 避免脏黑圈
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            // 右上角向内消融的晶体折射微光场（通过 drawWithCache 缓存 RadialGradient 着色器，零堆内存分配）
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .align(Alignment.TopEnd)
                    .drawWithCache {
                        val centerOffset = Offset(size.width * 0.95f, size.height * 0.10f)
                        val radius = size.width * 0.9f
                        val radialBrush = Brush.radialGradient(
                            colors = listOf(
                                accentColor.copy(alpha = if (isDark) 0.18f else 0.12f),
                                accentColor.copy(alpha = if (isDark) 0.05f else 0.03f),
                                Color.Transparent
                            ),
                            center = centerOffset,
                            radius = radius
                        )
                        onDrawBehind {
                            drawCircle(
                                brush = radialBrush,
                                radius = radius,
                                center = centerOffset
                            )
                        }
                    }
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp, horizontal = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor.copy(alpha = 0.85f),
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = value,
                    style = androidx.compose.ui.text.TextStyle(
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        letterSpacing = (-0.5).sp,
                        fontFeatureSettings = "tnum"
                    )
                )
            }
        }
    }
}
