package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import android.app.Activity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SnippetEntity
import com.example.ui.components.icon.AppIcons
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandRose
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import com.example.ui.viewmodel.SnippetUiState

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
}

/**
 * 全屏极客资源管理器树形视图 (ExplorerTreeView - 方案 C)
 * 专为代码极客与桌面端沉浸体验打造，具备多层级缩进、层级连接导轨、折叠动画与单手微晶触感。
 * 遵循 Xiaomi 17 HyperOS 120Hz 零 GC 内存垃圾调校规范与 OLED 纯黑贴合。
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
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val haptics = rememberAppHaptics()
    val isScrolling = listState.isScrollInProgress

    // 🌟 P1 架构加固：Smart 90Hz Frame Rate Scheduler 独立赋能树形长列表
    DisposableEffect(isScrolling) {
        val window = (context as? Activity)?.window
        val layoutParams = window?.attributes
        if (layoutParams != null) {
            val targetRate = if (isScrolling) 90f else 0f
            if (layoutParams.preferredRefreshRate != targetRate) {
                layoutParams.preferredRefreshRate = targetRate
                window.attributes = layoutParams
            }
        }
        onDispose {
            val win = (context as? Activity)?.window
            val lp = win?.attributes
            if (lp != null && lp.preferredRefreshRate != 0f) {
                lp.preferredRefreshRate = 0f
                win.attributes = lp
            }
        }
    }

    // 🌟 树形结构展平算法（Flattened Visible Tree Calculation）
    // 纯无副作用预计算，避免重绘循环反复创建高开销临时对象
    val visibleNodes = remember(
        uiState.filteredSnippets,
        uiState.allFolders,
        uiState.expandedFolders
    ) {
        buildFlattenedTree(
            snippets = uiState.filteredSnippets,
            folders = uiState.allFolders,
            expandedFolders = uiState.expandedFolders
        )
    }

    // 🌟 P2 架构加固：全路径穿透提取集合（涵盖显式与所有多层隐式文件夹及其所有祖先层级）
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

    // 统计数据
    val totalFoldersCount = remember(allTreeFolderPaths) { allTreeFolderPaths.size }
    val totalSnippetsCount = remember(uiState.filteredSnippets) { uiState.filteredSnippets.size }

    // 是否全部已展开（覆盖所有显式/隐式层级文件夹）
    val isAllExpanded = remember(uiState.expandedFolders, allTreeFolderPaths) {
        val targetPaths = (allTreeFolderPaths + "").filter { it.isNotBlank() }
        targetPaths.isNotEmpty() && targetPaths.all { uiState.expandedFolders.contains(it) }
    }

    LazyColumn(
        state = listState,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("explorer_tree_view")
    ) {
        // 1. 极客树顶端操作岛与状态总览
        item(key = "tree_header_island") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                // 搜索栏
                TreeSearchBox(
                    searchQuery = uiState.searchQuery,
                    isDarkTheme = isDarkTheme,
                    onSearchChange = onSearchChange
                )

                Spacer(modifier = Modifier.height(8.dp))

                // 控制胶囊条
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 展开全部 / 收起全部按钮
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDarkTheme) Color(0x18FFFFFF) else Color(0x70F1F5F9),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isDarkTheme) Color(0x20FFFFFF) else Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .bouncyClickable(
                                    scaleDown = 0.92f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = {
                                        val targetPaths = (allTreeFolderPaths + "").filter { it.isNotBlank() }
                                        targetPaths.forEach { folder ->
                                            val isExp = uiState.expandedFolders.contains(folder)
                                            if (isAllExpanded && isExp) {
                                                onToggleFolderExpansion(folder)
                                            } else if (!isAllExpanded && !isExp) {
                                                onToggleFolderExpansion(folder)
                                            }
                                        }
                                    }
                                )
                                .testTag("btn_tree_toggle_expand_all")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = if (isAllExpanded) AppIcons.Action.ArrowUp else AppIcons.Action.ArrowDown,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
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

                        // 新建代码片段
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BrandEmerald.copy(alpha = if (isDarkTheme) 0.16f else 0.10f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                BrandEmerald.copy(alpha = 0.35f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .bouncyClickable(
                                    scaleDown = 0.92f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = onNewSnippetClick
                                )
                                .testTag("btn_tree_new_snippet")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.Add,
                                    contentDescription = null,
                                    tint = BrandEmerald,
                                    modifier = Modifier.size(13.dp)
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

                    // 新建文件夹小按钮
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BrandBlue.copy(alpha = if (isDarkTheme) 0.16f else 0.10f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            BrandBlue.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .bouncyClickable(
                                scaleDown = 0.92f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = onCreateFolder
                            )
                            .testTag("btn_tree_create_folder")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.CreateFolder.outlined,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(13.dp)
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

                Spacer(modifier = Modifier.height(6.dp))

                // 目录树信息指示微标签
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "EXPLORER TREE · 资源树",
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = "$totalFoldersCount 个目录 · $totalSnippetsCount 个片段",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }

        // 2. 空列表占位展示
        if (visibleNodes.isEmpty()) {
            item(key = "tree_empty_state") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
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
                            text = "可点击上方按钮新建文件夹或代码片段",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            // 3. 展平树节点逐项虚拟化渲染
            items(
                items = visibleNodes,
                key = { it.id },
                contentType = {
                    when (it) {
                        is ExplorerTreeNode.Folder -> "tree_folder_row"
                        is ExplorerTreeNode.Snippet -> "tree_snippet_row"
                    }
                }
            ) { node ->
                when (node) {
                    is ExplorerTreeNode.Folder -> {
                        TreeFolderRow(
                            folderNode = node,
                            isDark = isDarkTheme,
                            onToggleExpand = { onToggleFolderExpansion(node.fullPath) },
                            onRename = if (node.fullPath.isNotBlank()) { { onRenameFolder(node.fullPath) } } else null,
                            onDelete = if (node.fullPath.isNotBlank()) { { onDeleteFolder(node.fullPath) } } else null
                        )
                    }
                    is ExplorerTreeNode.Snippet -> {
                        TreeSnippetRow(
                            snippetNode = node,
                            isDark = isDarkTheme,
                            onClick = { onSnippetClick(node.snippet) },
                            onToggleStar = { onToggleStar(node.snippet.id) },
                            onRename = { onRenameSnippet(node.snippet) },
                            onMoveToFolder = { onMoveSnippetToFolder(node.snippet) },
                            onDelete = { onDeleteSnippet(node.snippet) }
                        )
                    }
                }
            }
        }
    }
}

/**
 * 树形搜索输入框组件
 */
