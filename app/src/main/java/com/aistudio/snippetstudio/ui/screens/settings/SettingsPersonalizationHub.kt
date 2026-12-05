package com.aistudio.snippetstudio.ui.screens.settings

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

/**
 * 色彩圆点指示器（配备自适应超细轮廓，保障白昼与暗夜双模式清晰边界）
 */
@Composable
internal fun SwatchCircle(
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
internal fun PersonalizationHubContent(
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

        // 右上角轻透微晶“完成”胶囊
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDarkTheme) 0.16f else 0.10f),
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

                    // 套装统一微晶分组列表（去除套娃边框与 1.8dp 粗彩框，与字体/空格浮岛完全同源）
                    val presetGroupShape = RoundedCornerShape(18.dp)
                    val presetGroupFill = if (isDarkTheme) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.58f)
                    val presetGroupBorder = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
                    val presetDividerColor = if (isDarkTheme) Color(0x16FFFFFF) else Color(0x0D000000)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(presetGroupShape)
                            .background(presetGroupFill)
                            .border(0.6.dp, presetGroupBorder, presetGroupShape)
                    ) {
                        ThemeBundle.PRESETS.forEachIndexed { idx, bundle ->
                            val isSelected = !uiState.isDynamicColor &&
                                uiState.appColorTheme == bundle.colorTheme &&
                                uiState.atmosphereTheme == bundle.atmosphereTheme &&
                                uiState.currentTheme == bundle.codeTheme

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (isSelected) bundle.previewPrimary.copy(alpha = if (isDarkTheme) 0.14f else 0.08f)
                                        else Color.Transparent
                                    )
                                    .bouncyClickable(
                                        scaleDown = 0.985f,
                                        hapticStyle = HapticStyle.CONFIRM,
                                        onClick = {
                                            onApplyThemeBundle(bundle)
                                        }
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(11.dp)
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
                                            0.6.dp,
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
                                            fontSize = 14.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (isSelected) bundle.previewPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                        bundle.tags.take(2).forEach { tag ->
                                            SettingChipBadge(text = tag, tint = bundle.previewPrimary)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = bundle.description,
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isSelected) {
                                    Icon(
                                        imageVector = AppIcons.Action.Check,
                                        contentDescription = "当前已应用",
                                        tint = bundle.previewPrimary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }

                            if (idx < ThemeBundle.PRESETS.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 57.dp, end = 14.dp)
                                        .height(0.5.dp)
                                        .background(presetDividerColor)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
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
                        val customTileFill = if (isDarkTheme) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.58f)
                        val customTileBorder = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = customTileFill,
                            border = androidx.compose.foundation.BorderStroke(0.6.dp, customTileBorder),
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
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) theme.previewPrimary.copy(alpha = if (isDarkTheme) 0.16f else 0.10f)
                                        else if (isDarkTheme) Color.White.copy(alpha = 0.055f)
                                        else Color.White.copy(alpha = 0.58f),
                                        border = androidx.compose.foundation.BorderStroke(
                                            width = if (isSelected) 1.0.dp else 0.6.dp,
                                            color = if (isSelected) theme.previewPrimary.copy(alpha = 0.72f)
                                            else if (isDarkTheme) Color.White.copy(alpha = 0.09f)
                                            else Color.Black.copy(alpha = 0.06f)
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
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) theme.previewPrimary.copy(alpha = if (isDarkTheme) 0.16f else 0.10f)
                                    else if (isDarkTheme) Color.White.copy(alpha = 0.055f)
                                    else Color.White.copy(alpha = 0.58f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 1.0.dp else 0.6.dp,
                                        color = if (isSelected) theme.previewPrimary.copy(alpha = 0.72f)
                                        else if (isDarkTheme) Color.White.copy(alpha = 0.09f)
                                        else Color.Black.copy(alpha = 0.06f)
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
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isSelected) BrandPurple.copy(alpha = if (isDarkTheme) 0.16f else 0.10f)
                                    else if (isDarkTheme) Color.White.copy(alpha = 0.055f)
                                    else Color.White.copy(alpha = 0.58f),
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 1.0.dp else 0.6.dp,
                                        color = if (isSelected) BrandPurple.copy(alpha = 0.72f)
                                        else if (isDarkTheme) Color.White.copy(alpha = 0.09f)
                                        else Color.Black.copy(alpha = 0.06f)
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

