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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AppToast
import com.example.ui.components.CodeEditorSheet
import com.example.ui.components.CodeViewerModal
import com.example.ui.components.FloatingDockBar
import com.example.ui.components.TemplateManageDialog
import com.example.ui.theme.LightBackgroundGradient
import com.example.ui.util.rememberAppHaptics
import com.example.ui.viewmodel.SnippetViewModel

/**
 * 应用主屏幕架构 (MainAppScreen)
 *
 * 承载四大核心 Tab 页面的切换、全景微孔屏穿透渲染、沉浸式柔光背景光晕、
 * 底部浮动导航 Dock 栏、代码全屏编辑器/查看器以及快捷模板自定义管理模块。
 */
@Composable
fun MainAppScreen(
    viewModel: SnippetViewModel = viewModel(),
    isDarkTheme: Boolean = isSystemInDarkTheme()
) {
    val uiState by viewModel.uiState.collectAsState()
    val haptics = rememberAppHaptics()

    // Xiaomi 17 OLED 极致纯黑深度省电与广色域光场
    val backgroundBrush = if (isDarkTheme) com.example.ui.theme.OledDarkBackgroundGradient else LightBackgroundGradient

    // 真正沉浸式全屏画卷 (True Full-Bleed Edge-to-Edge)
    // 状态栏与手势条全通透，背景与流光氛围直接穿透屏幕边界
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        // 旗舰级环境柔光微光场 (Ambient Atmospheric Glow Orbs) - 深度利用 Xiaomi 17 P3 广色域面板
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cyanGlow = com.example.ui.theme.P3NeonCyan.copy(alpha = if (isDarkTheme) 0.08f else 0.04f)
            val blueGlow = com.example.ui.theme.P3ElectricBlue.copy(alpha = if (isDarkTheme) 0.07f else 0.035f)

            // 顶部右上角柔光（渗透入透明状态栏）
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(cyanGlow, Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 0.08f),
                    radius = size.width * 0.65f
                ),
                radius = size.width * 0.65f,
                center = Offset(size.width * 0.9f, size.height * 0.08f)
            )

            // 底部左下角柔光（渗透入悬浮磨砂 Dock 与导航栏）
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(blueGlow, Color.Transparent),
                    center = Offset(size.width * 0.1f, size.height * 0.92f),
                    radius = size.width * 0.7f
                ),
                radius = size.width * 0.7f,
                center = Offset(size.width * 0.1f, size.height * 0.92f)
            )
        }

        // Main Tab Content - 具物理弹性阻尼的方向性感应横向过场动画
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = uiState.activeTab,
                transitionSpec = {
                    // 遵循 Apple Design 空间一致性 (Spatial Consistency) 与临界阻尼铁律：
                    // 大面积界面容器切换采用绝对无超调晃动的临界阻尼 (dampingRatio = 1.0f)，
                    // 确保 120Hz 满帧滑动到位后瞬间静止，允许 Xiaomi 17 LTPO 屏幕立即降频至 1Hz 节能
                    val springSpec = spring<Float>(
                        dampingRatio = 1.0f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    val springOffsetSpec = spring<androidx.compose.ui.unit.IntOffset>(
                        dampingRatio = 1.0f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                    if (targetState > initialState) {
                        (slideInHorizontally(animationSpec = springOffsetSpec) { width -> (width * 0.22f).toInt() } +
                            fadeIn(animationSpec = tween(220)) +
                            scaleIn(initialScale = 0.98f, animationSpec = springSpec))
                            .togetherWith(
                                slideOutHorizontally(animationSpec = springOffsetSpec) { width -> -(width * 0.22f).toInt() } +
                                    fadeOut(animationSpec = tween(180)) +
                                    scaleOut(targetScale = 0.98f, animationSpec = springSpec)
                            )
                    } else {
                        (slideInHorizontally(animationSpec = springOffsetSpec) { width -> -(width * 0.22f).toInt() } +
                            fadeIn(animationSpec = tween(220)) +
                            scaleIn(initialScale = 0.98f, animationSpec = springSpec))
                            .togetherWith(
                                slideOutHorizontally(animationSpec = springOffsetSpec) { width -> (width * 0.22f).toInt() } +
                                    fadeOut(animationSpec = tween(180)) +
                                    scaleOut(targetScale = 0.98f, animationSpec = springSpec)
                            )
                    }
                },
                label = "tab_transition"
            ) { tab ->
                when (tab) {
                    0 -> DashboardTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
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
                        }
                    )
                    1 -> FilesTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        onToggleThemeMode = {
                            haptics.confirm()
                            viewModel.toggleAppThemeMode(isDarkTheme)
                        },
                        onToggleViewMode = {
                            haptics.tick()
                            viewModel.toggleFilesViewMode()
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
                        }
                    )
                    2 -> GitSyncTab(
                        uiState = uiState,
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
                        }
                    )
                    3 -> SettingsTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        onToggleThemeMode = {
                            haptics.confirm()
                            viewModel.toggleAppThemeMode(isDarkTheme)
                        },
                        onSetAppThemeMode = { mode ->
                            haptics.confirm()
                            viewModel.setAppThemeMode(mode)
                        },
                        onUpdateTheme = { theme ->
                            haptics.tick()
                            viewModel.updateTheme(theme)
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

        // 全面屏顶底对称空气感遮罩体系（精准契合 Xiaomi 17 OLED 黑色阶）
        val scrimBaseColor = if (isDarkTheme) Color(0xFF060910) else Color(0xFFF6F8FA)
        val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        val topScrimBrush = remember(scrimBaseColor) {
            Brush.verticalGradient(
                colors = listOf(
                    scrimBaseColor,
                    scrimBaseColor.copy(alpha = 0.95f),
                    scrimBaseColor.copy(alpha = 0.70f),
                    Color.Transparent
                )
            )
        }

        val bottomScrimBrush = remember(scrimBaseColor) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.Transparent,
                    scrimBaseColor.copy(alpha = 0.65f),
                    scrimBaseColor.copy(alpha = 0.95f),
                    scrimBaseColor
                )
            )
        }

        // 🌟 1. 顶部状态栏沉浸羽化渐变遮罩 (Top Atmospheric Gradient Scrim)
        // 彻底根绝长列表向上滚动时内容穿透至状态栏系统图标（时间、电量、5G信号）下方发生叠印
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(statusBarTop + 24.dp)
                .background(topScrimBrush)
        )

        // 🌟 2. Xiaomi 17 超窄边全面屏底部柔光羽化渐变遮罩 (Bottom Gradient Scrim)
        // 确保长列表向上滚动时平滑淡出，彻底杜绝代码卡片与悬浮 Dock 栏发生文字叠透与视觉撕裂
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(128.dp)
                .background(bottomScrimBrush)
        )

        // Floating Bottom Dock Bar (with 4 tabs + center FAB)
        FloatingDockBar(
            activeTab = uiState.activeTab,
            onTabSelected = { tab ->
                viewModel.setActiveTab(tab)
            },
            onAddClick = {
                viewModel.openNewEditor()
            },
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
                localFolderName = if (uiState.isLocalFolderEnabled) uiState.localFolderName else null,
                onDismiss = { viewModel.closeEditor() },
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
                onDismiss = { viewModel.closeViewer() },
                onEdit = { snippet ->
                    viewModel.openEditEditor(snippet)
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
                onToast = { msg ->
                    viewModel.showToast(msg)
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
    }
}
