package com.aistudio.snippetstudio.ui.screens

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
import com.aistudio.snippetstudio.ui.screens.gitsync.CloudHeroMetricPill
import com.aistudio.snippetstudio.ui.screens.gitsync.RemoteCommitSensorCard
import com.aistudio.snippetstudio.ui.screens.gitsync.SyncInspectModalBottomSheet
import com.aistudio.snippetstudio.ui.screens.gitsync.SyncTimelineRow

/**
 * 同步与代码仓库中心视图模式 (RepoCenterMode)
 *
 * 模式定义：
 * - CLOUD_GIT: 依托 GitHub REST API（Gists / Repositories），将本地代码资产持久化漫游至云端；
 * - LOCAL_VAULT: 依托 Android SAF 框架授权物理目录，实现明文源码直接落盘至手机外部磁盘。
 */
enum class RepoCenterMode {
    /**
     * GitHub 云端双向同步模式：支持 Gist 独立片段与结构化仓库全量同步
     */
    CLOUD_GIT,

    /**
     * 手机本地代码仓库总线模式：支持任意持久授权物理目录的冷热扫描与物理落盘导出
     */
    LOCAL_VAULT
}

/**
 * 同步与代码仓库中心 (GitSyncTab - Sync & Repositories Center)
 *
 * 【架构设计与现代 Android 教学定位】
 * 本组件承载了 SnippetStudio 的多端资产漫游与物理磁盘持久化核心链路，采用了现代 Jetpack Compose
 * 状态机驱动的双轨架构设计 (Dual-Track Architecture)：
 *
 * 1. **双轨架构设计 (RepoCenterMode)**：
 *    - **GitHub 云端漫游 (CLOUD_GIT)**：
 *      - 未连接态：安全沙箱凭据引导录入（Personal Access Token），支持多权限检测与安全脱敏；
 *      - 已连接态：可视化仓库拓扑监控卡片、推送拉取双向流水线控制器与审计操作历史流；
 *    - **手机本地代码仓库 (LOCAL_VAULT)**：
 *      - 严格依托 Android 存储访问框架 (SAF / Storage Access Framework)；
 *      - 无需申请侵入性危险存储权限，通过 `ActivityResultContracts.OpenDocumentTree` 授权挂载物理目录；
 *      - 提供磁盘双向同步、文件冷热变更扫描及一键全量导出落盘机制。
 *
 * 2. **安全凭据红线与内存保护**：
 *    - Token 输入框默认开启 `PasswordVisualTransformation` 视觉脱敏；
 *    - 所有网络通信均在 ViewModel 与 Repository 托管的后台 IO 协程中执行，严格遵循 Android 主线程零阻塞铁律。
 *
 * 3. **Xiaomi 17 屏幕工效学与 LTPO 120Hz 性能调校**：
 *    - 针对小米17 紧凑机身，配置项卡片统一遵循 `SettingGroupCard` 视觉容器规范；
 *    - 状态切换与按钮交互深度集成 [rememberAppHaptics] 拟真微震系统（`HapticStyle.CONFIRM` / `HapticStyle.HEAVY`）；
 *    - 底部自动适配 `WindowInsets.navigationBars`，确保全面屏手势与浮动 Dock 栏完美避让。
 *
 * @param uiState 全局 UI 状态聚合实体，包含 Git 配置、同步历史、本地 SAF 挂载状态
 * @param onTestAuth 测试 GitHub Token 有效性与账户身份回调
 * @param onUpdateConfig 更新云端 Git 仓库配置（如目标分支、同步模式）
 * @param onSyncAll 触发一键全量云端双向同步流水线
 * @param modifier 外部布局修饰符
 * @param isDarkTheme 当前是否处于深色模式（null 时自动跟随系统或主题上下文）
 * @param onDisconnect 断开当前 GitHub 账户连接并安全清除本地凭证
 * @param onVerifyRepo 校验远端指定代码仓库与分支是否存在
 * @param onCreateRepo 在 GitHub 自动化远端初始化创建空白仓库
 * @param onClearSyncHistory 清空本地持久化的同步历史审计日志
 * @param onLocalFolderSelected 用户通过 SAF 授权树选择物理目录后的 Uri 回传回调
 * @param onToggleLocalFolderEnabled 开启/关闭本地物理仓库自动联动开关
 * @param onScanLocalFolder 触发扫描本地物理目录并反向导入新变更代码
 * @param onUnlinkLocalFolder 解除当前挂载的本地 SAF 物理目录授权
 * @param onExportAllToLocalFolder 触发将内存中的所有代码全量快照落盘导出至挂载目录
 * @param onToast 界面轻量级状态提示（吐司）派发
 * @param listState 外部托管的懒加载列表滚动状态，保证切换导航时不丢失浏览位置
 */
