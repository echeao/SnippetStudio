package com.aistudio.snippetstudio.ui.components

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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.FolderLayoutMode
import com.aistudio.snippetstudio.data.model.ModernFolderStyle
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.CardShapeLarge
import com.aistudio.snippetstudio.ui.theme.CardShapeMedium
import com.aistudio.snippetstudio.ui.theme.CardShapePill
import com.aistudio.snippetstudio.ui.theme.CardShapeSmall
import com.aistudio.snippetstudio.ui.theme.SoftAmbientShadowWarm
import com.aistudio.snippetstudio.ui.theme.SoftSpotShadowWarm
import com.aistudio.snippetstudio.ui.theme.tactileCardSurface
import com.aistudio.snippetstudio.ui.theme.withTabularNumbers
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import com.aistudio.snippetstudio.ui.viewmodel.SnippetUiState
import com.aistudio.snippetstudio.ui.viewmodel.SortOption

import androidx.compose.runtime.Immutable

/**
 * 极客资源管理器扁平化树形节点模型 (ExplorerTreeNode)
 *
 * 【架构设计与算法教学】
 * 将递归嵌套的多层级文件目录树高效渲染在 Compose 的 [LazyColumn] 中：
 * 1. **树结构扁平化 (Tree Flattening Algorithm)**：
 *    - 避免多层嵌套的 Column 或 LazyColumn（后者在 Compose 中嵌套会导致测量冲突与性能雪崩）；
 *    - 遍历虚拟多叉树结构，仅将当前处于展开态路径上的分支线性拍平为一维序列；
 * 2. **深度指示与阶梯导向 (Depth & Indentation)**：
 *    - 每个节点携带 [depth] 层级深度，配合 Canvas 绘制连续的垂直树状分支连接线。
 */
sealed interface ExplorerTreeNode {
    val id: String
    val depth: Int

    /**
     * 文件夹树节点（支持递归展开/折叠）
     *
     * 🚀 @Immutable 注解：向 Compose 编译器承诺该节点属性永不变异、实例仅可整体替换，
     * 使 [LazyColumn] 的每一行可在父级重组时被判定为完全可跳过（Skippable），
     * 长树滚动期间避免无效重组，保障 120Hz 满帧。
     */
    @Immutable
    data class Folder(
        val fullPath: String,
        val displayName: String,
        override val depth: Int,
        val isExpanded: Boolean,
        val snippetCount: Int,
        override val id: String = "tree_folder_$fullPath"
    ) : ExplorerTreeNode

    /**
     * 代码片段叶子节点（可直接点击查看/长按移动）
     */
    @Immutable
    data class Snippet(
        val snippet: SnippetEntity,
        override val depth: Int,
        override val id: String = "tree_snippet_${snippet.id}"
    ) : ExplorerTreeNode

    /**
     * 空文件夹展开轻量占位节点（正向视觉反馈，杜绝折叠感知空洞）
     */
    @Immutable
    data class EmptyFolderPlaceholder(
        val parentPath: String,
        override val depth: Int,
        override val id: String = "tree_empty_placeholder_$parentPath"
    ) : ExplorerTreeNode
}

