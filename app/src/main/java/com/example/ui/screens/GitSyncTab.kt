package com.example.ui.screens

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
import com.example.ui.components.icon.AppIcons
import com.example.ui.components.icon.AppIconBadge
import com.example.ui.components.icon.IconBadgeSize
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.GitConfig
import com.example.data.model.GitTargetType
import com.example.data.model.SyncHistoryEntity
import com.example.ui.components.AppSegmentedControl
import com.example.ui.components.DangerGroupCard
import com.example.ui.components.SettingChipBadge
import com.example.ui.components.SettingDivider
import com.example.ui.components.SettingGroupCard
import com.example.ui.components.SettingRowItem
import com.example.ui.components.SettingSectionHeader
import com.example.ui.components.SettingSwitchRow
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.theme.PureOledBlack
import com.example.data.model.SnippetEntity
import com.example.data.remote.RemoteCheckStatus
import com.example.data.remote.RemoteCommitSummary
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import com.example.ui.viewmodel.SnippetUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    val fieldBgColor = if (isDark) Color(0xFF131A26) else Color(0xFFF1F5F9)

    // =======================================================================
    // 弹窗 1：GitHub 个人访问令牌 (PAT) 获取操作向导弹窗
    // =======================================================================
    if (showTokenHelpDialog) {
        AlertDialog(
            onDismissRequest = { showTokenHelpDialog = false },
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
                        color = BrandBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        "   • repo (若需同步至独立 GitHub 代码仓库)",
                        fontSize = 12.5.sp,
                        color = BrandBlue,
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
    // 设计考量：
    // - 防止用户误触断开导致本地凭证丢失需要重新输入 Token。
    // - 明确告知用户断开仅影响云端同步，本地数据与代码片段完好无损，缓解用户数据丢失焦虑。
    // =======================================================================
    if (showDisconnectDialog) {
        AlertDialog(
            onDismissRequest = { showDisconnectDialog = false },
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
    // 核心机制：
    // - 容错自愈流程：当用户输入的新仓库名在 GitHub 远端不存在时，后端抛出 404 异常。
    // - 闭环体验：不直接报错，而是拦截异常弹出此向导，引导用户在云端一键建立同名私有仓库并完成本地与远端分支绑定。
    // =======================================================================
    if (showCreateRepoDialog) {
        AlertDialog(
            onDismissRequest = { showCreateRepoDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = AppIcons.Action.Add,
                        contentDescription = null,
                        tint = BrandBlue,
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
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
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
    // 安全红线：仅解除当前 App 对 SAF DocumentTree 的 Uri 持久访问授权，绝不删除外部物理文件。
    // =======================================================================
    if (showUnlinkDialog) {
        AlertDialog(
            onDismissRequest = { showUnlinkDialog = false },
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

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_git_sync"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = statusBarTop + 14.dp,
            bottom = navBarBottom + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 顶部二级子页极简返回栏
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp)
                ) {
                    if (onNavigateBack != null) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onNavigateBack()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("btn_git_sync_back")
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Back,
                                contentDescription = "返回",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Text(
                        text = "云同步与存储",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.5).sp
                    )
                }

                // 右上角状态胶囊：根据当前模式自适应
                // 1. CLOUD_GIT 模式：以 HyperOS 极简灵动微晶胶囊呈现同步状态与时间戳；未连接时呈现微透离线徽标。
                // 2. LOCAL_VAULT 模式：基于本地物理目录是否存在及自动化落盘开关，展示微型三色指示灯胶囊（已就绪/未激活/未绑定）。
                if (selectedMode == RepoCenterMode.CLOUD_GIT) {
                    if (isConnected && formattedLastSync.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = BrandEmerald.copy(alpha = if (isDark) 0.14f else 0.09f),
                            modifier = Modifier.border(
                                width = 0.8.dp,
                                color = BrandEmerald.copy(alpha = if (isDark) 0.32f else 0.22f),
                                shape = RoundedCornerShape(100.dp)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.5.dp)
                                        .clip(CircleShape)
                                        .background(BrandEmerald)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = if (formattedLastSync == "尚未同步") "尚未同步" else "上次 $formattedLastSync",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155),
                                    letterSpacing = (-0.2).sp
                                )
                            }
                        }
                    } else if (!isConnected) {
                        Surface(
                            shape = RoundedCornerShape(100.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.25f else 0.45f),
                            modifier = Modifier.border(
                                width = 0.8.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f),
                                shape = RoundedCornerShape(100.dp)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(5.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                )
                                Spacer(modifier = Modifier.width(4.5.dp))
                                Text(
                                    text = "未连接",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }
                    }
                } else {
                    // 本地物理仓库状态徽标 (三色指示灯胶囊系统，与云端胶囊保持完全一致的 100.dp 全圆角规范)
                    Surface(
                        shape = RoundedCornerShape(100.dp),
                        color = (if (hasLocalFolder && uiState.isLocalFolderEnabled) BrandEmerald else MaterialTheme.colorScheme.surfaceVariant).copy(
                            alpha = if (isDark) 0.16f else 0.22f
                        ),
                        modifier = Modifier.border(
                            width = 0.8.dp,
                            color = (if (hasLocalFolder && uiState.isLocalFolderEnabled) BrandEmerald else MaterialTheme.colorScheme.outlineVariant).copy(
                                alpha = 0.35f
                            ),
                            shape = RoundedCornerShape(100.dp)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            hasLocalFolder && uiState.isLocalFolderEnabled -> BrandEmerald
                                            hasLocalFolder -> BrandAmber
                                            else -> MaterialTheme.colorScheme.outline
                                        }
                                    )
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = when {
                                    hasLocalFolder && uiState.isLocalFolderEnabled -> "已就绪"
                                    hasLocalFolder -> "未激活"
                                    else -> "未绑定"
                                },
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (hasLocalFolder && uiState.isLocalFolderEnabled) BrandEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = (-0.2).sp
                            )
                        }
                    }
                }
            }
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
                // 1. 旗舰级云端漫游中枢 Hero 区域 (深度对标图 1 数据洞察设计规范)
                // 采用双层动态渐变与迎光倒角微边框，暗夜模式下结合 PureOledBlack 保持像素纯黑对比
                item {
                    val heroBorderBrush = remember(isDark) {
                        if (isDark) {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.28f),
                                    Color.White.copy(alpha = 0.10f),
                                    Color(0x18FFFFFF),
                                    Color(0x06000000)
                                ),
                                start = Offset.Zero,
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White,
                                    Color(0xFFE2E8F0),
                                    Color(0xFFE2E8F0)
                                ),
                                start = Offset.Zero,
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                            )
                        }
                    }

                    val heroSurfaceBrush = remember(isDark) {
                        if (isDark) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xB8151D2A),
                                    Color(0x9E0E1422)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFAFFFFFF),
                                    Color(0xEEF8FAFF)
                                )
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = Color.Transparent,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(heroSurfaceBrush)
                            .border(
                                width = 1.dp,
                                brush = heroBorderBrush,
                                shape = RoundedCornerShape(24.dp)
                            )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            // 顶部徽章与加密状态标识
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AppIconBadge(
                                        icon = AppIcons.Cloud.CloudSync.outlined,
                                        tint = BrandBlue,
                                        size = IconBadgeSize.REGULAR
                                    )
                                    Spacer(modifier = Modifier.width(9.dp))
                                    Text(
                                        text = "云端代码漫游中枢",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                // 静态安全指示徽章
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(BrandBlue.copy(alpha = if (isDark) 0.20f else 0.10f))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(BrandBlue)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "AES-256 本地加密",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandBlue
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // 核心宣传标题与说明
                            Text(
                                text = "连接 GitHub",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                letterSpacing = (-0.3).sp
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "同步代码至 Gists 或专属仓库",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // 动态派生数据指标：统计当前代码库整体分布
                            // internalCount: 存储在 Room 沙盒数据库内的片段数
                            // diskCount: 关联至手机本地物理存储（SAF）的片段数
                            val totalCount = uiState.snippets.size
                            val internalCount = uiState.snippets.count { it.storageSource == "INTERNAL" }
                            val diskCount = uiState.snippets.count { it.storageSource == "LOCAL_DISK" }

                            // 3 联极光数据指标卡 (融合资产待上云、存储源分布与云端接入态)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // 卡片 1: 本地片段总数 (提示待漫游上云的整体规模)
                                CloudHeroMetricPill(
                                    title = "本地片段",
                                    value = totalCount.toString(),
                                    subText = "待上传",
                                    accentColor = BrandBlue,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
                                // 卡片 2: 存储源分布 (内部 Room 数据库与外部 SAF 磁盘目录)
                                CloudHeroMetricPill(
                                    title = "存储分布",
                                    value = "$internalCount · $diskCount",
                                    subText = "内部 · 磁盘",
                                    accentColor = BrandCyan,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
                                // 卡片 3: 云端接入状态 (明确当前未授权连通状态)
                                CloudHeroMetricPill(
                                    title = "云端备份",
                                    value = "未接入",
                                    subText = "需授权连接",
                                    accentColor = BrandAmber,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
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
                                        tint = BrandBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(
                                        text = "如何获取?",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = BrandBlue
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
                                        tint = BrandBlue,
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
                                shape = RoundedCornerShape(14.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = if (isDark) Color(0x33000000) else Color(0x0C0F172A),
                                    unfocusedContainerColor = if (isDark) Color(0x33000000) else Color(0x0C0F172A),
                                    focusedBorderColor = BrandBlue,
                                    unfocusedBorderColor = Color.Transparent,
                                    cursorColor = BrandBlue
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_git_token")
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // 🌟 旗舰级流光渐变长胶囊验证按钮 (电光蓝至霓虹青，带阻尼弹性)
                            // 动效与触感设计：
                            // 1. 采用 Brush.horizontalGradient 双色过渡，构建高饱和科技感质感。
                            // 2. bouncyClickable 弹性缩放（0.96f）配合 Xiaomi 17 CyberEngine X 轴马达 CONFIRM 触感，提供明确落手确认。
                            // 3. 异步鉴权态自动切换为 CircularProgressIndicator 转菊花并禁用重复点击，杜绝网络重发攻击。
                            val btnGradient = remember {
                                Brush.horizontalGradient(listOf(BrandBlue, Color(0xFF2563EB), BrandCyan))
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (tokenInput.isNotBlank() && !uiState.isTestingAuth) btnGradient else Brush.linearGradient(
                                            listOf(BrandBlue.copy(alpha = 0.35f), BrandBlue.copy(alpha = 0.35f))
                                        )
                                    )
                                    .bouncyClickable(
                                        enabled = tokenInput.isNotBlank() && !uiState.isTestingAuth,
                                        scaleDown = 0.96f,
                                        hapticStyle = HapticStyle.CONFIRM,
                                        onClick = {
                                            onTestAuth(tokenInput.trim())
                                        }
                                    )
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
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            "正在验证访问权限...",
                                            fontSize = 13.5.sp,
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                } else {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text("⚡", fontSize = 13.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "连接并验证 GitHub 身份",
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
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

                // 1. 顶部用户微名片卡片 (Profile Card - 升级微晶透光雾面)
                // 性能调优要点：
                // - 背景采用 remember 缓存的线性渐变与静态 Canvas 径向渐变，彻底避免每帧分配 Brush。
                // - 严禁挂载常驻无限脉冲动画，允许 Xiaomi 17 超级原色屏在用户阅读时顺利降频至 1Hz 节能。
                item {
                    val profileBorderBrush = remember(isDark) {
                        if (isDark) {
                            Brush.linearGradient(
                                colors = listOf(
                                    BrandEmerald.copy(alpha = 0.40f),
                                    Color.White.copy(alpha = 0.12f),
                                    Color.Transparent
                                ),
                                start = Offset.Zero,
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(
                                    Color.White,
                                    BrandEmerald.copy(alpha = 0.35f),
                                    Color(0xFFE2E8F0)
                                ),
                                start = Offset.Zero,
                                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                            )
                        }
                    }

                    val profileSurfaceBrush = remember(isDark) {
                        if (isDark) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xB8151D2A),
                                    Color(0x9E0E1422)
                                )
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFAFFFFFF),
                                    Color(0xEEF8FAFF)
                                )
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.Transparent,
                        shadowElevation = 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(profileSurfaceBrush)
                            .border(
                                width = 1.dp,
                                brush = profileBorderBrush,
                                shape = RoundedCornerShape(20.dp)
                            )
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // 弥散微光背景
                            // 🚀 零 GC：渐变着色器经 drawWithCache 缓存复用，杜绝每帧重绘分配 Brush 与 List
                            Canvas(
                                modifier = Modifier
                                    .matchParentSize()
                                    .align(Alignment.TopEnd)
                                    .drawWithCache {
                                        val glowBrush = Brush.radialGradient(
                                            colors = listOf(
                                                BrandEmerald.copy(alpha = 0.12f),
                                                Color.Transparent
                                            ),
                                            center = Offset(size.width * 0.95f, size.height * 0.15f),
                                            radius = size.width * 0.75f
                                        )
                                        onDrawBehind {
                                            drawCircle(brush = glowBrush)
                                        }
                                    }
                            ) {
                            }

                            // 垂直线性内容层：确保用户信息与三联卡片上下分离，绝不重叠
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
                                        // 用户微晶头像徽章
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .shadow(3.dp, RoundedCornerShape(13.dp))
                                                .clip(RoundedCornerShape(13.dp))
                                                .background(BrandBlue),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = uiState.gitConfig.username.take(2).uppercase().ifBlank { "GH" },
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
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
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(34.dp)
                                            .bouncyPress(scaleDown = 0.92f)
                                    ) {
                                        Text(
                                            "断开",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // 2. 🌟 已连接态 Git 实时状态监控三联卡片 (闭环自适应状态机)
                                // 状态流转规则：
                                // - syncedCount: 远端与本地 SHA/版本完全一致的代码片段总数。
                                // - pendingCount: 包含本地新建未推送(LOCAL_ONLY)、修改待提交(MODIFIED)以及失败待重试(ERROR)。
                                // - remoteGistDisplay: 聚合本地已绑定 Gist ID 与远端 API 返回的公开 Gist 数量。
                                val syncedCount = uiState.snippets.count { it.gitSyncStatus == "SYNCED" }
                                val errorCount = uiState.snippets.count { it.gitSyncStatus == "ERROR" }
                                val pendingDeletionsCount = uiState.pendingDeletions.size
                                val pendingCount = uiState.snippets.count {
                                    it.gitSyncStatus == "MODIFIED" || it.gitSyncStatus == "LOCAL_ONLY" || it.gitSyncStatus == "ERROR"
                                } + pendingDeletionsCount
                                val gistCount = uiState.snippets.count { !it.gitGistId.isNullOrBlank() }
                                val remoteGistDisplay =
                                    if (gistCount > 0) gistCount.toString() else uiState.gitConfig.publicGistsCount.toString()

                                // 动态语义派生：
                                // 必须同时满足无待推送(pendingCount==0)、无异常(errorCount==0)且至少存在1个已同步片段时才呈现“版本已对齐”，
                                // 彻底消灭空仓库或断网误判下的“虚假对齐”问题。
                                val isFullyAligned = pendingCount == 0 && errorCount == 0 && syncedCount > 0
                                val syncedSubText = when {
                                    isFullyAligned -> "版本已对齐"
                                    errorCount > 0 -> "存在同步异常"
                                    pendingCount > 0 -> "本地有未推送"
                                    else -> "等待同步"
                                }
                                val syncedAccentColor = if (isFullyAligned) BrandEmerald else BrandBlue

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

                                // 智能卡片 3 模式自适应：仓库模式下呈现绑定仓库与分支状态，Gist 模式下展示云端片段池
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
                                val metric3AccentColor = if (isRepoMode) BrandEmerald else BrandBlue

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
                item {
                    Button(
                        onClick = onSyncAll,
                        enabled = !uiState.isSyncing,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .shadow(
                                elevation = if (!uiState.isSyncing) 4.dp else 0.dp,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .testTag("btn_sync_all_now")
                    ) {
                        if (uiState.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.2.dp
                            )
                            Spacer(modifier = Modifier.width(9.dp))
                            Text(
                                text = "正在同步代码库...",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                imageVector = AppIcons.Cloud.CloudSync.outlined,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "立即双向同步 (Push & Pull)",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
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
                                                        .height(32.dp)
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
                                                    .height(36.dp)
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
                                modifier = Modifier.height(28.dp).testTag("btn_clear_sync_history")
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
            // 1. 本地代码总线微晶状态中枢卡片 (对标 Cloud Profile/Hero 设计规范)
            // 采用 BrandCyan 霓虹青广色域迎光渐变与高透明度暗夜雾面玻璃
            item {
                val heroBorderBrush = remember(isDark) {
                    if (isDark) {
                        Brush.linearGradient(
                            colors = listOf(
                                BrandCyan.copy(alpha = 0.40f),
                                Color.White.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            start = Offset.Zero,
                            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                        )
                    } else {
                        Brush.linearGradient(
                            colors = listOf(
                                Color.White,
                                BrandCyan.copy(alpha = 0.40f),
                                Color(0xFFE2E8F0)
                            ),
                            start = Offset.Zero,
                            end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
                        )
                    }
                }

                val heroSurfaceBrush = remember(isDark) {
                    if (isDark) {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xB8151D2A),
                                Color(0x9E0E1422)
                            )
                        )
                    } else {
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFAFFFFFF),
                                Color(0xEEF8FAFF)
                            )
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.Transparent,
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(heroSurfaceBrush)
                        .border(
                            width = 1.dp,
                            brush = heroBorderBrush,
                            shape = RoundedCornerShape(20.dp)
                        )
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // 弥散微光背景 (BrandCyan 广色域流光)
                        // 🚀 零 GC：渐变着色器经 drawWithCache 缓存复用，杜绝每帧重绘分配 Brush 与 List
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .align(Alignment.TopEnd)
                                .drawWithCache {
                                    val glowBrush = Brush.radialGradient(
                                        colors = listOf(
                                            BrandCyan.copy(alpha = 0.14f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.95f, size.height * 0.15f),
                                        radius = size.width * 0.75f
                                    )
                                    onDrawBehind {
                                        drawCircle(brush = glowBrush)
                                    }
                                }
                        ) {
                        }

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
                                    // 微晶文件夹徽标
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .shadow(3.dp, RoundedCornerShape(13.dp))
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(BrandCyan),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Settings.Folder.outlined,
                                            contentDescription = null,
                                            tint = Color.White,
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

                    // 未绑定时的轻量引导行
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
                    }
                }
            }

            // 3. 危险专区 (安全隔离)
            // 工业级防护设计：
            // - 采用独立 DangerGroupCard 红色轮廓容器，与普通设置项形成鲜明视觉警示隔离。
            // - 解除本地绑定仅撤销 SAF 目录授权并切回内置 Room 模式，绝不会触碰或删除物理存储中的已有代码。
            if (hasLocalFolder) {
                item {
                    SettingSectionHeader(title = "危险专区 (安全隔离)")

                    DangerGroupCard(isDarkTheme = isDark) {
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
 * 时间轴样式的单行同步事件记录项
 * 设计要点：
 * 1. 语义化状态映射：根据 log.status 与 log.action 动态决策图标和主题强调色（成功/上传采用 Emerald、拉取采用 Blue、失败/删除采用 Rose、中立采用 Amber）。
 * 2. 交互细节：轻触条目触发 Xiaomi 17 CyberEngine X 轴马达 `subtle()` 微震感，支持在折叠（2 行省略）与全量展开之间切换。
 * 3. 排版美感：左侧微晶徽章作为时间轴节拍点，右侧为 Monospace 时间与操作类型标签，对齐现代化 Git 审计流。
 *
 * @param log 单条同步审计记录实体，包含时间戳、动作类别、执行状态与详细摘要
 * @param isLast 当前项是否为列表末尾，用于控制时间轴竖向连接分割线是否显示
 */
@Composable
private fun SyncTimelineRow(
    log: SyncHistoryEntity,
    isLast: Boolean
) {
    val haptics = rememberAppHaptics()
    var isExpanded by remember { mutableStateOf(false) }

    val formattedTime = remember(log.timestamp) {
        val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
        sdf.format(Date(log.timestamp))
    }

    // 动态色彩与图标决策矩阵
    val (statusColor, statusIcon) = when {
        log.status == "FAILED" -> Pair(BrandRose, AppIcons.Cloud.Error.outlined)
        log.action == "AUTO_DELETE" -> Pair(BrandRose, AppIcons.Action.DeleteSweep.outlined)
        log.action == "AUTO_PUSH" -> Pair(BrandEmerald, AppIcons.Cloud.Upload.outlined)
        log.message.contains("拉取") && !log.message.contains("上传") -> Pair(
            BrandBlue,
            AppIcons.Cloud.Download.outlined
        )

        log.message.contains("上传") && !log.message.contains("拉取") -> Pair(
            BrandEmerald,
            AppIcons.Cloud.Upload.outlined
        )

        log.status == "SUCCESS" -> Pair(BrandEmerald, AppIcons.Cloud.CheckCircle.outlined)
        else -> Pair(BrandAmber, AppIcons.Cloud.CloudSync.outlined)
    }

    // 动作类型本地化语义转换
    val actionLabel = when (log.action) {
        "SYNC_ALL" -> "全量同步"
        "AUTO_PUSH" -> "自动推送"
        "AUTO_DELETE" -> "远端清理"
        "TEST_AUTH" -> "连接认证"
        "VERIFY_REPO" -> "仓库校验"
        "CREATE_REPO" -> "新建仓库"
        else -> log.action
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.subtle()
                isExpanded = !isExpanded
            }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 时间轴节点微晶徽章
        AppIconBadge(
            icon = statusIcon,
            tint = statusColor,
            size = IconBadgeSize.SMALL
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.message,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "$formattedTime · $actionLabel",
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

/**
 * 具有 45° 迎光切边与极光弥散柔光的云端中枢指标小卡片 (深度对标图 1 GlowMetricItem)
 * 核心特性：
 * 1. 动态双层渐变：外框采用 45° 迎光线性渐变，背景采用微晶半透明垂直渐变，暗夜模式下贴合 PureOledBlack 纯黑关断像素。
 * 2. 动态字号自适应算法 (numFontSize)：针对长数字/长文本自动递减字号（20sp -> 15sp -> 13.5sp -> 12.5sp -> 11sp），
 *    严格杜绝因屏幕尺寸或大字号无节制溢出导致的内容截断，契合 Xiaomi 17 全等深超窄边框人机交互规范。
 *
 * @param title 卡片顶部次要分类标题（如“已同步远端”、“存储分布”）
 * @param value 主数值内容或状态描述文本，采用 Monospace 字体对齐
 * @param subText 底部语义说明（如“版本已对齐”、“内部 · 磁盘”）
 * @param accentColor 主题强调色（用于数值文字与渐变边缘辉光）
 * @param isDark 当前深浅模式标志
 * @param modifier 外部排版修饰符（通常使用 weight(1f) 实现等宽弹性均分）
 */
@Composable
private fun CloudHeroMetricPill(
    title: String,
    value: String,
    subText: String,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isClickable: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val borderBrush = remember(isDark, accentColor) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.40f),
                    Color.White.copy(alpha = 0.12f),
                    Color.Transparent
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White,
                    accentColor.copy(alpha = 0.45f),
                    Color(0xFFE2E8F0)
                ),
                start = Offset.Zero,
                end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    val itemBgBrush = remember(isDark, accentColor) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.15f),
                    Color(0x9E0E1422)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.08f),
                    Color.White.copy(alpha = 0.90f)
                )
            )
        }
    }

    // 动态字号计算规则：字符越长字号越紧凑，避免折行破坏单行指标美感
    val numFontSize = when {
        value.length > 10 -> 11.sp
        value.length > 6 -> 12.5.sp
        value.length > 4 -> 13.5.sp
        value.length > 2 -> 15.sp
        else -> 20.sp
    }

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(itemBgBrush)
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(16.dp)
            )
            .then(
                if (isClickable && onClick != null) {
                    Modifier.bouncyClickable(
                        hapticStyle = HapticStyle.TICK,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isClickable) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = AppIcons.Action.Forward,
                        contentDescription = "查看明细",
                        tint = accentColor.copy(alpha = 0.7f),
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = numFontSize,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor.copy(alpha = 0.85f),
                fontSize = 9.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
private fun SyncInspectModalBottomSheet(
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

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = if (isDarkTheme) PureOledBlack else MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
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
                        .size(width = 40.dp, height = 4.5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                )
            }
        },
        scrimColor = if (isDarkTheme) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.35f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(sheetContentHeight)
                .padding(horizontal = 18.dp)
        ) {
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

            // 4. 底部快捷操作条 (固定 48.dp 高度容器，无论切换到哪个 Tab 视觉绝对锚定)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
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
                        modifier = Modifier.fillMaxSize()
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
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text("完成并关闭", fontWeight = FontWeight.Medium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(navBarBottom + 16.dp))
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

    val itemBg = if (isDarkTheme) Color(0xFF141923) else Color(0xFFF8FAFC)
    val itemBorder = if (isDarkTheme) Color.White.copy(alpha = 0.08f) else Color(0xFFE2E8F0)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = itemBg,
        border = androidx.compose.foundation.BorderStroke(1.dp, itemBorder),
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

/**
 * 远端提交变更感知卡片 (Remote Commit Sensor Card)
 *
 * 【设计哲学与工程指标】
 * 1. 0 消耗轻量探针：对接 ETag (If-None-Match) 304 缓存体系，本地与云端代码仓库感知开销降至最低。
 * 2. 差异化状态反馈：
 *    - BEHIND: 存在未拉取的远端提交，以 BrandBlue / BrandCyan 科技感渐变边框高亮，呈现 Commit 摘要与作者，提供【立即拉取】动作；
 *    - UP_TO_DATE: 已与云端 HEAD 保持一致，呈现翠绿色稳态微标，并展示短 SHA 与防重刷新的快速感知入口；
 *    - CHECKING: 静默探测中，以微小进度环平滑过渡；
 *    - OFFLINE / EMPTY_REPO / IDLE: 友好降级兜底。
 * 3. Xiaomi 17 屏幕工效学：
 *    - 纯黑与深暗色适配、避免常驻无限高刷动画以允许 LTPO 降频、触摸回弹阻尼 [bouncyClickable]。
 *
 * @param uiState 全局 UI 状态，获取远端感知状态、最新 Commit 实体及同步运行锁
 * @param isDark 当前是否处于暗夜深色主题
 * @param onCheck 触发手动探针检查回调
 * @param onPull 触发单向拉取远端变更回调
 * @param modifier 外部修饰符
 */
@Composable
private fun RemoteCommitSensorCard(
    uiState: SnippetUiState,
    isDark: Boolean,
    onCheck: () -> Unit,
    onPull: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = uiState.remoteCheckStatus
    val hasUpdate = uiState.hasRemoteUpdate
    val commit = uiState.latestRemoteCommit

    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface

    // 动态边界描边与渐变画笔
    val cardBorderBrush = remember(status, hasUpdate, isDark) {
        when {
            hasUpdate || status == RemoteCheckStatus.BEHIND -> Brush.horizontalGradient(
                listOf(
                    BrandBlue.copy(alpha = if (isDark) 0.8f else 0.6f),
                    BrandCyan.copy(alpha = if (isDark) 0.5f else 0.4f),
                    Color.Transparent
                )
            )
            status == RemoteCheckStatus.UP_TO_DATE -> Brush.horizontalGradient(
                listOf(
                    BrandEmerald.copy(alpha = if (isDark) 0.5f else 0.4f),
                    Color.Transparent
                )
            )
            else -> Brush.horizontalGradient(
                listOf(
                    if (isDark) Color.White.copy(alpha = 0.15f) else Color.Black.copy(alpha = 0.08f),
                    Color.Transparent
                )
            )
        }
    }

    val cardBackground = remember(status, hasUpdate, isDark, surfaceVariant) {
        when {
            hasUpdate || status == RemoteCheckStatus.BEHIND -> {
                if (isDark) Color(0xFF131E2F).copy(alpha = 0.85f) else Color(0xFFF0F7FF)
            }
            status == RemoteCheckStatus.UP_TO_DATE -> {
                if (isDark) Color(0xFF10231D).copy(alpha = 0.70f) else Color(0xFFF0FDF4)
            }
            else -> {
                if (isDark) Color(0xFF16161A).copy(alpha = 0.70f) else surfaceVariant.copy(alpha = 0.35f)
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = cardBackground,
        border = androidx.compose.foundation.BorderStroke(1.dp, cardBorderBrush),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // 顶部状态行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    when {
                        status == RemoteCheckStatus.CHECKING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = BrandBlue
                            )
                            Text(
                                text = "正在探测云端仓库变更...",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color(0xFF93C5FD) else BrandBlue
                            )
                        }
                        hasUpdate || status == RemoteCheckStatus.BEHIND -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BrandBlue)
                            )
                            Text(
                                text = "云端发现新提交",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFF93C5FD) else BrandBlue
                            )
                        }
                        status == RemoteCheckStatus.UP_TO_DATE -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BrandEmerald)
                            )
                            Text(
                                text = "已与云端 HEAD 保持一致",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color(0xFF6EE7B7) else BrandEmerald
                            )
                        }
                        status == RemoteCheckStatus.EMPTY_REPO -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BrandAmber)
                            )
                            Text(
                                text = "云端为空仓库（尚未初始化提交）",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (isDark) Color(0xFFFCD34D) else BrandAmber
                            )
                        }
                        status == RemoteCheckStatus.ERROR -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(onSurfaceVariant)
                            )
                            Text(
                                text = "网络或鉴权异常，无法感知更新",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = onSurfaceVariant
                            )
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(onSurfaceVariant.copy(alpha = 0.5f))
                            )
                            Text(
                                text = "云端变更感知探针",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = onSurfaceVariant
                            )
                        }
                    }
                }

                // 右侧快速感知刷新按钮
                IconButton(
                    onClick = onCheck,
                    enabled = status != RemoteCheckStatus.CHECKING && !uiState.isSyncing,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Refresh.outlined,
                        contentDescription = "检查更新",
                        tint = if (status == RemoteCheckStatus.CHECKING || uiState.isSyncing) {
                            onSurfaceVariant.copy(alpha = 0.4f)
                        } else {
                            primaryColor
                        },
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // 中间详细内容展示：有新更新且含有 commit 摘要
            if (hasUpdate && commit != null) {
                Spacer(modifier = Modifier.height(10.dp))
                // 提交信息
                Text(
                    text = commit.message,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                // 提交元数据（作者、相对时间、短SHA）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = commit.authorName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = onSurfaceVariant
                    )
                    Text(
                        text = "•",
                        fontSize = 11.sp,
                        color = onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Text(
                        text = commit.relativeTime,
                        fontSize = 11.5.sp,
                        color = onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    // 短 SHA 微晶药丸标签
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = commit.shaShort,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 操作按钮：立即拉取
                Button(
                    onClick = onPull,
                    enabled = !uiState.isSyncing && status != RemoteCheckStatus.CHECKING,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrandBlue,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Cloud.Download.outlined,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "立即拉取云端最新提交",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (status == RemoteCheckStatus.UP_TO_DATE && commit != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "最新提交: ${commit.message.take(28)}...",
                        fontSize = 11.5.sp,
                        color = onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = commit.shaShort,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            } else if (status == RemoteCheckStatus.IDLE) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "轻量探针已就绪，点击右上角刷新可快速感知云端是否有新代码",
                    fontSize = 11.5.sp,
                    color = onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}


