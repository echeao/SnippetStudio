package com.example.ui.components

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Html
import androidx.compose.material.icons.filled.Javascript
import androidx.compose.material.icons.filled.NorthEast
import androidx.compose.material.icons.filled.Terminal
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeLanguage
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable

data class TemplateItem(
    val language: CodeLanguage,
    val title: String,
    val desc: String,
    val icon: ImageVector,
    val iconColor: Color
)

@Composable
fun TemplateShortcutsGrid(
    onSelectTemplate: (CodeLanguage) -> Unit,
    modifier: Modifier = Modifier
) {
    val templates = listOf(
        TemplateItem(
            language = CodeLanguage.KOTLIN,
            title = "Kotlin",
            desc = "Android & 协程代码",
            icon = Icons.Default.Code,
            iconColor = Color(0xFF8B5CF6)
        ),
        TemplateItem(
            language = CodeLanguage.PYTHON,
            title = "Python",
            desc = "脚本与数据分析",
            icon = Icons.Default.Terminal,
            iconColor = Color(0xFF10B981)
        ),
        TemplateItem(
            language = CodeLanguage.JAVASCRIPT,
            title = "JavaScript",
            desc = "全栈与业务函数",
            icon = Icons.Default.Javascript,
            iconColor = Color(0xFFF59E0B)
        ),
        TemplateItem(
            language = CodeLanguage.PROMPT,
            title = "Prompt",
            desc = "AI 专家通用提示词",
            icon = Icons.Default.AutoAwesome,
            iconColor = Color(0xFF06B6D4)
        ),
        TemplateItem(
            language = CodeLanguage.MARKDOWN,
            title = "Markdown",
            desc = "技术文档与日志",
            icon = Icons.AutoMirrored.Filled.Article,
            iconColor = Color(0xFFEC4899)
        ),
        TemplateItem(
            language = CodeLanguage.HTML,
            title = "HTML/Web",
            desc = "前端结构与组件",
            icon = Icons.Default.Html,
            iconColor = Color(0xFF3B82F6)
        )
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        for (i in templates.indices step 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ShortcutCard(
                    item = templates[i],
                    onClick = { onSelectTemplate(templates[i].language) },
                    modifier = Modifier.weight(1f)
                )
                if (i + 1 < templates.size) {
                    ShortcutCard(
                        item = templates[i + 1],
                        onClick = { onSelectTemplate(templates[i + 1].language) },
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
@Composable
private fun ShortcutCard(
    item: TemplateItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                shape = RoundedCornerShape(20.dp)
            )
            .bouncyClickable(
                scaleDown = 0.95f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
            .testTag("template_${item.title.lowercase()}"),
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
                            item.iconColor.copy(alpha = 0.14f),
                            item.iconColor.copy(alpha = 0.04f),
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
                                ambientColor = item.iconColor.copy(alpha = 0.35f),
                                spotColor = item.iconColor.copy(alpha = 0.50f)
                            )
                            .clip(RoundedCornerShape(13.dp))
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        item.iconColor.copy(alpha = 0.85f),
                                        item.iconColor
                                    )
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.title,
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

                Text(
                    text = item.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(3.dp))

                Text(
                    text = item.desc,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
