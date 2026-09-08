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
import androidx.compose.material.icons.filled.DriveFileRenameOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.SaveAlt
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.unit.sp
import com.example.data.model.SnippetEntity
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.theme.CodeTypography
import com.example.ui.util.bouncyPress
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
    onExportLocalFolder: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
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

    val isDark = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }

    // 🌟 1. 45° 迎光微晶高光切边（复用着色器，120Hz 零重绘 GC 开销）
    val specularBorderBrush = remember(isDark) {
        if (isDark) {
            androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.08f),
                    Color(0x18FFFFFF),
                    Color(0x06000000)
                ),
                start = androidx.compose.ui.geometry.Offset.Zero,
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            androidx.compose.ui.graphics.Brush.linearGradient(
                colors = listOf(
                    Color.White,
                    Color(0xFFE2E8F0),
                    Color(0xFFE2E8F0)
                ),
                start = androidx.compose.ui.geometry.Offset.Zero,
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    // 🌟 2. 极光纯净微晶雾面基底
    val frostedSurfaceBrush = remember(isDark) {
        if (isDark) {
            androidx.compose.ui.graphics.Brush.verticalGradient(
                colors = listOf(
                    Color(0xB8151D2A),
                    Color(0x9E0E1422)
                )
            )
        } else {
            androidx.compose.ui.graphics.Brush.verticalGradient(
                colors = listOf(
                    Color(0xFAFFFFFF),
                    Color(0xEEF8FAFF)
                )
            )
        }
    }

    // 🌟 3. 果冻微晶徽章渐变
    val badgeGradient = remember(langColor) {
        androidx.compose.ui.graphics.Brush.linearGradient(
            colors = listOf(
                langColor.copy(alpha = 0.90f),
                langColor
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(frostedSurfaceBrush)
            .border(
                width = 1.dp,
                brush = specularBorderBrush,
                shape = RoundedCornerShape(18.dp)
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
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 1. 语言果冻微晶 Squircle 徽章 (带 45° 迎光微切边)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(badgeGradient)
                    .border(
                        width = 0.8.dp,
                        brush = androidx.compose.ui.graphics.Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.60f),
                                langColor.copy(alpha = 0.30f),
                                Color.Transparent
                            )
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = langIcon,
                    contentDescription = snippet.category,
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // 2. 核心信息区：标题、纯文本极速预览行与元数据标签
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // 1. 标题行：独占完整横向空间，支持最多 2 行优雅自适应换行，彻底根除 360dp 窄屏截断
                Text(
                    text = snippet.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 17.sp,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(3.dp))

                // 2. 纯文本单行仿 IDE 柔光浅槽预览 (JetBrains Mono 优雅等宽排版)
                if (plainPreview.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                if (isDark) Color(0x33000000) else Color(0x0C0F172A)
                            )
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = plainPreview,
                            style = CodeTypography.codePreview.copy(
                                fontSize = 11.sp,
                                lineHeight = 14.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                // 3. 底部元数据徽标 (语言 Pill、行数/精简日期、Git 状态)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        text = "${snippet.lineCount}行 · $formattedDate",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        fontFamily = FontFamily.Monospace
                    )

                    // 存储来源与 Git 同步状态极简微图标徽标
                    StorageStatusBadge(snippet = snippet)
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // 3. 紧凑快捷操作栏 (收藏星标与更多选项)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                // 收藏按钮 (独立微组件隔离重组与触感)
                CompactStarButton(
                    isStarred = snippet.isStarred,
                    snippetId = snippet.id,
                    onToggleStar = onToggleStar
                )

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

                            if (onRename != null) {
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.DriveFileRenameOutline,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("重命名标题", fontSize = 13.5.sp)
                                        }
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        haptics.tick()
                                        onRename()
                                    },
                                    modifier = Modifier.testTag("compact_menu_rename_${snippet.id}")
                                )
                            }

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

                            if (snippet.storageSource != "LOCAL_DISK" && onExportLocalFolder != null) {
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = Icons.Default.SaveAlt,
                                                contentDescription = null,
                                                tint = BrandEmerald,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("落盘至手机文件夹", fontSize = 13.5.sp)
                                        }
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        haptics.confirm()
                                        onExportLocalFolder()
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

/**
 * 紧凑卡片专属的局部隔离收藏切换按钮组件
 * 包含 120Hz 物理回弹触感与平滑颜色插值，且完全隔离重组
 */
@Composable
private fun CompactStarButton(
    isStarred: Boolean,
    snippetId: Long,
    onToggleStar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    IconButton(
        onClick = {
            haptics.confirm()
            onToggleStar()
        },
        modifier = modifier
            .size(32.dp)
            .bouncyPress(scaleDown = 0.85f)
            .testTag("compact_card_star_$snippetId")
    ) {
        val starColor by animateColorAsState(
            targetValue = if (isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant,
            label = "compact_star_color"
        )
        Icon(
            imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
            contentDescription = "收藏",
            tint = starColor,
            modifier = Modifier.size(17.dp)
        )
    }
}

