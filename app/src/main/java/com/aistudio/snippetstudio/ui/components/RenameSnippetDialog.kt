package com.aistudio.snippetstudio.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import com.aistudio.snippetstudio.ui.util.HyperOsSpringSpecs
import kotlinx.coroutines.launch
import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics

/**
 * 极速重命名代码片段模态对话框 (RenameSnippetDialog)
 *
 * 【架构设计与现代 Android 教学定位】
 * 遵循 Xiaomi 17 与 HyperOS 人机工程学设计规范：
 * 1. **免进编辑器的原地无痛改名 (In-Place Renaming)**：
 *    - 用户在代码卡片长按或查看器菜单中即可直接唤起改名浮窗，无需经历销毁重组进入庞大的全屏编辑器；
 * 2. **物理磁盘 SAF 文件名协同防脱节**：
 *    - 界面自动呈现本地物理文件同步感知指示器；
 *    - 保持文件扩展名（如 `.kt`、`.py`、`.md`）的智能推断与持久化，保障手机磁盘与云端 Git 路径绝对一致；
 * 3. **软键盘回车即时确认 (IME Action Done)**：
 *    - 自动聚焦 [FocusRequester] 并全选文本，软键盘配置 [ImeAction.Done]，单手敲击回车即可光速保存退出。
 *
 * @param snippet 待重命名的代码片段实体
 * @param isLocalFolderActive 当前应用是否已挂载并启用了本地 SAF 物理金库同步
 * @param onDismiss 取消对话框回调
 * @param onConfirmRename 确认重命名回调（传入经清洗的新标题）
 */
