package com.aistudio.snippetstudio.ui.screens

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import com.aistudio.snippetstudio.ui.theme.LocalAppBackdropState
import com.aistudio.snippetstudio.ui.theme.LocalGlassBlurEnabled
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropSource
import com.aistudio.snippetstudio.ui.theme.rememberHyperOsBackdropState
import com.aistudio.snippetstudio.ui.util.CardTransitionAnchor
import com.aistudio.snippetstudio.ui.util.LocalCardTransitionHandoff
import com.aistudio.snippetstudio.ui.util.LocalTransitionAnchorRecorder
import kotlinx.coroutines.launch
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aistudio.snippetstudio.data.model.SnippetTemplateEntity
import com.aistudio.snippetstudio.ui.components.AppToast
import com.aistudio.snippetstudio.ui.components.CodeEditorSheet
import com.aistudio.snippetstudio.ui.components.CodeViewerModal
import com.aistudio.snippetstudio.ui.components.ConflictResolutionDialog
import com.aistudio.snippetstudio.ui.components.DeleteFolderConfirmDialog
import com.aistudio.snippetstudio.ui.components.FolderEditDialog
import com.aistudio.snippetstudio.ui.components.FolderNavigationDrawer
import com.aistudio.snippetstudio.ui.components.MoveToFolderDialog
import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.ui.components.QuickCreateSheet
import com.aistudio.snippetstudio.ui.components.RadialCreateFab
import com.aistudio.snippetstudio.ui.components.RenameSnippetDialog
import com.aistudio.snippetstudio.ui.components.SnapshotHistoryDialog
import com.aistudio.snippetstudio.ui.components.LocalSnippetActionSheetHost
import com.aistudio.snippetstudio.ui.components.SnippetActionSheetHostOverlay
import com.aistudio.snippetstudio.ui.components.rememberSnippetActionSheetHost
import com.aistudio.snippetstudio.ui.components.TemplateManageDialog
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import com.aistudio.snippetstudio.ui.viewmodel.SnippetViewModel

/**
 * =========================================================================================
 * 架构分层：UI 顶层脚手架与导航挂载层 (Root UI & Navigation Host Layer)
 * 模块定位：全应用主屏幕架构容器 (Root Composable Screen)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 状态提升模式 (State Hoisting)：
 *    - 为什么将四个 Tab 的 `LazyListState`（[dashboardListState], [filesListState] 等）
 *      统一提升并声明在 [MainAppScreen] 顶层？
 *      若在各自 Tab 内部调用 `rememberLazyListState()`，一旦 Tab 被切换卸载，滚动偏移量会被彻底丢弃；
 *      通过在父组件中提升状态，用户在不同 Tab 之间来回切换时，每个页面的滚动位置与视口状态均得到完美保持。
 * 2. 硬件着色器缓存 (`Modifier.drawWithCache`)：
 *    - 避免在每帧重绘循环中调用 `Brush.radialGradient(...)` 分配新对象；
 *    - `drawWithCache` 会在布局尺寸未变时持久复用已创建的渐变着色器，
 *      让 GPU 直接走硬件着色器渲染，从源头消灭 GC 压力，保障 Xiaomi 17 屏幕 120Hz 满帧不掉帧，
 *      并在画面静止时让 LTPO 屏幕迅速回落至 1Hz 节能。
 * 3. 弹窗与抽屉路由调度中枢：
 *    - 作为全局单例 Dialog / ModalBottomSheet 的统一挂载点（代码查看器、全屏编辑、冲突裁决、
 *      时光机快照恢复、极速新建抽屉），避免在深层子组件中重复声明导致窗口层级错乱。
 * =========================================================================================
 *
 * @param viewModel 全局状态管理中枢实例
 * @param isDarkTheme 当前应用/系统是否处于暗黑深色模式
 */
