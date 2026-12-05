package com.aistudio.snippetstudio.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape

import android.widget.Toast
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AnimatedStateIcon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.ui.theme.CardShapeLarge
import com.aistudio.snippetstudio.ui.theme.hyperNoteCardSurface
import com.aistudio.snippetstudio.ui.theme.tactileCardSurface
import com.aistudio.snippetstudio.ui.theme.PorcelainCodeGutter
import com.aistudio.snippetstudio.ui.theme.DarkCodeGutter
import com.aistudio.snippetstudio.data.model.CodeFontType
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.CodeThemes
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.syntax.SyntaxHighlighter
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.CodeTypography
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.CardTransitionAnchor
import com.aistudio.snippetstudio.ui.util.LocalCardTransitionHandoff
import com.aistudio.snippetstudio.ui.util.LocalTransitionAnchorRecorder
import com.aistudio.snippetstudio.ui.util.formatFileSize
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 线程安全且复用的现代移动端智能日期格式化单例组
 * 遵循现代移动系统设计哲学（当天仅显 HH:mm，昨天显 昨天 HH:mm，年内显 MM-dd HH:mm，跨年显 yyyy-MM-dd）
 * 彻底消除 ERP 数据库全量时间戳的厚重感，同时零 GC 分配
 */
private val timeFormatter: java.time.format.DateTimeFormatter =
    java.time.format.DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
private val yesterdayFormatter: java.time.format.DateTimeFormatter =
    java.time.format.DateTimeFormatter.ofPattern("'昨天' HH:mm", Locale.getDefault())
private val monthDayFormatter: java.time.format.DateTimeFormatter =
    java.time.format.DateTimeFormatter.ofPattern("MM-dd HH:mm", Locale.getDefault())
private val fullDateFormatter: java.time.format.DateTimeFormatter =
    java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.getDefault())

fun formatSnippetDate(timestamp: Long): String {
    if (timestamp <= 0L) return ""
    val zone = java.time.ZoneId.systemDefault()
    val targetDateTime = java.time.Instant.ofEpochMilli(timestamp).atZone(zone)
    val nowDate = java.time.LocalDate.now(zone)
    val targetDate = targetDateTime.toLocalDate()

    return when {
        targetDate == nowDate -> timeFormatter.format(targetDateTime)
        targetDate == nowDate.minusDays(1) -> yesterdayFormatter.format(targetDateTime)
        targetDate.year == nowDate.year -> monthDayFormatter.format(targetDateTime)
        else -> fullDateFormatter.format(targetDateTime)
    }
}

