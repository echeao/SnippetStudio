package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Html
import androidx.compose.material.icons.filled.Javascript
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
            language = CodeLanguage.HTML,
            title = "HTML",
            desc = "网页与组件骨架",
            icon = Icons.Default.Html,
            iconColor = Color(0xFF3B82F6)
        ),
        TemplateItem(
            language = CodeLanguage.JAVASCRIPT,
            title = "JavaScript",
            desc = "函数与业务逻辑",
            icon = Icons.Default.Javascript,
            iconColor = Color(0xFFEAB308)
        ),
        TemplateItem(
            language = CodeLanguage.MARKDOWN,
            title = "Markdown",
            desc = "文档与开发日志",
            icon = Icons.AutoMirrored.Filled.Article,
            iconColor = Color(0xFFA855F7)
        ),
        TemplateItem(
            language = CodeLanguage.PROMPT,
            title = "Prompt",
            desc = "AI 专家提示词",
            icon = Icons.Default.AutoAwesome,
            iconColor = Color(0xFF10B981)
        ),
        TemplateItem(
            language = CodeLanguage.KOTLIN,
            title = "Kotlin",
            desc = "Android & 协程代码",
            icon = Icons.Default.Code,
            iconColor = Color(0xFFF43F5E)
        ),
        TemplateItem(
            language = CodeLanguage.JAVA,
            title = "Java",
            desc = "后端与类库架构",
            icon = Icons.Default.Code,
            iconColor = Color(0xFFF97316)
        ),
        TemplateItem(
            language = CodeLanguage.PYTHON,
            title = "Python",
            desc = "脚本与数据分析",
            icon = Icons.Default.Terminal,
            iconColor = Color(0xFF22C55E)
        )
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        for (i in templates.indices step 2) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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

@Composable
private fun ShortcutCard(
    item: TemplateItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
            .bouncyClickable(
                scaleDown = 0.94f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
            .testTag("template_${item.title.lowercase()}"),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(item.iconColor.copy(alpha = 0.15f))
                    .border(1.dp, item.iconColor.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    modifier = Modifier.size(20.dp),
                    tint = item.iconColor
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.desc,
                    style = MaterialTheme.typography.bodySmall,
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
