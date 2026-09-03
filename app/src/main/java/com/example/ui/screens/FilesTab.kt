package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwitchLeft
import androidx.compose.material.icons.filled.SwitchRight
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.viewmodel.SnippetUiState
import com.example.ui.viewmodel.SortOption

@Composable
fun FilesTab(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onToggleThemeMode: () -> Unit,
    onToggleViewMode: () -> Unit = {},
    onLocalFolderSelected: (android.net.Uri, String) -> Unit = { _, _ -> },
    onToggleLocalFolderEnabled: () -> Unit = {},
    onScanLocalFolder: () -> Unit = {},
    onUnlinkLocalFolder: () -> Unit = {},
    onSearchChange: (String) -> Unit,
    onFilterSelect: (String) -> Unit,
    onSortSelect: (SortOption) -> Unit,
    onSnippetClick: (SnippetEntity) -> Unit,
    onToggleStar: (Long) -> Unit,
    onDeleteSnippet: (SnippetEntity) -> Unit,
    onCopySnippet: () -> Unit,
    onNewSnippetClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var isSortMenuOpen by remember { mutableStateOf(false) }

    // SAF 文件夹选择器 Launcher
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val docFile = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, uri)
            val displayName = docFile?.name ?: "本地文件夹"
            onLocalFolderSelected(uri, displayName)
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

    LazyColumn(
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
                    val viewModeLabel = if (uiState.isCompactView) "紧凑极速视图 (纯文本无高亮)" else "卡片详细视图"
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
                            containerColor = if (uiState.isCompactView) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (uiState.isCompactView) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .testTag("btn_toggle_view_mode")
                    ) {
                        Icon(
                            imageVector = if (uiState.isCompactView) Icons.Default.ViewAgenda else Icons.Default.TableRows,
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
                                imageVector = Icons.AutoMirrored.Filled.Sort,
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
                            imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = if (isDarkTheme) "切换为白昼模式" else "切换为暗夜模式",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // 本地磁盘文件夹仓库卡片 (Local Folder Repository Banner)
        item {
            val hasLocalFolder = !uiState.localFolderUri.isNullOrBlank()
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (hasLocalFolder && uiState.isLocalFolderEnabled) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                },
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    if (hasLocalFolder && uiState.isLocalFolderEnabled) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_local_folder_repo")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (hasLocalFolder && uiState.isLocalFolderEnabled) BrandBlue.copy(alpha = 0.16f)
                                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (hasLocalFolder) Icons.Default.FolderOpen else Icons.Default.Folder,
                                    contentDescription = null,
                                    tint = if (hasLocalFolder && uiState.isLocalFolderEnabled) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "手机本地磁盘仓库",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (hasLocalFolder && uiState.isLocalFolderEnabled) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = BrandBlue.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "已启用",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = BrandBlue,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (hasLocalFolder) {
                                        "当前目录: ${uiState.localFolderName ?: "未知文件夹"}"
                                    } else {
                                        "可绑定手机任意文件夹作为本地代码库，支持直接持久化至磁盘"
                                    },
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (hasLocalFolder) {
                            // 开关切换
                            Switch(
                                checked = uiState.isLocalFolderEnabled,
                                onCheckedChange = { onToggleLocalFolderEnabled() },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                    checkedTrackColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier.testTag("switch_local_folder_enabled")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (!hasLocalFolder) {
                            // 未绑定状态：引导选择文件夹
                            FilledTonalButton(
                                onClick = { folderPickerLauncher.launch(null) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncyPress(scaleDown = 0.95f)
                                    .testTag("btn_select_local_folder")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("选择手机本地文件夹作为仓库", fontSize = 12.5.sp)
                            }
                        } else {
                            // 已绑定状态：重新选择、刷新扫描、解绑
                            OutlinedButton(
                                onClick = { folderPickerLauncher.launch(null) },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .bouncyPress(scaleDown = 0.93f)
                                    .testTag("btn_change_local_folder")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FolderOpen,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("更换目录", fontSize = 11.5.sp)
                            }

                            FilledTonalButton(
                                onClick = onScanLocalFolder,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .bouncyPress(scaleDown = 0.93f)
                                    .testTag("btn_scan_local_folder")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("扫描磁盘", fontSize = 11.5.sp)
                            }

                            IconButton(
                                onClick = onUnlinkLocalFolder,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .bouncyPress(scaleDown = 0.88f)
                                    .testTag("btn_unlink_local_folder")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LinkOff,
                                    contentDescription = "解除绑定",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Search Bar
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                ),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "搜索",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    BasicTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchChange,
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (uiState.searchQuery.isEmpty()) {
                                    Text(
                                        text = "按标题、关键字或语法快速检索...",
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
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
                            onClick = { onSearchChange("") },
                            modifier = Modifier.size(24.dp).testTag("btn_clear_search")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "清除",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Horizontal Filter Pills (All, Favorite, Markdown, JS, HTML, Prompt, etc.)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterOptions.forEach { (tagKey, tagLabel) ->
                    val isSelected = uiState.selectedFilterTag.equals(tagKey, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                        ),
                        shadowElevation = if (isSelected) 2.dp else 0.dp,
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
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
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
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                modifier = Modifier.size(26.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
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
                if (uiState.isCompactView) {
                    CompactSnippetCard(
                        snippet = snippet,
                        onClick = { onSnippetClick(snippet) },
                        onToggleStar = { onToggleStar(snippet.id) },
                        onDelete = { onDeleteSnippet(snippet) },
                        onCopy = onCopySnippet,
                        modifier = Modifier.animateItem()
                    )
                } else {
                    SnippetCard(
                        snippet = snippet,
                        themeType = uiState.currentTheme,
                        onClick = { onSnippetClick(snippet) },
                        onToggleStar = { onToggleStar(snippet.id) },
                        onDelete = { onDeleteSnippet(snippet) },
                        onCopy = onCopySnippet,
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }
}
