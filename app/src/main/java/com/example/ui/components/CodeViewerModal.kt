package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import java.io.File
import java.io.FileOutputStream
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.SnippetEntity
import com.example.ui.syntax.SyntaxHighlighter
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeViewerModal(
    snippet: SnippetEntity?,
    themeType: CodeThemeType,
    onDismiss: () -> Unit,
    onEdit: (SnippetEntity) -> Unit,
    onSave: ((id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit)? = null,
    onToggleStar: (Long) -> Unit,
    onSyncGit: (SnippetEntity) -> Unit,
    onToast: (String) -> Unit
) {
    if (snippet == null) return

    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val themeColors = remember(themeType) { CodeThemes.getTheme(themeType) }

    val isHtmlSnippet = remember(snippet.category, snippet.content) {
        snippet.category.equals("HTML", ignoreCase = true) ||
            snippet.content.contains("<html", ignoreCase = true) ||
            snippet.content.contains("<!DOCTYPE", ignoreCase = true) ||
            snippet.content.contains("<div", ignoreCase = true)
    }

    var isPreviewActive by remember(snippet.id) {
        mutableStateOf(isHtmlSnippet)
    }

    var previewBg by remember { mutableStateOf(PreviewBackground.LIGHT) }
    var reloadPreviewTrigger by remember { mutableStateOf(0) }

    var isFullscreenOpen by remember(snippet.id) {
        mutableStateOf(false)
    }

    var isWordWrap by remember { mutableStateOf(false) }

    var isMenuExpanded by remember { mutableStateOf(false) }
    val haptics = rememberAppHaptics()

    val formattedDate = remember(snippet.updatedAt) {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        sdf.format(Date(snippet.updatedAt))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp)
                .padding(bottom = 8.dp)
        ) {
            // Clean Top Bar: [Close] [Language] [Badge] ---- [Wrap] [Fullscreen] [Star] [Copy] [Edit] [More]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left: Close button + Language pill + Git badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalIconButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                        },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(34.dp)
                            .bouncyPress(scaleDown = 0.88f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "关闭",
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = getLanguageColor(snippet.category).copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            getLanguageColor(snippet.category).copy(alpha = 0.25f)
                        )
                    ) {
                        Text(
                            text = snippet.category,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = getLanguageColor(snippet.category),
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }

                    if (snippet.storageSource == "LOCAL_DISK") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(com.example.ui.theme.BrandBlue.copy(alpha = 0.12f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Folder,
                                contentDescription = "本地磁盘文件",
                                tint = com.example.ui.theme.BrandBlue,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.5.dp))
                            Text(
                                text = snippet.localFileName ?: "磁盘文件",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = com.example.ui.theme.BrandBlue,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        GitSyncBadge(snippet.gitSyncStatus)
                    }
                }

                // Right Actions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    // Word wrap toggle button
                    if (!isPreviewActive) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                isWordWrap = !isWordWrap
                                onToast(if (isWordWrap) "已开启代码自动折行" else "已开启长行横向滚动")
                            },
                            modifier = Modifier
                                .size(32.dp)
                                .bouncyPress(scaleDown = 0.85f)
                                .testTag("viewer_word_wrap_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.WrapText,
                                contentDescription = "自动折行",
                                tint = if (isWordWrap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Quick Fullscreen button
                    IconButton(
                        onClick = {
                            haptics.quickRise()
                            isFullscreenOpen = true
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .bouncyPress(scaleDown = 0.85f)
                            .testTag("viewer_quick_fullscreen_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "全屏沉浸阅读",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Star button
                    IconButton(
                        onClick = {
                            haptics.confirm()
                            onToggleStar(snippet.id)
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .bouncyPress(scaleDown = 0.85f)
                    ) {
                        Icon(
                            imageVector = if (snippet.isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "收藏",
                            tint = if (snippet.isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Copy button
                    IconButton(
                        onClick = {
                            haptics.success()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("code", snippet.content)
                            clipboard.setPrimaryClip(clip)
                            onToast("代码已复制到剪贴板")
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .bouncyPress(scaleDown = 0.85f)
                            .testTag("viewer_copy_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "复制",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // Primary Edit button
                    FilledTonalButton(
                        onClick = {
                            haptics.confirm()
                            onDismiss()
                            onEdit(snippet)
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .bouncyPress(scaleDown = 0.9f)
                            .testTag("viewer_edit_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("编辑", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // More Menu Button
                    Box {
                        IconButton(
                            onClick = {
                                haptics.subtle()
                                isMenuExpanded = true
                            },
                            modifier = Modifier.size(32.dp).testTag("viewer_more_menu_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "更多操作",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = isMenuExpanded,
                            onDismissRequest = { isMenuExpanded = false }
                        ) {
                            if (isHtmlSnippet && isPreviewActive) {
                                DropdownMenuItem(
                                    text = { Text("刷新网页预览") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Refresh, contentDescription = null, tint = BrandBlue)
                                    },
                                    onClick = {
                                        isMenuExpanded = false
                                        reloadPreviewTrigger++
                                        onToast("已重新渲染预览")
                                    },
                                    modifier = Modifier.testTag("viewer_btn_refresh_preview")
                                )

                                DropdownMenuItem(
                                    text = { Text("在外部浏览器打开") },
                                    leadingIcon = {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    onClick = {
                                        isMenuExpanded = false
                                        try {
                                            val cacheFile = File(context.cacheDir, "preview.html")
                                            FileOutputStream(cacheFile).use { out ->
                                                out.write(snippet.content.toByteArray(Charsets.UTF_8))
                                            }
                                            val uri = androidx.core.content.FileProvider.getUriForFile(
                                                context,
                                                "${context.packageName}.provider",
                                                cacheFile
                                            )
                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(uri, "text/html")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(intent)
                                        } catch (e: Exception) {
                                            onToast("已在本地就绪")
                                        }
                                    },
                                    modifier = Modifier.testTag("viewer_btn_browser_preview")
                                )

                                DropdownMenuItem(
                                    text = { Text("画布背景: ${previewBg.label}") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    },
                                    onClick = {
                                        previewBg = when (previewBg) {
                                            PreviewBackground.LIGHT -> PreviewBackground.DARK
                                            PreviewBackground.DARK -> PreviewBackground.TRANSPARENT
                                            PreviewBackground.TRANSPARENT -> PreviewBackground.LIGHT
                                        }
                                    },
                                    modifier = Modifier.testTag("viewer_btn_toggle_bg")
                                )
                            }

                            DropdownMenuItem(
                                text = { Text("全屏沉浸展示") },
                                leadingIcon = {
                                    Icon(Icons.Default.Fullscreen, contentDescription = null, tint = BrandBlue)
                                },
                                onClick = {
                                    isMenuExpanded = false
                                    isFullscreenOpen = true
                                },
                                modifier = Modifier.testTag("viewer_btn_fullscreen")
                            )

                            DropdownMenuItem(
                                text = { Text("同步至 Git") },
                                leadingIcon = {
                                    Icon(Icons.Default.CloudSync, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    isMenuExpanded = false
                                    onSyncGit(snippet)
                                },
                                modifier = Modifier.testTag("viewer_sync_git")
                            )

                            DropdownMenuItem(
                                text = { Text("系统分享") },
                                leadingIcon = {
                                    Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                },
                                onClick = {
                                    isMenuExpanded = false
                                    val sendIntent = Intent().apply {
                                        action = Intent.ACTION_SEND
                                        putExtra(Intent.EXTRA_TITLE, snippet.title)
                                        putExtra(Intent.EXTRA_TEXT, snippet.content)
                                        type = "text/plain"
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "分享代码片段"))
                                }
                            )

                            if (!snippet.gitHtmlUrl.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text("在浏览器中查看 Git") },
                                    leadingIcon = {
                                        Icon(Icons.Default.OpenInBrowser, contentDescription = null, tint = BrandBlue)
                                    },
                                    onClick = {
                                        isMenuExpanded = false
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(snippet.gitHtmlUrl))
                                        context.startActivity(intent)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title & Meta Info Header
            Text(
                text = snippet.title,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = (-0.3).sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Unified Meta Line (Date • Lines • Chars • Bytes)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$formattedDate · ${snippet.lineCount} 行 · ${snippet.characterCount} 字符 · ${snippet.byteCount} B",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // View Mode Tab (Code vs HTML Preview) - Slim, High-end segmented pill
            if (isHtmlSnippet) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (!isPreviewActive) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (!isPreviewActive) 1.5.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isPreviewActive = false }
                            .testTag("tab_viewer_code")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 6.5.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (!isPreviewActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "源码高亮",
                                fontSize = 12.sp,
                                fontWeight = if (!isPreviewActive) FontWeight.Bold else FontWeight.Normal,
                                color = if (!isPreviewActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isPreviewActive) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (isPreviewActive) 1.5.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isPreviewActive = true }
                            .testTag("tab_viewer_preview")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 6.5.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Preview,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (isPreviewActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "实时网页预览",
                                fontSize = 12.sp,
                                fontWeight = if (isPreviewActive) FontWeight.Bold else FontWeight.Normal,
                                color = if (isPreviewActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Content Area: HTML Preview or Syntax Highlighted Code
            if (isHtmlSnippet && isPreviewActive) {
                HtmlPreviewView(
                    htmlContent = snippet.content,
                    previewBg = previewBg,
                    reloadTrigger = reloadPreviewTrigger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    onToast = onToast
                )
            } else {
                // Sora-Editor VSCode-grade Code Viewer
                val codeLang = remember(snippet.category) {
                    com.example.data.model.CodeLanguage.fromDisplayName(snippet.category)
                }
                SoraCodeEditorView(
                    content = snippet.content,
                    language = codeLang,
                    themeType = themeType,
                    isDarkTheme = themeType != CodeThemeType.CLEAN_LIGHT,
                    isReadOnly = true,
                    isWordWrap = isWordWrap,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }

    if (isFullscreenOpen) {
        FullscreenViewerModal(
            snippet = snippet,
            initialThemeType = themeType,
            initialIsPreview = isPreviewActive,
            onDismiss = { isFullscreenOpen = false },
            onEdit = { snip ->
                isFullscreenOpen = false
                onDismiss()
                onEdit(snip)
            },
            onSave = onSave,
            onToggleStar = onToggleStar,
            onSyncGit = onSyncGit,
            onToast = onToast
        )
    }
}
