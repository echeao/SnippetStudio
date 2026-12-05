package com.aistudio.snippetstudio.ui.screens.gitsync

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.documentfile.provider.DocumentFile
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import com.aistudio.snippetstudio.data.model.GitConfig
import com.aistudio.snippetstudio.data.model.GitTargetType
import com.aistudio.snippetstudio.data.model.SyncHistoryEntity
import com.aistudio.snippetstudio.ui.components.AppSegmentedControl
import com.aistudio.snippetstudio.ui.components.DangerGroupCard
import com.aistudio.snippetstudio.ui.components.SettingChipBadge
import com.aistudio.snippetstudio.ui.components.SettingDivider
import com.aistudio.snippetstudio.ui.components.SettingGroupCard
import com.aistudio.snippetstudio.ui.components.SettingRowItem
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import com.aistudio.snippetstudio.ui.components.SettingSectionHeader
import com.aistudio.snippetstudio.ui.components.sync.GitSyncPrimaryActionButton
import com.aistudio.snippetstudio.ui.components.sync.GitSyncStickyTopBar
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropSource
import com.aistudio.snippetstudio.ui.theme.rememberHyperOsBackdropState
import com.aistudio.snippetstudio.ui.components.SettingSwitchRow
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.CardShapeIsland
import com.aistudio.snippetstudio.ui.theme.CardShapeLarge
import com.aistudio.snippetstudio.ui.theme.CardShapeMedium
import com.aistudio.snippetstudio.ui.theme.CardShapePill
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.theme.PureOledBlack
import com.aistudio.snippetstudio.ui.theme.hyperNoteCardSurface
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.data.remote.RemoteCheckStatus
import com.aistudio.snippetstudio.data.remote.RemoteCommitSummary
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import com.aistudio.snippetstudio.ui.viewmodel.SnippetUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import com.aistudio.snippetstudio.ui.screens.SyncInspectTab

/**
 * 待推送变更的二级状态过滤标签 (PendingFilterCategory)
 */
private enum class PendingFilterCategory(val label: String) {
    ALL("全部"),
    LOCAL_ONLY("新增"),
    MODIFIED("修改"),
    DELETED("删除"),
    ERROR("失败")
}

/**
 * 格式化代码片段最近修改时间相对文本
 */
private fun formatInspectSnippetTime(epochMillis: Long): String {
    if (epochMillis <= 0) return "刚刚"
    val diff = System.currentTimeMillis() - epochMillis
    return when {
        diff < 60_000L -> "刚刚"
        diff < 3600_000L -> "${diff / 60_000L} 分钟前"
        diff < 86400_000L -> "${diff / 3600_000L} 小时前"
        else -> {
            val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
            sdf.format(Date(epochMillis))
        }
    }
}

/**
 * 格式化代码字节大小
 */
private fun formatInspectSnippetByteSize(bytes: Int): String {
    return if (bytes < 1024) {
        "$bytes B"
    } else {
        String.format(Locale.getDefault(), "%.1f KB", bytes / 1024f)
    }
}