@Composable
fun GitSyncTab(
    uiState: SnippetUiState,
    onTestAuth: (String) -> Unit,
    onUpdateConfig: (GitConfig) -> Unit,
    onSyncAll: () -> Unit,
    modifier: Modifier = Modifier,
    isDarkTheme: Boolean? = null,
    onDisconnect: () -> Unit = {},
    onVerifyRepo: ((repoName: String, branch: String, onSuccess: (GitConfig) -> Unit, onError: (Throwable) -> Unit) -> Unit)? = null,
    onCreateRepo: ((repoName: String, branch: String, onDone: (Boolean, String) -> Unit) -> Unit)? = null,
    onClearSyncHistory: () -> Unit = {},
    onLocalFolderSelected: (Uri, String) -> Unit = { _, _ -> },
    onToggleLocalFolderEnabled: () -> Unit = {},
    onScanLocalFolder: () -> Unit = {},
    onUnlinkLocalFolder: () -> Unit = {},
    onExportAllToLocalFolder: () -> Unit = {},
    onToast: (String) -> Unit = {},
    onSnippetClick: (SnippetEntity) -> Unit = {},
    onCheckRemoteUpdates: (() -> Unit)? = null,
    onPullRemoteUpdates: (() -> Unit)? = null,
    onNavigateBack: (() -> Unit)? = null,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    // =======================================================================
    // 状态机层：管理双轨模式、Token 凭据明密文、远端仓库校验与系统弹窗
    // =======================================================================
    // 视图模式使用 rememberSaveable，确保屏幕旋转或配置变更时不丢失当前所在子 Tab
    var selectedMode by rememberSaveable { mutableStateOf(RepoCenterMode.CLOUD_GIT) }
    // 同步审计日志流展开/折叠状态，默认截断仅展示前 3 条避免过长滑动
    var isSyncHistoryExpanded by remember { mutableStateOf(false) }
    // 缓冲用户当前编辑的 Personal Access Token，避免每次敲字直接触发全量状态更新
    var tokenInput by remember(uiState.gitConfig.token) { mutableStateOf(uiState.gitConfig.token) }
    // 密码输入框可见性切换标志
    var isTokenVisible by remember { mutableStateOf(false) }
    var showTokenHelpDialog by remember { mutableStateOf(false) }
    var showDisconnectDialog by remember { mutableStateOf(false) }
    var showUnlinkDialog by remember { mutableStateOf(false) }

    // Git 资产与同步明细钻取抽屉状态：null 为关闭，PENDING 为待推送变更，SYNCED 为已同步远端
    var inspectTab by remember { mutableStateOf<SyncInspectTab?>(null) }

    val hasLocalFolder = !uiState.localFolderUri.isNullOrBlank()

    // 统计内存内部与本地物理磁盘片段数量分布 (通过 remember 缓存，避免每次 recomposition 遍历列表)
    val internalCount = remember(uiState.snippets) {
        uiState.snippets.count { it.storageSource != "LOCAL_DISK" || it.localFileUri.isNullOrBlank() }
    }
    val diskCount = uiState.snippets.size - internalCount

    // =======================================================================
    // SAF 存储访问框架：获取用户授予的特定物理目录永久持久化访问权限
    // 使用 OpenDocumentTree() 无需读写外置全盘权限，严格契合 Google Play 与国内应用市场合规红线
    // =======================================================================
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val docFile = DocumentFile.fromTreeUri(context, uri)
            val displayName = docFile?.name ?: "本地文件夹"
            onLocalFolderSelected(uri, displayName)
        }
    }

    // 仓库模式输入状态缓存
    var repoNameInput by remember(uiState.gitConfig.repoName) { mutableStateOf(uiState.gitConfig.repoName) }
    var branchInput by remember(uiState.gitConfig.branch) { mutableStateOf(uiState.gitConfig.branch) }

    // 仓库是否处于手动编辑态：若已校验通过则默认锁定，否则默认展开编辑
    var isEditingRepo by remember(uiState.gitConfig.isRepoVerified) {
        mutableStateOf(!uiState.gitConfig.isRepoVerified)
    }
    var isVerifyingRepo by remember { mutableStateOf(false) }
    var showCreateRepoDialog by remember { mutableStateOf(false) }
    var createRepoTargetName by remember { mutableStateOf("") }

    // 上次同步时间格式化展示
    val formattedLastSync = remember(uiState.gitConfig.lastSyncTime) {
        if (uiState.gitConfig.lastSyncTime > 0) {
            val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
            sdf.format(Date(uiState.gitConfig.lastSyncTime))
        } else {
            "尚未同步"
        }
    }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val isDark = isDarkTheme ?: (MaterialTheme.colorScheme.surface.luminance() < 0.5f)
    val fieldBgColor = if (isDark) HyperNoteSearchBgDark else HyperNoteSearchBgLight
    val dialogContainerColor = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight

    // =======================================================================
    // 弹窗 1：GitHub 个人访问令牌 (PAT) 获取操作向导弹窗
    // =======================================================================
    if (showTokenHelpDialog) {
        AlertDialog(
            onDismissRequest = { showTokenHelpDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = dialogContainerColor,
            title = { Text("如何获取 GitHub Token？", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. 登录 GitHub 网页端，点击右上角头像进入 Settings。", fontSize = 13.sp)
                    Text(
                        "2. 左侧最下方进入 Developer Settings -> Personal access tokens -> Tokens (classic)。",
                        fontSize = 13.sp
                    )
                    Text("3. 点击 Generate new token，勾选以下核心权限：", fontSize = 13.sp)
                    Text(
                        "   • gist (用于同步代码片段至 Gists)",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "   • repo (若需同步至独立 GitHub 代码仓库)",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text("4. 生成后复制以 ghp_ 开头的 Token 粘贴至输入框即可。", fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showTokenHelpDialog = false }) {
                    Text("知道了", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // =======================================================================
    // 弹窗 2：断开 GitHub 账户连接二次确认对话框 (防误触与凭据隔离保护)
    // =======================================================================
    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = dialogContainerColor,
            title = { Text("确定断开 GitHub 连接？", fontWeight = FontWeight.Bold) },
            text = { Text("断开后将清除本地存储的访问凭证，本地已保存的代码片段不受任何影响。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDisconnectDialog = false
                        onDisconnect()
                    }
                ) {
                    Text("断开连接", color = BrandRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDisconnectDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    // =======================================================================
    // 弹窗 3：远程仓库不存在时，一键自动初始化并绑定远程 Repo 向导
    // =======================================================================
    if (showCreateRepoDialog) {
        AlertDialog(
            onDismissRequest = { showCreateRepoDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = dialogContainerColor,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Action.Add,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("远程仓库不存在", fontWeight = FontWeight.Bold)
                }
            },
            text = {
                Text(
                    text = "在 GitHub 上未找到仓库 @${uiState.gitConfig.username}/$createRepoTargetName。\n\n是否立即在 GitHub 上为您一键创建该私有仓库，并自动初始化与绑定？",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCreateRepoDialog = false
                        isVerifyingRepo = true
                        haptics.confirm()
                        onCreateRepo?.invoke(
                            createRepoTargetName,
                            branchInput.ifBlank { "main" }
                        ) { success, _ ->
                            isVerifyingRepo = false
                            if (success) {
                                isEditingRepo = false
                                haptics.confirm()
                            } else {
                                haptics.heavy()
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("一键新建并绑定", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateRepoDialog = false }) {
                    Text("返回修改")
                }
            }
        )
    }

    // =======================================================================
    // 弹窗 4：解除本地物理磁盘目录挂载确认弹窗
    // =======================================================================
    if (showUnlinkDialog) {
        AlertDialog(
            onDismissRequest = { showUnlinkDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = dialogContainerColor,
            title = { Text("解除本地文件夹绑定？", fontWeight = FontWeight.Bold) },
            text = { Text("解除后将不再自动扫描或落盘至该目录，现有数据仍安全保留在手机本地磁盘上。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showUnlinkDialog = false
                        onUnlinkLocalFolder()
                    }
                ) {
                    Text("解除绑定", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnlinkDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    val isConnected = uiState.gitConfig.isAuthenticated
    val coroutineScope = rememberCoroutineScope()
    val showStickyTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 48
        }
    }

    // 切换「云端漫游」与「本地仓库」时自动复位至顶部，杜绝切页后停在半屏错位
    LaunchedEffect(selectedMode) {
        if (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 0) {
            listState.scrollToItem(0)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_git_sync")
    ) {
    val syncBackdropState = rememberHyperOsBackdropState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().hyperOsBackdropSource(syncBackdropState),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = statusBarTop + 56.dp,
            bottom = navBarBottom + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // HyperOS 4 舒展首行大标题（滚离后由顶部吸顶栏平滑接管）
        item(key = "git_sync_hero_title") {
            Text(
                text = "云同步与存储",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                letterSpacing = (-0.6).sp,
                modifier = Modifier.padding(start = 2.dp, bottom = 2.dp)
            )
        }

        // 🌟 顶部二级分段控制器：GitHub 云端漫游中枢 vs 手机本地物理磁盘仓库
        // 设计哲学：
        // 1. 双模态无缝切换：将远程云端代码片段协作与手机本地文件系统（SAF）解耦呈现，满足开发者不同安全等级与离线场景需求。
        // 2. 交互体验：切换时伴随 Xiaomi 17 线性马达语义化 tick() 触感回馈，提升操作明确感。
        item {
            val modes = listOf(
                RepoCenterMode.CLOUD_GIT to "GitHub 云端",
                RepoCenterMode.LOCAL_VAULT to "本地磁盘仓库"
            )
            val selectedIdx = if (selectedMode == RepoCenterMode.CLOUD_GIT) 0 else 1
            AppSegmentedControl(
                items = modes,
                selectedIndex = selectedIdx,
                onItemSelected = { idx ->
                    haptics.tick()
                    selectedMode = modes[idx].first
                },
                itemLabel = { it.second },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("seg_repo_center_mode")
            )
        }

        // =========================================================================
        // 模式分支路由：CLOUD_GIT（GitHub 漫游中枢） vs LOCAL_VAULT（本地磁盘保险箱）
        // =========================================================================
        if (selectedMode == RepoCenterMode.CLOUD_GIT) {
            // =========================================================================
            // 分支 A：未连接状态 (Onboarding Hero 引导向导态)
            // 当用户尚未配置有效的 GitHub Personal Access Token (PAT) 时展示，
            // 提供沉浸式的漫游优势介绍、三联资产指标与一键式鉴权绑定表单。
            // =========================================================================
            if (!isConnected) {
                // 1. HyperOS 极简净面云同步概览卡（收拢冗余双标题，让首屏自然露出 PAT 连接表单）
                item {
                    Surface(
                        shape = CardShapeLarge,
                        color = Color.Transparent,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .hyperNoteCardSurface(isDark = isDark, shape = CardShapeLarge)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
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
                                    AppIconBadge(
                                        icon = AppIcons.Cloud.CloudSync.outlined,
                                        tint = MaterialTheme.colorScheme.primary,
                                        size = IconBadgeSize.REGULAR
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "连接 GitHub 云同步",
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "同步代码至 Gists 或专属仓库",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CardShapePill)
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.16f else 0.10f))
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text(
                                        text = "AES-256",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            val totalCount = uiState.snippets.size
                            val internalCountLocal = uiState.snippets.count { it.storageSource == "INTERNAL" }
                            val diskCountLocal = uiState.snippets.count { it.storageSource == "LOCAL_DISK" }
                            val summaryStripBg = if (isDark) HyperNoteSubtleBgDark else HyperNoteSubtleBgLight

                            // 紧凑 3 列等宽数字概览条，克制降噪，将视觉焦点让位于下方 PAT 连接表单
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(CardShapeMedium)
                                    .background(summaryStripBg)
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = totalCount.toString(),
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = "本地待上传",
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(0.8.dp)
                                        .height(22.dp)
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "$internalCountLocal · $diskCountLocal",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = "内部 · 磁盘",
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .width(0.8.dp)
                                        .height(22.dp)
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "未接入",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandAmber
                                    )
                                    Text(
                                        text = "云端备份",
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Token 录入与认证主微晶卡片
                // 安全设计：采用 Android Keystore + AES-256-GCM 本地硬件隔离加密存储，
                // 严禁明文持久化，且遵循最小权限原则（仅需 gist / repo 读写权限）。
                item {
                    SettingGroupCard(isDarkTheme = isDark) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Personal Access Token",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .clickable { showTokenHelpDialog = true }
                                        .padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Cloud.Help,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "如何获取?",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Token 输入槽 (微晶透光凹槽)
                            OutlinedTextField(
                                value = tokenInput,
                                onValueChange = { tokenInput = it },
                                placeholder = {
                                    Text(
                                        "粘贴 ghp_ 开头的 Personal Access Token",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                    )
                                },
                                singleLine = true,
                                visualTransformation = if (isTokenVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                leadingIcon = {
                                    Icon(
                                        imageVector = AppIcons.Cloud.Key.outlined,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                trailingIcon = {
                                    IconButton(onClick = { isTokenVisible = !isTokenVisible }) {
                                        Icon(
                                            imageVector = if (isTokenVisible) AppIcons.Cloud.Visibility else AppIcons.Cloud.VisibilityOff,
                                            contentDescription = "切换密码可见性",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                },
                                shape = CardShapeMedium,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = fieldBgColor,
                                    unfocusedContainerColor = fieldBgColor,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = Color.Transparent,
                                    cursorColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_git_token")
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            val primaryColor = MaterialTheme.colorScheme.primary
                            val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .clip(CardShapeMedium)
                                    .background(
                                        if (tokenInput.isNotBlank() && !uiState.isTestingAuth) primaryColor
                                        else primaryColor.copy(alpha = 0.35f)
                                    )
                                    .bouncyClickable(
                                        enabled = tokenInput.isNotBlank() && !uiState.isTestingAuth,
                                        scaleDown = 0.96f,
                                        hapticStyle = HapticStyle.CONFIRM,
                                        onClick = {
                                            onTestAuth(tokenInput.trim())
                                        }
                                    )
                                    .padding(vertical = 12.dp)
                                    .testTag("btn_test_git_auth"),
                                contentAlignment = Alignment.Center
                            ) {
                                if (uiState.isTestingAuth) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = onPrimaryColor,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "正在验证访问权限...",
                                            fontSize = 13.5.sp,
                                            color = onPrimaryColor,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Cloud.CloudSync.outlined,
                                            contentDescription = null,
                                            tint = onPrimaryColor,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "连接并验证 GitHub 身份",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = onPrimaryColor
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 底部安全背书微文案：明确权限边界，打消开发者输入 Token 时的安全顾虑
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.Cloud.Lock.outlined,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(11.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "仅需 gist / repo 读写权限 · Token 本地安全加密存储",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }

                // 3. 同步策略预览卡片（低透明度置灰，消除无效操作打扰）
                // 设计考量：在用户未连接前即透传后续可配置能力（Gist vs 仓库、私密模式），建立功能预期，
                // 同时采用 alpha(0.55f) 与禁用状态机，避免未接入时的误触混乱。
                item {
                    SettingSectionHeader(title = "同步策略 (连接后可编辑)")

                    SettingGroupCard(modifier = Modifier.alpha(0.55f)) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "目标模式",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            // 禁用态分段器
                            AppSegmentedControl(
                                items = listOf("Gist (推荐)", "GitHub 仓库"),
                                selectedIndex = 0,
                                onItemSelected = {}
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            SettingDivider(insetStart = 0.dp)
                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "默认私有 (Secret Gist)",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "创建私密 Gist，仅持有链接者可访问",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                androidx.compose.material3.Switch(
                                    checked = true,
                                    onCheckedChange = null,
                                    enabled = false
                                )
                            }
                        }
                    }
                }
            } else {
                // =========================================================================
                // 分支 B：已连接状态 (Connected Management View)
                // 展现用户信息、实时 Git 拓扑状态监控、立即双向同步触发器、同步策略与时间轴日志
                // =========================================================================

                // 1. 顶部用户净面名片卡片 (HyperOS Clean Profile Card)
                item {
                    Surface(
                        shape = CardShapeLarge,
                        color = Color.Transparent,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .hyperNoteCardSurface(isDark = isDark, shape = CardShapeLarge)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                                // 1. 用户信息与断开连接按钮行
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        // 用户净面头像徽章
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(MaterialTheme.colorScheme.primary),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = uiState.gitConfig.username.take(2).uppercase().ifBlank { "GH" },
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(13.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "@${uiState.gitConfig.username}",
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                // 绿色在线徽章
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = BrandEmerald.copy(alpha = 0.14f)
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(5.dp)
                                                                .clip(CircleShape)
                                                                .background(BrandEmerald)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "已连接",
                                                            fontSize = 10.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = BrandEmerald
                                                        )
                                                    }
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "${uiState.gitConfig.publicGistsCount} 个远程 Gists · 凭证有效",
                                                fontSize = 11.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(8.dp))

                                    // 断开连接轻量按钮
                                    OutlinedButton(
                                        onClick = { showDisconnectDialog = true },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .heightIn(min = 36.dp)
                                            .bouncyPress(scaleDown = 0.92f)
                                    ) {
                                        Text(
                                            "断开",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                val syncedCount = uiState.snippets.count { it.gitSyncStatus == "SYNCED" }
                                val errorCount = uiState.snippets.count { it.gitSyncStatus == "ERROR" }
                                val pendingDeletionsCount = uiState.pendingDeletions.size
                                val pendingCount = uiState.snippets.count {
                                    it.gitSyncStatus == "MODIFIED" || it.gitSyncStatus == "LOCAL_ONLY" || it.gitSyncStatus == "ERROR"
                                } + pendingDeletionsCount
                                val gistCount = uiState.snippets.count { !it.gitGistId.isNullOrBlank() }
                                val remoteGistDisplay =
                                    if (gistCount > 0) gistCount.toString() else uiState.gitConfig.publicGistsCount.toString()

                                val isFullyAligned = pendingCount == 0 && errorCount == 0 && syncedCount > 0
                                val syncedSubText = when {
                                    isFullyAligned -> "版本已对齐"
                                    errorCount > 0 -> "存在同步异常"
                                    pendingCount > 0 -> "本地有未推送"
                                    else -> "等待同步"
                                }
                                val syncedAccentColor = if (isFullyAligned) BrandEmerald else MaterialTheme.colorScheme.primary

                                val pendingSubText = when {
                                    errorCount > 0 -> "${errorCount} 处失败待重试"
                                    pendingCount > 0 -> "需执行同步"
                                    else -> "全部最新"
                                }
                                val pendingAccentColor = when {
                                    errorCount > 0 -> BrandRose
                                    pendingCount > 0 -> BrandAmber
                                    else -> BrandEmerald
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                SettingDivider(insetStart = 0.dp)
                                Spacer(modifier = Modifier.height(12.dp))

                                val isRepoMode = uiState.gitConfig.targetType == GitTargetType.GITHUB_REPO
                                val metric3Title = if (isRepoMode) "关联仓库" else "云端 Gists"
                                val metric3Value = if (isRepoMode) {
                                    uiState.gitConfig.repoName.ifBlank { "未绑定" }
                                } else {
                                    remoteGistDisplay
                                }
                                val metric3SubText = if (isRepoMode) {
                                    if (uiState.gitConfig.isRepoVerified) "${uiState.gitConfig.branch} 分支就绪" else "待锁定验证"
                                } else {
                                    "双向漫游"
                                }
                                val metric3AccentColor = if (isRepoMode) BrandEmerald else MaterialTheme.colorScheme.primary

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // 卡片 1: 已同步远端 (支持点击下钻查看所有已同步资产)
                                    CloudHeroMetricPill(
                                        title = "已同步远端",
                                        value = syncedCount.toString(),
                                        subText = syncedSubText,
                                        accentColor = syncedAccentColor,
                                        isDark = isDark,
                                        isClickable = true,
                                        onClick = {
                                            haptics.tick()
                                            inspectTab = SyncInspectTab.SYNCED
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    // 卡片 2: 待推送变更 (支持点击下钻查看待同步文件清单与详细状态)
                                    CloudHeroMetricPill(
                                        title = "待推送变更",
                                        value = pendingCount.toString(),
                                        subText = pendingSubText,
                                        accentColor = pendingAccentColor,
                                        isDark = isDark,
                                        isClickable = true,
                                        onClick = {
                                            haptics.tick()
                                            inspectTab = SyncInspectTab.PENDING
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    // 卡片 3: 云端 Gists 或 关联仓库（根据目标模式动态智能联动）
                                    CloudHeroMetricPill(
                                        title = metric3Title,
                                        value = metric3Value,
                                        subText = metric3SubText,
                                        accentColor = metric3AccentColor,
                                        isDark = isDark,
                                        isClickable = false,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                        }
                    }
                }

                // 1.5 云端仓库变更轻量感知看板 (Remote Commit Sensor Card)
                // 在仓库模式且配置有效时，显示远端最新 HEAD 提交感知状态、SHA 与差异拉取入口
                if (uiState.gitConfig.targetType == GitTargetType.GITHUB_REPO && uiState.gitConfig.repoName.isNotBlank()) {
                    item {
                        RemoteCommitSensorCard(
                            uiState = uiState,
                            isDark = isDark,
                            onCheck = {
                                haptics.tick()
                                onCheckRemoteUpdates?.invoke()
                            },
                            onPull = {
                                haptics.confirm()
                                onPullRemoteUpdates?.invoke()
                            }
                        )
                    }
                }

                // 2. 核心高频动作：立即双向同步大按钮
                // 业务流水线调度：
                // 1. 同步流程包含：远端拉取增量(Pull) -> 差异树合并(Diff & Merge) -> 本地修改批次推送(Push)。
                // 2. 防重保护：通过 uiState.isSyncing 实施全局互斥锁，禁用按钮并切换至转圈进度指示，杜绝竞态条件。
                item(key = "git_sync_primary_cta") {
                    val ctaErrorCount = uiState.snippets.count { it.gitSyncStatus == "ERROR" }
                    val ctaPendingCount = uiState.snippets.count {
                        it.gitSyncStatus == "MODIFIED" || it.gitSyncStatus == "LOCAL_ONLY" || it.gitSyncStatus == "ERROR"
                    } + uiState.pendingDeletions.size
                    GitSyncPrimaryActionButton(
                        isSyncing = uiState.isSyncing,
                        pendingCount = ctaPendingCount,
                        errorCount = ctaErrorCount,
                        onSyncAll = onSyncAll
                    )
                }

                // 3. 同步策略配置分组卡片 (Settings Inset Group)
                // 策略体系：
                // - GITHUB_GIST: 基于 GitHub Gist API，适合短小精悍的代码片段快速双向漫游，独立版本追踪。
                // - GITHUB_REPO: 基于 GitHub Repositories API，将全量代码片段以结构化目录树维护在专属远程仓库。
                item {
                    SettingSectionHeader(title = "同步策略")

                    SettingGroupCard {
                        // 目标模式选择：通过二级分段器无缝切换
                        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                            Text(
                                text = "目标模式",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            val targetTypes = listOf(
                                GitTargetType.GITHUB_GIST to "Gist (独立代码片段)",
                                GitTargetType.GITHUB_REPO to "GitHub 仓库"
                            )
                            val selectedIdx = if (uiState.gitConfig.targetType == GitTargetType.GITHUB_GIST) 0 else 1

                            AppSegmentedControl(
                                items = targetTypes,
                                selectedIndex = selectedIdx,
                                onItemSelected = { idx ->
                                    onUpdateConfig(uiState.gitConfig.copy(targetType = targetTypes[idx].first))
                                },
                                itemLabel = { it.second }
                            )

                            // 仓库模式下联动展开表单项（双态保险箱架构）
                            // 设计哲学：
                            // - 锁定态 (isLocked): 当仓库已验证且未处于编辑中时，收拢为翡翠绿微晶保险箱卡片，锁定防止日常误触误删。
                            // - 编辑态: 提供仓库名与分支输入，支持远程连通性探针测试，若仓库不存在则无缝引导一键新建。
                            AnimatedVisibility(
                                visible = uiState.gitConfig.targetType == GitTargetType.GITHUB_REPO,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                val isLocked = uiState.gitConfig.isRepoVerified && !isEditingRepo
                                val vaultBorderBrush = remember(isDark) {
                                    Brush.linearGradient(
                                        colors = if (isDark) {
                                            listOf(BrandEmerald.copy(alpha = 0.55f), BrandCyan.copy(alpha = 0.25f))
                                        } else {
                                            listOf(BrandEmerald.copy(alpha = 0.45f), BrandCyan.copy(alpha = 0.20f))
                                        }
                                    )
                                }

                                Column(
                                    modifier = Modifier.padding(top = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    if (isLocked) {
                                        // 🌟 状态 A：已绑定锁定态（微晶仓库保险箱凭证卡片，防误触误删）
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = if (isDark) Color(0x1810B981) else Color(0x0C10B981),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(
                                                    width = 1.dp,
                                                    brush = vaultBorderBrush,
                                                    shape = RoundedCornerShape(14.dp)
                                                )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    // 仓库名
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = AppIcons.Settings.Folder.outlined,
                                                            contentDescription = null,
                                                            tint = BrandCyan,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(7.dp))
                                                        Text(
                                                            text = uiState.gitConfig.repoName,
                                                            fontSize = 15.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface,
                                                            fontFamily = FontFamily.Monospace,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }

                                                    Spacer(modifier = Modifier.height(4.dp))

                                                    // 分支与连通状态
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Icon(
                                                            imageVector = AppIcons.Cloud.Branch,
                                                            contentDescription = null,
                                                            tint = BrandEmerald,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = uiState.gitConfig.branch,
                                                            fontSize = 12.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            fontFamily = FontFamily.Monospace
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Box(
                                                            modifier = Modifier
                                                                .size(3.dp)
                                                                .clip(CircleShape)
                                                                .background(MaterialTheme.colorScheme.outlineVariant)
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        // 翡翠绿已连接微标
                                                        Box(
                                                            modifier = Modifier
                                                                .size(6.dp)
                                                                .clip(CircleShape)
                                                                .background(BrandEmerald)
                                                        )
                                                        Spacer(modifier = Modifier.width(4.dp))
                                                        Text(
                                                            text = "已锁定绑定",
                                                            fontSize = 11.5.sp,
                                                            fontWeight = FontWeight.SemiBold,
                                                            color = BrandEmerald
                                                        )
                                                    }
                                                }

                                                Spacer(modifier = Modifier.width(8.dp))

                                                // 更改按钮
                                                OutlinedButton(
                                                    onClick = {
                                                        haptics.tick()
                                                        isEditingRepo = true
                                                    },
                                                    shape = RoundedCornerShape(9.dp),
                                                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 5.dp),
                                                    modifier = Modifier
                                                        .heightIn(min = 32.dp)
                                                        .bouncyPress(scaleDown = 0.92f)
                                                ) {
                                                    Icon(
                                                        imageVector = AppIcons.Action.Edit.outlined,
                                                        contentDescription = "更改仓库",
                                                        modifier = Modifier.size(12.dp),
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "更改",
                                                        fontSize = 11.5.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        // 🌟 状态 B：编辑与探针校验态
                                        // 用户可输入目标 GitHub 仓库名称与指定分支，
                                        // 点击“检测并绑定”发起网络嗅探。如果远端仓库不存在(404)，智能触发新建向导。
                                        // 仓库名输入槽
                                        Column {
                                            Text(
                                                text = "仓库名 (Repository Name)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(5.dp))
                                            OutlinedTextField(
                                                value = repoNameInput,
                                                onValueChange = { repoNameInput = it },
                                                placeholder = { Text("例如: myDocument", fontSize = 12.5.sp) },
                                                singleLine = true,
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = AppIcons.Settings.Folder.outlined,
                                                        contentDescription = null,
                                                        tint = BrandCyan,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = fieldBgColor,
                                                    unfocusedContainerColor = fieldBgColor,
                                                    focusedBorderColor = BrandCyan,
                                                    unfocusedBorderColor = Color.Transparent
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }

                                        // 分支名输入槽 (默认跟踪 main 分支)
                                        Column {
                                            Text(
                                                text = "同步分支 (Branch)",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(5.dp))
                                            OutlinedTextField(
                                                value = branchInput,
                                                onValueChange = { branchInput = it },
                                                placeholder = { Text("main", fontSize = 12.5.sp) },
                                                singleLine = true,
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = AppIcons.Cloud.Branch,
                                                        contentDescription = null,
                                                        tint = BrandEmerald,
                                                        modifier = Modifier.size(17.dp)
                                                    )
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedContainerColor = fieldBgColor,
                                                    unfocusedContainerColor = fieldBgColor,
                                                    focusedBorderColor = BrandEmerald,
                                                    unfocusedBorderColor = Color.Transparent
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }

                                        // 操作按钮行：支持取消复原与探针网络校验
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (uiState.gitConfig.isRepoVerified) {
                                                TextButton(
                                                    onClick = {
                                                        haptics.tick()
                                                        repoNameInput = uiState.gitConfig.repoName
                                                        branchInput = uiState.gitConfig.branch
                                                        isEditingRepo = false
                                                    },
                                                    modifier = Modifier.bouncyPress()
                                                ) {
                                                    Text(
                                                        "取消",
                                                        fontSize = 12.5.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                            }

                                            // 检测并绑定主动作：
                                            // 1. 发送 HEAD / GET 请求探测 GitHub 仓库是否存在及其默认分支连通性。
                                            // 2. 捕获 404 / NoSuchElementException，自动唤起创建新仓库确认弹窗。
                                            Button(
                                                onClick = {
                                                    if (repoNameInput.isBlank()) {
                                                        haptics.heavy()
                                                        return@Button
                                                    }
                                                    haptics.tick()
                                                    isVerifyingRepo = true
                                                    onVerifyRepo?.invoke(
                                                        repoNameInput.trim(),
                                                        branchInput.trim(),
                                                        { verifiedConfig ->
                                                            isVerifyingRepo = false
                                                            isEditingRepo = false
                                                            haptics.confirm()
                                                        },
                                                        { err ->
                                                            isVerifyingRepo = false
                                                            haptics.heavy()
                                                            if (err is NoSuchElementException || err.message?.contains("404") == true || err.message?.contains(
                                                                    "不存在"
                                                                ) == true
                                                            ) {
                                                                createRepoTargetName = repoNameInput.trim()
                                                                showCreateRepoDialog = true
                                                            }
                                                        }
                                                    ) ?: run {
                                                        onUpdateConfig(
                                                            uiState.gitConfig.copy(
                                                                repoName = repoNameInput.trim(),
                                                                branch = branchInput.trim(),
                                                                isRepoVerified = true
                                                            )
                                                        )
                                                        isEditingRepo = false
                                                        isVerifyingRepo = false
                                                        haptics.confirm()
                                                    }
                                                },
                                                enabled = !isVerifyingRepo && repoNameInput.isNotBlank(),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = BrandBlue,
                                                    contentColor = Color.White
                                                ),
                                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
                                                modifier = Modifier
                                                    .heightIn(min = 36.dp)
                                                    .bouncyPress(scaleDown = 0.94f)
                                            ) {
                                                if (isVerifyingRepo) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(15.dp),
                                                        strokeWidth = 2.dp,
                                                        color = Color.White
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text("正在校验...", fontSize = 12.5.sp)
                                                } else {
                                                    Icon(
                                                        imageVector = AppIcons.Cloud.CheckCircle.outlined,
                                                        contentDescription = null,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(5.dp))
                                                    Text("检测并绑定", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 仅在 Gist 模式下展示私密 Gist 开关，净化仓库模式下的布局逻辑
                        if (uiState.gitConfig.targetType == GitTargetType.GITHUB_GIST) {
                            SettingDivider(insetStart = 16.dp)

                            SettingSwitchRow(
                                title = "默认私有 (Secret Gist)",
                                subtitle = "新建 Gist 时设为私密，仅有链接者可访问",
                                checked = uiState.gitConfig.isPrivateGist,
                                onCheckedChange = {
                                    onUpdateConfig(uiState.gitConfig.copy(isPrivateGist = it))
                                }
                            )
                        }

                        SettingDivider(insetStart = 16.dp)

                        // 保存时自动同步 开关
                        // 后台防抖机制：
                        // 当开启时，ViewModel 中的 SnippetRepository 监听本地 Room 数据库的写入事件，
                        // 经过 3000ms 防抖 (Debounce) 缓冲后在后台 IO 协程静默发起增量 Push，兼顾实时性与 API 限流配额。
                        SettingSwitchRow(
                            title = "保存时自动同步",
                            subtitle = "每次保存或修改代码片段时自动推送到 Git",
                            checked = uiState.gitConfig.autoSyncOnSave,
                            onCheckedChange = {
                                onUpdateConfig(uiState.gitConfig.copy(autoSyncOnSave = it))
                            },
                            modifier = Modifier.testTag("switch_auto_sync")
                        )
                    }
                }

                // 4. 同步日志与历史 (Timeline 时间轴事件流)
                // 审计流架构：
                // - 实时记录每一次全量同步、自动推送、远程删除及连通测试动作的时间戳、结果状态与错误摘要。
                // - 支持一键清空持久化历史，点击时伴随 Xiaomi 17 heavy() 强力震感提示不可逆操作。
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SettingSectionHeader(title = if (uiState.syncHistory.isEmpty()) "同步日志与历史" else "同步日志与历史 (${uiState.syncHistory.size})")

                        if (uiState.syncHistory.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    haptics.heavy()
                                    onClearSyncHistory()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.heightIn(min = 28.dp).testTag("btn_clear_sync_history")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.DeleteSweep.outlined,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = BrandRose
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("清空日志", fontSize = 11.5.sp, color = BrandRose)
                            }
                        }
                    }
                }

                if (uiState.syncHistory.isEmpty()) {
                    // 空状态插画与文案引导：采用 HERO 级别微晶徽章与柔和提示语
                    item {
                        SettingGroupCard {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp, horizontal = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                AppIconBadge(
                                    icon = AppIcons.Cloud.Queue.outlined,
                                    tint = MaterialTheme.colorScheme.primary,
                                    size = IconBadgeSize.HERO
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "暂无同步记录",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "点击上方“立即双向同步”即可生成第一笔云端事件记录",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                } else {
                    // 分页折叠列表：若历史记录大于 3 条，默认截取前 3 条展示，避免抢占整屏高度
                    item {
                        val displayedLogs = if (isSyncHistoryExpanded || uiState.syncHistory.size <= 3) {
                            uiState.syncHistory
                        } else {
                            uiState.syncHistory.take(3)
                        }

                        SettingGroupCard {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                displayedLogs.forEachIndexed { index, log ->
                                    SyncTimelineRow(
                                        log = log,
                                        isLast = index == displayedLogs.lastIndex && (uiState.syncHistory.size <= 3 || isSyncHistoryExpanded)
                                    )
                                    if (index < displayedLogs.lastIndex) {
                                        SettingDivider(insetStart = 48.dp)
                                    }
                                }

                                // 展开 / 收起切换控制器（解决大量日志全部铺开导致的冗长）
                                if (uiState.syncHistory.size > 3) {
                                    SettingDivider()
                                    Surface(
                                        color = Color.Transparent,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                haptics.tick()
                                                isSyncHistoryExpanded = !isSyncHistoryExpanded
                                            }
                                            .padding(vertical = 11.dp)
                                            .testTag("btn_toggle_sync_history_expand")
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = if (isSyncHistoryExpanded) "收起较早的历史记录" else "展开其余 ${uiState.syncHistory.size - 3} 条同步记录",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = if (isSyncHistoryExpanded) AppIcons.Action.ArrowUp else AppIcons.Action.ArrowDown,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // =========================================================================
            // 分支 B：手机本地磁盘代码仓库总线 (Local Vault)
            // 设计模式：
            // 1. Android SAF 深度集成：利用 Storage Access Framework 申请用户指定物理文件夹持久权限，
            //    打破 Android 11+ 分区存储限制，实现直接向外部文件系统写入源码文件。
            // 2. 双总线架构：支持仅沙盒内置数据库运行，或开启物理落盘实现与其它代码编辑器（如 Termux / VSCode Server）文件互通。
            // =========================================================================
            // 1. 本地代码总线净面中枢卡片 (HyperOS Clean Surface)
            item {
                Surface(
                    shape = CardShapeLarge,
                    color = Color.Transparent,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .hyperNoteCardSurface(isDark = isDark, shape = CardShapeLarge)
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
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
                                    // 净面文件夹徽标
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Settings.Folder.outlined,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(13.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (hasLocalFolder) (uiState.localFolderName
                                                    ?: "本地文件夹") else "未绑定本地目录",
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            // 状态徽标
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = when {
                                                    hasLocalFolder && uiState.isLocalFolderEnabled -> BrandEmerald.copy(
                                                        alpha = 0.14f
                                                    )

                                                    hasLocalFolder -> BrandAmber.copy(alpha = 0.14f)
                                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                                }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(5.dp)
                                                            .clip(CircleShape)
                                                            .background(
                                                                when {
                                                                    hasLocalFolder && uiState.isLocalFolderEnabled -> BrandEmerald
                                                                    hasLocalFolder -> BrandAmber
                                                                    else -> MaterialTheme.colorScheme.outline
                                                                }
                                                            )
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = when {
                                                            hasLocalFolder && uiState.isLocalFolderEnabled -> "就绪落盘"
                                                            hasLocalFolder -> "未激活"
                                                            else -> "未接入"
                                                        },
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = when {
                                                            hasLocalFolder && uiState.isLocalFolderEnabled -> BrandEmerald
                                                            hasLocalFolder -> BrandAmber
                                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                        }
                                                    )
                                                }
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(2.dp))

                                        Text(
                                            text = if (hasLocalFolder) "已绑定本地文件夹" else "轻触下方卡片授权绑定存储路径",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 三联微晶指标卡片
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CloudHeroMetricPill(
                                    title = "已落盘文件",
                                    value = "$diskCount 篇",
                                    subText = "物理源文件",
                                    accentColor = BrandEmerald,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
                                CloudHeroMetricPill(
                                    title = "待导出落盘",
                                    value = "$internalCount 篇",
                                    subText = if (internalCount > 0) "待写入磁盘" else "全部已落盘",
                                    accentColor = if (internalCount > 0) BrandRose else BrandCyan,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
                                CloudHeroMetricPill(
                                    title = "写入总线",
                                    value = if (uiState.isLocalFolderEnabled) "外部文件夹" else "内置数据库",
                                    subText = if (uiState.isLocalFolderEnabled) "实时写入" else "仅本地",
                                    accentColor = BrandBlue,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 2. 本地代码仓库核心配置组
            // 功能矩阵：
            // - 开关物理落盘：激活后，后续每一次保存、编辑都将以异步非阻塞形式同步向 SAF DocumentFile 写入。
            // - 重新扫描：通过深度优先递归遍历外部目录，索引由外部 IDE 产生的修改与增删，自动并入 Snippet 数据库。
            // - 批量落盘：将沙盒内部全部遗留片段一次性全量输出至外部存储，实现离线物理备份。
            item {
                SettingSectionHeader(title = "本地代码总线")

                SettingGroupCard(
                    isDarkTheme = isDark,
                    modifier = Modifier.testTag("card_local_folder_settings")
                ) {
                    // 手机本地磁盘仓库开关：未绑定时点击拉起 SAF 文件夹选取器，已绑定时切换启用状态
                    SettingSwitchRow(
                        title = "手机本地磁盘仓库",
                        subtitle = if (hasLocalFolder) "保存或修改片段时自动同步到文件夹" else "授权绑定手机任意文件夹",
                        icon = AppIcons.Settings.Folder.outlined,
                        iconTint = BrandCyan,
                        checked = hasLocalFolder && uiState.isLocalFolderEnabled,
                        enabled = true,
                        onCheckedChange = {
                            if (!hasLocalFolder) {
                                folderPickerLauncher.launch(null)
                            } else {
                                onToggleLocalFolderEnabled()
                            }
                        },
                        modifier = Modifier.testTag("switch_local_folder_enabled")
                    )

                    // 展开子配置项：已绑定目录时展示详情与操作
                    AnimatedVisibility(
                        visible = hasLocalFolder,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column {
                            SettingDivider()

                            // 当前存储目录（点击可重新调起系统文件选择器更换目录）
                            SettingRowItem(
                                title = "当前存储目录",
                                subtitle = uiState.localFolderName ?: "本地文件夹",
                                icon = AppIcons.Settings.FolderOpen.outlined,
                                iconTint = MaterialTheme.colorScheme.primary,
                                trailingContent = {
                                    Text(
                                        text = "更换",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                onClick = { folderPickerLauncher.launch(null) },
                                modifier = Modifier.testTag("btn_change_local_folder")
                            )

                            SettingDivider()

                            // 重新扫描磁盘：增量对比磁盘文件与 Room 数据库快照
                            SettingRowItem(
                                title = "重新扫描磁盘",
                                subtitle = "导入外部新增或修改的文件",
                                icon = AppIcons.Action.Refresh.outlined,
                                iconTint = BrandCyan,
                                trailingContent = {
                                    SettingChipBadge(
                                        text = "${uiState.snippets.size} 个片段",
                                        tint = BrandCyan,
                                        isMonospace = true
                                    )
                                },
                                onClick = onScanLocalFolder,
                                modifier = Modifier.testTag("btn_scan_local_folder")
                            )

                            SettingDivider()

                            // 导出全部代码至本地物理文件夹：规避内存与 Binder 限制，流式写入
                            SettingRowItem(
                                title = "导出代码至此目录",
                                subtitle = if (internalCount > 0) "将 ${internalCount} 个内部片段导出" else "所有片段均已保存",
                                icon = AppIcons.Action.Export.outlined,
                                iconTint = BrandEmerald,
                                trailingContent = {
                                    if (internalCount > 0) {
                                        SettingChipBadge(
                                            text = "$internalCount 待落盘",
                                            tint = BrandRose,
                                            icon = AppIcons.Action.Export.outlined
                                        )
                                    } else {
                                        SettingChipBadge(
                                            text = "已全部同步",
                                            tint = BrandEmerald,
                                            icon = AppIcons.Action.Check
                                        )
                                    }
                                },
                                showChevron = internalCount > 0,
                                onClick = if (internalCount > 0) onExportAllToLocalFolder else null,
                                modifier = Modifier.testTag("btn_export_all_to_local_folder")
                            )
                        }
                    }

                    // 未绑定时的轻量引导行；已绑定时以克制红字行收敛解绑入口，去掉孤岛危险专区
                    if (!hasLocalFolder) {
                        SettingDivider()
                        SettingRowItem(
                            title = "选择本地文件夹进行绑定",
                            subtitle = "选择手机本地文件夹完成绑定",
                            icon = AppIcons.Settings.FolderOpen.outlined,
                            iconTint = MaterialTheme.colorScheme.primary,
                            onClick = { folderPickerLauncher.launch(null) },
                            modifier = Modifier.testTag("btn_select_local_folder")
                        )
                    } else {
                        SettingDivider()
                        SettingRowItem(
                            title = "解除本地目录绑定",
                            subtitle = "断开与本地文件夹的绑定，不删除文件",
                            icon = AppIcons.Settings.Unlink.outlined,
                            iconTint = BrandRose,
                            titleColor = BrandRose,
                            showChevron = false,
                            onClick = { showUnlinkDialog = true },
                            modifier = Modifier.testTag("btn_unlink_local_folder")
                        )
                    }
                }
            }
        }
    }

    // 顶部吸顶返回栏 + 常驻状态胶囊 + 同步中 2dp GPU 微光流
    GitSyncStickyTopBar(
        showCompactTitle = showStickyTitle,
        statusBarTop = statusBarTop,
        isDark = isDark,
        isCloudMode = selectedMode == RepoCenterMode.CLOUD_GIT,
        isConnected = isConnected,
        isSyncing = uiState.isSyncing,
        formattedLastSync = formattedLastSync,
        hasLocalFolder = hasLocalFolder,
        isLocalFolderEnabled = uiState.isLocalFolderEnabled,
        onNavigateBack = onNavigateBack,
        onScrollToTop = {
            if (showStickyTitle) {
                haptics.tick()
                coroutineScope.launch {
                    listState.animateScrollToItem(0)
                }
            }
        },
        backdropState = syncBackdropState,
        modifier = Modifier.align(Alignment.TopCenter)
    )
    }

    // =======================================================================
    // 抽屉：Git 资产与同步明细钻取抽屉 (待推送变更 / 已同步远端)
    // =======================================================================
    inspectTab?.let { initialTab ->
        SyncInspectModalBottomSheet(
            initialTab = initialTab,
            snippets = uiState.snippets,
            pendingDeletions = uiState.pendingDeletions,
            isDarkTheme = isDark,
            onDismissRequest = { inspectTab = null },
            onSnippetClick = { snippet ->
                inspectTab = null
                onSnippetClick(snippet)
            },
            onSyncAll = {
                inspectTab = null
                onSyncAll()
            },
            isSyncing = uiState.isSyncing
        )
    }
}


/**
 * Git 资产与同步明细钻取抽屉的导航标签 (SyncInspectTab)
 */
enum class SyncInspectTab(val label: String) {
    /**
     * 待推送本地变更（含 LOCAL_ONLY 本地新增、MODIFIED 本地修改、ERROR 同步重试）
     */
    PENDING("待推送变更"),

    /**
     * 已与 GitHub 远端对齐的同频资产 (SYNCED)
     */
    SYNCED("已同步远端")
}
