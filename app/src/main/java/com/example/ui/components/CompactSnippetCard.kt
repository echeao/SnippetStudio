package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SnippetEntity
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.theme.CodeTypography
import com.example.ui.util.rememberAppHaptics
import kotlinx.coroutines.delay

/**
 * 紧凑型代码片段卡片 (CompactSnippetCard)
 *
 * 专为快速浏览海量文件设计：
 * 1. 结构极度轻量化，单屏可容纳 6~8 条记录（传统卡片仅 2~3 条）
 * 2. 彻底移除语法高亮正则解析器 (SyntaxHighlighter)，零额外 CPU 与 GC 压力
 * 3. 采用单行无样式纯文本预览，瞬间测量与绘制，确保 Xiaomi 17 120Hz 满帧飞速甩动
 */
@Composable
fun CompactSnippetCard(
    snippet: SnippetEntity,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onSyncGit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCopied by remember { mutableStateOf(false) }
    var isMenuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(hasCopied) {
        if (hasCopied) {
            delay(1600)
            hasCopied = false
        }
    }

    // 纯文本单行极速预览（取首个非空行，不做任何正则分词与高亮渲染，O(1) 速度）
    val plainPreview = remember(snippet.content) {
        snippet.content.lineSequence()
            .map { it.trim() }
            .firstOrNull { it.isNotEmpty() } ?: ""
    }

    val formattedDate = remember(snippet.updatedAt) {
        formatSnippetDate(snippet.updatedAt)
    }

    val langIcon = remember(snippet.category) { getLanguageIcon(snippet.category) }
    val langColor = remember(snippet.category) { getLanguageColor(snippet.category) }
    val haptics = rememberAppHaptics()
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.14f),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = {
                    haptics.tick()
                    onClick()
                }
            )
            .testTag("compact_snippet_card_${snippet.id}"),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. 语言立体微徽章 (扁平化高性能背景，零 Draw 阶段 Gradient 分配与动态阴影)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(langColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = langIcon,
                    contentDescription = snippet.category,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(11.dp))

            // 2. 核心信息区：标题、纯文本极速预览行与元数据标签
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // 标题行与更新时间
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = snippet.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        fontSize = 10.5.sp
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                // 纯文本单行预览 (无高亮、无 Span、测量极速)
                if (plainPreview.isNotEmpty()) {
                    Text(
                        text = plainPreview,
                        style = CodeTypography.codePreview.copy(
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                }

                // 底部元数据徽标 (语言 Pill、行数/字节、Git 状态)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Category Mini Pill
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = langColor.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.75.dp,
                            langColor.copy(alpha = 0.22f)
                        )
                    ) {
                        Text(
                            text = snippet.category,
                            style = CodeTypography.tagMonospace.copy(fontSize = 10.sp),
                            color = langColor,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }

                    Text(
                        text = "${snippet.lineCount}行·${snippet.byteCount}B",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false
                    )

                    if (snippet.storageSource == "LOCAL_DISK") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(5.dp))
                                .background(BrandBlue.copy(alpha = 0.12f))
                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = "本地磁盘",
                                tint = BrandBlue,
                                modifier = Modifier.size(10.dp)
                            )
                            Spacer(modifier = Modifier.width(2.5.dp))
                            Text(
                                text = snippet.localFileName ?: "磁盘文件",
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandBlue,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        GitSyncBadge(
                            status = snippet.gitSyncStatus,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // 3. 紧凑快捷操作栏 (收藏星标与更多选项)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                // 收藏按钮 (直接即时渲染状态，杜绝滑动列表时为每个可见项初始化 animateColorAsState)
                IconButton(
                    onClick = {
                        haptics.confirm()
                        onToggleStar()
                    },
                    modifier = Modifier
                        .size(32.dp)
                        .testTag("compact_card_star_${snippet.id}")
                ) {
                    val starColor = if (snippet.isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    Icon(
                        imageVector = if (snippet.isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "收藏",
                        tint = starColor,
                        modifier = Modifier.size(17.dp)
                    )
                }

                // 更多管理菜单
                Box {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            isMenuOpen = true
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("compact_card_more_${snippet.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "更多操作",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    if (isMenuOpen) {
                        DropdownMenu(
                            expanded = isMenuOpen,
                            onDismissRequest = { isMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Edit,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("查看 / 编辑代码", fontSize = 13.5.sp)
                                    }
                                },
                                onClick = {
                                    isMenuOpen = false
                                    onClick()
                                }
                            )

                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = if (hasCopied) Icons.Default.Check else Icons.Default.ContentCopy,
                                            contentDescription = null,
                                            tint = if (hasCopied) BrandEmerald else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(if (hasCopied) "已复制" else "复制完整代码", fontSize = 13.5.sp)
                                    }
                                },
                                onClick = {
                                    isMenuOpen = false
                                    hasCopied = true
                                    haptics.success()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("code", snippet.content)
                                    clipboard.setPrimaryClip(clip)
                                    onCopy()
                                }
                            )

                            if (onSyncGit != null) {
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.CloudSync,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("同步至 Git", fontSize = 13.5.sp)
                                        }
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        onSyncGit()
                                    }
                                )
                            }

                            DropdownMenuItem(
                                text = {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = null,
                                            tint = BrandRose,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "删除代码片段",
                                            fontSize = 13.5.sp,
                                            color = BrandRose,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                },
                                onClick = {
                                    isMenuOpen = false
                                    haptics.heavy()
                                    onDelete()
                                },
                                modifier = Modifier.testTag("compact_card_delete_${snippet.id}")
                            )
                        }
                    }
                }
            }
        }
    }
}
