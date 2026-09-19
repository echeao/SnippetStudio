package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.example.ui.components.icon.AppIcons
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DataObject
import androidx.compose.material.icons.filled.Html
import androidx.compose.material.icons.filled.Javascript
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CodeLanguage
import com.example.data.model.SnippetTemplateEntity
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics

/**
 * 模板颜色选项定义
 */
private val PRESET_COLORS = listOf(
    "#EA580C", // Java 暖咖焦糖橙
    "#3178C6", // TS 官方微软湛蓝
    "#8B5CF6", // 紫罗兰
    "#10B981", // 翡翠绿
    "#F59E0B", // 琥珀橙
    "#06B6D4", // 霓虹青
    "#EC4899", // 玫瑰粉
    "#3B82F6", // 群青蓝
    "#EF4444", // 珊瑚红
    "#6366F1"  // 靛青蓝
)

/**
 * 模板图标选项定义
 */
private val PRESET_ICONS = listOf(
    "code" to Icons.Default.Code,
    "java" to AppIcons.Language.Java,
    "typescript" to AppIcons.Language.TypeScript,
    "javascript" to Icons.Default.Javascript,
    "terminal" to Icons.Default.Terminal,
    "article" to Icons.AutoMirrored.Filled.Article,
    "prompt" to Icons.Default.AutoAwesome,
    "web" to Icons.Default.Html,
    "data" to Icons.Default.DataObject,
    "database" to Icons.Default.Storage
)

/**
 * 根据图标标识键获取对应的 ImageVector
 */
fun getTemplateIcon(key: String): ImageVector {
    return when (key.lowercase()) {
        "java" -> AppIcons.Language.Java
        "typescript", "ts" -> AppIcons.Language.TypeScript
        "terminal" -> Icons.Default.Terminal
        "article" -> Icons.AutoMirrored.Filled.Article
        "prompt" -> Icons.Default.AutoAwesome
        "web" -> Icons.Default.Html
        "javascript" -> Icons.Default.Javascript
        "data" -> Icons.Default.DataObject
        "database" -> Icons.Default.Storage
        else -> Icons.Default.Code
    }
}

/**
 * 安全解析十六进制颜色，默认返回紫罗兰色
 */
fun parseTemplateColor(colorHex: String): Color {
    return try {
        val clean = colorHex.removePrefix("#")
        val colorInt = clean.toLong(16)
        if (clean.length == 6) {
            Color(colorInt or 0x00000000FF000000L)
        } else {
            Color(colorInt)
        }
    } catch (e: Exception) {
        Color(0xFF8B5CF6)
    }
}

/**
 * 快捷代码模板全生命周期管理对话框 (TemplateManageDialog)
 *
 * 【架构设计与现代 Android 教学定位】
 * 移动端研发效能工具的核心：通过预设高频代码样板 (Boilerplate)，实现 1 秒创建规范项目：
 * 1. **代码模板工厂模型 (Template Factory Pattern)**：
 *    - 模板支持定义语言类别、标题、描述、预置样板代码段，并支持自定义矢量图标键与微晶十六进制主题色；
 * 2. **内置预设与用户自定义数据隔离**：
 *    - 内置模板具备系统级只读保护或优先排序，用户自定义模板支持灵活的增删改查 (CRUD)；
 *    - 提供“一键重置默认模板”防呆自愈机制，防止用户误删内置模板后无法恢复；
 * 3. **单向数据流与弹窗内分步导航**：
 *    - 列表视图与模板编辑视图通过 [AnimatedContent] 实现类似页面推入滑出的横向位移过渡。
 *
 * @param templates 当前模板实体列表
 * @param editingTemplate 当前被激活编辑的模板实体（可为 null）
 * @param onDismiss 取消关闭弹窗回调
 * @param onSaveTemplate 保存模板修改/新建回调
 * @param onDeleteTemplate 删除指定模板回调
 * @param onResetDefault 恢复出厂默认预设模板回调
 * @param onUseTemplate 立即选用该模板创建新代码片段回调
 * @param modifier 布局修饰符
 */