@Composable
fun MainAppScreen(
    viewModel: SnippetViewModel = viewModel(),
    isDarkTheme: Boolean = isSystemInDarkTheme()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val isGlassBlurEnabled by viewModel.isGlassBlurEnabledStateFlow.collectAsState()
    val appBackdropState = rememberHyperOsBackdropState()
    val haptics = rememberAppHaptics()
    // 右下角 FAB 长按呼出的快速创作悬浮浮岛（剪贴板归档 / 模板新建 / 新建文件夹）
    var isQuickMenuOpen by remember { mutableStateOf(false) }
    // 左侧悬浮目录侧边栏状态与 GPU 景深进度（仅在 graphicsLayer 读取，0 重组）
    var isFolderDrawerOpen by remember { mutableStateOf(false) }
    val drawerTransitionProgress = remember { mutableFloatStateOf(0f) }
    // 列表上滑自动收起 FAB 与搜索框的联动标志
    var isFabHiddenByScroll by remember { mutableStateOf(false) }
    var isTopRightMenuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.activeTab) {
        if (uiState.activeTab != 1) {
            isFabHiddenByScroll = false
        }
    }
    val coroutineScope = rememberCoroutineScope()
    // 根视窗尺寸与卡片/按钮视觉锚点（归一化 0f..1f），用于全屏编辑页从点击位置自然展开与归位
    var rootWindowSize by remember { mutableStateOf(IntSize.Zero) }
    var transitionAnchor by remember { mutableStateOf<CardTransitionAnchor?>(null) }

    // 二级子页（Git 同步中心 / 设置页）预测性返回跟手状态（仅在 graphicsLayer 读取，0 重组）
    val tabBackProgress = remember { androidx.compose.animation.core.Animatable(0f) }
    val tabBackSwipeEdge = remember { mutableFloatStateOf(1f) }
    val tabBackShape = remember { RoundedCornerShape(24.dp) }

    // 处于二级子页（Git 同步中心 / 设置页）时，接入原生预测性返回手势，跟手微缩侧移并平滑退回主笔记流
    PredictiveBackHandler(enabled = uiState.activeTab != 1 && !uiState.isEditorOpen && !uiState.isViewerOpen && !isFolderDrawerOpen) { progressFlow ->
        try {
            progressFlow.collect { backEvent ->
                tabBackSwipeEdge.floatValue =
                    if (backEvent.swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
                tabBackProgress.snapTo(backEvent.progress.coerceIn(0f, 1f))
            }
            haptics.tick()
            tabBackProgress.snapTo(0f)
            viewModel.setActiveTab(1)
        } catch (_: kotlinx.coroutines.CancellationException) {
            coroutineScope.launch {
                tabBackProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(dampingRatio = 1.0f, stiffness = 520f)
                )
            }
        }
    }

    // 🌟 Xiaomi 17 OLED 极致纯黑深度省电与环境流光氛围动态联动
    val currentAtmosphere = uiState.atmosphereTheme
    val backgroundBrush = remember(currentAtmosphere, isDarkTheme) {
        currentAtmosphere.getBackgroundBrush(isDarkTheme)
    }

    // 真正沉浸式全屏画卷 (True Full-Bleed Edge-to-Edge)
    // 状态栏与手势条全通透，背景与流光氛围直接穿透屏幕边界
    val anchorRecorder = remember {
        { anchor: CardTransitionAnchor ->
            transitionAnchor = anchor
        }
    }

    val snippetActionSheetHost = rememberSnippetActionSheetHost()

    CompositionLocalProvider(
        LocalTransitionAnchorRecorder provides anchorRecorder,
        LocalAppBackdropState provides appBackdropState,
        LocalGlassBlurEnabled provides isGlassBlurEnabled,
        LocalSnippetActionSheetHost provides snippetActionSheetHost
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { rootWindowSize = it }
            .background(backgroundBrush)
    ) {
        // 旗舰级环境柔光微光场 (Ambient Atmospheric Glow Orbs) - 深度利用 Xiaomi 17 P3 广色域面板
        // 使用 drawWithCache 实现静态单 Pass 绘制与着色器复用，彻底消灭每帧重绘的 Brush 分配，完全释放 LTPO 1Hz 降频能力
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val topOrbColor = currentAtmosphere.getTopOrbColor(isDarkTheme)
                    val bottomOrbColor = currentAtmosphere.getBottomOrbColor(isDarkTheme)
                    val hasOrbs = topOrbColor != Color.Transparent || bottomOrbColor != Color.Transparent

                    if (!hasOrbs) {
                        // 纯粹极客模式彻底跳过微光绘制，达成 100% OLED 像素完全关断
                        onDrawBehind { }
                    } else {
                        val topCenter = Offset(size.width * 0.9f, size.height * 0.08f)
                        val topRadius = size.width * 0.75f
                        val topBrush = Brush.radialGradient(
                            colors = listOf(topOrbColor, Color.Transparent),
                            center = topCenter,
                            radius = topRadius
                        )

                        val bottomCenter = Offset(size.width * 0.1f, size.height * 0.92f)
                        val bottomRadius = size.width * 0.8f
                        val bottomBrush = Brush.radialGradient(
                            colors = listOf(bottomOrbColor, Color.Transparent),
                            center = bottomCenter,
                            radius = bottomRadius
                        )

                        onDrawBehind {
                            // 顶部右上角柔光（渗透入透明状态栏与看板卡片）
                            drawCircle(
                                brush = topBrush,
                                radius = topRadius,
                                center = topCenter
                            )

                            // 底部左下角柔光（渗透入悬浮微水晶磨砂 Dock 与导航栏）
                            drawCircle(
                                brush = bottomBrush,
                                radius = bottomRadius,
                                center = bottomCenter
                            )
                        }
                    }
                }
        )

        // 🌟 方案 C 核心：全应用主列表状态提升 (State Hoisting)
        // 既用于保全切页时的滚动位置，又为顶部状态栏提供精准毫秒级的无误差滚动进度监听
        val dashboardListState = rememberLazyListState()
        val filesListState = rememberLazyListState()
        val filesMasonryState = rememberLazyStaggeredGridState()
        val gitSyncListState = rememberLazyListState()
        val settingsListState = rememberLazyListState()

        val currentListState = when (uiState.activeTab) {
            1 -> filesListState
            2 -> gitSyncListState
            3 -> settingsListState
            else -> filesListState
        }

        val isMasonryActive = uiState.activeTab == 1 &&
            uiState.folderLayoutMode != com.aistudio.snippetstudio.data.model.FolderLayoutMode.CLASSIC_TREE &&
            uiState.isMasonryView &&
            !uiState.isCompactView

        // 🌟 顶部状态栏自适应流光微晕驱动器 (静止在顶部时 100% 纯净通透透明，随列表或双列瀑布流向上滚动平滑浮现)
        val topScrimProgress by remember(currentListState, filesMasonryState, isMasonryActive) {
            derivedStateOf {
                val (firstIndex, firstOffset) = if (isMasonryActive) {
                    filesMasonryState.firstVisibleItemIndex to filesMasonryState.firstVisibleItemScrollOffset
                } else {
                    currentListState.firstVisibleItemIndex to currentListState.firstVisibleItemScrollOffset
                }
                if (firstIndex > 0) {
                    1f
                } else {
                    // 当首项处于视口顶端时，随手指向上拉动 0~36dp 线性过渡至 1f
                    (firstOffset / 100f).coerceIn(0f, 1f)
                }
            }
        }

        // 遵循 Xiaomi 17 屏幕 120Hz LTPO 临界阻尼规范，手势回弹与滑动皆如丝般平滑
        // 🚀 流畅度优化：保持 State 引用（非 by 委托），仅在子组件 [TopAdaptiveScrim] 的私有
        // 重组作用域内读取，杜绝滚动首屏 100px 期间逐帧触发整个 MainAppScreen 根脚手架重组
        val animatedScrimAlphaState = animateFloatAsState(
            targetValue = topScrimProgress,
            animationSpec = spring(
                dampingRatio = 1.0f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "top_scrim_alpha_spring"
        )

        // 🌟 HyperOS 景深层级同帧联动（零根重组架构）：
        // 1. 全屏编辑器/详情页的进退场进度通过 [editorTransitionProgress] 逐帧直传至底层主屏 GPU 图层，
        //    退场第 1 帧底层主屏即同步从 0.965f -> 1.0f 迎面浮出，彻底消灭「浮层先消失、主屏再滞后回弹」的割裂感；
        // 2. 不使用 `by` 委托在 MainAppScreen 顶层解包动画浮点值，仅在 graphicsLayer 闭包内读取 .value/.floatValue，
        //    确保 120Hz 进退场动画期间 0 次 MainAppScreen / FilesTab 根树重组。
        val editorTransitionProgress = remember { mutableFloatStateOf(0f) }
        var isEditorDismissing by remember { mutableStateOf(false) }

        // 当编辑器完全关闭或重新打开时重置状态，防止异常中断导致底层缩放残留
        LaunchedEffect(uiState.isEditorOpen) {
            if (!uiState.isEditorOpen) {
                editorTransitionProgress.floatValue = 0f
                isEditorDismissing = false
            } else {
                isEditorDismissing = false
            }
        }

        // 同窗 CodeViewerModal 逐帧直传景深进度（与编辑器完全同源）
        val viewerTransitionProgress = remember { mutableFloatStateOf(0f) }
        var isViewerDismissing by remember { mutableStateOf(false) }
        val isViewerModalActive = uiState.isViewerOpen && uiState.viewingSnippet != null
        LaunchedEffect(isViewerModalActive) {
            if (!isViewerModalActive) {
                viewerTransitionProgress.floatValue = 0f
                isViewerDismissing = false
            } else {
                isViewerDismissing = false
            }
        }
        // 控制底部手势羽化条与悬浮「+」按钮显隐：浮层一旦开始退场即提前同步恢复，避免退场结束后滞后弹出
        val isImmersiveOverlayActive = (uiState.isEditorOpen && !isEditorDismissing) || (isViewerModalActive && !isViewerDismissing)

        val cardHandoffProvider = remember(uiState.isEditorOpen, uiState.editingSnippet?.id, uiState.isViewerOpen, uiState.viewingSnippet?.id) {
            {
                when {
                    uiState.isEditorOpen && (uiState.editingSnippet?.id ?: 0L) > 0L ->
                        uiState.editingSnippet?.id to editorTransitionProgress.floatValue
                    uiState.isViewerOpen && (uiState.viewingSnippet?.id ?: 0L) > 0L ->
                        uiState.viewingSnippet?.id to viewerTransitionProgress.floatValue
                    else -> null to 0f
                }
            }
        }

        // Main Tab Content - 具 HyperOS 自然物理弹性阻尼的方向性感应横向过场动画 + 全局实时毛玻璃 GPU 采样源
        CompositionLocalProvider(LocalCardTransitionHandoff provides cardHandoffProvider) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hyperOsBackdropSource(appBackdropState)
                .graphicsLayer {
                    val overlayProgress = maxOf(
                        editorTransitionProgress.floatValue,
                        viewerTransitionProgress.floatValue
                    ).coerceIn(0f, 1f)
                    val backP = tabBackProgress.value
                    val drawerP = drawerTransitionProgress.floatValue.coerceIn(0f, 1f)
                    val s = (1f - 0.035f * overlayProgress) * (1f - 0.045f * backP) * (1f - 0.025f * drawerP)
                    scaleX = s
                    scaleY = s
                    translationX = backP * tabBackSwipeEdge.floatValue * size.width * 0.06f + drawerP * 14.dp.toPx()
                    if (backP > 0.001f) {
                        shape = tabBackShape
                        clip = true
                    } else {
                        clip = false
                    }
                    alpha = 1f - 0.16f * overlayProgress
                }
        ) {
            AnimatedContent(
                targetState = uiState.activeTab,
                transitionSpec = {
                    // 🌟 HyperOS 原装级空间连续性与即时打断动效 (Spatial Continuity & Interruptibility)：
                    // 1. 根据跨越的槽位步长动态拓展位移行程（相邻 Tab 6%，跨槽位自适应扩展至 10%~13%）；
                    // 2. 严格使用临界阻尼弹簧 (dampingRatio = 1.0f) 驱动位移，彻底杜绝多余晃荡与眩晕感；
                    // 3. 交叉淡入淡出同样使用物理弹簧，彻底根除固定时间 tween，支持在切页动画过程中随时被新点击无级打断接续。
                    val tabDistance = kotlin.math.abs(targetState - initialState).coerceIn(1, 3)
                    val offsetRatio = when (tabDistance) {
                        1 -> 0.06f
                        2 -> 0.095f
                        else -> 0.13f
                    }
                    val springOffsetSpec = spring<androidx.compose.ui.unit.IntOffset>(
                        dampingRatio = 1.0f,
                        stiffness = 480f
                    )
                    val springFadeSpec = spring<Float>(
                        dampingRatio = 1.0f,
                        stiffness = 600f
                    )

                    if (targetState > initialState) {
                        (slideInHorizontally(animationSpec = springOffsetSpec) { width -> (width * offsetRatio).toInt() } +
                            fadeIn(animationSpec = springFadeSpec))
                            .togetherWith(
                                slideOutHorizontally(animationSpec = springOffsetSpec) { width -> -(width * offsetRatio).toInt() } +
                                    fadeOut(animationSpec = springFadeSpec)
                            )
                    } else {
                        (slideInHorizontally(animationSpec = springOffsetSpec) { width -> -(width * offsetRatio).toInt() } +
                            fadeIn(animationSpec = springFadeSpec))
                            .togetherWith(
                                slideOutHorizontally(animationSpec = springOffsetSpec) { width -> (width * offsetRatio).toInt() } +
                                    fadeOut(animationSpec = springFadeSpec)
                            )
                    }
                },
                label = "hyperos_tab_transition"
            ) { tab ->
                // =======================================================================
                // 核心 Tab 路由与页面装配中枢
                // 根据当前 activeTab (0:看板, 1:文件树, 2:Git同步, 3:个性化设置) 动态挂载对应界面
                // 关键实践：向各子 Tab 注入顶层提升的 ListState，实现切页后滚动偏移行程的无损记忆
                // =======================================================================
                when (tab) {
                    // Tab 0：仪表盘与资产总览 (DashboardTab)
                    0 -> DashboardTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        listState = dashboardListState,
                        onToggleThemeMode = {
                            haptics.confirm()
                            viewModel.toggleAppThemeMode(isDarkTheme)
                        },
                        onSelectTemplate = { template ->
                            haptics.tick()
                            viewModel.createSnippetFromTemplate(template)
                        },
                        onAddNewTemplate = {
                            haptics.quickRise()
                            viewModel.openTemplateManager()
                        },
                        onManageTemplates = {
                            haptics.tick()
                            viewModel.openTemplateManager()
                        },
                        onLongClickTemplate = { template ->
                            haptics.subtle()
                            viewModel.openTemplateManager(template)
                        },
                        onSyncAll = {
                            haptics.confirm()
                            viewModel.syncAll()
                        },
                        onClipboardQuickCreate = {
                            haptics.quickRise()
                            viewModel.openQuickCreateFromClipboard(context)
                        }
                    )
                    // 主屏：HyperOS 4 笔记化代码与文档列表 (默认落点)
                    1 -> FilesTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        listState = filesListState,
                        masonryState = filesMasonryState,
                        onToggleThemeMode = {
                            haptics.confirm()
                            viewModel.toggleAppThemeMode(isDarkTheme)
                        },
                        onToggleViewMode = {
                            haptics.tick()
                            viewModel.toggleFilesViewMode()
                        },
                        onSetNoteListMode = { isCompact, isMasonry ->
                            haptics.tick()
                            viewModel.setNoteListMode(isCompact, isMasonry)
                        },
                        onToggleModernFolderStyle = {
                            haptics.tick()
                            viewModel.toggleModernFolderStyle()
                        },
                        onToggleFolderLayoutMode = {
                            haptics.tick()
                            val nextMode = if (uiState.folderLayoutMode == com.aistudio.snippetstudio.data.model.FolderLayoutMode.CLASSIC_TREE) {
                                com.aistudio.snippetstudio.data.model.FolderLayoutMode.MODERN
                            } else {
                                com.aistudio.snippetstudio.data.model.FolderLayoutMode.CLASSIC_TREE
                            }
                            viewModel.setFolderLayoutMode(nextMode)
                        },
                        onSetFolderLayoutMode = { mode ->
                            haptics.tick()
                            viewModel.setFolderLayoutMode(mode)
                        },
                        onSetModernFolderStyle = { style ->
                            haptics.tick()
                            viewModel.setModernFolderStyle(style)
                        },
                        onExpandAllFolders = { folders ->
                            haptics.tick()
                            viewModel.expandAllFolders(folders)
                        },
                        onCollapseAllFolders = {
                            haptics.tick()
                            viewModel.collapseAllFolders()
                        },
                        onToggleFolderExpansion = { folder ->
                            viewModel.toggleFolderExpansion(folder)
                        },
                        onNavigateIntoGalleryFolder = { folder ->
                            haptics.quickRise()
                            viewModel.navigateIntoGalleryFolder(folder)
                        },
                        onNavigateUpGalleryFolder = {
                            haptics.tick()
                            viewModel.navigateUpGalleryFolder()
                        },
                        onSearchChange = { query ->
                            viewModel.setSearchQuery(query)
                        },
                        onFilterSelect = { tag ->
                            haptics.tick()
                            viewModel.setFilterTag(tag)
                        },
                        onSortSelect = { sort ->
                            haptics.tick()
                            viewModel.setSortOption(sort)
                        },
                        onSnippetClick = { snippet ->
                            viewModel.openViewer(snippet)
                        },
                        onToggleStar = { id ->
                            viewModel.toggleStar(id)
                        },
                        onDeleteSnippet = { snippet ->
                            haptics.heavy()
                            viewModel.deleteSnippet(snippet)
                        },
                        onCopySnippet = {
                            haptics.success()
                            viewModel.showToast("已成功复制到剪贴板")
                        },
                        onNewSnippetClick = {
                            haptics.confirm()
                            viewModel.openNewEditor()
                        },
                        onNavigateToGit = {
                            haptics.tick()
                            viewModel.setActiveTab(2)
                        },
                        onNavigateToSettings = {
                            haptics.tick()
                            viewModel.setActiveTab(3)
                        },
                        onOpenFolderDrawer = {
                            isFolderDrawerOpen = true
                        },
                        onChromeCollapsedChange = { collapsed ->
                            isFabHiddenByScroll = collapsed
                        },
                        onTopRightMenuOpenChange = { open ->
                            isTopRightMenuOpen = open
                        },
                        onOpenQuickCreateMenu = {
                            haptics.quickRise()
                            isQuickMenuOpen = true
                        },
                        onLoadSampleSnippets = {
                            haptics.confirm()
                            viewModel.loadSampleSnippets()
                        },
                        onExportSnippetToLocalFolder = { snippet ->
                            haptics.confirm()
                            viewModel.exportSnippetToLocalFolder(snippet)
                        },
                        onRenameSnippet = { snippet ->
                            viewModel.openRenameDialog(snippet)
                        },
                        onSelectFolder = { folder ->
                            haptics.tick()
                            viewModel.selectFolder(folder)
                        },
                        onCreateFolder = {
                            haptics.tick()
                            viewModel.openCreateFolderDialog()
                        },
                        onRenameFolder = { folder ->
                            haptics.tick()
                            viewModel.openRenameFolderDialog(folder)
                        },
                        onDeleteFolder = { folder ->
                            haptics.heavy()
                            viewModel.openDeleteFolderDialog(folder)
                        },
                        onMoveSnippetToFolder = { snippet ->
                            haptics.tick()
                            viewModel.openMoveFolderDialog(snippet)
                        }
                    )
                    2 -> GitSyncTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        listState = gitSyncListState,
                        onNavigateBack = {
                            haptics.tick()
                            viewModel.setActiveTab(1)
                        },
                        onTestAuth = { token ->
                            haptics.confirm()
                            viewModel.testGitAuth(token)
                        },
                        onUpdateConfig = { config ->
                            haptics.confirm()
                            viewModel.updateGitConfig(config)
                        },
                        onSyncAll = {
                            haptics.confirm()
                            viewModel.syncAll()
                        },
                        onCheckRemoteUpdates = {
                            haptics.tick()
                            viewModel.checkRemoteUpdates(silent = false)
                        },
                        onPullRemoteUpdates = {
                            haptics.confirm()
                            viewModel.pullRemoteUpdates()
                        },
                        onDisconnect = {
                            haptics.heavy()
                            viewModel.disconnectGit()
                        },
                        onVerifyRepo = { repo, branch, onSuccess, onError ->
                            viewModel.verifyRepository(repo, branch, onSuccess, onError)
                        },
                        onCreateRepo = { repo, branch, onDone ->
                            viewModel.createAndBindRepository(repo, branch, onDone)
                        },
                        onClearSyncHistory = {
                            viewModel.clearSyncHistory()
                        },
                        onLocalFolderSelected = { uri, name ->
                            haptics.confirm()
                            viewModel.onLocalFolderSelected(uri, name)
                        },
                        onToggleLocalFolderEnabled = {
                            haptics.confirm()
                            viewModel.toggleLocalFolderEnabled()
                        },
                        onScanLocalFolder = {
                            haptics.tick()
                            viewModel.scanLocalFolderRepo()
                        },
                        onUnlinkLocalFolder = {
                            haptics.heavy()
                            viewModel.unlinkLocalFolderRepo()
                        },
                        onExportAllToLocalFolder = {
                            haptics.confirm()
                            viewModel.exportAllToLocalFolder()
                        },
                        onToast = { msg ->
                            viewModel.showToast(msg)
                        },
                        onSnippetClick = { snippet ->
                            viewModel.openViewer(snippet)
                        }
                    )
                    3 -> SettingsTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        listState = settingsListState,
                        onNavigateBack = {
                            haptics.tick()
                            viewModel.setActiveTab(1)
                        },
                        onToggleThemeMode = {
                            haptics.confirm()
                            viewModel.toggleAppThemeMode(isDarkTheme)
                        },
                        onSetAppThemeMode = { mode ->
                            haptics.confirm()
                            viewModel.setAppThemeMode(mode)
                        },
                        onSetAtmosphereTheme = { theme ->
                            haptics.confirm()
                            viewModel.setAtmosphereTheme(theme)
                        },
                        onUpdateTheme = { theme ->
                            haptics.tick()
                            viewModel.updateTheme(theme)
                        },
                        onUpdateCodeFont = { font ->
                            haptics.tick()
                            viewModel.updateCodeFont(font)
                        },
                        onUpdateWhitespaceMode = { mode ->
                            haptics.tick()
                            viewModel.updateWhitespaceMode(mode)
                        },
                        onSetHtmlDefaultOpenPreview = { openPreview ->
                            haptics.tick()
                            viewModel.setHtmlDefaultOpenPreview(openPreview)
                        },
                        isGlassBlurEnabled = isGlassBlurEnabled,
                        onSetGlassBlurEnabled = { enabled ->
                            viewModel.setGlassBlurEnabled(enabled)
                        },
                        onSetFolderLayoutMode = { mode ->
                            haptics.confirm()
                            viewModel.setFolderLayoutMode(mode)
                        },
                        onSetDynamicColor = { enabled ->
                            haptics.confirm()
                            viewModel.setDynamicColor(enabled)
                        },
                        onSetAppColorTheme = { theme ->
                            haptics.confirm()
                            viewModel.setAppColorTheme(theme)
                        },
                        onApplyThemeBundle = { bundle ->
                            haptics.confirm()
                            viewModel.applyThemeBundle(bundle)
                        },
                        onToggleHapticFeedback = {
                            viewModel.toggleHapticFeedback()
                        },
                        onNavigateToSync = {
                            haptics.tick()
                            viewModel.setActiveTab(2)
                        },
                        onLoadSampleSnippets = {
                            haptics.confirm()
                            viewModel.loadSampleSnippets()
                        },
                        onClearAllData = {
                            haptics.heavy()
                            viewModel.clearAllData()
                        },
                        onToast = { msg ->
                            viewModel.showToast(msg)
                        },
                        onUpdateAiConfig = { config ->
                            viewModel.updateAiConfig(config)
                        },
                        onTestAiConnection = { callback ->
                            viewModel.testAiConnection(callback)
                        }
                    )
                }
            }
        }

        }

        // =======================================================================
        // 顶部状态栏自适应空气感流光微晕体系 (Dynamic Scrim Mesh)
        // 1. 静态未滚动状态下 alpha = 0f，顶部完全通透，展现全等深四曲面屏纯净视觉；
        // 2. 随列表上滑向上滚动，动态以背景协同基色产生渐变暗晕，平滑保护时间与电量等系统级状态图标；
        // 3. 采用 graphicsLayer 单独驱动 alpha，避免在 120Hz 刷新率下触发任何重排重绘。
        // =======================================================================
        val scrimBaseColor = if (isDarkTheme) {
            Color(0xFF000000) // Xiaomi 17 OLED 极致纯黑关断像素，零漏光功耗
        } else {
            MaterialTheme.colorScheme.background // 深度协同白昼流光背景自然调性，杜绝脏灰白斑
        }
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

        val topScrimBrush = remember(scrimBaseColor) {
            Brush.verticalGradient(
                colors = listOf(
                    scrimBaseColor.copy(alpha = 0.88f),
                    scrimBaseColor.copy(alpha = 0.50f),
                    Color.Transparent
                )
            )
        }

        val bottomScrimBrush = remember(scrimBaseColor) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    scrimBaseColor.copy(alpha = 0.72f),
                    scrimBaseColor.copy(alpha = 0.94f)
                )
            )
        }

        TopAdaptiveScrim(
            animatedAlphaState = animatedScrimAlphaState,
            statusBarTop = statusBarTop,
            topScrimBrush = topScrimBrush,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // 底部全面屏手势横条静态梯度羽化层（零动画、零重组、零拦截触摸）
        if (uiState.activeTab == 1 && !isImmersiveOverlayActive) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(navBarBottom + 24.dp)
                    .background(bottomScrimBrush)
            )
        }

        // =======================================================================
        // 右下角 HyperOS 4 笔记式单手热区悬浮「+」新建按钮
        // - 彻底移除传统 5 槽位重型底栏，把整屏垂直视口释放给内容流；
        // - 单击：0 延迟直达空白编辑器；
        // - 长按：弹出「快速创作悬浮浮岛」，直达快捷模板、剪贴板归档与新建文件夹；
        // - 避让 Xiaomi 17 物理大 R 角与全面屏手势横条（右边距 20dp，底边距 navBarBottom + 22dp）。
        // =======================================================================
        // 动态推算用户最近新建/编辑的常用代码语言（非 Markdown），默认回退 HTML
        val recentCodeLanguage = remember(uiState.snippets) {
            uiState.snippets
                .firstOrNull { !it.category.equals("Markdown", ignoreCase = true) }
                ?.let { CodeLanguage.fromDisplayName(it.category) }
                ?.takeIf { it != CodeLanguage.MARKDOWN }
                ?: CodeLanguage.HTML
        }

        // HyperOS 4 扇形弧光创作按钮（单击展开 90° 四槽位扇形 + 按住一指划选直达）
        RadialCreateFab(
            visible = uiState.activeTab == 1 && !isImmersiveOverlayActive && !isFabHiddenByScroll && !isFolderDrawerOpen && !isTopRightMenuOpen,
            isDark = isDarkTheme,
            recentCodeLanguage = recentCodeLanguage,
            navBarBottom = navBarBottom,
            onCreateMarkdown = {
                viewModel.openNewEditor(CodeLanguage.MARKDOWN)
            },
            onCreateCode = { lang ->
                viewModel.openNewEditor(lang)
            },
            onClipboardQuickCreate = {
                viewModel.openQuickCreateFromClipboard(context)
            },
            onCreateFolder = {
                viewModel.openCreateFolderDialog()
            }
        )

        // 长按右下角「+」呼出的快速创作悬浮微晶浮岛
        if (isQuickMenuOpen) {
            QuickCreateMenuIsland(
                templates = uiState.templates,
                totalCount = uiState.totalCount,
                starredCount = uiState.starredCount,
                isDark = isDarkTheme,
                onDismiss = { isQuickMenuOpen = false },
                onBlankCreate = {
                    isQuickMenuOpen = false
                    viewModel.openNewEditor()
                },
                onClipboardQuickCreate = {
                    isQuickMenuOpen = false
                    viewModel.openQuickCreateFromClipboard(context)
                },
                onCreateFolder = {
                    isQuickMenuOpen = false
                    viewModel.openCreateFolderDialog()
                },
                onSelectTemplate = { template ->
                    isQuickMenuOpen = false
                    viewModel.createSnippetFromTemplate(template)
                },
                onManageTemplates = {
                    isQuickMenuOpen = false
                    viewModel.openTemplateManager()
                }
            )
        }


        // 左侧悬浮目录侧边栏（点击主屏「全部笔记」标题唤起）
        if (isFolderDrawerOpen) {
            FolderNavigationDrawer(
                uiState = uiState,
                isDark = isDarkTheme,
                externalDrawerProgress = drawerTransitionProgress,
                onDismiss = { isFolderDrawerOpen = false },
                onSelectAll = {
                    isFolderDrawerOpen = false
                    viewModel.setFolderLayoutMode(com.aistudio.snippetstudio.data.model.FolderLayoutMode.MODERN)
                    viewModel.selectFolder(null)
                    viewModel.setFilterTag("all")
                },
                onSelectFavorites = {
                    isFolderDrawerOpen = false
                    viewModel.setFolderLayoutMode(com.aistudio.snippetstudio.data.model.FolderLayoutMode.MODERN)
                    viewModel.selectFolder(null)
                    viewModel.setFilterTag("favorite")
                },
                onSelectUnfiled = {
                    isFolderDrawerOpen = false
                    viewModel.setFolderLayoutMode(com.aistudio.snippetstudio.data.model.FolderLayoutMode.MODERN)
                    viewModel.setFilterTag("all")
                    viewModel.selectFolder("")
                },
                onSelectFolder = { folder ->
                    isFolderDrawerOpen = false
                    viewModel.setFolderLayoutMode(com.aistudio.snippetstudio.data.model.FolderLayoutMode.MODERN)
                    viewModel.setFilterTag("all")
                    viewModel.selectFolder(folder)
                },
                onSwitchToTree = {
                    isFolderDrawerOpen = false
                    viewModel.setFolderLayoutMode(com.aistudio.snippetstudio.data.model.FolderLayoutMode.CLASSIC_TREE)
                },
                onCreateFolder = {
                    isFolderDrawerOpen = false
                    viewModel.openCreateFolderDialog()
                },
                onRenameFolder = { folder ->
                    isFolderDrawerOpen = false
                    viewModel.openRenameFolderDialog(folder)
                },
                onDeleteFolder = { folder ->
                    isFolderDrawerOpen = false
                    viewModel.openDeleteFolderDialog(folder)
                }
            )
        }

        // =======================================================================
        // 卡片快捷操作真毛玻璃浮岛宿主层 (SnippetActionSheetHostOverlay)
        // 与 appBackdropState 同级挂载，实现 Android 12+ 实时 GPU 透底模糊
        // =======================================================================
        SnippetActionSheetHostOverlay(
            host = snippetActionSheetHost,
            modifier = Modifier.fillMaxSize()
        )

        // =======================================================================
        // 全局浮动胶囊通知通知器 (Global App Toast)
        // 位于顶部正中央安全视口内弹出，具备 Spring 阻尼回弹与自动计时消隐
        // =======================================================================
        AppToast(
            message = uiState.toastMessage,
            onDismiss = { viewModel.clearToast() },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Code Editor Bottom Sheet
        // =======================================================================
        // 核心弹窗与抽屉路由层 (Global Modals & Dialogs Overlay)
        // 集中在根视窗挂载，统一管理 Window 遮罩层级、键盘弹出避让与硬件返回键拦截
        // =======================================================================

        // 1. 代码编辑器半屏/全屏抽屉 (CodeEditorSheet)
        // 负责代码的新建与深度编辑，支持语法高亮实时渲染与本地文件树关联
        if (uiState.isEditorOpen) {
            CodeEditorSheet(
                snippet = uiState.editingSnippet,
                themeType = uiState.currentTheme,
                codeFont = uiState.codeFont,
                isAppDarkTheme = isDarkTheme,
                localFolderName = if (uiState.isLocalFolderEnabled) uiState.localFolderName else null,
                isWordWrap = uiState.isWordWrap,
                onToggleWordWrap = { viewModel.toggleWordWrap() },
                whitespaceMode = uiState.whitespaceMode,
                onCycleWhitespaceMode = { viewModel.cycleWhitespaceMode() },
                htmlDefaultOpenPreview = uiState.htmlDefaultOpenPreview,
                externalTransitionProgress = editorTransitionProgress,
                anchor = transitionAnchor,
                onDismissStart = { isEditorDismissing = true },
                onDismiss = { viewModel.closeEditor() },
                onOpenSnapshotHistory = { snippet ->
                    viewModel.openSnapshotHistory(snippet)
                },
                onSyncGit = { snippet ->
                    viewModel.syncSingleSnippet(snippet)
                },
                onExportLocalFolder = { snippet ->
                    viewModel.exportSnippetToLocalFolder(snippet)
                },
                onOpenConflict = { snippet ->
                    viewModel.openConflictDialog(snippet)
                },
                onToast = { msg ->
                    viewModel.showToast(msg)
                },
                onUpdateCodeTheme = { theme ->
                    viewModel.updateTheme(theme)
                },
                onSave = { id, title, category, content, isStarred, tags ->
                    viewModel.saveSnippet(
                        id = id,
                        title = title,
                        category = category,
                        content = content,
                        isStarred = isStarred,
                        tags = tags
                    )
                }
            )
        }

        // 2. 代码全屏/卡片检视模态底纸 (CodeViewerModal)
        // 提供只读浏览、富文本/Markdown 交互渲染、Git 状态对比与时光机快照入口
        if (uiState.isViewerOpen && uiState.viewingSnippet != null) {
            CodeViewerModal(
                snippet = uiState.viewingSnippet,
                themeType = uiState.currentTheme,
                codeFont = uiState.codeFont,
                isWordWrap = uiState.isWordWrap,
                onToggleWordWrap = { viewModel.toggleWordWrap() },
                whitespaceMode = uiState.whitespaceMode,
                htmlDefaultOpenPreview = uiState.htmlDefaultOpenPreview,
                anchor = transitionAnchor,
                externalTransitionProgress = viewerTransitionProgress,
                onDismissStart = { isViewerDismissing = true },
                onDismiss = { viewModel.closeViewer() },
                onEdit = { snippet ->
                    viewModel.openEditEditor(snippet)
                },
                onOpenSnapshotHistory = { snippet ->
                    viewModel.openSnapshotHistory(snippet)
                },
                onOpenConflict = { snippet ->
                    viewModel.openConflictDialog(snippet)
                },
                onSave = { id, title, category, content, isStarred, tags ->
                    viewModel.saveSnippet(
                        id = id,
                        title = title,
                        category = category,
                        content = content,
                        isStarred = isStarred,
                        tags = tags
                    )
                },
                onToggleStar = { id ->
                    viewModel.toggleStar(id)
                },
                onSyncGit = { snippet ->
                    viewModel.syncSingleSnippet(snippet)
                },
                onExportLocalFolder = { snippet ->
                    viewModel.exportSnippetToLocalFolder(snippet)
                },
                onRename = { snippet ->
                    viewModel.openRenameDialog(snippet)
                },
                onToast = { msg ->
                    viewModel.showToast(msg)
                }
            )
        }

        // 3. 极速重命名弹窗 (RenameSnippetDialog)
        // 允许用户直接在列表或卡片上快速更名，避免进入重型编辑器的上下文开销
        if (uiState.snippetToRename != null) {
            RenameSnippetDialog(
                snippet = uiState.snippetToRename!!,
                isLocalFolderActive = uiState.isLocalFolderEnabled,
                onDismiss = { viewModel.closeRenameDialog() },
                onConfirmRename = { newTitle ->
                    viewModel.renameSnippet(uiState.snippetToRename!!.id, newTitle)
                }
            )
        }

        // 4. 快捷代码模板自定义管理模块弹窗 (TemplateManageDialog)
        // 支持自定义、编辑、删除预设模板，或一键从模板派生新代码资产
        if (uiState.isTemplateManagerOpen) {
            TemplateManageDialog(
                templates = uiState.templates,
                editingTemplate = uiState.editingTemplate,
                onDismiss = { viewModel.closeTemplateManager() },
                onSaveTemplate = { id, title, desc, lang, content, icon, color ->
                    viewModel.saveTemplate(
                        id = id,
                        title = title,
                        description = desc,
                        languageName = lang,
                        templateContent = content,
                        iconKey = icon,
                        colorHex = color
                    )
                },
                onDeleteTemplate = { template ->
                    viewModel.deleteTemplate(template)
                },
                onResetDefault = {
                    viewModel.resetDefaultTemplates()
                },
                onUseTemplate = { template ->
                    viewModel.createSnippetFromTemplate(template)
                }
            )
        }

        // 5. 极速代码归档微晶底抽屉 (QuickCreateSheet)
        // 接收系统剪贴板监听或外部第三方 App 文本分享并极速入库
        if (uiState.isQuickCreateOpen && uiState.quickCreateDraft != null) {
            QuickCreateSheet(
                draft = uiState.quickCreateDraft!!,
                onDismiss = { viewModel.closeQuickCreate() },
                onSave = { title, category, content, isStarred, tags, returnToCaller ->
                    viewModel.quickSaveDraft(
                        title = title,
                        category = category,
                        content = content,
                        isStarred = isStarred,
                        tags = tags
                    )
                    if (returnToCaller && context is android.app.Activity) {
                        context.finish()
                    }
                },
                onOpenInFullEditor = { draft ->
                    viewModel.closeQuickCreate()
                    val lang = com.aistudio.snippetstudio.data.model.CodeLanguage.fromDisplayName(draft.category)
                    viewModel.openNewEditor(
                        templateLang = lang,
                        initialTitle = draft.title,
                        initialContent = draft.content
                    )
                },
                isDarkTheme = isDarkTheme
            )
        }

        // 6. 文件夹移动弹窗 (MoveToFolderDialog)
        if (uiState.snippetToMove != null) {
            MoveToFolderDialog(
                snippet = uiState.snippetToMove!!,
                existingFolders = uiState.allFolders,
                onDismiss = { viewModel.closeMoveFolderDialog() },
                onMoveToFolder = { targetFolder ->
                    viewModel.moveSnippetToFolder(uiState.snippetToMove!!, targetFolder)
                }
            )
        }

        // 7. 新建 / 重命名文件夹弹窗 (FolderEditDialog)
        if (uiState.folderToRename != null) {
            val initialName = uiState.folderToRename!!
            val isRename = initialName.isNotEmpty()
            FolderEditDialog(
                initialName = initialName,
                isRename = isRename,
                onDismiss = { viewModel.closeRenameFolderDialog() },
                onConfirm = { folderName ->
                    if (isRename) {
                        viewModel.renameFolder(initialName, folderName)
                    } else {
                        viewModel.createFolder(folderName)
                    }
                }
            )
        }

        // 8. 解散 / 删除文件夹确认弹窗 (DeleteFolderConfirmDialog)
        if (uiState.folderToDelete != null) {
            DeleteFolderConfirmDialog(
                folderName = uiState.folderToDelete!!,
                onDismiss = { viewModel.closeDeleteFolderDialog() },
                onConfirm = { deleteFiles ->
                    viewModel.deleteFolder(uiState.folderToDelete!!, deleteFiles)
                }
            )
        }

        // 9. 冲突裁决微晶弹窗 (ConflictResolutionDialog)
        // Git 同步时三方内容冲突的阻断与裁决入口
        if (uiState.conflictSnippet != null) {
            val targetConflict = uiState.conflictSnippet!!
            ConflictResolutionDialog(
                snippet = targetConflict,
                onDismiss = { viewModel.closeConflictDialog() },
                onKeepLocal = {
                    viewModel.resolveConflictKeepLocal(targetConflict.id)
                },
                onUseRemote = {
                    viewModel.resolveConflictUseRemote(targetConflict.id)
                },
                onKeepBoth = {
                    viewModel.resolveConflictKeepBoth(targetConflict.id)
                }
            )
        }

        // 10. 本地快照历史时光机弹窗 (SnapshotHistoryDialog)
        // 检视本地修改快照对比并一键回滚代码
        if (uiState.snapshotHistorySnippet != null) {
            val targetSnippet = uiState.snapshotHistorySnippet!!
            SnapshotHistoryDialog(
                snippet = targetSnippet,
                snapshots = uiState.currentSnapshots,
                onDismiss = { viewModel.closeSnapshotHistory() },
                onRestoreSnapshot = { snapshot ->
                    viewModel.restoreSnapshot(targetSnippet.id, snapshot)
                }
            )
        }
    }
    }
}

