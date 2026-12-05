package com.aistudio.snippetstudio.ui.components

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.FolderLayoutMode
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropGlass
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.HyperOsSpringSpecs
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import com.aistudio.snippetstudio.ui.viewmodel.SnippetUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private data class DrawerFolderNode(
    val fullPath: String,
    val displayName: String,
    val depth: Int,
    val snippetCount: Int,
    val hasChildren: Boolean
)

/**
 * HyperOS 4 暖阳纸感左侧悬浮目录侧边栏 (Floating Side Folder Navigation Drawer)
 *
 * 设计要点：
 * 1. 同窗 GPU 硬件图层滑入滑出，通过 [externalDrawerProgress] 逐帧驱动底层主屏景深微缩与轻度右移（零根重组）；
 * 2. 支持向左拖拽跟手关闭、原生 PredictiveBackHandler 预测性返回跟手关闭、点击右侧暗幕关闭；
 * 3. 多级文件夹支持自动缩进与折叠展开，兼顾高密度目录浏览与单手触控热区；
 * 4. 右侧 28dp 连续大圆角贴合 Xiaomi 17 物理屏幕美学。
 */
@Composable
fun FolderNavigationDrawer(
    uiState: SnippetUiState,
    isDark: Boolean,
    externalDrawerProgress: MutableFloatState? = null,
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
    val haptics = rememberAppHaptics()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    val drawerProgress = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        drawerProgress.animateTo(
            targetValue = 1f,
            animationSpec = HyperOsSpringSpecs.WindowEnter
        ) {
            externalDrawerProgress?.floatValue = value.coerceIn(0f, 1f)
        }
        externalDrawerProgress?.floatValue = 1f
    }

    DisposableEffect(externalDrawerProgress) {
        onDispose {
            externalDrawerProgress?.floatValue = 0f
        }
    }

    val dismissWithAnimation: (afterClose: () -> Unit) -> Unit = remember(isDismissing, externalDrawerProgress) {
        { afterClose ->
            if (!isDismissing) {
                isDismissing = true
                coroutineScope.launch {
                    drawerProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = HyperOsSpringSpecs.WindowExit
                    ) {
                        externalDrawerProgress?.floatValue = value.coerceIn(0f, 1f)
                    }
                    externalDrawerProgress?.floatValue = 0f
                    afterClose()
                }
            }
        }
    }

    // 缓存最新外部回调与进度引用，避免 pointerInput 闭包陈旧
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val latestExternalProgress by rememberUpdatedState(externalDrawerProgress)

    // 原生预测性返回跟手关闭侧边栏
    PredictiveBackHandler(enabled = !isDismissing) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                val mapped = (1f - backEvent.progress.coerceIn(0f, 1f) * 0.72f).coerceIn(0.25f, 1f)
                drawerProgress.snapTo(mapped)
                latestExternalProgress?.floatValue = mapped
            }
            dismissWithAnimation(latestOnDismiss)
        } catch (_: CancellationException) {
            // 仅在未进入关闭退场流程时才执行回弹，防止与 dismissWithAnimation 发生动画竞态
            if (!isDismissing) {
                coroutineScope.launch {
                    drawerProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = HyperOsSpringSpecs.WindowEnter
                    ) {
                        latestExternalProgress?.floatValue = value.coerceIn(0f, 1f)
                    }
                    latestExternalProgress?.floatValue = 1f
                }
            }
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isTreeMode = uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE
    val isAllSelected = !isTreeMode && uiState.selectedFolder == null && uiState.selectedFilterTag == "all"
    val isFavSelected = !isTreeMode && uiState.selectedFolder == null && uiState.selectedFilterTag.equals("favorite", ignoreCase = true)
    val isUnfiledSelected = !isTreeMode && uiState.selectedFolder == ""

    val unfiledCount = remember(uiState.snippets) {
        uiState.snippets.count { it.normalizedFolderPath.isBlank() }
    }

    // 折叠状态表：默认全展开，仅记录被用户主动折叠的父级目录
    val collapsedFolders = remember { mutableStateMapOf<String, Boolean>() }

    // 构建多级缩进文件夹树
    val visibleFolderNodes = remember(uiState.allFolders, uiState.snippets, collapsedFolders.toMap()) {
        val rawPaths = linkedSetOf<String>()
        uiState.allFolders.forEach { raw ->
            val norm = raw.trim().replace('\\', '/').trim('/')
            if (norm.isNotBlank()) rawPaths.add(norm)
        }
        uiState.snippets.forEach { snippet ->
            val norm = snippet.normalizedFolderPath
            if (norm.isNotBlank()) rawPaths.add(norm)
        }
        // 补齐所有中间父级目录节点
        val allPaths = linkedSetOf<String>()
        rawPaths.forEach { path ->
            val parts = path.split('/').filter { it.isNotBlank() }
            var acc = ""
            parts.forEach { part ->
                acc = if (acc.isEmpty()) part else "$acc/$part"
                allPaths.add(acc)
            }
        }
        val sortedPaths = allPaths.sortedWith(String.CASE_INSENSITIVE_ORDER)
        val hasChildrenSet = sortedPaths.filter { parent ->
            sortedPaths.any { child -> child.startsWith("$parent/", ignoreCase = true) }
        }.toSet()

        val result = ArrayList<DrawerFolderNode>(sortedPaths.size)
        for (path in sortedPaths) {
            // 若任一祖先处于折叠态则跳过
            val segments = path.split('/')
            var hiddenByAncestor = false
            if (segments.size > 1) {
                var ancestor = ""
                for (i in 0 until segments.lastIndex) {
                    ancestor = if (ancestor.isEmpty()) segments[i] else "$ancestor/${segments[i]}"
                    if (collapsedFolders[ancestor] == true) {
                        hiddenByAncestor = true
                        break
                    }
                }
            }
            if (hiddenByAncestor) continue

            val count = uiState.snippets.count {
                it.normalizedFolderPath.equals(path, ignoreCase = true) ||
                    it.normalizedFolderPath.startsWith("$path/", ignoreCase = true)
            }
            result.add(
                DrawerFolderNode(
                    fullPath = path,
                    displayName = segments.last(),
                    depth = (segments.size - 1).coerceAtMost(4),
                    snippetCount = count,
                    hasChildren = path in hasChildrenSet
                )
            )
        }
        result
    }

    val drawerShape = remember { RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp) }
    val drawerBg = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val drawerBorder = if (isDark) HyperNoteBorderDark else HyperNoteBorderLight

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .testTag("folder_navigation_drawer")
    ) {
        val drawerWidthDp = (maxWidth * 0.80f).coerceIn(268.dp, 316.dp)
        val drawerWidthPx = with(density) { drawerWidthDp.toPx() }

        // 1. 联动背景暗幕：纯 GPU alpha 变换，点击右侧空白关闭
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = drawerProgress.value.coerceIn(0f, 1f) * if (isDark) 0.52f else 0.34f
                }
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        haptics.subtle()
                        dismissWithAnimation(onDismiss)
                    }
                )
        )

        // 2. 左侧悬浮真毛玻璃侧边栏主体（实时局部透底模糊 + 支持向左跟手拖拽关闭）
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .fillMaxHeight()
                .width(drawerWidthDp)
                .graphicsLayer {
                    val p = drawerProgress.value.coerceIn(0f, 1.05f)
                    translationX = -(1f - p) * drawerWidthPx
                }
                .hyperOsBackdropGlass(
                    shape = drawerShape,
                    isDark = isDark,
                    blurRadius = 26.dp,
                    tintAlphaLight = 0.78f,
                    tintAlphaDark = 0.76f,
                    shadowElevation = if (isDark) 12.dp else 16.dp
                )
                .pointerInput(drawerWidthPx) {
                    var dragProgress = 1f
                    detectHorizontalDragGestures(
                        onDragStart = {
                            dragProgress = drawerProgress.value
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            if (isDismissing) return@detectHorizontalDragGestures
                            change.consume()
                            val next = (dragProgress + dragAmount / drawerWidthPx).coerceIn(0f, 1f)
                            dragProgress = next
                            latestExternalProgress?.floatValue = next
                            coroutineScope.launch {
                                drawerProgress.snapTo(next)
                            }
                        },
                        onDragEnd = {
                            if (isDismissing) return@detectHorizontalDragGestures
                            if (dragProgress < 0.74f) {
                                haptics.subtle()
                                dismissWithAnimation(latestOnDismiss)
                            } else {
                                coroutineScope.launch {
                                    drawerProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = HyperOsSpringSpecs.WindowEnter
                                    ) {
                                        latestExternalProgress?.floatValue = value.coerceIn(0f, 1f)
                                    }
                                    latestExternalProgress?.floatValue = 1f
                                }
                            }
                        },
                        onDragCancel = {
                            if (!isDismissing) {
                                coroutineScope.launch {
                                    drawerProgress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = HyperOsSpringSpecs.WindowEnter
                                    ) {
                                        latestExternalProgress?.floatValue = value.coerceIn(0f, 1f)
                                    }
                                    latestExternalProgress?.floatValue = 1f
                                }
                            }
                        }
                    )
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {} // 阻止触摸穿透到右侧暗幕
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusBarTop + 14.dp, bottom = maxOf(navBarBottom, 16.dp))
            ) {
                // 顶栏：笔记目录标题 + 资产总数 + 关闭图标
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "笔记目录",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            letterSpacing = (-0.4).sp
                        )
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.11f)
                        ) {
                            Text(
                                text = "${uiState.totalCount}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptics.subtle()
                            dismissWithAnimation(onDismiss)
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .bouncyPress(scaleDown = 0.88f)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Close,
                            contentDescription = "关闭侧边栏",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 中部可滚动目录列表
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    item(key = "section_quick_views") {
                        DrawerSectionLabel("快捷视图")
                    }

                    item(key = "quick_all") {
                        DrawerNavRow(
                            icon = AppIcons.Action.ViewAgenda.outlined,
                            title = "全部笔记",
                            count = uiState.totalCount,
                            isSelected = isAllSelected,
                            isDark = isDark,
                            testTag = "drawer_item_all",
                            onClick = {
                                dismissWithAnimation(onSelectAll)
                            }
                        )
                    }

                    item(key = "quick_starred") {
                        DrawerNavRow(
                            icon = if (isFavSelected) AppIcons.Action.Star.filled else AppIcons.Action.Star.outlined,
                            iconTintOverride = if (isFavSelected) null else BrandAmber,
                            title = "星标收藏",
                            count = uiState.starredCount,
                            isSelected = isFavSelected,
                            isDark = isDark,
                            testTag = "drawer_item_favorites",
                            onClick = {
                                dismissWithAnimation(onSelectFavorites)
                            }
                        )
                    }

                    item(key = "quick_unfiled") {
                        DrawerNavRow(
                            icon = AppIcons.Nav.Files.outlined,
                            title = "未归档",
                            count = unfiledCount,
                            isSelected = isUnfiledSelected,
                            isDark = isDark,
                            testTag = "drawer_item_unfiled",
                            onClick = {
                                dismissWithAnimation(onSelectUnfiled)
                            }
                        )
                    }

                    item(key = "quick_tree") {
                        DrawerNavRow(
                            icon = AppIcons.Action.TableRows.outlined,
                            title = "极客目录树",
                            count = null,
                            isSelected = isTreeMode,
                            isDark = isDark,
                            testTag = "drawer_item_tree",
                            onClick = {
                                dismissWithAnimation(onSwitchToTree)
                            }
                        )
                    }

                    item(key = "divider_folders") {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                        )
                    }

                    item(key = "section_folders") {
                        DrawerSectionLabel("文件夹 (${visibleFolderNodes.size})")
                    }

                    if (visibleFolderNodes.isEmpty()) {
                        item(key = "empty_folders") {
                            Text(
                                text = "暂无文件夹，点下方按钮新建目录",
                                fontSize = 12.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    } else {
                        items(
                            items = visibleFolderNodes,
                            key = { "drawer_folder_${it.fullPath}" },
                            contentType = { "drawer_folder_row" }
                        ) { node ->
                            val isSelected = !isTreeMode && uiState.selectedFolder.equals(node.fullPath, ignoreCase = true)
                            val isCollapsed = collapsedFolders[node.fullPath] == true
                            DrawerFolderTreeRow(
                                node = node,
                                isSelected = isSelected,
                                isCollapsed = isCollapsed,
                                isDark = isDark,
                                onToggleExpand = {
                                    haptics.selectionTick()
                                    collapsedFolders[node.fullPath] = !isCollapsed
                                },
                                onSelect = {
                                    dismissWithAnimation { onSelectFolder(node.fullPath) }
                                },
                                onRename = {
                                    dismissWithAnimation { onRenameFolder(node.fullPath) }
                                },
                                onDelete = {
                                    dismissWithAnimation { onDeleteFolder(node.fullPath) }
                                }
                            )
                        }
                    }
                }

                // 底部固定动作区：新建文件夹
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.11f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp)
                        .heightIn(min = 46.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .bouncyClickable(
                            scaleDown = 0.96f,
                            hapticStyle = HapticStyle.CONFIRM,
                            onClick = {
                                dismissWithAnimation(onCreateFolder)
                            }
                        )
                        .testTag("drawer_btn_create_folder")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.CreateFolder.outlined,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "新建文件夹",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(text: String) {
    Text(
        text = text,
        fontSize = 11.5.sp,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
        letterSpacing = 0.3.sp,
        modifier = Modifier.padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
    )
}

@Composable
private fun DrawerNavRow(
    icon: ImageVector,
    title: String,
    count: Int?,
    isSelected: Boolean,
    isDark: Boolean,
    testTag: String,
    iconTintOverride: Color? = null,
    onClick: () -> Unit
) {
    val activeBg = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f)
    } else {
        Color.Transparent
    }
    val contentColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(activeBg)
            .bouncyClickable(
                scaleDown = 0.97f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 9.dp)
            .testTag(testTag)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTintOverride ?: if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            fontSize = 14.5.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (count != null) {
            Text(
                text = "$count",
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
    }
}

@Composable
private fun DrawerFolderTreeRow(
    node: DrawerFolderNode,
    isSelected: Boolean,
    isCollapsed: Boolean,
    isDark: Boolean,
    onToggleExpand: () -> Unit,
    onSelect: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var isMenuOpen by remember { mutableStateOf(false) }
    val chevronRotationState = animateFloatAsState(
        targetValue = if (isCollapsed) -90f else 0f,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 500f),
        label = "drawer_chevron_rotation"
    )
    val activeBg = if (isSelected) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.20f else 0.12f)
    } else {
        Color.Transparent
    }
    val startIndent = (10 + node.depth * 14).dp

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(activeBg)
            .bouncyClickable(
                scaleDown = 0.97f,
                hapticStyle = HapticStyle.TICK,
                onClick = onSelect
            )
            .padding(start = startIndent, end = 4.dp, top = 6.dp, bottom = 6.dp)
            .testTag("drawer_folder_item_${node.fullPath}")
    ) {
        if (node.hasChildren) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onToggleExpand)
            ) {
                Icon(
                    imageVector = AppIcons.Action.ArrowDown,
                    contentDescription = if (isCollapsed) "展开子目录" else "折叠子目录",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier
                        .size(15.dp)
                        .graphicsLayer {
                            rotationZ = chevronRotationState.value
                        }
                )
            }
        } else {
            Spacer(modifier = Modifier.width(6.dp))
        }

        Icon(
            imageVector = if (isSelected) AppIcons.Nav.Files.filled else AppIcons.Nav.Files.outlined,
            contentDescription = null,
            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            modifier = Modifier.size(18.dp)
        )

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = node.displayName,
            fontSize = 14.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )

        Text(
            text = "${node.snippetCount}",
            fontSize = 12.sp,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f),
            style = TextStyle(fontFeatureSettings = "tnum"),
            modifier = Modifier.padding(end = 2.dp)
        )

        Box {
            IconButton(
                onClick = { isMenuOpen = true },
                modifier = Modifier.size(30.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Action.More.outlined,
                    contentDescription = "文件夹操作",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.size(16.dp)
                )
            }

            DropdownMenu(
                expanded = isMenuOpen,
                onDismissRequest = { isMenuOpen = false }
            ) {
                DropdownMenuItem(
                    text = { Text("重命名文件夹", fontSize = 13.5.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.Action.Rename.outlined,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    onClick = {
                        isMenuOpen = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("解散 / 删除", fontSize = 13.5.sp, color = BrandRose) },
                    leadingIcon = {
                        Icon(
                            imageVector = AppIcons.Action.Delete.outlined,
                            contentDescription = null,
                            tint = BrandRose,
                            modifier = Modifier.size(17.dp)
                        )
                    },
                    onClick = {
                        isMenuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}