@Composable
fun TemplateManageDialog(
    templates: List<SnippetTemplateEntity>,
    editingTemplate: SnippetTemplateEntity?,
    onDismiss: () -> Unit,
    onSaveTemplate: (
        id: Long,
        title: String,
        description: String,
        languageName: String,
        templateContent: String,
        iconKey: String,
        colorHex: String
    ) -> Unit,
    onDeleteTemplate: (SnippetTemplateEntity) -> Unit,
    onResetDefault: () -> Unit,
    onUseTemplate: (SnippetTemplateEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    var currentEditing by remember(editingTemplate) { mutableStateOf(editingTemplate) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var templateToDelete by remember { mutableStateOf<SnippetTemplateEntity?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(0.94f)
                    .fillMaxHeight(0.85f)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
                    .clip(RoundedCornerShape(28.dp))
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(28.dp)
                    )
                    .imePadding()
                    .testTag("template_manage_dialog"),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp
            ) {
                AnimatedContent(
                    targetState = (isCreatingNew || currentEditing != null),
                    transitionSpec = {
                        if (targetState) {
                            (slideInHorizontally { it / 2 } + fadeIn())
                                .togetherWith(slideOutHorizontally { -it / 2 } + fadeOut())
                        } else {
                            (slideInHorizontally { -it / 2 } + fadeIn())
                                .togetherWith(slideOutHorizontally { it / 2 } + fadeOut())
                        }
                    },
                    label = "TemplateManageStateAnim"
                ) { inEditMode ->
                    if (inEditMode) {
                        // 模板新增/编辑模式
                        TemplateFormView(
                            template = currentEditing,
                            onBack = {
                                haptics.tick()
                                currentEditing = null
                                isCreatingNew = false
                            },
                            onSave = { id, title, desc, lang, content, icon, color ->
                                haptics.confirm()
                                onSaveTemplate(id, title, desc, lang, content, icon, color)
                                currentEditing = null
                                isCreatingNew = false
                            }
                        )
                    } else {
                        // 模板列表与管理主视图
                        TemplateListView(
                            templates = templates,
                            onClose = {
                                haptics.tick()
                                onDismiss()
                            },
                            onNewTemplate = {
                                haptics.quickRise()
                                currentEditing = null
                                isCreatingNew = true
                            },
                            onEditTemplate = { template ->
                                haptics.tick()
                                currentEditing = template
                                isCreatingNew = false
                            },
                            onDeleteTemplate = { template ->
                                haptics.subtle()
                                templateToDelete = template
                            },
                            onResetDefaultClick = {
                                haptics.subtle()
                                showResetConfirmDialog = true
                            },
                            onUseTemplate = { template ->
                                haptics.confirm()
                                onUseTemplate(template)
                                onDismiss()
                            }
                        )
                    }
                }
            }
        }
    }

    // 重置确认对话框
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = {
                Text(
                    text = "恢复默认模板？",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = "将清空当前所有快捷模板，并重新恢复出厂内置的 6 大语言模板。此操作无法撤销。",
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.heavy()
                        showResetConfirmDialog = false
                        onResetDefault()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("确认恢复", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("取消")
                }
            }
        )
    }

    // 删除模板确认对话框
    templateToDelete?.let { template ->
        AlertDialog(
            onDismissRequest = { templateToDelete = null },
            title = {
                Text(
                    text = "删除模板「${template.title}」？",
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Text(
                    text = if (template.isPreset) {
                        "该模板为系统内置预设，删除后可通过右上角「恢复默认」重新找回。"
                    } else {
                        "删除后将无法恢复该自定义模板，确定要继续吗？"
                    },
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        haptics.heavy()
                        onDeleteTemplate(template)
                        templateToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("确认删除", color = MaterialTheme.colorScheme.onError)
                }
            },
            dismissButton = {
                TextButton(onClick = { templateToDelete = null }) {
                    Text("取消")
                }
            }
        )
    }
}

/**
 * 模板管理列表主视图
 */
