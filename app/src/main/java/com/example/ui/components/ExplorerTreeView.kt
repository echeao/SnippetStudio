package com.example.ui.components

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FolderLayoutMode
import com.example.data.model.ModernFolderStyle
import com.example.data.model.SnippetEntity
import com.example.ui.components.icon.AppIcons
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandRose
import com.example.ui.theme.CardShapeLarge
import com.example.ui.theme.CardShapeMedium
import com.example.ui.theme.CardShapePill
import com.example.ui.theme.CardShapeSmall
import com.example.ui.theme.SoftAmbientShadowWarm
import com.example.ui.theme.SoftSpotShadowWarm
import com.example.ui.theme.tactileCardSurface
import com.example.ui.theme.withTabularNumbers
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import com.example.ui.viewmodel.SnippetUiState
import com.example.ui.viewmodel.SortOption

/**
 * 极客资源管理器树形平铺节点定义
 */
sealed interface ExplorerTreeNode {
    val id: String
    val depth: Int

    /**
     * 文件夹树节点
     */
    data class Folder(
        val fullPath: String,
        val displayName: String,
        override val depth: Int,
        val isExpanded: Boolean,
        val snippetCount: Int,
        override val id: String = "tree_folder_$fullPath"
    ) : ExplorerTreeNode

    /**
     * 代码片段叶子节点
     */
    data class Snippet(
        val snippet: SnippetEntity,
        override val depth: Int,
        override val id: String = "tree_snippet_${snippet.id}"
    ) : ExplorerTreeNode

    /**
     * 空文件夹展开轻量占位节点（正向视觉反馈，杜绝空洞）
     */
    data class EmptyFolderPlaceholder(
        val parentPath: String,
        override val depth: Int,
        override val id: String = "tree_empty_placeholder_$parentPath"
    ) : ExplorerTreeNode
}

/**
 * 全屏极客资源管理器 Bento 树形视图 (ExplorerTreeView)
 *
 * 本次 8 大核心 Bug 全量自愈与体验跃升：
 * 1. 【修复 Bug 1】树形对齐阶梯几何修复：子项徽标严密推移至 36dp，垂直导线纵向贯穿充满行高，消除反向凸出与悬空碎线；
 * 2. 【修复 Bug 2】释放标题横向宽度：优化右侧标签与按钮排版，中长标题不再被过早裁切；
 * 3. 【修复 Bug 3】消除右上角重复死按钮：移除冗余的紧凑按钮，布局按钮换装专用分支树图标并接入 3 模式切换弹窗；
 * 4. 【修复 Bug 4 & 5】展开/收起全部死锁与原子化重构：纳管根目录 ""，接入原生 expandAllFolders/collapseAllFolders 消除竞态；
 * 5. 【修复 Bug 6】搜索/标签过滤智能穿透：检索状态下自动展开所有命中代码的祖先文件夹，消除隐形吞噬；
 * 6. 【修复 Bug 7】文案数据认知自愈：优化无子目录但有根目录时的文案为“根目录”，杜绝“0个目录却有目录卡片”；
 * 7. 【修复 Bug 8】彻底拔除 1px 灰色生硬描边：全面贯彻 AppCardSurface.kt 晨曦暖阴影与 demo.html #0F172A 高清字阶。
 */
