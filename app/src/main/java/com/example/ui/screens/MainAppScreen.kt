package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AppToast
import com.example.ui.components.CodeEditorSheet
import com.example.ui.components.CodeViewerModal
import com.example.ui.components.ConflictResolutionDialog
import com.example.ui.components.DeleteFolderConfirmDialog
import com.example.ui.components.FloatingDockBar
import com.example.ui.components.FolderEditDialog
import com.example.ui.components.MoveToFolderDialog
import com.example.ui.components.QuickCreateSheet
import com.example.ui.components.RenameSnippetDialog
import com.example.ui.components.SnapshotHistoryDialog
import com.example.ui.components.TemplateManageDialog
import com.example.ui.theme.LightBackgroundGradient
import com.example.ui.theme.P3ElectricBlue
import com.example.ui.theme.P3NeonCyan
import com.example.ui.util.rememberAppHaptics
import com.example.ui.viewmodel.SnippetViewModel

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
    val haptics = rememberAppHaptics()

    // 🌟 Xiaomi 17 OLED 极致纯黑深度省电与环境流光氛围动态联动
    val currentAtmosphere = uiState.atmosphereTheme
    val backgroundBrush = remember(currentAtmosphere, isDarkTheme) {
        currentAtmosphere.getBackgroundBrush(isDarkTheme)
    }

    // 真正沉浸式全屏画卷 (True Full-Bleed Edge-to-Edge)
    // 状态栏与手势条全通透，背景与流光氛围直接穿透屏幕边界
    Box(
        modifier = Modifier
            .fillMaxSize()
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
        // 既用于保全切 Tab 时的滚动位置，又为顶部状态栏提供精准毫秒级的无误差滚动进度监听
        val dashboardListState = rememberLazyListState()
        val filesListState = rememberLazyListState()
        val gitSyncListState = rememberLazyListState()
        val settingsListState = rememberLazyListState()

        val currentListState = when (uiState.activeTab) {
            0 -> dashboardListState
            1 -> filesListState
            2 -> gitSyncListState
            3 -> settingsListState
            else -> dashboardListState
        }

        // 🌟 顶部状态栏自适应流光微晕驱动器 (静止在顶部时 100% 纯净通透透明，随列表向上滚动平滑浮现)
        val topScrimProgress by remember(currentListState) {
            derivedStateOf {
                if (currentListState.firstVisibleItemIndex > 0) {
                    1f
                } else {
                    // 当首项处于视口顶端时，随手指向上拉动 0~36dp 线性过渡至 1f
                    (currentListState.firstVisibleItemScrollOffset / 100f).coerceIn(0f, 1f)
                }
            }
        }

        // 遵循 Xiaomi 17 屏幕 120Hz LTPO 临界阻尼规范，手势回弹与滑动皆如丝般平滑
        val animatedScrimAlpha by animateFloatAsState(
            targetValue = topScrimProgress,
            animationSpec = spring(
                dampingRatio = 1.0f,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "top_scrim_alpha_spring"
        )

        // 🌟 HyperOS 景深层级联动：全屏编辑器或全屏查看器激活时，底层主屏卡片轻微下沉与微缩景深
        val isImmersiveOverlayActive = uiState.isEditorOpen || (uiState.isViewerOpen && uiState.viewingSnippet != null)
        val mainContentScale by animateFloatAsState(
            targetValue = if (isImmersiveOverlayActive) 0.965f else 1.0f,
            animationSpec = spring(
                dampingRatio = 0.88f,
                stiffness = 420f
            ),
            label = "main_content_scale_depth"
        )
        val mainContentAlpha by animateFloatAsState(
            targetValue = if (isImmersiveOverlayActive) 0.82f else 1.0f,
            animationSpec = spring(
                dampingRatio = 1.0f,
                stiffness = 500f
            ),
            label = "main_content_alpha_depth"
        )

        // Main Tab Content - 具 HyperOS 自然物理弹性阻尼的方向性感应横向过场动画
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = mainContentScale
                    scaleY = mainContentScale
                    alpha = mainContentAlpha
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
                when (tab) {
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
                    1 -> FilesTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        listState = filesListState,
                        onToggleThemeMode = {
                            haptics.confirm()
                            viewModel.toggleAppThemeMode(isDarkTheme)
                        },
                        onToggleViewMode = {
                            haptics.tick()
                            viewModel.toggleFilesViewMode()
                        },
                        onToggleModernFolderStyle = {
                            haptics.tick()
                            viewModel.toggleModernFolderStyle()
                        },
                        onToggleFolderLayoutMode = {
                            haptics.tick()
                            val nextMode = if (uiState.folderLayoutMode == com.example.data.model.FolderLayoutMode.CLASSIC_TREE) {
                                com.example.data.model.FolderLayoutMode.MODERN
                            } else {
                                com.example.data.model.FolderLayoutMode.CLASSIC_TREE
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
                            haptics.tick()
                            viewModel.openViewer(snippet)
                        },
                        onToggleStar = { id ->
                            haptics.confirm()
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
                        }
                    )
                    3 -> SettingsTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        listState = settingsListState,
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
                        onSetFolderLayoutMode = { mode ->
                            haptics.confirm()
                            viewModel.setFolderLayoutMode(mode)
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
                        }
                    )
                }
            }
        }

        // 🌟 方案 C：顶部状态栏智能空气感流光微晕体系
        // 彻底根除违和白斑：静态下 alpha = 0f 彻底不渲染，环境流光 100% 纯粹通顶；
        // 仅在列表向上滚动内容即将越过状态栏时，以背景协同原色平滑淡入，柔和保护系统图标
        val scrimBaseColor = if (isDarkTheme) {
            Color(0xFF000000) // Xiaomi 17 OLED 极致纯黑关断像素
        } else {
            MaterialTheme.colorScheme.background // 深度协同白昼流光背景自然调性，0 脏泥白斑
        }
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        val topScrimBrush = remember(scrimBaseColor) {
            Brush.verticalGradient(
                colors = listOf(
                    scrimBaseColor.copy(alpha = 0.88f),
                    scrimBaseColor.copy(alpha = 0.50f),
                    Color.Transparent
                )
            )
        }

        if (animatedScrimAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .height(statusBarTop + 14.dp)
                    .graphicsLayer {
                        alpha = animatedScrimAlpha
                    }
                    .background(topScrimBrush)
            )
        }

        // 🌟 2. 底部沉浸式通宽操作底栏（自承载实体遮蔽与手势条安全区，彻底消除物理底部生硬白色堆垫）
        FloatingDockBar(
            activeTab = uiState.activeTab,
            onTabSelected = { tab ->
                viewModel.setActiveTab(tab)
            },
            onAddClick = {
                viewModel.openNewEditor()
            },
            onAddLongClick = {
                haptics.quickRise()
                viewModel.openQuickCreateFromClipboard(context)
            },
            isDarkTheme = isDarkTheme,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // Global App Toast
        AppToast(
            message = uiState.toastMessage,
            onDismiss = { viewModel.clearToast() },
            modifier = Modifier.align(Alignment.TopCenter)
        )

        // Code Editor Bottom Sheet
        if (uiState.isEditorOpen) {
            CodeEditorSheet(
                snippet = uiState.editingSnippet,
                themeType = uiState.currentTheme,
                codeFont = uiState.codeFont,
                localFolderName = if (uiState.isLocalFolderEnabled) uiState.localFolderName else null,
                isWordWrap = uiState.isWordWrap,
                onToggleWordWrap = { viewModel.toggleWordWrap() },
                onDismiss = { viewModel.closeEditor() },
                onOpenSnapshotHistory = { snippet ->
                    viewModel.openSnapshotHistory(snippet)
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

        // Code Full Viewer Modal
        if (uiState.isViewerOpen && uiState.viewingSnippet != null) {
            CodeViewerModal(
                snippet = uiState.viewingSnippet,
                themeType = uiState.currentTheme,
                codeFont = uiState.codeFont,
                isWordWrap = uiState.isWordWrap,
                onToggleWordWrap = { viewModel.toggleWordWrap() },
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

        // 极速重命名弹窗（解决修改标题必须进入编辑界面的繁琐问题）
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

        // 快捷代码模板自定义管理模块弹窗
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

        // 极速代码归档微晶底抽屉（剪贴板与外部应用系统分享统一接入）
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
                    val lang = com.example.data.model.CodeLanguage.fromDisplayName(draft.category)
                    viewModel.openNewEditor(
                        templateLang = lang,
                        initialTitle = draft.title,
                        initialContent = draft.content
                    )
                },
                isDarkTheme = isDarkTheme
            )
        }

        // 移动至文件夹微晶弹窗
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

        // 新建 / 重命名文件夹弹窗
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

        // 解散 / 删除文件夹确认弹窗
        if (uiState.folderToDelete != null) {
            DeleteFolderConfirmDialog(
                folderName = uiState.folderToDelete!!,
                onDismiss = { viewModel.closeDeleteFolderDialog() },
                onConfirm = { deleteFiles ->
                    viewModel.deleteFolder(uiState.folderToDelete!!, deleteFiles)
                }
            )
        }

        // 🌟 冲突裁决微晶弹窗（三方指纹比对拦截，本地/远端/双份安全保留）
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

        // 🌟 本地快照历史时光机弹窗（最近 2 次备份切换、Diff 差异对比与一键恢复）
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
