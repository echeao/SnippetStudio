package com.example.ui.components.settings

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeFontType
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.CodeWhitespaceMode
import com.example.ui.components.icon.AppIcons
import com.example.ui.syntax.SyntaxHighlighter
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.CardShapeIsland
import com.example.ui.theme.HyperNoteBorderDark
import androidx.compose.ui.graphics.RectangleShape
import com.example.ui.theme.HyperNoteBorderLight
import com.example.ui.theme.HyperOsBackdropState
import com.example.ui.theme.hyperOsBackdropGlass
import com.example.ui.theme.HyperNoteSurfaceDark
import com.example.ui.theme.HyperNoteSurfaceLight
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import com.example.ui.viewmodel.SnippetUiState

/**
 * HyperOS 4 吸顶返回顶栏 (SettingsStickyTopBar)
 *
 * - 固定停靠在设置页顶部，滚动长列表时返回按钮始终触手可及；
 * - 滚动离开首行大标题后，通过 GPU alpha 平滑浮现紧凑标题「设置」与极淡底分割线；
 * - 轻触顶栏空白区触发一键平滑回顶。
 */
@Composable
fun SettingsStickyTopBar(
    showCompactTitle: Boolean,
    statusBarTop: Dp,
    isDarkTheme: Boolean,
    onNavigateBack: (() -> Unit)?,
    onScrollToTop: () -> Unit,
    backdropState: HyperOsBackdropState? = null,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    val revealAlphaState = animateFloatAsState(
        targetValue = if (showCompactTitle) 1f else 0f,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 520f),
        label = "settings_sticky_title_alpha"
    )
    val barBgColor = MaterialTheme.colorScheme.background

    Column(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (showCompactTitle && backdropState != null) {
                    Modifier.hyperOsBackdropGlass(
                        shape = RectangleShape,
                        isDark = isDarkTheme,
                        blurRadius = 18.dp,
                        tintAlphaLight = 0.72f,
                        tintAlphaDark = 0.70f,
                        shadowElevation = 0.dp,
                        overrideBackdropState = backdropState
                    )
                } else {
                    Modifier.background(barBgColor.copy(alpha = if (showCompactTitle) 0.95f else 0f))
                }
            )
            .padding(top = statusBarTop)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .padding(horizontal = 10.dp),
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
            } else {
                Spacer(modifier = Modifier.width(8.dp))
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onScrollToTop
                    ),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = "设置",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    letterSpacing = (-0.3).sp,
                    modifier = Modifier
                        .padding(start = 4.dp)
                        .graphicsLayer {
                            alpha = revealAlphaState.value
                        }
                )
            }
        }

        HorizontalDivider(
            thickness = 0.5.dp,
            color = (if (isDarkTheme) HyperNoteBorderDark else HyperNoteBorderLight),
            modifier = Modifier.graphicsLayer {
                alpha = revealAlphaState.value
            }
        )
    }
}

/**
 * 首屏工作台状态 Bento 胶囊卡 (SettingsQuickStatusBento)
 *
 * 将最高频的三大中枢（云端同步 / AI 伴写 / 本地资产）收拢到首屏顶部 0 滚动直达，
 * 替代原本分散在页面底部的单行孤岛分组。
 */
