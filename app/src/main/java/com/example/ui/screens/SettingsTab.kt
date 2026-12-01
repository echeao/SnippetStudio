package com.example.ui.screens

import android.os.Build
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.model.AiConfig
import com.example.data.model.AiProvider
import com.example.data.model.AppColorTheme
import com.example.data.model.ThemeBundle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.ui.components.icon.AppIcons
import com.example.ui.components.icon.AppIconBadge
import com.example.ui.components.icon.IconBadgeSize
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.theme.BrandAmber
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AppThemeMode
import com.example.data.model.AtmosphereTheme
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.FolderLayoutMode
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.Brush
import com.example.ui.components.AppSegmentedControl
import com.example.ui.components.SettingChipBadge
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
import com.example.ui.theme.CardShapeIsland
import com.example.ui.theme.HyperNoteBorderDark
import com.example.ui.theme.HyperNoteBorderLight
import com.example.ui.theme.HyperNoteSearchBgDark
import com.example.ui.theme.HyperNoteSearchBgLight
import com.example.ui.theme.HyperNoteSubtleBgDark
import com.example.ui.theme.HyperNoteSubtleBgLight
import com.example.ui.theme.HyperNoteSurfaceDark
import com.example.ui.theme.HyperNoteSurfaceLight

import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import com.example.data.model.CodeFontType
import com.example.data.model.CodeWhitespaceMode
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
    THEME_HUB, // 🌟 全新聚合：个性化与主题中枢（主题套装、色彩方案、流光氛围、代码语法）
    ATMOSPHERE,
    THEME,
    FONT,
    WHITESPACE_MODE,
    FOLDER_LAYOUT,
    EXPORT,
    AI_CONFIG, // 🌟 步骤 1：新增 AI 伴写大模型配置与凭据安全抽屉
    COLOR_THEME, // 🌟 全局品牌配色方案选择器抽屉
    THEME_BUNDLE // 🌟 主题套装一键联动选择器
}

