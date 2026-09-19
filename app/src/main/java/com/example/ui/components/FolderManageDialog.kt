package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.SnippetEntity
import com.example.ui.components.icon.AppIcons
import com.example.ui.components.icon.AppIconBadge
import com.example.ui.components.icon.IconBadgeSize
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandRose
import com.example.ui.util.rememberAppHaptics

/**
 * 新建或重命名文件夹模态对话框 (FolderEditDialog)
 *
 * 【架构设计与现代 Android 教学定位】
 * 移动端针对文件目录名称输入的人机工程学优化：
 * 1. **软键盘自动升起与文本全选 (Focus & IME Auto-Pop)**：
 *    - 挂载 [LaunchedEffect] 触发 [FocusRequester] 抢占输入焦点，无缝调出系统软键盘；
 *    - 初始化设置光标 Selection 覆盖整个字符串，重命名时用户直接敲击即可快速替换，无需手动双击全选；
 * 2. **目录路径合规性消毒 (Sanitization)**：
 *    - 提交前自动调用 [SnippetEntity.sanitizeFolderName]，剥离非法路径字符（如 `/`、`\`、`:` 等），
 *      确保物理落盘与跨平台 Git 兼容性安全。
 *
 * @param initialName 初始文件夹名称（重命名时传入原名，新建时为空）
 * @param isRename 当前模式是否为重命名（决定文案与防重复检查）
 * @param onDismiss 对话框取消关闭回调
 * @param onConfirm 确认提交回调（返回合规清洗后的新文件夹名称）
 */
@Composable
fun FolderEditDialog(
    initialName: String = "",
    isRename: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (newName: String) -> Unit
) {
    // 步骤一：创建触觉原语与输入焦点控制器
    val haptics = rememberAppHaptics()
    val focusRequester = remember { FocusRequester() }

    // 步骤二：初始化输入框缓冲，自动全选历史文本方便一键修改
    var textFieldValue by remember(initialName) {
        mutableStateOf(
            TextFieldValue(
                text = initialName,
                selection = TextRange(0, initialName.length)
            )
        )
    }

    // 步骤三：输入有效性与防无意义提交判定
    val trimmed = textFieldValue.text.trim()
    val isValid = trimmed.isNotEmpty() // 目录名不可为空
    val hasChanged = !isRename || trimmed != initialName // 若是重命名，需与原名有差异

    // 步骤四：弹窗挂载时自动抢占焦点并呼起系统软键盘
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // 步骤五：居中浮窗容器
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .padding(horizontal = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                // 步骤六：头部标题栏（根据 isRename 动态展示不同图标与标题）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 动态微徽章：重命名展示编辑笔，新建展示文件夹
                        AppIconBadge(
                            icon = if (isRename) AppIcons.Action.Rename.outlined else AppIcons.Settings.Folder.outlined,
                            tint = BrandBlue,
                            size = IconBadgeSize.SMALL
                        )
                        Text(
                            text = if (isRename) "重命名文件夹" else "新建文件夹",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // 关闭按钮
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Clear,
                            contentDescription = "关闭",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // 步骤七：输入框说明标签与输入框本体
                Text(
                    text = "文件夹名称",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
                Spacer(modifier = Modifier.height(6.dp))

                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = { textFieldValue = it },
                    placeholder = { Text("例如：算法刷题、设计模式") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = BrandBlue,
                        cursorColor = BrandBlue
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("input_folder_name")
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 步骤八：底部操作按钮栏（取消 / 确定）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 取消按钮
                    TextButton(
                        onClick = {
                            haptics.subtle()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text("取消")
                    }

                    // 确定提交按钮：清洗非法字符后触发 onConfirm 回调
                    Button(
                        onClick = {
                            val sanitized = SnippetEntity.sanitizeFolderName(trimmed)
                            if (sanitized.isNotBlank()) {
                                haptics.confirm()
                                onConfirm(sanitized)
                            }
                        },
                        enabled = isValid && hasChanged,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                    ) {
                        Text(if (isRename) "保存修改" else "立即创建", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * 文件夹删除与解散安全确认对话框 (DeleteFolderConfirmDialog)
 *
 * 【架构设计与现代 Android 教学定位】
 * 在具有资产归属层级的移动应用中，针对容器删除场景提供防呆保护：
 * 1. **双分支安全退出机制**：
 *    - **仅解散文件夹 (Dissolve Only)**：保留所有包含的代码片段实体，仅将它们的外键/路径清空移至根目录，零数据损失；
 *    - **级联彻底删除 (Cascade Delete)**：高危操作，连同内部所有代码文件一同彻底抹除；
 * 2. **触觉与视觉警示梯度 (Haptic & Visual Gradient)**：
 *    - 解散按钮使用主色（安全操作，轻触 `confirm` 微震）；
 *    - 彻底删除使用高警示 BrandRose 洋红警示色（高危操作，触发 `heavy` 强重击阻尼震动）。
 *
 * @param folderName 目标操作的文件夹名称
 * @param onDismiss 取消操作回调
 * @param onConfirm 确认回调，参数 deleteSnippets: true 表示连同代码彻底删除，false 表示仅解散目录保留文件
 */
@Composable
fun DeleteFolderConfirmDialog(
    folderName: String,
    onDismiss: () -> Unit,
    onConfirm: (deleteSnippets: Boolean) -> Unit
) {
    // 注入触觉反馈调度器
    val haptics = rememberAppHaptics()

    // 步骤一：使用 Material 3 原生 AlertDialog 容器构建模态确认框
    AlertDialog(
        // 点击空白处或物理返回键时的解散回调
        onDismissRequest = onDismiss,
        // 步骤二：标题栏槽位（警告色图标徽标 + 动态高亮文件夹名称）
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 红色警示图标徽章：提示当前处于删除高危敏感区
                AppIconBadge(
                    icon = AppIcons.Action.Delete.outlined,
                    tint = BrandRose,
                    size = IconBadgeSize.SMALL
                )
                Text(
                    text = "管理文件夹「$folderName」",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            }
        },
        // 步骤三：正文说明槽位（详尽解释两种删除模式的数据流向与安全性差异，防误删）
        text = {
            Text(
                text = "您可以选择仅解散文件夹（文件夹内的代码片段将全部安全移至根目录），或彻底连同内部所有代码片段一并删除。",
                fontSize = 13.5.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        // 步骤四：主操作按钮槽位 —— 推荐选项：仅解散文件夹（非破坏性操作）
        confirmButton = {
            Button(
                onClick = {
                    // 触发标准确认触感反馈，保护资产数据
                    haptics.confirm()
                    // 参数传入 false，通知 ViewModel 仅清空父目录映射，不删除物理代码记录
                    onConfirm(false)
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("仅解散文件夹", fontWeight = FontWeight.SemiBold)
            }
        },
        // 步骤五：次操作/危险按钮槽位 —— 彻底连同内部代码物理抹除（破坏性操作）
        dismissButton = {
            TextButton(
                onClick = {
                    // 触发强震级 heavy 触感震动，向用户手指传达高危不可逆警告
                    haptics.heavy()
                    // 参数传入 true，指示 ViewModel 执行级联硬删除
                    onConfirm(true)
                },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("连同代码彻底删除", color = BrandRose, fontWeight = FontWeight.Bold)
            }
        }
    )
}

