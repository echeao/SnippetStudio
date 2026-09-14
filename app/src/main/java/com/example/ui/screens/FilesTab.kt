package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import com.example.ui.components.icon.AppIcons
import com.example.ui.components.icon.AppIconBadge
import com.example.ui.components.icon.IconBadgeSize
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import android.app.Activity
import android.os.Build
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeLanguage
import com.example.data.model.FolderLayoutMode
import com.example.data.model.ModernFolderStyle
import com.example.data.model.SnippetEntity
import com.example.ui.components.CompactSnippetCard
import com.example.ui.components.CompactSnippetCardSkeleton
import com.example.ui.components.ExplorerTreeView
import com.example.ui.components.FolderAccordionHeader
import com.example.ui.components.FolderBreadcrumbBar
import com.example.ui.components.FolderGalleryCard
import com.example.ui.components.SnippetCard
import com.example.ui.components.SnippetCardSkeleton
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.theme.CardShapeSmall
import com.example.ui.theme.CardShapePill
import com.example.ui.theme.tactileCardSurface
import com.example.ui.theme.SoftAmbientShadowWarm
import com.example.ui.theme.SoftSpotShadowWarm
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import com.example.ui.viewmodel.SnippetUiState
import com.example.ui.viewmodel.SortOption

import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.style.TextAlign