/**
 * 设置与全局偏好配置中心 (SettingsTab)
 *
 * 【架构设计与现代 Android 教学定位】
 * 本组件遵循 iOS Human Interface Guidelines 与 Xiaomi HyperOS 规范的 Grouped Inset List（内嵌分组列表）设计语言：
 * 1. **互斥底部抽屉状态机 (Active Sheet State Machine)**：
 *    - 针对复杂的层叠设置（氛围壁纸、代码着色主题、等宽代码字体、文件夹布局模式、全量数据导出），
 *    - 摒弃了分散的布尔开关（避免多弹窗层叠冲突与手势穿透），通过单一枚举 [SettingsActiveSheet]
 *      实现原子化互斥切换，彻底杜绝并发弹窗与内存泄漏。
 * 2. **数据资产导出与 FileProvider 规范**：
 *    - 支持将全量本地代码片段序列化为 JSON 规范备份包；
 *    - 严格遵循 Android 7.0+ 严苛沙箱策略，通过 [FileProvider] 授予目标应用（如微信、邮件、网盘）
 *      安全的只读临时 Uri 凭据，规避 `FileUriExposedException` 崩溃红线。
 * 3. **Xiaomi 17 屏幕与硬件节能极致调校**：
 *    - 主题切换提供跟随系统、浅色模式与【纯黑暗夜 (OLED Pure Black)】三种模式；
 *    - 纯黑模式强制将发光二极管完全下电断开，配合 120Hz LTPO 静态 1Hz 降频，实现极致续航节电；
 *    - 触觉反馈开关直接联动底层线性马达的原生振动原语驱动。
 *
 * @param uiState 全局 UI 状态聚合实体
 * @param isDarkTheme 当前是否应用深色色彩系统
 * @param onToggleThemeMode 快捷触发明暗主题翻转
 * @param onSetAppThemeMode 设定明确的应用主题模式（跟随系统/浅色/纯黑）
 * @param onSetAtmosphereTheme 设定全景流光氛围渐变主题
 * @param onUpdateTheme 设定代码编辑器语法着色主题（VS Code / Monokai / GitHub 等）
 * @param onUpdateCodeFont 设定代码编辑器等宽字体（JetBrains Mono / Fira Code 等）
 * @param onSetFolderLayoutMode 设定文件夹排版结构（手风琴/现代画廊）
 * @param onToggleHapticFeedback 开启/关闭系统微震触觉反馈
 * @param onNavigateToSync 快捷路由跳转至 Git 同步中枢页面
 * @param onLoadSampleSnippets 导入系统预置的多语言示范代码库
 * @param onClearAllData 危险操作：清空本地全部数据库缓存
 * @param onExportAllSnippets 全量代码备份导出触发回调
 * @param onImportSnippetsFromJson 本地 JSON 备份数据恢复反序列化
 * @param onResetToDefaults 重置全局偏好配置至出厂默认
 * @param modifier 外部布局修饰符
 * @param listState 外部提升的懒加载滚动状态，切页保持滚动偏移
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTab(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onToggleThemeMode: () -> Unit,
    onSetAppThemeMode: (AppThemeMode) -> Unit,
    onSetAtmosphereTheme: (AtmosphereTheme) -> Unit = {},
    onUpdateTheme: (CodeThemeType) -> Unit,
    onUpdateCodeFont: (CodeFontType) -> Unit = {},
    onUpdateWhitespaceMode: (CodeWhitespaceMode) -> Unit = {},
    onSetHtmlDefaultOpenPreview: (Boolean) -> Unit = {},
    onSetFolderLayoutMode: (FolderLayoutMode) -> Unit = {},
    onSetDynamicColor: (Boolean) -> Unit = {},
    onSetAppColorTheme: (AppColorTheme) -> Unit = {},
    onApplyThemeBundle: (ThemeBundle) -> Unit = {},
    onToggleHapticFeedback: () -> Unit = {},
    onNavigateToSync: () -> Unit = {},
    onLoadSampleSnippets: () -> Unit = {},
    onClearAllData: () -> Unit,
    onToast: (String) -> Unit,
    onUpdateAiConfig: (AiConfig) -> Unit = {},
    onTestAiConnection: (((Boolean, String) -> Unit) -> Unit) = {},
    onNavigateBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()

    var showClearDialog by remember { mutableStateOf(false) }
    var isHapticLabExpanded by remember { mutableStateOf(false) }
    // 底部半屏弹窗统一互斥状态机（保证同一时刻至多只有一个面板处于激活状态，杜绝多弹窗并发冲突）
    var activeSheet by remember { mutableStateOf(SettingsActiveSheet.NONE) }
    val themeHubSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val atmosphereSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val themeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val fontSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val whitespaceSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val folderLayoutSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val exportSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val aiConfigSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorThemeSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val themeBundleSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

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

    // 清空数据破坏性操作防穿帮二次确认弹窗
    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = if (isDarkTheme) HyperNoteSurfaceDark else HyperNoteSurfaceLight,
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

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_settings"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = statusBarTop + 14.dp,
            bottom = navBarBottom + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 顶部二级子页极简返回栏（与 GitSyncTab 严格对齐：44dp 热区 + 22sp Bold 标题）
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onNavigateBack != null) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onNavigateBack()
                        },
                        modifier = Modifier
                            .size(44.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .testTag("btn_settings_back")
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Back,
                            contentDescription = "返回",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                }
                Text(
                    text = "设置",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.5).sp
                )
            }
        }

        // ==========================================
        // ==========================================
        // 分组一：外观与个性化 (Appearance & Themes)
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

                SettingDivider()

                // 2. 🌟 主题与个性化中枢单行入口 (全维度聚合，微晶胶囊指示，呼出专属浮岛抽屉)
                val matchingBundle = ThemeBundle.PRESETS.firstOrNull { bundle ->
                    !uiState.isDynamicColor &&
                        uiState.appColorTheme == bundle.colorTheme &&
                        uiState.atmosphereTheme == bundle.atmosphereTheme &&
                        uiState.currentTheme == bundle.codeTheme
                }
                val themeSummarySubtitle = when {
                    uiState.isDynamicColor -> "壁纸动态取色 · ${uiState.atmosphereTheme.displayName}"
                    matchingBundle != null -> "套装：${matchingBundle.displayName}"
                    else -> "${uiState.appColorTheme.displayName} · ${uiState.atmosphereTheme.displayName}"
                }
                val currentColors = CodeThemes.getTheme(uiState.currentTheme, isDarkTheme)

                SettingRowItem(
                    title = "主题与个性化",
                    subtitle = themeSummarySubtitle,
                    icon = AppIcons.Settings.Palette.outlined,
                    iconTint = if (uiState.isDynamicColor) MaterialTheme.colorScheme.primary else uiState.appColorTheme.previewPrimary,
                    showChevron = true,
                    trailingContent = {
                        // 组合微晶双色指示与代码微色标
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SwatchCircle(if (uiState.isDynamicColor) MaterialTheme.colorScheme.primary else uiState.appColorTheme.previewPrimary)
                            SwatchCircle(uiState.atmosphereTheme.previewSecondary)
                            SwatchCircle(currentColors.keyword)
                        }
                    },
                    onClick = {
                        haptics.tick()
                        activeSheet = SettingsActiveSheet.THEME_HUB
                    },
                    modifier = Modifier.testTag("btn_open_theme_hub")
                )
            }
        }

        // ==========================================
        // 分组二：代码编辑器偏好 (Editor Preferences)
        // ==========================================
        item {
            SettingSectionHeader(title = "代码编辑器")

            SettingGroupCard(isDarkTheme = isDarkTheme) {
                // 1. 代码显示字体（单行入口，支持系统等宽、现代无衬线、典雅衬线与粗体等宽切换）
                val primary = MaterialTheme.colorScheme.primary
                SettingRowItem(
                    title = "代码显示字体",
                    subtitle = "当前：${uiState.codeFont.displayName}",
                    icon = AppIcons.Settings.Font.outlined,
                    iconTint = primary,
                    trailingContent = {
                        SettingChipBadge(
                            text = "Aa",
                            tint = primary
                        )
                    },
                    showChevron = true,
                    onClick = { activeSheet = SettingsActiveSheet.FONT },
                    modifier = Modifier.testTag("btn_open_code_font")
                )

                SettingDivider()

                // 2. 代码空格显示模式 (对标 VS Code)
                SettingRowItem(
                    title = "代码空格显示模式",
                    subtitle = "当前：${uiState.whitespaceMode.displayName}",
                    icon = AppIcons.Editor.Whitespace.outlined,
                    iconTint = primary,
                    trailingContent = {
                        SettingChipBadge(
                            text = uiState.whitespaceMode.vsCodeKey,
                            tint = primary,
                            isMonospace = true
                        )
                    },
                    showChevron = true,
                    onClick = { activeSheet = SettingsActiveSheet.WHITESPACE_MODE },
                    modifier = Modifier.testTag("btn_open_whitespace_mode")
                )

                SettingDivider()

                // 3. HTML 卡片默认打开方式（控制点击展开 HTML 卡片时直接进入网页预览或代码查看）
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("setting_html_default_open_mode")
                ) {
                    Text(
                        text = "HTML 卡片默认打开方式",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "点击展开 HTML 卡片时默认进入网页预览或代码查看",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    val htmlOpenModes = listOf(
                        true to "网页预览",
                        false to "代码查看"
                    )
                    val selectedOpenIndex = if (uiState.htmlDefaultOpenPreview) 0 else 1

                    AppSegmentedControl(
                        items = htmlOpenModes,
                        selectedIndex = selectedOpenIndex,
                        onItemSelected = { idx ->
                            val target = htmlOpenModes[idx].first
                            if (target != uiState.htmlDefaultOpenPreview) {
                                onSetHtmlDefaultOpenPreview(target)
                            }
                        },
                        itemLabel = { it.second },
                        itemIcon = { item ->
                            if (item.first) {
                                AppIcons.Editor.Preview.outlined
                            } else {
                                AppIcons.Editor.Code.outlined
                            }
                        }
                    )
                }
            }
        }

        // ==========================================
        // 分组三：视图与仿生触觉 (View & Interactions)
        // ==========================================
        item {
            SettingSectionHeader(title = "视图与仿生触觉")

            SettingGroupCard(
                isDarkTheme = isDarkTheme,
                modifier = Modifier.testTag("card_haptic_settings")
            ) {
                // 1. 文件仓库排布风格
                SettingRowItem(
                    title = "文件仓库排布风格",
                    subtitle = when (uiState.folderLayoutMode) {
                        FolderLayoutMode.MODERN -> "现代化层叠画廊"
                        FolderLayoutMode.CLASSIC_TREE -> "极客树形资源管理器"
                    },
                    icon = AppIcons.Settings.Folder.outlined,
                    iconTint = BrandEmerald,
                    trailingContent = {
                        SettingChipBadge(
                            text = if (uiState.folderLayoutMode == FolderLayoutMode.MODERN) "现代化" else "树形视图",
                            tint = BrandEmerald
                        )
                    },
                    showChevron = true,
                    onClick = { activeSheet = SettingsActiveSheet.FOLDER_LAYOUT },
                    modifier = Modifier.testTag("btn_open_folder_layout")
                )

                SettingDivider()
                // 系统仿生触觉反馈总开关
                SettingSwitchRow(
                    title = "系统触觉反馈",
                    subtitle = if (uiState.isHapticFeedbackEnabled) {
                        "触觉反馈已启用"
                    } else {
                        "触觉反馈已关闭"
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

                // 按需折叠触觉原语试音舱（默认收起以降低日常设置页视觉噪音，点击轻展开体验）
                AnimatedVisibility(
                    visible = uiState.isHapticFeedbackEnabled,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SettingDivider()

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable(
                                    scaleDown = 0.985f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = { isHapticLabExpanded = !isHapticLabExpanded }
                                )
                                .padding(start = 65.dp, end = 16.dp, top = 11.dp, bottom = 11.dp)
                                .testTag("btn_toggle_haptic_lab"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "CyberEngine 触觉试音舱",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = if (isHapticLabExpanded) "收起" else "体验原语",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = if (isHapticLabExpanded) AppIcons.Action.ArrowUp else AppIcons.Action.ArrowDown,
                                    contentDescription = if (isHapticLabExpanded) "收起试音舱" else "展开试音舱",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = isHapticLabExpanded,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 65.dp, end = 16.dp, bottom = 12.dp)
                            ) {
                                Text(
                                    text = "轻按体验高精度 X 轴线性马达物理原语",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val hapticDemos = listOf(
                                        Triple("刻度", HapticStyle.TICK) { haptics.tick() },
                                        Triple("吸合", HapticStyle.CONFIRM) { haptics.confirm() },
                                        Triple("升起", HapticStyle.QUICK_RISE) { haptics.quickRise() },
                                        Triple("阻尼", HapticStyle.SPIN) { haptics.spin() }
                                    )
                                    val demoBg = if (isDarkTheme) HyperNoteSubtleBgDark else HyperNoteSubtleBgLight

                                    hapticDemos.forEach { (label, _, action) ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = demoBg,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .bouncyClickable(
                                                    scaleDown = 0.92f,
                                                    hapticStyle = HapticStyle.NONE,
                                                    onClick = action
                                                )
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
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

        // ==========================================
        // 分组三：数据资产与同步中枢 (Data Assets & Hub)
        // 涵盖 Git 远端同步接入、离线全量 Markdown 导出与官方预设示例导入
        // ==========================================
        item {
            SettingSectionHeader(title = "数据资产与同步")

            SettingGroupCard(isDarkTheme = isDarkTheme) {
                val primary = MaterialTheme.colorScheme.primary
                // 1. 代码仓库与同步导航项
                SettingRowItem(
                    title = "代码仓库与同步",
                    subtitle = "GitHub 云端与本地磁盘同步",
                    icon = AppIcons.Nav.GitSync.outlined,
                    iconTint = primary,
                    showChevron = true,
                    onClick = onNavigateToSync,
                    modifier = Modifier.testTag("btn_navigate_to_sync")
                )

                SettingDivider()

                // 2. 导出全部代码片段为 Markdown 文档（通过 SAF 避免 Binder 事务溢出）
                SettingRowItem(
                    title = "导出全部片段",
                    subtitle = "打包为标准 .md 文档",
                    icon = AppIcons.Action.Export.outlined,
                    iconTint = primary,
                    trailingContent = {
                        SettingChipBadge(
                            text = ".md",
                            tint = primary,
                            isMonospace = true
                        )
                    },
                    onClick = {
                        if (uiState.snippets.isEmpty()) {
                            onToast("当前本地暂无可导出的代码片段")
                        } else {
                            activeSheet = SettingsActiveSheet.EXPORT
                        }
                    },
                    modifier = Modifier.testTag("btn_export_all_markdown")
                )

                SettingDivider()

                // 3. 载入官方精选示例代码（多语言工程化样例起步）
                SettingRowItem(
                    title = "载入官方示例",
                    subtitle = "预置多语言常用代码样例",
                    icon = AppIcons.Cloud.Download.outlined,
                    iconTint = BrandEmerald,
                    showChevron = true,
                    onClick = onLoadSampleSnippets,
                    modifier = Modifier.testTag("btn_load_sample_snippets")
                )
            }
        }

        // ==========================================
        // 分组四：AI 智能伴写中枢 (AI Copilot Hub)
        // 涵盖模型服务商切换、API Key 安全持久化与一键连通性测试
        // ==========================================
        item {
            SettingSectionHeader(title = "AI 智能伴写 (Copilot)")

            SettingGroupCard(isDarkTheme = isDarkTheme) {
                val providerShortName = uiState.aiConfig.provider.displayName.substringBefore(" (")
                val isEnabled = uiState.aiConfig.isEnabled
                val isReady = uiState.aiConfig.isReady

                // 状态指示灯颜色动态判定：翡翠绿（就绪）、琥珀金（待填 Key）、次级轮廓灰（暂停）
                val statusColor = when {
                    !isEnabled -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                    isReady -> BrandEmerald
                    else -> BrandAmber
                }

                // 🌟 方案 3：状态微晶胶囊单行（状态指示与抽屉入口二合一，绝对 58dp 单行）
                SettingRowItem(
                    title = "AI 智能伴写",
                    subtitle = when {
                        !isEnabled -> "服务已暂停 · 轻触配置"
                        isReady -> "代码补全与排错"
                        else -> "未配置密钥 · 轻触设置"
                    },
                    icon = AppIcons.Editor.AiSparkle,
                    iconTint = if (isEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    showChevron = true,
                    trailingContent = {
                        // 微晶状态药丸胶囊
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = statusColor.copy(alpha = if (isDarkTheme) 0.14f else 0.10f),
                            border = androidx.compose.foundation.BorderStroke(
                                0.8.dp,
                                statusColor.copy(alpha = if (isDarkTheme) 0.35f else 0.25f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                // 状态微光指示灯小圆点 (6dp)
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(statusColor, CircleShape)
                                )
                                // 状态标签或模型名称
                                Text(
                                    text = when {
                                        !isEnabled -> "已暂停"
                                        isReady -> uiState.aiConfig.modelName.ifBlank { "已就绪" }
                                        else -> "待配置"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = if (isEnabled && isReady) FontFamily.Monospace else FontFamily.Default,
                                    color = statusColor,
                                    maxLines = 1
                                )
                            }
                        }
                    },
                    onClick = {
                        haptics.tick()
                        activeSheet = SettingsActiveSheet.AI_CONFIG
                    },
                    modifier = Modifier.testTag("btn_open_ai_config_sheet")
                )
            }
        }

        // ==========================================
        // 分组四：危险操作专属舱 (Danger Zone Glass)
        // 采用破坏性红色警示色与两阶段二次确认弹窗进行防御，规避误触
        // ==========================================
        item {
            SettingSectionHeader(title = "危险专区 (安全隔离)")

            com.example.ui.components.DangerGroupCard(isDarkTheme = isDarkTheme) {
                // 清空所有本地数据（触发高危操作确认对话框）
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
        // 底部元信息与品牌微徽标展示（精简紧凑版）
        // 提供应用构建版本、HyperOS 协同标识与一键复制系统诊断信息
        // ==========================================
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 18.dp, bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // 紧凑横向品牌标识行：将微缩晶体 Logo 与品牌名称并排同行，轻触带微回弹与触感
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.bouncyClickable(
                        scaleDown = 0.95f,
                        hapticStyle = HapticStyle.CONFIRM,
                        onClick = {
                            onToast("SnippetStudio Pro · 灵感代码工坊")
                        }
                    )
                ) {
                    com.example.ui.components.AppBrandLogo(
                        size = 22.dp
                    )

                    Text(
                        text = "Snippet Studio Pro",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.2).sp
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 版本号与点击快速复制设备诊断
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.Transparent,
                    modifier = Modifier.bouncyClickable(
                        scaleDown = 0.96f,
                        hapticStyle = HapticStyle.CONFIRM,
                        onClick = {
                            val diagnosticInfo =
                                "SnippetStudio v${com.example.BuildConfig.APP_VERSION_NAME} | HyperOS 3 & Xiaomi 17 | Theme: ${uiState.currentTheme.name} | Font: ${uiState.codeFont.name} | Snippets: ${uiState.snippets.size}"
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("snippet_diag", diagnosticInfo))
                            onToast("已复制系统诊断信息至剪贴板")
                        }
                    )
                ) {
                    Text(
                        text = "v${com.example.BuildConfig.APP_VERSION_NAME} · 点击复制诊断信息",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }

    // =======================================================================
    // 步骤 5：独立半屏抽屉挂载区 (Modular Modal Bottom Sheets)
    // 基于 SettingsActiveSheet 单一状态机原子调度，避免多个 ModalBottomSheet 同时存在
    // 涵盖：氛围流光壁纸、代码着色方案、编程等宽字体、文件夹排版、全量数据导出
    // =======================================================================
    when (activeSheet) {
        SettingsActiveSheet.NONE -> {}

        // 🌟 核心聚合抽屉：个性化与主题中枢全景浮岛抽屉 (Personalization Hub)
        SettingsActiveSheet.THEME_HUB -> {
            SettingsFloatingIslandSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = themeHubSheetState,
                isDarkTheme = isDarkTheme
            ) {
                PersonalizationHubContent(
                    uiState = uiState,
                    isDarkTheme = isDarkTheme,
                    onSetDynamicColor = onSetDynamicColor,
                    onSetAppColorTheme = onSetAppColorTheme,
                    onSetAtmosphereTheme = onSetAtmosphereTheme,
                    onUpdateTheme = onUpdateTheme,
                    onApplyThemeBundle = onApplyThemeBundle,
                    onClose = { activeSheet = SettingsActiveSheet.NONE }
                )
            }
        }

        // 抽屉 1：全景环境流光氛围切换底纸 (Atmosphere Sheet)
        SettingsActiveSheet.ATMOSPHERE -> {
            SettingsFloatingIslandSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = atmosphereSheetState,
                isDarkTheme = isDarkTheme
            ) {
                Text(
                    text = "环境流光氛围",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "背景渐变光效，即时生效",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AtmosphereTheme.entries.forEach { theme ->
                        val isSelected = uiState.atmosphereTheme == theme

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.08f)
                            else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(
                                    alpha = 0.12f
                                )
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .bouncyClickable(
                                    scaleDown = 0.98f,
                                    hapticStyle = HapticStyle.CONFIRM,
                                    onClick = {
                                        onSetAtmosphereTheme(theme)
                                        activeSheet = SettingsActiveSheet.NONE
                                    }
                                )
                                .testTag("atmosphere_item_${theme.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    // 双色渐变微晶预览胶囊
                                    Box(
                                        modifier = Modifier
                                            .size(width = 38.dp, height = 26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(theme.previewPrimary, theme.previewSecondary)
                                                )
                                            )
                                            .border(
                                                0.8.dp,
                                                if (isDarkTheme) Color(0x33FFFFFF) else Color(0x18000000),
                                                RoundedCornerShape(8.dp)
                                            )
                                    )

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = theme.displayName,
                                                fontSize = 14.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                            )
                                            if (isSelected) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                SettingChipBadge(
                                                    text = "当前生效",
                                                    tint = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(3.dp))
                                        Text(
                                            text = theme.description,
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                        )
                                    }
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = AppIcons.Action.Check,
                                        contentDescription = "已生效",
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

        SettingsActiveSheet.THEME -> {
            SettingsFloatingIslandSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = themeSheetState,
                isDarkTheme = isDarkTheme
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

        SettingsActiveSheet.FONT -> {
            SettingsFloatingIslandSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = fontSheetState,
                isDarkTheme = isDarkTheme
            ) {
                Text(
                    text = "代码展示与编辑字体",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "选择编辑器排版字体，全端同步生效",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                                    hapticStyle = HapticStyle.NONE,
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
                                        if (isSelected) BrandCyan.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline.copy(
                                            alpha = 0.15f
                                        )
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

        // 抽屉 3.5：代码空格显示模式底纸 (Whitespace Mode Sheet)
        // 对标桌面级 VS Code 的 editor.renderWhitespace 配置项
        SettingsActiveSheet.WHITESPACE_MODE -> {
            SettingsFloatingIslandSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = whitespaceSheetState,
                isDarkTheme = isDarkTheme
            ) {
                Text(
                    text = "代码空格显示模式",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "控制缩进与空格的可见性（同 VS Code）",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CodeWhitespaceMode.entries.forEach { mode ->
                        val isSelected = uiState.whitespaceMode == mode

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
                                    hapticStyle = HapticStyle.NONE,
                                    onClick = {
                                        haptics.confirm()
                                        onUpdateWhitespaceMode(mode)
                                        activeSheet = SettingsActiveSheet.NONE
                                    }
                                )
                                .testTag("whitespace_item_${mode.id.lowercase()}")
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
                                                tint = BrandBlue,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                        }
                                        Text(
                                            text = mode.displayName,
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) BrandBlue else MaterialTheme.colorScheme.onSurface
                                        )
                                    }

                                    SettingChipBadge(
                                        text = mode.vsCodeKey,
                                        tint = if (isSelected) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        isMonospace = true
                                    )
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = mode.subtitle,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 抽屉 4：文件仓库排布风格切换底纸 (Folder Layout Sheet)
        // 允许用户在“现代层叠画廊 (Modern Gallery)”与“极客经典树形 (Classic Tree)”之间随心选择
        SettingsActiveSheet.FOLDER_LAYOUT -> {
            SettingsFloatingIslandSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = folderLayoutSheetState,
                isDarkTheme = isDarkTheme
            ) {
                Text(
                    text = "文件仓库展示风格",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "选择文件仓库的展示风格",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(18.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // 选项 1：现代化多视图模式（画廊卡片网格 + 面包屑下钻，为单手大屏优化）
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
                                hapticStyle = HapticStyle.NONE,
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
                                        text = "现代化层叠画廊",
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
                                    text = "卡片网格布局，单手操作友好",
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

                    // 选项 2：极客树形视图模式（经典缩进式目录树，适合复杂工程结构）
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
                                hapticStyle = HapticStyle.NONE,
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
                                    text = "经典树形目录，层次清晰，适合深度结构浏览",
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

        // 抽屉 5：全量代码数据资产离线导出底纸 (Export Sheet)
        // 遵循 Android SAF (Storage Access Framework) 规范，支持本地物理文件落盘与系统多渠道安全分享
        SettingsActiveSheet.EXPORT -> {
            SettingsFloatingIslandSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = exportSheetState,
                isDarkTheme = isDarkTheme
            ) {
                Text(
                    text = "数据资产导出与备份",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "共 ${uiState.snippets.size} 个片段，支持存文件或分享至其他应用",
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
                                    text = "系统文件选择器选择保存位置",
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
                                    text = "通过系统分享面板发送至其他应用",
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
                                hapticStyle = HapticStyle.NONE,
                                onClick = {
                                    activeSheet = SettingsActiveSheet.NONE
                                    coroutineScope.launch(Dispatchers.IO) {
                                        val bundle = buildExportMarkdown(uiState.snippets)
                                        withContext(Dispatchers.Main) {
                                            val clipboard =
                                                context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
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
                                    text = "将全部代码复制至剪贴板，随处粘贴",
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 抽屉 7：AI 智能伴写中枢全量配置底纸 (AiConfig Floating Island Sheet)
        SettingsActiveSheet.AI_CONFIG -> {
            SettingsFloatingIslandSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = aiConfigSheetState,
                isDarkTheme = isDarkTheme
            ) {
                // 顶部标题栏与完成按键
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Editor.AiSparkle,
                                contentDescription = null,
                                tint = BrandCyan,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "AI 智能伴写配置",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "服务商 · API Key · 连通性测试",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 右上角微晶“完成”按键
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = BrandCyan.copy(alpha = 0.12f),
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            BrandCyan.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier.bouncyClickable(
                            scaleDown = 0.92f,
                            hapticStyle = HapticStyle.CONFIRM,
                            onClick = { activeSheet = SettingsActiveSheet.NONE }
                        )
                    ) {
                        Text(
                            text = "完成",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandCyan,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // 抽屉内部可滚动配置列表
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 0. AI 伴写服务总开关微晶卡片 (Master Switch Card)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDarkTheme) Color(0xFF141A24) else MaterialTheme.colorScheme.surfaceVariant.copy(
                            alpha = 0.45f
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            if (uiState.aiConfig.isEnabled) BrandCyan.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(
                                alpha = 0.12f
                            )
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        SettingSwitchRow(
                            title = "启用 AI 伴写服务",
                            subtitle = if (uiState.aiConfig.isEnabled) {
                                "代码补全与智能排错已激活"
                            } else {
                                "已暂停 · 配置与密钥保留不变"
                            },
                            icon = AppIcons.Editor.AiSparkle,
                            iconTint = if (uiState.aiConfig.isEnabled) BrandCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                alpha = 0.5f
                            ),
                            checked = uiState.aiConfig.isEnabled,
                            enabled = true,
                            onCheckedChange = {
                                haptics.confirm()
                                onUpdateAiConfig(uiState.aiConfig.copy(isEnabled = !uiState.aiConfig.isEnabled))
                            },
                            modifier = Modifier.testTag("switch_ai_enabled")
                        )
                    }

                    // 1. 模型服务商选择器 (Provider Segmented Control)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "模型服务商",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = uiState.aiConfig.provider.displayName,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = BrandCyan
                            )
                        }

                        val providers = listOf(
                            AiProvider.DEEPSEEK to "DeepSeek",
                            AiProvider.OPENAI to "OpenAI",
                            AiProvider.CUSTOM to "自定义"
                        )
                        val selectedIdx =
                            providers.indexOfFirst { it.first == uiState.aiConfig.provider }.coerceAtLeast(0)

                        AppSegmentedControl(
                            items = providers,
                            selectedIndex = selectedIdx,
                            onItemSelected = { idx ->
                                val newProvider = providers[idx].first
                                val newModel =
                                    if (newProvider != AiProvider.CUSTOM) newProvider.defaultModel else uiState.aiConfig.modelName
                                onUpdateAiConfig(uiState.aiConfig.copy(provider = newProvider, modelName = newModel))
                            },
                            itemLabel = { it.second }
                        )
                    }

                    // 自定义 Base URL（仅当选择自定义服务商时以平滑微晶输入条展开）
                    val aiFieldBg = if (isDarkTheme) HyperNoteSearchBgDark else HyperNoteSearchBgLight
                    val aiFieldBorder = if (isDarkTheme) HyperNoteBorderDark else HyperNoteBorderLight
                    val aiAccentColor = MaterialTheme.colorScheme.primary

                    if (uiState.aiConfig.provider == AiProvider.CUSTOM) {
                        var customUrlInput by remember(uiState.aiConfig.customBaseUrl) { mutableStateOf(uiState.aiConfig.customBaseUrl) }
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = "自定义 API 代理端点 (Base URL)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(aiFieldBg)
                                    .border(
                                        width = 0.8.dp,
                                        color = aiFieldBorder,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicTextField(
                                    value = customUrlInput,
                                    onValueChange = {
                                        customUrlInput = it
                                        onUpdateAiConfig(uiState.aiConfig.copy(customBaseUrl = it.trim()))
                                    },
                                    textStyle = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(aiAccentColor),
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { inner ->
                                        if (customUrlInput.isEmpty()) {
                                            Text(
                                                text = "https://api.openai.com/v1/",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            )
                                        }
                                        inner()
                                    }
                                )
                            }
                        }
                    }

                    // 2. 选用模型版本 (Model Selection & Chips)
                    var modelNameInput by remember(uiState.aiConfig.modelName) { mutableStateOf(uiState.aiConfig.modelName) }
                    var isCustomModelExpanded by remember { mutableStateOf(false) }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "选用模型",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            SettingChipBadge(
                                text = uiState.aiConfig.modelName.ifBlank { "未指定" },
                                tint = aiAccentColor,
                                isMonospace = true
                            )
                        }

                        if (uiState.aiConfig.provider.supportedModels.isNotEmpty()) {
                            val isOtherSelected = !uiState.aiConfig.provider.supportedModels.any {
                                it.equals(
                                    uiState.aiConfig.modelName,
                                    ignoreCase = true
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                uiState.aiConfig.provider.supportedModels.forEach { model ->
                                    val isSelected = uiState.aiConfig.modelName.equals(model, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (isSelected) aiAccentColor.copy(alpha = 0.14f) else aiFieldBg,
                                        border = androidx.compose.foundation.BorderStroke(
                                            0.8.dp,
                                            if (isSelected) aiAccentColor else Color.Transparent
                                        ),
                                        modifier = Modifier.bouncyClickable(
                                            scaleDown = 0.94f,
                                            hapticStyle = HapticStyle.TICK,
                                            onClick = {
                                                isCustomModelExpanded = false
                                                onUpdateAiConfig(uiState.aiConfig.copy(modelName = model))
                                            }
                                        )
                                    ) {
                                        Text(
                                            text = model,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) aiAccentColor else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }

                                // 其他模型入口微晶胶囊
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isOtherSelected || isCustomModelExpanded) aiAccentColor.copy(alpha = 0.14f) else aiFieldBg,
                                    border = androidx.compose.foundation.BorderStroke(
                                        0.8.dp,
                                        if (isOtherSelected || isCustomModelExpanded) aiAccentColor else Color.Transparent
                                    ),
                                    modifier = Modifier.bouncyClickable(
                                        scaleDown = 0.94f,
                                        hapticStyle = HapticStyle.TICK,
                                        onClick = {
                                            haptics.tick()
                                            isCustomModelExpanded = !isCustomModelExpanded
                                        }
                                    )
                                ) {
                                    Text(
                                        text = "其他模型",
                                        fontSize = 11.5.sp,
                                        color = if (isOtherSelected || isCustomModelExpanded) aiAccentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            if (isOtherSelected || isCustomModelExpanded) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(aiFieldBg)
                                        .border(
                                            width = 0.8.dp,
                                            color = aiFieldBorder,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicTextField(
                                        value = modelNameInput,
                                        onValueChange = {
                                            modelNameInput = it
                                            onUpdateAiConfig(uiState.aiConfig.copy(modelName = it.trim()))
                                        },
                                        textStyle = TextStyle(
                                            fontSize = 12.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(aiAccentColor),
                                        modifier = Modifier.weight(1f),
                                        decorationBox = { inner ->
                                            if (modelNameInput.isEmpty()) {
                                                Text(
                                                    text = "输入自定义模型标识...",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                )
                                            }
                                            inner()
                                        }
                                    )
                                }
                            }
                        } else {
                            // 自定义模型输入框
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(aiFieldBg)
                                    .border(
                                        width = 0.8.dp,
                                        color = aiFieldBorder,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicTextField(
                                    value = modelNameInput,
                                    onValueChange = {
                                        modelNameInput = it
                                        onUpdateAiConfig(uiState.aiConfig.copy(modelName = it.trim()))
                                    },
                                    textStyle = TextStyle(
                                        fontSize = 12.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(aiAccentColor),
                                    modifier = Modifier.weight(1f),
                                    decorationBox = { inner ->
                                        if (modelNameInput.isEmpty()) {
                                            Text(
                                                text = "例如：llama3.1 / mistral / deepseek-chat",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                            )
                                        }
                                        inner()
                                    }
                                )
                            }
                        }
                    }

                    // 3. 安全凭据与连通性一体舱 (Secured Key & Connection Hub)
                    var isApiKeyVisible by remember { mutableStateOf(false) }
                    var isEditingApiKey by remember { mutableStateOf(false) }
                    var apiKeyInput by remember(uiState.aiConfig.apiKey) { mutableStateOf(uiState.aiConfig.apiKey) }
                    val isApiKeyLocked = uiState.aiConfig.apiKey.isNotBlank() && !isEditingApiKey

                    var isTesting by remember { mutableStateOf(false) }
                    var testResultText by remember { mutableStateOf<String?>(null) }
                    var isTestSuccess by remember { mutableStateOf(false) }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isDarkTheme) HyperNoteSubtleBgDark else HyperNoteSubtleBgLight,
                        border = androidx.compose.foundation.BorderStroke(
                            0.6.dp,
                            aiFieldBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // 舱顶标题与安全状态
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Cloud.Lock.outlined,
                                        contentDescription = null,
                                        tint = if (uiState.aiConfig.apiKey.isNotBlank()) BrandEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "API Key 凭证",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = if (uiState.aiConfig.apiKey.isNotBlank()) "已加密保护" else "未配置",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (uiState.aiConfig.apiKey.isNotBlank()) BrandEmerald else BrandAmber
                                )
                            }

                            // 凭据栏：锁定态 vs 编辑态
                            if (isApiKeyLocked) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isDarkTheme) Color(0x1510B981) else Color(0x0A10B981))
                                        .border(
                                            width = 0.8.dp,
                                            color = BrandEmerald.copy(alpha = if (isDarkTheme) 0.3f else 0.2f),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val maskedText = remember(uiState.aiConfig.apiKey, isApiKeyVisible) {
                                        if (isApiKeyVisible) {
                                            uiState.aiConfig.apiKey
                                        } else {
                                            val raw = uiState.aiConfig.apiKey
                                            if (raw.length > 8) {
                                                "${raw.take(3)}••••••••••••••••${raw.takeLast(4)}"
                                            } else {
                                                "••••••••••••••••"
                                            }
                                        }
                                    }
                                    Text(
                                        text = maskedText,
                                        fontSize = 12.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    IconButton(
                                        onClick = {
                                            haptics.tick()
                                            isApiKeyVisible = !isApiKeyVisible
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isApiKeyVisible) AppIcons.Cloud.Visibility else AppIcons.Cloud.VisibilityOff,
                                            contentDescription = if (isApiKeyVisible) "隐藏密钥" else "查看密钥",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(2.dp))

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.bouncyClickable(
                                            scaleDown = 0.92f,
                                            hapticStyle = HapticStyle.TICK,
                                            onClick = {
                                                apiKeyInput = uiState.aiConfig.apiKey
                                                isEditingApiKey = true
                                            }
                                        )
                                    ) {
                                        Text(
                                            text = "更换",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = aiAccentColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                                        )
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(aiFieldBg)
                                        .border(
                                            width = 0.8.dp,
                                            color = aiFieldBorder,
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicTextField(
                                        value = apiKeyInput,
                                        onValueChange = {
                                            apiKeyInput = it
                                            onUpdateAiConfig(uiState.aiConfig.copy(apiKey = it.trim()))
                                        },
                                        textStyle = TextStyle(
                                            fontSize = 12.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        visualTransformation = if (isApiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                        cursorBrush = SolidColor(aiAccentColor),
                                        modifier = Modifier.weight(1f),
                                        decorationBox = { inner ->
                                            if (apiKeyInput.isEmpty()) {
                                                Text(
                                                    text = "sk-xxxxxxxx...",
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                )
                                            }
                                            inner()
                                        }
                                    )

                                    IconButton(
                                        onClick = {
                                            haptics.tick()
                                            isApiKeyVisible = !isApiKeyVisible
                                        },
                                        modifier = Modifier.size(26.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isApiKeyVisible) AppIcons.Cloud.Visibility else AppIcons.Cloud.VisibilityOff,
                                            contentDescription = if (isApiKeyVisible) "隐藏密码" else "显示密码",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }

                                    if (uiState.aiConfig.apiKey.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = "取消",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .bouncyClickable(
                                                    scaleDown = 0.92f,
                                                    hapticStyle = HapticStyle.TICK,
                                                    onClick = {
                                                        apiKeyInput = uiState.aiConfig.apiKey
                                                        isEditingApiKey = false
                                                    }
                                                )
                                                .padding(horizontal = 6.dp, vertical = 3.5.dp)
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(3.dp))

                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = BrandBlue.copy(alpha = 0.15f),
                                        modifier = Modifier.bouncyClickable(
                                            scaleDown = 0.92f,
                                            hapticStyle = HapticStyle.CONFIRM,
                                            onClick = {
                                                val trimmed = apiKeyInput.trim()
                                                onUpdateAiConfig(uiState.aiConfig.copy(apiKey = trimmed))
                                                isEditingApiKey = false
                                            }
                                        )
                                    ) {
                                        Text(
                                            text = "锁定",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = BrandBlue,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                                        )
                                    }
                                }
                            }

                            // 连通性测试与即时状态行
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = if (uiState.aiConfig.apiKey.isNotBlank()) BrandBlue.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(
                                        alpha = 0.35f
                                    ),
                                    border = androidx.compose.foundation.BorderStroke(
                                        0.8.dp,
                                        if (uiState.aiConfig.apiKey.isNotBlank()) BrandBlue.copy(alpha = 0.25f) else Color.Transparent
                                    ),
                                    modifier = Modifier.bouncyClickable(
                                        scaleDown = 0.93f,
                                        hapticStyle = HapticStyle.TICK,
                                        enabled = !isTesting && uiState.aiConfig.apiKey.isNotBlank(),
                                        onClick = {
                                            isTesting = true
                                            testResultText = null
                                            onTestAiConnection { success, message ->
                                                isTesting = false
                                                isTestSuccess = success
                                                testResultText = message
                                                if (success) haptics.confirm() else haptics.heavy()
                                            }
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        if (isTesting) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(12.dp),
                                                strokeWidth = 1.6.dp,
                                                color = BrandBlue
                                            )
                                            Text(
                                                text = "正在握手...",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = BrandBlue
                                            )
                                        } else {
                                            Icon(
                                                imageVector = AppIcons.Nav.GitSync.outlined,
                                                contentDescription = null,
                                                tint = if (uiState.aiConfig.apiKey.isNotBlank()) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                    alpha = 0.45f
                                                ),
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "测试连接",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (uiState.aiConfig.apiKey.isNotBlank()) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                                    alpha = 0.45f
                                                )
                                            )
                                        }
                                    }
                                }

                                // 连通反馈微徽标
                                if (testResultText != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background((if (isTestSuccess) BrandEmerald else BrandRose).copy(alpha = 0.12f))
                                            .padding(horizontal = 8.dp, vertical = 4.5.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isTestSuccess) AppIcons.Editor.AiSparkle else AppIcons.Cloud.Lock.outlined,
                                            contentDescription = null,
                                            tint = if (isTestSuccess) BrandEmerald else BrandRose,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = testResultText ?: "",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (isTestSuccess) BrandEmerald else BrandRose,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "验证 Key 与网关连通性",
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                }
                            }

                            // 底部安全存证说明
                            Text(
                                text = "凭证加密保存在本地沙盒，请求直达模型网关，不经由任何第三方",
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        }
                    }
                }
            }
        }

        // 抽屉 N：全局品牌配色方案色板选择器 (Color Theme Sheet)
        SettingsActiveSheet.COLOR_THEME -> {
            SettingsFloatingIslandSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = colorThemeSheetState,
                isDarkTheme = isDarkTheme
            ) {
                Text(
                    text = "品牌配色主题",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
                Text(
                    text = if (uiState.isDynamicColor) {
                        "当前正使用壁纸动态取色，轻触任意主题即可无缝切换为专属配色"
                    } else {
                        "选择整体应用的主色调与配色风格"
                    },
                    fontSize = 13.sp,
                    color = if (uiState.isDynamicColor) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                )

                // 色板网格选择区：每行两列，共三行（5 个选项，最后一行左对齐）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppColorTheme.entries.chunked(2).forEach { rowThemes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowThemes.forEach { theme ->
                                val isSelected = uiState.appColorTheme == theme
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (isDarkTheme) {
                                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 2.dp else 0.8.dp,
                                        color = if (isSelected) theme.previewPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .bouncyClickable(
                                            scaleDown = 0.94f,
                                            hapticStyle = HapticStyle.TICK,
                                            onClick = {
                                                onSetAppColorTheme(theme)
                                                activeSheet = SettingsActiveSheet.NONE
                                            }
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        // 色板预览双色点
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .background(theme.previewPrimary, CircleShape)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .background(theme.previewSecondary, CircleShape)
                                            )
                                            if (isSelected) {
                                                Spacer(Modifier.weight(1f))
                                                Icon(
                                                    imageVector = AppIcons.Action.Check,
                                                    contentDescription = null,
                                                    tint = theme.previewPrimary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                        // 主题名称
                                        Text(
                                            text = theme.displayName,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) theme.previewPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        // 描述文案
                                        Text(
                                            text = theme.description,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            // 如果当行只有 1 个（最后奇数项），补充空 weight
                            if (rowThemes.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }

        // 抽屉 N+1：主题套装联动一键切换抽屉 (Theme Bundle Sheet)
        SettingsActiveSheet.THEME_BUNDLE -> {
            SettingsFloatingIslandSheet(
                onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
                sheetState = themeBundleSheetState,
                isDarkTheme = isDarkTheme
            ) {
                Text(
                    text = "精选主题套装",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
                )
                Text(
                    text = "一键联动品牌色彩、环境流光与代码高亮三大维度",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ThemeBundle.PRESETS.forEach { bundle ->
                        val isSelected = uiState.appColorTheme == bundle.colorTheme &&
                            uiState.atmosphereTheme == bundle.atmosphereTheme &&
                            uiState.currentTheme == bundle.codeTheme

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.12f else 0.08f)
                            } else if (isDarkTheme) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 2.dp else 0.8.dp,
                                color = if (isSelected) bundle.previewPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable(
                                    scaleDown = 0.96f,
                                    hapticStyle = HapticStyle.CONFIRM,
                                    onClick = {
                                        onApplyThemeBundle(bundle)
                                        activeSheet = SettingsActiveSheet.NONE
                                    }
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // 头部：双色预览圆点 + 套装名称 + 标签 + 选中勾选
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // 双色流光圆点
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .background(bundle.previewPrimary, CircleShape)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(18.dp)
                                                .background(bundle.previewSecondary, CircleShape)
                                        )
                                    }

                                    Text(
                                        text = bundle.displayName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) bundle.previewPrimary else MaterialTheme.colorScheme.onSurface
                                    )

                                    bundle.tags.take(2).forEach { tag ->
                                        SettingChipBadge(text = tag, tint = bundle.previewPrimary)
                                    }

                                    Spacer(modifier = Modifier.weight(1f))

                                    if (isSelected) {
                                        Icon(
                                            imageVector = AppIcons.Action.Check,
                                            contentDescription = null,
                                            tint = bundle.previewPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                // 套装描述
                                Text(
                                    text = bundle.description,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 16.sp
                                )

                                // 三大维度配置详情胶囊
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val capsuleBg = if (isDarkTheme) Color(0xFF1E2638) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = capsuleBg
                                    ) {
                                        Text(
                                            text = "品牌: ${bundle.colorTheme.displayName}",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = capsuleBg
                                    ) {
                                        Text(
                                            text = "氛围: ${bundle.atmosphereTheme.displayName}",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = capsuleBg
                                    ) {
                                        Text(
                                            text = "代码: ${bundle.codeTheme.displayName}",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * 构建全量代码资产的 Markdown 聚合备份文档
 *
 * 【设计哲学与工程实现】
 * 1. 采用 buildString 单趟缓冲区构建，避免多次 String 拼接分配临时对象；
 * 2. 注入全局时间戳与统计元数据头，方便在 Obsidian、Typora、VS Code 等主流编辑器中作为离线知识库直接归档；
 * 3. 严格使用三反引号并声明编程语言 category 小写类型，确保任意 Markdown 阅读器都能正常语法着色。
 *
 * @param snippets 待导出的全量代码片段实体列表
 * @return 规范化格式的 Markdown 全文字符串
 */