/**
 * 同步与版本资产明细下钻抽屉 (SyncInspectModalBottomSheet)
 *
 * 【架构设计与 Xiaomi 17 调校要点】：
 * 1. 采用 Material 3 标准 ModalBottomSheet 架构，支持全手势下拉关闭与跳过半展开模式；
 * 2. 内部集成 AppSegmentedControl 实现“待推送变更”与“已同步远端”双模态无缝切换；
 * 3. 针对待推送列表，支持多维状态细分过滤器（全部 / 本地新增 / 本地修改 / 待删除 / 同步异常）；
 * 4. 列表滚动采用原生 LazyColumn 深度优化，item 绑定稳定 key，严禁多余重绘，确保 120Hz 顺滑滚动；
 * 5. 点击任意代码片段条目，通过触感震动反馈并触发 onSnippetClick 直接调起代码查看器；
 * 6. 暗夜模式下适配 PureOledBlack 与高对比度边框，防误触自适应内边距与 NavigationBars 避让。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SyncInspectModalBottomSheet(
    initialTab: SyncInspectTab,
    snippets: List<SnippetEntity>,
    pendingDeletions: Set<String> = emptySet(),
    isDarkTheme: Boolean,
    onDismissRequest: () -> Unit,
    onSnippetClick: (SnippetEntity) -> Unit,
    onSyncAll: () -> Unit,
    isSyncing: Boolean,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    val coroutineScope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // 锁定符合人体工学的沉浸式黄金视口高度，彻底杜绝 Tab 切换时抽屉外壳抖动与高度突变
    val configuration = LocalConfiguration.current
    val sheetContentHeight = remember(configuration.screenHeightDp) {
        (configuration.screenHeightDp * 0.72f).dp.coerceIn(480.dp, 680.dp)
    }

    // 建立双页手势横向滑动控制器，与顶部分段器实现毫秒级双向无缝联动
    val pagerState = rememberPagerState(
        initialPage = if (initialTab == SyncInspectTab.PENDING) 0 else 1,
        pageCount = { 2 }
    )

    var pendingFilter by remember { mutableStateOf(PendingFilterCategory.ALL) }

    // 内存衍生过滤与统计，避免重组中重复线性查找
    val pendingSnippets = remember(snippets) {
        snippets.filter { it.gitSyncStatus == "MODIFIED" || it.gitSyncStatus == "LOCAL_ONLY" || it.gitSyncStatus == "ERROR" }
    }
    val syncedSnippets = remember(snippets) {
        snippets.filter { it.gitSyncStatus == "SYNCED" }
    }
    val pendingDeletionsList = remember(pendingDeletions) { pendingDeletions.toList() }
    val totalPendingCount = pendingSnippets.size + pendingDeletionsList.size

    val localOnlyCount = remember(pendingSnippets) { pendingSnippets.count { it.gitSyncStatus == "LOCAL_ONLY" } }
    val modifiedCount = remember(pendingSnippets) { pendingSnippets.count { it.gitSyncStatus == "MODIFIED" } }
    val errorCount = remember(pendingSnippets) { pendingSnippets.count { it.gitSyncStatus == "ERROR" } }

    val displayedPendingSnippets = remember(pendingFilter, pendingSnippets) {
        when (pendingFilter) {
            PendingFilterCategory.LOCAL_ONLY -> pendingSnippets.filter { it.gitSyncStatus == "LOCAL_ONLY" }
            PendingFilterCategory.MODIFIED -> pendingSnippets.filter { it.gitSyncStatus == "MODIFIED" }
            PendingFilterCategory.ERROR -> pendingSnippets.filter { it.gitSyncStatus == "ERROR" }
            PendingFilterCategory.DELETED -> emptyList()
            PendingFilterCategory.ALL -> pendingSnippets
        }
    }

    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val islandBg = if (isDarkTheme) HyperNoteSurfaceDark else HyperNoteSurfaceLight

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        dragHandle = null,
        scrimColor = if (isDarkTheme) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.30f),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = navBarBottom + 12.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                shape = CardShapeIsland,
                color = islandBg,
                shadowElevation = if (isDarkTheme) 0.dp else 10.dp,
                border = if (isDarkTheme) BorderStroke(0.6.dp, HyperNoteBorderDark) else null,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(sheetContentHeight)
                        .padding(horizontal = 18.dp)
                ) {
                    // 统一 36dp × 4dp 居中顶把手
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(top = 10.dp, bottom = 6.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f))
                    )
            // 1. 顶部标题与关闭按钮 (高度固定)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "代码同步资产清单",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (pagerState.currentPage == 0) {
                            "共 $totalPendingCount 项本地待推送或需处理变更"
                        } else {
                            "共 ${syncedSnippets.size} 项已与云端版本完全对齐"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = {
                        haptics.tick()
                        onDismissRequest()
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. 双 Tab 切换器 (与 HorizontalPager 双向平滑联动)
            val tabItems = listOf(
                SyncInspectTab.PENDING to "待推送变更 ($totalPendingCount)",
                SyncInspectTab.SYNCED to "已同步远端 (${syncedSnippets.size})"
            )
            AppSegmentedControl(
                items = tabItems,
                selectedIndex = pagerState.currentPage,
                onItemSelected = { idx ->
                    haptics.tick()
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(idx)
                    }
                },
                itemLabel = { it.second },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(6.dp))

            // 3. 页面横向手势分页器：左右滑动平滑切页，视口绝对静止
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                if (page == 0) {
                    // Page 0: 待推送变更页面 (含二级分类微晶胶囊与列表/居中空状态)
                    Column(modifier = Modifier.fillMaxSize()) {
                        if (totalPendingCount > 0) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PendingFilterChip(
                                    label = "全部 ($totalPendingCount)",
                                    selected = pendingFilter == PendingFilterCategory.ALL,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = {
                                        haptics.tick()
                                        pendingFilter = PendingFilterCategory.ALL
                                    }
                                )
                                if (localOnlyCount > 0) {
                                    PendingFilterChip(
                                        label = "新增 ($localOnlyCount)",
                                        selected = pendingFilter == PendingFilterCategory.LOCAL_ONLY,
                                        accentColor = BrandEmerald,
                                        onClick = {
                                            haptics.tick()
                                            pendingFilter = PendingFilterCategory.LOCAL_ONLY
                                        }
                                    )
                                }
                                if (modifiedCount > 0) {
                                    PendingFilterChip(
                                        label = "修改 ($modifiedCount)",
                                        selected = pendingFilter == PendingFilterCategory.MODIFIED,
                                        accentColor = BrandAmber,
                                        onClick = {
                                            haptics.tick()
                                            pendingFilter = PendingFilterCategory.MODIFIED
                                        }
                                    )
                                }
                                if (pendingDeletionsList.isNotEmpty()) {
                                    PendingFilterChip(
                                        label = "删除 (${pendingDeletionsList.size})",
                                        selected = pendingFilter == PendingFilterCategory.DELETED,
                                        accentColor = BrandRose,
                                        onClick = {
                                            haptics.tick()
                                            pendingFilter = PendingFilterCategory.DELETED
                                        }
                                    )
                                }
                                if (errorCount > 0) {
                                    PendingFilterChip(
                                        label = "异常 ($errorCount)",
                                        selected = pendingFilter == PendingFilterCategory.ERROR,
                                        accentColor = BrandRose,
                                        onClick = {
                                            haptics.tick()
                                            pendingFilter = PendingFilterCategory.ERROR
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        } else {
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        val showDeletions = (pendingFilter == PendingFilterCategory.ALL || pendingFilter == PendingFilterCategory.DELETED) && pendingDeletionsList.isNotEmpty()
                        val showSnippets = pendingFilter != PendingFilterCategory.DELETED && displayedPendingSnippets.isNotEmpty()
                        val isPendingEmpty = !showDeletions && !showSnippets

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            if (isPendingEmpty) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = BrandEmerald.copy(alpha = 0.12f),
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = AppIcons.Cloud.Done.outlined,
                                                contentDescription = null,
                                                tint = BrandEmerald,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "版本全部对齐",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "本地暂无待推送的代码修改、删除或新增草稿",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    if (pendingFilter != PendingFilterCategory.DELETED) {
                                        items(
                                            displayedPendingSnippets,
                                            key = { it.id },
                                            contentType = { "sync_snippet_item" }
                                        ) { snippet ->
                                            SyncSnippetInspectItem(
                                                snippet = snippet,
                                                isDarkTheme = isDarkTheme,
                                                onClick = {
                                                    onSnippetClick(snippet)
                                                }
                                            )
                                        }
                                    }
                                    if (showDeletions) {
                                        items(
                                            pendingDeletionsList,
                                            key = { "del_$it" },
                                            contentType = { "sync_deleted_item" }
                                        ) { tombstoneKey ->
                                            SyncDeletedInspectItem(
                                                tombstoneKey = tombstoneKey,
                                                isDarkTheme = isDarkTheme
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Page 1: 已同步远端资产页面 (全高度流畅列表/居中空状态)
                    Column(modifier = Modifier.fillMaxSize()) {
                        Spacer(modifier = Modifier.height(6.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            if (syncedSnippets.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(vertical = 24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = BrandBlue.copy(alpha = 0.12f),
                                        modifier = Modifier.size(56.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = AppIcons.Cloud.Upload.outlined,
                                                contentDescription = null,
                                                tint = BrandBlue,
                                                modifier = Modifier.size(28.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "暂无已同步代码",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "当前尚无与 GitHub 远端完成同步对齐的代码片段",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    items(
                                        syncedSnippets,
                                        key = { it.id },
                                        contentType = { "sync_snippet_item" }
                                    ) { snippet ->
                                        SyncSnippetInspectItem(
                                            snippet = snippet,
                                            isDarkTheme = isDarkTheme,
                                            onClick = {
                                                onSnippetClick(snippet)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4. 底部快捷操作条 (最小高度 48.dp，兼容系统大字号缩放)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
            ) {
                if (pagerState.currentPage == 0 && totalPendingCount > 0) {
                    Button(
                        onClick = {
                            haptics.confirm()
                            onSyncAll()
                        },
                        enabled = !isSyncing,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        if (isSyncing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在同步中...", fontWeight = FontWeight.SemiBold)
                        } else {
                            Icon(
                                imageVector = AppIcons.Cloud.CloudSync.outlined,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("立即同步待推送变更 ($totalPendingCount)", fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            onDismissRequest()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text("完成并关闭", fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

/**
 * 同步明细条目卡片 (SyncSnippetInspectItem)
 */
