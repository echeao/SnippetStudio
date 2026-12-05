package com.aistudio.snippetstudio.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropGlass
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.HyperOsSpringSpecs
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import java.util.Locale
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 卡片快捷操作浮岛的稳定回调引用容器。
 * 通过 `remember` 保持同一实例并在 `SideEffect` 中原地刷新最新回调，
 * 避免父组件重组时重新创建 Lambda 导致顶层毛玻璃宿主触发无意义重组。
 */
@Stable
class SnippetActionCallbacks(
    var onDismissRequest: () -> Unit,
    var onCopySnippet: () -> Unit,
    var onToggleStar: () -> Unit,
    var onRename: () -> Unit,
    var onMoveToFolder: () -> Unit,
    var onDelete: () -> Unit,
    var onExportLocalFolder: (() -> Unit)? = null,
    var onSyncGit: (() -> Unit)? = null
)

/**
 * 卡片快捷操作浮岛的请求载体，用于通过 [LocalSnippetActionSheetHost] 提升至同级真毛玻璃浮层渲染，
 * 避免独立 Dialog Window 无法采样主屏 GPU RenderNode 导致失去实时透底模糊。
 */
@Stable
data class SnippetActionSheetRequest(
    val token: Any,
    val snippet: SnippetEntity,
    val isDarkTheme: Boolean,
    val hasExportLocalFolder: Boolean,
    val hasSyncGit: Boolean,
    val callbacks: SnippetActionCallbacks
)

@Stable
class SnippetActionSheetHost {
    var activeRequest by mutableStateOf<SnippetActionSheetRequest?>(null)
        internal set

    /**
     * 仅在展示数据或请求身份真正变更时更新宿主状态，杜绝无效重组传导至顶层浮岛
     */
    internal fun show(request: SnippetActionSheetRequest) {
        if (activeRequest != request) {
            activeRequest = request
        }
    }

    /**
     * 校验给定 token 是否仍为当前处于激活态的浮岛请求（用于延迟自动关闭等异步场景防竞态）
     */
    internal fun isActiveToken(token: Any): Boolean {
        return activeRequest?.token === token
    }

    internal fun clearIfMatches(token: Any) {
        if (activeRequest?.token === token) {
            activeRequest = null
        }
    }
}

@Composable
fun rememberSnippetActionSheetHost(): SnippetActionSheetHost = remember { SnippetActionSheetHost() }

val LocalSnippetActionSheetHost = compositionLocalOf<SnippetActionSheetHost?> { null }

/**
 * 🌟 SnippetStudio HyperOS 4 澎湃毛玻璃「精简悬浮岛」 (SnippetActionSheet)
 *
 * 遵循 Xiaomi 17 & HyperOS 4 视觉与交互规范：
 * 1. 【同源实时毛玻璃】：挂载至主屏同级浮层采样 `LocalAppBackdropState`，与右上角级联菜单、左侧目录抽屉完全同源；
 * 2. 【体量瘦身 ~42%】：去掉冗长副标题与多层嵌套灰盒，采用「单行页眉 + 顶部高频 Bento 快捷瓷贴 + 精简单行列表 + 克制删除胶囊」；
 * 3. 【大拇指单手热区 + 跟手下拉关闭】：悬浮于 40dp 物理大 R 角与手势横条之上，支持 `graphicsLayer` 120Hz 零重排跟手下拉收起；
 * 4. 【语义化触感】：复制/星标 `confirm()`、次级动作 `tick()`、删除 `heavy()`。
 */