private fun buildExportMarkdown(snippets: List<SnippetEntity>): String {
    val timeTag = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
    return buildString {
        // 步骤 1：写入总标题与导出环境元数据
        append("# Snippet Studio 代码资产导出合集\n\n")
        append("> 导出时间：$timeTag · 共包含 ${snippets.size} 个代码片段\n\n")

        // 步骤 2：流式遍历片段实体，排版为二级标题、标签与代码块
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
 * 工业级安全分享逻辑：
 *
 * 【Android 系统稳定性避坑指南】
 * 1. 为什么不能直接向 Intent.putExtra(EXTRA_TEXT, text) 塞入大文本？
 *    Android 系统级 IPC 通信受 Binder 事务缓冲区最大 1MB 的物理限制（跨进程传递超过 512KB~1MB 时
 *    会直接抛出 TransactionTooLargeException 导致应用瞬时崩溃闪退！）；
 * 2. 安全解决方案：
 *    - 先将聚合文本写入应用私有缓存目录 (context.cacheDir) 下的临时 .md 文件；
 *    - 借助 [FileProvider] 生成经过系统数字签名的安全 `content://` Uri 凭据；
 *    - 授予目标 App `FLAG_GRANT_READ_URI_PERMISSION` 临时只读权限；
 *    - 并在目标系统无适配应用接收或 IO 异常时，自动安全降级为复制到剪贴板，保障 100% 用户体验。
 *
 * @param context Android 上下文环境
 * @param snippets 待导出的代码资产实体列表
 * @param onToast 状态轻提示回调
 * @param coroutineScope 协程作用域，用于执行异步磁盘 IO 写入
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
            // 步骤 1：在沙箱 cacheDir 写入临时落盘文件
            val cacheFile = File(context.cacheDir, "SnippetStudio_Export_${System.currentTimeMillis()}.md")
            cacheFile.writeText(bundle, Charsets.UTF_8)

            // 步骤 2：通过 FileProvider 生成对外部应用安全的 content:// Uri
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                cacheFile
            )

            // 步骤 3：构建标准 ACTION_SEND 分享 Intent 并注入只读权限标记
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Snippet Studio Backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            // 步骤 4：调起系统级应用选择器 (System Intent Chooser)
            val chooser = Intent.createChooser(shareIntent, "分享代码片段合集")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            withContext(Dispatchers.Main) {
                try {
                    context.startActivity(chooser)
                } catch (e: Exception) {
                    // 降级策略 A：若未找到可接收该 Intent 的第三方应用，将数据安全拷贝至系统剪贴板
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("snippets_backup", bundle))
                    onToast("未发现支持接收的应用，已安全复制到剪贴板！")
                }
            }
        } catch (e: Exception) {
            // 降级策略 B：若物理磁盘 IO 或 FileProvider 出现异常，执行兜底复制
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
 * 色彩圆点指示器（配备自适应超细轮廓，保障白昼与暗夜双模式清晰边界）
 */
@Composable
private fun SwatchCircle(
    color: Color,
    size: androidx.compose.ui.unit.Dp = 13.dp
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .border(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f), CircleShape)
    )
}