@Composable
fun ExplorerTreeView(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onSnippetClick: (SnippetEntity) -> Unit,
    onToggleStar: (Long) -> Unit,
    onDeleteSnippet: (SnippetEntity) -> Unit,
    onRenameSnippet: (SnippetEntity) -> Unit,
    onMoveSnippetToFolder: (SnippetEntity) -> Unit,
    onToggleFolderExpansion: (String) -> Unit,
    onCreateFolder: () -> Unit,
    onRenameFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit,
    onNewSnippetClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    contentPadding: PaddingValues,
    listState: LazyListState = rememberLazyListState(),
    onToggleThemeMode: () -> Unit = {},
    onToggleFolderLayoutMode: () -> Unit = {},
    onSetFolderLayoutMode: (FolderLayoutMode) -> Unit = {},
    onSetModernFolderStyle: (ModernFolderStyle) -> Unit = {},
    onFilterSelect: (String) -> Unit = {},
    onSortSelect: (SortOption) -> Unit = {},
    onExpandAllFolders: (List<String>) -> Unit = {},
    onCollapseAllFolders: () -> Unit = {},
    showHeader: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val isScrolling = listState.isScrollInProgress
    var isSortMenuOpen by remember { mutableStateOf(false) }
    var isLayoutMenuOpen by remember { mutableStateOf(false) }

    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    // 🌟 方案 A 黄金视口充满算法：扣除顶部状态栏、标题、分段器与底部悬浮 DockBar 后，计算出树形工作台的保底充满高度
    val minCanvasHeight = remember(screenHeight, showHeader) {
        if (showHeader) 360.dp else (screenHeight - 165.dp).coerceAtLeast(420.dp)
    }

    // 🌟 核心性能与体验调优：解决树形视图搜索框受异步防抖流冲刷导致的光标跳开头与退格卡顿
    // 本地维护 TextFieldValue 驱动 IME 与即时交互，保证 Selection 光标完全受用户指尖与输入法控制
    var searchTextFieldValue by remember {
        mutableStateOf(TextFieldValue(text = uiState.searchQuery, selection = TextRange(uiState.searchQuery.length)))
    }

    // 当外部代码或重置事件改变搜索词时进行防御性同步
    LaunchedEffect(uiState.searchQuery) {
        if (uiState.searchQuery != searchTextFieldValue.text) {
            searchTextFieldValue = TextFieldValue(
                text = uiState.searchQuery,
                selection = TextRange(uiState.searchQuery.length)
            )
        }
    }

    // 过滤选项列表
    val filterOptions = remember {
        listOf(
            "all" to "全部",
            "favorite" to "★ 仅收藏",
            "synced" to "Git 已同步",
            "Markdown" to "Markdown",
            "JavaScript" to "JavaScript",
            "Kotlin" to "Kotlin",
            "Java" to "Java",
            "HTML" to "HTML",
            "Python" to "Python",
            "Prompt" to "Prompt",
            "SQL" to "SQL",
            "JSON" to "JSON",
            "CSS" to "CSS",
            "Rust" to "Rust",
            "Go" to "Go"
        )
    }

    // 🌟 1. 全路径穿透提取集合（涵盖所有子目录层级）
    val allTreeFolderPaths = remember(uiState.filteredSnippets, uiState.allFolders) {
        val set = LinkedHashSet<String>()
        val rawPaths = (uiState.allFolders + uiState.filteredSnippets.map { it.normalizedFolderPath })
        rawPaths.forEach { raw ->
            val norm = raw.trim().replace('\\', '/').trim('/')
            if (norm.isNotBlank()) {
                val segments = norm.split('/')
                var current = ""
                for (segment in segments) {
                    current = if (current.isEmpty()) segment else "$current/$segment"
                    set.add(current)
                }
            }
        }
        set.toList().sorted()
    }

    // 🌟 2. 检查是否有根目录未归档代码
    val hasRootSnippets = remember(uiState.filteredSnippets) {
        uiState.filteredSnippets.any { it.normalizedFolderPath.isBlank() }
    }

    // 🌟 3. 【修复 Bug 4】纳管全部有效目录集合（若包含未归档代码，则必须纳入根目录 ""）
    val allTargetFolderPaths = remember(allTreeFolderPaths, hasRootSnippets) {
        val list = if (hasRootSnippets) (allTreeFolderPaths + "") else allTreeFolderPaths
        list.distinct()
    }

    // 🌟 4. 【修复 Bug 6】搜索/过滤智能穿透：检索模式下自动将包含命中项的父目录加入有效展开集
    val isFilterActive = remember(uiState.searchQuery, uiState.selectedFilterTag) {
        uiState.searchQuery.isNotBlank() || !uiState.selectedFilterTag.equals("all", ignoreCase = true)
    }

    val matchingFolderPaths = remember(uiState.filteredSnippets, isFilterActive) {
        if (!isFilterActive) {
            emptySet()
        } else {
            val set = LinkedHashSet<String>()
            uiState.filteredSnippets.forEach { snippet ->
                val norm = snippet.normalizedFolderPath
                set.add(norm)
                if (norm.isNotBlank()) {
                    val segments = norm.split('/')
                    var cur = ""
                    for (seg in segments) {
                        cur = if (cur.isEmpty()) seg else "$cur/$seg"
                        set.add(cur)
                    }
                }
            }
            set
        }
    }

    val effectiveExpandedFolders = remember(uiState.expandedFolders, isFilterActive, matchingFolderPaths) {
        if (isFilterActive) {
            uiState.expandedFolders + matchingFolderPaths
        } else {
            uiState.expandedFolders
        }
    }

    // 🌟 5. 树形结构展平算法（基于智能穿透后的展开集合计算）
    val visibleNodes = remember(
        uiState.filteredSnippets,
        uiState.allFolders,
        effectiveExpandedFolders
    ) {
        buildFlattenedTree(
            snippets = uiState.filteredSnippets,
            folders = uiState.allFolders,
            expandedFolders = effectiveExpandedFolders
        )
    }

    val totalFoldersCount = remember(allTreeFolderPaths) { allTreeFolderPaths.size }
    val totalSnippetsCount = remember(uiState.filteredSnippets) { uiState.filteredSnippets.size }

    // 🌟 6. 【修复 Bug 4 & 状态死锁】按当前实际视图范围动态确定目标文件夹集合
    val currentTargetFolders = remember(isFilterActive, matchingFolderPaths, allTargetFolderPaths) {
        if (isFilterActive) {
            matchingFolderPaths.toList()
        } else {
            allTargetFolderPaths
        }
    }
    val isAllExpanded = remember(effectiveExpandedFolders, currentTargetFolders) {
        currentTargetFolders.isNotEmpty() && currentTargetFolders.all { effectiveExpandedFolders.contains(it) }
    }

    // 🌟 7. 【修复 Bug 7 & 虚假目录数】搜索/过滤模式下精确感知真实命中目录数，杜绝“显示2个却只看得到1个”
    val effectiveFoldersCount = remember(isFilterActive, matchingFolderPaths, totalFoldersCount) {
        if (isFilterActive) {
            matchingFolderPaths.filter { it.isNotBlank() }.size
        } else {
            totalFoldersCount
        }
    }
    val visibleTopFoldersCount = remember(effectiveFoldersCount, hasRootSnippets) {
        effectiveFoldersCount + (if (hasRootSnippets) 1 else 0)
    }
    val folderCountLabel = remember(visibleTopFoldersCount, hasRootSnippets) {
        when {
            visibleTopFoldersCount == 0 -> "空目录"
            visibleTopFoldersCount == 1 && hasRootSnippets -> "根目录"
            else -> "$visibleTopFoldersCount 个目录"
        }
    }

    // 🌟 8. 【修复 Bug 2 & 3】动态感知搜索/过滤状态与等宽数字：杜绝大标题与底部统计卡片片段数认知割裂
    val snippetCountSummary = remember(isFilterActive, totalSnippetsCount, uiState.snippets.size) {
        if (isFilterActive) "已筛选 $totalSnippetsCount / ${uiState.snippets.size} 个片段"
        else "共 $totalSnippetsCount 个片段"
    }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("explorer_tree_view")
    ) {
        // =========================================================
        // 1. 统一大标题 Header 与搜索岛 (受 showHeader 统一调度)
        // =========================================================
        if (showHeader) {
            item(key = "tree_main_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 10.dp)
                    ) {
                        Text(
                            text = "文件仓库",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            letterSpacing = (-0.5).sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "$snippetCountSummary · 资源树 · $folderCountLabel",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = LocalTextStyle.current.withTabularNumbers(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 🌟 按钮 1：布局模式选择器（换装专属树形图标 + 下拉菜单，消除双三横线撞车）
                        Box {
                            FilledIconButton(
                                onClick = { isLayoutMenuOpen = true },
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = BrandBlue
                                ),
                                modifier = Modifier
                                    .size(40.dp)
                                    .bouncyPress(scaleDown = 0.88f)
                                    .testTag("btn_tree_toggle_layout_mode")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.CreateFolder.outlined,
                                    contentDescription = "切换文件夹排布模式",
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = isLayoutMenuOpen,
                                onDismissRequest = { isLayoutMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "手风琴折叠列表",
                                            fontWeight = FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            AppIcons.Action.TableRows.outlined,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isLayoutMenuOpen = false
                                        onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                                        onSetModernFolderStyle(ModernFolderStyle.ACCORDION)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "双层画廊大卡片",
                                            fontWeight = FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            AppIcons.Nav.Dashboard.outlined,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isLayoutMenuOpen = false
                                        onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                                        onSetModernFolderStyle(ModernFolderStyle.GALLERY)
                                    }
                                )
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "极客资源管理器树",
                                            fontWeight = FontWeight.Bold,
                                            color = BrandBlue
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            AppIcons.Action.CreateFolder.outlined,
                                            contentDescription = null,
                                            tint = BrandBlue,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isLayoutMenuOpen = false
                                    }
                                )
                            }
                        }

                        // 🌟 排序菜单按钮
                        Box {
                            FilledIconButton(
                                onClick = { isSortMenuOpen = true },
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier
                                    .size(40.dp)
                                    .bouncyPress(scaleDown = 0.88f)
                                    .testTag("btn_tree_toggle_sort")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.Sort,
                                    contentDescription = "排序",
                                    modifier = Modifier.size(19.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = isSortMenuOpen,
                                onDismissRequest = { isSortMenuOpen = false }
                            ) {
                                SortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.displayName,
                                                fontWeight = if (uiState.sortOption == option) FontWeight.Bold else FontWeight.Normal,
                                                color = if (uiState.sortOption == option) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            onSortSelect(option)
                                            isSortMenuOpen = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. 晨曦白瓷触感搜索岛
            item(key = "tree_search_island") {
                Surface(
                    shape = CardShapeSmall,
                    color = Color.Transparent,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .tactileCardSurface(
                            isDark = isDarkTheme,
                            shape = CardShapeSmall,
                            elevation = 3.dp
                        )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Search,
                            contentDescription = "搜索",
                            tint = if (searchTextFieldValue.text.isNotEmpty()) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = 0.7f
                            ),
                            modifier = Modifier.size(20.dp)
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        BasicTextField(
                            value = searchTextFieldValue,
                            onValueChange = { newValue ->
                                searchTextFieldValue = newValue
                                if (newValue.text != uiState.searchQuery) {
                                    onSearchChange(newValue.text)
                                }
                            },
                            textStyle = TextStyle(
                                fontSize = 13.5.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            singleLine = true,
                            cursorBrush = SolidColor(BrandBlue),
                            decorationBox = { innerTextField ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (searchTextFieldValue.text.isEmpty()) {
                                        Text(
                                            text = "按标题、关键字或语法快速检索...",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_tree_search")
                        )

                        AnimatedVisibility(visible = searchTextFieldValue.text.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    haptics.subtle()
                                    searchTextFieldValue = TextFieldValue("")
                                    onSearchChange("")
                                },
                                modifier = Modifier
                                    .size(24.dp)
                                    .testTag("btn_tree_clear_search")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.Clear,
                                    contentDescription = "清除",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

        // =========================================================
        // 3. 【修复 Bug 4 & 5 & 8】控制胶囊条（拔除生硬灰边，接入原子化展开/折叠）
        // =========================================================
        item(key = "tree_action_pills") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 🌟 一键展开全部 / 收起全部（纯白微浮雕，消灭生硬描边）
                    Surface(
                        shape = CardShapePill,
                        color = if (isDarkTheme) Color(0x18FFFFFF) else Color.White,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .then(
                                if (!isDarkTheme) {
                                    Modifier.shadow(
                                        elevation = 2.dp,
                                        shape = CardShapePill,
                                        ambientColor = SoftAmbientShadowWarm,
                                        spotColor = SoftSpotShadowWarm
                                    )
                                } else {
                                    Modifier.border(0.5.dp, Color(0x22FFFFFF), CardShapePill)
                                }
                            )
                            .clip(CardShapePill)
                            .bouncyClickable(
                                scaleDown = 0.92f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = {
                                    if (isAllExpanded) {
                                        onCollapseAllFolders()
                                    } else {
                                        onExpandAllFolders(currentTargetFolders)
                                    }
                                }
                            )
                            .testTag("btn_tree_toggle_expand_all")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.5.dp)
                        ) {
                            Icon(
                                imageVector = if (isAllExpanded) AppIcons.Action.ArrowUp else AppIcons.Action.ArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isAllExpanded) "收起全部" else "展开全部",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // 🌟 新建代码片段胶囊
                    Surface(
                        shape = CardShapePill,
                        color = if (isDarkTheme) BrandEmerald.copy(alpha = 0.16f) else Color.White,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .then(
                                if (!isDarkTheme) {
                                    Modifier.shadow(
                                        elevation = 2.dp,
                                        shape = CardShapePill,
                                        ambientColor = SoftAmbientShadowWarm,
                                        spotColor = SoftSpotShadowWarm
                                    )
                                } else {
                                    Modifier.border(0.5.dp, BrandEmerald.copy(alpha = 0.35f), CardShapePill)
                                }
                            )
                            .clip(CardShapePill)
                            .bouncyClickable(
                                scaleDown = 0.92f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = onNewSnippetClick
                            )
                            .testTag("btn_tree_new_snippet")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.5.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Add,
                                contentDescription = null,
                                tint = BrandEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "新建代码",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandEmerald
                            )
                        }
                    }
                }

                // 🌟 新建文件夹胶囊
                Surface(
                    shape = CardShapePill,
                    color = if (isDarkTheme) BrandBlue.copy(alpha = 0.16f) else Color.White,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .then(
                            if (!isDarkTheme) {
                                Modifier.shadow(
                                    elevation = 2.dp,
                                    shape = CardShapePill,
                                    ambientColor = SoftAmbientShadowWarm,
                                    spotColor = SoftSpotShadowWarm
                                )
                            } else {
                                Modifier.border(0.5.dp, BrandBlue.copy(alpha = 0.35f), CardShapePill)
                            }
                        )
                        .clip(CardShapePill)
                        .bouncyClickable(
                            scaleDown = 0.92f,
                            hapticStyle = HapticStyle.TICK,
                            onClick = onCreateFolder
                        )
                        .testTag("btn_tree_create_folder")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.5.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.CreateFolder.outlined,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "新建文件夹",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandBlue
                        )
                    }
                }
            }
        }

        // =========================================================
        // 4. 马卡龙微浮雕筛选药丸胶囊
        // =========================================================
        item(key = "tree_filter_pills") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterOptions.forEach { (tagKey, tagLabel) ->
                    val isSelected = uiState.selectedFilterTag.equals(tagKey, ignoreCase = true)
                    val tagBgColor = if (isSelected) {
                        if (isDarkTheme) Color(0xFF312E81).copy(alpha = 0.7f) else Color(0xFF4F46E5)
                    } else {
                        if (isDarkTheme) Color(0x14FFFFFF) else Color.White
                    }
                    val tagTextColor = if (isSelected) {
                        if (isDarkTheme) Color(0xFFA5B4FC) else Color.White
                    } else {
                        if (isDarkTheme) MaterialTheme.colorScheme.onSurfaceVariant else Color(0xFF475569)
                    }

                    val chipModifier = Modifier
                        .then(
                            if (isSelected) {
                                Modifier.shadow(
                                    elevation = if (isDarkTheme) 0.dp else 4.dp,
                                    shape = CardShapePill,
                                    ambientColor = Color(0x334F46E5),
                                    spotColor = Color(0x204F46E5)
                                )
                            } else {
                                Modifier.shadow(
                                    elevation = if (isDarkTheme) 0.dp else 2.dp,
                                    shape = CardShapePill,
                                    ambientColor = SoftAmbientShadowWarm,
                                    spotColor = SoftSpotShadowWarm
                                )
                            }
                        )
                        .clip(CardShapePill)
                        .bouncyClickable(
                            scaleDown = 0.93f,
                            hapticStyle = HapticStyle.TICK,
                            onClick = { onFilterSelect(tagKey) }
                        )
                        .testTag("tree_filter_pill_$tagKey")

                    Surface(
                        shape = CardShapePill,
                        color = tagBgColor,
                        shadowElevation = 0.dp,
                        modifier = chipModifier
                    ) {
                        Text(
                            text = tagLabel,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = tagTextColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
        }

        // =========================================================
        // 5. Bento 树形工作台白瓷容器 (方案 A 全高微晶自适应工作台)
        // =========================================================
        item(key = "tree_bento_canvas") {
            Surface(
                shape = CardShapeLarge,
                color = Color.Transparent,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minCanvasHeight)
                    .tactileCardSurface(
                        isDark = isDarkTheme,
                        shape = CardShapeLarge,
                        elevation = 4.dp
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = minCanvasHeight)
                        .padding(horizontal = 12.dp, vertical = 14.dp)
                ) {
                    // 🌟 容器内部指示条（【修复 Bug 7】消除文案矛盾）
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(BrandBlue)
                            )
                            Spacer(modifier = Modifier.width(7.dp))
                            Text(
                                text = "EXPLORER TREE · 资源树",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                letterSpacing = 0.8.sp
                            )
                        }

                        Text(
                            text = "$folderCountLabel · $totalSnippetsCount 个片段",
                            fontSize = 11.sp,
                            style = LocalTextStyle.current.withTabularNumbers(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // 空状态展示
                    if (visibleNodes.isEmpty()) {
                        Surface(
                            shape = CardShapeMedium,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "暂无匹配的树形节点",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "可尝试清除过滤标签，或点击上方新建按钮",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        // 展平节点序列渲染
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            visibleNodes.forEachIndexed { index, node ->
                                val nextNode = visibleNodes.getOrNull(index + 1)
                                val isLastChild = nextNode == null || nextNode.depth < node.depth

                                when (node) {
                                    is ExplorerTreeNode.Folder -> {
                                        TreeFolderRow(
                                            folderNode = node,
                                            isDark = isDarkTheme,
                                            isLastChild = isLastChild,
                                            onToggleExpand = { onToggleFolderExpansion(node.fullPath) },
                                            onRename = if (node.fullPath.isNotBlank()) {
                                                { onRenameFolder(node.fullPath) }
                                            } else null,
                                            onDelete = if (node.fullPath.isNotBlank()) {
                                                { onDeleteFolder(node.fullPath) }
                                            } else null
                                        )
                                    }

                                    is ExplorerTreeNode.Snippet -> {
                                        TreeSnippetRow(
                                            snippetNode = node,
                                            isDark = isDarkTheme,
                                            searchQuery = uiState.searchQuery,
                                            isLastChild = isLastChild,
                                            onClick = { onSnippetClick(node.snippet) },
                                            onToggleStar = { onToggleStar(node.snippet.id) },
                                            onRename = { onRenameSnippet(node.snippet) },
                                            onMoveToFolder = { onMoveSnippetToFolder(node.snippet) },
                                            onDelete = { onDeleteSnippet(node.snippet) }
                                        )
                                    }

                                    is ExplorerTreeNode.EmptyFolderPlaceholder -> {
                                        TreeEmptyFolderRow(
                                            node = node,
                                            isDark = isDarkTheme
                                        )
                                    }
                                }
                            }
                        }

                        // 🌟 方案 A 视觉稳固推底：当条目未填满屏幕时，自动将收口微晶指示器推至工作台底座
                        Spacer(modifier = Modifier.weight(1f, fill = false))
                        Spacer(modifier = Modifier.height(12.dp))

                        // 底部轻量微晶收口微指示（消除长屏下部的空荡断层，增强 Bento 闭合感与视觉重心平衡）
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(0.6.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "· 资源树结构就绪 ·",
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .width(28.dp)
                                    .height(0.6.dp)
                                    .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 树形文件夹行组件 (TreeFolderRow)
 * Chevron 中心精确对齐在第 12dp 轴线上
 */
@Composable
private fun TreeFolderRow(
    folderNode: ExplorerTreeNode.Folder,
    isDark: Boolean,
    isLastChild: Boolean = false,
    onToggleExpand: () -> Unit,
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    var isMenuOpen by remember { mutableStateOf(false) }

    val chevronRotation by animateFloatAsState(
        targetValue = if (folderNode.isExpanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tree_chevron_rotation"
    )

    // 🌟 展开态背景高奢微晶轻量化（消除卡片套卡片的臃肿堆叠感）
    val rowBackground = if (folderNode.isExpanded) {
        BrandBlue.copy(alpha = if (isDark) 0.08f else 0.035f)
    } else {
        Color.Transparent
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = rowBackground,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .bouncyClickable(
                scaleDown = 0.985f,
                hapticStyle = HapticStyle.TICK,
                onClick = onToggleExpand
            )
            .testTag("tree_folder_row_${folderNode.fullPath}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 🌟 深度导轨：每层深度缩进 20dp
            if (folderNode.depth > 0) {
                TreeIndentGuides(
                    depth = folderNode.depth,
                    isDark = isDark,
                    isLeafItem = false,
                    isLastChild = isLastChild
                )
            }

            // 折叠/展开 Chevron 箭头（宽 20dp，居中对齐在导轨主轴；展开时自中心向下延伸主干竖线无缝贯通子项）
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .then(
                        if (folderNode.isExpanded) {
                            Modifier.drawBehind {
                                val strokeWidthPx = 1.2.dp.toPx()
                                val centerX = size.width / 2f
                                val centerY = size.height / 2f
                                drawLine(
                                    color = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFF94A3B8).copy(alpha = 0.38f),
                                    start = Offset(centerX, centerY),
                                    end = Offset(centerX, size.height),
                                    strokeWidth = strokeWidthPx
                                )
                            }
                        } else Modifier
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Action.Forward,
                    contentDescription = if (folderNode.isExpanded) "折叠" else "展开",
                    tint = if (folderNode.isExpanded) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                        alpha = 0.7f
                    ),
                    modifier = Modifier
                        .size(15.dp)
                        .rotate(chevronRotation)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // 文件夹发光图标
            Icon(
                imageVector = if (folderNode.isExpanded) AppIcons.Settings.FolderOpen.outlined else AppIcons.Settings.Folder.outlined,
                contentDescription = null,
                tint = if (folderNode.isExpanded) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            // 文件夹名称
            Text(
                text = folderNode.displayName.ifBlank { "根目录 (未归档)" },
                fontSize = 14.sp,
                fontWeight = if (folderNode.isExpanded) FontWeight.Bold else FontWeight.Medium,
                color = if (folderNode.isExpanded) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(
                    alpha = 0.88f
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // 片段计数微晶超椭圆小胶囊
            if (folderNode.snippetCount > 0) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BrandBlue.copy(alpha = if (isDark) 0.14f else 0.08f),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = "${folderNode.snippetCount} 项",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandBlue,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }

            // 文件夹管理菜单
            if (onRename != null || onDelete != null) {
                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            isMenuOpen = true
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.More.outlined,
                            contentDescription = "文件夹选项",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    DropdownMenu(
                        expanded = isMenuOpen,
                        onDismissRequest = { isMenuOpen = false }
                    ) {
                        onRename?.let { renameAction ->
                            DropdownMenuItem(
                                text = { Text("重命名文件夹", fontSize = 13.sp) },
                                leadingIcon = {
                                    Icon(
                                        AppIcons.Action.Rename.outlined,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = {
                                    isMenuOpen = false
                                    renameAction()
                                }
                            )
                        }
                        onDelete?.let { deleteAction ->
                            DropdownMenuItem(
                                text = { Text("删除文件夹", fontSize = 13.sp, color = BrandRose) },
                                leadingIcon = {
                                    Icon(
                                        AppIcons.Action.Delete.outlined,
                                        contentDescription = null,
                                        tint = BrandRose,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                onClick = {
                                    isMenuOpen = false
                                    deleteAction()
                                }
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.width(6.dp))
            }
        }
    }
}

/**
 * 树形代码片段叶子行组件 (TreeSnippetRow)
 *
 * 核心几何排版对齐修复 (【修复 Bug 1 & Bug 2】)：
 * - 导轨精准居中对齐父级 Chevron (12dp 轴线)；
 * - 马卡龙徽标起始位置后移至 34dp，形成严密阶梯递进，彻底杜绝反向凸出；
 * - 导轨高度充满行高 (46dp)，整列无缝拼接为连贯微晶竖线；
 * - 优化右侧控件空间，标题横向净宽大幅释放。
 */
@Composable
private fun TreeSnippetRow(
    snippetNode: ExplorerTreeNode.Snippet,
    isDark: Boolean,
    searchQuery: String = "",
    isLastChild: Boolean = false,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onMoveToFolder: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    val snippet = snippetNode.snippet
    var isMenuOpen by remember { mutableStateOf(false) }

    val lineCount = remember(snippet.content) {
        if (snippet.content.isEmpty()) 1 else snippet.content.count { it == '\n' } + 1
    }
    val byteSize = remember(snippet.content) {
        snippet.content.toByteArray(Charsets.UTF_8).size
    }
    val byteSizeLabel = remember(byteSize) {
        if (byteSize < 1024) "$byteSize B" else "${String.format("%.1f", byteSize / 1024f)} KB"
    }

    // 🌟 智能检测是否因代码内容/标签命中检索关键字（解决图1搜“好”但看不到理由的认知困惑）
    val isContentMatch = remember(searchQuery, snippet) {
        val q = searchQuery.trim()
        q.isNotEmpty() &&
                !snippet.title.contains(q, ignoreCase = true) &&
                !snippet.category.contains(q, ignoreCase = true) &&
                (snippet.content.contains(q, ignoreCase = true) || snippet.tags.contains(q, ignoreCase = true))
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .bouncyClickable(
                scaleDown = 0.985f,
                hapticStyle = HapticStyle.DUAL_PHASE,
                onClick = onClick
            )
            .testTag("tree_snippet_row_${snippet.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 🌟 连贯微晶层级导轨（每层占用 20dp，绘制 L 型圆角分支线与贯通主干）
            TreeIndentGuides(
                depth = snippetNode.depth,
                isDark = isDark,
                isLeafItem = true,
                isLastChild = isLastChild
            )

            // 🌟 26dp 马卡龙微晶 Squircle 语言徽标 + 灿烂金星微晶角标 (消除行末 28dp 独立按钮开销)
            Box(contentAlignment = Alignment.TopEnd) {
                LanguageBadge(
                    category = snippet.category,
                    size = 26.dp
                )
                if (snippet.isStarred) {
                    Box(
                        modifier = Modifier
                            .offset(x = 3.dp, y = (-2).dp)
                            .size(11.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF1E1B18) else Color.White)
                            .padding(0.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Star.filled,
                            contentDescription = "已收藏",
                            tint = BrandAmber,
                            modifier = Modifier.size(8.5.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(7.dp))

            // 🌟 代码片段标题与极客微元数据胶囊（等宽数字排版，标题最大可用宽大幅跃升）
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = snippet.title.ifBlank { "未命名代码片段" },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    lineHeight = 18.sp,
                    letterSpacing = (-0.15).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )

                Spacer(modifier = Modifier.width(6.dp))

                // 🌟 方案 1：无框通透幽灵极客字符 (Ghost Meta Text)，彻底消除笨重方块感，纤巧高级
                Text(
                    text = "${lineCount}L · ${byteSizeLabel.replace(" ", "")}",
                    fontFamily = FontFamily.Monospace,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.40f),
                    letterSpacing = (-0.1).sp
                )
            }

            // 🌟 若属于内容检索命中，展示优雅的微提示胶囊
            if (isContentMatch) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = BrandAmber.copy(alpha = if (isDark) 0.18f else 0.10f),
                    modifier = Modifier.padding(horizontal = 2.dp)
                ) {
                    Text(
                        text = "内容匹配",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandAmber,
                        modifier = Modifier.padding(horizontal = 3.5.dp, vertical = 1.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.width(2.dp))

            // 更多操作按钮：呼出悬浮微晶动作浮岛 (紧凑 24dp)
            IconButton(
                onClick = {
                    haptics.tick()
                    isMenuOpen = true
                },
                modifier = Modifier.size(24.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Action.More.outlined,
                    contentDescription = "代码操作",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(13.5.dp)
                )
            }

            // 挂载统一的高奢微晶动作浮岛 (彻底替代旧 DropdownMenu)
            if (isMenuOpen) {
                val context = LocalContext.current
                SnippetActionSheet(
                    snippet = snippet,
                    onDismissRequest = { isMenuOpen = false },
                    onCopySnippet = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("code", snippet.content)
                        clipboard.setPrimaryClip(clip)
                    },
                    onToggleStar = onToggleStar,
                    onRename = onRename,
                    onMoveToFolder = onMoveToFolder,
                    onDelete = onDelete,
                    isDarkTheme = isDark
                )
            }

            Spacer(modifier = Modifier.width(2.dp))
        }
    }
}

/**
 * 树形层级引导微缩进导轨 (TreeIndentGuides)
 * 导线撑满整行高度 (fillMaxHeight)，上下行无缝拼接，彻底消灭悬空截断碎线棍
 */
@Composable
private fun TreeIndentGuides(
    depth: Int,
    isDark: Boolean,
    isLeafItem: Boolean = true,
    isLastChild: Boolean = false
) {
    if (depth <= 0) return

    // 🌟 精密工程微晶导轨（自适应柔和对比度，如精工制图般细腻连贯，不夺视觉焦点）
    val guideLineColor = if (isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color(0xFF94A3B8).copy(alpha = 0.38f)
    }

    Row(
        modifier = Modifier.fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until depth) {
            val isCurrentLevel = (i == depth - 1)
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .fillMaxHeight()
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidthPx = 1.2.dp.toPx()
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f
                    val cornerRadius = 5.dp.toPx()

                    if (!isCurrentLevel) {
                        // 祖先层级：贯穿整行高度的垂直导轨主干
                        drawLine(
                            color = guideLineColor,
                            start = Offset(centerX, 0f),
                            end = Offset(centerX, size.height),
                            strokeWidth = strokeWidthPx
                        )
                    } else {
                        // 当前层级：
                        if (isLeafItem) {
                            if (isLastChild) {
                                // 最后一个叶子节点：绘制 L 型柔滑圆角拐角分支线 (└──)，到底即止
                                val path = Path().apply {
                                    moveTo(centerX, 0f)
                                    lineTo(centerX, (centerY - cornerRadius).coerceAtLeast(0f))
                                    quadraticTo(centerX, centerY, centerX + cornerRadius, centerY)
                                    lineTo(size.width, centerY)
                                }
                                drawPath(
                                    path = path,
                                    color = guideLineColor,
                                    style = Stroke(
                                        width = strokeWidthPx,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            } else {
                                // 中间叶子节点：垂直主轴贯穿到底部 (├──)，分支带柔滑过渡向右引出
                                drawLine(
                                    color = guideLineColor,
                                    start = Offset(centerX, 0f),
                                    end = Offset(centerX, size.height),
                                    strokeWidth = strokeWidthPx
                                )
                                val branchPath = Path().apply {
                                    moveTo(centerX, (centerY - cornerRadius).coerceAtLeast(0f))
                                    quadraticTo(centerX, centerY, centerX + cornerRadius, centerY)
                                    lineTo(size.width, centerY)
                                }
                                drawPath(
                                    path = branchPath,
                                    color = guideLineColor,
                                    style = Stroke(
                                        width = strokeWidthPx,
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }
                        } else {
                            // 文件夹节点：垂直贯通与连接 Chevron 展开手柄
                            drawLine(
                                color = guideLineColor,
                                start = Offset(centerX, 0f),
                                end = Offset(centerX, if (isLastChild) centerY else size.height),
                                strokeWidth = strokeWidthPx
                            )
                            drawLine(
                                color = guideLineColor,
                                start = Offset(centerX, centerY),
                                end = Offset(size.width, centerY),
                                strokeWidth = strokeWidthPx,
                                cap = StrokeCap.Round
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 树形数据展平构造器 (buildFlattenedTree)
 * 支持多层级文件夹路径拆解、排序与智能穿透状态过滤
 */
private fun buildFlattenedTree(
    snippets: List<SnippetEntity>,
    folders: List<String>,
    expandedFolders: Set<String>
): List<ExplorerTreeNode> {
    val result = mutableListOf<ExplorerTreeNode>()

    // 1. 整理代码片段分组映射（按归一化路径）
    val snippetsByFolder = snippets.groupBy { it.normalizedFolderPath }

    // 2. 收集所有文件夹全路径并规范化
    val allNormalizedFolders = LinkedHashSet<String>()
    folders.forEach { f ->
        val norm = f.trim().replace('\\', '/').trim('/')
        if (norm.isNotBlank()) allNormalizedFolders.add(norm)
    }
    snippets.forEach { s ->
        val norm = s.normalizedFolderPath
        if (norm.isNotBlank()) allNormalizedFolders.add(norm)
    }

    // 3. 构建多级文件夹层次结构
    val rootFolders = allNormalizedFolders
        .map { it.split('/').first() }
        .distinct()
        .sorted()

    // 4. 先添加根目录未归档代码片段（深度 0）
    val rootSnippets = snippetsByFolder[""] ?: emptyList()
    if (rootSnippets.isNotEmpty()) {
        val isRootExpanded = expandedFolders.contains("")
        result.add(
            ExplorerTreeNode.Folder(
                fullPath = "",
                displayName = "根目录 (未归档)",
                depth = 0,
                isExpanded = isRootExpanded,
                snippetCount = rootSnippets.size
            )
        )
        if (isRootExpanded) {
            rootSnippets.forEach { snippet ->
                result.add(ExplorerTreeNode.Snippet(snippet = snippet, depth = 1))
            }
        }
    }

    // 5. 递归遍历所有顶级文件夹
    fun appendFolderTree(currentPath: String, depth: Int) {
        val isExpanded = expandedFolders.contains(currentPath)
        val folderDisplayName = currentPath.substringAfterLast('/')
        val directSnippets = snippetsByFolder[currentPath] ?: emptyList()

        val totalCount = snippets.count {
            it.normalizedFolderPath == currentPath || it.normalizedFolderPath.startsWith("$currentPath/")
        }

        result.add(
            ExplorerTreeNode.Folder(
                fullPath = currentPath,
                displayName = folderDisplayName,
                depth = depth,
                isExpanded = isExpanded,
                snippetCount = totalCount
            )
        )

        if (isExpanded) {
            val subFolders = allNormalizedFolders
                .filter { it.startsWith("$currentPath/") }
                .map { sub ->
                    val relative = sub.removePrefix("$currentPath/")
                    currentPath + "/" + relative.split('/').first()
                }
                .distinct()
                .sorted()

            subFolders.forEach { subFolderPath ->
                appendFolderTree(subFolderPath, depth + 1)
            }

            directSnippets.forEach { snippet ->
                result.add(ExplorerTreeNode.Snippet(snippet = snippet, depth = depth + 1))
            }

            // 🌟 空文件夹展开占位反馈：若既无子目录又无直接代码，则添加轻量引导节点，杜绝视觉空洞
            if (subFolders.isEmpty() && directSnippets.isEmpty()) {
                result.add(
                    ExplorerTreeNode.EmptyFolderPlaceholder(
                        parentPath = currentPath,
                        depth = depth + 1
                    )
                )
            }
        }
    }

    rootFolders.forEach { rootPath ->
        appendFolderTree(rootPath, depth = 0)
    }

    return result
}

/**
 * 空文件夹轻量微晶占位行 (TreeEmptyFolderRow)
 * 展开空目录时展示友好提示，消除空洞感与等待疑惑
 */
@Composable
private fun TreeEmptyFolderRow(
    node: ExplorerTreeNode.EmptyFolderPlaceholder,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 阶梯导轨，与代码片段对齐
        if (node.depth > 0) {
            TreeIndentGuides(depth = node.depth, isDark = isDark)
        }

        Spacer(modifier = Modifier.width(14.dp))

        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isDark) Color(0x14FFFFFF) else Color(0x0A000000),
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0x66FFFFFF) else Color(0x55000000))
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "空文件夹 · 暂无代码片段",
                    fontSize = 11.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}
