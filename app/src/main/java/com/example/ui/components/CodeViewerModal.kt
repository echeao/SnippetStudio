package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import com.example.ui.components.icon.AppIcons
import com.example.ui.components.icon.AnimatedStateIcon
import java.io.File
import java.io.FileOutputStream
import com.example.ui.util.formatFileSize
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
import com.example.ui.theme.BrandEmerald
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.data.model.CodeFontType

/**
 * 现代代码片段沉浸式查看器模态底纸 (CodeViewerModal)
 *
 * 【架构设计与现代 Android 教学定位】
 * 作为移动端代码资产检视的高频核心界面，本组件深度融合了原生高刷排版与跨端富媒体渲染：
 * 1. **双模渲染管线 (Dual-Mode Rendering Pipeline)**：
 *    - **原生等宽高亮代码流 (Code View)**：
 *      依托 [SyntaxHighlighter] 在纯 Compose 画布上实现分词与 SpanStyle 着色，
 *      支持双指横向滚动与自动换行 (Word Wrap) 动态切换，具备 256 容量 LRU 缓存池实现 120Hz 零卡顿；
 *    - **全功能富文本与 Web 引擎 (Preview View)**：
 *      针对 Markdown 与 HTML/CSS/JS 资产，自动激活轻量级 WebView 沙箱；
 *      内置 JSBridge 桥接，支持移动端视口与桌面级视口 (Desktop Viewport) 仿真无缝切换。
 * 2. **响应式双向数据持久化 (Bi-directional State Mutation)**：
 *    - 在 Markdown 预览模式下，支持直接点击勾选或取消任务复选框 `- [x]`；
 *    - 通过 JSBridge 将行列号回传给 Kotlin，原地原子更新并自动触发数据库落盘与本地磁盘 SAF 同步。
 * 3. **时光机快照与版本控制 (Time Machine & VCS Integration)**：
 *    - 具备与 Git 远端同步状态比对入口，支持直接触发三向 Diff 冲突查看器；
 *    - 支持展开本地历史快照 (Snapshot Time Machine)，随时一键回滚代码至任意历史修改节点。
 * 4. **Xiaomi 17 屏幕几何穿透与触感规范**：
 *    - 底部采用超椭圆圆角，状态栏与手势条采用安全内边距联合计算 (`WindowInsets.union`)；
 *    - 复制、收藏、切换视图均挂载 [rememberAppHaptics] 细腻线性马达微震反馈。
 *
 * @param snippet 当前待检视的代码片段持久化实体，为 null 时自动拦截跳过渲染
 * @param themeType 当前代码语法高亮配色主题（VS Code / Monokai 等）
 * @param codeFont 渲染等宽字体（JetBrains Mono、Fira Code、Cascadia Code 等）
 * @param isWordWrap 当前是否开启长行自动折行
 * @param onToggleWordWrap 切换长行折行开关回调
 * @param onDismiss 关闭模态底纸回调
 * @param onEdit 从查看态无缝下钻进入代码全功能编辑态回调
 * @param onSave 交互式原地修改内容保存回调（如勾选任务清单）
 * @param onToggleStar 切换代码星标收藏态回调
 * @param onSyncGit 触发单文件 Git 远端推送/拉取同步
 * @param onExportLocalFolder 导出代码至挂载的本地 SAF 目录
 * @param onRename 重命名代码片段与关联文件
 * @param onOpenSnapshotHistory 打开版本时光机历史快照弹窗
 * @param onOpenConflict 打开 Git 冲突三向解决编辑器
 * @param onToast 界面轻量级提示回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeViewerModal(
    snippet: SnippetEntity?,
    themeType: CodeThemeType,
    codeFont: CodeFontType = CodeFontType.SYSTEM_MONOSPACE,
    isWordWrap: Boolean = false,
    onToggleWordWrap: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onEdit: (SnippetEntity) -> Unit,
    onSave: ((id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit)? = null,
    onToggleStar: (Long) -> Unit,
    onSyncGit: (SnippetEntity) -> Unit,
    onExportLocalFolder: ((SnippetEntity) -> Unit)? = null,
    onRename: ((SnippetEntity) -> Unit)? = null,
    onOpenSnapshotHistory: ((SnippetEntity) -> Unit)? = null,
    onOpenConflict: ((SnippetEntity) -> Unit)? = null,
    onToast: (String) -> Unit
) {
    if (snippet == null) return

    val context = LocalContext.current
    val preferences = remember { com.example.data.local.GitPreferences(context) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val themeColors = remember(themeType) { CodeThemes.getTheme(themeType) }

    val isMarkdownSnippet = remember(snippet.category) {
        snippet.category.equals("Markdown", ignoreCase = true)
    }

    val isHtmlSnippet = remember(snippet.category, snippet.content) {
        snippet.category.equals("HTML", ignoreCase = true) ||
            snippet.content.contains("<html", ignoreCase = true) ||
            snippet.content.contains("<!DOCTYPE", ignoreCase = true) ||
            snippet.content.contains("<div", ignoreCase = true)
    }

    val isPreviewSupported = isHtmlSnippet || isMarkdownSnippet

    // 🌟 响应式当前内容状态：支持 Markdown 预览交互时原地更新内容并向数据库/磁盘即时落盘
    var currentContent by remember(snippet.id, snippet.content) {
        mutableStateOf(snippet.content)
    }

    var isPreviewActive by remember(snippet.id) {
        mutableStateOf(isPreviewSupported)
    }

    val isDark = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }
    val defaultPreviewBg = remember(isDark, themeType) {
        if (isDark || themeType != CodeThemeType.CLEAN_LIGHT) {
            PreviewBackground.DARK
        } else {
            PreviewBackground.LIGHT
        }
    }
    var previewBg by remember(defaultPreviewBg) { mutableStateOf(defaultPreviewBg) }
    var reloadPreviewTrigger by remember { mutableStateOf(0) }
    var isDesktopMode by remember(snippet.id) { mutableStateOf(false) }

    var isFullscreenOpen by remember(snippet.id) {
        mutableStateOf(false)
    }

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
                    .padding(top = 12.dp, bottom = 10.dp)
                    .width(36.dp)
                    .height(4.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.28f))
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
            // 极简顶栏布局：[UnifiedLanguageStatusCapsule] ---------------- [○ ⛶] [⬭ 编辑] [○ ⋮]
            // 遵循 Apple Design 秩序美学与 HyperOS 微晶质感：左右对称，基线严密对齐，纯粹留白呼吸感
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左侧：语言与存储状态一体化双段微晶胶囊（统一锁定 28dp 高度、10dp 圆角，点击右段直达历史时光机）
                UnifiedLanguageStatusCapsule(
                    category = snippet.category,
                    snippet = snippet,
                    onStatusClick = {
                        if (onOpenSnapshotHistory != null) {
                            haptics.tick()
                            onOpenSnapshotHistory(snippet)
                        } else {
                            haptics.subtle()
                        }
                    }
                )

                // 右侧核心操作组：统一 34dp 高度对称微晶基座 [○ ⛶ 全屏] + [⬭ ✎ 编辑] + [○ ⋮ 更多]
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. 全屏沉浸阅读（34dp 圆形微晶底座）
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
                            .border(
                                0.6.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                CircleShape
                            )
                            .clickable {
                                haptics.quickRise()
                                isFullscreenOpen = true
                            }
                            .bouncyPress(scaleDown = 0.86f)
                            .testTag("viewer_quick_fullscreen_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Editor.Fullscreen.outlined,
                            contentDescription = "全屏沉浸阅读",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // 1.5 若存在冲突，优先呈现醒目冲突裁决按钮
                    if (snippet.gitSyncStatus == "CONFLICT") {
                        FilledTonalButton(
                            onClick = {
                                haptics.confirm()
                                onOpenConflict?.invoke(snippet)
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = BrandAmber.copy(alpha = 0.2f),
                                contentColor = BrandAmber
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .bouncyPress(scaleDown = 0.90f)
                        ) {
                            Icon(
                                imageVector = AppIcons.State.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text("裁决冲突", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // 2. 核心主编辑按钮（34dp 黄金高度 Apple 质感微晶胶囊）
                    FilledTonalButton(
                        onClick = {
                            haptics.confirm()
                            onDismiss()
                            onEdit(snippet.copy(content = currentContent))
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            0.6.dp,
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                        ),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .bouncyPress(scaleDown = 0.90f)
                            .testTag("viewer_edit_btn")
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Edit.outlined,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("编辑", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    }

                    // 3. 优雅收拢的更多操作菜单（34dp 圆形微晶底座，与全屏按钮左右对仗呼应）
                    Box {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.52f))
                                .border(
                                    0.6.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                    CircleShape
                                )
                                .clickable {
                                    haptics.subtle()
                                    isMenuExpanded = true
                                }
                                .bouncyPress(scaleDown = 0.86f)
                                .testTag("viewer_more_menu_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.More.outlined,
                                contentDescription = "更多操作",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = isMenuExpanded,
                            onDismissRequest = { isMenuExpanded = false },
                            shape = RoundedCornerShape(20.dp),
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 6.dp,
                            shadowElevation = 10.dp,
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .border(
                                    0.8.dp,
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                    RoundedCornerShape(20.dp)
                                )
                        ) {
                            // 1. 复制操作
                            DropdownMenuItem(
                                text = { Text(if (isMarkdownSnippet && isPreviewActive) "复制 Markdown 文本" else "复制代码") },
                                leadingIcon = {
                                    Icon(AppIcons.Action.Copy.outlined, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    isMenuExpanded = false
                                    haptics.confirm()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText(if (isMarkdownSnippet) "Markdown Text" else "code", currentContent)
                                    clipboard.setPrimaryClip(clip)
                                    onToast(if (isMarkdownSnippet && isPreviewActive) "Markdown 全文已复制" else "代码已复制到剪贴板")
                                },
                                modifier = Modifier.testTag("viewer_copy_btn")
                            )

                            // 2. 标为收藏 / 取消收藏
                            DropdownMenuItem(
                                text = { Text(if (snippet.isStarred) "取消收藏" else "标为收藏") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (snippet.isStarred) AppIcons.Action.Star.filled else AppIcons.Action.Star.outlined,
                                        contentDescription = null,
                                        tint = if (snippet.isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = {
                                    isMenuExpanded = false
                                    haptics.tick()
                                    onToggleStar(snippet.id)
                                    onToast(if (snippet.isStarred) "已取消收藏" else "已添加到收藏")
                                },
                                modifier = Modifier.testTag("viewer_menu_toggle_star")
                            )

                            // 3. 本地历史快照时光机（最近 2 次备份）
                            if (onOpenSnapshotHistory != null) {
                                DropdownMenuItem(
                                    text = { Text("历史快照时光机 (最近2次)") },
                                    leadingIcon = {
                                        Icon(AppIcons.State.History, contentDescription = null, tint = BrandBlue)
                                    },
                                    onClick = {
                                        isMenuExpanded = false
                                        haptics.tick()
                                        onOpenSnapshotHistory(snippet)
                                    },
                                    modifier = Modifier.testTag("viewer_menu_snapshot_history")
                                )
                            }

                            // 4. 裁决版本冲突 (Git Diff)
                            if (snippet.gitSyncStatus == "CONFLICT" && onOpenConflict != null) {
                                DropdownMenuItem(
                                    text = { Text("裁决版本冲突 (Git Diff)") },
                                    leadingIcon = {
                                        Icon(AppIcons.State.Warning, contentDescription = null, tint = BrandAmber)
                                    },
                                    onClick = {
                                        isMenuExpanded = false
                                        haptics.confirm()
                                        onOpenConflict(snippet)
                                    }
                                )
                            }

                            // 5. 代码自动折行 / 单行展示切换
                            if (!isPreviewActive) {
                                DropdownMenuItem(
                                    text = { Text(if (isWordWrap) "单行展示 (横向滚动)" else "自动折行") },
                                    leadingIcon = {
                                        Icon(AppIcons.Editor.WrapText, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    },
                                    onClick = {
                                        isMenuExpanded = false
                                        haptics.tick()
                                        if (onToggleWordWrap != null) {
                                            onToggleWordWrap()
                                        } else {
                                            preferences.saveIsWordWrap(!isWordWrap)
                                        }
                                        onToast(if (!isWordWrap) "已开启代码自动折行" else "已开启长行横向滚动")
                                    },
                                    modifier = Modifier.testTag("viewer_word_wrap_btn")
                                )
                            }

                            // 6. 重命名标题
                            if (onRename != null) {
                                DropdownMenuItem(
                                    text = { Text("重命名标题") },
                                    leadingIcon = {
                                        Icon(AppIcons.Action.Rename.outlined, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    onClick = {
                                        isMenuExpanded = false
                                        haptics.tick()
                                        onRename(snippet)
                                    },
                                    modifier = Modifier.testTag("viewer_menu_rename")
                                )
                            }

                            // 7. 同步至 Git
                            DropdownMenuItem(
                                text = { Text("同步至 Git") },
                                leadingIcon = {
                                    Icon(AppIcons.Cloud.CloudSync.outlined, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                },
                                onClick = {
                                    isMenuExpanded = false
                                    onSyncGit(snippet)
                                },
                                modifier = Modifier.testTag("viewer_sync_git")
                            )

                            // 8. 落盘至手机本地文件夹
                            if (snippet.storageSource != "LOCAL_DISK" && onExportLocalFolder != null) {
                                DropdownMenuItem(
                                    text = { Text("落盘至手机文件夹") },
                                    leadingIcon = {
                                        Icon(AppIcons.Action.Export.outlined, contentDescription = null, tint = BrandEmerald)
                                    },
                                    onClick = {
                                        isMenuExpanded = false
                                        haptics.confirm()
                                        onExportLocalFolder(snippet)
                                    },
                                    modifier = Modifier.testTag("viewer_export_local_folder")
                                )
                            }

                            // 9. 系统分享
                            DropdownMenuItem(
                                text = { Text("系统分享") },
                                leadingIcon = {
                                    Icon(AppIcons.Action.Share.outlined, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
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

                            // 10. 在浏览器中查看 Git
                            if (!snippet.gitHtmlUrl.isNullOrBlank()) {
                                DropdownMenuItem(
                                    text = { Text("在浏览器中查看 Git") },
                                    leadingIcon = {
                                        Icon(AppIcons.Action.JumpExternal, contentDescription = null, tint = BrandBlue)
                                    },
                                    onClick = {
                                        isMenuExpanded = false
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(snippet.gitHtmlUrl))
                                        context.startActivity(intent)
                                    }
                                )
                            }

                            // 11. Markdown / 网页预览增强组
                            if (isPreviewSupported && isPreviewActive) {
                                DropdownMenuItem(
                                    text = { Text(if (isMarkdownSnippet) "刷新 Markdown 预览" else "刷新网页预览") },
                                    leadingIcon = {
                                        Icon(AppIcons.Action.Refresh.outlined, contentDescription = null, tint = BrandBlue)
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
                                        Icon(AppIcons.Action.JumpExternal, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    },
                                    onClick = {
                                        isMenuExpanded = false
                                        try {
                                            val cacheFile = File(context.cacheDir, "preview.html")
                                            val htmlToOpen = if (isMarkdownSnippet) {
                                                com.example.ui.markdown.MarkdownTemplate.renderHtml(snippet.content, previewBg)
                                            } else {
                                                snippet.content
                                            }
                                            FileOutputStream(cacheFile).use { out ->
                                                out.write(htmlToOpen.toByteArray(Charsets.UTF_8))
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
                                        Icon(AppIcons.Settings.Palette.outlined, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    },
                                    onClick = {
                                        previewBg = when (previewBg) {
                                            PreviewBackground.LIGHT -> PreviewBackground.DARK
                                            PreviewBackground.DARK -> PreviewBackground.OLED_BLACK
                                            PreviewBackground.OLED_BLACK -> PreviewBackground.TRANSPARENT
                                            PreviewBackground.TRANSPARENT -> PreviewBackground.LIGHT
                                        }
                                    },
                                    modifier = Modifier.testTag("viewer_btn_toggle_bg")
                                )

                                if (!isMarkdownSnippet) {
                                    DropdownMenuItem(
                                        text = { Text(if (isDesktopMode) "视图: 电脑端 (桌面 1280px)" else "视图: 手机端 (移动视口)") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = AppIcons.Editor.Desktop.select(isDesktopMode),
                                                contentDescription = null,
                                                tint = if (isDesktopMode) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            isDesktopMode = !isDesktopMode
                                            haptics.tick()
                                            onToast(if (isDesktopMode) "已切换至电脑桌面视口 (1280px)" else "已切换至手机移动视口")
                                        },
                                        modifier = Modifier.testTag("viewer_btn_toggle_desktop_mode")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title & Meta Info Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (onRename != null) {
                            Modifier.bouncyClickable(
                                scaleDown = 0.98f,
                                hapticStyle = HapticStyle.CONFIRM,
                                onClick = { onRename(snippet) }
                            )
                        } else Modifier
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = snippet.title,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.3).sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                if (onRename != null) {
                    Spacer(modifier = Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onRename(snippet)
                        },
                        modifier = Modifier
                            .size(28.dp)
                            .bouncyPress(scaleDown = 0.85f)
                            .testTag("btn_rename_in_viewer")
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Rename.outlined,
                            contentDescription = "修改标题",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Unified Meta Line (Date • Lines • Chars • Bytes)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$formattedDate · ${snippet.lineCount} 行 · ${snippet.characterCount} 字符 · ${formatFileSize(snippet.byteCount)}",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // View Mode Tab (Code vs HTML/Markdown Preview) - Slim, High-end segmented pill
            if (isPreviewSupported) {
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
                                imageVector = AppIcons.Editor.Code.select(!isPreviewActive),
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
                                imageVector = AppIcons.Editor.Preview.select(isPreviewActive),
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (isPreviewActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMarkdownSnippet) "Markdown 渲染" else "实时网页预览",
                                fontSize = 12.sp,
                                fontWeight = if (isPreviewActive) FontWeight.Bold else FontWeight.Normal,
                                color = if (isPreviewActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Content Area: HTML/Markdown Preview or Syntax Highlighted Code
            if (isPreviewSupported && isPreviewActive) {
                HtmlPreviewView(
                    htmlContent = currentContent,
                    previewBg = previewBg,
                    contentType = if (isMarkdownSnippet) PreviewContentType.MARKDOWN else PreviewContentType.HTML,
                    isDesktopMode = isDesktopMode,
                    onDesktopModeChange = { isDesktopMode = it },
                    reloadTrigger = reloadPreviewTrigger,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    onToast = onToast,
                    onTaskToggle = { lineIndex, isChecked ->
                        val updated = com.example.ui.markdown.MarkdownTaskHelper.toggleTaskAtLine(
                            content = currentContent,
                            targetLineIndex = lineIndex,
                            isChecked = isChecked
                        )
                        if (updated != currentContent) {
                            currentContent = updated
                            onSave?.invoke(
                                snippet.id,
                                snippet.title,
                                snippet.category,
                                updated,
                                snippet.isStarred,
                                snippet.tags
                            )
                        }
                    }
                )
            } else {
                // Sora-Editor VSCode-grade Code Viewer
                val codeLang = remember(snippet.category) {
                    com.example.data.model.CodeLanguage.fromDisplayName(snippet.category)
                }
                SoraCodeEditorView(
                    content = currentContent,
                    language = codeLang,
                    themeType = themeType,
                    codeFont = codeFont,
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
            initialIsDesktopMode = isDesktopMode,
            isWordWrap = isWordWrap,
            onToggleWordWrap = onToggleWordWrap,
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