/**
 * 设置页统一微晶底抽屉弹窗容器 (SettingsFloatingIslandSheet)
 *
 * 【移动端全等深屏幕与手势工效学调优】
 * 1. 顶部连续超椭圆大圆角 (topStart = 28dp, topEnd = 28dp)，契合全曲面屏幕的工业质感；
 * 2. 消除多余的全局 Insets 重复堆垫，底部平整对接全面屏手势安全区，彻底根除弹窗半空悬挂的视觉断层；
 * 3. 严格限制视窗最大高度为 78% 屏幕高度 (`screenHeight * 0.78f`)：
 *    - 为前置居中挖孔微孔摄像头预留充足物理视野，100% 根除弹窗顶部内容被微孔遮挡的痛点；
 *    - 留出充足顶部背景透光区，给用户明确的“随时向下轻滑退出”的心理安全感；
 * 4. 内嵌精致的扁平胶囊拖拽指示条与手势阻尼回弹，支持任意时刻无级手势滑动打断。
 *
 * @param onDismissRequest 弹窗关闭或向下滑动脱离视口时的触发回调
 * @param sheetState 托管 BottomSheet 展开收起动效与高度状态
 * @param isDarkTheme 当前应用主题深浅模式，用于计算背景蒙层暗度
 * @param modifier 外部布局修饰符
 * @param content 抽屉内部承载的设置业务内容 Composable 槽位
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsFloatingIslandSheet(
    onDismissRequest: () -> Unit,
    sheetState: androidx.compose.material3.SheetState,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val islandBg = if (isDarkTheme) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val islandBorder = if (isDarkTheme) HyperNoteBorderDark else HyperNoteBorderLight

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        dragHandle = null,
        scrimColor = if (isDarkTheme) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.35f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = navBarBottom + 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = CardShapeIsland,
                color = islandBg,
                shadowElevation = if (isDarkTheme) 0.dp else 10.dp,
                border = androidx.compose.foundation.BorderStroke(0.6.dp, islandBorder),
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .heightIn(max = screenHeight * 0.78f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    // 统一 36dp × 4dp 居中顶把手
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 12.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f))
                    )
                    content()
                }
            }
        }
    }
}

/**
 * 🌟 个性化与主题中枢全景浮岛面板内容 (PersonalizationHubContent)
 *
 * 【三层收敛与渐进式展开架构】：
 * 1. **顶部精选主题套装 (Theme Presets)**：联动品牌色、全景流光与代码语法高亮，一键极速换装；
 * 2. **高级细节自定义 (Advanced Customization)**：支持 Material You 动态壁纸、品牌强调色、全景流光光晕、语法着色独立微调；
 * 3. **极佳手势工效学与触觉反馈**：配备 CyberEngine tick / confirm 语义化触感，深浅模式与 OLED 纯黑自适应。
 *
 * @param uiState 全局 UI 状态实体
 * @param isDarkTheme 是否处于深色主题
 * @param onSetDynamicColor 切换动态壁纸取色
 * @param onSetAppColorTheme 切换品牌色彩主题
 * @param onSetAtmosphereTheme 切换全景背景流光
 * @param onUpdateTheme 切换代码高亮着色方案
 * @param onApplyThemeBundle 一键应用主题套装联动
 * @param onClose 关闭浮岛抽屉回调
 */