/**
 * 全屏极客资源管理器 Bento 树形视图 (ExplorerTreeView)
 *
 * 【架构设计与现代 Android 教学定位】
 * 本组件针对高密度极客开发者提供了类似 VS Code 侧边栏的桌面级树形管理体验：
 * 1. **Canvas 阶梯导线与视觉几何**：
 *    - 采用纯 Canvas `drawPath` 绘制高精度虚线/实线垂直贯穿导线，完美对齐子项缩进；
 * 2. **智能穿透式搜索 (Penetrative Search)**：
 *    - 当用户输入搜索关键字或语言筛选时，算法自动展开所有命中代码片段的各级父目录，避免匹配项隐藏在折叠状态下；
 * 3. **120Hz LTPO 极致平滑与无垃圾 GC**：
 *    - 列表项使用基于 stable ID 的 key 绑定，树节点折叠展开只触发局域重组；
 *    - 导线绘制 Path 对象复用，杜绝在每一帧绘制中创建垃圾对象。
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

    // 🌟 5.1 预计算每个节点的「是否同级末项」与「祖先层级延续位掩码」，确保多层嵌套垂直导轨精准闭合不悬空
    val (isLastChildFlags, ancestorContinuationMasks) = remember(visibleNodes) {
        val isLastFlags = BooleanArray(visibleNodes.size)
        val ancestorMasks = LongArray(visibleNodes.size)
        var activeMask = 0L
        for (i in visibleNodes.lastIndex downTo 0) {
            val depth = visibleNodes[i].depth.coerceIn(0, 62)
            val bit = 1L shl depth
            isLastFlags[i] = (activeMask and bit) == 0L
            ancestorMasks[i] = if (depth == 0) 0L else (activeMask and (bit - 1L))
            // 清除更深层级的状态，仅保留 <= depth 层的后续兄弟标记
            val keepMask = if (depth >= 62) -1L else ((1L shl (depth + 1)) - 1L)
            activeMask = (activeMask and keepMask) or bit
        }
        isLastFlags to ancestorMasks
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
        verticalArrangement = Arrangement.spacedBy(0.dp),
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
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
                                    contentColor = MaterialTheme.colorScheme.primary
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
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            AppIcons.Action.CreateFolder.outlined,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isLayoutMenuOpen = false
                                    }
                                )
                            }
                        }

                        // =======================================================================
                        // 按钮 2：排序策略选择器 (Sort Strategy Dropdown)
                        // 支持按更新时间、创建时间、标题字母顺序及代码行数快速重排
                        // =======================================================================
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

                            // 排序枚举下拉弹窗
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

            // =======================================================================
            // 步骤 1.2：晨曦白瓷触感搜索岛 (Tactile Card Search Island)
            // 独立维护本地 TextFieldValue，隔绝防抖异步刷新导致的光标跳动，保障 IME 极致跟手
            // =======================================================================
            item(key = "tree_search_island") {
                Surface(
                    shape = CardShapeSmall,
                    color = Color.Transparent,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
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
                        // 搜索放大镜图标
                        Icon(
                            imageVector = AppIcons.Action.Search,
                            contentDescription = "搜索",
                            tint = if (searchTextFieldValue.text.isNotEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = 0.7f
                            ),
                            modifier = Modifier.size(20.dp)
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        // 搜索输入核心框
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
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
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
                    .padding(start = 2.dp, end = 2.dp, bottom = 12.dp),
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
                    color = if (isDarkTheme) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.White,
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
                                Modifier.border(0.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CardShapePill)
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
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "新建文件夹",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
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
                    .padding(bottom = 12.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterOptions.forEach { (tagKey, tagLabel) ->
                    val isSelected = uiState.selectedFilterTag.equals(tagKey, ignoreCase = true)
                    val tagBgColor = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        if (isDarkTheme) Color(0x14FFFFFF) else Color.White
                    }
                    val tagTextColor = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val chipModifier = Modifier
                        .then(
                            if (isSelected) {
                                Modifier.shadow(
                                    elevation = if (isDarkTheme) 0.dp else 4.dp,
                                    shape = CardShapePill,
                                    ambientColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                                    spotColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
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
        // 5. 树形节点原生流式展开（彻底剥离大卡片外壳，横纵空间 100% 释放）
        // =========================================================
        if (visibleNodes.isEmpty()) {
            item(key = "tree_empty_state") {
                Surface(
                    shape = CardShapeMedium,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp, horizontal = 8.dp)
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
                            text = "可尝试清除过滤标签，或点击新建按钮",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(
                items = visibleNodes,
                key = { _, node -> node.id },
                contentType = { _, node ->
                    when (node) {
                        is ExplorerTreeNode.Folder -> "folder"
                        is ExplorerTreeNode.Snippet -> "snippet"
                        is ExplorerTreeNode.EmptyFolderPlaceholder -> "empty"
                    }
                }
            ) { index, node ->
                val isLastChild = isLastChildFlags[index]
                val ancestorMask = ancestorContinuationMasks[index]

                when (node) {
                    is ExplorerTreeNode.Folder -> {
                        // 顶级目录组之间保留 6dp 呼吸间距，形成清晰分组边界
                        val topGroupSpace = if (index > 0 && node.depth == 0) 6.dp else 0.dp
                        TreeFolderRow(
                            folderNode = node,
                            isDark = isDarkTheme,
                            isLastChild = isLastChild,
                            ancestorContinuationMask = ancestorMask,
                            onToggleExpand = { onToggleFolderExpansion(node.fullPath) },
                            onRename = if (node.fullPath.isNotBlank()) {
                                { onRenameFolder(node.fullPath) }
                            } else null,
                            onDelete = if (node.fullPath.isNotBlank()) {
                                { onDeleteFolder(node.fullPath) }
                            } else null,
                            modifier = Modifier.padding(top = topGroupSpace)
                        )
                    }

                    is ExplorerTreeNode.Snippet -> {
                        TreeSnippetRow(
                            snippetNode = node,
                            isDark = isDarkTheme,
                            searchQuery = uiState.searchQuery,
                            isLastChild = isLastChild,
                            ancestorContinuationMask = ancestorMask,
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
                            isDark = isDarkTheme,
                            ancestorContinuationMask = ancestorMask
                        )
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
    ancestorContinuationMask: Long = 0L,
    onToggleExpand: () -> Unit,
    onRename: (() -> Unit)?,
    onDelete: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    var isMenuOpen by remember { mutableStateOf(false) }

    // 🌟 动画值以 State 形式持有，仅在 Draw 阶段读取，彻底杜绝弹簧动画期间的逐帧重组
    val chevronRotationState = animateFloatAsState(
        targetValue = if (folderNode.isExpanded) 90f else 0f,
        animationSpec = spring(
            dampingRatio = 0.82f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "tree_chevron_rotation"
    )

    // 🌟 展开态柔和暖色微晶底纹，与下方子项建立清晰分组头感
    val accentColor = MaterialTheme.colorScheme.primary
    val rowBackground = if (folderNode.isExpanded) {
        accentColor.copy(alpha = if (isDark) 0.10f else 0.06f)
    } else {
        Color.Transparent
    }

    // 🌟 导轨颜色预缓存（remember 缓存，避免每一帧 Draw 阶段重复构造 Color 对象）
    val guideColor = remember(isDark) {
        if (isDark) Color.White.copy(alpha = 0.22f) else Color(0xFF787774).copy(alpha = 0.36f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = rowBackground,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .bouncyClickable(
                scaleDown = 0.985f,
                hapticStyle = HapticStyle.TICK,
                onClick = onToggleExpand
            )
            .testTag("tree_folder_row_${folderNode.fullPath}")
    ) {
        // 使用 height(IntrinsicSize.Min) 让子项 fillMaxHeight() 真正撑满整行高度，彻底修复竖向导轨塌缩
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .heightIn(min = 46.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 🌟 深度导轨：每层深度缩进 20dp
            if (folderNode.depth > 0) {
                TreeIndentGuides(
                    depth = folderNode.depth,
                    isDark = isDark,
                    isLeafItem = false,
                    isLastChild = isLastChild,
                    ancestorContinuationMask = ancestorContinuationMask
                )
            }

            // 🌟 折叠/展开 Chevron 箭头（宽 20dp，高度撑满整行；展开时自图标下方留白处向下延伸主干竖线，不穿透箭头）
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .fillMaxHeight()
                    .drawBehind {
                        val strokeWidthPx = 1.25.dp.toPx()
                        val centerX = size.width / 2f
                        val centerY = size.height / 2f

                        // 子文件夹层级：绘制来自左侧上一级导轨的向右水平接驳线（停在箭头左缘前）
                        if (folderNode.depth > 0) {
                            val arrowHalfPx = 7.dp.toPx()
                            drawLine(
                                color = guideColor,
                                start = Offset(0f, centerY),
                                end = Offset((centerX - arrowHalfPx).coerceAtLeast(0f), centerY),
                                strokeWidth = strokeWidthPx,
                                cap = StrokeCap.Round
                            )
                        }

                        // 展开态：自箭头图标下缘紧贴起笔向下无缝延伸至行底，消除箭头与竖线间的微小断缝
                        if (folderNode.isExpanded) {
                            val startY = (centerY + 6.5.dp.toPx()).coerceAtMost(size.height)
                            drawLine(
                                color = guideColor,
                                start = Offset(centerX, startY),
                                end = Offset(centerX, size.height),
                                strokeWidth = strokeWidthPx
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Action.Forward,
                    contentDescription = if (folderNode.isExpanded) "折叠" else "展开",
                    tint = if (folderNode.isExpanded) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                        alpha = 0.7f
                    ),
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer {
                            // 🌟 旋转走 graphicsLayer 变换层，动画帧不触发组合阶段读取，规避 TreeFolderRow 逐帧重组
                            rotationZ = chevronRotationState.value
                        }
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // 文件夹图标
            Icon(
                imageVector = if (folderNode.isExpanded) AppIcons.Settings.FolderOpen.outlined else AppIcons.Settings.Folder.outlined,
                contentDescription = null,
                tint = if (folderNode.isExpanded) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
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
                    color = accentColor.copy(alpha = if (isDark) 0.16f else 0.10f),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = "${folderNode.snippetCount} 项",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        style = LocalTextStyle.current.withTabularNumbers(),
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                    )
                }
            }

            // 文件夹管理菜单（热区统一 36dp，与代码片段行右侧按钮对齐）
            if (onRename != null || onDelete != null) {
                Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            isMenuOpen = true
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.More.outlined,
                            contentDescription = "文件夹选项",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    val folderMenuItems = buildList {
                        onRename?.let { renameAction ->
                            add(
                                HyperOsAnchorMenuItem(
                                    id = "folder_rename",
                                    title = "重命名文件夹",
                                    icon = AppIcons.Action.Rename.outlined,
                                    onClick = renameAction
                                )
                            )
                        }
                        onDelete?.let { deleteAction ->
                            add(
                                HyperOsAnchorMenuItem(
                                    id = "folder_delete",
                                    title = "删除文件夹",
                                    icon = AppIcons.Action.Delete.outlined,
                                    isDestructive = true,
                                    dividerBefore = isNotEmpty(),
                                    onClick = deleteAction
                                )
                            )
                        }
                    }
                    HyperOsAnchorMenu(
                        expanded = isMenuOpen,
                        onDismissRequest = { isMenuOpen = false },
                        isDark = isDark,
                        items = folderMenuItems,
                        menuWidth = 176.dp
                    )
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
    ancestorContinuationMask: Long = 0L,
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
        if (byteSize < 1024) "${byteSize}B" else "${String.format("%.1f", byteSize / 1024f)}KB"
    }
    val categoryLabel = remember(snippet.category) {
        snippet.category.ifBlank { "Text" }
    }

    // 🌟 智能检测是否因代码内容/标签命中检索关键字（解决搜内容但看不到理由的认知困惑）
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
                hapticStyle = HapticStyle.CONFIRM,
                onClick = onClick
            )
            .testTag("tree_snippet_row_${snippet.id}")
    ) {
        // 使用 height(IntrinsicSize.Min) 撑满左侧树形导轨真实行高，确保上下行垂直主干无缝连接
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .heightIn(min = 54.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 🌟 连贯微晶层级导轨（每层占用 20dp，绘制 L 型圆角分支线与贯通主干）
            TreeIndentGuides(
                depth = snippetNode.depth,
                isDark = isDark,
                isLeafItem = true,
                isLastChild = isLastChild,
                ancestorContinuationMask = ancestorContinuationMask
            )

            Spacer(modifier = Modifier.width(4.dp))

            // 🌟 30dp 马卡龙微晶 Squircle 语言徽标 + 金星收藏角标
            Box(contentAlignment = Alignment.TopEnd) {
                LanguageBadge(
                    category = snippet.category,
                    size = 30.dp
                )
                if (snippet.isStarred) {
                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = 3.dp.toPx()
                                translationY = (-2).dp.toPx()
                            }
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color(0xFF1E1B18) else Color.White)
                            .padding(0.5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Star.filled,
                            contentDescription = "已收藏",
                            tint = BrandAmber,
                            modifier = Modifier.size(9.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // 🌟 双行清爽信息架构：主行纯净标题，副行左对齐展示语言与体积元数据，彻底消除锯齿扫读感
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = snippet.title.ifBlank { "未命名代码片段" },
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 19.sp,
                        letterSpacing = (-0.15).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (isContentMatch) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = BrandAmber.copy(alpha = if (isDark) 0.18f else 0.12f)
                        ) {
                            Text(
                                text = "内容匹配",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandAmber,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Text(
                    text = "$categoryLabel · ${lineCount} 行 · $byteSizeLabel",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Normal,
                    style = LocalTextStyle.current.withTabularNumbers(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 更多操作按钮：手指旁轻巧浮出 HyperOS 4 风格锚点菜单（不压暗全屏、不打断视线）
            Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                IconButton(
                    onClick = {
                        haptics.tick()
                        isMenuOpen = true
                    },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.More.outlined,
                        contentDescription = "代码操作",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                        modifier = Modifier.size(16.dp)
                    )
                }

                SnippetAnchorMenu(
                    expanded = isMenuOpen,
                    snippet = snippet,
                    isDark = isDark,
                    onDismissRequest = { isMenuOpen = false },
                    onCopySnippet = {},
                    onToggleStar = onToggleStar,
                    onRename = onRename,
                    onMoveToFolder = onMoveToFolder,
                    onDelete = onDelete,
                    menuWidth = 188.dp
                )
            }
        }
    }
}

/**
 * 树形层级引导微缩进导轨 (TreeIndentGuides)
 * 配合父级 Row 的 height(IntrinsicSize.Min)，导线真正撑满整行高度并精准按祖先掩码续画，彻底消灭悬空碎线
 */