@Composable
private fun TreeSearchBox(
    searchQuery: String,
    isDarkTheme: Boolean,
    onSearchChange: (String) -> Unit
) {
    val haptics = rememberAppHaptics()
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isDarkTheme) Color(0xB8151D2A) else Color(0xEEF8FAFF),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isDarkTheme) Color(0x20FFFFFF) else Color(0xFFCBD5E1)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = AppIcons.Action.Search,
                contentDescription = null,
                tint = if (searchQuery.isNotEmpty()) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            BasicTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                textStyle = TextStyle(
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                singleLine = true,
                cursorBrush = SolidColor(BrandBlue),
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "在极客资源树中即时过滤...",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier.weight(1f)
            )
            if (searchQuery.isNotEmpty()) {
                IconButton(
                    onClick = {
                        haptics.subtle()
                        onSearchChange("")
                    },
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Clear,
                        contentDescription = "清除",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * 树形文件夹行 (TreeFolderRow)
 * 带有深度对齐缩进、物理弹簧 Chevron、微晶高亮与单手防误触触觉
 */
@Composable
private fun TreeFolderRow(
    folderNode: ExplorerTreeNode.Folder,
    isDark: Boolean,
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
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "tree_chevron_rotation"
    )

    val rowBackground = if (folderNode.isExpanded) {
        BrandBlue.copy(alpha = if (isDark) 0.08f else 0.04f)
    } else {
        Color.Transparent
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = rowBackground,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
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
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 深度缩进与层级导轨 (Tree Guide Rails)
            TreeIndentGuides(depth = folderNode.depth, isDark = isDark)

            // 折叠/展开 Chevron 箭头
            Icon(
                imageVector = AppIcons.Action.Forward,
                contentDescription = if (folderNode.isExpanded) "折叠" else "展开",
                tint = if (folderNode.isExpanded) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(16.dp)
                    .rotate(chevronRotation)
            )

            Spacer(modifier = Modifier.width(4.dp))

            // 文件夹发光图标
            Icon(
                imageVector = if (folderNode.isExpanded) AppIcons.Settings.FolderOpen.outlined else AppIcons.Settings.Folder.outlined,
                contentDescription = null,
                tint = if (folderNode.isExpanded) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )

            Spacer(modifier = Modifier.width(8.dp))

            // 文件夹名称
            Text(
                text = folderNode.displayName.ifBlank { "根目录 (未归档)" },
                fontSize = 13.5.sp,
                fontWeight = if (folderNode.isExpanded) FontWeight.Bold else FontWeight.Medium,
                color = if (folderNode.isExpanded) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // 片段计数小胶囊
            if (folderNode.snippetCount > 0) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isDark) Color(0x1FFFFFFF) else Color(0x10000000),
                    modifier = Modifier.padding(horizontal = 4.dp)
                ) {
                    Text(
                        text = "${folderNode.snippetCount}",
                        fontSize = 10.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
                                    Icon(AppIcons.Action.Rename.outlined, contentDescription = null, modifier = Modifier.size(16.dp))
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
                                    Icon(AppIcons.Action.Delete.outlined, contentDescription = null, tint = BrandRose, modifier = Modifier.size(16.dp))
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
                Spacer(modifier = Modifier.width(8.dp))
            }
        }
    }
}