/**
 * 主题与个性化中枢分段导航模式枚举
 */
private enum class PersonalizationHubTab(val title: String) {
    PRESETS("官方精选套装"),
    CUSTOMIZE("自由深度调配")
}

/**
 * 🌟 个性化与主题中枢全景浮岛面板内容 (PersonalizationHubContent)
 *
 * 【架构创新与手势工效学调优】：
 * 1. **双模微晶分段器 (Segmented Control)**：将一键联动套装与深度自定义彻底解耦，面板高度骤降 70%，消除纵向滑动疲劳；
 * 2. **官方精选套装 (Theme Presets)**：5 款精品预设一屏完整收敛，单手点选即生效；
 * 3. **自由深度调配 (Advanced Customization)**：流光与代码语法高亮全面升级为【横向微晶卡片画廊 (Horizontal Carousel)】；
 * 4. **大字号与动态避让**：彻底解决 Material You 标题裁切，底部预留 32dp 安全间距避让系统手势横条。
 */
@Composable
private fun PersonalizationHubContent(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetAppColorTheme: (AppColorTheme) -> Unit,
    onSetAtmosphereTheme: (AtmosphereTheme) -> Unit,
    onUpdateTheme: (CodeThemeType) -> Unit,
    onApplyThemeBundle: (ThemeBundle) -> Unit,
    onClose: () -> Unit
) {
    val haptics = rememberAppHaptics()
    var selectedTab by remember { mutableStateOf(PersonalizationHubTab.PRESETS) }

    // 顶部标题栏与“完成”微晶按键
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Settings.Palette.outlined,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "主题与个性化",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "精选套装一键换装 · 深度细节自选调校",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 右上角微晶“完成”按键
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
            border = androidx.compose.foundation.BorderStroke(
                0.8.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
            ),
            modifier = Modifier.bouncyClickable(
                scaleDown = 0.92f,
                hapticStyle = HapticStyle.CONFIRM,
                onClick = onClose
            )
        ) {
            Text(
                text = "完成",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }

    // 顶部胶囊分段控制器 (Segmented Control)
    AppSegmentedControl(
        items = PersonalizationHubTab.entries,
        selectedIndex = selectedTab.ordinal,
        onItemSelected = { index ->
            selectedTab = PersonalizationHubTab.entries[index]
        },
        itemLabel = { it.title },
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 14.dp)
    )

    // 双视图 120Hz 渐变切换
    Crossfade(
        targetState = selectedTab,
        label = "PersonalizationTabCrossfade"
    ) { currentTab ->
        when (currentTab) {
            PersonalizationHubTab.PRESETS -> {
                // ==========================================
                // 视图 1：官方精选主题套装 (Theme Presets)
                // ==========================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "官方精选推荐",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "色彩 · 流光 · 语法整体联动",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }

                    // 套装列表（垂直整行紧凑卡片，单手操作极其舒适）
                    ThemeBundle.PRESETS.forEach { bundle ->
                        val isSelected = !uiState.isDynamicColor &&
                            uiState.appColorTheme == bundle.colorTheme &&
                            uiState.atmosphereTheme == bundle.atmosphereTheme &&
                            uiState.currentTheme == bundle.codeTheme

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.12f else 0.08f)
                            } else if (isDarkTheme) {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            border = androidx.compose.foundation.BorderStroke(
                                width = if (isSelected) 1.8.dp else 0.8.dp,
                                color = if (isSelected) bundle.previewPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bouncyClickable(
                                    scaleDown = 0.97f,
                                    hapticStyle = HapticStyle.CONFIRM,
                                    onClick = {
                                        onApplyThemeBundle(bundle)
                                    }
                                )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // 双色微晶流光预览块
                                Box(
                                    modifier = Modifier
                                        .size(width = 32.dp, height = 22.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(
                                            Brush.linearGradient(listOf(bundle.previewPrimary, bundle.previewSecondary))
                                        )
                                        .border(
                                            0.8.dp,
                                            if (isDarkTheme) Color(0x33FFFFFF) else Color(0x18000000),
                                            RoundedCornerShape(6.dp)
                                        )
                                )

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = bundle.displayName,
                                            fontSize = 13.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) bundle.previewPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        bundle.tags.take(2).forEach { tag ->
                                            SettingChipBadge(text = tag, tint = bundle.previewPrimary)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = bundle.description,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = AppIcons.Action.Check,
                                        contentDescription = "当前已应用",
                                        tint = bundle.previewPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    // 底部手势条安全避让
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
            PersonalizationHubTab.CUSTOMIZE -> {
                // ==========================================
                // 视图 2：自由深度调配 (Advanced Customization)
                // ==========================================
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // 1. Material You 动态壁纸取色开关（仅 Android 12+ 设备可用）
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
                            border = androidx.compose.foundation.BorderStroke(
                                0.8.dp,
                                MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SettingSwitchRow(
                                title = "Material You 壁纸取色",
                                subtitle = if (uiState.isDynamicColor) "已从系统壁纸提取主题主色调" else "停用壁纸取色，应用下方自定义色彩",
                                icon = AppIcons.Settings.Palette.outlined,
                                iconTint = if (uiState.isDynamicColor) BrandEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                checked = uiState.isDynamicColor,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                enabled = true,
                                onCheckedChange = { enabled ->
                                    haptics.confirm()
                                    onSetDynamicColor(enabled)
                                }
                            )
                        }
                    }

                    // 2. 品牌强调色彩 (Brand Color)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "品牌强调色彩",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (uiState.isDynamicColor) "当前由壁纸主导" else "当前：${uiState.appColorTheme.displayName}",
                                fontSize = 11.5.sp,
                                color = if (uiState.isDynamicColor) BrandAmber else MaterialTheme.colorScheme.primary
                            )
                        }

                        // 品牌强调色网格 (自适应双列)
                        AppColorTheme.entries.chunked(2).forEach { rowThemes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowThemes.forEach { theme ->
                                    val isSelected = !uiState.isDynamicColor && uiState.appColorTheme == theme
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) theme.previewPrimary.copy(alpha = 0.12f)
                                        else if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                        else MaterialTheme.colorScheme.surface,
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = if (isSelected) 1.5.dp else 0.6.dp,
                                            color = if (isSelected) theme.previewPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .bouncyClickable(
                                                scaleDown = 0.95f,
                                                hapticStyle = HapticStyle.TICK,
                                                onClick = {
                                                    onSetAppColorTheme(theme)
                                                }
                                            )
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            SwatchCircle(theme.previewPrimary)
                                            Text(
                                                text = theme.displayName,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) theme.previewPrimary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = AppIcons.Action.Check,
                                                    contentDescription = null,
                                                    tint = theme.previewPrimary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                if (rowThemes.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // 3. 全景背景流光氛围 (横向微晶画廊 Horizontal Carousel)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "全景背景流光氛围",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "当前：${uiState.atmosphereTheme.displayName}",
                                fontSize = 11.5.sp,
                                color = uiState.atmosphereTheme.previewPrimary
                            )
                        }

                        // 横向微晶色卡流
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AtmosphereTheme.entries.forEach { theme ->
                                val isSelected = uiState.atmosphereTheme == theme
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) theme.previewPrimary.copy(alpha = 0.12f)
                                    else if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 1.5.dp else 0.8.dp,
                                        color = if (isSelected) theme.previewPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                                    ),
                                    modifier = Modifier
                                        .width(116.dp)
                                        .bouncyClickable(
                                            scaleDown = 0.95f,
                                            hapticStyle = HapticStyle.TICK,
                                            onClick = {
                                                onSetAtmosphereTheme(theme)
                                            }
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // 微晶流光色块
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(26.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(
                                                    Brush.linearGradient(listOf(theme.previewPrimary, theme.previewSecondary))
                                                )
                                                .border(
                                                    0.6.dp,
                                                    if (isDarkTheme) Color(0x44FFFFFF) else Color(0x22000000),
                                                    RoundedCornerShape(6.dp)
                                                )
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = theme.displayName,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) theme.previewPrimary else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = AppIcons.Action.Check,
                                                    contentDescription = null,
                                                    tint = theme.previewPrimary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 4. 代码高亮语法主题 (横向微晶画廊 Horizontal Carousel)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "代码高亮语法主题",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "当前：${uiState.currentTheme.displayName}",
                                fontSize = 11.5.sp,
                                color = BrandPurple
                            )
                        }

                        // 横向微晶代码主题色卡流
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CodeThemeType.entries.forEach { theme ->
                                val isSelected = uiState.currentTheme == theme
                                val colors = CodeThemes.getTheme(theme)

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) BrandPurple.copy(alpha = 0.12f)
                                    else if (isDarkTheme) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    else MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 1.5.dp else 0.8.dp,
                                        color = if (isSelected) BrandPurple else MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)
                                    ),
                                    modifier = Modifier
                                        .width(128.dp)
                                        .bouncyClickable(
                                            scaleDown = 0.95f,
                                            hapticStyle = HapticStyle.TICK,
                                            onClick = {
                                                onUpdateTheme(theme)
                                            }
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.padding(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        // 4 色语法高亮微圆点条
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(26.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(colors.background)
                                                .border(
                                                    0.6.dp,
                                                    if (isDarkTheme) Color(0x33FFFFFF) else Color(0x18000000),
                                                    RoundedCornerShape(6.dp)
                                                )
                                                .padding(horizontal = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            SwatchCircle(colors.keyword, size = 7.dp)
                                            SwatchCircle(colors.string, size = 7.dp)
                                            SwatchCircle(colors.function, size = 7.dp)
                                            SwatchCircle(colors.comment, size = 7.dp)
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = theme.displayName,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) BrandPurple else MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = AppIcons.Action.Check,
                                                    contentDescription = null,
                                                    tint = BrandPurple,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // 底部手势安全边距
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }
}