@Composable
private fun SyncSnippetInspectItem(
    snippet: SnippetEntity,
    isDarkTheme: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val statusText = when (snippet.gitSyncStatus) {
        "LOCAL_ONLY" -> "本地新增"
        "MODIFIED" -> "内容修改"
        "ERROR" -> "同步失败"
        "SYNCED" -> "版本对齐"
        else -> snippet.gitSyncStatus
    }
    val statusTint = when (snippet.gitSyncStatus) {
        "LOCAL_ONLY" -> BrandEmerald
        "MODIFIED" -> BrandAmber
        "ERROR" -> BrandRose
        "SYNCED" -> BrandBlue
        else -> MaterialTheme.colorScheme.outline
    }

    val itemBg = if (isDarkTheme) HyperNoteSubtleBgDark else HyperNoteSubtleBgLight
    val itemBorder = if (isDarkTheme) HyperNoteBorderDark else HyperNoteBorderLight

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = itemBg,
        border = BorderStroke(0.6.dp, itemBorder),
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // 第一行：标题 + 语言 + 状态 Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingChipBadge(
                        text = snippet.category.ifBlank { "Text" },
                        tint = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = snippet.title.ifBlank { "无标题片段" },
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                SettingChipBadge(
                    text = statusText,
                    tint = statusTint,
                    containerColor = statusTint.copy(alpha = 0.12f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 第二行：Git 相对文件路径
            Text(
                text = snippet.safeGitFilePath,
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(4.dp))

            // 第三行：代码行数 · 体积 · 更新时间 + 查看箭头
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${snippet.lineCount} 行 · ${formatInspectSnippetByteSize(snippet.byteCount)} · ${
                        formatInspectSnippetTime(
                            snippet.updatedAt
                        )
                    }",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    fontFamily = FontFamily.Monospace
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "查看代码",
                        fontSize = 10.5.sp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = AppIcons.Action.Forward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                        modifier = Modifier.size(10.dp)
                    )
                }
            }
        }
    }
}

