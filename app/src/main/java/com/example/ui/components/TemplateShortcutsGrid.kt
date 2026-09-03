package com.example.ui.components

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SnippetTemplateEntity
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyPress

/**
 * 快捷代码模板双列自适应网格组件
 *
 * 动态渲染数据库中的快捷代码模板，并在网格最后提供快捷「+ 自定义」入口卡片。
 * 点击模板卡片直接基于该模板创建代码片段，长按可呼出编辑/管理操作。
 */
@Composable
fun TemplateShortcutsGrid(
    templates: List<SnippetTemplateEntity>,
    onSelectTemplate: (SnippetTemplateEntity) -> Unit,
    onAddNewTemplate: () -> Unit,
    onLongClickTemplate: ((SnippetTemplateEntity) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // 将普通模板与最后的「+ 添加自定义模板」卡片组合成双列网格
    val totalSlots = templates.size + 1

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        for (i in 0 until totalSlots step 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 左列卡片
                if (i < templates.size) {
                    ShortcutCard(
                        template = templates[i],
                        onClick = { onSelectTemplate(templates[i]) },
                        onLongClick = onLongClickTemplate?.let { callback -> { callback(templates[i]) } },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    AddTemplateCard(
                        onClick = onAddNewTemplate,
                        modifier = Modifier.weight(1f)
                    )
                }

                // 右列卡片
                val rightIndex = i + 1
                if (rightIndex < templates.size) {
                    ShortcutCard(
                        template = templates[rightIndex],
                        onClick = { onSelectTemplate(templates[rightIndex]) },
                        onLongClick = onLongClickTemplate?.let { callback -> { callback(templates[rightIndex]) } },
                        modifier = Modifier.weight(1f)
                    )
                } else if (rightIndex == templates.size) {
                    AddTemplateCard(
                        onClick = onAddNewTemplate,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * 现代顶级 Categories 质感卡片：
 * 1. 右上角弥散专属柔光微光场 (Ambient Mesh Glow)
 * 2. 3D 拟物果冻 Squircle 立体徽章 (Claymorphism Squircle Badge)
 * 3. 右上角斜向轻交互箭头 (NorthEast Arrow)
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun ShortcutCard(
    template: SnippetTemplateEntity,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val themeColor = parseTemplateColor(template.colorHex)
    val icon = getTemplateIcon(template.iconKey)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                shape = RoundedCornerShape(20.dp)
            )
            .bouncyPress(scaleDown = 0.95f)
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("template_${template.title.lowercase()}"),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.5.dp
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            // 🌟 1. 右上角专属径向弥散柔光场
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .align(Alignment.TopEnd)
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            themeColor.copy(alpha = 0.15f),
                            themeColor.copy(alpha = 0.04f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.95f, size.height * 0.10f),
                        radius = size.width * 0.85f
                    )
                )
            }

            // 🌟 2. 核心内容排版
            Column(
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // 3D 果冻质感立体图标徽章 (带有同色系柔光染色投影)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .shadow(
                                elevation = 5.dp,
                                shape = RoundedCornerShape(13.dp),
                                ambientColor = themeColor.copy(alpha = 0.35f),
                                spotColor = themeColor.copy(alpha = 0.50f)
                            )
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        themeColor.copy(alpha = 0.85f),
                                        themeColor
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = template.title,
                            modifier = Modifier.size(22.dp),
                            tint = Color.White
                        )
                    }

                    // 右上角斜向轻交互指示箭头 ↗
                    Icon(
                        imageVector = Icons.Default.NorthEast,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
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
 * 网格末尾的「+ 自定义模板」虚线轻量卡片
 */
@Composable
private fun AddTemplateCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .bouncyPress(scaleDown = 0.95f)
            .clickable(onClick = onClick)
            .testTag("template_btn_add_custom"),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        shape = RoundedCornerShape(20.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth()
        ) {
            // 虚线边框绘制
            Canvas(modifier = Modifier.matchParentSize()) {
                val stroke = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                )
                drawRoundRect(
                    color = borderColor,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx()),
                    style = stroke
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalAlignment = Alignment.Start
            ) {
                // 加号圆圈徽章
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "添加自定义模板",
                        modifier = Modifier.size(22.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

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