@Composable
private fun TemplateListView(
    templates: List<SnippetTemplateEntity>,
    onClose: () -> Unit,
    onNewTemplate: () -> Unit,
    onEditTemplate: (SnippetTemplateEntity) -> Unit,
    onDeleteTemplate: (SnippetTemplateEntity) -> Unit,
    onResetDefaultClick: () -> Unit,
    onUseTemplate: (SnippetTemplateEntity) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // 顶部 Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "快捷模板管理",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "共 ${templates.size} 个代码模板 · 支持增删与定制",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // 重置预设按钮
                IconButton(
                    onClick = onResetDefaultClick,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Refresh.outlined,
                        contentDescription = "恢复默认模板",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // 关闭按钮
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

        // 快捷添加按钮栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "模板库列表",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            FilledTonalButton(
                onClick = onNewTemplate,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Action.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "新建模板", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        // 模板列表
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(
                items = templates,
                key = { it.id }
            ) { template ->
                TemplateItemRow(
                    template = template,
                    onEdit = { onEditTemplate(template) },
                    onDelete = { onDeleteTemplate(template) },
                    onUse = { onUseTemplate(template) }
                )
            }
        }
    }
}

/**
 * 模板单项卡片
 */
@Composable
private fun TemplateItemRow(
    template: SnippetTemplateEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onUse: () -> Unit
) {
    val themeColor = parseTemplateColor(template.colorHex)

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    themeColor.copy(alpha = 0.35f),
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.08f)
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(
                scaleDown = 0.98f,
                hapticStyle = HapticStyle.CONFIRM,
                onClick = onUse
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 🌟 1. 左侧图标徽章：统一调用现代微晶语言徽标
            LanguageBadge(
                category = template.languageName.ifBlank { template.iconKey.ifBlank { template.title } },
                size = 40.dp,
                cornerRadius = 12.dp,
                customColor = if (!template.isPreset && template.colorHex.isNotBlank()) themeColor else null
            )

            Spacer(modifier = Modifier.width(12.dp))

            // 🌟 2. 中间多层次文本信息区（卡片点击即应用，释放横向宽度，彻底杜绝说明文本截断）
            Column(
                modifier = Modifier.weight(1f)
            ) {
                // 第一行：模板标题 + 内置/自定义胶囊标签
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = template.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    // 预设/自定义标识
                    Surface(
                        color = if (template.isPreset) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                        } else {
                            themeColor.copy(alpha = 0.15f)
                        },
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = if (template.isPreset) "内置" else "自定义",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (template.isPreset) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                themeColor
                            },
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))

                // 第二行：语言徽标 Chip + 简短说明描述（舒展排布，完整呈现）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // 语言语法徽标 Chip
                    Surface(
                        color = themeColor.copy(alpha = 0.12f),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = template.languageName,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = themeColor,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }

                    // 模板说明文字：释放按钮占用后，说明文字拥有充足呼吸宽度
                    Text(
                        text = template.description.ifBlank { "无说明" },
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 🌟 3. 右侧轻量动作按钮组（内置预设仅保留编辑，保护出厂模板不被意外误删；自定义模板保留编辑与删除）
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // 编辑
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Edit.outlined,
                        contentDescription = "编辑",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }

                // 自定义模板提供删除
                if (!template.isPreset) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Delete.outlined,
                            contentDescription = "删除",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 模板新增与编辑表单视图
 */
