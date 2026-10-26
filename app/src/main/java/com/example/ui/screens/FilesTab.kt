package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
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
import androidx.compose.foundation.layout.offset
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalConfiguration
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeFontType
import com.example.data.model.FolderLayoutMode
import com.example.data.model.ModernFolderStyle
import com.example.data.model.SnippetEntity
import com.example.ui.components.CompactSnippetCard
import com.example.ui.components.CompactSnippetCardSkeleton
import com.example.ui.components.ExplorerTreeView
import com.example.ui.components.FolderAccordionHeader
import com.example.ui.components.FolderBreadcrumbBar
import com.example.ui.components.FolderGalleryCard
import com.example.ui.components.SegmentedControlBar
import com.example.ui.components.RepositorySegmentMode
import com.example.ui.components.SyncGlowTrack
import com.example.ui.components.SnippetCard
import com.example.ui.components.SnippetCardSkeleton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.derivedStateOf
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

/**
 * 代码片段库与文件管理器主屏 (FilesTab)
 *
 * 【架构设计与教学定位】
 * 作为 SnippetStudio 的核心资产浏览中枢，本屏采用了现代 Jetpack Compose 响应式架构与单一真实数据源 (SSOT) 规范：
 * 1. **状态提升 (State Hoisting) 原则**：
 *    本组件为纯粹的“受控容器 (Stateless/Controlled Component)”，不直接持有任何持久业务数据，
 *    所有文件列表、搜索过滤条件、多级目录折叠态均来自 [SnippetUiState] 驱动，
 *    用户触发的任何交互（点击、收藏、移动、删除）均通过高阶 Lambda 回调向上派发至顶层 ViewModel。
 * 2. **Xiaomi 17 屏幕几何与单手操作工效学**：
 *    - 针对 392dp 紧凑单手宽进行了重心下沉设计，高频操作（新建、过滤胶囊）靠近拇指黄金交互热区；
 *    - 顶部工具栏设计了折叠状态机（默认收起搜索与筛选），首屏释放 100+dp 垂直视界；
 *    - 左右严格维持 16~18dp 物理防误触边距，完美契合全等深极窄边框屏幕。
 * 3. **120Hz LTPO 高刷与零 GC 重组调优**：
 *    - [listState] 作为参数提升，使得外部切换 Tab 时滚动位置得到完美保持；
 *    - 列表项使用基于 stable ID 的 key 绑定，让局部更新只引发必要项的局域重组；
 *    - 搜索输入采用本地 [TextFieldValue] 状态缓冲，完美解决异步防抖流 (debounce) 导致的输入法丢焦与跳字卡顿。
 * 4. **双模多级文件夹管理系统**：
 *    - 手风琴折叠模式 (ACCORDION)：在单一列表内流式平铺，支持逐级展开/收起；
 *    - 画廊下钻模式 (MODERN)：支持类似文件管理器的面包屑导航、多级钻取与平滑横向位移过渡。
 *
 * @param uiState 全局 UI 状态聚合实体
 * @param isDarkTheme 当前是否处于暗黑主题
 * @param onToggleThemeMode 触发主题切换回调
 * @param onToggleViewMode 触发紧凑极速视图与卡片大图视图切换
 * @param onToggleModernFolderStyle 触发画廊风格切换
 * @param onToggleFolderExpansion 触发指定文件夹展开/收起折叠态
 * @param onNavigateIntoGalleryFolder 画廊模式下钻进入指定子文件夹
 * @param onNavigateUpGalleryFolder 画廊模式向上返回父级目录
 * @param onSearchChange 搜索输入文本变更回调
 * @param onFilterSelect 语法/分类过滤标签选中回调
 * @param onSortSelect 排序策略选中回调
 * @param onSnippetClick 点击代码片段卡片打开查看/编辑回调
 * @param onToggleStar 切换代码星标收藏回调
 * @param onDeleteSnippet 删除代码片段回调
 * @param onCopySnippet 复制当前代码回调
 * @param onNewSnippetClick 点击快速新建代码片段回调
 * @param onNavigateToGit 导航至 Git 页面回调
 * @param onLoadSampleSnippets 加载体验示例代码回调
 * @param onExportSnippetToLocalFolder 导出代码片段至本地 SAF 分区目录回调
 * @param onRenameSnippet 重命名代码片段回调
 * @param onSelectFolder 选中指定文件夹过滤回调
 * @param onCreateFolder 创建新文件夹回调
 * @param onRenameFolder 重命名文件夹回调
 * @param onDeleteFolder 删除文件夹回调
 * @param onMoveSnippetToFolder 移动代码片段至目标文件夹回调
 * @param onToggleFolderLayoutMode 切换文件夹排版模式（画廊/手风琴）
 * @param onSetFolderLayoutMode 直接设置文件夹排版模式
 * @param onSetModernFolderStyle 直接设置画廊展示风格
 * @param onExpandAllFolders 一键展开全部文件夹回调
 * @param onCollapseAllFolders 一键折叠全部文件夹回调
 * @param modifier 外部布局修饰符
 * @param listState 外部托管的懒加载列表滚动状态，保持切页滚动锚点
 */
