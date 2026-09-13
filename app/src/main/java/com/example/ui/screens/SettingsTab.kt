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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.ui.components.icon.AppIcons
import com.example.ui.components.icon.AppIconBadge
import com.example.ui.components.icon.IconBadgeSize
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
import com.example.data.model.FolderLayoutMode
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

import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import com.example.data.model.CodeFontType
import com.example.data.model.SnippetEntity
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import com.example.ui.viewmodel.SnippetUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * 设置页面底部半屏抽屉互斥状态机
 * 采用单一状态原子化切换，保证任何时刻有且仅有一个 BottomSheet 处于活跃弹出状态，
 * 彻底根除多弹窗并发冲突、层叠穿帮与逻辑作用域嵌套死锁问题。
 */
private enum class SettingsActiveSheet {
    NONE,
    THEME,
    FONT,
    FOLDER_LAYOUT,
    EXPORT
}

/**
 * 设置与偏好设置主页面 (SettingsTab)
 * 采用遵循 iOS/HyperOS 规范的 Grouped Inset List 分组内嵌列表结构，
 * 将零散繁杂的单卡片收敛为清晰的“外观”与“数据与存储”两大语义组，
 * 主题切换与字体切换收纳为底部 Sheet 弹窗，大幅提升视觉精致感与操作从容度。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onToggleThemeMode: () -> Unit,
    onSetAppThemeMode: (AppThemeMode) -> Unit,
    onUpdateTheme: (CodeThemeType) -> Unit,
    onUpdateCodeFont: (CodeFontType) -> Unit = {},
    onSetFolderLayoutMode: (FolderLayoutMode) -> Unit = {},
    onLocalFolderSelected: (Uri, String) -> Unit = { _, _ -> },
    onToggleLocalFolderEnabled: () -> Unit = {},
    onScanLocalFolder: () -> Unit = {},
    onUnlinkLocalFolder: () -> Unit = {},
    onExportAllToLocalFolder: () -> Unit = {},
    onToggleHapticFeedback: () -> Unit = {},
    onClearAllData: () -> Unit,
    onToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()

    var showClearDialog by remember { mutableStateOf(false) }
    var showUnlinkDialog by remember { mutableStateOf(false) }
    // 底部半屏弹窗统一互斥状态机（保证同一时刻至多只有一个面板处于激活状态，杜绝多弹窗并发冲突）
    var activeSheet by remember { mutableStateOf(SettingsActiveSheet.NONE) }
    val themeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fontSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val folderLayoutSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val exportSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // SAF 导出 Markdown 物理文件选择器 Launcher (彻底杜绝 Binder 内存溢出与闪退)
    val exportDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch(Dispatchers.IO) {
                try {
                    val bundle = buildExportMarkdown(uiState.snippets)
                    context.contentResolver.openOutputStream(uri, "wt")?.use { output ->
                        output.write(bundle.toByteArray(Charsets.UTF_8))
                        output.flush()
                    }
                    withContext(Dispatchers.Main) {
                        haptics.confirm()
                        onToast("代码片段已安全导出至指定文件！")
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        onToast("导出文件写入失败: ${e.message ?: "权限不足"}")
                    }
                }
            }
        }
    }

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
                        imageVector = if (isDarkTheme) AppIcons.Settings.LightMode.outlined else AppIcons.Settings.DarkMode.outlined,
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
                                AppThemeMode.SYSTEM -> AppIcons.Settings.AutoMode.outlined
                                AppThemeMode.LIGHT -> AppIcons.Settings.LightMode.outlined
                                AppThemeMode.DARK -> AppIcons.Settings.DarkMode.outlined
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
                    icon = AppIcons.Settings.Palette.outlined,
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
                    onClick = { activeSheet = SettingsActiveSheet.THEME }
                )

                SettingDivider(insetStart = 16.dp)

                // 3. 代码显示字体（单行入口，支持系统等宽、现代无衬线、典雅衬线与粗体等宽切换）
                SettingRowItem(
                    title = "代码显示字体",
                    subtitle = "当前：${uiState.codeFont.displayName}",
                    icon = AppIcons.Settings.Font.outlined,
                    iconTint = BrandCyan,
                    trailingContent = {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BrandCyan.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "Aa",
                                fontSize = 12.sp,
                                fontWeight = uiState.codeFont.toFontWeight(),
                                fontFamily = uiState.codeFont.toFontFamily(),
                                color = BrandCyan,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    },
                    onClick = { activeSheet = SettingsActiveSheet.FONT }
                )

                SettingDivider(insetStart = 16.dp)

                // 4. 文件仓库展示模式（单行入口，支持现代化多视图与极客树形视图切换）
                SettingRowItem(
                    title = "文件仓库排布风格",
                    subtitle = when (uiState.folderLayoutMode) {
                        FolderLayoutMode.MODERN -> "现代化视图 (手风琴折叠 / 双层画廊)"
                        FolderLayoutMode.CLASSIC_TREE -> "极客树形视图 (资源管理器折叠树)"
                    },
                    icon = AppIcons.Settings.Folder.outlined,
                    iconTint = BrandEmerald,
                    trailingContent = {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = BrandEmerald.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = if (uiState.folderLayoutMode == FolderLayoutMode.MODERN) "现代化" else "树形视图",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    },
                    onClick = { activeSheet = SettingsActiveSheet.FOLDER_LAYOUT }
                )
            }
        }

        // ==========================================
        // 分组二：交互与触觉 (Haptics & Motion)
        // ==========================================
        item {
            SettingSectionHeader(title = "交互与触觉")

            SettingGroupCard(
                isDarkTheme = isDarkTheme,
                modifier = Modifier.testTag("card_haptic_settings")
            ) {
                // 系统仿生触觉反馈总开关
                SettingSwitchRow(
                    title = "系统仿生触觉反馈",
                    subtitle = if (uiState.isHapticFeedbackEnabled) {
                        "已启用 Xiaomi 17 线性马达高拟真物理微动与按键阻尼"
                    } else {
                        "已关闭所有按键微动、滚动刻度与手势触感"
                    },
                    icon = AppIcons.Settings.Vibration.outlined,
                    iconTint = BrandPurple,
                    checked = uiState.isHapticFeedbackEnabled,
                    enabled = true,
                    onCheckedChange = {
                        if (!uiState.isHapticFeedbackEnabled) {
                            // 若当前为关闭即将开启，触发一次实体机械吸合触感
                            haptics.switchToggle(checked = true)
                        }
                        onToggleHapticFeedback()
                    },
                    modifier = Modifier.testTag("switch_haptic_feedback")
                )
            }
        }

        // ==========================================
        // 分组三：本地代码仓库总线 (Local Vault)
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
                    icon = AppIcons.Settings.Folder.outlined,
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

                        SettingDivider(insetStart = 56.dp)

                        // 扫描磁盘
                        SettingRowItem(
                            title = "重新扫描磁盘",
                            subtitle = "检索并索引本地代码片段新增与修改",
                            icon = AppIcons.Action.Refresh.outlined,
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
                            icon = AppIcons.Action.Export.outlined,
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
                        icon = AppIcons.Settings.FolderOpen.outlined,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = { folderPickerLauncher.launch(null) },
                        modifier = Modifier.testTag("btn_select_local_folder")
                    )
                }
            }
        }

        // ==========================================
        // 分组四：数据资产与导出 (Data Assets)
        // ==========================================
        item {
            SettingSectionHeader(title = "数据资产")

            SettingGroupCard(isDarkTheme = isDarkTheme) {
                SettingRowItem(
                    title = "导出全部片段 (Markdown)",
                    subtitle = "生成标准离线 .md 文档包，支持另存为本地文件或安全分享",
                    icon = AppIcons.Action.Export.outlined,
                    iconTint = BrandBlue,
                    onClick = {
                        if (uiState.snippets.isEmpty()) {
                            onToast("当前本地暂无可导出的代码片段")
                        } else {
                            activeSheet = SettingsActiveSheet.EXPORT
                        }
                    },
                    modifier = Modifier.testTag("btn_export_all_markdown")
                )
            }
        }

        // ==========================================
        // 分组五：危险操作专属舱 (Danger Zone Glass)
        // ==========================================
        item {
            SettingSectionHeader(title = "危险专区 (安全隔离)")

            com.example.ui.components.DangerGroupCard(isDarkTheme = isDarkTheme) {
                if (hasLocalFolder) {
                    // 解除本地绑定
                    SettingRowItem(
                        title = "解除本地目录绑定",
                        subtitle = "停止监听并断开与此文件夹的关联",
                        icon = AppIcons.Settings.Unlink.outlined,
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
                    icon = AppIcons.Action.Delete.outlined,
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
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // ==========================================
    // 底部半屏抽屉统一互斥渲染中枢 (BottomSheet Hub)
    // 采用单一活动状态机驱动，彻底解构嵌套并杜绝多弹窗并发冲突
    // ==========================================
    when (activeSheet) {
        SettingsActiveSheet.THEME -> {
            ModalBottomSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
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
                                            activeSheet = SettingsActiveSheet.NONE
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
                                                imageVector = AppIcons.Action.Check,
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

        SettingsActiveSheet.FONT -> {
            ModalBottomSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = fontSheetState,
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = navBarBottom + 28.dp)
                ) {
                    Text(
                        text = "代码展示与编辑字体",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "选择代码查看与编辑排版字体，Compose 与底层编辑器全端同步生效",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CodeFontType.entries.forEach { font ->
                            val isSelected = uiState.codeFont == font

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    if (isSelected) BrandCyan else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .bouncyClickable(
                                        scaleDown = 0.98f,
                                        hapticStyle = HapticStyle.TICK,
                                        onClick = {
                                            haptics.confirm()
                                            onUpdateCodeFont(font)
                                            activeSheet = SettingsActiveSheet.NONE
                                        }
                                    )
                                    .testTag("font_item_${font.id.lowercase()}")
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = AppIcons.Action.Check,
                                                    contentDescription = "已选择",
                                                    tint = BrandCyan,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                            }
                                            Text(
                                                text = font.displayName,
                                                fontSize = 14.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) BrandCyan else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = font.subtitle,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))
                                    // 字体字样实时微晶预览框
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                                        border = androidx.compose.foundation.BorderStroke(
                                            0.5.dp,
                                            if (isSelected) BrandCyan.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = font.previewCode,
                                            fontFamily = font.toFontFamily(),
                                            fontWeight = font.toFontWeight(),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SettingsActiveSheet.FOLDER_LAYOUT -> {
            ModalBottomSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = folderLayoutSheetState,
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
                        text = "文件仓库展示风格",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "选择适合您操作习惯的文件仓库结构组织模式",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // 选项 1：现代化多视图模式（推荐）
                        val isModernSelected = uiState.folderLayoutMode == FolderLayoutMode.MODERN
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isModernSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isModernSelected) BrandBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .bouncyClickable(
                                    scaleDown = 0.98f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = {
                                        haptics.confirm()
                                        onSetFolderLayoutMode(FolderLayoutMode.MODERN)
                                        activeSheet = SettingsActiveSheet.NONE
                                    }
                                )
                                .testTag("folder_layout_option_modern")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconBadge(
                                    icon = AppIcons.Nav.Dashboard.outlined,
                                    tint = BrandBlue,
                                    size = IconBadgeSize.REGULAR
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "现代化多视图模式",
                                            fontSize = 14.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = BrandEmerald.copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "推荐",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = BrandEmerald,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "支持微晶手风琴折叠与双层画廊大卡片，流体物理阻尼动效，适合触屏单手滑动",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                }
                                if (isModernSelected) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = AppIcons.Action.Check,
                                        contentDescription = "已选择",
                                        tint = BrandBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // 选项 2：极客树形视图模式（经典）
                        val isTreeSelected = uiState.folderLayoutMode == FolderLayoutMode.CLASSIC_TREE
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isTreeSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isTreeSelected) BrandBlue else MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .bouncyClickable(
                                    scaleDown = 0.98f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = {
                                        haptics.confirm()
                                        onSetFolderLayoutMode(FolderLayoutMode.CLASSIC_TREE)
                                        activeSheet = SettingsActiveSheet.NONE
                                    }
                                )
                                .testTag("folder_layout_option_tree")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconBadge(
                                    icon = AppIcons.Settings.Folder.outlined,
                                    tint = BrandPurple,
                                    size = IconBadgeSize.REGULAR
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "极客树形视图模式",
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = "经典 IDE 资源管理器折叠缩进树，层次分明深度嵌套，适合桌面大屏或重度极客",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                }
                                if (isTreeSelected) {
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = AppIcons.Action.Check,
                                        contentDescription = "已选择",
                                        tint = BrandBlue,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SettingsActiveSheet.EXPORT -> {
            ModalBottomSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = exportSheetState,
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
                        text = "数据资产导出与备份",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "共 ${uiState.snippets.size} 个代码片段，提供全量离线文件保存与安全分享双重机制",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // 1. 另存为 Markdown 文件（推荐）
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .bouncyClickable(
                                    scaleDown = 0.98f,
                                    hapticStyle = HapticStyle.CONFIRM,
                                    onClick = {
                                        activeSheet = SettingsActiveSheet.NONE
                                        val timeTag = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                                        exportDocumentLauncher.launch("SnippetStudio_Backup_$timeTag.md")
                                    }
                                )
                                .testTag("btn_export_save_file")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconBadge(
                                    icon = AppIcons.Action.Export.outlined,
                                    tint = BrandBlue,
                                    size = IconBadgeSize.Hero
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "另存为 Markdown 文件 (.md)",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "调起系统存储选择器，保存到下载或手机目录，流式写入零内存风险",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // 2. 安全分享至外部应用
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .bouncyClickable(
                                    scaleDown = 0.98f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = {
                                        activeSheet = SettingsActiveSheet.NONE
                                        performSafeExportShare(
                                            context = context,
                                            snippets = uiState.snippets,
                                            onToast = onToast,
                                            coroutineScope = coroutineScope
                                        )
                                    }
                                )
                                .testTag("btn_export_share_app")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconBadge(
                                    icon = AppIcons.Action.Share.outlined,
                                    tint = BrandEmerald,
                                    size = IconBadgeSize.Hero
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "安全分享至其他应用",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "通过临时缓存文件与系统选择器安全分发，内置剪贴板防崩兜底",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // 3. 复制全部 Markdown 到剪贴板
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .bouncyClickable(
                                    scaleDown = 0.98f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = {
                                        activeSheet = SettingsActiveSheet.NONE
                                        coroutineScope.launch(Dispatchers.IO) {
                                            val bundle = buildExportMarkdown(uiState.snippets)
                                            withContext(Dispatchers.Main) {
                                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                val clip = ClipData.newPlainText("snippets_backup", bundle)
                                                clipboard.setPrimaryClip(clip)
                                                haptics.confirm()
                                                onToast("已将全部代码片段聚合文本安全复制到剪贴板！")
                                            }
                                        }
                                    }
                                )
                                .testTag("btn_export_copy_clipboard")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AppIconBadge(
                                    icon = AppIcons.Action.Copy.outlined,
                                    tint = BrandPurple,
                                    size = IconBadgeSize.Hero
                                )
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "复制全部 Markdown 到剪贴板",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = "直接将所有代码合集文本放入系统剪贴板，随处自由粘贴",
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        SettingsActiveSheet.NONE -> {
            // 空闲状态，不渲染任何底部抽屉
        }
    }
}

/**
 * 构建导出的 Markdown 文档全文
 */