@Composable
private fun TemplateFormView(
    template: SnippetTemplateEntity?,
    onBack: () -> Unit,
    onSave: (
        id: Long,
        title: String,
        description: String,
        languageName: String,
        templateContent: String,
        iconKey: String,
        colorHex: String
    ) -> Unit
) {
    val haptics = rememberAppHaptics()
    val isEditing = template != null
    var title by remember { mutableStateOf(template?.title ?: "") }
    var description by remember { mutableStateOf(template?.description ?: "") }
    var selectedLanguage by remember {
        mutableStateOf(
            template?.languageName ?: CodeLanguage.JAVA.displayName
        )
    }
    var content by remember {
        mutableStateOf(
            template?.templateContent ?: CodeLanguage.JAVA.defaultTemplate
        )
    }
    var selectedColor by remember { mutableStateOf(template?.colorHex ?: "#EA580C") }
    var selectedIcon by remember { mutableStateOf(template?.iconKey ?: "java") }
    var isTitleError by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // 顶部 Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = AppIcons.Action.Back,
                        contentDescription = "返回",
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isEditing) "编辑快捷模板" else "新建快捷模板",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // 保存按钮
            Button(
                onClick = {
                    if (title.isBlank()) {
                        isTitleError = true
                    } else {
                        onSave(
                            template?.id ?: 0L,
                            title.trim(),
                            description.trim(),
                            selectedLanguage,
                            content,
                            selectedIcon,
                            selectedColor
                        )
                    }
                },
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(34.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Action.Check,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "保存", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

        // 表单可滚动内容
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 🌟 实时微晶徽标与质感联动预览
            val previewThemeColor = remember(selectedColor) { parseTemplateColor(selectedColor) }
            val previewCategory = remember(selectedLanguage, selectedIcon) {
                if (selectedIcon != "code") selectedIcon else selectedLanguage
            }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                border = CardDefaults.outlinedCardBorder().copy(
                    brush = Brush.horizontalGradient(
                        listOf(
                            previewThemeColor.copy(alpha = 0.45f),
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                        )
                    )
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    LanguageBadge(
                        category = previewCategory,
                        size = 44.dp,
                        cornerRadius = 13.dp,
                        customColor = previewThemeColor
                    )
                    Column {
                        Text(
                            text = title.ifBlank { "模板徽标实时效果" },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "语言: $selectedLanguage · 符号: $previewCategory",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 模板名称输入
            Column {
                Text(
                    text = "模板名称 *",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (isTitleError && it.isNotBlank()) isTitleError = false
                    },
                    placeholder = { Text("例如：Compose 页面骨架", fontSize = 13.sp) },
                    isError = isTitleError,
                    supportingText = {
                        if (isTitleError) {
                            Text("模板名称不能为空", color = MaterialTheme.colorScheme.error, fontSize = 11.sp)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 模板描述输入
            Column {
                Text(
                    text = "简要说明",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    placeholder = { Text("例如：包含顶部栏与列表的基础脚手架", fontSize = 13.sp) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 编程语言分类横向滚动选择器
            Column {
                Text(
                    text = "编程语言语法",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CodeLanguage.entries.forEach { lang ->
                        val isSelected = selectedLanguage.equals(lang.displayName, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                            border = if (!isSelected) CardDefaults.outlinedCardBorder() else null,
                            modifier = Modifier
                                .bouncyPress(scaleDown = 0.92f)
                                .clickable {
                                    selectedLanguage = lang.displayName
                                    // 若内容为空则填充该语言的默认模板
                                    if (content.isBlank() || !isEditing) {
                                        content = lang.defaultTemplate
                                    }
                                }
                        ) {
                            Text(
                                text = lang.displayName,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // 主题色彩调色盘
            Column {
                Text(
                    text = "微光氛围主题色",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PRESET_COLORS.forEach { hex ->
                        val color = parseTemplateColor(hex)
                        val isSelected = selectedColor.equals(hex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .bouncyPress(scaleDown = 0.90f)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    haptics.tick()
                                    selectedColor = hex
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = AppIcons.Action.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }

            // 图标选择
            Column {
                Text(
                    text = "卡片图标 / 符号徽标",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    PRESET_ICONS.forEach { (key, _) ->
                        val isSelected = selectedIcon.equals(key, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .bouncyPress(scaleDown = 0.92f)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (isSelected) 2.dp else 0.5.dp,
                                    color = if (isSelected) previewThemeColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    haptics.tick()
                                    selectedIcon = key
                                }
                                .padding(if (isSelected) 2.dp else 0.dp)
                        ) {
                            LanguageBadge(
                                category = key,
                                size = 36.dp,
                                cornerRadius = 8.dp,
                                customColor = if (isSelected) previewThemeColor else null
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                }
            }

            // 预置代码模板内容编辑
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "预设代码 / 文本样板",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "重置为规范骨架",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clickable {
                                    val matched = CodeLanguage.entries.find { it.displayName.equals(selectedLanguage, ignoreCase = true) }
                                    content = matched?.defaultTemplate ?: ""
                                }
                                .padding(4.dp)
                        )
                        Text(
                            text = "清空",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .clickable { content = "" }
                                .padding(4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("// 在此输入该模板的预置代码...", fontSize = 12.sp) },
                    textStyle = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp
                    ),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.15f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 280.dp)
                )
            }
        }
    }
}