@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun FilesTab(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onToggleThemeMode: () -> Unit = {},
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
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val haptics = rememberAppHaptics()
    var isDisplayOptionsMenuOpen by remember { mutableStateOf(false) }

    // 步骤 1：顶部工具栏折叠收纳状态机
    // 默认折叠收纳搜索输入框与分类标签胶囊，首屏直接释放 100+dp 宝贵垂直空间给代码列表浏览
    var isSearchExpanded by remember { mutableStateOf(false) }
    var isFilterExpanded by remember { mutableStateOf(false) }

    // 步骤 2：Compose 异步防抖流光标抖动与丢焦优化方案 (Selection Preserved State)
    // 根因剖析：在 MVI 架构中，若直接使用 uiState.searchQuery 绑定 TextField，当用户输入拼音或频繁按退格时，
    // ViewModel 端的 debounce(150ms) 防抖协程会延迟将过滤结果刷回 UI，导致输入法正处于组合态（Composing）的文本
    // 被外部状态强行覆写，发生光标跳回开头（Index 0）和退格卡顿的顽疾！
    // 解决方案：本地维护独立 [TextFieldValue]，光标位置与瞬时输入 100% 同步给 IME 软键盘；
    // 仅在 onValueChange 中异步派发文本给 ViewModel 进行后台模糊匹配。
    var searchTextFieldValue by remember {
        mutableStateOf(TextFieldValue(text = uiState.searchQuery, selection = TextRange(uiState.searchQuery.length)))
    }

    // 步骤 2.1：外部主动重设搜索词时的单向同步（例如点击分类清除或从外部唤起搜索）
    LaunchedEffect(uiState.searchQuery) {
        if (uiState.searchQuery != searchTextFieldValue.text) {
            searchTextFieldValue = TextFieldValue(
                text = uiState.searchQuery,
                selection = TextRange(uiState.searchQuery.length)
            )
        }
    }

    // 步骤 3：定义快速过滤枚举项列表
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

    // 步骤 4：计算贴合 Xiaomi 17 屏幕几何的安全防遮挡边距 (WindowInsets)
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val effectiveTreeBottomPadding = maxOf(navBarBottom + 140.dp, imeBottom + 16.dp)
    val effectiveListBottomPadding = maxOf(navBarBottom + 130.dp, imeBottom + 20.dp)

    val isScrolling = listState.isScrollInProgress

    // 步骤 5：侧滑抽屉互斥机制 - 当列表发生垂直惯性滚动时，自动关闭当前处于展开状态的卡片
    var revealedSnippetId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(isScrolling) {
        if (isScrolling && revealedSnippetId != null) {
            revealedSnippetId = null
        }
    }

    // 步骤 7：数据预处理 - 手风琴折叠模式下的分组聚类（未归档根目录置顶，其余子目录字母序）
    val foldersWithSnippets = remember(uiState.filteredSnippets, uiState.allFolders) {
        val map = uiState.filteredSnippets.groupBy { it.normalizedFolderPath }
        val keys = LinkedHashSet<String>()
        // 7.1：根目录 (未归档) 优先排在最前
        keys.add("")
        // 7.2：系统中已有文件夹排序
        keys.addAll(uiState.allFolders.map { it.trim().replace('\\', '/').trim('/') }.filter { it.isNotBlank() }.sorted())
        // 7.3：代码片段自身的文件夹
        keys.addAll(map.keys.filter { it.isNotBlank() }.sorted())

        keys.map { folderKey ->
            folderKey to (map[folderKey] ?: emptyList())
        }
    }

    // 步骤 8：画廊下钻模式数据预计算（双列卡片切块、递归片段计数映射、根目录片段过滤、子目录片段过滤）
    val folderChunks = remember(uiState.allFolders) { uiState.allFolders.chunked(2) }
    val folderCounts = remember(uiState.filteredSnippets, uiState.allFolders) {
        val allNormFolders = uiState.allFolders.map { it.trim().replace('\\', '/').trim('/') }.filter { it.isNotBlank() }.toSet()
        allNormFolders.associateWith { norm ->
            uiState.filteredSnippets.count {
                it.normalizedFolderPath.equals(norm, ignoreCase = true) ||
                it.normalizedFolderPath.startsWith("$norm/", ignoreCase = true)
            }
        }
    }
    val rootSnippets = remember(uiState.filteredSnippets) {
        uiState.filteredSnippets.filter { it.normalizedFolderPath.isBlank() }
    }
    val subSnippets = remember(uiState.filteredSnippets, uiState.galleryCurrentPath) {
        val active = uiState.galleryCurrentPath?.trim()?.replace('\\', '/')?.trim('/')
        if (active.isNullOrBlank()) emptyList()
        else uiState.filteredSnippets.filter {
            it.normalizedFolderPath.equals(active, ignoreCase = true) ||
            it.normalizedFolderPath.startsWith("$active/", ignoreCase = true)
        }
    }
    // 🌟 视觉降噪：画廊下钻进入具体文件夹时（且非跨目录搜索），卡片已具备明确的目录归属上下文，无需在每张卡片上重复打标
    // 🚀 派生最小布尔量，供各 SnippetCardItem 直接消费，避免卡片收到整体 uiState 引用而无法跳过重组
    val cardShowFolderTag = !(uiState.folderLayoutMode == FolderLayoutMode.MODERN &&
        uiState.galleryCurrentPath != null && uiState.searchQuery.isBlank())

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

    // 步骤 9：排布分段控制器模式映射（画廊模式 vs 经典目录树模式）
    val currentSegmentMode = remember(uiState.folderLayoutMode, uiState.modernFolderStyle) {
        RepositorySegmentMode.from(uiState.folderLayoutMode, uiState.modernFolderStyle)
    }

    val handleSegmentSelect: (RepositorySegmentMode) -> Unit = { mode ->
        when (mode) {
            RepositorySegmentMode.GALLERY -> {
                onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                onSetModernFolderStyle(ModernFolderStyle.GALLERY)
            }
            RepositorySegmentMode.TREE -> {
                onSetFolderLayoutMode(FolderLayoutMode.CLASSIC_TREE)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = statusBarTop)
            .testTag("screen_files")
    ) {
        // 🌟 1. 顶部 Header (大标题 + 4 黄金操作按钮 + 受控内嵌搜索输入岛 + 筛选标签)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CollapsingRepoTitle(
                    listState = listState,
                    snippetCount = uiState.snippets.size,
                    folderCount = uiState.allFolders.size,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )

                // 🌟 顶部 4 黄金操作按钮 (34dp 黄金比例，间距 5dp，高奢微晶圆角)
                val defaultBtnBg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. 搜索显隐切换按钮（按需平滑展开）
                    val isSearchActive = isSearchExpanded || searchTextFieldValue.text.isNotEmpty()
                    FilledIconButton(
                        onClick = {
                            haptics.tick()
                            isSearchExpanded = !isSearchExpanded
                        },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isSearchActive) BrandBlue.copy(alpha = 0.16f) else defaultBtnBg,
                            contentColor = if (isSearchActive) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(34.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .testTag("btn_toggle_search")
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Search,
                            contentDescription = "搜索",
                            modifier = Modifier.size(16.5.dp)
                        )
                    }

                    // 2. 筛选标签显隐切换按钮（带微晶绿激活指示点）
                    val isFilterTagSelected = uiState.selectedFilterTag != "all"
                    val isFilterActive = isFilterExpanded || isFilterTagSelected
                    Box {
                        FilledIconButton(
                            onClick = {
                                haptics.tick()
                                isFilterExpanded = !isFilterExpanded
                            },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = if (isFilterActive) BrandBlue.copy(alpha = 0.16f) else defaultBtnBg,
                                contentColor = if (isFilterActive) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .size(34.dp)
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("btn_toggle_filter")
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Filter.outlined,
                                contentDescription = "筛选",
                                modifier = Modifier.size(16.5.dp)
                            )
                        }
                        if (isFilterTagSelected) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .align(Alignment.TopEnd)
                                    .offset(x = (-1.5).dp, y = 1.5.dp)
                                    .clip(CircleShape)
                                    .background(BrandEmerald)
                            )
                        }
                    }

                    // 3. 新建文件夹快捷按钮
                    FilledIconButton(
                        onClick = {
                            haptics.confirm()
                            onCreateFolder()
                        },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = defaultBtnBg,
                            contentColor = BrandBlue
                        ),
                        modifier = Modifier
                            .size(34.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .testTag("btn_create_folder_appbar")
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.CreateFolder.outlined,
                            contentDescription = "新建文件夹",
                            modifier = Modifier.size(16.5.dp)
                        )
                    }

                    // 4. 显示与排序综合菜单按钮 (专注卡片密度与排序方式)
                    Box {
                        FilledIconButton(
                            onClick = {
                                haptics.quickRise()
                                isDisplayOptionsMenuOpen = true
                            },
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = defaultBtnBg,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .size(34.dp)
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("btn_display_options")
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.ViewAgenda.outlined,
                                contentDescription = "显示与排序设置",
                                modifier = Modifier.size(16.5.dp)
                            )
                        }
                    }
                }
            }

            // =======================================================================
            // 步骤 1.1：搜索输入岛 (Search Input Island)
            // 采用 expandVertically + fadeIn 弹簧动效展开，避免突兀推挤布局
            // 内嵌 BasicTextField 并结合本地 TextFieldValue 解决异步防抖流导致的光标抖动
            // =======================================================================
            AnimatedVisibility(
                visible = isSearchExpanded || searchTextFieldValue.text.isNotEmpty(),
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                modifier = Modifier.padding(top = 10.dp)
            ) {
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
                        // 搜索图标状态着色联动
                        Icon(
                            imageVector = AppIcons.Action.Search,
                            contentDescription = "搜索",
                            tint = if (searchTextFieldValue.text.isNotEmpty()) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = 0.7f
                            ),
                            modifier = Modifier.size(20.dp)
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        // 原生轻量无边框输入框，由本地状态与外部 ViewModel 双向防抖受控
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
                                .testTag("input_main_search")
                        )

                        // 一键清空搜索关键词按钮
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

            // =======================================================================
            // 步骤 1.2：分类与语法快速过滤胶囊横向滑动栏 (Filter Chips Row)
            // 支持全部、收藏、Git同步、按编程语言分类快速筛选，点击配合 haptics 细腻震感
            // =======================================================================
            AnimatedVisibility(
                visible = isFilterExpanded || uiState.selectedFilterTag != "all",
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                modifier = Modifier.padding(top = 8.dp)
            ) {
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
        }

        // =======================================================================
        // 步骤 2：仓库排版分段控制栏 (Segmented Control & Action Capsule)
        // 支持画廊模式 (Gallery) 与极客树形视图 (Explorer Tree) 自由切换
        // 右侧挂载上下文敏感动作胶囊：树形模式下一键全部展开/折叠，画廊模式下提供多级目录返回面包屑
        // =======================================================================
        val allFoldersList = remember(uiState.allFolders) { uiState.allFolders + "" }
        val isAllExpanded = remember(uiState.expandedFolders, allFoldersList) {
            allFoldersList.isNotEmpty() && allFoldersList.all { uiState.expandedFolders.contains(it) }
        }

        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左侧：外露式双态分段滑块（画廊 ⇋ 树形）
                SegmentedControlBar(
                    currentMode = currentSegmentMode,
                    onModeSelected = handleSegmentSelect,
                    isDark = isDarkTheme,
                    modifier = Modifier.width(136.dp)
                )

                // 右侧：依据当前激活模式呈现匹配的操作胶囊
                if (currentSegmentMode == RepositorySegmentMode.TREE) {
                    // 树形模式操作胶囊：一键展开所有多级文件夹 / 一键全部折叠归纳
                    Surface(
                        shape = RoundedCornerShape(13.dp),
                        color = if (isDarkTheme) Color(0xFF161E2E) else Color.White,
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            if (isDarkTheme) Color(0x22FFFFFF) else BrandBlue.copy(alpha = 0.14f)
                        ),
                        shadowElevation = if (isDarkTheme) 0.dp else 1.dp,
                        modifier = Modifier
                            .bouncyClickable(
                                scaleDown = 0.92f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = {
                                    if (isAllExpanded) {
                                        onCollapseAllFolders()
                                    } else {
                                        onExpandAllFolders(allFoldersList)
                                    }
                                }
                            )
                            .testTag("btn_tree_quick_expand_all")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = if (isAllExpanded) AppIcons.Action.ArrowUp else AppIcons.Action.ArrowDown,
                                contentDescription = null,
                                tint = if (isAllExpanded) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.5.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isAllExpanded) "收起全部" else "展开全部",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isAllExpanded) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    // 画廊模式：若处于子目录下则显示返回上一级画廊胶囊，否则显示根目录文件夹计数
                    if (uiState.galleryCurrentPath != null) {
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = if (isDarkTheme) Color(0xFF161E2E) else Color.White,
                            border = androidx.compose.foundation.BorderStroke(
                                0.8.dp,
                                if (isDarkTheme) Color(0x22FFFFFF) else BrandBlue.copy(alpha = 0.14f)
                            ),
                            shadowElevation = if (isDarkTheme) 0.dp else 1.dp,
                            modifier = Modifier
                                .bouncyClickable(
                                    scaleDown = 0.92f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = onNavigateUpGalleryFolder
                                )
                                .testTag("btn_gallery_navigate_up")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.ArrowUp,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(13.5.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "返回画廊",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandBlue
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "分类 (${uiState.allFolders.size})",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    }
                }
            }

            // 底沿 2dp 微光同步流指示器 (在后台 Git 同步或 IO 读取时柔和循环流动)
            SyncGlowTrack(
                isSyncing = uiState.isLoading,
                modifier = Modifier.fillMaxWidth()
            )
        }

        // =======================================================================
        // 步骤 3：核心内容呈现路由 (View Branching Pipeline)
        // 分支 A：CLASSIC_TREE -> 挂载专业级目录树组件 [ExplorerTreeView]
        // 分支 B：MODERN -> 挂载流式懒加载卡片列表 [LazyColumn]（画廊下钻或手风琴折叠）
        // =======================================================================
        if (uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE) {
            ExplorerTreeView(
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                showHeader = false,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 10.dp,
                    bottom = effectiveTreeBottomPadding
                ),
                listState = listState,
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
                onToggleThemeMode = onToggleThemeMode,
                onToggleFolderLayoutMode = onToggleFolderLayoutMode,
                onSetFolderLayoutMode = onSetFolderLayoutMode,
                onSetModernFolderStyle = onSetModernFolderStyle,
                onFilterSelect = onFilterSelect,
                onSortSelect = onSortSelect,
                onExpandAllFolders = onExpandAllFolders,
                onCollapseAllFolders = onCollapseAllFolders,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("screen_files_list"),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = 8.dp,
                    bottom = effectiveListBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(if (uiState.isCompactView) 8.dp else 14.dp)
            ) {

                // =======================================================================
                // 步骤 3.1：异步加载微光骨架屏 (Shimmer Skeletons)
                // 在数据库查询或远端网络同步期间，使用高性能微光骨架屏占位，
                // 彻底消除由于列表尺寸突变引发的白屏跳动与布局重排 (Layout Jitter)
                // =======================================================================
                if (uiState.isLoading) {
                    if (uiState.isCompactView) {
                        // 紧凑单行骨架屏
                        items(
                            count = 6,
                            key = { index -> "skeleton_compact_$index" },
                            contentType = { "skeleton_compact" }
                        ) {
                            CompactSnippetCardSkeleton(
                                isDark = isDarkTheme,
                                modifier = Modifier.animateItem()
                            )
                        }
                    } else {
                        // 卡片大图骨架屏
                        items(
                            count = 3,
                            key = { index -> "skeleton_card_$index" },
                            contentType = { "skeleton_card" }
                        ) {
                            SnippetCardSkeleton(
                                isDark = isDarkTheme,
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                } else if (uiState.snippets.isEmpty()) {
                    // =======================================================================
                    // 步骤 3.2：新装应用或零资产纯净空状态引导 (Onboarding Hero Card)
                    // 提供高质感微晶引导卡片，一键导航新建、Git 同步或载入演示数据
                    // =======================================================================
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
                    // =======================================================================
                    // 步骤 3.3：关键字或标签筛选结果为空的友好提示 (Filter Empty Fallback)
                    // =======================================================================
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
            // =========================================================================
            // 步骤 3.5：画廊下钻大卡片网格模式 (Gallery Drill-down Mode)
            // 1. 顶层视口：以 2 列微晶磨砂大卡片聚合文件夹资产，展示片段统计与快捷重命名/解散；
            // 2. 根目录平铺：直接展示未分派文件夹的游离代码，支持快速滑动抽屉交互；
            // 3. 子目录视口：通过 stickyHeader 挂载吸顶面包屑导航条，支持一键逐级回溯。
            // =========================================================================
            if (uiState.galleryCurrentPath == null) {
                // 顶层画廊大卡片网格（2列自适应排布）
                if (folderChunks.isNotEmpty()) {
                    items(
                        folderChunks,
                        key = { chunk -> "gallery_chunk_${chunk.joinToString()}" },
                        contentType = { "gallery_folder_chunk" }
                    ) { chunk ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            chunk.forEach { folder ->
                                val norm = folder.trim().replace('\\', '/').trim('/')
                                val count = folderCounts[norm] ?: 0
                                // 文件夹大卡片：支持触控缩放反馈与轻量菜单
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

                // 根目录未归档代码资产分组标题
                item(key = "gallery_unfiled_header") {
                    Text(
                        text = "根目录未归档代码 (${rootSnippets.size})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                    )
                }

                // 根目录未归档代码卡片列表（挂载物理阻尼动画）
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
                        isCompactView = uiState.isCompactView,
                        currentTheme = uiState.currentTheme,
                        codeFont = uiState.codeFont,
                        shouldShowFolderTag = cardShowFolderTag,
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
                // 下钻进入指定子目录视图：提取当前所处的绝对相对路径
                val activePath = uiState.galleryCurrentPath ?: ""

                // 步骤 3.6：吸顶微晶面包屑导航条 (Sticky Breadcrumb Bar)
                // 随列表向上滚动吸附于顶部工具栏下方，指示当前多级路径并提供快速向上回退
                stickyHeader(key = "gallery_sub_breadcrumb", contentType = "gallery_sub_breadcrumb") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        FolderBreadcrumbBar(
                            currentPath = activePath,
                            isDark = isDarkTheme,
                            onNavigateUp = onNavigateUpGalleryFolder
                        )
                    }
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
                                isCompactView = uiState.isCompactView,
                                currentTheme = uiState.currentTheme,
                                codeFont = uiState.codeFont,
                                shouldShowFolderTag = cardShowFolderTag,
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
                    val endcapLabel = if (uiState.galleryCurrentPath != null) "• 目录内容已全部加载 •" else "• ALL SNIPPETS LOADED •"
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

    // 🌟 方案 1：视图密度与排序偏好专属高奢半屏底纸 (FilesDisplayOptionsSheet)
    // 彻底告别原生 DropdownMenu 的粗糙直角与冗长堆叠，升维为 HyperOS & iOS 级别高奢浮岛抽屉
    if (isDisplayOptionsMenuOpen) {
        FilesDisplayOptionsSheet(
            isCompactView = uiState.isCompactView,
            currentSort = uiState.sortOption,
            onToggleViewMode = onToggleViewMode,
            onSortSelect = { option ->
                onSortSelect(option)
                isDisplayOptionsMenuOpen = false
            },
            onDismissRequest = { isDisplayOptionsMenuOpen = false },
            isDarkTheme = isDarkTheme
        )
    }
}



/**
 * 代码卡片通用渲染适配器
 * 自动根据 isCompactView 在紧凑极速视图与卡片详细视图间派发
 *
 * 🚀 流畅度优化：只接收从 [SnippetUiState] 派生出的 6 个最小原始值，
 * 而非整个大状态对象。任何与卡片无关的全局状态变化（如同步历史、弹窗布尔量、
 * toast 消息）不再使视口内全部可见卡片进入重组作用域，列表滚动期间
 * Compose 可对未变化项执行完整跳过（Skippable），120Hz 满帧更稳。
 */
@Composable
private fun SnippetCardItem(
    snippet: SnippetEntity,
    isCompactView: Boolean,
    currentTheme: CodeThemeType,
    codeFont: CodeFontType,
    shouldShowFolderTag: Boolean,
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
    if (isCompactView) {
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
            showFolderTag = shouldShowFolderTag,
            modifier = modifier
        )
    } else {
        SnippetCard(
            snippet = snippet,
            themeType = currentTheme,
            codeFont = codeFont,
            onClick = { onSnippetClick(snippet) },
            onToggleStar = { onToggleStar(snippet.id) },
            onDelete = { onDeleteSnippet(snippet) },
            onCopy = onCopySnippet,
            onExportLocalFolder = { onExportSnippetToLocalFolder(snippet) },
            onRename = { onRenameSnippet(snippet) },
            onMoveToFolder = { onMoveSnippetToFolder(snippet) },
            showFolderTag = shouldShowFolderTag,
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

/**
 * 文件仓库视图与排序偏好高奢半屏底纸 (FilesDisplayOptionsSheet)
 * 严格遵循 Xiaomi 17 屏幕几何与 LTPO 触感规范：
 * 1. 28dp 超椭圆连续顶部大圆角，底部自然平整沉底对接系统手势安全区；
 * 2. 分组一【卡片呈现密度】：详细画廊卡片 vs 极速紧凑行表 双态大胶囊直观切换；
 * 3. 分组二【排序规则列表】：4 大语义化独立选项卡片（时钟、字母、代码、星标），配备精准选中高光打勾与确认震感。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilesDisplayOptionsSheet(
    isCompactView: Boolean,
    currentSort: SortOption,
    onToggleViewMode: () -> Unit,
    onSortSelect: (SortOption) -> Unit,
    onDismissRequest: () -> Unit,
    isDarkTheme: Boolean
) {
    val haptics = rememberAppHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 38.dp, height = 4.5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                )
            }
        },
        scrimColor = if (isDarkTheme) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = screenHeight * 0.78f)
                .padding(horizontal = 20.dp)
                .padding(bottom = navBarBottom + 20.dp)
        ) {
            // 标题栏
            Text(
                text = "视图与排序偏好",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = (-0.3).sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "自定义文件仓库卡片呈现形式与片段排序次序",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )

            Spacer(modifier = Modifier.height(18.dp))

            // ==========================================
            // 分组一：卡片呈现密度 (View Density)
            // ==========================================
            Text(
                text = "呈现密度",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 1. 详细卡片视图 (Card Density)
                val isDetailedSelected = !isCompactView
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isDetailedSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isDetailedSelected) 1.5.dp else 1.dp,
                        color = if (isDetailedSelected) BrandBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .bouncyClickable(
                            scaleDown = 0.96f,
                            hapticStyle = HapticStyle.TICK,
                            onClick = {
                                if (isCompactView) onToggleViewMode()
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.ViewAgenda.outlined,
                                contentDescription = null,
                                tint = if (isDetailedSelected) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            if (isDetailedSelected) {
                                Icon(
                                    imageVector = AppIcons.Action.Check,
                                    contentDescription = "已选择",
                                    tint = BrandBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "详细卡片",
                            fontSize = 13.5.sp,
                            fontWeight = if (isDetailedSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isDetailedSelected) BrandBlue else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "语法高亮与多维信息",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                }

                // 2. 紧凑行表视图 (Compact Density)
                val isCompactSelected = isCompactView
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCompactSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (isCompactSelected) 1.5.dp else 1.dp,
                        color = if (isCompactSelected) BrandBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .bouncyClickable(
                            scaleDown = 0.96f,
                            hapticStyle = HapticStyle.TICK,
                            onClick = {
                                if (!isCompactView) onToggleViewMode()
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.TableRows.outlined,
                                contentDescription = null,
                                tint = if (isCompactSelected) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                            if (isCompactSelected) {
                                Icon(
                                    imageVector = AppIcons.Action.Check,
                                    contentDescription = "已选择",
                                    tint = BrandBlue,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "紧凑行表",
                            fontSize = 13.5.sp,
                            fontWeight = if (isCompactSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isCompactSelected) BrandBlue else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "纯净单行高效检索",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // ==========================================
            // 分组二：排序规则列表 (Sorting Rules)
            // ==========================================
            Text(
                text = "排序规则",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(8.dp))

            val sortItems = listOf(
                Triple(SortOption.RECENT, AppIcons.State.History, "最新编辑或同步的代码片段优先置顶"),
                Triple(SortOption.TITLE, AppIcons.Action.Sort, "按代码片段标题字母 A - Z 顺序排序"),
                Triple(SortOption.LANGUAGE, AppIcons.Editor.Code.outlined, "按语法语言类型（Kotlin、Python等）聚类"),
                Triple(SortOption.STARRED_FIRST, AppIcons.Action.Star.filled, "★ 已收藏星标的核心代码片段置顶")
            )

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                sortItems.forEach { (option, icon, desc) ->
                    val isSelected = currentSort == option
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (isSelected) BrandBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .bouncyClickable(
                                scaleDown = 0.98f,
                                hapticStyle = HapticStyle.CONFIRM,
                                onClick = { onSortSelect(option) }
                            )
                            .testTag("sort_option_${option.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 11.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 选项图标与文字描述区域
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                // 选项圆形图标底座：选中态注入 BrandBlue 主题微透背底
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isSelected) BrandBlue.copy(alpha = 0.15f)
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                // 标题与详细说明
                                Column {
                                    Text(
                                        text = option.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) BrandBlue else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = desc,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                    )
                                }
                            }

                            // 选中态对勾标记指示器
                            if (isSelected) {
                                Icon(
                                    imageVector = AppIcons.Action.Check,
                                    contentDescription = "已选择",
                                    tint = BrandBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * HyperOS 级大标题滑动平滑压缩控制器（纯 GPU 图层隔离）
 *
 * 【极致渲染与性能设计】：
 * 1. 标题文字保持固定 24sp，利用 [Modifier.graphicsLayer] 进行纯 GPU 硬件栅格等比微缩，彻底跳过 Text 的 Measure/Layout 文本重排；
 * 2. 次级统计信息通过 [Modifier.graphicsLayer] 独立控制透明度淡出与 Y 轴微位移，避免条件分支引起的组合树变化；
 * 3. 隔离在独立子组合内且每帧状态消费完全推迟至 Layer/Draw 阶段，滚动期间整个 FilesTab 与子标题 Composable 重组次数严格为 0，100% 满血 120Hz。
 */
@Composable
private fun CollapsingRepoTitle(
    listState: LazyListState,
    snippetCount: Int,
    folderCount: Int,
    modifier: Modifier = Modifier
) {
    val scrollProgress = remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 120f).coerceIn(0f, 1f)
        }
    }

    Column(modifier = modifier) {
        Text(
            text = "文件仓库",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            letterSpacing = (-0.5).sp,
            modifier = Modifier.graphicsLayer {
                val progress = scrollProgress.value
                val scale = 1f - 0.208f * progress // 24sp 等比微缩至 19sp
                scaleX = scale
                scaleY = scale
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
            }
        )
        Text(
            text = "共 $snippetCount 个片段 · $folderCount 个目录",
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
            letterSpacing = 0.15.sp,
            modifier = Modifier
                .padding(top = 3.dp)
                .graphicsLayer {
                    val progress = scrollProgress.value
                    alpha = (1f - progress * 1.8f).coerceIn(0f, 1f)
                    translationY = -progress * 4.dp.toPx()
                }
        )
    }
}