@Composable
fun SnippetActionSheet(
    snippet: SnippetEntity,
    onDismissRequest: () -> Unit,
    onCopySnippet: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onMoveToFolder: () -> Unit,
    onDelete: () -> Unit,
    onExportLocalFolder: (() -> Unit)? = null,
    onSyncGit: (() -> Unit)? = null,
    isDarkTheme: Boolean
) {
    val host = LocalSnippetActionSheetHost.current
    val token = remember { Any() }
    val callbacks = remember {
        SnippetActionCallbacks(
            onDismissRequest = onDismissRequest,
            onCopySnippet = onCopySnippet,
            onToggleStar = onToggleStar,
            onRename = onRename,
            onMoveToFolder = onMoveToFolder,
            onDelete = onDelete,
            onExportLocalFolder = onExportLocalFolder,
            onSyncGit = onSyncGit
        )
    }
    // 仅原地刷新回调引用，不触动 SnapshotState，防止父列表重组连带触发宿主重绘
    SideEffect {
        callbacks.onDismissRequest = onDismissRequest
        callbacks.onCopySnippet = onCopySnippet
        callbacks.onToggleStar = onToggleStar
        callbacks.onRename = onRename
        callbacks.onMoveToFolder = onMoveToFolder
        callbacks.onDelete = onDelete
        callbacks.onExportLocalFolder = onExportLocalFolder
        callbacks.onSyncGit = onSyncGit
    }

    val request = remember(
        token,
        snippet,
        isDarkTheme,
        onExportLocalFolder != null,
        onSyncGit != null,
        callbacks
    ) {
        SnippetActionSheetRequest(
            token = token,
            snippet = snippet,
            isDarkTheme = isDarkTheme,
            hasExportLocalFolder = onExportLocalFolder != null,
            hasSyncGit = onSyncGit != null,
            callbacks = callbacks
        )
    }

    if (host != null) {
        LaunchedEffect(host, request) {
            host.show(request)
        }
        DisposableEffect(host, token) {
            onDispose {
                host.clearIfMatches(token)
            }
        }
    } else {
        // 独立预览或无宿主环境下的兜底 Dialog 呈现（保持同一套精简视觉）
        Dialog(
            onDismissRequest = onDismissRequest,
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = if (isDarkTheme) 0.50f else 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismissRequest
                    ),
                contentAlignment = Alignment.BottomCenter
            ) {
                SnippetActionGlassIsland(
                    request = request,
                    dragOffsetYPxProvider = { 0f },
                    isTokenStillActive = { true },
                    onDragDelta = {},
                    onDragEnd = {},
                    onDragCancel = {},
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }
    }
}

/**
 * 挂载在 `MainAppScreen` 根 `Box` 同级浮层的真毛玻璃宿主渲染器
 */
