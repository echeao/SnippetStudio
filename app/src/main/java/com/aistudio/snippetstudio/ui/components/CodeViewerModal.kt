package com.aistudio.snippetstudio.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import com.aistudio.snippetstudio.ui.util.CardContainerTransformClipShape
import com.aistudio.snippetstudio.ui.util.CardTransitionAnchor
import com.aistudio.snippetstudio.ui.util.HyperOsSpringSpecs
import com.aistudio.snippetstudio.ui.util.hyperOsCardContainerTransform
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import java.io.File
import java.io.FileOutputStream
import com.aistudio.snippetstudio.ui.util.formatFileSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.components.ai.AiCopilotSheet
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

import com.aistudio.snippetstudio.data.model.CodeFontType
import com.aistudio.snippetstudio.data.model.CodeWhitespaceMode

/**
 * 现代代码片段沉浸式查看器模态底纸 (CodeViewerModal)
 *
 * 【架构设计与现代 Android 教学定位】
 * 作为移动端代码资产检视的高频核心界面，本组件深度融合了原生高刷排版与跨端富媒体渲染：
 * 1. **双模渲染管线 (Dual-Mode Rendering Pipeline)**：
 *    - **原生等宽高亮代码流 (Code View)**：
 *      依托 [SyntaxHighlighter] 在纯 Compose 画布上实现分词与 SpanStyle 着色，
 *      支持双指横向滚动与自动换行 (Word Wrap) 动态切换，具备 256 容量 LRU 缓存池实现 120Hz 零卡顿；
 *    - **全功能富文本与 Web 引擎 (Preview View)**：
 *      针对 Markdown 与 HTML/CSS/JS 资产，自动激活轻量级 WebView 沙箱；
 *      内置 JSBridge 桥接，支持移动端视口与桌面级视口 (Desktop Viewport) 仿真无缝切换。
 * 2. **响应式双向数据持久化 (Bi-directional State Mutation)**：
 *    - 在 Markdown 预览模式下，支持直接点击勾选或取消任务复选框 `- [x]`；
 *    - 通过 JSBridge 将行列号回传给 Kotlin，原地原子更新并自动触发数据库落盘与本地磁盘 SAF 同步。
 * 3. **时光机快照与版本控制 (Time Machine & VCS Integration)**：
 *    - 具备与 Git 远端同步状态比对入口，支持直接触发三向 Diff 冲突查看器；
 *    - 支持展开本地历史快照 (Snapshot Time Machine)，随时一键回滚代码至任意历史修改节点。
 * 4. **Xiaomi 17 屏幕几何穿透与触感规范**：
 *    - 底部采用超椭圆圆角，状态栏与手势条采用安全内边距联合计算 (`WindowInsets.union`)；
 *    - 复制、收藏、切换视图均挂载 [rememberAppHaptics] 细腻线性马达微震反馈。
 *
 * @param snippet 当前待检视的代码片段持久化实体，为 null 时自动拦截跳过渲染
 * @param themeType 当前代码语法高亮配色主题（VS Code / Monokai 等）
 * @param codeFont 渲染等宽字体（JetBrains Mono、Fira Code、Cascadia Code 等）
 * @param isWordWrap 当前是否开启长行自动折行
 * @param onToggleWordWrap 切换长行折行开关回调
 * @param onDismiss 关闭模态底纸回调
 * @param onEdit 从查看态无缝下钻进入代码全功能编辑态回调
 * @param onSave 交互式原地修改内容保存回调（如勾选任务清单）
 * @param onToggleStar 切换代码星标收藏态回调
 * @param onSyncGit 触发单文件 Git 远端推送/拉取同步
 * @param onExportLocalFolder 导出代码至挂载的本地 SAF 目录
 * @param onRename 重命名代码片段与关联文件
 * @param onOpenSnapshotHistory 打开版本时光机历史快照弹窗
 * @param onOpenConflict 打开 Git 冲突三向解决编辑器
 * @param onToast 界面轻量级提示回调
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeViewerModal(
    snippet: SnippetEntity?,
    themeType: CodeThemeType,
    codeFont: CodeFontType = CodeFontType.SYSTEM_MONOSPACE,
    isWordWrap: Boolean = false,
    onToggleWordWrap: (() -> Unit)? = null,
    whitespaceMode: CodeWhitespaceMode = CodeWhitespaceMode.NONE,
    htmlDefaultOpenPreview: Boolean = true,
    anchor: CardTransitionAnchor? = null,
    externalTransitionProgress: MutableFloatState? = null,
    onDismissStart: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onEdit: (SnippetEntity) -> Unit,
    onSave: ((id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit)? = null,
    onToggleStar: (Long) -> Unit,
    onSyncGit: (SnippetEntity) -> Unit,
    onExportLocalFolder: ((SnippetEntity) -> Unit)? = null,
    onRename: ((SnippetEntity) -> Unit)? = null,
    onOpenSnapshotHistory: ((SnippetEntity) -> Unit)? = null,
    onOpenConflict: ((SnippetEntity) -> Unit)? = null,
    onToast: (String) -> Unit
) {
    if (snippet == null) return

    val context = LocalContext.current
    val preferences = remember { com.aistudio.snippetstudio.data.local.GitPreferences(context) }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val animProgress = remember { Animatable(0f) }
    val predictiveBackAnim = remember { Animatable(0f) }
    val predictiveSwipeEdge = remember { mutableFloatStateOf(1f) }
    val dragDismissOffsetY = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }
    var isHeavyViewerReady by remember(snippet.id) { mutableStateOf(false) }

    LaunchedEffect(snippet.id) {
        withFrameNanos { }
        withFrameNanos { }
        isHeavyViewerReady = true
    }

    LaunchedEffect(Unit) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = HyperOsSpringSpecs.WindowEnter
        ) {
            externalTransitionProgress?.floatValue = value.coerceIn(0f, 1f)
        }
        externalTransitionProgress?.floatValue = 1f
    }

    DisposableEffect(externalTransitionProgress) {
        onDispose {
            externalTransitionProgress?.floatValue = 0f
        }
    }

    val dismissWithAnimation: () -> Unit = remember(isDismissing, externalTransitionProgress, onDismissStart, onDismiss) {
        {
            if (!isDismissing) {
                isDismissing = true
                onDismissStart?.invoke()
                coroutineScope.launch {
                    animProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = HyperOsSpringSpecs.WindowExit
                    ) {
                        externalTransitionProgress?.floatValue = value.coerceIn(0f, 1f)
                    }
                    externalTransitionProgress?.floatValue = 0f
                    onDismiss()
                }
            }
        }
    }

    // 步骤一：双模渲染支持检测（推断 Markdown 语法）
    val isMarkdownSnippet = remember(snippet.category) {
        snippet.category.equals("Markdown", ignoreCase = true)
    }

    // 步骤二：推断 HTML 语法或代码正文中是否包含 HTML 典型标签
    val isHtmlSnippet = remember(snippet.category, snippet.content) {
        snippet.category.equals("HTML", ignoreCase = true) ||
            snippet.content.contains("<html", ignoreCase = true) ||
            snippet.content.contains("<!DOCTYPE", ignoreCase = true) ||
            snippet.content.contains("<div", ignoreCase = true)
    }

    // 标记当前代码资产是否具备富文本/网页沙箱预览能力
    val isPreviewSupported = isHtmlSnippet || isMarkdownSnippet

    // 🌟 响应式当前内容状态：支持 Markdown 预览交互时原地更新内容并向数据库/磁盘即时落盘
    var currentContent by remember(snippet.id, snippet.content) {
        mutableStateOf(snippet.content)
    }

    // 标记当前激活的视窗视图：Markdown 默认渲染预览，HTML 依据用户偏好决定默认网页预览或代码查看
    var isPreviewActive by remember(snippet.id) {
        mutableStateOf(
            resolveInitialPreviewMode(
                isExistingSnippet = true,
                category = snippet.category,
                content = snippet.content,
                htmlDefaultOpenPreview = htmlDefaultOpenPreview
            )
        )
    }

    // 动态亮度检测：根据 Surface 颜色亮度反算当前是否处于暗色模式
    val isDark = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }
    // 解析实际生效的代码主题（确保 AUTO_FOLLOW 在浅色模式下正确解析为 CLEAN_LIGHT）
    val effectiveThemeType = remember(themeType, isDark) { themeType.resolve(isDark) }
    val isCodeCanvasDark = effectiveThemeType != CodeThemeType.CLEAN_LIGHT
    // 预览画布默认背景：仅当宿主暗色或代码画布显式为暗色时进入暗色预览，浅色暖阳下默认白底预览
    val defaultPreviewBg = remember(isDark, isCodeCanvasDark) {
        if (isDark || isCodeCanvasDark) {
            PreviewBackground.DARK
        } else {
            PreviewBackground.LIGHT
        }
    }
    var previewBg by remember(defaultPreviewBg) { mutableStateOf(defaultPreviewBg) }
    var reloadPreviewTrigger by remember { mutableStateOf(0) }
    // 桌面端 1280px 仿真视口开关（针对 Web 响应式调试）
    var isDesktopMode by remember(snippet.id) { mutableStateOf(false) }

    // 全屏纯净查看模态框显隐控制器
    var isFullscreenOpen by remember(snippet.id) {
        mutableStateOf(false)
    }

    // 🌟 AI 智能伴写悬浮/全屏视窗显隐控制器（非编辑模式免切换直达）
    var isAiCopilotOpen by remember(snippet.id) {
        mutableStateOf(false)
    }

    // 🌟 状态提升 (State Hoisting)：以 snippet.id 为键将 aiViewModel 提升至查看器顶层，
    //    并复用 AppContainer 中的共享 AiAssistantRepository，确保与设置页 API Key 状态实时同源且共享连接池
    val aiViewModel = remember(snippet.id) {
        val aiRepo = com.aistudio.snippetstudio.di.AppContainer.getInstance(context).aiAssistantRepository
        com.aistudio.snippetstudio.ui.viewmodel.AiAssistantViewModel(aiRepo)
    }

    // 底部「更多操作」悬浮微晶浮岛显隐控制器
    var isMenuExpanded by remember { mutableStateOf(false) }
    // 注入触觉反馈调度器
    val haptics = rememberAppHaptics()

    // 展开更多浮岛时拦截返回手势，优先平滑收起浮岛
    BackHandler(enabled = isMenuExpanded) {
        isMenuExpanded = false
    }
    PredictiveBackHandler(enabled = !isDismissing && !isMenuExpanded && !isFullscreenOpen && !isAiCopilotOpen) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                val p = backEvent.progress.coerceIn(0f, 1f)
                predictiveBackAnim.snapTo(p)
                predictiveSwipeEdge.floatValue =
                    if (backEvent.swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                val mappedProgress = (1f - p * 0.36f).coerceIn(0.60f, 1f)
                animProgress.snapTo(mappedProgress)
                externalTransitionProgress?.floatValue = mappedProgress
            }
            coroutineScope.launch {
                predictiveBackAnim.animateTo(0f, animationSpec = HyperOsSpringSpecs.WindowExit)
            }
            dismissWithAnimation()
        } catch (_: kotlinx.coroutines.CancellationException) {
            coroutineScope.launch {
                launch {
                    predictiveBackAnim.animateTo(0f, animationSpec = HyperOsSpringSpecs.WindowEnter)
                }
                animProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = HyperOsSpringSpecs.WindowEnter
                ) {
                    externalTransitionProgress?.floatValue = value.coerceIn(0f, 1f)
                }
                externalTransitionProgress?.floatValue = 1f
            }
        }
    }

    // 缓存格式化后的修改时间戳
    val formattedDate = remember(snippet.updatedAt) {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
        sdf.format(Date(snippet.updatedAt))
    }

    // 实时单趟统计当前正文的行数、字数与 UTF-8 字节数，确保 AI 替换或任务勾选后不失真
    val (liveLineCount, liveCharCount, liveByteCount) = remember(currentContent) {
        if (currentContent.isEmpty()) {
            Triple(1, 0, 0)
        } else {
            var lines = 1
            var bytes = 0
            for (i in 0 until currentContent.length) {
                val ch = currentContent[i]
                if (ch == '\n') lines++
                val code = ch.code
                bytes += when {
                    code <= 0x7F -> 1
                    code <= 0x7FF -> 2
                    Character.isHighSurrogate(ch) -> 2
                    else -> 3
                }
            }
            Triple(lines, currentContent.length, bytes)
        }
    }

    val sheetSurfaceBg = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // 步骤三：同窗 HyperOS 4 真·卡片矩形容器变换（与全屏编辑器 100% 统一开合手感）
    val viewerClipShape = remember(anchor) {
        CardContainerTransformClipShape(
            progressProvider = { animProgress.value },
            anchor = anchor,
            screenCornerRadiusDp = 36f
        )
    }
    val dragDismissThresholdPx = with(density) { 84.dp.toPx() }

    Box(modifier = Modifier.fillMaxSize()) {
        // 联动背景暗幕
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = animProgress.value.coerceIn(0f, 1f) * if (isDark) 0.42f else 0.24f
                }
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {
                        haptics.subtle()
                        dismissWithAnimation()
                    }
                )
        )

        Surface(
            color = sheetSurfaceBg,
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxSize()
                .hyperOsCardContainerTransform(
                    progressProvider = { animProgress.value },
                    anchor = anchor,
                    clipShape = viewerClipShape,
                    predictiveBackProgressProvider = { predictiveBackAnim.value },
                    predictiveSwipeEdgeProvider = { predictiveSwipeEdge.floatValue },
                    isDismissingProvider = { isDismissing }
                )
                .graphicsLayer {
                    translationY = dragDismissOffsetY.value
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp)
                        .padding(bottom = 8.dp)
                ) {
                    // 顶部跟手下拉关闭指示条
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(snippet.id) {
                                detectVerticalDragGestures(
                                    onVerticalDrag = { change, dragAmount ->
                                        if (dragAmount > 0f || dragDismissOffsetY.value > 0f) {
                                            change.consume()
                                            coroutineScope.launch {
                                                dragDismissOffsetY.snapTo((dragDismissOffsetY.value + dragAmount).coerceAtLeast(0f))
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (dragDismissOffsetY.value >= dragDismissThresholdPx) {
                                            haptics.subtle()
                                            dismissWithAnimation()
                                        } else {
                                            coroutineScope.launch {
                                                dragDismissOffsetY.animateTo(0f, animationSpec = HyperOsSpringSpecs.WindowEnter)
                                            }
                                        }
                                    },
                                    onDragCancel = {
                                        coroutineScope.launch {
                                            dragDismissOffsetY.animateTo(0f, animationSpec = HyperOsSpringSpecs.WindowEnter)
                                        }
                                    }
                                )
                            }
                            .padding(top = 8.dp, bottom = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.26f))
                        )
                    }
                // 极简顶栏布局：[UnifiedLanguageStatusCapsule] ---------------- [○ AI] [○ ⛶] [⬭ 编辑] [○ ⋮]
                // 遵循 Apple Design 秩序美学与 HyperOS 微晶质感：左右对称，基线严密对齐，纯粹留白呼吸感
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 左侧：语言与存储状态一体化双段微晶胶囊（增加 weight 保护，防止大字号或长语言名挤占右侧操作区）
                    Box(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(end = 6.dp)
                    ) {
                        UnifiedLanguageStatusCapsule(
                            category = snippet.category,
                            snippet = snippet,
                            onStatusClick = {
                                if (onOpenSnapshotHistory != null) {
                                    haptics.tick()
                                    onOpenSnapshotHistory(snippet)
                                } else {
                                    haptics.subtle()
                                }
                            },
                            onToast = onToast
                        )
                    }

                    // 右侧核心操作组：无边框净面圆形热区（40dp）+ 弹性高度「编辑」胶囊，视觉轻盈且与全屏编辑器图标对齐
                    val softActionBg = if (isDark) HyperNoteSearchBgDark else HyperNoteSearchBgLight
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // 动作 0：AI 智能伴写（统一使用 1.65dp 圆头细线 AppIcons.Editor.AiSparkle + 主题主色）
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
                                .clickable {
                                    haptics.quickRise()
                                    isAiCopilotOpen = true
                                }
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("viewer_ai_copilot_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Editor.AiSparkle,
                                contentDescription = "AI 智能伴写",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // 动作 1：全屏沉浸阅读（40dp 净面圆形热区）
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(softActionBg)
                                .clickable {
                                    haptics.quickRise()
                                    isFullscreenOpen = true
                                }
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("viewer_quick_fullscreen_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Editor.Fullscreen.outlined,
                                contentDescription = "全屏沉浸阅读",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // 动作 1.5：若检测到 Git 冲突分支未合并，呈现冲突裁决警示胶囊
                        if (snippet.gitSyncStatus == "CONFLICT") {
                            FilledTonalButton(
                                onClick = {
                                    haptics.confirm()
                                    onOpenConflict?.invoke(snippet)
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = BrandAmber.copy(alpha = 0.16f),
                                    contentColor = BrandAmber
                                ),
                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .bouncyPress(scaleDown = 0.92f)
                            ) {
                                Icon(
                                    imageVector = AppIcons.State.Warning,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("冲突", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        // 动作 2：核心主编辑按钮（弹性高度净面胶囊，点击无缝衔接全屏编辑器）
                        FilledTonalButton(
                            onClick = {
                                haptics.confirm()
                                onDismiss()
                                onEdit(snippet.copy(content = currentContent))
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f),
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 11.dp, vertical = 6.dp),
                            modifier = Modifier
                                .heightIn(min = 38.dp)
                                .bouncyPress(scaleDown = 0.92f)
                                .testTag("viewer_edit_btn")
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Edit.outlined,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("编辑", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                        }

                        // 动作 3：更多操作（唤起底部悬浮微晶浮岛，替代旧式长龙 DropdownMenu）
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(softActionBg)
                                .clickable {
                                    haptics.quickRise()
                                    isMenuExpanded = true
                                }
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("viewer_more_menu_btn"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.More.outlined,
                                contentDescription = "更多操作",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Title & Meta Info Header（字号、行高与留白节奏与全屏编辑器严格对齐）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(
                            if (onRename != null) {
                                Modifier.bouncyClickable(
                                    scaleDown = 0.98f,
                                    hapticStyle = HapticStyle.CONFIRM,
                                    onClick = { onRename(snippet) }
                                )
                            } else Modifier
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = snippet.title,
                        fontSize = 21.sp,
                        lineHeight = 27.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.3).sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (onRename != null) {
                        Spacer(modifier = Modifier.width(4.dp))
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onRename(snippet)
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .bouncyPress(scaleDown = 0.85f)
                                .testTag("btn_rename_in_viewer")
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Rename.outlined,
                                contentDescription = "修改标题",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "$formattedDate · $liveLineCount 行 · $liveCharCount 字 · ${formatFileSize(liveByteCount)}",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // =======================================================================
                // 步骤 4.5：双模展示分段胶囊控制栏 (Segmented Mode Pill)
                // 仅在当前语言类型支持富文本或网页预览（如 HTML 或 Markdown）时激活
                // =======================================================================
                if (isPreviewSupported) {
                    val segmentTrackBg = if (isDark) HyperNoteSearchBgDark else HyperNoteSearchBgLight
                    val codeTabBg by animateColorAsState(
                        targetValue = if (!isPreviewActive) sheetSurfaceBg else Color.Transparent,
                        animationSpec = tween(durationMillis = 160),
                        label = "viewer_code_tab_bg"
                    )
                    val previewTabBg by animateColorAsState(
                        targetValue = if (isPreviewActive) sheetSurfaceBg else Color.Transparent,
                        animationSpec = tween(durationMillis = 160),
                        label = "viewer_preview_tab_bg"
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(segmentTrackBg)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // 左侧标签：源码语法着色模式 (Sora Engine)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = codeTabBg,
                            shadowElevation = if (!isPreviewActive && !isDark) 1.5.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.tick()
                                    isPreviewActive = false
                                }
                                .testTag("tab_viewer_code")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 6.5.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.Editor.Code.select(!isPreviewActive),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (!isPreviewActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "源码高亮",
                                    fontSize = 12.sp,
                                    fontWeight = if (!isPreviewActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (!isPreviewActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // 右侧标签：实时渲染预览模式 (WebView / CommonMark)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = previewTabBg,
                            shadowElevation = if (isPreviewActive && !isDark) 1.5.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    haptics.tick()
                                    isPreviewActive = true
                                }
                                .testTag("tab_viewer_preview")
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 6.5.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.Editor.Preview.select(isPreviewActive),
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = if (isPreviewActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isMarkdownSnippet) "Markdown 渲染" else "实时网页预览",
                                    fontSize = 12.sp,
                                    fontWeight = if (isPreviewActive) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isPreviewActive) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                // =======================================================================
                // 步骤 4.6：核心内容区动态挂载 (Content Renderer View)
                // =======================================================================
                if (!isHeavyViewerReady) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 6.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = remember(currentContent) { currentContent.lineSequence().take(18).joinToString("\n") },
                            fontFamily = codeFont.toFontFamily(),
                            fontSize = 13.sp,
                            lineHeight = 20.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                        )
                    }
                } else if (isPreviewSupported && isPreviewActive) {
                    HtmlPreviewView(
                        htmlContent = currentContent,
                        previewBg = previewBg,
                        contentType = if (isMarkdownSnippet) PreviewContentType.MARKDOWN else PreviewContentType.HTML,
                        isDesktopMode = isDesktopMode,
                        onDesktopModeChange = { isDesktopMode = it },
                        reloadTrigger = reloadPreviewTrigger,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        onToast = onToast,
                        // Markdown 任务列表交互联动：原地更新内存状态并自动向底层持久化层回写
                        onTaskToggle = { lineIndex, isChecked ->
                            val updated = com.aistudio.snippetstudio.ui.markdown.MarkdownTaskHelper.toggleTaskAtLine(
                                content = currentContent,
                                targetLineIndex = lineIndex,
                                isChecked = isChecked
                            )
                            if (updated != currentContent) {
                                currentContent = updated
                                onSave?.invoke(
                                    snippet.id,
                                    snippet.title,
                                    snippet.category,
                                    updated,
                                    snippet.isStarred,
                                    snippet.tags
                                )
                            }
                        }
                    )
                } else {
                    // 使用 Sora-Editor 专业文本引擎，注入真实解析后的有效代码主题与明暗标识
                    val codeLang = remember(snippet.category) {
                        com.aistudio.snippetstudio.data.model.CodeLanguage.fromDisplayName(snippet.category)
                    }
                    SoraCodeEditorView(
                        content = currentContent,
                        language = codeLang,
                        themeType = effectiveThemeType,
                        codeFont = codeFont,
                        isDarkTheme = isCodeCanvasDark,
                        isReadOnly = true,
                        isWordWrap = isWordWrap,
                        whitespaceMode = whitespaceMode,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                }
            }

            // 底部淡入淡出「更多操作」悬浮微晶浮岛
            ViewerMoreOptionsIsland(
                visible = isMenuExpanded,
                snippet = snippet,
                isDark = isDark,
                navBottomInset = navBarBottomInset,
                isMarkdownSnippet = isMarkdownSnippet,
                isPreviewSupported = isPreviewSupported,
                isPreviewActive = isPreviewActive,
                isWordWrap = isWordWrap,
                previewBg = previewBg,
                isDesktopMode = isDesktopMode,
                hasRename = onRename != null,
                hasSnapshotHistory = onOpenSnapshotHistory != null,
                hasExportLocal = onExportLocalFolder != null,
                onDismiss = { isMenuExpanded = false },
                onCopyAll = {
                    haptics.confirm()
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText(if (isMarkdownSnippet) "Markdown Text" else "code", currentContent)
                    clipboard.setPrimaryClip(clip)
                    onToast(if (isMarkdownSnippet && isPreviewActive) "Markdown 全文已复制" else "代码已复制到剪贴板")
                },
                onToggleStar = {
                    haptics.tick()
                    onToggleStar(snippet.id)
                    onToast(if (snippet.isStarred) "已取消收藏" else "已添加到收藏")
                },
                onRename = {
                    haptics.tick()
                    onRename?.invoke(snippet)
                },
                onShare = {
                    haptics.tick()
                    val sendIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TITLE, snippet.title)
                        putExtra(Intent.EXTRA_TEXT, currentContent)
                        type = "text/plain"
                    }
                    context.startActivity(Intent.createChooser(sendIntent, "分享代码片段"))
                },
                onToggleWordWrap = {
                    haptics.tick()
                    if (onToggleWordWrap != null) {
                        onToggleWordWrap()
                    } else {
                        preferences.saveIsWordWrap(!isWordWrap)
                    }
                    onToast(if (!isWordWrap) "已开启代码自动折行" else "已开启长行横向滚动")
                },
                onOpenSnapshotHistory = {
                    haptics.tick()
                    onOpenSnapshotHistory?.invoke(snippet)
                },
                onOpenConflict = {
                    haptics.confirm()
                    onOpenConflict?.invoke(snippet)
                },
                onSyncGit = {
                    haptics.confirm()
                    onSyncGit(snippet)
                },
                onExportLocalFolder = {
                    haptics.confirm()
                    onExportLocalFolder?.invoke(snippet)
                },
                onOpenGitInBrowser = {
                    val htmlUrl = snippet.gitHtmlUrl
                    if (!htmlUrl.isNullOrBlank()) {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(htmlUrl))
                        context.startActivity(intent)
                    }
                },
                onRefreshPreview = {
                    haptics.tick()
                    reloadPreviewTrigger++
                    onToast("已重新渲染预览")
                },
                onOpenExternalPreview = {
                    try {
                        val cacheFile = File(context.cacheDir, "preview.html")
                        val htmlToOpen = if (isMarkdownSnippet) {
                            com.aistudio.snippetstudio.ui.markdown.MarkdownTemplate.renderHtml(currentContent, previewBg)
                        } else {
                            currentContent
                        }
                        FileOutputStream(cacheFile).use { out ->
                            out.write(htmlToOpen.toByteArray(Charsets.UTF_8))
                        }
                        val uri = androidx.core.content.FileProvider.getUriForFile(
                            context,
                            "${context.packageName}.provider",
                            cacheFile
                        )
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            setDataAndType(uri, "text/html")
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        onToast("已在本地就绪")
                    }
                },
                onCyclePreviewBg = {
                    haptics.tick()
                    previewBg = when (previewBg) {
                        PreviewBackground.LIGHT -> PreviewBackground.DARK
                        PreviewBackground.DARK -> PreviewBackground.OLED_BLACK
                        PreviewBackground.OLED_BLACK -> PreviewBackground.TRANSPARENT
                        PreviewBackground.TRANSPARENT -> PreviewBackground.LIGHT
                    }
                },
                onToggleDesktopMode = {
                    isDesktopMode = !isDesktopMode
                    haptics.tick()
                    onToast(if (isDesktopMode) "已切换至电脑桌面视口 (1280px)" else "已切换至手机移动视口")
                }
            )
        }
        }
    }

    // =======================================================================
    // 步骤 4.7：沉浸式全屏巨幕检视层联动 (Fullscreen Viewer Overlay)
    // =======================================================================
    if (isFullscreenOpen) {
        FullscreenViewerModal(
            snippet = snippet,
            initialThemeType = themeType,
            codeFont = codeFont,
            initialIsPreview = isPreviewActive,
            initialIsDesktopMode = isDesktopMode,
            isWordWrap = isWordWrap,
            onToggleWordWrap = onToggleWordWrap,
            whitespaceMode = whitespaceMode,
            onDismiss = { isFullscreenOpen = false },
            onEdit = { snip ->
                isFullscreenOpen = false
                onDismiss()
                onEdit(snip)
            },
            onSave = onSave,
            onToggleStar = onToggleStar,
            onSyncGit = onSyncGit,
            onToast = onToast
        )
    }

    // =======================================================================
    // 步骤 4.8：AI 智能伴写悬浮/全屏视窗挂载 (非编辑模式直达)
    // =======================================================================
    if (isAiCopilotOpen) {
        AiCopilotSheet(
            viewModel = aiViewModel,
            fileName = snippet.title.ifBlank { "代码片段" },
            currentCode = currentContent,
            currentLanguage = snippet.category,
            isSelection = false,
            onDismiss = { isAiCopilotOpen = false },
            onInsertCode = { textToInsert ->
                val newContent = currentContent + "\n" + textToInsert
                currentContent = newContent
                onSave?.invoke(
                    snippet.id,
                    snippet.title,
                    snippet.category,
                    newContent,
                    snippet.isStarred,
                    snippet.tags
                )
                onToast("已追加插入 AI 代码并自动保存")
            },
            onReplaceCode = { newCode ->
                currentContent = newCode
                onSave?.invoke(
                    snippet.id,
                    snippet.title,
                    snippet.category,
                    newCode,
                    snippet.isStarred,
                    snippet.tags
                )
                onToast("已应用 AI 代码并自动保存")
            },
            onOpenSettings = {
                onToast("请前往主界面「设置」选项卡配置 AI 凭证")
            },
            onToast = onToast
        )
    }
}

/**
 * 查看器底部淡入淡出「更多操作」悬浮微晶浮岛 (ViewerMoreOptionsIsland)
 *
 * 将原有的 13 项长龙 DropdownMenu 收纳为四周闭合 28dp 圆角浮岛，与编辑页更多浮岛交互体系完全统一。
 */
