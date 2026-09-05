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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudQueue
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Key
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
    onDisconnect: () -> Unit = {}
) {
    var tokenInput by remember(uiState.gitConfig.token) { mutableStateOf(uiState.gitConfig.token) }
    var isTokenVisible by remember { mutableStateOf(false) }
    var showTokenHelpDialog by remember { mutableStateOf(false) }
    var showDisconnectDialog by remember { mutableStateOf(false) }

    var repoNameInput by remember(uiState.gitConfig.repoName) { mutableStateOf(uiState.gitConfig.repoName) }
    var branchInput by remember(uiState.gitConfig.branch) { mutableStateOf(uiState.gitConfig.branch) }

    val formattedLastSync = remember(uiState.gitConfig.lastSyncTime) {
        if (uiState.gitConfig.lastSyncTime > 0) {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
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
                Column {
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

                // 右上角上次同步轻提示
                Text(
                    text = if (isConnected) "上次: $formattedLastSync" else "未连接",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    fontFamily = FontFamily.Monospace
                )
            }
        }

        // =========================================================================
        // 分支 A：未连接状态 (Onboarding Hero 引导向导态)
        // =========================================================================
        if (!isConnected) {
            // 1. 居中气场 Hero 区域
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // 右上角微弱呼吸弥散柔光
                        Canvas(
                            modifier = Modifier
                                .size(160.dp)
                                .align(Alignment.TopEnd)
                        ) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        BrandBlue.copy(alpha = 0.12f),
                                        Color.Transparent
                                    ),
                                    center = Offset(size.width * 0.8f, size.height * 0.2f),
                                    radius = size.width * 0.8f
                                )
                            )
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // 3D 微晶云朵图标
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(BrandBlue.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CloudQueue,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "连接 GitHub，解锁云端同步",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "代码片段双向备份至 Gists 或专属仓库，多端同步更从容",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 2. Token 录入与认证主卡片
            item {
                SettingGroupCard {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Personal Access Token",
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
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
                                    fontWeight = FontWeight.Medium,
                                    color = BrandBlue
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Token 输入槽
                        OutlinedTextField(
                            value = tokenInput,
                            onValueChange = { tokenInput = it },
                            placeholder = {
                                Text(
                                    "粘贴 ghp_ 开头的 Personal Access Token",
                                    fontSize = 12.5.sp,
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
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = fieldBgColor,
                                unfocusedContainerColor = fieldBgColor,
                                focusedBorderColor = BrandBlue,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = BrandBlue
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_git_token")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // 连接并验证主按钮
                        Button(
                            onClick = { onTestAuth(tokenInput.trim()) },
                            enabled = tokenInput.isNotBlank() && !uiState.isTestingAuth,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = BrandBlue,
                                contentColor = Color.White,
                                disabledContainerColor = BrandBlue.copy(alpha = 0.35f),
                                disabledContentColor = Color.White.copy(alpha = 0.6f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .shadow(
                                    elevation = if (tokenInput.isNotBlank()) 3.dp else 0.dp,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .testTag("btn_test_git_auth")
                        ) {
                            if (uiState.isTestingAuth) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("正在验证访问权限...", fontSize = 13.5.sp)
                            } else {
                                Text("连接并验证", fontSize = 14.sp, fontWeight = FontWeight.Bold)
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
            // =========================================================================
            // 分支 B：已连接状态 (Dashboard Console 仪表盘管理态)
            // =========================================================================

            // 1. 顶部用户微名片卡片 (Profile Card)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        BrandEmerald.copy(alpha = 0.25f)
                    ),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // 弥散微光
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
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

                        // 仓库模式下联动展开表单项
                        AnimatedVisibility(
                            visible = uiState.gitConfig.targetType == GitTargetType.GITHUB_REPO,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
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
                                        onValueChange = {
                                            repoNameInput = it
                                            onUpdateConfig(uiState.gitConfig.copy(repoName = it))
                                        },
                                        placeholder = { Text("snippet-studio-vault", fontSize = 12.5.sp) },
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
                                        onValueChange = {
                                            branchInput = it
                                            onUpdateConfig(uiState.gitConfig.copy(branch = it))
                                        },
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
                            }
                        }
                    }

                    SettingDivider(insetStart = 16.dp)

                    // 默认私有 (Secret Gist) 开关
                    SettingSwitchRow(
                        title = "默认私有 (Secret Gist)",
                        subtitle = "新建 Gist 时设为私密，仅有链接者可访问",
                        checked = uiState.gitConfig.isPrivateGist,
                        onCheckedChange = {
                            onUpdateConfig(uiState.gitConfig.copy(isPrivateGist = it))
                        }
                    )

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
                SettingSectionHeader(title = "同步日志与历史")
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
                    SettingGroupCard {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            uiState.syncHistory.forEachIndexed { index, log ->
                                SyncTimelineRow(
                                    log = log,
                                    isLast = index == uiState.syncHistory.lastIndex
                                )
                                if (index < uiState.syncHistory.lastIndex) {
                                    SettingDivider(insetStart = 48.dp)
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
    val formattedTime = remember(log.timestamp) {
        val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
        sdf.format(Date(log.timestamp))
    }

    val (statusColor, statusIcon) = when (log.status) {
        "SUCCESS" -> Pair(BrandEmerald, Icons.Default.CheckCircle)
        "FAILED" -> Pair(BrandRose, Icons.Default.Error)
        else -> Pair(BrandAmber, Icons.Default.Sync)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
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
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "$formattedTime · ${log.action}",
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}
