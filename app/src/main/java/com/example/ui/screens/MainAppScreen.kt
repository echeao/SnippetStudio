package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AppToast
import com.example.ui.components.CodeEditorSheet
import com.example.ui.components.CodeViewerModal
import com.example.ui.components.FloatingDockBar
import com.example.ui.theme.DarkBackgroundGradient
import com.example.ui.theme.LightBackgroundGradient
import com.example.ui.viewmodel.SnippetViewModel

@Composable
fun MainAppScreen(
    viewModel: SnippetViewModel = viewModel(),
    isDarkTheme: Boolean = isSystemInDarkTheme()
) {
    val uiState by viewModel.uiState.collectAsState()

    val backgroundBrush = if (isDarkTheme) DarkBackgroundGradient else LightBackgroundGradient

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
            .statusBarsPadding()
    ) {
        // Main Tab Content
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = uiState.activeTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "tab_transition"
            ) { tab ->
                when (tab) {
                    0 -> DashboardTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        onToggleThemeMode = {
                            viewModel.toggleAppThemeMode(isDarkTheme)
                        },
                        onSelectTemplate = { lang ->
                            viewModel.openNewEditor(templateLang = lang)
                        },
                        onSnippetClick = { snippet ->
                            viewModel.openViewer(snippet)
                        },
                        onToggleStar = { id ->
                            viewModel.toggleStar(id)
                        },
                        onDeleteSnippet = { snippet ->
                            viewModel.deleteSnippet(snippet)
                        },
                        onCopySnippet = {
                            viewModel.showToast("已成功复制到剪贴板")
                        },
                        onSyncAll = {
                            viewModel.syncAll()
                        },
                        onViewAllClick = {
                            viewModel.setActiveTab(1)
                        }
                    )
                    1 -> FilesTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        onToggleThemeMode = {
                            viewModel.toggleAppThemeMode(isDarkTheme)
                        },
                        onSearchChange = { query ->
                            viewModel.setSearchQuery(query)
                        },
                        onFilterSelect = { tag ->
                            viewModel.setFilterTag(tag)
                        },
                        onSortSelect = { sort ->
                            viewModel.setSortOption(sort)
                        },
                        onSnippetClick = { snippet ->
                            viewModel.openViewer(snippet)
                        },
                        onToggleStar = { id ->
                            viewModel.toggleStar(id)
                        },
                        onDeleteSnippet = { snippet ->
                            viewModel.deleteSnippet(snippet)
                        },
                        onCopySnippet = {
                            viewModel.showToast("已成功复制到剪贴板")
                        },
                        onNewSnippetClick = {
                            viewModel.openNewEditor()
                        }
                    )
                    2 -> GitSyncTab(
                        uiState = uiState,
                        onTestAuth = { token ->
                            viewModel.testGitAuth(token)
                        },
                        onUpdateConfig = { config ->
                            viewModel.updateGitConfig(config)
                        },
                        onSyncAll = {
                            viewModel.syncAll()
                        }
                    )
                    3 -> SettingsTab(
                        uiState = uiState,
                        isDarkTheme = isDarkTheme,
                        onToggleThemeMode = {
                            viewModel.toggleAppThemeMode(isDarkTheme)
                        },
                        onSetAppThemeMode = { mode ->
                            viewModel.setAppThemeMode(mode)
                        },
                        onUpdateTheme = { theme ->
                            viewModel.updateTheme(theme)
                        },
                        onClearAllData = {
                            viewModel.clearAllData()
                        },
                        onToast = { msg ->
                            viewModel.showToast(msg)
                        }
                    )
                }
            }
        }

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
    }
}