@Composable
fun SnippetActionSheetHostOverlay(
    host: SnippetActionSheetHost,
    modifier: Modifier = Modifier
) {
    val activeRequest = host.activeRequest
    val isVisible = activeRequest != null
    var cachedRequest by remember { mutableStateOf<SnippetActionSheetRequest?>(null) }
    if (activeRequest != null) {
        cachedRequest = activeRequest
    }
    val renderRequest = activeRequest ?: cachedRequest ?: return

    val haptics = rememberAppHaptics()
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 72.dp.toPx() }
    // 拖拽期直接同步写入 FloatState（0 协程分配、0 GC 垃圾），仅在松手回弹时启用单次弹簧动画
    var dragOffsetPx by remember { mutableFloatStateOf(0f) }
    var settleJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(isVisible, activeRequest?.token) {
        if (isVisible) {
            settleJob?.cancel()
            settleJob = null
            dragOffsetPx = 0f
        }
    }

    BackHandler(enabled = isVisible) {
        haptics.subtle()
        renderRequest.callbacks.onDismissRequest()
    }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. 轻盈暗幕：保持适度通透度，让浮岛背后的实时模糊卡片清晰可感
        AnimatedVisibility(
            visible = isVisible,
            enter = fadeIn(animationSpec = spring(dampingRatio = 1.0f, stiffness = 520f)),
            exit = fadeOut(animationSpec = spring(dampingRatio = 1.0f, stiffness = 620f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Color.Black.copy(
                            alpha = if (renderRequest.isDarkTheme) 0.50f else 0.26f
                        )
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            haptics.subtle()
                            renderRequest.callbacks.onDismissRequest()
                        }
                    )
            )
        }

        // 2. 底部澎湃毛玻璃精简悬浮岛：临界阻尼弹簧滑入/微缩淡出
        AnimatedVisibility(
            visible = isVisible,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(
                animationSpec = spring<IntOffset>(dampingRatio = 0.92f, stiffness = 440f),
                initialOffsetY = { (it * 0.34f).toInt() }
            ) + scaleIn(
                animationSpec = HyperOsSpringSpecs.WindowEnter,
                initialScale = 0.94f,
                transformOrigin = TransformOrigin(0.5f, 1f)
            ) + fadeIn(animationSpec = spring(dampingRatio = 1.0f, stiffness = 520f)),
            exit = slideOutVertically(
                animationSpec = spring<IntOffset>(dampingRatio = 1.0f, stiffness = 560f),
                targetOffsetY = { (it * 0.28f).toInt() }
            ) + scaleOut(
                animationSpec = spring(dampingRatio = 1.0f, stiffness = 560f),
                targetScale = 0.95f,
                transformOrigin = TransformOrigin(0.5f, 1f)
            ) + fadeOut(animationSpec = spring(dampingRatio = 1.0f, stiffness = 620f))
        ) {
            SnippetActionGlassIsland(
                request = renderRequest,
                dragOffsetYPxProvider = { dragOffsetPx },
                isTokenStillActive = { host.isActiveToken(renderRequest.token) },
                onDragDelta = { delta ->
                    // 可打断物理回弹：若回弹过程中再次拖起则立即终止回弹动画接管手势
                    if (settleJob?.isActive == true) {
                        settleJob?.cancel()
                        settleJob = null
                    }
                    dragOffsetPx = (dragOffsetPx + delta).coerceAtLeast(0f)
                },
                onDragEnd = {
                    if (dragOffsetPx >= dismissThresholdPx) {
                        haptics.subtle()
                        renderRequest.callbacks.onDismissRequest()
                    } else if (dragOffsetPx > 0f) {
                        settleJob?.cancel()
                        val startOffset = dragOffsetPx
                        settleJob = coroutineScope.launch {
                            animate(
                                initialValue = startOffset,
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 1.0f, stiffness = 520f)
                            ) { value, _ ->
                                dragOffsetPx = value
                            }
                        }
                    }
                },
                onDragCancel = {
                    // 触摸被系统取消时仅回弹复位，不误触发关闭
                    if (dragOffsetPx > 0f) {
                        settleJob?.cancel()
                        val startOffset = dragOffsetPx
                        settleJob = coroutineScope.launch {
                            animate(
                                initialValue = startOffset,
                                targetValue = 0f,
                                animationSpec = spring(dampingRatio = 1.0f, stiffness = 520f)
                            ) { value, _ ->
                                dragOffsetPx = value
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun SnippetActionGlassIsland(
    request: SnippetActionSheetRequest,
    dragOffsetYPxProvider: () -> Float,
    isTokenStillActive: () -> Boolean,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val snippet = request.snippet
    val isDark = request.isDarkTheme
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var hasCopied by remember(request.token, snippet.id) { mutableStateOf(false) }

    // 托管复制成功后的延迟自动关闭：若用户已提前下拉关闭或切换卡片，协程自动取消且二次校验 token 防误关
    LaunchedEffect(hasCopied, request.token) {
        if (hasCopied) {
            delay(650)
            if (isTokenStillActive()) {
                request.callbacks.onDismissRequest()
            }
        }
    }

    val lineCount = remember(snippet.content) {
        if (snippet.content.isEmpty()) 1 else snippet.content.count { it == '\n' } + 1
    }
    val byteSizeLabel = remember(snippet.content) {
        val bytes = snippet.content.toByteArray(Charsets.UTF_8).size
        if (bytes < 1024) "$bytes B" else "${String.format(Locale.US, "%.1f", bytes / 1024f)} KB"
    }

    val islandShape = remember { RoundedCornerShape(28.dp) }
    val innerTileFill = if (isDark) Color.White.copy(alpha = 0.065f) else Color.White.copy(alpha = 0.56f)
    val innerTileBorder = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.78f)
    val listGroupFill = if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.48f)
    val listGroupBorder = if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.70f)
    val dangerFill = BrandRose.copy(alpha = if (isDark) 0.12f else 0.075f)
    val dangerBorder = BrandRose.copy(alpha = if (isDark) 0.26f else 0.16f)

    Box(
        modifier = modifier
            .padding(horizontal = 16.dp)
            .padding(bottom = navBarBottom + 14.dp)
            .widthIn(max = 420.dp)
            .fillMaxWidth()
            .heightIn(max = screenHeight * 0.72f)
            .graphicsLayer {
                translationY = dragOffsetYPxProvider()
            }
            .hyperOsBackdropGlass(
                shape = islandShape,
                isDark = isDark,
                blurRadius = 24.dp,
                tintAlphaLight = 0.78f,
                tintAlphaDark = 0.74f,
                shadowElevation = 14.dp
            )
            // 阻止点击穿透到底层暗幕
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .pointerInput(request.token) {
                detectVerticalDragGestures(
                    onVerticalDrag = { change, dragAmount ->
                        if (dragAmount > 0f || dragOffsetYPxProvider() > 0f) {
                            change.consume()
                            onDragDelta(dragAmount)
                        }
                    },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragCancel
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 16.dp)
        ) {
            // 顶部极简跟手下拉指示条
            Box(
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .width(34.dp)
                    .height(3.5.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.22f))
            )

            Spacer(modifier = Modifier.height(12.dp))

            // ==========================================
            // 1. 极简单行页眉（无嵌套重框）
            // ==========================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LanguageBadge(
                    category = snippet.category,
                    size = 36.dp
                )

                Spacer(modifier = Modifier.width(11.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = snippet.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (snippet.normalizedFolderPath.isNotBlank()) {
                            FolderTagBadge(
                                folderPath = snippet.normalizedFolderPath,
                                isDark = isDark
                            )
                            Text(
                                text = "· $lineCount 行 · $byteSizeLabel",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        } else {
                            Text(
                                text = "未归档 · $lineCount 行 · $byteSizeLabel",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ==========================================
            // 2. 高频快捷 Bento 磁贴栏（点完即走，零副标题/无右箭头）
            // ==========================================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuickActionGlassTile(
                    icon = if (hasCopied) AppIcons.Action.Check else AppIcons.Action.Copy.outlined,
                    label = if (hasCopied) "已复制" else "复制代码",
                    iconTint = if (hasCopied) BrandEmerald else MaterialTheme.colorScheme.onSurface,
                    labelColor = if (hasCopied) BrandEmerald else MaterialTheme.colorScheme.onSurface,
                    fillColor = if (hasCopied) BrandEmerald.copy(alpha = if (isDark) 0.16f else 0.10f) else innerTileFill,
                    borderColor = if (hasCopied) BrandEmerald.copy(alpha = 0.32f) else innerTileBorder,
                    testTag = "action_sheet_copy",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (hasCopied) return@QuickActionGlassTile
                        hasCopied = true
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("code", snippet.content)
                        clipboard.setPrimaryClip(clip)
                        request.callbacks.onCopySnippet()
                    }
                )

                QuickActionGlassTile(
                    icon = if (snippet.isStarred) AppIcons.Action.Star.filled else AppIcons.Action.Star.outlined,
                    label = if (snippet.isStarred) "取消星标" else "星标收藏",
                    iconTint = if (snippet.isStarred) BrandAmber else MaterialTheme.colorScheme.onSurface,
                    labelColor = if (snippet.isStarred) BrandAmber else MaterialTheme.colorScheme.onSurface,
                    fillColor = if (snippet.isStarred) BrandAmber.copy(alpha = if (isDark) 0.15f else 0.10f) else innerTileFill,
                    borderColor = if (snippet.isStarred) BrandAmber.copy(alpha = 0.30f) else innerTileBorder,
                    testTag = "action_sheet_toggle_star",
                    modifier = Modifier.weight(1f),
                    onClick = {
                        request.callbacks.onToggleStar()
                        request.callbacks.onDismissRequest()
                    }
                )

                if (request.hasSyncGit) {
                    QuickActionGlassTile(
                        icon = AppIcons.Cloud.CloudSync.outlined,
                        label = "同步云端",
                        iconTint = MaterialTheme.colorScheme.primary,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        fillColor = innerTileFill,
                        borderColor = innerTileBorder,
                        testTag = "action_sheet_sync_git",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            request.callbacks.onDismissRequest()
                            request.callbacks.onSyncGit?.invoke()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ==========================================
            // 3. 次级操作精简单行列表（仅会唤起二级弹框的项保留极淡指示箭头）
            // ==========================================
            val listShape = remember { RoundedCornerShape(18.dp) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(listShape)
                    .background(listGroupFill)
                    .border(0.6.dp, listGroupBorder, listShape)
            ) {
                CompactActionRow(
                    icon = AppIcons.Action.Rename.outlined,
                    iconTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    title = "重命名",
                    showChevron = true,
                    testTag = "action_sheet_rename",
                    onClick = {
                        request.callbacks.onDismissRequest()
                        request.callbacks.onRename()
                    }
                )

                CompactRowDivider(isDark = isDark)

                CompactActionRow(
                    icon = AppIcons.Settings.Folder.outlined,
                    iconTint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    title = "移动至文件夹",
                    trailingHint = snippet.normalizedFolderPath.takeIf { it.isNotBlank() }?.substringAfterLast('/'),
                    showChevron = true,
                    testTag = "action_sheet_move_folder",
                    onClick = {
                        request.callbacks.onDismissRequest()
                        request.callbacks.onMoveToFolder()
                    }
                )

                if (request.hasExportLocalFolder && snippet.storageSource != "LOCAL_DISK") {
                    CompactRowDivider(isDark = isDark)
                    CompactActionRow(
                        icon = AppIcons.Action.Export.outlined,
                        iconTint = BrandEmerald,
                        title = "导出到本地文件夹",
                        showChevron = false,
                        testTag = "action_sheet_export_disk",
                        onClick = {
                            request.callbacks.onDismissRequest()
                            request.callbacks.onExportLocalFolder?.invoke()
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ==========================================
            // 4. 克制的危险操作单行胶囊（保留 heavy 触感与二次确认隔离）
            // ==========================================
            val dangerShape = remember { RoundedCornerShape(16.dp) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clip(dangerShape)
                    .background(dangerFill)
                    .border(0.6.dp, dangerBorder, dangerShape)
                    .bouncyClickable(
                        scaleDown = 0.97f,
                        hapticStyle = HapticStyle.HEAVY,
                        onClick = {
                            request.callbacks.onDismissRequest()
                            request.callbacks.onDelete()
                        }
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("action_sheet_delete_snippet"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = AppIcons.Action.Delete.outlined,
                    contentDescription = "删除代码片段",
                    tint = BrandRose,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "删除代码片段",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandRose,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * 顶部 Bento 快捷微晶磁贴（图标 + 简短词，零副标题）
 */
@Composable
private fun QuickActionGlassTile(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    labelColor: Color,
    fillColor: Color,
    borderColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val tileShape = remember { RoundedCornerShape(16.dp) }
    Column(
        modifier = modifier
            .heightIn(min = 60.dp)
            .clip(tileShape)
            .background(fillColor)
            .border(0.6.dp, borderColor, tileShape)
            .bouncyClickable(
                scaleDown = 0.96f,
                hapticStyle = HapticStyle.CONFIRM,
                onClick = onClick
            )
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = iconTint,
            modifier = Modifier.size(19.dp)
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = labelColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * 精简单行动作条目（48dp 最小触控高度，无冗余解释副标题）
 */
@Composable
private fun CompactActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    trailingHint: String? = null,
    showChevron: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .bouncyClickable(
                scaleDown = 0.985f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!trailingHint.isNullOrBlank()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailingHint,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (showChevron) {
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = AppIcons.Action.Forward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f),
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun CompactRowDivider(isDark: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 44.dp, end = 14.dp)
            .height(0.5.dp)
            .background(if (isDark) Color(0x16FFFFFF) else Color(0x0D000000))
    )
}
