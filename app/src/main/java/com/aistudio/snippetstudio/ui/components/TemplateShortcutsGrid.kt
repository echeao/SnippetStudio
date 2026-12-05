package com.aistudio.snippetstudio.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.SnippetTemplateEntity
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress

/**
 * 快捷代码模板双列自适应平衡网格组件 (TemplateShortcutsGrid)
 *
 * 【架构设计与现代 Android 教学定位】
 * 在仪表盘首页展示高频使用的代码脚手架入口：
 * 1. **双列平衡排版算法 (Two-Column Balanced Grid)**：
 *    - 遍历模板集合，按步长 2 成对渲染在 Row 中（每张卡片 `weight(1f)` 均分宽度）；
 *    - 当模板总数为奇数时，智能将最后一个模板与「+ 自定义模板」虚线卡片配对同行并列，
 *      彻底杜绝单项孤立占满整行导致的视觉失衡；
 * 2. **点击与长按双手势驱动**：
 *    - 单击立即选用该模板创建新代码片段；
 *    - 长按触发编辑管理弹窗，支持微调模板正文与配色。
 *
 * @param templates 模板数据实体列表
 * @param onSelectTemplate 选中模板创建代码回调
 * @param onAddNewTemplate 点击末尾新建自定义模板卡片回调
 * @param onLongClickTemplate 长按模板卡片触发管理回调
 * @param modifier 外部布局修饰符
 * @param isDarkTheme 是否处于深色主题
 */
