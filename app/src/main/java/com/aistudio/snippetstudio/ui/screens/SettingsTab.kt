package com.aistudio.snippetstudio.ui.screens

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
import com.aistudio.snippetstudio.data.model.AiConfig
import com.aistudio.snippetstudio.data.model.AiProvider
import com.aistudio.snippetstudio.data.model.AppColorTheme
import com.aistudio.snippetstudio.data.model.ThemeBundle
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
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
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
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.aistudio.snippetstudio.data.model.AppThemeMode
import com.aistudio.snippetstudio.data.model.AtmosphereTheme
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.CodeThemes
import com.aistudio.snippetstudio.data.model.FolderLayoutMode
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.Brush
import com.aistudio.snippetstudio.ui.components.AppSegmentedControl
import com.aistudio.snippetstudio.ui.components.SettingChipBadge
import com.aistudio.snippetstudio.ui.components.SettingDivider
import com.aistudio.snippetstudio.ui.components.SettingGroupCard
import com.aistudio.snippetstudio.ui.components.SettingRowItem
import androidx.compose.runtime.derivedStateOf
import com.aistudio.snippetstudio.ui.components.SettingSectionHeader
import com.aistudio.snippetstudio.ui.components.settings.SettingsFloatingIslandSheet
import com.aistudio.snippetstudio.ui.components.settings.SettingsMiniCodePreviewCard
import com.aistudio.snippetstudio.ui.components.settings.SettingsQuickStatusBento
import com.aistudio.snippetstudio.ui.components.settings.SettingsStickyTopBar
import com.aistudio.snippetstudio.ui.theme.LocalAppBackdropState
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropSource
import com.aistudio.snippetstudio.ui.theme.rememberHyperOsBackdropState
import com.aistudio.snippetstudio.ui.components.SettingSwitchRow
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandPurple
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.CardShapeIsland
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import com.aistudio.snippetstudio.data.model.CodeFontType
import com.aistudio.snippetstudio.data.model.CodeWhitespaceMode
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import com.aistudio.snippetstudio.ui.viewmodel.SnippetUiState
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
import com.aistudio.snippetstudio.ui.screens.settings.PersonalizationHubContent
import com.aistudio.snippetstudio.ui.screens.settings.SwatchCircle
import com.aistudio.snippetstudio.ui.screens.settings.buildExportMarkdown
import com.aistudio.snippetstudio.ui.screens.settings.performSafeExportShare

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
    isGlassBlurEnabled: Boolean = true,
    onSetGlassBlurEnabled: (Boolean) -> Unit = {},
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
    val showStickyTitle by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 48
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_settings")
    ) {
    val settingsBackdropState = rememberHyperOsBackdropState()
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().hyperOsBackdropSource(settingsBackdropState),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = statusBarTop + 56.dp,
            bottom = navBarBottom + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 首行大标题 + 首屏工作台状态 Bento 胶囊卡（0 滚动直达云同步 / AI 伴写 / 本地资产）
        item(key = "settings_hero_header") {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "设置",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.6).sp,
                    modifier = Modifier.padding(start = 2.dp, bottom = 12.dp)
                )

                SettingsQuickStatusBento(
                    uiState = uiState,
                    isDarkTheme = isDarkTheme,
                    onOpenSync = onNavigateToSync,
                    onOpenAiConfig = {
                        haptics.tick()
                        activeSheet = SettingsActiveSheet.AI_CONFIG
                    },
                    onOpenExport = {
                        if (uiState.snippets.isEmpty()) {
                            onToast("当前本地暂无可导出的代码片段")
                        } else {
                            activeSheet = SettingsActiveSheet.EXPORT
                        }
                    }
                )
            }
        }

        // ==========================================
        // 分组一：外观与排版 (Appearance & Typography)
        // 整合外观模式、主题与个性化、代码字体与空格显示模式
        // ==========================================
        item(key = "settings_group_appearance") {
            SettingSectionHeader(title = "外观与排版")

            SettingGroupCard(isDarkTheme = isDarkTheme) {
                val primary = MaterialTheme.colorScheme.primary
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

                // 2. 主题与个性化中枢单行入口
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
                    iconTint = if (uiState.isDynamicColor) primary else uiState.appColorTheme.previewPrimary,
                    showChevron = true,
                    trailingContent = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SwatchCircle(if (uiState.isDynamicColor) primary else uiState.appColorTheme.previewPrimary)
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

                SettingDivider()

                // 3. 代码显示字体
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

                // 4. 代码空格显示模式 (对标 VS Code)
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

                // 5. 全局实时透底毛玻璃总开关（Android 12+ 硬件 RenderEffect，零重启生效）
                SettingSwitchRow(
                    title = "毛玻璃通透特效",
                    subtitle = if (isGlassBlurEnabled) "浮层与顶栏启用实时局部模糊" else "已切换为纯净微晶底板",
                    icon = AppIcons.Settings.Palette.outlined,
                    iconTint = primary,
                    checked = isGlassBlurEnabled,
                    enabled = true,
                    onCheckedChange = { checked ->
                        haptics.switchToggle(checked = checked)
                        onSetGlassBlurEnabled(checked)
                    },
                    modifier = Modifier.testTag("switch_glass_blur")
                )
            }
        }

        // ==========================================
        // 分组二：交互与习惯 (Interactions & Habits)
        // 整合 HTML 默认打开方式、仓库默认排布与仿生触觉反馈
        // ==========================================
        item(key = "settings_group_interactions") {
            SettingSectionHeader(title = "交互与习惯")

            SettingGroupCard(
                isDarkTheme = isDarkTheme,
                modifier = Modifier.testTag("card_haptic_settings")
            ) {
                // 1. HTML 卡片默认打开方式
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



                SettingDivider()

                // 3. 系统仿生触觉反馈总开关
                SettingSwitchRow(
                    title = "系统触觉反馈",
                    subtitle = if (uiState.isHapticFeedbackEnabled) {
                        "CyberEngine 线性马达已启用"
                    } else {
                        "触觉反馈已关闭"
                    },
                    icon = AppIcons.Settings.Vibration.outlined,
                    iconTint = BrandPurple,
                    checked = uiState.isHapticFeedbackEnabled,
                    enabled = true,
                    onCheckedChange = {
                        if (!uiState.isHapticFeedbackEnabled) {
                            haptics.switchToggle(checked = true)
                        }
                        onToggleHapticFeedback()
                    },
                    modifier = Modifier.testTag("switch_haptic_feedback")
                )

                // 按需折叠触觉原语试音舱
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
                                    text = if (isHapticLabExpanded) "收起" else "试震体验",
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
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 65.dp, end = 16.dp, bottom = 12.dp),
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

        // ==========================================
        // 分组三：数据与安全 (Data, Backup & Safety)
        // 收敛同步入口、Markdown 导出、示例载入与克制隔离的清空操作
        // ==========================================
        item(key = "settings_group_data") {
            SettingSectionHeader(title = "数据与安全")

            SettingGroupCard(isDarkTheme = isDarkTheme) {
                val primary = MaterialTheme.colorScheme.primary
                SettingRowItem(
                    title = "载入官方示例",
                    subtitle = "预置多语言常用代码样例",
                    icon = AppIcons.Cloud.Download.outlined,
                    iconTint = BrandEmerald,
                    showChevron = true,
                    onClick = onLoadSampleSnippets,
                    modifier = Modifier.testTag("btn_load_sample_snippets")
                )

                SettingDivider()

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
                    com.aistudio.snippetstudio.ui.components.AppBrandLogo(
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
                                "SnippetStudio v${com.aistudio.snippetstudio.BuildConfig.APP_VERSION_NAME} | HyperOS 4 & Xiaomi 17 | Theme: ${uiState.currentTheme.name} | Font: ${uiState.codeFont.name} | Snippets: ${uiState.snippets.size}"
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(ClipData.newPlainText("snippet_diag", diagnosticInfo))
                            onToast("已复制系统诊断信息至剪贴板")
                        }
                    )
                ) {
                    Text(
                        text = "v${com.aistudio.snippetstudio.BuildConfig.APP_VERSION_NAME} · 点击复制诊断信息",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }

    // 顶部固定吸顶返回栏（滚离大标题后渐显紧凑标题与底分割线，轻触空白区平滑回顶）
    SettingsStickyTopBar(
        showCompactTitle = showStickyTitle,
        statusBarTop = statusBarTop,
        isDarkTheme = isDarkTheme,
        onNavigateBack = onNavigateBack,
        onScrollToTop = {
            if (showStickyTitle) {
                haptics.tick()
                coroutineScope.launch {
                    listState.animateScrollToItem(0)
                }
            }
        },
        backdropState = settingsBackdropState,
        modifier = Modifier.align(Alignment.TopCenter)
    )

    // =======================================================================
    // 步骤 5：同级实时毛玻璃悬浮岛挂载区 (HyperOS 4 Glass Floating Island)
    // 挂载于 settingsBackdropState 同级 Box 内，确保所有二级弹窗共享实时透底模糊与弹簧进退场
    // =======================================================================
    var cachedSheet by remember { mutableStateOf(SettingsActiveSheet.NONE) }
    if (activeSheet != SettingsActiveSheet.NONE) {
        cachedSheet = activeSheet
    }
    val displaySheet = if (activeSheet != SettingsActiveSheet.NONE) activeSheet else cachedSheet

    CompositionLocalProvider(LocalAppBackdropState provides settingsBackdropState) {
        SettingsFloatingIslandSheet(
            visible = activeSheet != SettingsActiveSheet.NONE,
            onDismissRequest = { activeSheet = SettingsActiveSheet.NONE },
            isDarkTheme = isDarkTheme
        ) {
            when (displaySheet) {
                SettingsActiveSheet.NONE -> {}

        // 🌟 核心聚合抽屉：个性化与主题中枢全景浮岛抽屉 (Personalization Hub)
        SettingsActiveSheet.THEME_HUB -> {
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

        // 抽屉 1：全景环境流光氛围切换底纸 (Atmosphere Sheet)
        SettingsActiveSheet.ATMOSPHERE -> {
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

        SettingsActiveSheet.THEME -> {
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

        SettingsActiveSheet.FONT -> {
            Text(
                text = "代码展示与编辑字体",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "选择编辑器排版字体，全端同步生效",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            SettingsMiniCodePreviewCard(
                codeThemeType = uiState.currentTheme,
                codeFont = uiState.codeFont,
                whitespaceMode = uiState.whitespaceMode,
                isDarkTheme = isDarkTheme
            )

            Spacer(modifier = Modifier.height(12.dp))

            val groupShape = RoundedCornerShape(18.dp)
            val groupFill = if (isDarkTheme) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.58f)
            val groupBorder = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
            val dividerColor = if (isDarkTheme) Color(0x16FFFFFF) else Color(0x0D000000)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .clip(groupShape)
                    .background(groupFill)
                    .border(0.6.dp, groupBorder, groupShape)
            ) {
                CodeFontType.entries.forEachIndexed { idx, font ->
                    val isSelected = uiState.codeFont == font
                    val accent = MaterialTheme.colorScheme.primary
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .bouncyClickable(
                                scaleDown = 0.985f,
                                hapticStyle = HapticStyle.CONFIRM,
                                onClick = {
                                    onUpdateCodeFont(font)
                                    activeSheet = SettingsActiveSheet.NONE
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("font_item_${font.id.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = font.displayName,
                                fontSize = 14.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = font.subtitle,
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.70f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "01Aa",
                            fontFamily = font.toFontFamily(),
                            fontWeight = font.toFontWeight(),
                            fontSize = 12.sp,
                            color = if (isSelected) accent.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = AppIcons.Action.Check,
                                contentDescription = "已选择",
                                tint = accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    if (idx < CodeFontType.entries.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(0.5.dp)
                                .background(dividerColor)
                        )
                    }
                }
            }
        }

        SettingsActiveSheet.WHITESPACE_MODE -> {
            Text(
                text = "代码空格显示模式",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "控制缩进与空格的可见性（同 VS Code）",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
            )

            Spacer(modifier = Modifier.height(12.dp))

            SettingsMiniCodePreviewCard(
                codeThemeType = uiState.currentTheme,
                codeFont = uiState.codeFont,
                whitespaceMode = uiState.whitespaceMode,
                isDarkTheme = isDarkTheme
            )

            Spacer(modifier = Modifier.height(12.dp))

            val groupShape = RoundedCornerShape(18.dp)
            val groupFill = if (isDarkTheme) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.58f)
            val groupBorder = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
            val dividerColor = if (isDarkTheme) Color(0x16FFFFFF) else Color(0x0D000000)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .clip(groupShape)
                    .background(groupFill)
                    .border(0.6.dp, groupBorder, groupShape)
            ) {
                CodeWhitespaceMode.entries.forEachIndexed { idx, mode ->
                    val isSelected = uiState.whitespaceMode == mode
                    val accent = MaterialTheme.colorScheme.primary
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .bouncyClickable(
                                scaleDown = 0.985f,
                                hapticStyle = HapticStyle.CONFIRM,
                                onClick = {
                                    onUpdateWhitespaceMode(mode)
                                    activeSheet = SettingsActiveSheet.NONE
                                }
                            )
                            .padding(horizontal = 16.dp, vertical = 11.dp)
                            .testTag("whitespace_item_${mode.id.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = mode.displayName,
                            fontSize = 14.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) accent else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        SettingChipBadge(
                            text = mode.vsCodeKey,
                            tint = if (isSelected) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            isMonospace = true
                        )
                        if (isSelected) {
                            Spacer(modifier = Modifier.width(10.dp))
                            Icon(
                                imageVector = AppIcons.Action.Check,
                                contentDescription = "已选择",
                                tint = accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                    if (idx < CodeWhitespaceMode.entries.lastIndex) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp)
                                .height(0.5.dp)
                                .background(dividerColor)
                        )
                    }
                }
            }
        }

        SettingsActiveSheet.EXPORT -> {
            Text(
                text = "数据资产导出与备份",
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "共 ${uiState.snippets.size} 个片段，支持存文件或分享至其他应用",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
            )

            Spacer(modifier = Modifier.height(14.dp))

            val groupShape = RoundedCornerShape(18.dp)
            val groupFill = if (isDarkTheme) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.58f)
            val groupBorder = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
            val dividerColor = if (isDarkTheme) Color(0x16FFFFFF) else Color(0x0D000000)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(groupShape)
                    .background(groupFill)
                    .border(0.6.dp, groupBorder, groupShape)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .bouncyClickable(
                            scaleDown = 0.985f,
                            hapticStyle = HapticStyle.CONFIRM,
                            onClick = {
                                activeSheet = SettingsActiveSheet.NONE
                                val timeTag = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                                exportDocumentLauncher.launch("SnippetStudio_Backup_$timeTag.md")
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("btn_export_save_file"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Export.outlined,
                        contentDescription = null,
                        tint = BrandBlue,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "另存为 Markdown 文件 (.md)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "系统文件选择器选择保存位置",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.70f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 47.dp, end = 16.dp)
                        .height(0.5.dp)
                        .background(dividerColor)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .bouncyClickable(
                            scaleDown = 0.985f,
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
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("btn_export_share_app"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Share.outlined,
                        contentDescription = null,
                        tint = BrandEmerald,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "安全分享至其他应用",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "通过系统分享面板发送",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.70f)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 47.dp, end = 16.dp)
                        .height(0.5.dp)
                        .background(dividerColor)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .bouncyClickable(
                            scaleDown = 0.985f,
                            hapticStyle = HapticStyle.CONFIRM,
                            onClick = {
                                activeSheet = SettingsActiveSheet.NONE
                                coroutineScope.launch(Dispatchers.IO) {
                                    val bundle = buildExportMarkdown(uiState.snippets)
                                    withContext(Dispatchers.Main) {
                                        val clipboard =
                                            context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = ClipData.newPlainText("snippets_backup", bundle)
                                        clipboard.setPrimaryClip(clip)
                                        onToast("已将全部代码片段聚合文本安全复制到剪贴板！")
                                    }
                                }
                            }
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("btn_export_copy_clipboard"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Copy.outlined,
                        contentDescription = null,
                        tint = BrandPurple,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "复制全部 Markdown 到剪贴板",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "纯文本聚合副本，即贴即用",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.70f)
                        )
                    }
                }
            }
        }

        // 抽屉 7：AI 智能伴写中枢全量配置底纸 (AiConfig Floating Island Sheet)
        SettingsActiveSheet.AI_CONFIG -> {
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

                    // 右上角轻透微晶“完成”胶囊
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = BrandCyan.copy(alpha = if (isDarkTheme) 0.16f else 0.10f),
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
                    val aiPanelFill = if (isDarkTheme) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.58f)
                    val aiPanelBorder = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = aiPanelFill,
                        border = androidx.compose.foundation.BorderStroke(0.6.dp, aiPanelBorder),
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
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                uiState.aiConfig.provider.supportedModels.forEach { model ->
                                    val isSelected = uiState.aiConfig.modelName.equals(model, ignoreCase = true)
                                    Surface(
                                        shape = RoundedCornerShape(9.dp),
                                        color = if (isSelected) aiAccentColor.copy(alpha = 0.12f) else aiPanelFill,
                                        border = androidx.compose.foundation.BorderStroke(
                                            0.8.dp,
                                            if (isSelected) aiAccentColor.copy(alpha = 0.55f) else aiPanelBorder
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
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (isSelected) aiAccentColor else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                // 自定义模型入口微晶胶囊（单行防折行）
                                Surface(
                                    shape = RoundedCornerShape(9.dp),
                                    color = if (isOtherSelected || isCustomModelExpanded) aiAccentColor.copy(alpha = 0.12f) else aiPanelFill,
                                    border = androidx.compose.foundation.BorderStroke(
                                        0.8.dp,
                                        if (isOtherSelected || isCustomModelExpanded) aiAccentColor.copy(alpha = 0.55f) else aiPanelBorder
                                    ),
                                    modifier = Modifier.bouncyClickable(
                                        scaleDown = 0.94f,
                                        hapticStyle = HapticStyle.TICK,
                                        onClick = {
                                            isCustomModelExpanded = !isCustomModelExpanded
                                        }
                                    )
                                ) {
                                    Text(
                                        text = "自定义",
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isOtherSelected || isCustomModelExpanded) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (isOtherSelected || isCustomModelExpanded) aiAccentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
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
                        shape = RoundedCornerShape(16.dp),
                        color = aiPanelFill,
                        border = androidx.compose.foundation.BorderStroke(0.6.dp, aiPanelBorder),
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

        // 抽屉 N：全局品牌配色方案色板选择器 (Color Theme Sheet)
        SettingsActiveSheet.COLOR_THEME -> {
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

        // 抽屉 N+1：主题套装联动一键切换抽屉 (Theme Bundle Sheet)
        SettingsActiveSheet.THEME_BUNDLE -> {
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
    }
}
