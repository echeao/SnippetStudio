package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import com.example.ui.components.icon.AppIcons
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SnippetTemplateEntity
import com.example.ui.components.StorageOverviewHero
import com.example.ui.components.TemplateShortcutsGrid
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.viewmodel.SnippetUiState

/**
 * 仪表盘概览与快捷创作页面 (DashboardTab)
 *
 * 核心设计：
 * 1. 顶部操作栏：包含暗黑/白昼模式一键切换、全量 Git 同步触发；
 * 2. 存储概览 Hero 卡片：代码片段总数、星标收藏数、语言分类数及 Git 同步状态概览；
 * 3. 快捷模板创作工作室：动态呈现用户自定义与预设的快捷代码模板，支持一键创建、长按编辑，
 *    并在标题行提供「管理模板」专属入口，彻底移除首页长列表干扰，释放 120Hz LTPO 降频节能优势。
 */
@Composable
fun DashboardTab(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onToggleThemeMode: () -> Unit,
    onSelectTemplate: (SnippetTemplateEntity) -> Unit,
    onAddNewTemplate: () -> Unit,
    onManageTemplates: () -> Unit,
    onSyncAll: () -> Unit,
    modifier: Modifier = Modifier,
    onClipboardQuickCreate: (() -> Unit)? = null,
    onLongClickTemplate: ((SnippetTemplateEntity) -> Unit)? = null
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("screen_dashboard"),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = statusBarTop + 24.dp,
            bottom = navBarBottom + 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // 🌟 1. 顶部标题与操作栏 (Header Bar)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "代码空间",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "欢迎回来，进行今日的代码灵感归档",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 白昼/暗夜模式快速切换
                    FilledIconButton(
                        onClick = onToggleThemeMode,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .testTag("btn_theme_toggle_dashboard")
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) AppIcons.Settings.LightMode.outlined else AppIcons.Settings.DarkMode.outlined,
                            contentDescription = if (isDarkTheme) "切换为白昼模式" else "切换为暗夜模式",
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // 全量 Git 同步按钮
                    FilledIconButton(
                        onClick = onSyncAll,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier
                            .size(40.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .testTag("header_sync_btn")
                    ) {
                        Icon(
                            imageVector = AppIcons.Cloud.CloudSync.outlined,
                            contentDescription = "同步",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 🌟 2. 存储概览数据看板 (Storage Overview Hero)
        item {
            StorageOverviewHero(
                totalCount = uiState.totalCount,
                starredCount = uiState.starredCount,
                formatsCount = uiState.supportedLanguagesCount,
                gitConfig = uiState.gitConfig,
                isDarkTheme = isDarkTheme
            )
        }

        // 🌟 3. 快捷模板创作工作室 (Template Shortcuts Studio)
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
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
                            text = "快捷模板创建",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        // 模板总数微徽标
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${uiState.templates.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 剪贴板快速归档入口
                        if (onClipboardQuickCreate != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .bouncyClickable(
                                        scaleDown = 0.94f,
                                        hapticStyle = HapticStyle.SELECTION_TICK,
                                        onClick = onClipboardQuickCreate
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("btn_clipboard_quick_create")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.Paste.outlined,
                                    contentDescription = "剪贴板快速归档",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "剪贴板归档",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        // 自定义模板管理入口
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .bouncyClickable(
                                    scaleDown = 0.94f,
                                    hapticStyle = HapticStyle.SELECTION_TICK,
                                    onClick = onManageTemplates
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                .testTag("btn_manage_templates")
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Filter.outlined,
                                contentDescription = "管理模板",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "管理模板",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 动态模板网格组件
                TemplateShortcutsGrid(
                    templates = uiState.templates,
                    onSelectTemplate = onSelectTemplate,
                    onAddNewTemplate = onAddNewTemplate,
                    onLongClickTemplate = onLongClickTemplate,
                    isDarkTheme = isDarkTheme
                )
            }
        }
    }
}