@Composable
private fun ViewerMoreOptionsIsland(
    visible: Boolean,
    snippet: SnippetEntity,
    isDark: Boolean,
    navBottomInset: androidx.compose.ui.unit.Dp,
    isMarkdownSnippet: Boolean,
    isPreviewSupported: Boolean,
    isPreviewActive: Boolean,
    isWordWrap: Boolean,
    previewBg: PreviewBackground,
    isDesktopMode: Boolean,
    hasRename: Boolean,
    hasSnapshotHistory: Boolean,
    hasExportLocal: Boolean,
    onDismiss: () -> Unit,
    onCopyAll: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onToggleWordWrap: () -> Unit,
    onOpenSnapshotHistory: () -> Unit,
    onOpenConflict: () -> Unit,
    onSyncGit: () -> Unit,
    onExportLocalFolder: () -> Unit,
    onOpenGitInBrowser: () -> Unit,
    onRefreshPreview: () -> Unit,
    onOpenExternalPreview: () -> Unit,
    onCyclePreviewBg: () -> Unit,
    onToggleDesktopMode: () -> Unit
) {
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val islandBg = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val itemBg = if (isDark) HyperNoteSubtleBgDark else HyperNoteSubtleBgLight
    val dividerColor = if (isDark) HyperNoteBorderDark else HyperNoteBorderLight
    val primaryTint = MaterialTheme.colorScheme.primary
    val primaryText = MaterialTheme.colorScheme.onSurface
    val mutedText = MaterialTheme.colorScheme.onSurfaceVariant

    val runAndFadeOut: (() -> Unit) -> Unit = { action ->
        onDismiss()
        action()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // 1. 背景暗幕遮罩（独立淡入淡出）
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)),
            exit = fadeOut(animationSpec = tween(durationMillis = 160))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isDark) Color.Black.copy(alpha = 0.62f) else Color.Black.copy(alpha = 0.28f)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss
                    )
            )
        }

        // 2. 底部悬浮微晶浮岛本体（淡入淡出 + 轻量物理弹入）
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(durationMillis = 180)) +
                slideInVertically(
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 500f),
                    initialOffsetY = { it / 4 }
                ) +
                scaleIn(
                    initialScale = 0.96f,
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 500f)
                ),
            exit = fadeOut(animationSpec = tween(durationMillis = 150)) +
                slideOutVertically(
                    animationSpec = tween(durationMillis = 160),
                    targetOffsetY = { it / 5 }
                ) +
                scaleOut(
                    targetScale = 0.97f,
                    animationSpec = tween(durationMillis = 150)
                ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp)
                .padding(bottom = maxOf(navBottomInset, 12.dp) + 12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = islandBg,
                shadowElevation = if (isDark) 0.dp else 12.dp,
                border = if (isDark) BorderStroke(0.6.dp, HyperNoteBorderDark) else null,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .heightIn(max = screenHeight * 0.76f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    // 头部：标题 + 语言药丸 + 关闭图标
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "更多操作",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryText
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = itemBg
                            ) {
                                Text(
                                    text = snippet.category,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = mutedText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Close,
                                contentDescription = "关闭更多操作",
                                tint = mutedText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // 区域 1：高频快捷动作瓷砖
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ViewerIslandQuickTile(
                            icon = AppIcons.Action.Copy.outlined,
                            label = if (isMarkdownSnippet && isPreviewActive) "复制正文" else "复制代码",
                            iconTint = primaryTint,
                            isHighlighted = false,
                            highlightColor = primaryTint,
                            itemBg = itemBg,
                            primaryText = primaryText,
                            onClick = { runAndFadeOut(onCopyAll) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("viewer_copy_btn")
                        )
                        ViewerIslandQuickTile(
                            icon = AppIcons.Action.Star.select(snippet.isStarred),
                            label = if (snippet.isStarred) "已收藏" else "收藏",
                            iconTint = if (snippet.isStarred) BrandAmber else primaryText,
                            isHighlighted = snippet.isStarred,
                            highlightColor = BrandAmber,
                            itemBg = itemBg,
                            primaryText = primaryText,
                            onClick = { runAndFadeOut(onToggleStar) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("viewer_menu_toggle_star")
                        )
                        if (hasRename) {
                            ViewerIslandQuickTile(
                                icon = AppIcons.Action.Rename.outlined,
                                label = "重命名",
                                iconTint = primaryText,
                                isHighlighted = false,
                                highlightColor = primaryTint,
                                itemBg = itemBg,
                                primaryText = primaryText,
                                onClick = { runAndFadeOut(onRename) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("viewer_menu_rename")
                            )
                        }
                        ViewerIslandQuickTile(
                            icon = AppIcons.Action.Share.outlined,
                            label = "分享",
                            iconTint = primaryText,
                            isHighlighted = false,
                            highlightColor = primaryTint,
                            itemBg = itemBg,
                            primaryText = primaryText,
                            onClick = { runAndFadeOut(onShare) },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // 区域 2：版本、同步与阅读设置分组卡
                    Text(
                        text = "同步与阅读工具",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryTint,
                        modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = itemBg,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            var hasAboveItem = false

                            if (!isPreviewActive) {
                                hasAboveItem = true
                                ViewerIslandRowItem(
                                    icon = AppIcons.Editor.WrapText,
                                    iconTint = if (isWordWrap) primaryTint else mutedText,
                                    title = "自动折行",
                                    trailingText = if (isWordWrap) "开启" else "横向滚动",
                                    trailingAccent = isWordWrap,
                                    accentColor = primaryTint,
                                    primaryText = primaryText,
                                    mutedText = mutedText,
                                    onClick = { runAndFadeOut(onToggleWordWrap) },
                                    modifier = Modifier.testTag("viewer_word_wrap_btn")
                                )
                            }

                            if (hasSnapshotHistory) {
                                if (hasAboveItem) ViewerIslandDivider(dividerColor)
                                hasAboveItem = true
                                ViewerIslandRowItem(
                                    icon = AppIcons.State.History,
                                    iconTint = primaryTint,
                                    title = "历史快照时光机",
                                    trailingText = "最近2次",
                                    trailingAccent = false,
                                    accentColor = primaryTint,
                                    primaryText = primaryText,
                                    mutedText = mutedText,
                                    onClick = { runAndFadeOut(onOpenSnapshotHistory) },
                                    modifier = Modifier.testTag("viewer_menu_snapshot_history")
                                )
                            }

                            if (snippet.gitSyncStatus == "CONFLICT") {
                                if (hasAboveItem) ViewerIslandDivider(dividerColor)
                                hasAboveItem = true
                                ViewerIslandRowItem(
                                    icon = AppIcons.State.Warning,
                                    iconTint = BrandAmber,
                                    title = "裁决版本冲突 (Git Diff)",
                                    trailingText = "待处理",
                                    trailingAccent = true,
                                    accentColor = BrandAmber,
                                    primaryText = primaryText,
                                    mutedText = mutedText,
                                    onClick = { runAndFadeOut(onOpenConflict) }
                                )
                            }

                            if (hasAboveItem) ViewerIslandDivider(dividerColor)
                            ViewerIslandRowItem(
                                icon = AppIcons.Cloud.CloudSync.outlined,
                                iconTint = primaryTint,
                                title = "同步至 Git 云端",
                                trailingText = null,
                                trailingAccent = false,
                                accentColor = primaryTint,
                                primaryText = primaryText,
                                mutedText = mutedText,
                                onClick = { runAndFadeOut(onSyncGit) },
                                modifier = Modifier.testTag("viewer_sync_git")
                            )

                            if (snippet.storageSource != "LOCAL_DISK" && hasExportLocal) {
                                ViewerIslandDivider(dividerColor)
                                ViewerIslandRowItem(
                                    icon = AppIcons.Action.Export.outlined,
                                    iconTint = BrandEmerald,
                                    title = "落盘至手机文件夹",
                                    trailingText = null,
                                    trailingAccent = false,
                                    accentColor = primaryTint,
                                    primaryText = primaryText,
                                    mutedText = mutedText,
                                    onClick = { runAndFadeOut(onExportLocalFolder) },
                                    modifier = Modifier.testTag("viewer_export_local_folder")
                                )
                            }

                            if (!snippet.gitHtmlUrl.isNullOrBlank()) {
                                ViewerIslandDivider(dividerColor)
                                ViewerIslandRowItem(
                                    icon = AppIcons.Action.JumpExternal,
                                    iconTint = primaryTint,
                                    title = "在浏览器中查看 Git",
                                    trailingText = null,
                                    trailingAccent = false,
                                    accentColor = primaryTint,
                                    primaryText = primaryText,
                                    mutedText = mutedText,
                                    onClick = { runAndFadeOut(onOpenGitInBrowser) }
                                )
                            }
                        }
                    }

                    // 区域 3：富文本 / 网页预览专属选项（仅预览激活时展示）
                    if (isPreviewSupported && isPreviewActive) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isMarkdownSnippet) "Markdown 预览" else "网页沙箱预览",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = primaryTint,
                            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = itemBg,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                ViewerIslandRowItem(
                                    icon = AppIcons.Action.Refresh.outlined,
                                    iconTint = primaryTint,
                                    title = if (isMarkdownSnippet) "刷新 Markdown 预览" else "刷新网页预览",
                                    trailingText = null,
                                    trailingAccent = false,
                                    accentColor = primaryTint,
                                    primaryText = primaryText,
                                    mutedText = mutedText,
                                    onClick = { runAndFadeOut(onRefreshPreview) },
                                    modifier = Modifier.testTag("viewer_btn_refresh_preview")
                                )
                                ViewerIslandDivider(dividerColor)
                                ViewerIslandRowItem(
                                    icon = AppIcons.Action.JumpExternal,
                                    iconTint = primaryTint,
                                    title = "在外部浏览器打开",
                                    trailingText = null,
                                    trailingAccent = false,
                                    accentColor = primaryTint,
                                    primaryText = primaryText,
                                    mutedText = mutedText,
                                    onClick = { runAndFadeOut(onOpenExternalPreview) },
                                    modifier = Modifier.testTag("viewer_btn_browser_preview")
                                )
                                ViewerIslandDivider(dividerColor)
                                ViewerIslandRowItem(
                                    icon = AppIcons.Settings.Palette.outlined,
                                    iconTint = mutedText,
                                    title = "画布背景",
                                    trailingText = previewBg.label,
                                    trailingAccent = false,
                                    accentColor = primaryTint,
                                    primaryText = primaryText,
                                    mutedText = mutedText,
                                    onClick = onCyclePreviewBg,
                                    modifier = Modifier.testTag("viewer_btn_toggle_bg")
                                )
                                if (!isMarkdownSnippet) {
                                    ViewerIslandDivider(dividerColor)
                                    ViewerIslandRowItem(
                                        icon = AppIcons.Editor.Desktop.select(isDesktopMode),
                                        iconTint = if (isDesktopMode) primaryTint else mutedText,
                                        title = "仿真视口",
                                        trailingText = if (isDesktopMode) "电脑 1280px" else "手机端",
                                        trailingAccent = isDesktopMode,
                                        accentColor = primaryTint,
                                        primaryText = primaryText,
                                        mutedText = mutedText,
                                        onClick = { runAndFadeOut(onToggleDesktopMode) },
                                        modifier = Modifier.testTag("viewer_btn_toggle_desktop_mode")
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

@Composable
private fun ViewerIslandQuickTile(
    icon: ImageVector,
    label: String,
    iconTint: Color,
    isHighlighted: Boolean,
    highlightColor: Color,
    itemBg: Color,
    primaryText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isHighlighted) highlightColor.copy(alpha = 0.14f) else itemBg,
        border = if (isHighlighted) BorderStroke(0.8.dp, highlightColor.copy(alpha = 0.45f)) else null,
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .bouncyClickable(
                scaleDown = 0.94f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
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
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = if (isHighlighted) highlightColor else primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ViewerIslandRowItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    trailingText: String?,
    trailingAccent: Boolean,
    accentColor: Color,
    primaryText: Color,
    mutedText: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .bouncyClickable(
                scaleDown = 0.985f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(11.dp))
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!trailingText.isNullOrBlank()) {
                Text(
                    text = trailingText,
                    fontSize = 12.sp,
                    fontWeight = if (trailingAccent) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (trailingAccent) accentColor else mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 120.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Icon(
                imageVector = AppIcons.Action.Forward,
                contentDescription = null,
                tint = mutedText.copy(alpha = 0.45f),
                modifier = Modifier.size(12.dp)
            )
        }
    }
}

@Composable
private fun ViewerIslandDivider(color: Color) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 43.dp, end = 14.dp)
            .height(0.6.dp)
            .background(color)
    )
}
