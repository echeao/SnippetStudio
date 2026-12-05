package com.aistudio.snippetstudio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics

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
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val dialogSurface = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val dialogBorder = if (isDark) HyperNoteBorderDark else HyperNoteBorderLight
    val accentColor = MaterialTheme.colorScheme.primary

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

    // 步骤五：居中浮窗容器（补全 imePadding，防软键盘遮挡操作栏）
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
                .widthIn(max = 380.dp)
                .padding(horizontal = 24.dp)
                .imePadding()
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        // 动态微徽章：重命名展示编辑笔，新建展示文件夹
                        AppIconBadge(
                            icon = if (isRename) AppIcons.Action.Rename.outlined else AppIcons.Settings.Folder.outlined,
                            tint = accentColor,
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
                            imageVector = AppIcons.Action.Close,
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
                        focusedBorderColor = accentColor,
                        focusedLabelColor = accentColor,
                        cursorColor = accentColor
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
                            .heightIn(min = 42.dp)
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 42.dp)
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
 * 【架构设计与防误触重构】：
 * 将「仅解散文件夹（保留内部代码）」「连同内部代码彻底删除」「取消」三态垂直清晰分离，
 * 彻底杜绝原生 AlertDialog 把毁灭性删除放在取消位导致的高危误触陷阱。
 */
@Composable
fun DeleteFolderConfirmDialog(
    folderName: String,
    onDismiss: () -> Unit,
    onConfirm: (deleteSnippets: Boolean) -> Unit
) {
    val haptics = rememberAppHaptics()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val dialogSurface = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val dialogBorder = if (isDark) HyperNoteBorderDark else HyperNoteBorderLight

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = dialogSurface,
            tonalElevation = 0.dp,
            shadowElevation = if (isDark) 0.dp else 12.dp,
            border = BorderStroke(0.6.dp, dialogBorder),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 400.dp)
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                // 头部：警示徽标 + 标题 + 关闭按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        AppIconBadge(
                            icon = AppIcons.Action.Delete.outlined,
                            tint = BrandRose,
                            size = IconBadgeSize.SMALL
                        )
                        Text(
                            text = "管理文件夹「$folderName」",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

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

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "选择「仅解散」将保留所有代码片段并安全移至根目录；选择「彻底删除」将连同目录内的全部代码片段一并移除且不可恢复。",
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                // 底部三态清晰分离垂直操作栈：安全操作 -> 高危操作 -> 中性取消
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. 推荐安全操作：仅解散文件夹
                    Button(
                        onClick = {
                            haptics.confirm()
                            onConfirm(false)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                    ) {
                        Text("仅解散文件夹（保留内部代码）", fontWeight = FontWeight.SemiBold)
                    }

                    // 2. 高危不可逆操作：连同内部代码彻底删除
                    OutlinedButton(
                        onClick = {
                            haptics.heavy()
                            onConfirm(true)
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BrandRose.copy(alpha = 0.55f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = BrandRose,
                            containerColor = BrandRose.copy(alpha = 0.08f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 44.dp)
                    ) {
                        Text("连同内部代码彻底删除", fontWeight = FontWeight.Bold)
                    }

                    // 3. 明确的中性取消入口
                    TextButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 42.dp)
                    ) {
                        Text(
                            text = "取消",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

