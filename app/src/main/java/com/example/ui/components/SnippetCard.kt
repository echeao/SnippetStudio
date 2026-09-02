package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Html
import androidx.compose.material.icons.filled.Javascript
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.SyncProblem
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.SnippetEntity
import com.example.ui.syntax.SyntaxHighlighter
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 线程安全且复用的日期格式化器单例
 * 避免在每个卡片中重复分配 SimpleDateFormat 实例引发的内存与 GC 压力
 */
private val threadLocalDateFormat = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat {
        return SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    }
}

fun formatSnippetDate(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    return threadLocalDateFormat.get()?.format(Date(timestamp)) ?: ""
}

/**
 * 高性能代码片段卡片组件
 * 深度优化重组范围、高亮缓存与硬件加速图层隔离，保证在长列表中飞速滑动丝滑不掉帧
 */
@Composable
fun SnippetCard(
    snippet: SnippetEntity,
    themeType: CodeThemeType,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onSyncGit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val themeColors = remember(themeType) { CodeThemes.getTheme(themeType) }

    // 截取前 5 行预览文本（使用优化算法提取，避免超大代码全量 split）
    val previewText = remember(snippet.content) {
        val lines = snippet.content.lineSequence().take(5).joinToString("\n")
        lines
    }

    // 语法高亮（内部已全面接入 LRU 内存缓存，快速滑动直接 O(1) 命中）
    val highlightedPreview = remember(previewText, snippet.category, themeType) {
        SyntaxHighlighter.highlight(previewText, snippet.category, themeColors)
    }

    val formattedDate = remember(snippet.updatedAt) {
        formatSnippetDate(snippet.updatedAt)
    }

    val langIcon = remember(snippet.category) { getLanguageIcon(snippet.category) }
    val langColor = remember(snippet.category) { getLanguageColor(snippet.category) }

    val haptics = rememberAppHaptics()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.18f),
                shape = RoundedCornerShape(18.dp)
            )
            .bouncyClickable(
                scaleDown = 0.975f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
            .testTag("snippet_card_${snippet.id}"),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // Card Top Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Identity (Icon + Title + Date)
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(langColor.copy(alpha = 0.12f))
                            .border(1.dp, langColor.copy(alpha = 0.2f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = langIcon,
                            contentDescription = snippet.category,
                            tint = langColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snippet.title,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formattedDate,
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Action Toolbars (Copy, Star, Delete) - 物理微弹簧动效 + 触觉震动
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Copy button
                    IconButton(
                        onClick = {
                            haptics.success()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("code", snippet.content)
                            clipboard.setPrimaryClip(clip)
                            onCopy()
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .bouncyPress(scaleDown = 0.85f)
                            .testTag("card_copy_${snippet.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "复制",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Star button
                    IconButton(
                        onClick = {
                            haptics.confirm()
                            onToggleStar()
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .bouncyPress(scaleDown = 0.85f)
                            .testTag("card_star_${snippet.id}")
                    ) {
                        val starColor by animateColorAsState(
                            targetValue = if (snippet.isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            label = "star_color"
                        )
                        Icon(
                            imageVector = if (snippet.isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "收藏",
                            tint = starColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Delete button
                    IconButton(
                        onClick = {
                            haptics.heavy()
                            onDelete()
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .bouncyPress(scaleDown = 0.85f)
                            .testTag("card_delete_${snippet.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "删除",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Code Preview Box (Tokyo Night / Selected Theme style)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 110.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(themeColors.background)
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                    .padding(10.dp)
            ) {
                Text(
                    text = highlightedPreview,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 11.5.sp,
                    lineHeight = 16.5.sp,
                    maxLines = 5,
                    overflow = TextOverflow.Clip
                )

                // Bottom gradient fade-out overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color.Transparent, themeColors.background)
                            )
                        )
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Card Bottom (Category badge, lines, bytes, git status)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Category pill
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = snippet.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Git Status Badge
                    GitSyncBadge(snippet.gitSyncStatus)
                }

                Text(
                    text = "${snippet.lineCount} 行 · ${snippet.byteCount} B",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun GitSyncBadge(status: String) {
    val (label, icon, color) = when (status) {
        "SYNCED" -> Triple("Git 已同步", Icons.Default.CloudDone, BrandEmerald)
        "MODIFIED" -> Triple("待同步更改", Icons.Default.CloudSync, BrandAmber)
        "ERROR" -> Triple("同步失败", Icons.Default.SyncProblem, BrandRose)
        else -> Triple("本地存储", Icons.Default.CloudQueue, Color(0xFF64748B))
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(color.copy(alpha = 0.12f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = color,
            modifier = Modifier.size(11.dp)
        )
        Spacer(modifier = Modifier.width(3.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = color
        )
    }
}

fun getLanguageIcon(category: String): ImageVector {
    return when (category.lowercase()) {
        "html", "xml" -> Icons.Default.Html
        "javascript", "js", "typescript", "ts" -> Icons.Default.Javascript
        "markdown", "md" -> Icons.AutoMirrored.Filled.Article
        "prompt", "ai" -> Icons.Default.AutoAwesome
        "kotlin", "kt" -> Icons.Default.Code
        "java" -> Icons.Default.Code
        "python", "py" -> Icons.Default.Terminal
        else -> Icons.Default.Code
    }
}

fun getLanguageColor(category: String): Color {
    return when (category.lowercase()) {
        "html" -> Color(0xFF2563EB)
        "javascript", "js" -> Color(0xFFCA8A04)
        "markdown", "md" -> Color(0xFF9333EA)
        "prompt" -> Color(0xFF059669)
        "kotlin" -> Color(0xFFE11D48)
        "java" -> Color(0xFFEA580C)
        "python" -> Color(0xFF16A34A)
        "sql" -> Color(0xFF0284C7)
        "rust" -> Color(0xFFEA580C)
        else -> Color(0xFF38BDF8)
    }
}