/**
 * 顶部状态栏自适应流光微晕 Scrim（私有隔离重组作用域）
 *
 * 🚀 流畅度优化要点：
 * 1. 将 `animatedAlphaState` 的读取收拢在本组件自身的重组作用域内；
 *    滚动 0~100px 过程中 alpha 每帧变化时，**仅本组件重组**，
 *    不会逐帧触发 [MainAppScreen] 根脚手架（含全部 Tab 槽位与弹窗路由）的整层重组；
 * 2. alpha 的实际应用仍通过 `graphicsLayer` 在 GPU 变换阶段完成，
 *    未发生任何 Measure/Layout 阶段重排，保障 120Hz 满帧渲染。
 */
@Composable
private fun TopAdaptiveScrim(
    animatedAlphaState: State<Float>,
    statusBarTop: androidx.compose.ui.unit.Dp,
    topScrimBrush: Brush,
    modifier: Modifier = Modifier
) {
    // 状态读取落在子作用域：值每帧变化只令本函数重组，父级零重组
    val scrimAlpha = animatedAlphaState.value
    if (scrimAlpha > 0.005f) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(statusBarTop + 14.dp)
                .graphicsLayer {
                    alpha = scrimAlpha
                }
                .background(topScrimBrush)
        )
    }
}

/**
 * 长按悬浮「+」按钮呼出的 HyperOS 4 快速创作悬浮微晶浮岛 (QuickCreateMenuIsland)
 *
 * 严格遵循 Xiaomi 17 屏幕大 R 角安全法则：
 * - 四周闭合连续大圆角 (`RoundedCornerShape(28.dp)`)，左右外边距 `16dp`，底部悬浮避让手势条；
 * - 集中承载原仪表盘的「快捷模板创建」「模板管理」「剪贴板极速归档」「新建文件夹」与极简资产计数，
 *   实现零功能损耗的轻量化按需唤出。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickCreateMenuIsland(
    templates: List<SnippetTemplateEntity>,
    totalCount: Int,
    starredCount: Int,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onBlankCreate: () -> Unit,
    onClipboardQuickCreate: () -> Unit,
    onCreateFolder: () -> Unit,
    onSelectTemplate: (SnippetTemplateEntity) -> Unit,
    onManageTemplates: () -> Unit
) {
    val haptics = rememberAppHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val islandSurface = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    // 与视图选项浮岛、目录选择浮岛统一采用暖沙灰/中性炭黑子容器底色
    val itemBg = if (isDark) Color(0xFF222225) else Color(0xFFF3F2EE)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        dragHandle = null,
        scrimColor = if (isDark) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.28f)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = islandSurface,
            shadowElevation = if (isDark) 0.dp else 10.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = navBarBottom + 14.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .then(
                    if (isDark) Modifier.border(0.6.dp, HyperNoteBorderDark, RoundedCornerShape(28.dp))
                    else Modifier
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                // 顶栏标题 + 极简资产统计摘要
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "快速创建",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "共 $totalCount 篇 · ",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Icon(
                            imageVector = AppIcons.Action.Star.filled,
                            contentDescription = "已收藏",
                            tint = BrandAmber,
                            modifier = Modifier.size(11.5.dp)
                        )
                        Spacer(modifier = Modifier.width(2.dp))
                        Text(
                            text = "$starredCount",
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 核心快捷入口（新建 / 剪贴板归档 / 新建文件夹）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QuickActionTile(
                        icon = AppIcons.Action.Edit.outlined,
                        label = "空白新建",
                        accent = MaterialTheme.colorScheme.primary,
                        bgColor = itemBg,
                        onClick = onBlankCreate,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = AppIcons.Action.Paste.outlined,
                        label = "剪贴板归档",
                        accent = BrandEmerald,
                        bgColor = itemBg,
                        onClick = onClipboardQuickCreate,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionTile(
                        icon = AppIcons.Action.CreateFolder.outlined,
                        label = "新建文件夹",
                        accent = MaterialTheme.colorScheme.primary,
                        bgColor = itemBg,
                        onClick = onCreateFolder,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 快捷模板横滑区
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "从模板创建 (${templates.size})",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "管理模板 ›",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .bouncyClickable(
                                scaleDown = 0.94f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = onManageTemplates
                            )
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                            .testTag("btn_manage_templates")
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    templates.forEach { template ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = itemBg,
                            modifier = Modifier
                                .widthIn(min = 108.dp, max = 152.dp)
                                .heightIn(min = 56.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .bouncyClickable(
                                    scaleDown = 0.95f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = { onSelectTemplate(template) }
                                )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = template.title,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = template.languageName,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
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

@Composable
private fun QuickActionTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color,
    bgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        modifier = modifier
            .heightIn(min = 68.dp)
            .clip(RoundedCornerShape(16.dp))
            .bouncyClickable(
                scaleDown = 0.95f,
                hapticStyle = HapticStyle.CONFIRM,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accent,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
