package com.aistudio.snippetstudio.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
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
import com.aistudio.snippetstudio.data.model.SnippetTemplateEntity
import com.aistudio.snippetstudio.ui.components.StorageOverviewHero
import com.aistudio.snippetstudio.ui.components.TemplateShortcutsGrid
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.viewmodel.SnippetUiState

/**
 * =========================================================================================
 * 架构分层：UI 特性屏幕层 (Feature Screen Layer)
 * 模块定位：仪表盘看板与极速创作工作台 (Dashboard & Quick Studio Tab)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 无状态组件与事件提升规范 (Stateless Composable & Event Hoisting)：
 *    - 注意本 Composable 函数并没有直接注入 `SnippetViewModel`，而是接收纯数据 [uiState]
 *      以及一系列高阶函数回调（[onToggleThemeMode]、[onSelectTemplate] 等）；
 *    - 这种「单向数据向下流动、交互事件向上提升」的设计，使得 UI 组件纯度极高，
 *      无需 Mock 复杂的 ViewModel 即可轻松进行独立单元测试与 Android Studio `@Preview` 预览。
 * 2. 动态异形屏安全内边距避让 (`WindowInsets.statusBars`)：
 *    - 在全面屏全通透（Edge-to-Edge）模式下，通过 `WindowInsets.statusBars.asPaddingValues()`
 *      动态获取当前机型的物理状态栏高度（避免在居中挖孔、药丸屏或大圆角下内容被遮挡）。
 * =========================================================================================
 *
 * @param uiState 当前全局状态只读快照
 * @param isDarkTheme 当前是否处于深色模式
 * @param onToggleThemeMode 切换外观深浅色回调
 * @param onSelectTemplate 选中某个快捷模板启动新建
 * @param onAddNewTemplate 触发创建新自定义模板
 * @param onManageTemplates 触发打开模板管理面板
 * @param onSyncAll 触发一键全量双向同步
 * @param listState 外部提升的主滚动列表状态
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
    listState: LazyListState = rememberLazyListState(),
    onClipboardQuickCreate: (() -> Unit)? = null,
    onLongClickTemplate: ((SnippetTemplateEntity) -> Unit)? = null
) {
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    LazyColumn(
        state = listState,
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
                    // 全量 Git 同步按钮（外层保障 48dp 无障碍触控盒，内层保持 40dp 灵动视觉尺寸与 20dp 图标）
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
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
                                contentDescription = "一键双向同步",
                                modifier = Modifier.size(20.dp)
                            )
                        }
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

                        // 模板总数微徽标（注入 tnum 等宽数字排版，杜绝数字切换时产生晃动）
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "${uiState.templates.size}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                style = androidx.compose.ui.text.TextStyle(
                                    fontFeatureSettings = "tnum"
                                ),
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
