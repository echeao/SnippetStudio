package com.example.ui.components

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
import com.example.ui.components.icon.AppIcons
import com.example.ui.components.icon.AppIconBadge
import com.example.ui.components.icon.IconBadgeSize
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
import com.example.ui.util.HyperOsSpringSpecs
import kotlinx.coroutines.launch
import com.example.data.model.CodeLanguage
import com.example.data.model.SnippetEntity
import com.example.ui.theme.BrandBlue
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics

/**
 * 极速重命名代码片段弹窗
 *
 * 遵循 Xiaomi 17 HyperOS 设计与触感规范：
 * 1. 解决用户无需进入繁重全屏编辑页，在卡片或查看模式下即可直接修改标题；
 * 2. 自动提示并保障手机本地文件夹内的物理文件（.md, .kt 等）同步重命名，杜绝内外名称脱节；
 * 3. 自动聚焦输入框并选中全部文本，软键盘回车键即时确认，大幅提升输入效率。
 */
@Composable
fun RenameSnippetDialog(
    snippet: SnippetEntity,
    isLocalFolderActive: Boolean,
    onDismiss: () -> Unit,
    onConfirmRename: (String) -> Unit
) {
    val haptics = rememberAppHaptics()
    val focusRequester = remember { FocusRequester() }

    // 初始化时文本框自动选中所有字符，方便用户直接打字替换
    var textFieldValue by remember(snippet.id) {
        mutableStateOf(
            TextFieldValue(
                text = snippet.title,
                selection = TextRange(0, snippet.title.length)
            )
        )
    }

    val trimmed = textFieldValue.text.trim()
    val isTitleValid = trimmed.isNotEmpty()
    val hasChanged = trimmed != snippet.title

    val lang = remember(snippet.category) { CodeLanguage.fromDisplayName(snippet.category) }
    val ext = lang.extension

    // 自动聚焦
    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    // 🌟 Xiaomi 17 澎湃微晶弹窗物理微弹进场 (92% -> 100% 弹性展开，伴随 140ms 平滑淡入)
    val dialogEnterScale = remember { Animatable(0.92f) }
    val dialogEnterAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch {
            dialogEnterScale.animateTo(
                targetValue = 1.0f,
                animationSpec = HyperOsSpringSpecs.fluidBouncy(dampingRatio = 0.78f, stiffness = 520f)
            )
        }
        launch {
            dialogEnterAlpha.animateTo(
                targetValue = 1.0f,
                animationSpec = tween(140)
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 16.dp,
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth(0.92f)
                .graphicsLayer {
                    scaleX = dialogEnterScale.value
                    scaleY = dialogEnterScale.value
                    alpha = dialogEnterAlpha.value
                }
                .imePadding()
                .testTag("dialog_rename_snippet")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconBadge(
                            icon = AppIcons.Action.Rename.outlined,
                            tint = BrandBlue,
                            size = IconBadgeSize.Hero
                        )

                        Column {
                            Text(
                                text = "重命名代码片段",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${snippet.category} (${lang.extension.uppercase()})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                fontSize = 11.5.sp
                            )
                        }
                    }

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

                // 输入框
                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = { textFieldValue = it },
                    label = { Text("片段标题 / 文件名") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(
                        onDone = {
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
                        focusedBorderColor = BrandBlue,
                        focusedLabelColor = BrandBlue,
                        cursorColor = BrandBlue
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
                    val sanitized = SnippetEntity.sanitizeFileName(trimmed)
                    val previewFileName = if (sanitized.endsWith(".$ext", ignoreCase = true)) sanitized else "$sanitized.$ext"

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)),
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
                                tint = BrandBlue,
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

                // 操作按钮
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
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

                    Button(
                        onClick = {
                            if (isTitleValid) {
                                haptics.confirm()
                                onConfirmRename(trimmed)
                            }
                        },
                        enabled = isTitleValid && hasChanged,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandBlue),
                        modifier = Modifier
                            .bouncyPress()
                            .testTag("btn_confirm_rename")
                    ) {
                        Text(
                            text = "确认修改",
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