private fun buildExportMarkdown(snippets: List<SnippetEntity>): String {
    val timeTag = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
    return buildString {
        append("# Snippet Studio 代码资产导出合集\n\n")
        append("> 导出时间：$timeTag · 共包含 ${snippets.size} 个代码片段\n\n")
        snippets.forEach { s ->
            append("## ${s.title} (${s.category})\n\n")
            if (s.tags.isNotBlank()) {
                append("**标签**：`${s.tags}`\n\n")
            }
            append("```${s.category.lowercase()}\n")
            append(s.content)
            append("\n```\n\n---\n\n")
        }
    }
}

/**
 * 工业级安全分享逻辑：通过私有 cacheDir 临时文件与 FileProvider 发送，
 * 绝不直接向 Intent extra 塞入大文本，彻底杜绝 Binder 内存溢出闪退，
 * 并在任何异常发生时自动降级复制到剪贴板。
 */
private fun performSafeExportShare(
    context: Context,
    snippets: List<SnippetEntity>,
    onToast: (String) -> Unit,
    coroutineScope: kotlinx.coroutines.CoroutineScope
) {
    coroutineScope.launch(Dispatchers.IO) {
        val bundle = buildExportMarkdown(snippets)
        try {
            val cacheFile = File(context.cacheDir, "SnippetStudio_Export_${System.currentTimeMillis()}.md")
            cacheFile.writeText(bundle, Charsets.UTF_8)

            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                cacheFile
            )

            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Snippet Studio Backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            val chooser = Intent.createChooser(shareIntent, "分享代码片段合集")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            withContext(Dispatchers.Main) {
                try {
                    context.startActivity(chooser)
                } catch (e: Exception) {
                    // 降级兜底：复制到剪贴板
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("snippets_backup", bundle))
                    onToast("未发现支持接收的应用，已安全复制到剪贴板！")
                }
            }
        } catch (e: Exception) {
            withContext(Dispatchers.Main) {
                try {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("snippets_backup", bundle))
                    onToast("已将全部代码合集安全复制到剪贴板！")
                } catch (inner: Exception) {
                    onToast("导出备份失败: ${inner.message}")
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