@Composable
fun SettingsQuickStatusBento(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onOpenSync: () -> Unit,
    onOpenAiConfig: () -> Unit,
    onOpenExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isGitConfigured = uiState.gitConfig.token.isNotBlank() &&
        uiState.gitConfig.repoOwner.isNotBlank() &&
        uiState.gitConfig.repoName.isNotBlank()
    val syncDotColor = when {
        uiState.hasRemoteUpdate -> MaterialTheme.colorScheme.primary
        isGitConfigured -> BrandEmerald
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    }
    val syncStatusText = when {
        uiState.hasRemoteUpdate -> "有新提交"
        isGitConfigured -> "已连接"
        else -> "未配置"
    }

    val aiEnabled = uiState.aiConfig.isEnabled
    val aiReady = uiState.aiConfig.isReady
    val aiDotColor = when {
        !aiEnabled -> MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        aiReady -> BrandEmerald
        else -> BrandAmber
    }
    val aiStatusText = when {
        !aiEnabled -> "已暂停"
        aiReady -> uiState.aiConfig.modelName
            .ifBlank { "已就绪" }
            .substringBeforeLast("-")
            .ifBlank { uiState.aiConfig.modelName.ifBlank { "已就绪" } }
            .take(10)
        else -> "待填密钥"
    }

    val assetSubtitle = "${uiState.totalCount} 篇 · ${uiState.allFolders.size} 目录"

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        SettingsBentoTile(
            icon = AppIcons.Nav.GitSync.outlined,
            iconTint = MaterialTheme.colorScheme.primary,
            title = "云同步",
            statusText = syncStatusText,
            statusDotColor = syncDotColor,
            isDarkTheme = isDarkTheme,
            testTag = "bento_git_sync",
            onClick = onOpenSync,
            modifier = Modifier.weight(1f)
        )
        SettingsBentoTile(
            icon = AppIcons.Editor.AiSparkle,
            iconTint = if (aiEnabled) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
            title = "AI 伴写",
            statusText = aiStatusText,
            statusDotColor = aiDotColor,
            isDarkTheme = isDarkTheme,
            testTag = "btn_open_ai_config_sheet",
            onClick = onOpenAiConfig,
            modifier = Modifier.weight(1f)
        )
        SettingsBentoTile(
            icon = AppIcons.Nav.Files.outlined,
            iconTint = BrandEmerald,
            title = "本地资产",
            statusText = assetSubtitle,
            statusDotColor = null,
            isDarkTheme = isDarkTheme,
            testTag = "bento_local_assets",
            onClick = onOpenExport,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun SettingsBentoTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    statusText: String,
    statusDotColor: Color?,
    isDarkTheme: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tileShape = RoundedCornerShape(18.dp)
    val bg = if (isDarkTheme) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val border = if (isDarkTheme) HyperNoteBorderDark else HyperNoteBorderLight

    Surface(
        shape = tileShape,
        color = bg,
        shadowElevation = 0.dp,
        border = BorderStroke(0.65.dp, border),
        modifier = modifier
            .heightIn(min = 78.dp)
            .clip(tileShape)
            .bouncyClickable(
                scaleDown = 0.95f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
                if (statusDotColor != null) {
                    Box(
                        modifier = Modifier
                            .size(6.5.dp)
                            .clip(CircleShape)
                            .background(statusDotColor)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = statusText,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 3 行所见即所得迷你代码实时预览窗 (SettingsMiniCodePreviewCard)
 *
 * 嵌入主题、字体、空格显示模式配置浮岛顶部，切换任一选项即刻实时反馈高亮色、字体字形与空格可见点。
 */
@Composable
fun SettingsMiniCodePreviewCard(
    codeThemeType: CodeThemeType,
    codeFont: CodeFontType,
    whitespaceMode: CodeWhitespaceMode,
    isDarkTheme: Boolean,
    modifier: Modifier = Modifier
) {
    val effectiveTheme = remember(codeThemeType, isDarkTheme) {
        codeThemeType.resolve(isDarkTheme)
    }
    val themeColors = remember(effectiveTheme, isDarkTheme) {
        CodeThemes.getTheme(effectiveTheme, isDarkTheme)
    }
    val sampleRaw = remember {
        "fun launch(mode: String) {\n    val ok = mode == \"HyperOS\"  \n    println(ok)\n}"
    }
    val highlighted = remember(sampleRaw, themeColors, whitespaceMode) {
        if (whitespaceMode == CodeWhitespaceMode.NONE) {
            SyntaxHighlighter.highlight(sampleRaw, "Kotlin", themeColors)
        } else {
            val base = SyntaxHighlighter.highlight(sampleRaw, "Kotlin", themeColors)
            val dotColor = themeColors.lineNumbers.copy(alpha = 0.65f)
            buildAnnotatedString {
                val lines = sampleRaw.split('\n')
                var globalIdx = 0
                lines.forEachIndexed { lineIdx, line ->
                    val firstNonSpace = line.indexOfFirst { it != ' ' }
                    val lastNonSpace = line.indexOfLast { it != ' ' }
                    for (i in line.indices) {
                        val ch = line[i]
                        val showDot = ch == ' ' && when (whitespaceMode) {
                            CodeWhitespaceMode.NONE -> false
                            CodeWhitespaceMode.BOUNDARY ->
                                (firstNonSpace == -1) || (i < firstNonSpace) || (i > lastNonSpace)
                            CodeWhitespaceMode.TRAILING ->
                                (firstNonSpace == -1) || (i > lastNonSpace)
                            CodeWhitespaceMode.ALL, CodeWhitespaceMode.SELECTION -> true
                        }
                        if (showDot) {
                            withStyle(SpanStyle(color = dotColor)) {
                                append('·')
                            }
                        } else {
                            append(base.subSequence(globalIdx, globalIdx + 1))
                        }
                        globalIdx++
                    }
                    if (lineIdx < lines.lastIndex) {
                        append('\n')
                        globalIdx++
                    }
                }
            }
        }
    }

    val shape = RoundedCornerShape(14.dp)
    Surface(
        shape = shape,
        color = themeColors.background,
        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.18f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "实时预览 · ${effectiveTheme.displayName}",
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = themeColors.lineNumbers.copy(alpha = 0.85f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${codeFont.displayName.substringBefore(" (")} · ${whitespaceMode.vsCodeKey}",
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    color = themeColors.keyword.copy(alpha = 0.85f),
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = highlighted,
                fontSize = 12.sp,
                lineHeight = 17.5.sp,
                fontFamily = codeFont.toFontFamily(),
                fontWeight = codeFont.toFontWeight(),
                color = themeColors.foreground
            )
        }
    }
}

/**
 * 设置页统一微晶悬浮底抽屉容器 (SettingsFloatingIslandSheet)
 * 支持手势下滑阻尼关闭、原生预测性返回与全面屏手势安全区避让。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsFloatingIslandSheet(
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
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
                border = BorderStroke(0.6.dp, islandBorder),
                modifier = modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .heightIn(max = screenHeight * 0.80f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 12.dp)
                            .size(width = 36.dp, height = 4.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f))
                    )
                    content()
                }
            }
        }
    }
}