/**
 * 现代高阶玻璃态拟物风格代码卡片组件 (SnippetCard)
 *
 * 【架构设计与现代 Android 教学定位】
 * 作为代码片段大图画廊的核心单元，本组件深度融入了现代工业级 UI 渲染标准：
 * 1. **120Hz LTPO 零 GC 语法高亮预览**：
 *    - 仅提取前 5~8 行有效代码进行轻量语法着色，并利用 LRU 缓存避免在瀑布流滚动时频繁分词；
 *    - 使用 [drawWithCache] 硬件绘制阴影与高光，杜绝在每一帧绘制中动态分配临时 Brush 对象；
 * 2. **昼夜双模自适应代码槽 (Day/Night Harmonious Gutter)**：
 *    - 白昼浅色模式下自动切换为纯净白瓷微灰槽 ([PorcelainCodeGutter])，消除生硬的“黑白夹心”突兀感；
 *    - 暗夜模式下采用纯粹黑曜石深度槽 ([DarkCodeGutter])，贴合 OLED 像素关断省电；
 * 3. **丰富便捷的微交互操作链路**：
 *    - 独立轻量复制代码按钮、星标收藏微动动画、更多操作上下文菜单（改名、移动目录、本地导出）。
 *
 * @param snippet 待渲染的代码片段数据实体
 * @param themeType 语法高亮配色主题
 * @param codeFont 渲染等宽字体
 * @param onClick 点击卡片打开查看器回调
 * @param onToggleStar 点击星标触发收藏回调
 * @param onDelete 点击删除代码回调
 * @param onCopy 点击复制源码回调
 * @param onSyncGit 触发单文件 Git 同步
 * @param onExportLocalFolder 导出至本地 SAF 物理目录
 * @param onRename 极速原地重命名触发
 * @param onMoveToFolder 归类移动至文件夹触发
 * @param showFolderTag 是否在卡片头部显示文件夹徽章（下钻进入子目录时可智能降噪隐藏）
 * @param modifier 外部布局修饰符
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SnippetCard(
    snippet: SnippetEntity,
    themeType: CodeThemeType,
    codeFont: CodeFontType = CodeFontType.SYSTEM_MONOSPACE,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onSyncGit: (() -> Unit)? = null,
    onExportLocalFolder: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
    onMoveToFolder: (() -> Unit)? = null,
    showFolderTag: Boolean = true,
    isMasonryStyle: Boolean = false,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.surface.let {
        it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f < 0.5f
    }

    val effectiveThemeType = remember(themeType, isDark) {
        val resolved = themeType.resolve(isDark)
        if (!isDark && resolved != CodeThemeType.CLEAN_LIGHT) {
            CodeThemeType.CLEAN_LIGHT
        } else {
            resolved
        }
    }
    val themeColors = remember(effectiveThemeType, isDark) { CodeThemes.getTheme(effectiveThemeType, isDark) }
    var isMenuOpen by remember { mutableStateOf(false) }

    val isMarkdown = remember(snippet.category) {
        snippet.category.equals("Markdown", ignoreCase = true)
    }
    val maxPreviewLines = if (isMasonryStyle) 4 else 3

    // 提取纯净预览文本：Markdown 剔除多余语法符呈笔记正文感；代码保留轻量语法高亮
    val previewText = remember(snippet.content, isMarkdown, maxPreviewLines) {
        if (isMarkdown) {
            snippet.content.lineSequence()
                .map { line ->
                    line.trim()
                        .removePrefix("### ").removePrefix("## ").removePrefix("# ")
                        .removePrefix("> ")
                        .replace("**", "").replace("__", "").replace("`", "")
                }
                .filter { it.isNotBlank() }
                .take(maxPreviewLines)
                .joinToString("\n")
        } else {
            snippet.content.lineSequence()
                .filterIndexed { idx, line -> idx == 0 || line.isNotBlank() }
                .take(maxPreviewLines)
                .joinToString("\n")
        }
    }

    val highlightedPreview = remember(previewText, snippet.category, effectiveThemeType, isMarkdown) {
        if (isMarkdown) null
        else SyntaxHighlighter.highlight(previewText, snippet.category, themeColors)
    }

    val formattedDate = remember(snippet.updatedAt) {
        formatSnippetDate(snippet.updatedAt)
    }

    val langColor = remember(snippet.category) { getLanguageColor(snippet.category) }
    val haptics = rememberAppHaptics()
    val anchorRecorder = LocalTransitionAnchorRecorder.current
    val cardTransitionHandoff = LocalCardTransitionHandoff.current
    var cardCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val cardInteractionSource = remember { MutableInteractionSource() }
    val cardShape = remember { RoundedCornerShape(20.dp) }
    val contentPaddingDp = if (isMasonryStyle) 14.dp else 17.dp

    // 🌟 HyperOS 4 笔记风格极简净面卡片：去光晕、去嵌套黑框、去重复图标与悬浮栏
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { coords -> cardCoordinates = coords }
            .graphicsLayer {
                val handoff = cardTransitionHandoff?.invoke()
                if (handoff != null && handoff.first == snippet.id) {
                    val p = handoff.second.coerceIn(0f, 1f)
                    alpha = (1f - ((p - 0.06f) / 0.14f)).coerceIn(0f, 1f)
                } else {
                    alpha = 1f
                }
            }
            .bouncyPress(
                scaleDown = 0.985f,
                interactionSource = cardInteractionSource
            )
            .hyperNoteCardSurface(
                isDark = isDark,
                shape = cardShape
            )
            .combinedClickable(
                interactionSource = cardInteractionSource,
                indication = ripple(bounded = true),
                onClick = {
                    cardCoordinates?.takeIf { it.isAttached }?.let { coords ->
                        anchorRecorder?.invoke(CardTransitionAnchor(boundsInWindow = coords.boundsInWindow(), cornerRadiusDp = 20f, snippetId = snippet.id))
                    }
                    haptics.tick()
                    onClick()
                },
                onLongClick = {
                    haptics.confirm()
                    isMenuOpen = true
                }
            )
            .testTag("snippet_card_${snippet.id}"),
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(horizontal = contentPaddingDp, vertical = if (isMasonryStyle) 12.dp else 14.dp)
            ) {
                // 1. 极简标题行：标题（最多2行）+ 已收藏小星标 + 极淡更多按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = snippet.title,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (isMasonryStyle) 14.5.sp else 16.sp,
                            lineHeight = if (isMasonryStyle) 20.sp else 22.sp,
                            letterSpacing = (-0.2).sp
                        ),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier
                            .padding(start = 4.dp)
                            .heightIn(min = 22.dp)
                    ) {
                        if (snippet.isStarred) {
                            Icon(
                                imageVector = AppIcons.Action.Star.filled,
                                contentDescription = "已收藏",
                                tint = BrandAmber,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Box {
                            // 外层约束为 28×22dp 严格居中对齐单行标题中心，内层 requiredSize(36.dp) 保留单手大热区，消除“右沉”
                            Box(
                                modifier = Modifier.size(width = 28.dp, height = 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .requiredSize(36.dp)
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = ripple(bounded = false, radius = 18.dp)
                                        ) {
                                            haptics.tick()
                                            isMenuOpen = true
                                        }
                                        .testTag("card_more_${snippet.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Action.More.outlined,
                                        contentDescription = "更多操作",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.48f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            SnippetAnchorMenu(
                                expanded = isMenuOpen,
                                snippet = snippet,
                                isDark = isDark,
                                onDismissRequest = { isMenuOpen = false },
                                onCopySnippet = onCopy,
                                onToggleStar = onToggleStar,
                                onRename = onRename,
                                onMoveToFolder = onMoveToFolder,
                                onExportLocalFolder = onExportLocalFolder,
                                onSyncGit = onSyncGit,
                                onDelete = onDelete
                            )
                        }
                    }
                }

                // 2. 去框化呼吸摘要区（无嵌套黑框、无行号列、无分割线）
                if (previewText.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    if (isMarkdown || highlightedPreview == null) {
                        Text(
                            text = previewText,
                            fontSize = if (isMasonryStyle) 12.5.sp else 13.5.sp,
                            lineHeight = if (isMasonryStyle) 18.sp else 20.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                            maxLines = maxPreviewLines,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else {
                        Text(
                            text = highlightedPreview,
                            style = CodeTypography.getCodePreviewStyle(codeFont).copy(
                                fontSize = if (isMasonryStyle) 11.5.sp else 12.sp,
                                lineHeight = if (isMasonryStyle) 17.sp else 18.sp
                            ),
                            // 双列窄卡片按原代码行横向截断，避免长标识符/分号被硬折成孤立单字
                            softWrap = !isMasonryStyle,
                            maxLines = maxPreviewLines,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3. 单行极简弱化元信息底行：语言微点 + 时间 · 语言 · 目录名 + 右侧微同步状态点
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val folderSuffix = if (showFolderTag && snippet.normalizedFolderPath.isNotBlank()) {
                        " · ${snippet.normalizedFolderPath.substringAfterLast('/')}"
                    } else ""
                    val metaText = if (isMasonryStyle) {
                        "$formattedDate · ${snippet.category}"
                    } else {
                        "$formattedDate · ${snippet.category}$folderSuffix"
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(langColor)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = metaText,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.66f),
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    // 双列瀑布流卡片宽度紧凑，隐藏右下角冗余存储图标以完整展示底部语言名，避免截断成 Markdo...
                    if (!isMasonryStyle) {
                        Spacer(modifier = Modifier.width(6.dp))

                        StorageStatusMicroIcons(
                            storageSource = snippet.storageSource,
                            gitSyncStatus = snippet.gitSyncStatus
                        )
                    }
                }
            }
        }
    }
}


/**
 * 存储来源与 Git 同步状态双态融合微晶徽标 (形态 C - 三端协同全景微图标)
 *
 * 遵循 Xiaomi 17 屏幕紧凑度与极简设计原则：
 * 1. 【三端全齐态】(LOCAL_DISK + SYNCED)：展示蓝色手机 + 翡翠绿云勾微图标，标示物理落盘与云端备份双向安全对齐；
 * 2. 【本地磁盘 + 待推送】(LOCAL_DISK + MODIFIED/LOCAL_ONLY)：展示蓝色手机 + 琥珀黄同步微图标，标示本地已落盘待上推；
 * 3. 【本地磁盘 + 推送异常】(LOCAL_DISK + ERROR)：展示蓝色手机 + 玫瑰红警示微图标，标示物理已落盘但云端需重试；
 * 4. 【内部存储 + 已同步】(INTERNAL + SYNCED)：展示翡翠绿云勾微图标，标示云端一致暂存于 App 内部；
 * 5. 【内部存储 + 待推送】(INTERNAL + MODIFIED/LOCAL_ONLY)：展示低调冷灰存储微图标；
 * 6. 【内部存储 + 推送异常】(INTERNAL + ERROR)：展示玫瑰红异常微图标。
 */