@Composable
fun FilesTab(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onToggleThemeMode: () -> Unit,
    onToggleViewMode: () -> Unit = {},
    onToggleModernFolderStyle: () -> Unit = {},
    onToggleFolderExpansion: (String) -> Unit = {},
    onNavigateIntoGalleryFolder: (String) -> Unit = {},
    onNavigateUpGalleryFolder: () -> Unit = {},
    onSearchChange: (String) -> Unit,
    onFilterSelect: (String) -> Unit,
    onSortSelect: (SortOption) -> Unit,
    onSnippetClick: (SnippetEntity) -> Unit,
    onToggleStar: (Long) -> Unit,
    onDeleteSnippet: (SnippetEntity) -> Unit,
    onCopySnippet: () -> Unit,
    onNewSnippetClick: () -> Unit,
    onNavigateToGit: () -> Unit = {},
    onLoadSampleSnippets: () -> Unit = {},
    onExportSnippetToLocalFolder: (SnippetEntity) -> Unit = {},
    onRenameSnippet: (SnippetEntity) -> Unit = {},
    onSelectFolder: (String?) -> Unit = {},
    onCreateFolder: () -> Unit = {},
    onRenameFolder: (String) -> Unit = {},
    onDeleteFolder: (String) -> Unit = {},
    onMoveSnippetToFolder: (SnippetEntity) -> Unit = {},
    onToggleFolderLayoutMode: () -> Unit = {},
    onSetFolderLayoutMode: (FolderLayoutMode) -> Unit = {},
    onSetModernFolderStyle: (ModernFolderStyle) -> Unit = {},
    onExpandAllFolders: (List<String>) -> Unit = {},
    onCollapseAllFolders: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    var isSortMenuOpen by remember { mutableStateOf(false) }

    // 🌟 核心性能与体验调优：解决 Compose 异步防抖流导致的搜索框光标跳到开头与退格卡顿
    // 本地维护 TextFieldValue 直接驱动 IME 与输入框渲染，保证光标选择区（Selection）完全由用户手指与输入法即时接管；
    // 避免打字与删除时受 ViewModel 端 100ms debounce 防抖流水线异步状态回冲刷而丢焦跳字。
    var searchTextFieldValue by remember {
        mutableStateOf(TextFieldValue(text = uiState.searchQuery, selection = TextRange(uiState.searchQuery.length)))
    }

    // 当外部主动重设搜索词（如分类切换清空、外部还原等）且与当前本地文本不一致时执行防御性同步
    LaunchedEffect(uiState.searchQuery) {
        if (uiState.searchQuery != searchTextFieldValue.text) {
            searchTextFieldValue = TextFieldValue(
                text = uiState.searchQuery,
                selection = TextRange(uiState.searchQuery.length)
            )
        }
    }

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

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val effectiveTreeBottomPadding = maxOf(navBarBottom + 140.dp, imeBottom + 16.dp)
    val effectiveListBottomPadding = maxOf(navBarBottom + 112.dp, imeBottom + 16.dp)

    val listState = rememberLazyListState()
    val isScrolling = listState.isScrollInProgress

    // 🌟 紧凑卡片左滑操作抽屉状态管理（单开互斥机制与滚动防误触保护）
    var revealedSnippetId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(isScrolling) {
        if (isScrolling && revealedSnippetId != null) {
            revealedSnippetId = null
        }
    }

    // 🌟 HyperOS & Xiaomi 17 动态甜点刷新率调度器 (Smart 90Hz Frame Rate Scheduler)
    // 借鉴系统笔记等系统级应用的流体渲染策略：
    // 当检测到列表处于用户滑动/高速惯性飞甩中时，向 Window 调度申请首选 90Hz（单帧预算由 8.33ms 拓展至 11.11ms，增加 33% 黄金时间缓冲）；
    // 配合卡片已实施的轻量化与行号集中渲染，实现 100% 满血 90fps 稳定输出，彻底消灭掉帧与微顿挫；
    // 一旦滑动停止进入静止状态，即刻恢复 0f 移交系统 LTPO 硬件驱动，允许屏幕降频至 1Hz 深度节能。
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

    // 🌟 方案 A：手风琴分组数据（根目录在前，其余字母序排序）
    val foldersWithSnippets = remember(uiState.filteredSnippets, uiState.allFolders) {
        val map = uiState.filteredSnippets.groupBy { it.normalizedFolderPath }
        val keys = LinkedHashSet<String>()
        // 1. 根目录 (未归档) 优先排在最前
        keys.add("")
        // 2. 系统中已有文件夹排序
        keys.addAll(uiState.allFolders.map { it.trim().replace('\\', '/').trim('/') }.filter { it.isNotBlank() }.sorted())
        // 3. 代码片段自身的文件夹
        keys.addAll(map.keys.filter { it.isNotBlank() }.sorted())

        keys.map { folderKey ->
            folderKey to (map[folderKey] ?: emptyList())
        }
    }

    // 🌟 方案 B：双层画廊状态预计算（双列卡片切块、各文件夹片段计数映射、根目录未归档列表、下钻子片段列表）
    val folderChunks = remember(uiState.allFolders) { uiState.allFolders.chunked(2) }
    val folderCounts = remember(uiState.filteredSnippets) {
        uiState.filteredSnippets.groupingBy { it.normalizedFolderPath }.eachCount()
    }
    val rootSnippets = remember(uiState.filteredSnippets) {
        uiState.filteredSnippets.filter { it.normalizedFolderPath.isBlank() }
    }
    val subSnippets = remember(uiState.filteredSnippets, uiState.galleryCurrentPath) {
        val active = uiState.galleryCurrentPath?.trim()?.replace('\\', '/')?.trim('/')
        if (active.isNullOrBlank()) emptyList()
        else uiState.filteredSnippets.filter { it.normalizedFolderPath == active }
    }

    val subtleLineStart = remember(isDarkTheme) {
        androidx.compose.ui.graphics.Brush.horizontalGradient(
            colors = listOf(
                androidx.compose.ui.graphics.Color.Transparent,
                if (isDarkTheme) androidx.compose.ui.graphics.Color(0x33FFFFFF) else androidx.compose.ui.graphics.Color(0x5594A3B8)
            )
        )
    }
    val subtleLineEnd = remember(isDarkTheme) {
        androidx.compose.ui.graphics.Brush.horizontalGradient(
            colors = listOf(
                if (isDarkTheme) androidx.compose.ui.graphics.Color(0x33FFFFFF) else androidx.compose.ui.graphics.Color(0x5594A3B8),
                androidx.compose.ui.graphics.Color.Transparent
            )
        )
    }

    // 🌟 方案 C：极客资源管理器树形视图物理隔离接管分支 (ExplorerTreeView)
    // 独立全屏组件渲染，彻底杜绝多种手势与导航回退栈在同一界面相互竞争引发隐性 Bug
    if (uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE) {
        ExplorerTreeView(
            uiState = uiState,
            isDarkTheme = isDarkTheme,
            onSnippetClick = onSnippetClick,
            onToggleStar = onToggleStar,
            onDeleteSnippet = onDeleteSnippet,
            onRenameSnippet = onRenameSnippet,
            onMoveSnippetToFolder = onMoveSnippetToFolder,
            onToggleFolderExpansion = onToggleFolderExpansion,
            onCreateFolder = onCreateFolder,
            onRenameFolder = onRenameFolder,
            onDeleteFolder = onDeleteFolder,
            onNewSnippetClick = onNewSnippetClick,
            onSearchChange = onSearchChange,
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = statusBarTop + 24.dp,
                bottom = effectiveTreeBottomPadding
            ),
            listState = listState,
            onToggleThemeMode = onToggleThemeMode,
            onToggleFolderLayoutMode = onToggleFolderLayoutMode,
            onSetFolderLayoutMode = onSetFolderLayoutMode,
            onSetModernFolderStyle = onSetModernFolderStyle,
            onFilterSelect = onFilterSelect,
            onSortSelect = onSortSelect,
            onExpandAllFolders = onExpandAllFolders,
            onCollapseAllFolders = onCollapseAllFolders,
            modifier = modifier
        )
        return
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag("screen_files"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = statusBarTop + 24.dp,
            bottom = effectiveListBottomPadding
        ),
        verticalArrangement = Arrangement.spacedBy(if (uiState.isCompactView) 8.dp else 14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 6.dp)
                ) {
                    Text(
                        text = "文件仓库",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    val folderStyleLabel = if (uiState.modernFolderStyle == ModernFolderStyle.ACCORDION) "手风琴" else "画廊"
                    val viewModeLabel = if (uiState.isCompactView) "紧凑" else "详细"
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "共 ${uiState.snippets.size} 个片段",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = folderStyleLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = viewModeLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 文件夹排布样式切换按钮 (手风琴列表 vs 双层画廊卡片 vs 极客资源树)
                    var isLayoutStyleMenuOpen by remember { mutableStateOf(false) }
                    Box {
                        FilledIconButton(
                            onClick = {
                                haptics.quickRise()
                                isLayoutStyleMenuOpen = true
                            },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = BrandBlue
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("btn_toggle_modern_folder_style")
                        ) {
                            Icon(
                                imageVector = if (uiState.modernFolderStyle == ModernFolderStyle.ACCORDION) AppIcons.Nav.Files.outlined else AppIcons.Nav.Dashboard.outlined,
                                contentDescription = "切换文件夹排布模式",
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = isLayoutStyleMenuOpen,
                            onDismissRequest = { isLayoutStyleMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "手风琴折叠列表",
                                        fontWeight = if (uiState.folderLayoutMode == FolderLayoutMode.MODERN && uiState.modernFolderStyle == ModernFolderStyle.ACCORDION) FontWeight.Bold else FontWeight.Normal,
                                        color = if (uiState.folderLayoutMode == FolderLayoutMode.MODERN && uiState.modernFolderStyle == ModernFolderStyle.ACCORDION) BrandBlue else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                leadingIcon = {
                                    Icon(AppIcons.Nav.Files.outlined, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    haptics.confirm()
                                    isLayoutStyleMenuOpen = false
                                    onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                                    onSetModernFolderStyle(ModernFolderStyle.ACCORDION)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "双层画廊大卡片",
                                        fontWeight = if (uiState.folderLayoutMode == FolderLayoutMode.MODERN && uiState.modernFolderStyle == ModernFolderStyle.GALLERY) FontWeight.Bold else FontWeight.Normal,
                                        color = if (uiState.folderLayoutMode == FolderLayoutMode.MODERN && uiState.modernFolderStyle == ModernFolderStyle.GALLERY) BrandBlue else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                leadingIcon = {
                                    Icon(AppIcons.Nav.Dashboard.outlined, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    haptics.confirm()
                                    isLayoutStyleMenuOpen = false
                                    onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                                    onSetModernFolderStyle(ModernFolderStyle.GALLERY)
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "极客资源管理器树",
                                        fontWeight = if (uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE) FontWeight.Bold else FontWeight.Normal,
                                        color = if (uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE) BrandBlue else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                leadingIcon = {
                                    Icon(AppIcons.Action.CreateFolder.outlined, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                onClick = {
                                    haptics.confirm()
                                    isLayoutStyleMenuOpen = false
                                    onSetFolderLayoutMode(FolderLayoutMode.CLASSIC_TREE)
                                }
                            )
                        }
                    }

                    // 视图模式切换按钮 (卡片详细视图 vs 紧凑极速视图，换装专属ViewAgenda/TableRows图标)
                    FilledIconButton(
                        onClick = {
                            haptics.tick()
                            onToggleViewMode()
                        },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (uiState.isCompactView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(38.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .testTag("btn_toggle_view_mode")
                    ) {
                        Icon(
                            imageVector = if (uiState.isCompactView) AppIcons.Action.TableRows.outlined else AppIcons.Action.ViewAgenda.outlined,
                            contentDescription = if (uiState.isCompactView) "切换为卡片详细视图" else "切换为紧凑极速视图",
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Sort button with dropdown
                    Box {
                        FilledIconButton(
                            onClick = {
                                haptics.quickRise()
                                isSortMenuOpen = true
                            },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .size(38.dp)
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("btn_toggle_sort")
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
                                        haptics.confirm()
                                        onSortSelect(option)
                                        isSortMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Day/Night Mode Switch Button
                    FilledIconButton(
                        onClick = {
                            haptics.confirm()
                            onToggleThemeMode()
                        },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(38.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .testTag("btn_theme_toggle_files")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) AppIcons.Settings.LightMode.outlined else AppIcons.Settings.DarkMode.outlined,
                            contentDescription = if (isDarkTheme) "切换为白昼模式" else "切换为暗夜模式",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // 🌟 2. 悬浮微浮雕搜索岛 (接入全应用统一触感卡片表面系统，消灭脏灰生硬描边)
        item {
            Surface(
                shape = CardShapeSmall,
                color = androidx.compose.ui.graphics.Color.Transparent,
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
                            // 仅在纯文本内容发生真实变更时向 ViewModel 派发防抖搜索，光标变动不触发数据重算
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
                            .testTag("input_main_search")
                    )

                    AnimatedVisibility(visible = searchTextFieldValue.text.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                haptics.subtle()
                                searchTextFieldValue = TextFieldValue("")
                                onSearchChange("")
                            },
                            modifier = Modifier.size(24.dp).testTag("btn_clear_search")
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

        // 🌟 2.5 现代化文件夹导航控制条 (Folder Navigation Island)
        item(key = "modern_folder_island") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiState.modernFolderStyle == ModernFolderStyle.ACCORDION) {
                    val allFoldersList = remember(uiState.allFolders) {
                        uiState.allFolders + ""
                    }
                    val isAllExpanded = remember(uiState.expandedFolders, allFoldersList) {
                        allFoldersList.isNotEmpty() && allFoldersList.all { uiState.expandedFolders.contains(it) }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 一键展开全部 / 折叠全部胶囊
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDarkTheme) androidx.compose.ui.graphics.Color(0x18FFFFFF) else androidx.compose.ui.graphics.Color(0x70F1F5F9),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isDarkTheme) androidx.compose.ui.graphics.Color(0x20FFFFFF) else androidx.compose.ui.graphics.Color(0xFFCBD5E1)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .bouncyClickable(
                                    scaleDown = 0.92f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = {
                                        allFoldersList.forEach { folder ->
                                            val isExp = uiState.expandedFolders.contains(folder)
                                            if (isAllExpanded && isExp) {
                                                onToggleFolderExpansion(folder)
                                            } else if (!isAllExpanded && !isExp) {
                                                onToggleFolderExpansion(folder)
                                            }
                                        }
                                    }
                                )
                                .testTag("btn_toggle_expand_all")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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
                    }
                } else {
                    // 画廊模式下的标题指示
                    Text(
                        text = if (uiState.galleryCurrentPath == null) "画廊分类 (${uiState.allFolders.size})" else "当前下钻目录",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 右侧操作胶囊组：新建代码 + 新建文件夹
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 🌟 新建代码小胶囊
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BrandEmerald.copy(alpha = if (isDarkTheme) 0.16f else 0.10f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            BrandEmerald.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .bouncyClickable(
                                scaleDown = 0.92f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = onNewSnippetClick
                            )
                            .testTag("btn_modern_new_snippet")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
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

                    // 🌟 新建文件夹小胶囊
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BrandBlue.copy(alpha = if (isDarkTheme) 0.16f else 0.10f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            BrandBlue.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .bouncyClickable(
                                scaleDown = 0.92f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = onCreateFolder
                            )
                            .testTag("btn_create_folder")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.CreateFolder.outlined,
                                contentDescription = "新建文件夹",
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
        }

        // 🌟 3. 马卡龙温润微凸药丸胶囊 (CardShapePill 满药丸圆角，纯白微浮雕与漫反射阴影)
        item {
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
                        .testTag("filter_pill_$tagKey")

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

        // List of Snippets with Smooth Physics Item Animations
        if (uiState.isLoading) {
            if (uiState.isCompactView) {
                items(6) {
                    CompactSnippetCardSkeleton(
                        isDark = isDarkTheme,
                        modifier = Modifier.animateItem()
                    )
                }
            } else {
                items(3) {
                    SnippetCardSkeleton(
                        isDark = isDarkTheme,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        } else if (uiState.snippets.isEmpty()) {
            // 🌟 方案 A 架构解耦：新安装/清空后代码库 0 污染状态，呈现高质感新手起步引导卡片
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppIconBadge(
                            icon = AppIcons.Editor.Code.outlined,
                            tint = MaterialTheme.colorScheme.primary,
                            size = IconBadgeSize.HERO
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "开启您的代码片段库",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "代码库当前纯净为空。您可以从预设模板极速新建、连接 Git 仓库拉取已有资产，或按需导入演示示例体验。",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                        Spacer(modifier = Modifier.height(20.dp))

                        // 操作按钮 1：从模板极速新建
                        Button(
                            onClick = onNewSnippetClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.fillMaxWidth().height(42.dp)
                        ) {
                            Icon(AppIcons.Action.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("从模板新建代码", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 操作按钮 2：前往 Git 同步
                            OutlinedButton(
                                onClick = onNavigateToGit,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(38.dp)
                            ) {
                                Icon(
                                    AppIcons.Cloud.CloudSync.outlined,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Git 同步", fontSize = 12.5.sp)
                            }

                            // 操作按钮 3：按需载入示例
                            TextButton(
                                onClick = onLoadSampleSnippets,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(38.dp)
                            ) {
                                Icon(
                                    AppIcons.Editor.FastBolt.outlined,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("体验演示示例", fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        } else if (uiState.filteredSnippets.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AppIconBadge(
                            icon = AppIcons.Action.Search,
                            tint = MaterialTheme.colorScheme.primary,
                            size = IconBadgeSize.HERO
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "未检索到匹配的代码片段",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "可尝试切换上方分类标签，或点击右上方新建片段",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            if (uiState.modernFolderStyle == ModernFolderStyle.ACCORDION) {
                // =========================================================================
                // 方案 A：微晶手风琴折叠分组 (Accordion Grouped View)
                // 52dp 满宽整行可点，单手滑动手感最佳，展开即见代码，零页面跳转割裂
                // =========================================================================
                foldersWithSnippets.forEach { (folderKey, groupSnippets) ->
                    val isExpanded = uiState.expandedFolders.contains(folderKey)

                    // 文件夹手风琴标头卡片
                    item(key = "accordion_header_$folderKey", contentType = "accordion_header") {
                        FolderAccordionHeader(
                            folderName = folderKey,
                            snippetCount = groupSnippets.size,
                            isExpanded = isExpanded,
                            isDark = isDarkTheme,
                            onToggleExpand = { onToggleFolderExpansion(folderKey) },
                            onRename = if (folderKey.isNotEmpty()) { { onRenameFolder(folderKey) } } else null,
                            onDelete = if (folderKey.isNotEmpty()) { { onDeleteFolder(folderKey) } } else null
                        )
                    }

                    // 展开的代码片段列表
                    if (isExpanded) {
                        if (groupSnippets.isEmpty()) {
                            item(key = "accordion_empty_$folderKey", contentType = "accordion_empty") {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "此文件夹暂无代码片段，点击右上角新建或长按其他代码移动至此",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        } else {
                            items(
                                items = groupSnippets,
                                key = { it.id },
                                contentType = { if (uiState.isCompactView) "compact_snippet_card" else "snippet_card" }
                            ) { snippet ->
                                val itemAnimationModifier = Modifier.animateItem(
                                    fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    fadeOutSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioLowBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                                SnippetCardItem(
                                    snippet = snippet,
                                    uiState = uiState,
                                    isRevealed = revealedSnippetId == snippet.id,
                                    onRevealChange = { isRevealed ->
                                        revealedSnippetId = if (isRevealed) snippet.id else null
                                    },
                                    onSnippetClick = onSnippetClick,
                                    onToggleStar = onToggleStar,
                                    onDeleteSnippet = onDeleteSnippet,
                                    onCopySnippet = onCopySnippet,
                                    onExportSnippetToLocalFolder = onExportSnippetToLocalFolder,
                                    onRenameSnippet = onRenameSnippet,
                                    onMoveSnippetToFolder = onMoveSnippetToFolder,
                                    modifier = itemAnimationModifier
                                )
                            }
                        }
                    }
                }
            } else {
                // =========================================================================
                // 方案 B：双层画廊下钻大卡片 (Gallery Drill-down View)
                // 2 列微晶大卡片网格，顶部面包屑回退导航，零视觉过载，层级严谨
                // =========================================================================
                if (uiState.galleryCurrentPath == null) {
                    // 顶层画廊大卡片网格（直接呈现，消除与上方画廊分类标题的重复冲突）
                    if (folderChunks.isNotEmpty()) {
                        items(folderChunks, key = { chunk -> "gallery_chunk_${chunk.joinToString()}" }) { chunk ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                chunk.forEach { folder ->
                                    val norm = folder.trim().replace('\\', '/').trim('/')
                                    val count = folderCounts[norm] ?: 0
                                    FolderGalleryCard(
                                        folderName = folder,
                                        snippetCount = count,
                                        isDark = isDarkTheme,
                                        onClick = { onNavigateIntoGalleryFolder(folder) },
                                        onRename = { onRenameFolder(folder) },
                                        onDelete = { onDeleteFolder(folder) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (chunk.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // 根目录未归档代码卡片
                    item(key = "gallery_unfiled_header") {
                        Text(
                            text = "根目录未归档代码 (${rootSnippets.size})",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                        )
                    }
                    items(
                        items = rootSnippets,
                        key = { it.id },
                        contentType = { if (uiState.isCompactView) "compact_snippet_card" else "snippet_card" }
                    ) { snippet ->
                        val itemAnimationModifier = Modifier.animateItem(
                            fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            fadeOutSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            placementSpec = spring(
                                dampingRatio = Spring.DampingRatioLowBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            )
                        )
                        SnippetCardItem(
                            snippet = snippet,
                            uiState = uiState,
                            isRevealed = revealedSnippetId == snippet.id,
                            onRevealChange = { isRevealed ->
                                revealedSnippetId = if (isRevealed) snippet.id else null
                            },
                            onSnippetClick = onSnippetClick,
                            onToggleStar = onToggleStar,
                            onDeleteSnippet = onDeleteSnippet,
                            onCopySnippet = onCopySnippet,
                            onExportSnippetToLocalFolder = onExportSnippetToLocalFolder,
                            onRenameSnippet = onRenameSnippet,
                            onMoveSnippetToFolder = onMoveSnippetToFolder,
                            modifier = itemAnimationModifier
                        )
                    }
                } else {
                    // 下钻进入指定子目录视图
                    val activePath = uiState.galleryCurrentPath ?: ""

                    // 动态微晶面包屑条
                    item(key = "gallery_sub_breadcrumb") {
                        FolderBreadcrumbBar(
                            currentPath = activePath,
                            isDark = isDarkTheme,
                            onNavigateUp = onNavigateUpGalleryFolder,
                            onRenameCurrentFolder = { onRenameFolder(activePath) },
                            onDeleteCurrentFolder = { onDeleteFolder(activePath) }
                        )
                    }

                    if (subSnippets.isEmpty()) {
                        item(key = "gallery_sub_empty") {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "此文件夹暂无代码片段",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "点击新建代码片段，或在其他卡片长按移动至此处",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    } else {
                        items(
                            items = subSnippets,
                            key = { it.id },
                            contentType = { if (uiState.isCompactView) "compact_snippet_card" else "snippet_card" }
                        ) { snippet ->
                            val itemAnimationModifier = Modifier.animateItem(
                                fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                fadeOutSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                placementSpec = spring(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )
                            )
                            SnippetCardItem(
                                snippet = snippet,
                                uiState = uiState,
                                isRevealed = revealedSnippetId == snippet.id,
                                onRevealChange = { isRevealed ->
                                    revealedSnippetId = if (isRevealed) snippet.id else null
                                },
                                onSnippetClick = onSnippetClick,
                                onToggleStar = onToggleStar,
                                onDeleteSnippet = onDeleteSnippet,
                                onCopySnippet = onCopySnippet,
                                onExportSnippetToLocalFolder = onExportSnippetToLocalFolder,
                                onRenameSnippet = onRenameSnippet,
                                onMoveSnippetToFolder = onMoveSnippetToFolder,
                                modifier = itemAnimationModifier
                            )
                        }
                    }
                }
            }

            // 🌟 列表终点优雅微晶落款 (End of List Endcap)
            item(key = "end_of_list_endcap") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(1.dp)
                            .background(subtleLineStart)
                    )
                    val hasCollapsedPopulatedFolders = remember(foldersWithSnippets, uiState.expandedFolders, uiState.modernFolderStyle) {
                        uiState.modernFolderStyle == ModernFolderStyle.ACCORDION &&
                                foldersWithSnippets.any { (f, list) -> list.isNotEmpty() && !uiState.expandedFolders.contains(f) }
                    }
                    val endcapLabel = if (hasCollapsedPopulatedFolders) "• 部分目录已收起 •" else "• ALL SNIPPETS LOADED •"
                    Text(
                        text = endcapLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            letterSpacing = 1.6.sp,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(1.dp)
                            .background(subtleLineEnd)
                    )
                }
            }
        }
    }
}

/**
 * 代码卡片通用渲染适配器
 * 自动根据 uiState.isCompactView 在紧凑极速视图与卡片详细视图间派发
 */
@Composable
private fun SnippetCardItem(
    snippet: SnippetEntity,
    uiState: SnippetUiState,
    isRevealed: Boolean,
    onRevealChange: (Boolean) -> Unit,
    onSnippetClick: (SnippetEntity) -> Unit,
    onToggleStar: (Long) -> Unit,
    onDeleteSnippet: (SnippetEntity) -> Unit,
    onCopySnippet: () -> Unit,
    onExportSnippetToLocalFolder: (SnippetEntity) -> Unit,
    onRenameSnippet: (SnippetEntity) -> Unit,
    onMoveSnippetToFolder: (SnippetEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.isCompactView) {
        CompactSnippetCard(
            snippet = snippet,
            onClick = { onSnippetClick(snippet) },
            onToggleStar = { onToggleStar(snippet.id) },
            onDelete = { onDeleteSnippet(snippet) },
            onCopy = onCopySnippet,
            onExportLocalFolder = { onExportSnippetToLocalFolder(snippet) },
            onRename = { onRenameSnippet(snippet) },
            onMoveToFolder = { onMoveSnippetToFolder(snippet) },
            isRevealed = isRevealed,
            onExpandedChanged = onRevealChange,
            modifier = modifier
        )
    } else {
        SnippetCard(
            snippet = snippet,
            themeType = uiState.currentTheme,
            codeFont = uiState.codeFont,
            onClick = { onSnippetClick(snippet) },
            onToggleStar = { onToggleStar(snippet.id) },
            onDelete = { onDeleteSnippet(snippet) },
            onCopy = onCopySnippet,
            onExportLocalFolder = { onExportSnippetToLocalFolder(snippet) },
            onRename = { onRenameSnippet(snippet) },
            onMoveToFolder = { onMoveSnippetToFolder(snippet) },
            modifier = modifier
        )
    }
}

/**
 * 微晶文件夹筛选胶囊组件 (FolderFilterPill)
 * 采用 12dp 黄金微晶圆角与流光按压动效，适配 Xiaomi 17 高刷触觉与无垃圾 GC
 */
@Composable
private fun FolderFilterPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pillBgColor = if (isSelected) {
        BrandBlue.copy(alpha = if (isDark) 0.25f else 0.14f)
    } else {
        if (isDark) androidx.compose.ui.graphics.Color(0x28FFFFFF) else androidx.compose.ui.graphics.Color(0x99FFFFFF)
    }
    val pillBorderColor = if (isSelected) {
        BrandBlue.copy(alpha = 0.45f)
    } else {
        if (isDark) androidx.compose.ui.graphics.Color(0x1AFFFFFF) else androidx.compose.ui.graphics.Color(0xFFE2E8F0)
    }
    val pillTextColor = if (isSelected) {
        BrandBlue
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = pillBgColor,
        border = androidx.compose.foundation.BorderStroke(1.dp, pillBorderColor),
        shadowElevation = 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .bouncyClickable(
                scaleDown = 0.93f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = pillTextColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = pillTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