@Composable
fun TemplateShortcutsGrid(
    templates: List<SnippetTemplateEntity>,
    onSelectTemplate: (SnippetTemplateEntity) -> Unit,
    onAddNewTemplate: () -> Unit,
    onLongClickTemplate: ((SnippetTemplateEntity) -> Unit)? = null,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null
) {
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val pairsCount = templates.size / 2
    val hasOddTail = templates.size % 2 != 0

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. 成对渲染普通模板为双列平衡网格
        for (i in 0 until pairsCount * 2 step 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShortcutCard(
                    template = templates[i],
                    onClick = { onSelectTemplate(templates[i]) },
                    onLongClick = onLongClickTemplate?.let { callback -> { callback(templates[i]) } },
                    isDarkTheme = isDark,
                    modifier = Modifier.weight(1f)
                )
                ShortcutCard(
                    template = templates[i + 1],
                    onClick = { onSelectTemplate(templates[i + 1]) },
                    onLongClick = onLongClickTemplate?.let { callback -> { callback(templates[i + 1]) } },
                    isDarkTheme = isDark,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 2. 若存在奇数个模板，单余项以全宽舒展模式展示，无任何留白缺损
        if (hasOddTail) {
            val lastTemplate = templates.last()
            ShortcutCard(
                template = lastTemplate,
                onClick = { onSelectTemplate(lastTemplate) },
                onLongClick = onLongClickTemplate?.let { callback -> { callback(lastTemplate) } },
                isDarkTheme = isDark,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // 3. 恒定常驻的「+ 自定义代码模板」全宽微晶通栏卡片，形态 100% 恒定统一
        AddTemplateCard(
            onClick = onAddNewTemplate,
            isDarkTheme = isDark,
            isFullWidth = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * 现代微水晶磨砂质感模板卡片 (Micro-Crystal Frosted Glass Card)：
 * 1. 45° 倒角迎光物理高光切边（Specular Rim Light）
 * 2. 85%~92% 高透微晶雾面基板（Frosted Translucent Surface）
 * 3. 晶内焦散漫反射光晕（Subsurface Ambient Caustics），与模板主题色深度联动
 * 4. 3D 拟物果冻 Squircle 立体徽章与 CyberEngine 阻尼交互反馈
 *
 * @param template 绑定的代码模板实体（包含标题、描述、语言类型与自定义色值）
 * @param onClick 单击选择模板创建新片段回调
 * @param onLongClick 长按模板卡片唤起微调与管理对话框
 * @param modifier 外部尺寸与权重修饰符
 * @param isDarkTheme 是否处于深色主题
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ShortcutCard(
    template: SnippetTemplateEntity,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null
) {
    val themeColor = parseTemplateColor(template.colorHex)
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)

    // 🌟 1. 45° 迎光微晶高光切边描边（硬件加速单 Pass 线性着色器）
    val specularBorderBrush = androidx.compose.runtime.remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.28f), // 左上角晶体受光面高反光
                    Color.White.copy(alpha = 0.10f),
                    Color(0x1AFFFFFF),
                    Color(0x05000000)                // 右下角背光面深暗消融
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White,       // 迎光切角纯白微光
                    Color(0xFFE2E8F0), // 极细冷调浅石板线，明亮干净
                    Color(0xFFE2E8F0)  // 闭环清晰轮廓，0 黑色插值，0 灰泥
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    // 🌟 2. 极光纯净微晶雾面基底（去灰提纯，剔透晶莹）
    val frostedSurfaceBrush = androidx.compose.runtime.remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xB3151D2A), // 深黑微晶透光雾面 (70% alpha)
                    Color(0x990D131F)  // 60% alpha 透出底部深邃黑阶
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFAFFFFFF), // 98% alpha 纯净微晶透白，告别沉郁发灰
                    Color(0xEEF8FAFF)  // 93% alpha 极净冰透白，与环境光柔和交融
                )
            )
        }
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(frostedSurfaceBrush)
            .border(
                width = 1.dp,
                brush = specularBorderBrush,
                shape = RoundedCornerShape(20.dp)
            )
            .bouncyPress(scaleDown = 0.96f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("template_${template.title.lowercase()}"),
        color = Color.Transparent, // 基底交给微晶雾面 Brush 处理
        shadowElevation = 0.dp     // 彻底重置为 0.dp，掐断 Android 系统级 AmbientShadow 黑色漫反射阴影，杜绝脏暗黑圈
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            // 🌟 3. 晶内焦散柔光场（Subsurface Glow）：通过 drawWithCache 缓存 RadialGradient 着色器
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val centerLeft = Offset(size.width * 0.22f, size.height * 0.28f)
                        val radiusLeft = size.width * 0.48f
                        val radialBrushLeft = Brush.radialGradient(
                            colors = listOf(
                                themeColor.copy(alpha = if (isDark) 0.18f else 0.15f),
                                themeColor.copy(alpha = if (isDark) 0.05f else 0.04f),
                                Color.Transparent
                            ),
                            center = centerLeft,
                            radius = radiusLeft
                        )

                        val centerRight = Offset(size.width * 0.95f, size.height * 0.10f)
                        val radiusRight = size.width * 0.85f
                        val radialBrushRight = Brush.radialGradient(
                            colors = listOf(
                                themeColor.copy(alpha = if (isDark) 0.14f else 0.11f),
                                themeColor.copy(alpha = if (isDark) 0.03f else 0.025f),
                                Color.Transparent
                            ),
                            center = centerRight,
                            radius = radiusRight
                        )

                        onDrawBehind {
                            // 左上角：模板 3D 徽章背后的同色系晶内漫反射焦散光
                            drawCircle(
                                brush = radialBrushLeft,
                                radius = radiusLeft,
                                center = centerLeft
                            )

                            // 右上角：向内消融的斜向折射冷光
                            drawCircle(
                                brush = radialBrushRight,
                                radius = radiusRight,
                                center = centerRight
                            )
                        }
                    }
            )

            // 🌟 4. 核心内容排版
            Column(
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // 🌟 统一调用 Raycast / Linear 现代微晶轻质感语言徽标组件
                    LanguageBadge(
                        category = template.languageName.ifBlank { template.iconKey.ifBlank { template.title } },
                        size = 42.dp,
                        cornerRadius = 13.dp,
                        customColor = if (!template.isPreset && template.colorHex.isNotBlank()) themeColor else null
                    )

                    // 右上角斜向轻交互指示箭头 ↗
                    Icon(
                        imageVector = AppIcons.Action.JumpExternal,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                        modifier = Modifier.size(15.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = template.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (!template.isPreset) {
                        // 用户自定义微标签
                        Surface(
                            color = themeColor.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "自定义",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColor,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = template.description.ifBlank { template.languageName },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 网格末尾的「+ 自定义模板」微晶磨砂虚线轻量卡片
 *
 * @param onClick 单击调起新建模板弹窗
 * @param modifier 外部修饰符
 * @param isDarkTheme 是否处于深色模式
 * @param isFullWidth 是否以通栏横向卡片形态排布（奇数项对齐与底栏专属）
 */
@Composable
private fun AddTemplateCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null,
    isFullWidth: Boolean = false
) {
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.22f)
    } else {
        Color(0xFFCBD5E1) // 清晰可辨的精工浅石板虚线，边界鲜明
    }

    val frostedBgBrush = androidx.compose.runtime.remember(isDark) {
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
                    Color(0x60F8FAFD)
                )
            )
        }
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(frostedBgBrush)
            .bouncyClickable(
                scaleDown = 0.96f,
                hapticStyle = HapticStyle.NONE,
                onClick = onClick
            )
            .testTag("template_btn_add_custom"),
        color = Color.Transparent,
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            // 虚线边框绘制（通过 drawWithCache 缓存 Stroke 与 DashPathEffect，避免每次绘制分配浮点数组）
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .drawWithCache {
                        val stroke = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                        val cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx())
                        onDrawBehind {
                            drawRoundRect(
                                color = borderColor,
                                cornerRadius = cornerRadius,
                                style = stroke
                            )
                        }
                    }
            )

            if (isFullWidth) {
                // 🌟 通栏全宽模式：横向优雅排布，兼顾左侧徽章与右侧引导箭头
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AppIconBadge(
                        icon = AppIcons.Action.Add,
                        tint = MaterialTheme.colorScheme.primary,
                        size = IconBadgeSize.Hero
                    )

                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "+ 自定义代码模板",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "定制专属代码框架与高频语言脚手架",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1
                        )
                    }

                    Icon(
                        imageVector = AppIcons.Action.Forward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                // 半宽单列模式：经典纵向微晶卡片排布
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    // 加号圆圈微晶徽章
                    AppIconBadge(
                        icon = AppIcons.Action.Add,
                        tint = MaterialTheme.colorScheme.primary,
                        size = IconBadgeSize.Hero
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "+ 自定义模板",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(3.dp))

                    Text(
                        text = "定制专属代码框架",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        maxLines = 1
                    )
                }
            }
        }
    }
}