/**
 * 树形代码片段叶子行 (TreeSnippetRow)
 * 专为极客资源管理器优化的紧凑行高（38dp），具有语言微标识、星标状态与轻量操作
 */
@Composable
private fun TreeSnippetRow(
    snippetNode: ExplorerTreeNode.Snippet,
    isDark: Boolean,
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

    val langColor = remember(snippet.category) {
        when (snippet.category.lowercase()) {
            "kotlin" -> BrandPurple
            "javascript", "typescript" -> BrandAmber
            "python" -> BrandBlue
            "html", "markdown" -> BrandRose
            "css" -> BrandCyan
            "java" -> BrandAmber
            "sql" -> BrandEmerald
            else -> BrandCyan
        }
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .bouncyClickable(
                scaleDown = 0.985f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
            .testTag("tree_snippet_row_${snippet.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 深度缩进与层级导轨
            TreeIndentGuides(depth = snippetNode.depth, isDark = isDark)

            Spacer(modifier = Modifier.width(18.dp))

            // 语言识别微圆点
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(langColor)
            )

            Spacer(modifier = Modifier.width(10.dp))

            // 代码片段标题
            Text(
                text = snippet.title.ifBlank { "未命名代码片段" },
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // 语法标签微字样
            Text(
                text = snippet.category.lowercase(),
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // 星标收藏（扩展触控靶心至 34dp，视觉图标保持 15dp）
            IconButton(
                onClick = {
                    haptics.tick()
                    onToggleStar()
                },
                modifier = Modifier.size(34.dp)
            ) {
                Icon(
                    imageVector = if (snippet.isStarred) AppIcons.Action.Star.filled else AppIcons.Action.Star.outlined,
                    contentDescription = "星标收藏",
                    tint = if (snippet.isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(15.dp)
                )
            }

            // 极客卡片更多操作（扩展触控靶心至 34dp，视觉图标保持 15dp）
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
                        contentDescription = "代码操作",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier.size(15.dp)
                    )
                }

                DropdownMenu(
                    expanded = isMenuOpen,
                    onDismissRequest = { isMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("重命名", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(AppIcons.Action.Rename.outlined, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        onClick = {
                            isMenuOpen = false
                            onRename()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("移动至文件夹", fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(AppIcons.Settings.Folder.outlined, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        onClick = {
                            isMenuOpen = false
                            onMoveToFolder()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("删除代码", fontSize = 13.sp, color = BrandRose) },
                        leadingIcon = {
                            Icon(AppIcons.Action.Delete.outlined, contentDescription = null, tint = BrandRose, modifier = Modifier.size(16.dp))
                        },
                        onClick = {
                            isMenuOpen = false
                            onDelete()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))
        }
    }
}

/**
 * 树形层级引导微缩进导轨 (TreeIndentGuides)
 * 在不同层级绘制细致的 1dp 微晶导轨虚线，赋予界面 IDE 般的专业精致感
 */
@Composable
private fun TreeIndentGuides(
    depth: Int,
    isDark: Boolean
) {
    if (depth <= 0) {
        Spacer(modifier = Modifier.width(6.dp))
        return
    }

    val guideLineColor = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color(0xFFCBD5E1).copy(alpha = 0.75f)
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(depth) {
            Box(
                modifier = Modifier
                    .width(18.dp)
                    .height(26.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(26.dp)
                        .background(guideLineColor)
                )
            }
        }
    }
}

/**
 * 树形数据展平构造器 (buildFlattenedTree)
 * 支持无限层级文件夹路径拆解、排序与展开状态过滤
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
    // 找出所有顶层文件夹（不包含 '/' 的路径）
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

    // 5. 递归/层级遍历所有顶级文件夹
    fun appendFolderTree(currentPath: String, depth: Int) {
        val isExpanded = expandedFolders.contains(currentPath)
        val folderDisplayName = currentPath.substringAfterLast('/')
        val directSnippets = snippetsByFolder[currentPath] ?: emptyList()

        // 计算该文件夹下全部（含子孙）片段数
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
            // 先添加直接位于该目录下的子文件夹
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

            // 再添加直接归属于该文件夹的代码片段
            directSnippets.forEach { snippet ->
                result.add(ExplorerTreeNode.Snippet(snippet = snippet, depth = depth + 1))
            }
        }
    }

    rootFolders.forEach { rootPath ->
        appendFolderTree(rootPath, depth = 0)
    }

    return result
}
