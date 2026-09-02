package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.SnippetEntity
import com.example.ui.syntax.SyntaxHighlighter
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.delay

@Composable
fun FullscreenViewerModal(
    snippet: SnippetEntity,
    initialThemeType: CodeThemeType,
    initialIsPreview: Boolean = false,
    onDismiss: () -> Unit,
    onEdit: (SnippetEntity) -> Unit,
    onToggleStar: (Long) -> Unit,
    onSyncGit: (SnippetEntity) -> Unit,
    onToast: (String) -> Unit
) {
    val context = LocalContext.current
    var currentThemeType by remember { mutableStateOf(initialThemeType) }
    val themeColors = remember(currentThemeType) { CodeThemes.getTheme(currentThemeType) }

    val isHtmlSnippet = remember(snippet.category, snippet.content) {
        snippet.category.equals("HTML", ignoreCase = true) ||
            snippet.content.contains("<html", ignoreCase = true) ||
            snippet.content.contains("<!DOCTYPE", ignoreCase = true) ||
            snippet.content.contains("<div", ignoreCase = true)
    }

    var isPreviewActive by remember(snippet.id) {
        mutableStateOf(if (isHtmlSnippet) initialIsPreview else false)
    }

    var isChromeVisible by remember { mutableStateOf(!initialIsPreview) }
    var isPinned by remember { mutableStateOf(false) }
    var isMenuExpanded by remember { mutableStateOf(false) }
    var previewBg by remember { mutableStateOf(PreviewBackground.LIGHT) }
    var reloadPreviewTrigger by remember { mutableStateOf(0) }

    // Auto-hide chrome after 3.8s in preview mode if not pinned or opening menu
    LaunchedEffect(isChromeVisible, isPreviewActive, isMenuExpanded, isPinned) {
        if (isChromeVisible && isPreviewActive && !isMenuExpanded && !isPinned) {
            delay(3800)
            isChromeVisible = false
        }
    }

    val highlighted = remember(snippet.content, snippet.category, currentThemeType) {
        SyntaxHighlighter.highlight(snippet.content, snippet.category, themeColors)
    }

    BackHandler {
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (isPreviewActive) MaterialTheme.colorScheme.background else themeColors.background)
                .testTag("fullscreen_viewer_container")
        ) {
            // Main Viewport (100% Full-Bleed)
            if (isHtmlSnippet && isPreviewActive) {
                HtmlPreviewView(
                    htmlContent = snippet.content,
                    previewBg = previewBg,
                    reloadTrigger = reloadPreviewTrigger,
                    modifier = Modifier.fillMaxSize(),
                    onToast = onToast
                )
            } else {
                // Code View with Line Numbers Gutter
                val verticalScroll = rememberScrollState()
                val horizontalScroll = rememberScrollState()

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .padding(top = if (isChromeVisible) 68.dp else 44.dp)
                        .verticalScroll(verticalScroll)
                ) {
                    // Line numbers gutter
                    Column(
                        modifier = Modifier
                            .width(50.dp)
                            .background(themeColors.gutterBackground)
                            .padding(vertical = 16.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        for (i in 1..snippet.lineCount) {
                            Text(
                                text = "$i",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = themeColors.lineNumbers
                            )
                        }
                    }

                    // Highlighted Code Content Area
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(horizontalScroll)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = highlighted,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // Zero-Chrome Micro Trigger Handle (Option 2: Pure Mode)
            AnimatedVisibility(
                visible = !isChromeVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Black.copy(alpha = 0.48f),
                    shadowElevation = 6.dp,
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { isChromeVisible = true }
                        .testTag("fullscreen_zero_chrome_pill")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .testTag("fullscreen_btn_exit_top")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "退出全屏",
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(3.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(12.dp)
                                .background(Color.White.copy(alpha = 0.25f))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isHtmlSnippet && isPreviewActive) "无界纯净预览" else snippet.title,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "展开控制栏",
                            tint = Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // Expanded Floating Frosted Island Capsule
            AnimatedVisibility(
                visible = isChromeVisible,
                enter = fadeIn() + slideInVertically { -it },
                exit = fadeOut() + slideOutVertically { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 8.dp)
                    .widthIn(max = 560.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = if (isPreviewActive) {
                        Color(0xF0111827) // Deep obsidian glass
                    } else {
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                    },
                    shadowElevation = 8.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = if (isPreviewActive) Color.White.copy(alpha = 0.15f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Left: Back button & Title with Badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isPreviewActive) Color.White.copy(alpha = 0.12f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    )
                                    .testTag("fullscreen_btn_exit_top")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "退出全屏",
                                    tint = if (isPreviewActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = snippet.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPreviewActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(1.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(4.dp),
                                        color = BrandBlue.copy(alpha = 0.25f)
                                    ) {
                                        Text(
                                            text = snippet.category,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPreviewActive) Color(0xFF60A5FA) else BrandBlue,
                                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                    Text(
                                        text = "· ${snippet.lineCount}行",
                                        fontSize = 10.5.sp,
                                        color = if (isPreviewActive) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(6.dp))

                        // Right: Actions (Mode switch pill, Hide button, Edit shortcut, More Menu)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // HTML Mode Switcher Pill
                            if (isHtmlSnippet) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isPreviewActive) Color(0xFF2563EB).copy(alpha = 0.35f) else BrandBlue.copy(alpha = 0.12f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        1.dp,
                                        if (isPreviewActive) Color(0xFF3B82F6).copy(alpha = 0.5f) else BrandBlue.copy(alpha = 0.25f)
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { isPreviewActive = !isPreviewActive }
                                        .testTag("fullscreen_btn_toggle_view")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isPreviewActive) Icons.Default.Code else Icons.Default.Preview,
                                            contentDescription = if (isPreviewActive) "源码" else "预览",
                                            tint = if (isPreviewActive) Color(0xFF93C5FD) else BrandBlue,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = if (isPreviewActive) "看源码" else "预览",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPreviewActive) Color(0xFF93C5FD) else BrandBlue
                                        )
                                    }
                                }
                            }

                            // Hide Chrome Button (Enter Zero-Chrome Mode)
                            IconButton(
                                onClick = {
                                    isChromeVisible = false
                                    onToast("已进入无界纯净模式，轻触顶部可唤起控制")
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isPreviewActive) Color.White.copy(alpha = 0.1f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                    .testTag("fullscreen_btn_hide_chrome")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VisibilityOff,
                                    contentDescription = "收起控制栏",
                                    tint = if (isPreviewActive) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            // Quick Edit Icon Button
                            IconButton(
                                onClick = {
                                    onDismiss()
                                    onEdit(snippet)
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isPreviewActive) Color.White.copy(alpha = 0.1f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                    )
                                    .testTag("fullscreen_btn_edit")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "编辑",
                                    tint = if (isPreviewActive) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            // More Menu Overflow
                            Box {
                                IconButton(
                                    onClick = { isMenuExpanded = true },
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isPreviewActive) Color.White.copy(alpha = 0.1f)
                                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                        )
                                        .testTag("fullscreen_btn_more_menu")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MoreVert,
                                        contentDescription = "更多选项",
                                        tint = if (isPreviewActive) Color.White else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                DropdownMenu(
                                    expanded = isMenuExpanded,
                                    onDismissRequest = { isMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isPinned) "开启自动隐退" else "锁定控制栏") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = if (isPinned) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        },
                                        onClick = {
                                            isPinned = !isPinned
                                            onToast(if (isPinned) "已锁定控制栏常驻" else "已开启 3 秒自动隐退")
                                            isMenuExpanded = false
                                        },
                                        modifier = Modifier.testTag("fullscreen_menu_pin_toggle")
                                    )

                                    if (isHtmlSnippet && isPreviewActive) {
                                        DropdownMenuItem(
                                            text = { Text("刷新网页渲染") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Refresh, contentDescription = null, tint = BrandBlue)
                                            },
                                            onClick = {
                                                isMenuExpanded = false
                                                reloadPreviewTrigger++
                                                onToast("已重新渲染网页")
                                            },
                                            modifier = Modifier.testTag("fullscreen_menu_refresh")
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
                                            modifier = Modifier.testTag("fullscreen_menu_browser")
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
                                            modifier = Modifier.testTag("fullscreen_menu_toggle_bg")
                                        )
                                    }

                                    DropdownMenuItem(
                                        text = { Text("复制全部代码") },
                                        leadingIcon = {
                                            Icon(Icons.Default.ContentCopy, contentDescription = null, tint = Color(0xFF0284C7))
                                        },
                                        onClick = {
                                            isMenuExpanded = false
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            val clip = ClipData.newPlainText("code", snippet.content)
                                            clipboard.setPrimaryClip(clip)
                                            onToast("代码已复制到剪贴板")
                                        },
                                        modifier = Modifier.testTag("fullscreen_menu_copy")
                                    )

                                    if (!isPreviewActive) {
                                        DropdownMenuItem(
                                            text = { Text("配色主题: ${currentThemeType.displayName}") },
                                            leadingIcon = {
                                                Icon(Icons.Default.Palette, contentDescription = null, tint = Color(0xFF8B5CF6))
                                            },
                                            onClick = {
                                                val themes = CodeThemeType.entries
                                                val nextIndex = (themes.indexOf(currentThemeType) + 1) % themes.size
                                                currentThemeType = themes[nextIndex]
                                                onToast("主题已切换为: ${themes[nextIndex].displayName}")
                                            },
                                            modifier = Modifier.testTag("fullscreen_menu_theme")
                                        )
                                    }

                                    DropdownMenuItem(
                                        text = { Text(if (snippet.isStarred) "取消星标" else "添加星标") },
                                        leadingIcon = {
                                            Icon(
                                                if (snippet.isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                                                contentDescription = null,
                                                tint = BrandAmber
                                            )
                                        },
                                        onClick = {
                                            isMenuExpanded = false
                                            onToggleStar(snippet.id)
                                        },
                                        modifier = Modifier.testTag("fullscreen_menu_star")
                                    )

                                    DropdownMenuItem(
                                        text = { Text("同步到 Git / Gist") },
                                        leadingIcon = {
                                            Icon(Icons.Default.CloudSync, contentDescription = null, tint = BrandBlue)
                                        },
                                        onClick = {
                                            isMenuExpanded = false
                                            onSyncGit(snippet)
                                        },
                                        modifier = Modifier.testTag("fullscreen_menu_git")
                                    )

                                    DropdownMenuItem(
                                        text = { Text("分享代码片段") },
                                        leadingIcon = {
                                            Icon(Icons.Default.Share, contentDescription = null, tint = Color(0xFF10B981))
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
                                        },
                                        modifier = Modifier.testTag("fullscreen_menu_share")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