@Composable
fun StorageStatusBadge(
    storageSource: String,
    gitSyncStatus: String,
    localFileName: String? = null,
    modifier: Modifier = Modifier,
    onToast: ((String) -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val nameInfo = if (!localFileName.isNullOrBlank()) " ($localFileName)" else ""

    val isDisk = storageSource == "LOCAL_DISK"
    val isConflict = gitSyncStatus == "CONFLICT"
    val isSynced = gitSyncStatus == "SYNCED"
    val isModified = gitSyncStatus == "MODIFIED" || gitSyncStatus == "LOCAL_ONLY"
    val isError = gitSyncStatus == "ERROR"

    val (tooltipText, badgeBgColor) = when {
        isConflict -> Pair("检测到版本冲突，已安全拦截覆盖 (点击查看与裁决)", BrandAmber)
        isDisk && isSynced -> Pair("三端协同已对齐 (手机存储$nameInfo · Git云端已备份)", BrandEmerald)
        isDisk && isModified -> Pair("手机存储已落盘$nameInfo (待推送至Git云端)", BrandBlue)
        isDisk && isError -> Pair("手机存储已落盘$nameInfo (Git推送失败需重试)", BrandRose)
        !isDisk && isSynced -> Pair("Git 已同步 (云端一致 · 暂存于App内部)", BrandEmerald)
        !isDisk && isError -> Pair("Git 同步失败 (暂存于App内部)", BrandRose)
        else -> Pair("本地数据库存储 (未同步至云端)", Color(0xFF787774))
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = badgeBgColor.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(0.5.dp, badgeBgColor.copy(alpha = 0.25f)),
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable {
                if (onClick != null) {
                    onClick()
                } else {
                    haptics.subtle()
                    onToast?.invoke(tooltipText) ?: Toast.makeText(context, tooltipText, Toast.LENGTH_SHORT).show()
                }
            }
    ) {
        StorageStatusMicroIcons(
            storageSource = storageSource,
            gitSyncStatus = gitSyncStatus,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.5.dp)
        )
    }
}