/**
 * 待清理删除墓碑条目卡片 (SyncDeletedInspectItem)
 * 专为呈现已在本地删除、等待推送到云端清理的远端墓碑设计
 *
 * @param tombstoneKey 墓碑唯一标识，格式如 "repo:snippets/my_file.ts" 或 "gist:GIST_ID"
 * @param isDarkTheme 是否深色外观模式
 */
@Composable
private fun SyncDeletedInspectItem(
    tombstoneKey: String,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val displayPath = when {
        tombstoneKey.startsWith("repo:") -> tombstoneKey.removePrefix("repo:")
        tombstoneKey.startsWith("gist:") -> "Gist: " + tombstoneKey.removePrefix("gist:")
        else -> tombstoneKey
    }
    val itemBg = if (isDarkTheme) Color(0xFF1B1316) else Color(0xFFFFF1F2)
    val itemBorder = if (isDarkTheme) BrandRose.copy(alpha = 0.22f) else Color(0xFFFECDD3)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = itemBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, itemBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // 第一行：已删除胶囊 + 文件名 + 待远端清剿 Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingChipBadge(
                        text = "已删除",
                        tint = BrandRose,
                        containerColor = BrandRose.copy(alpha = 0.15f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = displayPath,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                SettingChipBadge(
                    text = "待远端清剿",
                    tint = BrandRose,
                    containerColor = BrandRose.copy(alpha = 0.12f)
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 第二行：详细提示说明
            Text(
                text = "本地已物理移除 · 同步时将通过云端协议彻底清理远端资产",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
            )
        }
    }
}

/**
 * 待推送分类筛选微晶胶囊
 */
@Composable
private fun PendingFilterChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accentColor.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = androidx.compose.foundation.BorderStroke(
            0.8.dp,
            if (selected) accentColor.copy(alpha = 0.45f) else Color.Transparent
        ),
        modifier = modifier.bouncyClickable(
            hapticStyle = HapticStyle.TICK,
            onClick = onClick
        )
    ) {
        Text(
            text = label,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}
