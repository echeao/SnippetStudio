package com.aistudio.snippetstudio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics

/**
 * 代码片段文件夹归类与移动对话框 (MoveToFolderDialog)
 *
 * 【架构设计与现代 Android 教学定位】
 * 解决移动端代码资产分类重组的人机交互链路：
 * 1. **现有目录列表与原地即时新建双通道**：
 *    - 用户可直接在现有文件夹列表（含“根目录”）中一键点击变更归属；
 *    - 提供“新建文件夹”折叠面板，支持用户免跳出、原地输入新目录名并即刻完成归档迁移；
 * 2. **路径规格化与防空目录设计**：
 *    - 移动逻辑联动底层 `normalizedFolderPath`，自动修剪前后斜杠，
 *      更新数据库 `folderPath` 与物理磁盘 SAF 挂载文件位置；
 * 3. **Xiaomi 17 微晶圆角与细腻微震**：
 *    - 24dp 大圆角卡片，选择项悬停点击时激发 [HapticStyle.TICK] 触觉回馈。
 *
 * @param snippet 待移动的目标代码片段实体
 * @param existingFolders 当前数据库与磁盘中已存在的所有文件夹路径列表
 * @param onDismiss 对话框取消关闭回调
 * @param onMoveToFolder 确认目标文件夹回调（"" 表示移动至根目录，非空为具体文件夹路径）
 */
@Composable
fun MoveToFolderDialog(
    snippet: SnippetEntity,
    existingFolders: List<String>,
    onDismiss: () -> Unit,
    onMoveToFolder: (targetFolder: String) -> Unit
) {
    // 步骤一：创建触觉原语、色彩令牌与新建目录折叠状态
    val haptics = rememberAppHaptics()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val dialogSurface = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val dialogBorder = if (isDark) HyperNoteBorderDark else HyperNoteBorderLight
    val accentColor = MaterialTheme.colorScheme.primary
    var isCreatingNewFolder by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }

    // 步骤二：提取规整化的当前片段归属目录
    val currentFolder = snippet.normalizedFolderPath

    // 步骤三：展示模态对话框
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = dialogSurface,
            tonalElevation = 0.dp,
            shadowElevation = if (isDark) 0.dp else 12.dp,
            border = BorderStroke(0.6.dp, dialogBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .padding(horizontal = 20.dp)
                .imePadding()
                .testTag("dialog_move_to_folder")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                // 步骤四：顶部标题栏（图标徽章 + 标题 + 当前目标片段信息 + 关闭按钮，补足 weight 防长标题挤飞关闭钮）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        // 文件夹图标微徽章
                        AppIconBadge(
                            icon = AppIcons.Settings.Folder.outlined,
                            tint = accentColor,
                            size = IconBadgeSize.SMALL
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "移动至文件夹",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            // 显示当前被选中的片段标题
                            Text(
                                text = "当前片段: ${snippet.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // 关闭按钮
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Close,
                            contentDescription = "关闭",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 步骤五：分支渲染——常规现有文件夹选择列表 vs 原地新建文件夹表单
                if (!isCreatingNewFolder) {
                    Text(
                        text = "选择归属目录",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    // 文件夹可滚动选择列表容器 (限制最大高度 280dp 防止撑出屏幕)
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 280.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 选项 1: 根目录（将片段从已有文件夹移出至顶层）
                        item {
                            val isCurrent = currentFolder.isEmpty()
                            FolderOptionRow(
                                icon = AppIcons.Nav.Files.outlined,
                                title = "根目录 (未归类)",
                                subtitle = if (isCurrent) "当前所在位置" else "移出所有文件夹",
                                isSelected = isCurrent,
                                isDark = isDark,
                                onClick = {
                                    haptics.confirm()
                                    onMoveToFolder("")
                                }
                            )
                        }

                        // 选项 2: 已存在的各个历史文件夹列表（显式指定 key 与 contentType 确保 120Hz 零多余重组）
                        items(
                            items = existingFolders,
                            key = { "folder_$it" },
                            contentType = { "folder_option_row" }
                        ) { folder ->
                            val isCurrent = currentFolder.equals(folder, ignoreCase = true)
                            FolderOptionRow(
                                icon = AppIcons.Settings.Folder.outlined,
                                title = folder,
                                subtitle = if (isCurrent) "当前所在位置" else "移动至该文件夹",
                                isSelected = isCurrent,
                                isDark = isDark,
                                onClick = {
                                    haptics.confirm()
                                    onMoveToFolder(folder)
                                }
                            )
                        }

                        // 选项 3: 原地新建文件夹跳转入口胶囊
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = accentColor.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptics.tick()
                                        isCreatingNewFolder = true
                                    }
                                    .bouncyPress(scaleDown = 0.96f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Action.Add,
                                        contentDescription = null,
                                        tint = accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "新建文件夹并移入...",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = accentColor
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // 步骤六：新建文件夹原地输入面板
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "新建文件夹名称",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // 文件夹名称输入框
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            placeholder = { Text("例如：算法刷题、Web前端、实用脚本") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = accentColor,
                                focusedLabelColor = accentColor,
                                cursorColor = accentColor
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_new_folder_name")
                        )

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TextButton(
                                onClick = {
                                    haptics.subtle()
                                    isCreatingNewFolder = false
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                            ) {
                                Text("返回列表")
                            }

                            Button(
                                onClick = {
                                    val sanitized = SnippetEntity.sanitizeFolderName(newFolderName)
                                    if (sanitized.isNotBlank()) {
                                        haptics.confirm()
                                        onMoveToFolder(sanitized)
                                    }
                                },
                                enabled = newFolderName.isNotBlank(),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accentColor,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 42.dp)
                            ) {
                                Text("确定移入", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 单个文件夹选项条目组件 (FolderOptionRow)
 * 支持矢量图标、选中态高亮与主题同步对勾徽标
 */
@Composable
private fun FolderOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isSelected: Boolean,
    isDark: Boolean,
    onClick: () -> Unit
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val subtleBg = if (isDark) HyperNoteSubtleBgDark else HyperNoteSubtleBgLight
    val subtleBorder = if (isDark) HyperNoteBorderDark else HyperNoteBorderLight
    // 步骤一：根据选中态动态切换背景底色与描边对比度
    val bg = if (isSelected) accentColor.copy(alpha = 0.12f) else subtleBg
    val border = if (isSelected) BorderStroke(1.2.dp, accentColor.copy(alpha = 0.5f)) else BorderStroke(0.6.dp, subtleBorder)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = border,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            // 步骤二：集成弹性按压与 SELECTION_TICK 触觉反馈
            .bouncyClickable(
                scaleDown = 0.98f,
                hapticStyle = HapticStyle.SELECTION_TICK,
                onClick = onClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 步骤三：左侧矢量图标 + 文件夹名称与副标题描述
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontSize = 13.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) accentColor else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }

            // 步骤四：若处于当前选中位置，右侧展示主题色圆形对勾角标
            if (isSelected) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    modifier = Modifier.size(20.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Action.Check,
                            contentDescription = "当前选中",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }
            }
        }
    }
}