/**
 * 纯状态微矢量图标组（用于徽标与双段一体化胶囊复用）
 */
@Composable
fun StorageStatusMicroIcons(
    storageSource: String,
    gitSyncStatus: String,
    modifier: Modifier = Modifier
) {
    val isDisk = storageSource == "LOCAL_DISK"
    val isConflict = gitSyncStatus == "CONFLICT"
    val isSynced = gitSyncStatus == "SYNCED"
    val isModified = gitSyncStatus == "MODIFIED" || gitSyncStatus == "LOCAL_ONLY"
    val isError = gitSyncStatus == "ERROR"

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier
    ) {
        if (isDisk) {
            Icon(
                imageVector = AppIcons.Settings.Folder.outlined,
                contentDescription = null,
                tint = BrandBlue,
                modifier = Modifier.size(11.5.dp)
            )
        }

        when {
            isConflict -> {
                Icon(
                    imageVector = AppIcons.State.Warning,
                    contentDescription = null,
                    tint = BrandAmber,
                    modifier = Modifier.size(11.5.dp)
                )
            }
            isSynced -> {
                Icon(
                    imageVector = AppIcons.Cloud.Done.outlined,
                    contentDescription = null,
                    tint = BrandEmerald,
                    modifier = Modifier.size(11.5.dp)
                )
            }
            isModified -> {
                if (isDisk) {
                    Icon(
                        imageVector = AppIcons.Cloud.Sync.outlined,
                        contentDescription = null,
                        tint = BrandAmber,
                        modifier = Modifier.size(11.5.dp)
                    )
                } else {
                    Icon(
                        imageVector = AppIcons.Settings.Storage.outlined,
                        contentDescription = null,
                        tint = Color(0xFF787774),
                        modifier = Modifier.size(11.5.dp)
                    )
                }
            }
            isError -> {
                Icon(
                    imageVector = AppIcons.Cloud.Error.outlined,
                    contentDescription = null,
                    tint = BrandRose,
                    modifier = Modifier.size(11.5.dp)
                )
            }
            else -> {
                if (!isDisk) {
                    Icon(
                        imageVector = AppIcons.Settings.Storage.outlined,
                        contentDescription = null,
                        tint = Color(0xFF787774),
                        modifier = Modifier.size(11.5.dp)
                    )
                }
            }
        }
    }
}

/**
 * 针对 SnippetEntity 的纯状态微图标便捷重载
 */
@Composable
fun StorageStatusMicroIcons(snippet: SnippetEntity, modifier: Modifier = Modifier) {
    StorageStatusMicroIcons(
        storageSource = snippet.storageSource,
        gitSyncStatus = snippet.gitSyncStatus,
        modifier = modifier
    )
}

