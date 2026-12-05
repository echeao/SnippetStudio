package com.aistudio.snippetstudio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.derivedStateOf
import kotlinx.coroutines.launch
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.CodeFontType
import com.aistudio.snippetstudio.data.model.FolderLayoutMode
import com.aistudio.snippetstudio.data.model.ModernFolderStyle
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.components.CascadingMenuItem
import com.aistudio.snippetstudio.ui.components.CascadingSubOption
import com.aistudio.snippetstudio.ui.components.CompactSnippetCard
import androidx.compose.runtime.CompositionLocalProvider
import com.aistudio.snippetstudio.ui.components.HyperOsCascadingMenu
import com.aistudio.snippetstudio.ui.theme.LocalAppBackdropState
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropSource
import com.aistudio.snippetstudio.ui.theme.rememberHyperOsBackdropState
import com.aistudio.snippetstudio.ui.components.CompactSnippetCardSkeleton
import com.aistudio.snippetstudio.ui.components.ExplorerTreeView
import com.aistudio.snippetstudio.ui.components.FolderAccordionHeader
import com.aistudio.snippetstudio.ui.components.FolderBreadcrumbBar
import com.aistudio.snippetstudio.ui.components.FolderGalleryCard
import com.aistudio.snippetstudio.ui.components.SegmentedControlBar
import com.aistudio.snippetstudio.ui.components.RepositorySegmentMode
import com.aistudio.snippetstudio.ui.components.SyncGlowTrack
import com.aistudio.snippetstudio.ui.components.SnippetCard
import com.aistudio.snippetstudio.ui.components.SnippetCardSkeleton
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.togetherWith
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.CardShapeSmall
import com.aistudio.snippetstudio.ui.theme.CardShapePill
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.theme.tactileCardSurface
import com.aistudio.snippetstudio.ui.theme.SoftAmbientShadowWarm
import com.aistudio.snippetstudio.ui.theme.SoftSpotShadowWarm
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.HyperOsSpringSpecs
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import com.aistudio.snippetstudio.ui.viewmodel.SnippetUiState
import com.aistudio.snippetstudio.ui.viewmodel.SortOption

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
    onSetNoteListMode: (isCompact: Boolean, isMasonry: Boolean) -> Unit = { compact, _ ->
        onToggleViewMode()
    },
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
    onNavigateToSettings: () -> Unit = {},
    onOpenQuickCreateMenu: () -> Unit = {},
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
    onOpenFolderDrawer: (() -> Unit)? = null,
    onChromeCollapsedChange: ((Boolean) -> Unit)? = null,
    onTopRightMenuOpenChange: ((Boolean) -> Unit)? = null,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    masonryState: LazyStaggeredGridState = rememberLazyStaggeredGridState()
) {
    val haptics = rememberAppHaptics()
    var isDisplayOptionsMenuOpen by remember { mutableStateOf(false) }
    // HyperOS 风格大标题下拉文件夹与视图选择器浮岛显隐态
    var isFolderPickerOpen by remember { mutableStateOf(false) }

    // 筛选胶囊条默认收起；点击搜索条右侧筛选漏斗或已激活特定筛选标签时平滑展开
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
            "favorite" to "仅收藏",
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
    val effectiveTreeBottomPadding = maxOf(navBarBottom + 104.dp, imeBottom + 16.dp)
    val effectiveListBottomPadding = maxOf(navBarBottom + 100.dp, imeBottom + 20.dp)

    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current

    // 统一派生当前实际渲染的列表类型，与下方视图分支保持严格一致，避免切换视图后状态错位
    val isMasonryMode by rememberUpdatedState(
        uiState.isMasonryView && !uiState.isCompactView && uiState.filteredSnippets.isNotEmpty() && !uiState.isLoading
    )
    val isScrolling = if (isMasonryMode) masonryState.isScrollInProgress else listState.isScrollInProgress

    // 🌟 滚动联动顶栏/搜索框/FAB 智能收起状态：
    // 上滑超过 28dp 时平滑收起搜索条并收敛顶栏，轻向下拉 16dp 或回顶时瞬间恢复；
    // 搜索框有内容或聚焦时锁定展开不误收；手指滑动列表时自动清除搜索框残留焦点。
    var isSearchFocused by remember { mutableStateOf(false) }
    var isChromeCollapsed by remember { mutableStateOf(false) }
    val latestIsSearchFocused by rememberUpdatedState(isSearchFocused)
    // isAtListTop 仅依赖 listState / masonryState 保持稳定引用，内部通过 rememberUpdatedState
    // 实时读取 isMasonryMode，彻底杜绝切换视图后 NestedScrollConnection 闭包持有陈旧引用的问题
    val isAtListTop by remember(listState, masonryState) {
        derivedStateOf {
            if (isMasonryMode) {
                masonryState.firstVisibleItemIndex == 0 && masonryState.firstVisibleItemScrollOffset <= 12
            } else {
                listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset <= 12
            }
        }
    }
    LaunchedEffect(isAtListTop) {
        if (isAtListTop && isChromeCollapsed) {
            isChromeCollapsed = false
        }
    }
    val effectiveChromeCollapsed = isChromeCollapsed &&
        uiState.searchQuery.isBlank() &&
        !isSearchFocused &&
        uiState.folderLayoutMode != FolderLayoutMode.CLASSIC_TREE

    LaunchedEffect(effectiveChromeCollapsed) {
        onChromeCollapsedChange?.invoke(effectiveChromeCollapsed)
    }

    val collapseThresholdPx = with(density) { 28.dp.toPx() }
    val expandThresholdPx = with(density) { 16.dp.toPx() }
    // 顶栏收缩腾出约 70dp 高度，要求列表总可滚动余量超过 84dp 才允许收起，防止极短列表收起后瞬间回顶弹回
    val minScrollableOverflowPx = with(density) { 84.dp.toPx() }
    val chromeNestedScroll = remember(listState, masonryState, collapseThresholdPx, expandThresholdPx, minScrollableOverflowPx) {
        object : NestedScrollConnection {
            private var scrollAccumPx = 0f

            // 判断当前活跃列表是否具备足够的可滚动余量，避免极短列表收起顶栏后因视口变高瞬间回顶弹回
            private fun hasEnoughScrollableOverflow(): Boolean {
                return if (isMasonryMode) {
                    if (masonryState.firstVisibleItemIndex > 0) return true
                    val layoutInfo = masonryState.layoutInfo
                    val visibleItems = layoutInfo.visibleItemsInfo
                    if (visibleItems.isEmpty()) return false
                    var maxIndex = 0
                    var maxBottom = 0
                    for (i in visibleItems.indices) {
                        val item = visibleItems[i]
                        if (item.index > maxIndex) maxIndex = item.index
                        val bottom = item.offset.y + item.size.height
                        if (bottom > maxBottom) maxBottom = bottom
                    }
                    if (maxIndex < layoutInfo.totalItemsCount - 1) return true
                    val remainingBottom = (maxBottom - layoutInfo.viewportEndOffset).coerceAtLeast(0)
                    (masonryState.firstVisibleItemScrollOffset + remainingBottom) > minScrollableOverflowPx
                } else {
                    if (listState.firstVisibleItemIndex > 0) return true
                    val layoutInfo = listState.layoutInfo
                    val visibleItems = layoutInfo.visibleItemsInfo
                    if (visibleItems.isEmpty()) return false
                    val lastVisible = visibleItems.last()
                    if (lastVisible.index < layoutInfo.totalItemsCount - 1) return true
                    val remainingBottom = (lastVisible.offset + lastVisible.size - layoutInfo.viewportEndOffset).coerceAtLeast(0)
                    (listState.firstVisibleItemScrollOffset + remainingBottom) > minScrollableOverflowPx
                }
            }

            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                // 用户手指垂直滑动列表时自动清除搜索框残留焦点，避免焦点锁死顶栏隐藏逻辑
                if (source == NestedScrollSource.UserInput &&
                    latestIsSearchFocused &&
                    kotlin.math.abs(available.y) > 2f
                ) {
                    focusManager.clearFocus()
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                // 基于列表实际消费的垂直滚动量判定收起，确保位置已更新且过滤掉不可滚列表的空滑
                val dy = consumed.y
                if (dy < -0.5f) {
                    scrollAccumPx = if (scrollAccumPx < 0f) scrollAccumPx + dy else dy
                    if (scrollAccumPx < -collapseThresholdPx && !isAtListTop && hasEnoughScrollableOverflow()) {
                        isChromeCollapsed = true
                        scrollAccumPx = 0f
                    }
                } else if (dy > 0.5f || (isAtListTop && available.y > 0.5f)) {
                    // 向下拉动（含已在顶部继续下拉的越界拖拽）时平滑恢复搜索栏
                    val expandDy = if (dy > 0.5f) dy else available.y
                    scrollAccumPx = if (scrollAccumPx > 0f) scrollAccumPx + expandDy else expandDy
                    if (scrollAccumPx > expandThresholdPx) {
                        isChromeCollapsed = false
                        scrollAccumPx = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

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

    var isTopRightMenuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(isTopRightMenuOpen) {
        onTopRightMenuOpenChange?.invoke(isTopRightMenuOpen)
    }

    val filesBackdropState = rememberHyperOsBackdropState()
    // 动态记录展开态顶栏实际像素高度，仅在未收起时更新，避免上滑收起搜索栏瞬间导致列表跳动
    var expandedHeaderHeightPx by remember { mutableIntStateOf(0) }
    val fallbackHeaderHeight = statusBarTop + if (uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE) 166.dp else 128.dp
    val measuredHeaderHeightDp = if (expandedHeaderHeightPx > 0) {
        with(density) { expandedHeaderHeightPx.toDp() }
    } else {
        fallbackHeaderHeight
    }
    val effectiveListTopPadding by animateDpAsState(
        targetValue = measuredHeaderHeightDp + 4.dp,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 480f),
        label = "files_list_top_padding"
    )
    // 预缓存与页面同色温的顶部羽化渐变遮罩，内容上滑穿透顶栏背后时柔和淡出，消除硬切线
    val headerBgColor = MaterialTheme.colorScheme.background
    val headerFadeBrush = remember(headerBgColor) {
        Brush.verticalGradient(
            0.00f to headerBgColor.copy(alpha = 0.98f),
            0.76f to headerBgColor.copy(alpha = 0.92f),
            0.90f to headerBgColor.copy(alpha = 0.50f),
            1.00f to Color.Transparent
        )
    }

    // 顶层悬浮羽化顶栏（复刻小米笔记全屏穿透 + 柔雾渐隐 + 右上角悬浮玻璃圆球质感）
    val topOverlayChrome: @Composable () -> Unit = {
        val headerTitle = when {
            uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE -> "目录树"
            uiState.selectedFolder == "" -> "未归档"
            uiState.selectedFolder != null -> uiState.selectedFolder.substringAfterLast('/')
            uiState.selectedFilterTag.equals("favorite", ignoreCase = true) -> "星标收藏"
            else -> "全部笔记"
        }
        val headerCount = if (uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE) {
            uiState.snippets.size
        } else {
            uiState.filteredSnippets.size
        }

        val headerTopPad by animateDpAsState(
            targetValue = if (effectiveChromeCollapsed) 6.dp else 14.dp,
            animationSpec = spring(dampingRatio = 1.0f, stiffness = 480f),
            label = "header_top_pad"
        )
        val headerBottomPad by animateDpAsState(
            targetValue = if (effectiveChromeCollapsed) 4.dp else 8.dp,
            animationSpec = spring(dampingRatio = 1.0f, stiffness = 480f),
            label = "header_bottom_pad"
        )
        val headerTitleSizeSp by animateFloatAsState(
            targetValue = if (effectiveChromeCollapsed) 18.5f else 27f,
            animationSpec = spring(dampingRatio = 1.0f, stiffness = 480f),
            label = "header_title_size"
        )
        // 右上角「⋮」按钮：滚动离顶后平滑浮起为与二级页同款的 40dp 悬浮微晶玻璃圆球
        val showFloatingOrb = !isAtListTop || effectiveChromeCollapsed
        val orbFillColor = if (isDarkTheme) {
            Color(0xFF1C1C1E).copy(alpha = if (showFloatingOrb) 0.88f else 0f)
        } else {
            Color.White.copy(alpha = if (showFloatingOrb) 0.92f else 0f)
        }
        val orbBorderColor = if (isDarkTheme) {
            Color.White.copy(alpha = if (showFloatingOrb) 0.14f else 0f)
        } else {
            Color.Black.copy(alpha = if (showFloatingOrb) 0.06f else 0f)
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            // 底部多延 18dp 羽化渐变尾巴（不拦截下方卡片点击），让上滑卡片在柔雾中自然淡出
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(headerFadeBrush)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 18.dp)
                    .onSizeChanged { size ->
                        if (!effectiveChromeCollapsed && size.height > 0) {
                            expandedHeaderHeightPx = size.height
                        }
                    }
                    .padding(top = statusBarTop)
            ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = headerTopPad, bottom = headerBottomPad)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左侧：HyperOS 4 笔记风格大标题目录侧边栏入口（全部笔记 / 星标 / 文件夹 / 目录树）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .bouncyClickable(
                            scaleDown = 0.96f,
                            hapticStyle = HapticStyle.TICK,
                            onClick = {
                                if (onOpenFolderDrawer != null) {
                                    onOpenFolderDrawer()
                                } else {
                                    isFolderPickerOpen = true
                                }
                            }
                        )
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("btn_folder_picker_title")
                ) {
                    Text(
                        text = headerTitle,
                        fontSize = headerTitleSizeSp.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.5).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = AppIcons.Action.ArrowDown,
                        contentDescription = "打开目录侧边栏",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$headerCount",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        style = TextStyle(fontFeatureSettings = "tnum")
                    )
                }

                // 中间空白区轻触一键平滑回顶（长列表快速回到顶部）
                Spacer(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                if (!isAtListTop) {
                                    haptics.tick()
                                    isChromeCollapsed = false
                                    coroutineScope.launch {
                                        if (uiState.isMasonryView && !uiState.isCompactView) {
                                            masonryState.animateScrollToItem(0)
                                        } else {
                                            listState.animateScrollToItem(0)
                                        }
                                    }
                                }
                            }
                        )
                )

                // 右侧：单枚「⋮」澎湃级联菜单入口（上滑滚离顶部时平滑浮起为悬浮微晶玻璃圆球）
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .bouncyPress(scaleDown = 0.88f)
                        .then(
                            if (showFloatingOrb) {
                                Modifier.shadow(
                                    elevation = if (isDarkTheme) 6.dp else 8.dp,
                                    shape = CircleShape,
                                    ambientColor = Color.Black.copy(alpha = if (isDarkTheme) 0.45f else 0.14f),
                                    spotColor = Color.Black.copy(alpha = if (isDarkTheme) 0.45f else 0.12f)
                                )
                            } else {
                                Modifier
                            }
                        )
                        .clip(CircleShape)
                        .background(orbFillColor)
                        .then(
                            if (showFloatingOrb) {
                                Modifier.border(0.6.dp, orbBorderColor, CircleShape)
                            } else {
                                Modifier
                            }
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {
                                haptics.tick()
                                isTopRightMenuOpen = true
                            }
                        )
                        .testTag("btn_display_options")
                ) {
                    Icon(
                        imageVector = AppIcons.Action.More.outlined,
                        contentDescription = "更多选项（视图、排序、云同步与设置）",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(21.dp)
                    )
                    if (uiState.hasRemoteUpdate) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 7.dp, end = 7.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            // =======================================================================
            // 第 2 行：上滑自动平滑收起、下拉瞬间浮出的圆角胶囊搜索条 (44dp 暖沙灰极简净面)
            // =======================================================================
            val searchCapsuleBg = if (isDarkTheme) HyperNoteSearchBgDark else HyperNoteSearchBgLight
            val isFilterTagSelected = uiState.selectedFilterTag != "all"
            val isFilterActive = isFilterExpanded || isFilterTagSelected

            AnimatedVisibility(
                visible = !effectiveChromeCollapsed,
                enter = expandVertically(
                    animationSpec = spring(dampingRatio = 1.0f, stiffness = 480f)
                ) + fadeIn(animationSpec = tween(durationMillis = 150)),
                exit = shrinkVertically(
                    animationSpec = spring(dampingRatio = 1.0f, stiffness = 520f)
                ) + fadeOut(animationSpec = tween(durationMillis = 110))
            ) {
            Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(10.dp))
            // 右侧内嵌清空按钮与筛选漏斗开关，零描边、零重阴影

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = searchCapsuleBg,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .heightIn(min = 44.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Search,
                        contentDescription = "搜索",
                        tint = if (searchTextFieldValue.text.isNotEmpty()) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    BasicTextField(
                        value = searchTextFieldValue,
                        onValueChange = { newValue ->
                            searchTextFieldValue = newValue
                            if (newValue.text != uiState.searchQuery) {
                                onSearchChange(newValue.text)
                            }
                        },
                        textStyle = TextStyle(
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        decorationBox = { innerTextField ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (searchTextFieldValue.text.isEmpty()) {
                                    Text(
                                        text = "搜索笔记、代码或标签...",
                                        fontSize = 13.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    )
                                }
                                innerTextField()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { isSearchFocused = it.isFocused }
                            .testTag("input_main_search")
                    )

                    if (searchTextFieldValue.text.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                haptics.subtle()
                                searchTextFieldValue = TextFieldValue("")
                                onSearchChange("")
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_clear_search")
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Clear,
                                contentDescription = "清除搜索",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    // 内嵌筛选漏斗开关（热区扩至 36dp，激活小圆点跟随主题主色）
                    Box {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                isFilterExpanded = !isFilterExpanded
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_toggle_filter")
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Filter.outlined,
                                contentDescription = "按语言或状态筛选",
                                tint = if (isFilterActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        if (isFilterTagSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                }
            }

            // 按需平滑展开语言/收藏/同步筛选胶囊行
            AnimatedVisibility(
                visible = isFilterExpanded || uiState.selectedFilterTag != "all",
                enter = expandVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeIn(),
                exit = shrinkVertically(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)) + fadeOut(),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    filterOptions.forEach { (tagKey, tagLabel) ->
                        val isSelected = uiState.selectedFilterTag.equals(tagKey, ignoreCase = true)
                        val tagBgColor = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            if (isDarkTheme) HyperNoteSurfaceDark else HyperNoteSurfaceLight
                        }
                        val tagTextColor = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }

                        Surface(
                            shape = CardShapePill,
                            color = tagBgColor,
                            shadowElevation = 0.dp,
                            modifier = Modifier
                                .clip(CardShapePill)
                                .bouncyClickable(
                                    scaleDown = 0.94f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = { onFilterSelect(tagKey) }
                                )
                                .testTag("filter_pill_$tagKey")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                            ) {
                                if (tagKey == "favorite") {
                                    Icon(
                                        imageVector = AppIcons.Action.Star.filled,
                                        contentDescription = null,
                                        tint = if (isSelected) tagTextColor else BrandAmber,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = tagLabel,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = tagTextColor
                                )
                            }
                        }
                    }
                }
            }
            }
            }

            // 当搜索条随上滑收起且仍有筛选标签激活时，保留一行极薄可一键清除的筛选提示胶囊
            AnimatedVisibility(
                visible = effectiveChromeCollapsed && isFilterTagSelected,
                enter = expandVertically(spring(dampingRatio = 1.0f, stiffness = 500f)) + fadeIn(),
                exit = shrinkVertically(spring(dampingRatio = 1.0f, stiffness = 520f)) + fadeOut()
            ) {
                val activeLabel = filterOptions.firstOrNull {
                    it.first.equals(uiState.selectedFilterTag, ignoreCase = true)
                }?.second ?: uiState.selectedFilterTag
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = CardShapePill,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.22f else 0.12f),
                        modifier = Modifier
                            .clip(CardShapePill)
                            .bouncyClickable(
                                scaleDown = 0.94f,
                                hapticStyle = HapticStyle.SUBTLE,
                                onClick = { onFilterSelect("all") }
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "已筛选：$activeLabel",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = AppIcons.Action.Clear,
                                contentDescription = "清除筛选",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
            }
        }

        // 目录树模式专属轻胶囊工具条（返回卡片流 + 新建目录 + 一键展开/收起全部）
        val allFoldersList = remember(uiState.allFolders) { uiState.allFolders + "" }
        val isAllExpanded = remember(uiState.expandedFolders, allFoldersList) {
            allFoldersList.isNotEmpty() && allFoldersList.all { uiState.expandedFolders.contains(it) }
        }
        if (uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左侧：返回卡片流轻胶囊（唯一轻底色主视觉锚点）
                Surface(
                    shape = CardShapePill,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.18f else 0.10f),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .clip(CardShapePill)
                        .bouncyClickable(
                            scaleDown = 0.94f,
                            hapticStyle = HapticStyle.TICK,
                            onClick = { onSetFolderLayoutMode(FolderLayoutMode.MODERN) }
                        )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.5.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Back,
                            contentDescription = "返回卡片流",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "卡片流",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // 右侧：无底色轻图文操作组（去除纯白填充胶囊，减轻上半屏色块堆叠感）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .bouncyClickable(
                                scaleDown = 0.94f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = onCreateFolder
                            )
                            .padding(horizontal = 8.dp, vertical = 5.5.dp)
                            .testTag("btn_tree_quick_create_folder")
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.CreateFolder.outlined,
                            contentDescription = "新建目录",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.5.dp)
                        )
                        Text(
                            text = "新建目录",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .bouncyClickable(
                                scaleDown = 0.94f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = {
                                    if (isAllExpanded) onCollapseAllFolders()
                                    else onExpandAllFolders(allFoldersList)
                                }
                            )
                            .padding(horizontal = 8.dp, vertical = 5.5.dp)
                            .testTag("btn_tree_quick_expand_all")
                    ) {
                        Icon(
                            imageVector = if (isAllExpanded) AppIcons.Action.ArrowUp else AppIcons.Action.ArrowDown,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            modifier = Modifier.size(14.5.dp)
                        )
                        Text(
                            text = if (isAllExpanded) "收起全部" else "展开全部",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f)
                        )
                    }
                }
            }
        }

        // 底沿 2dp 同步流指示器（仅后台加载时显现）
        SyncGlowTrack(
            isSyncing = uiState.isLoading,
            modifier = Modifier.fillMaxWidth()
        )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_files")
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .hyperOsBackdropSource(filesBackdropState)
            .nestedScroll(chromeNestedScroll)
    ) {
        // =======================================================================
        // 步骤 3：核心内容呈现路由 (View Branching Pipeline) — 全屏穿透渲染至状态栏下方
        // 分支 A：CLASSIC_TREE -> 挂载专业级目录树组件 [ExplorerTreeView]
        // 分支 B：MODERN -> 挂载流式懒加载卡片列表 [LazyVerticalStaggeredGrid / LazyColumn]
        // =======================================================================
        if (uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE) {
            ExplorerTreeView(
                uiState = uiState,
                isDarkTheme = isDarkTheme,
                showHeader = false,
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = effectiveListTopPadding,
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
        } else if (uiState.isMasonryView && !uiState.isCompactView && uiState.filteredSnippets.isNotEmpty() && !uiState.isLoading) {
            // =======================================================================
            // 分支 B1：HyperOS 笔记双列瀑布流网格 (2-Column Staggered Grid)
            // 使用父层提升的 masonryState，保障切页保持滚动位置并驱动顶部 Scrim 羽化
            // =======================================================================
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                state = masonryState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("screen_files_masonry"),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = effectiveListTopPadding,
                    bottom = effectiveListBottomPadding
                ),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalItemSpacing = 10.dp
            ) {
                staggeredItems(
                    items = uiState.filteredSnippets,
                    key = { it.id },
                    contentType = { "masonry_snippet_card" }
                ) { snippet ->
                    SnippetCardItem(
                        snippet = snippet,
                        isCompactView = false,
                        isMasonryStyle = true,
                        currentTheme = uiState.currentTheme,
                        codeFont = uiState.codeFont,
                        shouldShowFolderTag = uiState.selectedFolder == null,
                        isRevealed = false,
                        onRevealChange = {},
                        onSnippetClick = onSnippetClick,
                        onToggleStar = onToggleStar,
                        onDeleteSnippet = onDeleteSnippet,
                        onCopySnippet = onCopySnippet,
                        onExportSnippetToLocalFolder = onExportSnippetToLocalFolder,
                        onRenameSnippet = onRenameSnippet,
                        onMoveSnippetToFolder = onMoveSnippetToFolder,
                        modifier = Modifier.animateItem(
                            fadeInSpec = HyperOsSpringSpecs.ListItemFade,
                            fadeOutSpec = HyperOsSpringSpecs.ListItemFade,
                            placementSpec = HyperOsSpringSpecs.ListItemPlacement
                        )
                    )
                }

                item(span = StaggeredGridItemSpan.FullLine, key = "end_of_masonry_endcap") {
                    Text(
                        text = "• 共 ${uiState.filteredSnippets.size} 篇 •",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 4.dp)
                    )
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("screen_files_list"),
                contentPadding = PaddingValues(
                    start = 18.dp,
                    end = 18.dp,
                    top = effectiveListTopPadding,
                    bottom = effectiveListBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(if (uiState.isCompactView) 8.dp else 12.dp)
            ) {

                // =======================================================================
                // 步骤 3.1：异步加载微光骨架屏 (Shimmer Skeletons)
                // =======================================================================
                if (uiState.isLoading) {
                    if (uiState.isCompactView) {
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
                    } else if (uiState.isMasonryView) {
                        // 双列瀑布流专属加载骨架，与实际渲染双列形态保持完全一致
                        items(
                            count = 3,
                            key = { index -> "skeleton_masonry_row_$index" },
                            contentType = { "skeleton_masonry_row" }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                SnippetCardSkeleton(
                                    isDark = isDarkTheme,
                                    isMasonryStyle = true,
                                    modifier = Modifier.weight(1f)
                                )
                                SnippetCardSkeleton(
                                    isDark = isDarkTheme,
                                    isMasonryStyle = true,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    } else {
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
                    // 步骤 3.2：新装应用或零资产纯净空状态引导
                    // =======================================================================
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isDarkTheme) HyperNoteSurfaceDark else HyperNoteSurfaceLight,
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
                                    text = "开启您的代码与笔记库",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "点击右下角 + 立即记录灵感，或导入示例、连接 Git 仓库同步已有资产。",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(20.dp))

                                Button(
                                    onClick = onNewSnippetClick,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary
                                    ),
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 42.dp)
                                ) {
                                    Icon(AppIcons.Action.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("新建第一篇笔记/代码", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = onNavigateToGit,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 38.dp)
                                    ) {
                                        Icon(
                                            AppIcons.Cloud.CloudSync.outlined,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Git 同步", fontSize = 12.5.sp)
                                    }

                                    TextButton(
                                        onClick = onLoadSampleSnippets,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 38.dp)
                                    ) {
                                        Icon(
                                            AppIcons.Editor.FastBolt.outlined,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("载入示例", fontSize = 12.5.sp)
                                    }
                                }
                            }
                        }
                    }
                } else if (uiState.filteredSnippets.isEmpty()) {
                    // =======================================================================
                    // 步骤 3.3：关键字或筛选结果为空提示
                    // =======================================================================
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isDarkTheme) HyperNoteSurfaceDark else HyperNoteSurfaceLight,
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
                                    text = "未检索到匹配的内容",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "可尝试更换筛选条件或切换顶部目录",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    // =========================================================================
                    // 分支 B2：HyperOS 轻盈单列笔记 / 紧凑行表直出流 (0 阻隔直达内容)
                    // =========================================================================
                    items(
                        items = uiState.filteredSnippets,
                        key = { it.id },
                        contentType = { if (uiState.isCompactView) "compact_snippet_card" else "snippet_card" }
                    ) { snippet ->
                        val itemAnimationModifier = Modifier.animateItem(
                            fadeInSpec = HyperOsSpringSpecs.ListItemFade,
                            fadeOutSpec = HyperOsSpringSpecs.ListItemFade,
                            placementSpec = HyperOsSpringSpecs.ListItemPlacement
                        )
                        SnippetCardItem(
                            snippet = snippet,
                            isCompactView = uiState.isCompactView,
                            currentTheme = uiState.currentTheme,
                            codeFont = uiState.codeFont,
                            shouldShowFolderTag = uiState.selectedFolder == null,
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

                    // 极简列表尾注
                    item(key = "end_of_list_endcap") {
                        Text(
                            text = "• 共 ${uiState.filteredSnippets.size} 篇 •",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp, bottom = 4.dp)
                        )
                    }
                }
            }
        }

        // 顶层挂载悬浮羽化顶栏（位于内容流之上，不阻断底层卡片穿透至状态栏）
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
        ) {
            topOverlayChrome()
        }
    }

    // 澎湃 OS 4 右上角级联毛玻璃主菜单（收敛切换视图 / 排序方式 / 云同步与存储 / 设置）
    val currentViewLabel = when {
        uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE -> "目录树视图"
        uiState.isCompactView -> "紧凑列表"
        uiState.isMasonryView -> "双列瀑布流"
        else -> "单列卡片"
    }
    val syncSubtitle = when {
        uiState.hasRemoteUpdate -> "远端有新提交"
        uiState.gitConfig.isAuthenticated -> "已连接云端"
        else -> "未连接"
    }
    val mainMenuItems = listOf(
        CascadingMenuItem(
            id = "view_mode",
            title = "切换视图",
            subtitle = currentViewLabel,
            icon = AppIcons.Action.ViewAgenda.outlined,
            subItems = listOf(
                CascadingSubOption(
                    id = "view_masonry",
                    label = "双列瀑布流",
                    isSelected = uiState.folderLayoutMode != FolderLayoutMode.CLASSIC_TREE && uiState.isMasonryView && !uiState.isCompactView,
                    onSelect = {
                        onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                        onSetNoteListMode(false, true)
                    }
                ),
                CascadingSubOption(
                    id = "view_single",
                    label = "单列卡片",
                    isSelected = uiState.folderLayoutMode != FolderLayoutMode.CLASSIC_TREE && !uiState.isMasonryView && !uiState.isCompactView,
                    onSelect = {
                        onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                        onSetNoteListMode(false, false)
                    }
                ),
                CascadingSubOption(
                    id = "view_compact",
                    label = "紧凑列表",
                    isSelected = uiState.folderLayoutMode != FolderLayoutMode.CLASSIC_TREE && uiState.isCompactView,
                    onSelect = {
                        onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                        onSetNoteListMode(true, false)
                    }
                ),
                CascadingSubOption(
                    id = "view_tree",
                    label = "极客目录树",
                    isSelected = uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE,
                    onSelect = {
                        onSetFolderLayoutMode(FolderLayoutMode.CLASSIC_TREE)
                    }
                )
            )
        ),
        CascadingMenuItem(
            id = "sort",
            title = "排序方式",
            subtitle = uiState.sortOption.displayName,
            icon = AppIcons.Action.Sort,
            subItems = SortOption.entries.map { opt ->
                CascadingSubOption(
                    id = "sort_${opt.name.lowercase()}",
                    label = opt.displayName,
                    isSelected = uiState.sortOption == opt,
                    onSelect = { onSortSelect(opt) }
                )
            }
        ),
        CascadingMenuItem(
            id = "git_sync",
            title = "云同步与存储",
            subtitle = syncSubtitle,
            icon = AppIcons.Cloud.CloudSync.outlined,
            badgeDotColor = if (uiState.hasRemoteUpdate) MaterialTheme.colorScheme.primary else null,
            onClick = onNavigateToGit
        ),
        CascadingMenuItem(
            id = "settings",
            title = "设置",
            icon = AppIcons.Nav.Settings.outlined,
            onClick = onNavigateToSettings
        )
    )

    CompositionLocalProvider(LocalAppBackdropState provides filesBackdropState) {
    HyperOsCascadingMenu(
        visible = isTopRightMenuOpen,
        isDark = isDarkTheme,
        topAnchorPadding = statusBarTop + 12.dp,
        items = mainMenuItems,
        onDismiss = { isTopRightMenuOpen = false }
    )
    }
    }

    // HyperOS 风格大标题下拉文件夹与视图选择器浮岛
    if (isFolderPickerOpen) {
        FolderPickerIslandSheet(
            uiState = uiState,
            isDark = isDarkTheme,
            onDismiss = { isFolderPickerOpen = false },
            onSelectAll = {
                isFolderPickerOpen = false
                onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                onSelectFolder(null)
                onFilterSelect("all")
            },
            onSelectFavorites = {
                isFolderPickerOpen = false
                onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                onSelectFolder(null)
                onFilterSelect("favorite")
            },
            onSelectUnfiled = {
                isFolderPickerOpen = false
                onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                onFilterSelect("all")
                onSelectFolder("")
            },
            onSelectFolder = { folder ->
                isFolderPickerOpen = false
                onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                onFilterSelect("all")
                onSelectFolder(folder)
            },
            onSwitchToTree = {
                isFolderPickerOpen = false
                onSetFolderLayoutMode(FolderLayoutMode.CLASSIC_TREE)
            },
            onCreateFolder = {
                isFolderPickerOpen = false
                onCreateFolder()
            },
            onRenameFolder = { folder ->
                isFolderPickerOpen = false
                onRenameFolder(folder)
            },
            onDeleteFolder = { folder ->
                isFolderPickerOpen = false
                onDeleteFolder(folder)
            }
        )
    }

    // 视图形态、极客目录树与排序偏好悬浮浮岛
    if (isDisplayOptionsMenuOpen) {
        FilesDisplayOptionsSheet(
            isCompactView = uiState.isCompactView,
            isMasonryView = uiState.isMasonryView,
            isTreeMode = uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE,
            currentSort = uiState.sortOption,
            onSelectNoteListMode = { compact, masonry ->
                onSetNoteListMode(compact, masonry)
            },
            onSelectTreeMode = {
                onSetFolderLayoutMode(FolderLayoutMode.CLASSIC_TREE)
            },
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
    isMasonryStyle: Boolean = false,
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
            isMasonryStyle = isMasonryStyle,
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
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.25f else 0.14f)
    } else {
        if (isDark) androidx.compose.ui.graphics.Color(0x28FFFFFF) else androidx.compose.ui.graphics.Color(0x99FFFFFF)
    }
    val pillBorderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
    } else {
        if (isDark) androidx.compose.ui.graphics.Color(0x1AFFFFFF) else HyperNoteBorderLight
    }
    val pillTextColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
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
 * HyperOS 4 笔记化视图与排序偏好悬浮浮岛 (FilesDisplayOptionsSheet)
 * 支持四态视图切换（轻盈单列 / 双列瀑布流 / 紧凑行表 / 极客目录树）与 4 种排序规则。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilesDisplayOptionsSheet(
    isCompactView: Boolean,
    isMasonryView: Boolean,
    isTreeMode: Boolean,
    currentSort: SortOption,
    onSelectNoteListMode: (isCompact: Boolean, isMasonry: Boolean) -> Unit,
    onSelectTreeMode: () -> Unit,
    onSortSelect: (SortOption) -> Unit,
    onDismissRequest: () -> Unit,
    isDarkTheme: Boolean
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val islandSurface = if (isDarkTheme) HyperNoteSurfaceDark else HyperNoteSurfaceLight

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        dragHandle = null,
        scrimColor = if (isDarkTheme) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.30f)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = islandSurface,
            shadowElevation = if (isDarkTheme) 0.dp else 10.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = navBarBottom + 14.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .heightIn(max = screenHeight * 0.78f)
                .then(
                    if (isDarkTheme) Modifier.border(0.6.dp, HyperNoteBorderDark, RoundedCornerShape(28.dp))
                    else Modifier
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    text = "视图与排序",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.3).sp
                )
                Spacer(modifier = Modifier.height(14.dp))

                // 分组一：呈现形态（四选一网格）
                Text(
                    text = "排布形态",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                val isSingleColumn = !isTreeMode && !isCompactView && !isMasonryView
                val isMasonrySelected = !isTreeMode && !isCompactView && isMasonryView
                val isCompactSelected = !isTreeMode && isCompactView

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DisplayModeOptionCard(
                        icon = AppIcons.Action.ViewAgenda.outlined,
                        title = "轻盈单列",
                        selected = isSingleColumn,
                        isDark = isDarkTheme,
                        onClick = { onSelectNoteListMode(false, false) },
                        modifier = Modifier.weight(1f)
                    )
                    DisplayModeOptionCard(
                        icon = AppIcons.Nav.Dashboard.outlined,
                        title = "双列瀑布",
                        selected = isMasonrySelected,
                        isDark = isDarkTheme,
                        onClick = { onSelectNoteListMode(false, true) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DisplayModeOptionCard(
                        icon = AppIcons.Action.TableRows.outlined,
                        title = "紧凑行表",
                        selected = isCompactSelected,
                        isDark = isDarkTheme,
                        onClick = { onSelectNoteListMode(true, false) },
                        modifier = Modifier.weight(1f)
                    )
                    DisplayModeOptionCard(
                        icon = AppIcons.Settings.Folder.outlined,
                        title = "极客目录树",
                        selected = isTreeMode,
                        isDark = isDarkTheme,
                        onClick = onSelectTreeMode,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 分组二：排序规则
                Text(
                    text = "排序方式",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))

                val sortItems = listOf(
                    Triple(SortOption.RECENT, AppIcons.State.History, "最近修改或同步优先"),
                    Triple(SortOption.TITLE, AppIcons.Action.Sort, "标题字母 A - Z 排序"),
                    Triple(SortOption.LANGUAGE, AppIcons.Editor.Code.outlined, "按语法语言分类聚类"),
                    Triple(SortOption.STARRED_FIRST, AppIcons.Action.Star.filled, "星标收藏优先置顶")
                )

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    sortItems.forEach { (option, icon, desc) ->
                        val isSelected = currentSort == option
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                            else if (isDarkTheme) Color(0xFF222225) else Color(0xFFF3F2EE),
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = option.displayName,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = desc,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = AppIcons.Action.Check,
                                        contentDescription = "已选择",
                                        tint = MaterialTheme.colorScheme.primary,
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
}

@Composable
private fun DisplayModeOptionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    selected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val unselectedBg = if (isDark) Color(0xFF222225) else Color(0xFFF3F2EE)
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) accent.copy(alpha = 0.12f) else unselectedBg,
        border = if (selected) androidx.compose.foundation.BorderStroke(1.2.dp, accent) else null,
        modifier = modifier
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(14.dp))
            .bouncyClickable(
                scaleDown = 0.96f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (selected) {
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = AppIcons.Action.Check,
                    contentDescription = "已选择",
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

/**
 * HyperOS 4 笔记风格大标题下拉文件夹与视图选择器悬浮浮岛 (FolderPickerIslandSheet)
 * 一站式完成「全部笔记 / ★ 星标收藏 / 未归档 / 各文件夹切换 / 重命名与解散 / 新建文件夹 / 切入极客目录树」
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FolderPickerIslandSheet(
    uiState: SnippetUiState,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSelectAll: () -> Unit,
    onSelectFavorites: () -> Unit,
    onSelectUnfiled: () -> Unit,
    onSelectFolder: (String) -> Unit,
    onSwitchToTree: () -> Unit,
    onCreateFolder: () -> Unit,
    onRenameFolder: (String) -> Unit,
    onDeleteFolder: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val islandSurface = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val itemBg = if (isDark) Color(0xFF222225) else Color(0xFFF3F2EE)

    val folderCounts = remember(uiState.snippets, uiState.allFolders) {
        uiState.allFolders.associateWith { folder ->
            val norm = folder.trim().replace('\\', '/').trim('/')
            uiState.snippets.count {
                it.normalizedFolderPath.equals(norm, ignoreCase = true) ||
                    it.normalizedFolderPath.startsWith("$norm/", ignoreCase = true)
            }
        }
    }
    val unfiledCount = remember(uiState.snippets) {
        uiState.snippets.count { it.normalizedFolderPath.isBlank() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        dragHandle = null,
        scrimColor = if (isDark) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.30f)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = islandSurface,
            shadowElevation = if (isDark) 0.dp else 10.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = navBarBottom + 14.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .heightIn(max = screenHeight * 0.78f)
                .then(
                    if (isDark) Modifier.border(0.6.dp, HyperNoteBorderDark, RoundedCornerShape(28.dp))
                    else Modifier
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "文件夹与视图",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "+ 新建文件夹",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .bouncyClickable(
                                scaleDown = 0.94f,
                                hapticStyle = HapticStyle.CONFIRM,
                                onClick = onCreateFolder
                            )
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("btn_create_folder_appbar")
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val isAllActive = uiState.folderLayoutMode != FolderLayoutMode.CLASSIC_TREE &&
                        uiState.selectedFolder == null &&
                        uiState.selectedFilterTag == "all"
                    val isFavActive = uiState.folderLayoutMode != FolderLayoutMode.CLASSIC_TREE &&
                        uiState.selectedFolder == null &&
                        uiState.selectedFilterTag.equals("favorite", ignoreCase = true)
                    val isUnfiledActive = uiState.folderLayoutMode != FolderLayoutMode.CLASSIC_TREE &&
                        uiState.selectedFolder == ""

                    FolderPickerRow(
                        icon = AppIcons.Action.ViewAgenda.outlined,
                        title = "全部笔记",
                        count = uiState.totalCount,
                        selected = isAllActive,
                        accentColor = MaterialTheme.colorScheme.primary,
                        defaultBg = itemBg,
                        onClick = onSelectAll
                    )
                    FolderPickerRow(
                        icon = AppIcons.Action.Star.filled,
                        title = "星标收藏",
                        count = uiState.starredCount,
                        selected = isFavActive,
                        accentColor = BrandAmber,
                        defaultBg = itemBg,
                        onClick = onSelectFavorites
                    )
                    FolderPickerRow(
                        icon = AppIcons.Settings.Storage.outlined,
                        title = "未归档",
                        count = unfiledCount,
                        selected = isUnfiledActive,
                        accentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        defaultBg = itemBg,
                        onClick = onSelectUnfiled
                    )

                    if (uiState.allFolders.isNotEmpty()) {
                        Text(
                            text = "文件夹 (${uiState.allFolders.size})",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                        )
                        uiState.allFolders.forEach { folder ->
                            var menuExpanded by remember(folder) { mutableStateOf(false) }
                            val isFolderSelected = uiState.folderLayoutMode != FolderLayoutMode.CLASSIC_TREE &&
                                uiState.selectedFolder == folder
                            FolderPickerRow(
                                icon = AppIcons.Settings.Folder.outlined,
                                title = folder,
                                count = folderCounts[folder] ?: 0,
                                selected = isFolderSelected,
                                accentColor = MaterialTheme.colorScheme.primary,
                                defaultBg = itemBg,
                                onClick = { onSelectFolder(folder) },
                                trailingContent = {
                                    Box {
                                        IconButton(
                                            onClick = { menuExpanded = true },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = AppIcons.Action.More.outlined,
                                                contentDescription = "文件夹操作",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        DropdownMenu(
                                            expanded = menuExpanded,
                                            onDismissRequest = { menuExpanded = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("重命名", fontSize = 13.sp) },
                                                leadingIcon = {
                                                    Icon(AppIcons.Action.Rename.outlined, contentDescription = null, modifier = Modifier.size(16.dp))
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onRenameFolder(folder)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("解散文件夹", color = BrandRose, fontSize = 13.sp) },
                                                leadingIcon = {
                                                    Icon(AppIcons.Action.Delete.outlined, contentDescription = null, tint = BrandRose, modifier = Modifier.size(16.dp))
                                                },
                                                onClick = {
                                                    menuExpanded = false
                                                    onDeleteFolder(folder)
                                                }
                                            )
                                        }
                                    }
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    FolderPickerRow(
                        icon = AppIcons.Nav.Files.outlined,
                        title = "极客目录树视图",
                        count = uiState.totalCount,
                        selected = uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE,
                        accentColor = MaterialTheme.colorScheme.primary,
                        defaultBg = itemBg,
                        onClick = onSwitchToTree
                    )
                }
            }
        }
    }
}

@Composable
private fun FolderPickerRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    count: Int,
    selected: Boolean,
    accentColor: Color,
    defaultBg: Color,
    onClick: () -> Unit,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val primary = MaterialTheme.colorScheme.primary
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) primary.copy(alpha = 0.12f) else defaultBg,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .bouncyClickable(
                scaleDown = 0.98f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (selected) primary else accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    fontSize = 14.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) primary else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$count",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (selected) {
                    Icon(
                        imageVector = AppIcons.Action.Check,
                        contentDescription = "已选中",
                        tint = primary,
                        modifier = Modifier.size(17.dp)
                    )
                }
                if (trailingContent != null) {
                    Spacer(modifier = Modifier.width(4.dp))
                    trailingContent()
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