@Composable
private fun TreeIndentGuides(
    depth: Int,
    isDark: Boolean,
    isLeafItem: Boolean = true,
    isLastChild: Boolean = false,
    ancestorContinuationMask: Long = 0L
) {
    if (depth <= 0) return

    // =======================================================================
    // 步骤 4.1：精密工程微晶导轨绘制 (Canvas Tree Indent Guides)
    // 🌟 Xiaomi 17 120Hz 零 GC 铁律改造：
    // 1. 将 Stroke、Path 与尺寸预先通过 remember 缓存，严禁在 DrawScope 内部每一帧动态分配堆对象；
    // 2. 绘制分支线时调用 reusablePath.rewind() 复用几何管道，从物理底层杜绝滚动 GC 停顿与掉帧。
    // =======================================================================
    val guideLineColor = remember(isDark) {
        if (isDark) {
            Color.White.copy(alpha = 0.22f)
        } else {
            Color(0xFF787774).copy(alpha = 0.36f)
        }
    }

    val density = androidx.compose.ui.platform.LocalDensity.current
    val strokeWidthPx = remember(density) { with(density) { 1.25.dp.toPx() } }
    val cornerRadius = remember(density) { with(density) { 6.dp.toPx() } }
    val guideStroke = remember(strokeWidthPx) {
        Stroke(
            width = strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    }
    val reusablePath = remember { Path() }

    Row(
        modifier = Modifier.fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until depth) {
            val isCurrentLevel = (i == depth - 1)
            val shouldDrawAncestorLine = !isCurrentLevel && ((ancestorContinuationMask and (1L shl i)) != 0L)
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .fillMaxHeight()
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val centerX = size.width / 2f
                    val centerY = size.height / 2f

                    if (!isCurrentLevel) {
                        // 仅当该祖先层级在下方仍有兄弟节点时，才绘制贯穿整行高度的垂直导轨主干
                        if (shouldDrawAncestorLine) {
                            drawLine(
                                color = guideLineColor,
                                start = Offset(centerX, 0f),
                                end = Offset(centerX, size.height),
                                strokeWidth = strokeWidthPx
                            )
                        }
                    } else {
                        // 当前层级逻辑判断：区分叶子代码项与可折叠文件夹目录
                        if (isLeafItem) {
                            if (isLastChild) {
                                // 最后一个叶子节点：复用 Path 绘制 L 型柔滑圆角拐角分支线 (└──)，到底即止，不再向下延伸
                                reusablePath.rewind()
                                reusablePath.moveTo(centerX, 0f)
                                reusablePath.lineTo(centerX, (centerY - cornerRadius).coerceAtLeast(0f))
                                reusablePath.quadraticTo(centerX, centerY, centerX + cornerRadius, centerY)
                                reusablePath.lineTo(size.width, centerY)
                                drawPath(
                                    path = reusablePath,
                                    color = guideLineColor,
                                    style = guideStroke
                                )
                            } else {
                                // 中间叶子节点：垂直主轴贯穿到底部 (├──)，分支带柔滑过渡向右引出连接卡片
                                drawLine(
                                    color = guideLineColor,
                                    start = Offset(centerX, 0f),
                                    end = Offset(centerX, size.height),
                                    strokeWidth = strokeWidthPx
                                )
                                reusablePath.rewind()
                                reusablePath.moveTo(centerX, (centerY - cornerRadius).coerceAtLeast(0f))
                                reusablePath.quadraticTo(centerX, centerY, centerX + cornerRadius, centerY)
                                reusablePath.lineTo(size.width, centerY)
                                drawPath(
                                    path = reusablePath,
                                    color = guideLineColor,
                                    style = guideStroke
                                )
                            }
                        } else {
                            // 文件夹节点：绘制垂直贯通线，并在中点向右引出圆滑横线对接展开/收起 Chevron 图标
                            drawLine(
                                color = guideLineColor,
                                start = Offset(centerX, 0f),
                                end = Offset(centerX, if (isLastChild) (centerY - cornerRadius).coerceAtLeast(0f) else size.height),
                                strokeWidth = strokeWidthPx
                            )
                            reusablePath.rewind()
                            reusablePath.moveTo(centerX, (centerY - cornerRadius).coerceAtLeast(0f))
                            reusablePath.quadraticTo(centerX, centerY, centerX + cornerRadius, centerY)
                            reusablePath.lineTo(size.width, centerY)
                            drawPath(
                                path = reusablePath,
                                color = guideLineColor,
                                style = guideStroke
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 虚拟多叉树深度优先展平构造器 (buildFlattenedTree)
 *
 * 【算法核心原理解析】
 * 1. 为什么必须将树形结构扁平化？
 *    在 Jetpack Compose 中，若使用递归 Composable 嵌套 LazyColumn，会因父子滚动测量冲突而抛出异常；
 *    将树形拍平成单一平铺的 List<ExplorerTreeNode>，由外层单一 LazyColumn 流式渲染，
 *    即可天然复用 Compose 的虚拟化视口重组与滑动回收，实现百万级代码片段零卡顿！
 * 2. 算法核心步骤：
 *    - Step 1：将代码片段按照 normalizedFolderPath 聚类；
 *    - Step 2：拆解所有路径生成全量规范化目录链；
 *    - Step 3：提取顶级根目录列表进行升序排序；
 *    - Step 4：将根目录（未归档代码）作为 depth=0 节点优先置顶注入；
 *    - Step 5：递归对处于 expandedFolders 展开集合中的目录进行深度优先遍历 (DFS)，动态生成节点。
 *
 * @param snippets 经过当前搜索与标签筛选过滤后的代码实体列表
 * @param folders 用户已创建或系统中存在的所有有效目录路径列表
 * @param expandedFolders 当前处于展开状态的文件夹全路径集合（支持智能搜索穿透合并）
 * @return 线性排布的一维树节点序列，供 LazyColumn 直接高效绑定
 */
private fun buildFlattenedTree(
    snippets: List<SnippetEntity>,
    folders: List<String>,
    expandedFolders: Set<String>
): List<ExplorerTreeNode> {
    val result = mutableListOf<ExplorerTreeNode>()

    // 步骤 1：整理代码片段分组映射（以正斜杠规范化路径作为键）
    val snippetsByFolder = snippets.groupBy { it.normalizedFolderPath }

    // 步骤 2：收集并规范化所有涉及的文件夹全路径集合
    val allNormalizedFolders = LinkedHashSet<String>()
    folders.forEach { f ->
        val norm = f.trim().replace('\\', '/').trim('/')
        if (norm.isNotBlank()) allNormalizedFolders.add(norm)
    }
    snippets.forEach { s ->
        val norm = s.normalizedFolderPath
        if (norm.isNotBlank()) allNormalizedFolders.add(norm)
    }

    // 步骤 3：提取第一级顶级根目录集合并按字母升序排列
    val rootFolders = allNormalizedFolders
        .map { it.split('/').first() }
        .distinct()
        .sorted()

    // 步骤 4：优先纳管根目录未归档代码（深度 depth = 0，子项 depth = 1）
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

    // 步骤 5：深度优先遍历函数，递归展开并挂载子目录与直属代码片段
    fun appendFolderTree(currentPath: String, depth: Int) {
        val isExpanded = expandedFolders.contains(currentPath)
        val folderDisplayName = currentPath.substringAfterLast('/')
        val directSnippets = snippetsByFolder[currentPath] ?: emptyList()

        // 递归累计当前目录及其所有子目录下包含的代码片段总数
        val totalCount = snippets.count {
            it.normalizedFolderPath == currentPath || it.normalizedFolderPath.startsWith("$currentPath/")
        }

        // 注入当前文件夹节点
        result.add(
            ExplorerTreeNode.Folder(
                fullPath = currentPath,
                displayName = folderDisplayName,
                depth = depth,
                isExpanded = isExpanded,
                snippetCount = totalCount
            )
        )

        // 仅在当前目录处于展开态时，才递归遍历子目录与子代码
        if (isExpanded) {
            val subFolders = allNormalizedFolders
                .filter { it.startsWith("$currentPath/") }
                .map { sub ->
                    val relative = sub.removePrefix("$currentPath/")
                    currentPath + "/" + relative.split('/').first()
                }
                .distinct()
                .sorted()

            // 递归下钻子目录（层级深度递增 +1）
            subFolders.forEach { subFolderPath ->
                appendFolderTree(subFolderPath, depth + 1)
            }

            // 平铺直属于当前目录的代码片段叶子节点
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

    // 遍历所有顶级目录入口
    rootFolders.forEach { rootPath ->
        appendFolderTree(rootPath, depth = 0)
    }

    return result
}

/**
 * 空文件夹轻量微晶占位行 (TreeEmptyFolderRow)
 *
 * 【用户认知与交互反馈优化】
 * 1. 为什么需要显式的空目录占位行？
 *    当用户点击展开一个空文件夹时，若没有任何子节点弹出，容易产生“是否点击未生效”或“应用卡死”的困惑；
 * 2. 解决方案：
 *    - 插入虚拟的 [EmptyFolderPlaceholder] 节点；
 *    - 严格继承父级目录的 depth 深度，绘制连续的 [TreeIndentGuides] 阶梯导轨；
 *    - 呈现柔和斜体微晶提示框，明确告知“空文件夹 · 暂无代码片段”，消除等待焦虑。
 *
 * @param node 当前占位行所属的空目录树节点模型
 * @param isDark 是否处于暗黑模式
 * @param modifier 外部布局修饰符
 */
@Composable
private fun TreeEmptyFolderRow(
    node: ExplorerTreeNode.EmptyFolderPlaceholder,
    isDark: Boolean,
    ancestorContinuationMask: Long = 0L,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .heightIn(min = 44.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 阶梯导轨：严格与普通代码片段对齐，作为空目录唯一的子项闭合导线
        if (node.depth > 0) {
            TreeIndentGuides(
                depth = node.depth,
                isDark = isDark,
                isLeafItem = true,
                isLastChild = true,
                ancestorContinuationMask = ancestorContinuationMask
            )
        }

        Spacer(modifier = Modifier.width(6.dp))

        // 轻量微晶底座与斜体提示文本
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (isDark) Color(0x14FFFFFF) else Color(0x0A000000),
            modifier = Modifier.padding(vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                // 微小圆点占位符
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
