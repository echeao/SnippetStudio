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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeLanguage
import com.example.data.model.SnippetEntity
import com.example.ui.components.CompactSnippetCard
import com.example.ui.components.CompactSnippetCardSkeleton
import com.example.ui.components.SnippetCard
import com.example.ui.components.SnippetCardSkeleton
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandRose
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    var isSortMenuOpen by remember { mutableStateOf(false) }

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

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxSize().testTag("screen_files"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = statusBarTop + 24.dp,
            bottom = navBarBottom + 112.dp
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
                Column {
                    Text(
                        text = "文件仓库",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val viewModeLabel = if (uiState.isCompactView) "紧凑极速视图" else "卡片详细视图"
                    Text(
                        text = "共 ${uiState.snippets.size} 个代码片段 · $viewModeLabel",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    // 视图模式切换按钮 (卡片详细视图 vs 紧凑极速视图)
                    FilledIconButton(
                        onClick = onToggleViewMode,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (uiState.isCompactView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .testTag("btn_toggle_view_mode")
                    ) {
                        Icon(
                            imageVector = if (uiState.isCompactView) AppIcons.Action.ViewAgenda.outlined else AppIcons.Action.TableRows.outlined,
                            contentDescription = if (uiState.isCompactView) "切换为卡片详细视图" else "切换为紧凑极速视图",
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Sort button with dropdown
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
                                        onSortSelect(option)
                                        isSortMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    // Day/Night Mode Switch Button
                    FilledIconButton(
                        onClick = onToggleThemeMode,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(40.dp)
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

        // 🌟 2. 微晶悬浮搜索岛 (45° 迎光切边 + 98%->93% 冰透微晶雾面，消灭脏灰阴影)
        item {
            val searchBorderBrush = remember(isDarkTheme) {
                if (isDarkTheme) {
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(
                            androidx.compose.ui.graphics.Color.White.copy(alpha = 0.26f),
                            androidx.compose.ui.graphics.Color.White.copy(alpha = 0.08f),
                            androidx.compose.ui.graphics.Color(0x18FFFFFF),
                            androidx.compose.ui.graphics.Color(0x06000000)
                        ),
                        start = androidx.compose.ui.geometry.Offset.Zero,
                        end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                    )
                } else {
                    androidx.compose.ui.graphics.Brush.linearGradient(
                        colors = listOf(
                            androidx.compose.ui.graphics.Color.White,
                            androidx.compose.ui.graphics.Color(0xFFE2E8F0),
                            androidx.compose.ui.graphics.Color(0xFFE2E8F0)
                        ),
                        start = androidx.compose.ui.geometry.Offset.Zero,
                        end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                    )
                }
            }

            val searchSurfaceBrush = remember(isDarkTheme) {
                if (isDarkTheme) {
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            androidx.compose.ui.graphics.Color(0xB8151D2A),
                            androidx.compose.ui.graphics.Color(0x9E0E1422)
                        )
                    )
                } else {
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(
                            androidx.compose.ui.graphics.Color(0xFAFFFFFF),
                            androidx.compose.ui.graphics.Color(0xEEF8FAFF)
                        )
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = androidx.compose.ui.graphics.Color.Transparent,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(searchSurfaceBrush)
                    .border(
                        width = 1.dp,
                        brush = searchBorderBrush,
                        shape = RoundedCornerShape(18.dp)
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
                        tint = if (uiState.searchQuery.isNotEmpty()) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = 0.7f
                        ),
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    BasicTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        textStyle = TextStyle(
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(BrandBlue),
                        decorationBox = { innerTextField ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (uiState.searchQuery.isEmpty()) {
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

                    AnimatedVisibility(visible = uiState.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                haptics.subtle()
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

        // 🌟 2.5 微晶文件夹导航岛与动态管理栏 (Folder Navigation & Management)
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 水平滚动文件夹微晶胶囊
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 全部文件夹（null）
                    val isAllSelected = uiState.selectedFolder == null
                    FolderFilterPill(
                        icon = AppIcons.Settings.FolderOpen.outlined,
                        label = "全部文件夹",
                        isSelected = isAllSelected,
                        isDark = isDarkTheme,
                        onClick = { onSelectFolder(null) }
                    )

                    // 根目录（空字符串，未分类）
                    val isRootSelected = uiState.selectedFolder == ""
                    FolderFilterPill(
                        icon = AppIcons.Settings.Folder.outlined,
                        label = "根目录 (未归档)",
                        isSelected = isRootSelected,
                        isDark = isDarkTheme,
                        onClick = { onSelectFolder("") }
                    )

                    // 自定义文件夹列表
                    uiState.allFolders.forEach { folder ->
                        val isSelected = uiState.selectedFolder == folder
                        FolderFilterPill(
                            icon = AppIcons.Settings.Folder.outlined,
                            label = folder,
                            isSelected = isSelected,
                            isDark = isDarkTheme,
                            onClick = { onSelectFolder(folder) }
                        )
                    }

                    // 新建文件夹小胶囊
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isDarkTheme) androidx.compose.ui.graphics.Color(0x18FFFFFF) else androidx.compose.ui.graphics.Color(0x70F1F5F9),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isDarkTheme) androidx.compose.ui.graphics.Color(0x22FFFFFF) else androidx.compose.ui.graphics.Color(0xFFCBD5E1)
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
                                text = "新建",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandBlue
                            )
                        }
                    }
                }

                // 若当前选中了自定义文件夹，展示微晶文件夹管理面包屑条
                val currentFolder = uiState.selectedFolder
                if (!currentFolder.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = BrandBlue.copy(alpha = if (isDarkTheme) 0.12f else 0.08f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.75.dp,
                            BrandBlue.copy(alpha = 0.25f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Settings.FolderOpen.outlined,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "当前: $currentFolder",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // 重命名文件夹
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isDarkTheme) androidx.compose.ui.graphics.Color(0x20FFFFFF) else androidx.compose.ui.graphics.Color(0x90FFFFFF),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .bouncyClickable(
                                            scaleDown = 0.90f,
                                            hapticStyle = HapticStyle.TICK,
                                            onClick = { onRenameFolder(currentFolder) }
                                        )
                                        .testTag("btn_rename_current_folder")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Action.Rename.outlined,
                                            contentDescription = "重命名文件夹",
                                            tint = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "重命名",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                // 删除/解散文件夹
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isDarkTheme) androidx.compose.ui.graphics.Color(0x20FFFFFF) else androidx.compose.ui.graphics.Color(0x90FFFFFF),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .bouncyClickable(
                                            scaleDown = 0.90f,
                                            hapticStyle = HapticStyle.HEAVY,
                                            onClick = { onDeleteFolder(currentFolder) }
                                        )
                                        .testTag("btn_delete_current_folder")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Action.Delete.outlined,
                                            contentDescription = "删除文件夹",
                                            tint = BrandRose,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = "解散",
                                            fontSize = 11.sp,
                                            color = BrandRose
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 🌟 3. 通透流光分类胶囊标签 (15% 柔蓝透光雾面，告别原版生硬深蓝块)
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
                        BrandBlue.copy(alpha = if (isDarkTheme) 0.25f else 0.14f)
                    } else {
                        if (isDarkTheme) androidx.compose.ui.graphics.Color(0x28FFFFFF) else androidx.compose.ui.graphics.Color(
                            0x99FFFFFF
                        )
                    }
                    val tagBorderColor = if (isSelected) {
                        BrandBlue.copy(alpha = 0.40f)
                    } else {
                        if (isDarkTheme) androidx.compose.ui.graphics.Color(0x1AFFFFFF) else androidx.compose.ui.graphics.Color(
                            0xFFE2E8F0
                        )
                    }
                    val tagTextColor = if (isSelected) {
                        BrandBlue
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = tagBgColor,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            tagBorderColor
                        ),
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .bouncyClickable(
                                scaleDown = 0.93f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = { onFilterSelect(tagKey) }
                            )
                            .testTag("filter_pill_$tagKey")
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
            items(
                items = uiState.filteredSnippets,
                key = { it.id },
                contentType = { if (uiState.isCompactView) "compact_snippet_card" else "snippet_card" }
            ) { snippet ->
                // 🌟 Xiaomi 17 120Hz 物理动画：采用自然弹簧阻尼模型，杜绝瞬移突兀感
                val itemAnimationModifier = Modifier.animateItem(
                    fadeInSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    fadeOutSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    placementSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )

                // 🌟 彻底根除陈旧闭包陷阱：
                // 不再使用不完整 key 的 remember 缓存，改用即时派发 Lambda，确保点击、删除、导出永远传递当前最新的 snippet 实例！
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
                        isRevealed = revealedSnippetId == snippet.id,
                        onExpandedChanged = { isExpanded ->
                            revealedSnippetId = if (isExpanded) snippet.id else null
                        },
                        modifier = itemAnimationModifier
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
                        modifier = itemAnimationModifier
                    )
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

                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(1.dp)
                            .background(subtleLineStart)
                    )
                    Text(
                        text = "• ALL SNIPPETS LOADED •",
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
