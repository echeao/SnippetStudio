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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.AltRoute
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.components.SettingDivider
import com.example.ui.components.SettingGroupCard
import com.example.ui.components.SettingSectionHeader
import com.example.ui.components.SettingSwitchRow
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import com.example.ui.viewmodel.SnippetUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Git 同步与备份中心 (GitSyncTab)
 * 采用状态驱动（State-Driven）双态设计架构：
 * 1. 未连接态 (Onboarding)：聚焦凭证录入、权限指引与安全背书，下层策略预览置灰；
 * 2. 已连接态 (Dashboard)：顶部用户微名片 + 立即同步大按钮 + 动态策略配置 + 时间轴事件日志。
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
    onClearSyncHistory: () -> Unit = {}
) {
    val haptics = rememberAppHaptics()
    var isSyncHistoryExpanded by remember { mutableStateOf(false) }
    var tokenInput by remember(uiState.gitConfig.token) { mutableStateOf(uiState.gitConfig.token) }
    var isTokenVisible by remember { mutableStateOf(false) }
    var showTokenHelpDialog by remember { mutableStateOf(false) }
    var showDisconnectDialog by remember { mutableStateOf(false) }

    var repoNameInput by remember(uiState.gitConfig.repoName) { mutableStateOf(uiState.gitConfig.repoName) }
    var branchInput by remember(uiState.gitConfig.branch) { mutableStateOf(uiState.gitConfig.branch) }

    // 仓库是否处于手动编辑态：若已校验通过则默认锁定，否则默认展开编辑
    var isEditingRepo by remember(uiState.gitConfig.isRepoVerified) {
        mutableStateOf(!uiState.gitConfig.isRepoVerified)
    }
    var isVerifyingRepo by remember { mutableStateOf(false) }
    var showCreateRepoDialog by remember { mutableStateOf(false) }
    var createRepoTargetName by remember { mutableStateOf("") }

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

    // Token 获取向导弹窗
    if (showTokenHelpDialog) {
        AlertDialog(
            onDismissRequest = { showTokenHelpDialog = false },
            title = { Text("如何获取 GitHub Token？", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. 登录 GitHub 网页端，点击右上角头像进入 Settings。", fontSize = 13.sp)
                    Text("2. 左侧最下方进入 Developer Settings -> Personal access tokens -> Tokens (classic)。", fontSize = 13.sp)
                    Text("3. 点击 Generate new token，勾选以下核心权限：", fontSize = 13.sp)
                    Text("   • gist (用于同步代码片段至 Gists)", fontSize = 12.5.sp, color = BrandBlue, fontWeight = FontWeight.SemiBold)
                    Text("   • repo (若需同步至独立 GitHub 代码仓库)", fontSize = 12.5.sp, color = BrandBlue, fontWeight = FontWeight.SemiBold)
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

    // 断开连接二次确认弹窗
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

    // 远程仓库不存在时，一键新建并绑定弹窗向导
    if (showCreateRepoDialog) {
        AlertDialog(
            onDismissRequest = { showCreateRepoDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Add,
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

    val isConnected = uiState.gitConfig.isAuthenticated

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_git_sync"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = statusBarTop + 20.dp,
            bottom = navBarBottom + 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 顶部精练标题栏
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                ) {
                    Text(
                        text = "Git 同步中心",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "双向同步代码片段至 GitHub Gists 或 Repository",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 右上角上次同步微晶胶囊 (防挤压防折行)
                if (isConnected && formattedLastSync.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.35f else 0.55f),
                        modifier = Modifier.border(
                            width = 0.8.dp,
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(8.dp)
                        )
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "上次同步",
                                fontSize = 9.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                            Text(
                                text = formattedLastSync,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                } else if (!isConnected) {
                    Text(
                        text = "未连接",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        // =========================================================================
        // 分支 A：未连接状态 (Onboarding Hero 引导向导态)
        // =========================================================================
        if (!isConnected) {
            // 1. 旗舰级云端漫游中枢 Hero 区域 (深度对标图 1 数据洞察设计规范)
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
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(BrandBlue.copy(alpha = 0.85f), BrandCyan)
                                            )
                                        )
                                        .border(
                                            width = 0.8.dp,
                                            brush = Brush.linearGradient(
                                                colors = listOf(Color.White.copy(alpha = 0.6f), Color.Transparent)
                                            ),
                                            shape = RoundedCornerShape(10.dp)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudSync,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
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
                            text = "连接 GitHub，解锁多端代码自由",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            letterSpacing = (-0.3).sp
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "双向漫游同步代码片段至 Gists 或专属仓库，碎片灵感永不丢失",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        val totalCount = uiState.snippets.size
                        val internalCount = uiState.snippets.count { it.storageSource == "INTERNAL" }
                        val diskCount = uiState.snippets.count { it.storageSource == "LOCAL_DISK" }

                        // 3 联极光数据指标卡 (方案一与三融合：融合资产待上云、存储源分布与云端接入态)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 卡片 1: 本地片段总数
                            CloudHeroMetricPill(
                                title = "本地片段",
                                value = totalCount.toString(),
                                subText = "待漫游上云",
                                accentColor = BrandBlue,
                                isDark = isDark,
                                modifier = Modifier.weight(1f)
                            )
                            // 卡片 2: 存储源分布
                            CloudHeroMetricPill(
                                title = "存储分布",
                                value = "$internalCount · $diskCount",
                                subText = "内部 · 磁盘",
                                accentColor = BrandCyan,
                                isDark = isDark,
                                modifier = Modifier.weight(1f)
                            )
                            // 卡片 3: 云端接入状态
                            CloudHeroMetricPill(
                                title = "云端备份",
                                value = "未接入",
                                subText = "需鉴权授权",
                                accentColor = BrandAmber,
                                isDark = isDark,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 2. Token 录入与认证主微晶卡片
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
                                    imageVector = Icons.AutoMirrored.Filled.HelpOutline,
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
                                    imageVector = Icons.Default.Key,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            trailingIcon = {
                                IconButton(onClick = { isTokenVisible = !isTokenVisible }) {
                                    Icon(
                                        imageVector = if (isTokenVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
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
                        val btnGradient = remember {
                            Brush.horizontalGradient(listOf(BrandBlue, Color(0xFF2563EB), BrandCyan))
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (tokenInput.isNotBlank() && !uiState.isTestingAuth) btnGradient else Brush.linearGradient(listOf(BrandBlue.copy(alpha = 0.35f), BrandBlue.copy(alpha = 0.35f)))
                                )
                                .clickable(
                                    enabled = tokenInput.isNotBlank() && !uiState.isTestingAuth,
                                    onClick = {
                                        haptics.confirm()
                                        onTestAuth(tokenInput.trim())
                                    }
                                )
                                .bouncyPress(scaleDown = 0.96f)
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
                                    Text("正在验证访问权限...", fontSize = 13.5.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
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

                        // 底部安全背书微文案
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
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
            // 1. 顶部用户微名片卡片 (Profile Card - 升级微晶透光雾面)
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
                        Canvas(
                            modifier = Modifier
                                .matchParentSize()
                                .align(Alignment.TopEnd)
                        ) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        BrandEmerald.copy(alpha = 0.12f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.95f, size.height * 0.15f),
                                    radius = size.width * 0.75f
                                )
                            )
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
                                    Text("断开", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }

                            // 2. 🌟 已连接态 Git 实时状态监控三联卡片 (闭环自适应状态机)
                            val syncedCount = uiState.snippets.count { it.gitSyncStatus == "SYNCED" }
                            val errorCount = uiState.snippets.count { it.gitSyncStatus == "ERROR" }
                            val pendingCount = uiState.snippets.count {
                                it.gitSyncStatus == "MODIFIED" || it.gitSyncStatus == "LOCAL_ONLY" || it.gitSyncStatus == "ERROR"
                            }
                            val gistCount = uiState.snippets.count { !it.gitGistId.isNullOrBlank() }
                            val remoteGistDisplay = if (gistCount > 0) gistCount.toString() else uiState.gitConfig.publicGistsCount.toString()

                            // 动态语义派生：彻底消灭“虚假版本已对齐”硬编码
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

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // 卡片 1: 已同步远端
                                CloudHeroMetricPill(
                                    title = "已同步远端",
                                    value = syncedCount.toString(),
                                    subText = syncedSubText,
                                    accentColor = syncedAccentColor,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
                                // 卡片 2: 待推送变更
                                CloudHeroMetricPill(
                                    title = "待推送变更",
                                    value = pendingCount.toString(),
                                    subText = pendingSubText,
                                    accentColor = pendingAccentColor,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
                                // 卡片 3: 云端 Gists
                                CloudHeroMetricPill(
                                    title = "云端 Gists",
                                    value = remoteGistDisplay,
                                    subText = "双向漫游",
                                    accentColor = BrandBlue,
                                    isDark = isDark,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // 2. 核心高频动作：立即双向同步大按钮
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
                            imageVector = Icons.Default.CloudSync,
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
            item {
                SettingSectionHeader(title = "同步策略")

                SettingGroupCard {
                    // 目标模式选择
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
                                                        imageVector = Icons.Default.Folder,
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
                                                        imageVector = Icons.AutoMirrored.Filled.AltRoute,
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
                                                    imageVector = Icons.Default.Edit,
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
                                                    imageVector = Icons.Default.Folder,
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

                                    // 分支名输入槽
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
                                                    imageVector = Icons.AutoMirrored.Filled.AltRoute,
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

                                    // 操作按钮行：取消与检测并绑定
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
                                                Text("取消", fontSize = 12.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                        }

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
                                                        if (err is NoSuchElementException || err.message?.contains("404") == true || err.message?.contains("不存在") == true) {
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
                                                    imageVector = Icons.Default.CheckCircle,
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
                                imageVector = Icons.Default.DeleteSweep,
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
                item {
                    SettingGroupCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudQueue,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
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
                                            imageVector = if (isSyncHistoryExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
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
    }
}

/**
 * 时间轴样式的单行同步事件记录项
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

    val (statusColor, statusIcon) = when {
        log.status == "FAILED" -> Pair(BrandRose, Icons.Default.Error)
        log.action == "AUTO_DELETE" -> Pair(BrandRose, Icons.Default.DeleteSweep)
        log.action == "AUTO_PUSH" -> Pair(BrandEmerald, Icons.Default.CloudUpload)
        log.message.contains("拉取") && !log.message.contains("上传") -> Pair(BrandBlue, Icons.Default.CloudDownload)
        log.message.contains("上传") && !log.message.contains("拉取") -> Pair(BrandEmerald, Icons.Default.CloudUpload)
        log.status == "SUCCESS" -> Pair(BrandEmerald, Icons.Default.CheckCircle)
        else -> Pair(BrandAmber, Icons.Default.Sync)
    }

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
        // 时间轴节点微图标
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(statusColor.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = statusIcon,
                contentDescription = log.status,
                tint = statusColor,
                modifier = Modifier.size(15.dp)
            )
        }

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
 */
@Composable
private fun CloudHeroMetricPill(
    title: String,
    value: String,
    subText: String,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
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

    val numFontSize = if (value.length > 4) 13.5.sp else if (value.length > 2) 15.sp else 20.sp

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(itemBgBrush)
            .border(
                width = 1.dp,
                brush = borderBrush,
                shape = RoundedCornerShape(16.dp)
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
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                fontSize = 10.sp,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                fontSize = numFontSize,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor.copy(alpha = 0.85f),
                fontSize = 9.sp,
                maxLines = 1
            )
        }
    }
}