/**
 * 语言与存储状态一体化双段微晶胶囊 (UnifiedLanguageStatusCapsule)
 * 遵循 Apple / HyperOS 秩序美学：高度锁定为 28dp、圆角 10dp
 * 左段展示语言微晶徽标，中段为 0.8dp 半透明微弱分割线，右段展示存储/Git状态微图标并支持点击下钻
 */
@Composable
fun UnifiedLanguageStatusCapsule(
    category: String,
    snippet: SnippetEntity,
    modifier: Modifier = Modifier,
    onToast: ((String) -> Unit)? = null,
    onStatusClick: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val langColor = getLanguageColor(category)

    val isDisk = snippet.storageSource == "LOCAL_DISK"
    val isConflict = snippet.gitSyncStatus == "CONFLICT"
    val isSynced = snippet.gitSyncStatus == "SYNCED"
    val isModified = snippet.gitSyncStatus == "MODIFIED" || snippet.gitSyncStatus == "LOCAL_ONLY"
    val isError = snippet.gitSyncStatus == "ERROR"
    val nameInfo = if (!snippet.localFileName.isNullOrBlank()) " (${snippet.localFileName})" else ""

    val tooltipText = when {
        isConflict -> "检测到版本冲突，已安全拦截覆盖 (点击查看与裁决)"
        isDisk && isSynced -> "三端协同已对齐 (手机存储$nameInfo · Git云端已备份)"
        isDisk && isModified -> "手机存储已落盘$nameInfo (待推送至Git云端)"
        isDisk && isError -> "手机存储已落盘$nameInfo (Git推送失败需重试)"
        !isDisk && isSynced -> "Git 已同步 (云端一致 · 暂存于App内部)"
        !isDisk && isError -> "Git 同步失败 (暂存于App内部)"
        else -> "本地数据库存储 (未同步至云端)"
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = langColor.copy(alpha = 0.10f),
        border = androidx.compose.foundation.BorderStroke(0.8.dp, langColor.copy(alpha = 0.25f)),
        modifier = modifier.heightIn(min = 28.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 28.dp)
        ) {
            // 1. 左半段：语言类别文本
            Text(
                text = category,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                color = langColor,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )

            // 2. 中段：微晶细分割线
            Box(
                modifier = Modifier
                    .width(0.8.dp)
                    .height(13.dp)
                    .background(langColor.copy(alpha = 0.22f))
            )

            // 3. 右半段：存储与 Git 状态微图标（可点击下钻）
            Box(
                modifier = Modifier
                    .heightIn(min = 28.dp)
                    .clickable {
                        if (onStatusClick != null) {
                            haptics.tick()
                            onStatusClick()
                        } else {
                            haptics.subtle()
                            onToast?.invoke(tooltipText) ?: Toast.makeText(context, tooltipText, Toast.LENGTH_SHORT).show()
                        }
                    }
                    .padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                StorageStatusMicroIcons(snippet = snippet)
            }
        }
    }
}

/**
 * 针对 SnippetEntity 的便捷重载（支持透传自定义点击下钻与 Toast 回调）
 */
@Composable
fun StorageStatusBadge(
    snippet: SnippetEntity,
    modifier: Modifier = Modifier,
    onToast: ((String) -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    StorageStatusBadge(
        storageSource = snippet.storageSource,
        gitSyncStatus = snippet.gitSyncStatus,
        localFileName = snippet.localFileName,
        modifier = modifier,
        onToast = onToast,
        onClick = onClick
    )
}

/**
 * 保持向下兼容的 GitSyncBadge
 */
@Composable
fun GitSyncBadge(status: String, modifier: Modifier = Modifier) {
    StorageStatusBadge(
        storageSource = "INTERNAL",
        gitSyncStatus = status,
        localFileName = null,
        modifier = modifier
    )
}

/**
 * 局部隔离的复制按钮组件
 * 采用 MorphCopyButton 实现千问原型级别的原地平滑蜕变与 120Hz 触觉反馈
 */
@Composable
private fun SnippetCopyButton(
    content: String,
    snippetId: Long,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier
) {
    MorphCopyButton(
        content = content,
        snippetId = snippetId,
        onCopy = onCopy,
        modifier = modifier
    )
}

/**
 * 局部隔离的收藏切换按钮组件
 * 采用 BurstStarButton 实现 120Hz Pop 弹跳与 Canvas 琥珀金波纹环扩散爆发动效
 */
@Composable
private fun SnippetStarButton(
    isStarred: Boolean,
    snippetId: Long,
    onToggleStar: () -> Unit,
    modifier: Modifier = Modifier
) {
    BurstStarButton(
        isStarred = isStarred,
        snippetId = snippetId,
        onToggleStar = onToggleStar,
        modifier = modifier
    )
}


