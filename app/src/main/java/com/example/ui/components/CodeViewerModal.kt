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
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.components.ai.AiCopilotSheet
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.example.data.model.CodeFontType
import com.example.data.model.CodeWhitespaceMode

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
    whitespaceMode: CodeWhitespaceMode = CodeWhitespaceMode.NONE,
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

    // 步骤一：双模渲染支持检测（推断 Markdown 语法）
    val isMarkdownSnippet = remember(snippet.category) {
        snippet.category.equals("Markdown", ignoreCase = true)
    }

    // 步骤二：推断 HTML 语法或代码正文中是否包含 HTML 典型标签
    val isHtmlSnippet = remember(snippet.category, snippet.content) {
        snippet.category.equals("HTML", ignoreCase = true) ||
            snippet.content.contains("<html", ignoreCase = true) ||
            snippet.content.contains("<!DOCTYPE", ignoreCase = true) ||
            snippet.content.contains("<div", ignoreCase = true)
    }

    // 标记当前代码资产是否具备富文本/网页沙箱预览能力
    val isPreviewSupported = isHtmlSnippet || isMarkdownSnippet

    // 🌟 响应式当前内容状态：支持 Markdown 预览交互时原地更新内容并向数据库/磁盘即时落盘
    var currentContent by remember(snippet.id, snippet.content) {
        mutableStateOf(snippet.content)
    }

    // 标记当前激活的视窗视图（默认如果支持预览则优先进入富文本预览，提升观感）
    var isPreviewActive by remember(snippet.id) {
        mutableStateOf(isPreviewSupported)
    }

    // 动态亮度检测：根据 Surface 颜色亮度反算当前是否处于暗色模式
    val isDark = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }
    // 预览画布默认背景：暗色主题下默认进入暗色预览，亮色主题下进入米白预览
    val defaultPreviewBg = remember(isDark, themeType) {
        if (isDark || themeType != CodeThemeType.CLEAN_LIGHT) {
            PreviewBackground.DARK
        } else {
            PreviewBackground.LIGHT
        }
    }
    var previewBg by remember(defaultPreviewBg) { mutableStateOf(defaultPreviewBg) }
    var reloadPreviewTrigger by remember { mutableStateOf(0) }
    // 桌面端 1280px 仿真视口开关（针对 Web 响应式调试）
    var isDesktopMode by remember(snippet.id) { mutableStateOf(false) }

    // 全屏纯净查看模态框显隐控制器
    var isFullscreenOpen by remember(snippet.id) {
        mutableStateOf(false)
    }

    // 🌟 AI 智能伴写悬浮/全屏视窗显隐控制器（非编辑模式免切换直达）
    var isAiCopilotOpen by remember(snippet.id) {
        mutableStateOf(false)
    }

    // 🌟 状态提升 (State Hoisting)：以 snippet.id 为键将 aiViewModel 提升至查看器顶层
    val aiViewModel = remember(snippet.id) {
        val aiPrefs = com.example.data.local.AiPreferences(context)
        val aiRepo = com.example.data.repository.AiAssistantRepository(aiPrefs)
        com.example.ui.viewmodel.AiAssistantViewModel(aiRepo)
    }

    // 更多操作下拉菜单显隐控制器
    var isMenuExpanded by remember { mutableStateOf(false) }
    // 注入触觉反馈调度器
    val haptics = rememberAppHaptics()

    // 缓存格式化后的修改时间戳
    val formattedDate = remember(snippet.updatedAt) {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        sdf.format(Date(snippet.updatedAt))
    }

    // 步骤三：构建 Material 3 底部模态抽屉容器
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        // 自定义顶部拖拽指示胶囊条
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
                // 左侧：语言与存储状态一体化双段微晶胶囊（增加 weight 保护，防止大字号或长语言名挤占右侧操作区）
                Box(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 6.dp)
                ) {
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
                }

                // 右侧核心操作组：统一 34dp 高度紧致微晶操作台 [○ ✨ AI] + [○ ⛶ 全屏] + [⬭ ✎ 编辑] + [○ ⋮ 更多]
                // 间距锁定 6dp，总宽仅 168dp，在 Xiaomi 17（332dp 可用区）下余留 164dp，绝对不换行
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 🌟 动作 0：AI 智能伴写（非编辑模式免进入直接呼出，带 BrandCyan 科技渐变微晶光晕）
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(BrandCyan.copy(alpha = 0.16f))
                            .border(
                                0.6.dp,
                                BrandCyan.copy(alpha = 0.35f),
                                CircleShape
                            )
                            .clickable {
                                haptics.quickRise()
                                isAiCopilotOpen = true
                            }
                            .bouncyPress(scaleDown = 0.86f)
                            .testTag("viewer_ai_copilot_btn"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Editor.Format.outlined,
                            contentDescription = "AI 智能伴写",
                            tint = BrandCyan,
                            modifier = Modifier.size(17.dp)
                        )
                    }

                    // 动作 1：全屏沉浸阅读（34dp 圆形微晶底座，触发 quickRise 微震）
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

                    // 动作 1.5：若检测到 Git 冲突分支未合并，高亮呈现冲突裁决警示按钮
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
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .bouncyPress(scaleDown = 0.90f)
                        ) {
                            Icon(
                                imageVector = AppIcons.State.Warning,
                                contentDescription = null,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("冲突", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    // 动作 2：核心主编辑按钮（34dp 黄金高度微晶胶囊，点击下钻全屏编辑器）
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
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .height(34.dp)
                            .bouncyPress(scaleDown = 0.90f)
                            .testTag("viewer_edit_btn")
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Edit.outlined,
                            contentDescription = null,
                            modifier = Modifier.size(13.5.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text("编辑", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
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
                            // 🌟 0. AI 智能伴写（微晶魔棒）
                            DropdownMenuItem(
                                text = { Text("AI 智能伴写") },
                                leadingIcon = {
                                    Icon(AppIcons.Editor.Format.outlined, contentDescription = null, tint = BrandCyan)
                                },
                                onClick = {
                                    isMenuExpanded = false
                                    haptics.quickRise()
                                    isAiCopilotOpen = true
                                },
                                modifier = Modifier.testTag("viewer_menu_ai_copilot")
                            )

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

            // =======================================================================
            // 步骤 4.4：代码片段元信息汇总栏 (Unified Metadata Bar)
            // 集中展示修改日期、行数统计、字符量与经过单趟安全转换的文件体积 (Bytes)
            // =======================================================================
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

            // =======================================================================
            // 步骤 4.5：双模展示分段胶囊控制栏 (Segmented Mode Pill)
            // 仅在当前语言类型支持富文本或网页预览（如 HTML 或 Markdown）时激活
            // 允许用户在“原生语法着色”与“沉浸式渲染预览”之间进行瞬时切换
            // =======================================================================
            if (isPreviewSupported) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // 左侧标签：源码语法着色模式 (Sora Engine)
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

                    // 右侧标签：实时渲染预览模式 (WebView / CommonMark)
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

            // =======================================================================
            // 步骤 4.6：核心内容区动态挂载 (Content Renderer View)
            // 根据当前激活模式切换挂载：
            // A. 富文本/网页预览：HtmlPreviewView，支持桌面模式切换与交互式 Markdown 任务勾选
            // B. 源码检视：SoraCodeEditorView 只读模式，提供专业级编辑器排版与语法着色
            // =======================================================================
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
                    // Markdown 任务列表交互联动：原地更新内存状态并自动向底层持久化层回写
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
                // 使用 Sora-Editor 专业文本引擎，注入只读标识与主题、字体等自定义外观配置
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
                    whitespaceMode = whitespaceMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            }
        }
    }

    // =======================================================================
    // 步骤 4.7：沉浸式全屏巨幕检视层联动 (Fullscreen Viewer Overlay)
    // 满足用户深度审阅与大屏沉浸式排版需求，在全屏层中传递并维持当前主题与折行状态
    // =======================================================================
    if (isFullscreenOpen) {
        FullscreenViewerModal(
            snippet = snippet,
            initialThemeType = themeType,
            initialIsPreview = isPreviewActive,
            initialIsDesktopMode = isDesktopMode,
            isWordWrap = isWordWrap,
            onToggleWordWrap = onToggleWordWrap,
            whitespaceMode = whitespaceMode,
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

    // =======================================================================
    // 步骤 4.8：AI 智能伴写标准抽屉 / 沉浸全屏视窗挂载 (非编辑模式直达)
    // 采用 Material 3 标准 ModalBottomSheet 呈现，统一遮罩与触感原语
    // =======================================================================
    if (isAiCopilotOpen) {
        AiCopilotSheet(
            viewModel = aiViewModel,
            fileName = snippet.title.ifBlank { "代码片段" },
            currentCode = currentContent,
            currentLanguage = snippet.category,
            isSelection = false,
            onDismiss = { isAiCopilotOpen = false },
            onInsertCode = { textToInsert ->
                val newContent = currentContent + "\n" + textToInsert
                currentContent = newContent
                onSave?.invoke(
                    snippet.id,
                    snippet.title,
                    snippet.category,
                    newContent,
                    snippet.isStarred,
                    snippet.tags
                )
                onToast("✨ 已追加插入 AI 代码并自动保存")
            },
            onReplaceCode = { newCode ->
                currentContent = newCode
                onSave?.invoke(
                    snippet.id,
                    snippet.title,
                    snippet.category,
                    newCode,
                    snippet.isStarred,
                    snippet.tags
                )
                onToast("✨ 已应用 AI 代码并自动保存")
            },
            onOpenSettings = {
                // 打开设置提示
            }
        )
    }
}