@Composable
fun RenameSnippetDialog(
    snippet: SnippetEntity,
    isLocalFolderActive: Boolean,
    onDismiss: () -> Unit,
    onConfirmRename: (String) -> Unit
) {
    // 步骤一：创建触觉原语与焦点控制器
    val haptics = rememberAppHaptics()
    val focusRequester = remember { FocusRequester() }
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val dialogSurface = if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val dialogBorder = if (isDark) HyperNoteBorderDark else HyperNoteBorderLight
    val subtleBg = if (isDark) HyperNoteSubtleBgDark else HyperNoteSubtleBgLight
    val accentColor = MaterialTheme.colorScheme.primary

    // 步骤二：初始化文本输入框状态，自动框选全文本，方便用户直接键入新名称直接覆写
    var textFieldValue by remember(snippet.id) {
        mutableStateOf(
            TextFieldValue(
                text = snippet.title,
                selection = TextRange(0, snippet.title.length)
            )
        )
    }

    // 步骤三：输入合法性校验与变动检测
    val trimmed = textFieldValue.text.trim()
    val isTitleValid = trimmed.isNotEmpty() // 标题不可为空
    val hasChanged = trimmed != snippet.title // 名称确实发生修改

    // 步骤四：推导文件对应编程语言及其物理文件扩展名（如 Kotlin -> kt）
    val lang = remember(snippet.category) { CodeLanguage.fromDisplayName(snippet.category) }
    val ext = lang.extension

    // 步骤五：通过 LaunchedEffect 在弹窗挂载时自动请求聚焦唤起输入法键盘
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // 步骤六：小米 17 澎湃微晶弹窗物理微弹进场动画 (92% -> 100% 弹性展开，伴随 140ms 平滑淡入)
    val dialogEnterScale = remember { Animatable(0.92f) }
    val dialogEnterAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        // 协程 A：缩放动效驱动
        launch {
            dialogEnterScale.animateTo(
                targetValue = 1.0f,
                animationSpec = HyperOsSpringSpecs.fluidBouncy(dampingRatio = 0.78f, stiffness = 520f)
            )
        }
        // 协程 B：透明度淡入动效驱动
        launch {
            dialogEnterAlpha.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(140)
            )
        }
    }

    // 步骤七：模态浮窗架构装配
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false, // 禁用系统默认强制宽度，采用自适应弹性宽
            dismissOnBackPress = true,       // 允许物理返回键关闭
            dismissOnClickOutside = true     // 允许点击遮罩外部关闭
        )
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = dialogSurface,
            tonalElevation = 0.dp,
            shadowElevation = if (isDark) 0.dp else 12.dp,
            border = BorderStroke(
                width = 0.6.dp,
                color = dialogBorder
            ),
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth(0.92f)
                // 硬件加速动效层：绑定进场缩放与透明度
                .graphicsLayer {
                    scaleX = dialogEnterScale.value
                    scaleY = dialogEnterScale.value
                    alpha = dialogEnterAlpha.value
                }
                .imePadding() // 核心防遮挡：软键盘弹出时自动垫高弹窗
                .testTag("dialog_rename_snippet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                // 步骤八：弹窗头部（重命名图标徽章 + 标题 + 关闭按钮）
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
                        // 英雄尺寸重命名图标徽章
                        AppIconBadge(
                            icon = AppIcons.Action.Rename.outlined,
                            tint = accentColor,
                            size = IconBadgeSize.Hero
                        )

                        Column {
                            Text(
                                text = "重命名代码片段",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            // 显示语言分类与扩展名标识
                            Text(
                                text = "${snippet.category} (${lang.extension.uppercase()})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    // 右上角极简叉号关闭按钮
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                        },
                        modifier = Modifier.size(32.dp).testTag("btn_close_rename_dialog")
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

                // 步骤九：重命名主输入框（集成回车确认与单手清空按钮）
                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = { textFieldValue = it },
                    label = { Text("片段标题 / 文件名") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            // 软键盘回车快捷保存逻辑
                            if (isTitleValid && hasChanged) {
                                haptics.confirm()
                                onConfirmRename(trimmed)
                            } else if (isTitleValid && !hasChanged) {
                                onDismiss()
                            }
                        }
                    ),
                    trailingIcon = {
                        if (textFieldValue.text.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    textFieldValue = TextFieldValue("")
                                },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.Clear,
                                    contentDescription = "清空",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        focusedLabelColor = accentColor,
                        cursorColor = accentColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("input_rename_title")
                )

                Spacer(modifier = Modifier.height(12.dp))

                // 物理磁盘文件联动提示
                val isDiskBound = snippet.storageSource == "LOCAL_DISK" || !snippet.localFileUri.isNullOrBlank() || isLocalFolderActive
                if (isDiskBound) {
                    // 步骤十：文件名清洗——剔除操作系统保留非法字符，并生成预期扩展名
                    val sanitized = SnippetEntity.sanitizeFileName(trimmed)
                    val previewFileName = if (sanitized.endsWith(".$ext", ignoreCase = true)) sanitized else "$sanitized.$ext"

                    // 物理磁盘文件协同提示浮层
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = subtleBg,
                        border = BorderStroke(0.6.dp, dialogBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Settings.FolderOpen.outlined,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Column {
                                Text(
                                    text = "手机存储文件夹物理文件将协同重命名为：",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.5.sp
                                )
                                Text(
                                    text = previewFileName,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }

                // 步骤十一：底部操作确认区（取消 / 确认修改）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 取消按钮：轻击触感并销毁对话框
                    OutlinedButton(
                        onClick = {
                            haptics.tick()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .bouncyPress()
                            .testTag("btn_cancel_rename")
                    ) {
                        Text("取消", fontSize = 13.5.sp)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    // 确认修改按钮：校验通过且有内容变动时使能，触发 confirm 机械触感
                    Button(
                        onClick = {
                            if (isTitleValid) {
                                haptics.confirm()
                                onConfirmRename(trimmed)
                            }
                        },
                        enabled = isTitleValid && hasChanged,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accentColor,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .bouncyPress()
                            .testTag("btn_confirm_rename")
                    ) {
                        Text(
                            text = "确认修改",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
