package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppThemeMode
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.ui.components.AppSegmentedControl
import com.example.ui.components.SettingDivider
import com.example.ui.components.SettingGroupCard
import com.example.ui.components.SettingRowItem
import com.example.ui.components.SettingSectionHeader
import com.example.ui.components.SettingSwitchRow
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandRose
import androidx.compose.material.icons.filled.SaveAlt
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.viewmodel.SnippetUiState

/**
 * 设置与偏好设置主页面 (SettingsTab)
 * 采用遵循 iOS/HyperOS 规范的 Grouped Inset List 分组内嵌列表结构，
 * 将零散繁杂的单卡片收敛为清晰的“外观”与“数据与存储”两大语义组，
 * 主题切换收纳为底部 Sheet 弹窗，大幅提升视觉精致感与操作从容度。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onToggleThemeMode: () -> Unit,
    onSetAppThemeMode: (AppThemeMode) -> Unit,
    onUpdateTheme: (CodeThemeType) -> Unit,
    onLocalFolderSelected: (Uri, String) -> Unit = { _, _ -> },
    onToggleLocalFolderEnabled: () -> Unit = {},
    onScanLocalFolder: () -> Unit = {},
    onUnlinkLocalFolder: () -> Unit = {},
    onExportAllToLocalFolder: () -> Unit = {},
    onClearAllData: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showClearDialog by remember { mutableStateOf(false) }
    var showUnlinkDialog by remember { mutableStateOf(false) }
    var showThemeSheet by remember { mutableStateOf(false) }
    val themeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // SAF 手机本地文件夹选择器 Launcher
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            val docFile = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, uri)
            val displayName = docFile?.name ?: "本地文件夹"
            onLocalFolderSelected(uri, displayName)
        }
    }

    // 清空数据破坏性操作防穿帮二次确认弹窗
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("确定清空所有数据？", fontWeight = FontWeight.Bold) },
            text = { Text("此操作将删除所有本地代码片段及同步日志记录，且无法撤销。请确保已备份重要数据。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDialog = false
                        onClearAllData()
                    }
                ) {
                    Text("全部清空", color = BrandRose, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    // 解除本地文件夹绑定确认弹窗
    if (showUnlinkDialog) {
        AlertDialog(
            onDismissRequest = { showUnlinkDialog = false },
            title = { Text("解除本地文件夹绑定？", fontWeight = FontWeight.Bold) },
            text = { Text("解除后将不再自动扫描或同步该目录下的代码文件，现有数据仍保留在磁盘上。") },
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

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val hasLocalFolder = !uiState.localFolderUri.isNullOrBlank()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_settings"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = statusBarTop + 20.dp,
            bottom = navBarBottom + 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 顶部简练标题栏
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
                        text = "设置与偏好",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "外观主题、本地存储与数据管理",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // 快速日夜切换微按钮
                FilledIconButton(
                    onClick = onToggleThemeMode,
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    modifier = Modifier
                        .size(38.dp)
                        .bouncyPress(scaleDown = 0.88f)
                        .testTag("btn_theme_toggle_settings")
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                        contentDescription = if (isDarkTheme) "切换为白昼模式" else "切换为暗夜模式",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // ==========================================
        // 分组一：外观偏好 (Appearance Group)
        // ==========================================
        item {
            SettingSectionHeader(title = "外观")

            SettingGroupCard {
                // 1. 应用外观模式分段选择器
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = "应用外观模式",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val modes = listOf(
                        AppThemeMode.SYSTEM to "跟随系统",
                        AppThemeMode.LIGHT to "明亮白昼",
                        AppThemeMode.DARK to "暗夜深色"
                    )
                    val selectedIndex = modes.indexOfFirst { it.first == uiState.appThemeMode }.coerceAtLeast(0)

                    AppSegmentedControl(
                        items = modes,
                        selectedIndex = selectedIndex,
                        onItemSelected = { idx ->
                            onSetAppThemeMode(modes[idx].first)
                        },
                        itemLabel = { it.second },
                        itemIcon = {
                            when (it.first) {
                                AppThemeMode.SYSTEM -> Icons.Default.BrightnessAuto
                                AppThemeMode.LIGHT -> Icons.Default.LightMode
                                AppThemeMode.DARK -> Icons.Default.DarkMode
                            }
                        }
                    )
                }

                SettingDivider(insetStart = 16.dp)

                // 2. 代码高亮语法主题（单行入口，点击呼出选择弹窗）
                val currentColors = CodeThemes.getTheme(uiState.currentTheme)
                SettingRowItem(
                    title = "代码高亮主题",
                    subtitle = "当前：${uiState.currentTheme.displayName}",
                    icon = Icons.Default.Palette,
                    iconTint = BrandPurple,
                    trailingContent = {
                        // 语法高亮微色盘指示小圆点
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            SwatchCircle(currentColors.background)
                            SwatchCircle(currentColors.keyword)
                            SwatchCircle(currentColors.string)
                            SwatchCircle(currentColors.function)
                        }
                    },
                    onClick = { showThemeSheet = true }
                )
            }
        }

        // ==========================================
        // 分组二：本地代码仓库总线 (Local Vault)
        // ==========================================
        item {
            SettingSectionHeader(title = "本地代码总线")

            SettingGroupCard(
                isDarkTheme = isDarkTheme,
                modifier = Modifier.testTag("card_local_folder_settings")
            ) {
                // 1. 手机本地磁盘仓库开关
                SettingSwitchRow(
                    title = "手机本地磁盘仓库",
                    subtitle = if (hasLocalFolder) "当前已接入手机本地存储目录" else "绑定手机任意文件夹作为本地代码库",
                    icon = Icons.Default.Folder,
                    iconTint = BrandCyan,
                    checked = hasLocalFolder && uiState.isLocalFolderEnabled,
                    enabled = true,
                    onCheckedChange = {
                        if (!hasLocalFolder) {
                            // 未绑定时点击开关直接拉起目录选择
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
                        SettingDivider(insetStart = 56.dp)

                        // 当前存储目录（点击可更换）
                        SettingRowItem(
                            title = "存储目录",
                            subtitle = uiState.localFolderName ?: "本地文件夹",
                            icon = Icons.Default.FolderOpen,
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

                        SettingDivider(insetStart = 56.dp)

                        // 扫描磁盘
                        SettingRowItem(
                            title = "重新扫描磁盘",
                            subtitle = "检索并索引本地代码片段新增与修改",
                            icon = Icons.Default.Refresh,
                            iconTint = BrandCyan,
                            trailingContent = {
                                Text(
                                    text = "${uiState.snippets.size} 个片段",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontFamily = FontFamily.Monospace
                                )
                            },
                            onClick = onScanLocalFolder,
                            modifier = Modifier.testTag("btn_scan_local_folder")
                        )

                        SettingDivider(insetStart = 56.dp)

                        // 导出全部代码至本地物理文件夹
                        val internalCount = uiState.snippets.count { it.storageSource != "LOCAL_DISK" || it.localFileUri.isNullOrBlank() }
                        SettingRowItem(
                            title = "导出代码至此目录",
                            subtitle = if (internalCount > 0) "一键将 ${internalCount} 个内部代码片段批量落盘为物理文件" else "所有代码片段均已在本地文件夹落盘",
                            icon = Icons.Default.SaveAlt,
                            iconTint = BrandEmerald,
                            trailingContent = {
                                if (internalCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = BrandEmerald.copy(alpha = 0.15f)
                                    ) {
                                        Text(
                                            text = "$internalCount 待落盘",
                                            fontSize = 11.sp,
                                            color = BrandEmerald,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            },
                            onClick = onExportAllToLocalFolder,
                            modifier = Modifier.testTag("btn_export_all_to_local_folder")
                        )
                    }
                }

                // 未绑定时的轻量引导行
                if (!hasLocalFolder) {
                    SettingDivider(insetStart = 56.dp)
                    SettingRowItem(
                        title = "选择本地文件夹进行绑定",
                        subtitle = "支持通过 SAF 框架授权任意路径",
                        icon = Icons.Default.FolderOpen,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = { folderPickerLauncher.launch(null) },
                        modifier = Modifier.testTag("btn_select_local_folder")
                    )
                }
            }
        }

        // ==========================================
        // 分组三：数据资产与导出 (Data Assets)
        // ==========================================
        item {
            SettingSectionHeader(title = "数据资产")

            SettingGroupCard(isDarkTheme = isDarkTheme) {
                SettingRowItem(
                    title = "导出全部片段 (Markdown)",
                    subtitle = "生成离线 .md 文档包，可自由分享或备份",
                    icon = Icons.Default.Share,
                    iconTint = BrandBlue,
                    onClick = {
                        val bundle = buildString {
                            append("# Snippet Studio Export\n\n")
                            uiState.snippets.forEach { s ->
                                append("## ${s.title} (${s.category})\n\n")
                                append("```${s.category.lowercase()}\n")
                                append(s.content)
                                append("\n```\n\n")
                            }
                        }
                        val sendIntent = Intent().apply {
                            action = Intent.ACTION_SEND
                            putExtra(Intent.EXTRA_TITLE, "Snippet Studio Backup")
                            putExtra(Intent.EXTRA_TEXT, bundle)
                            type = "text/markdown"
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "导出代码片段合集"))
                    }
                )
            }
        }

        // ==========================================
        // 分组四：危险操作专属舱 (Danger Zone Glass)
        // ==========================================
        item {
            SettingSectionHeader(title = "危险专区 (安全隔离)")

            com.example.ui.components.DangerGroupCard(isDarkTheme = isDarkTheme) {
                if (hasLocalFolder) {
                    // 解除本地绑定
                    SettingRowItem(
                        title = "解除本地目录绑定",
                        subtitle = "停止监听并断开与此文件夹的关联",
                        icon = Icons.Default.LinkOff,
                        iconTint = BrandRose,
                        titleColor = BrandRose,
                        showChevron = false,
                        onClick = { showUnlinkDialog = true },
                        modifier = Modifier.testTag("btn_unlink_local_folder")
                    )
                    SettingDivider(insetStart = 56.dp)
                }

                // 清空所有本地数据
                SettingRowItem(
                    title = "清空所有本地代码片段",
                    subtitle = "删除本地数据库中的所有代码，不可撤销",
                    icon = Icons.Default.Delete,
                    iconTint = BrandRose,
                    titleColor = BrandRose,
                    showChevron = false,
                    onClick = { showClearDialog = true },
                    modifier = Modifier.testTag("btn_clear_all_data")
                )
            }
        }

        // ==========================================
        // ==========================================
        // 底部元信息与品牌徽标展示
        // ==========================================
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 🌟 全新品牌升级：HyperOS 3 级无限光轨晶体徽标
                com.example.ui.components.AppBrandLogo(
                    size = 56.dp,
                    onClick = {
                        onToast("SnippetStudio Pro · 灵感代码工坊")
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    )
                    Text(
                        text = "Snippet Studio Pro",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.2).sp
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "v${com.example.BuildConfig.APP_VERSION_NAME} · Optimized for Xiaomi 17 & HyperOS 3",
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                )
            }
        }
    }

    // ==========================================
    // 代码高亮主题切换弹窗 (BottomSheet)
    // ==========================================
    if (showThemeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showThemeSheet = false },
            sheetState = themeSheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, bottom = navBarBottom + 24.dp)
            ) {
                Text(
                    text = "代码着色引擎主题",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "选择编辑器与高亮预览着色方案，即刻生效",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CodeThemeType.entries.forEach { theme ->
                        val isSelected = uiState.currentTheme == theme
                        val colors = CodeThemes.getTheme(theme)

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
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = {
                                        onUpdateTheme(theme)
                                        showThemeSheet = false
                                    }
                                )
                                .testTag("theme_item_${theme.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "已选择",
                                            tint = BrandBlue,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Text(
                                        text = theme.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) BrandBlue else MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                // 语法高亮色板调色预览小圆点
                                Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    SwatchCircle(colors.background)
                                    SwatchCircle(colors.keyword)
                                    SwatchCircle(colors.string)
                                    SwatchCircle(colors.function)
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
 * 色彩圆点指示器
 */
@Composable
private fun SwatchCircle(color: Color) {
    Box(
        modifier = Modifier
            .size(13.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color(0x33FFFFFF), CircleShape)
    )
}
