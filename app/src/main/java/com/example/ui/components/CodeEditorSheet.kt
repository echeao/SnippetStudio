package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.SnippetEntity
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodeEditorSheet(
    snippet: SnippetEntity?,
    themeType: CodeThemeType,
    onDismiss: () -> Unit,
    onSave: (id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val themeColors = remember(themeType) { CodeThemes.getTheme(themeType) }

    var title by remember(snippet) { mutableStateOf(snippet?.title ?: "") }
    var selectedCategory by remember(snippet) { mutableStateOf(snippet?.category ?: "Markdown") }
    var content by remember(snippet) { mutableStateOf(snippet?.content ?: "") }
    var isStarred by remember(snippet) { mutableStateOf(snippet?.isStarred ?: false) }
    var tags by remember(snippet) { mutableStateOf(snippet?.tags ?: "") }

    var isEditorPreviewMode by remember(selectedCategory) {
        mutableStateOf(false)
    }

    var isFullscreenPreviewOpen by remember {
        mutableStateOf(false)
    }

    val isHtmlSnippet = remember(selectedCategory, content) {
        selectedCategory.equals("HTML", ignoreCase = true) ||
            content.contains("<html", ignoreCase = true) ||
            content.contains("<!DOCTYPE", ignoreCase = true) ||
            content.contains("<div", ignoreCase = true)
    }

    val lineCount = remember(content) { content.split("\n").size }
    val charCount = remember(content) { content.length }
    val byteCount = remember(content) { content.toByteArray(Charsets.UTF_8).size }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 10.dp, bottom = 6.dp)
                    .width(40.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp)
                .imePadding()
        ) {
            // Sheet Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "取消",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDismiss)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                        .testTag("editor_cancel_btn")
                )

                Text(
                    text = if (snippet?.id != null && snippet.id > 0) "编辑代码片段" else "新建代码片段",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { isFullscreenPreviewOpen = true },
                        modifier = Modifier.size(32.dp).testTag("editor_btn_fullscreen")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Fullscreen,
                            contentDescription = "全屏预览",
                            tint = BrandBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = "保存",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandBlue,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSave(
                                    snippet?.id ?: 0L,
                                    title,
                                    selectedCategory,
                                    content,
                                    isStarred,
                                    tags
                                )
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("editor_save_btn")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Title Input & Star Toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = title,
                    onValueChange = { title = it },
                    textStyle = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    singleLine = true,
                    cursorBrush = SolidColor(BrandBlue),
                    decorationBox = { innerTextField ->
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (title.isEmpty()) {
                                Text(
                                    text = "为片段起一个直观的标题...",
                                    fontSize = 16.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .border(
                            width = 0.dp,
                            color = Color.Transparent
                        )
                        .testTag("editor_title_input")
                )

                IconButton(
                    onClick = { isStarred = !isStarred },
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Star",
                        tint = if (isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Language Selector Pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CodeLanguage.entries.forEach { lang ->
                    val isSelected = selectedCategory.equals(lang.displayName, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                selectedCategory = lang.displayName
                                if (content.isBlank() || content == CodeLanguage.fromDisplayName(selectedCategory).defaultTemplate) {
                                    content = lang.defaultTemplate
                                }
                            }
                            .testTag("lang_pill_${lang.displayName.lowercase()}")
                    ) {
                        Text(
                            text = lang.displayName,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // HTML Preview Toggle for Editor
            if (isHtmlSnippet) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (!isEditorPreviewMode) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (!isEditorPreviewMode) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isEditorPreviewMode = false }
                            .testTag("tab_editor_code")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (!isEditorPreviewMode) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "编写代码",
                                fontSize = 12.sp,
                                fontWeight = if (!isEditorPreviewMode) FontWeight.Bold else FontWeight.Normal,
                                color = if (!isEditorPreviewMode) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isEditorPreviewMode) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (isEditorPreviewMode) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { isEditorPreviewMode = true }
                            .testTag("tab_editor_preview")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Preview,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp),
                                tint = if (isEditorPreviewMode) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "实时预览 HTML",
                                fontSize = 12.sp,
                                fontWeight = if (isEditorPreviewMode) FontWeight.Bold else FontWeight.Normal,
                                color = if (isEditorPreviewMode) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            // Editor / Preview Container
            if (isHtmlSnippet && isEditorPreviewMode) {
                HtmlPreviewView(
                    htmlContent = content,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                )
            } else {
                // Code Editor Area with Line Numbers Gutter
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(16.dp)),
                    color = themeColors.background
                ) {
                    val scrollState = rememberScrollState()

                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                    ) {
                        // Line numbers gutter
                        Column(
                            modifier = Modifier
                                .width(42.dp)
                                .background(themeColors.gutterBackground)
                                .padding(vertical = 12.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.End
                        ) {
                            for (i in 1..maxOf(lineCount, 1)) {
                                Text(
                                    text = "$i",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    lineHeight = 18.sp,
                                    color = themeColors.lineNumbers
                                )
                            }
                        }

                        // Editable Code Area
                        BasicTextField(
                            value = content,
                            onValueChange = { content = it },
                            textStyle = TextStyle(
                                color = themeColors.foreground,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            ),
                            cursorBrush = SolidColor(BrandBlue),
                            decorationBox = { innerTextField ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp)
                                ) {
                                    if (content.isEmpty()) {
                                        Text(
                                            text = "在此输入或粘贴代码内容...",
                                            color = themeColors.lineNumbers,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("editor_code_textarea")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom Real-time Stat Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$charCount 字符 · $lineCount 行 · $byteCount 字节",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "UTF-8 编码",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (isFullscreenPreviewOpen) {
        val previewSnippet = remember(title, selectedCategory, content, isStarred, tags) {
            SnippetEntity(
                id = snippet?.id ?: 0L,
                title = if (title.isBlank()) "代码预览" else title,
                category = selectedCategory,
                content = content,
                isStarred = isStarred,
                tags = tags
            )
        }

        FullscreenViewerModal(
            snippet = previewSnippet,
            initialThemeType = themeType,
            initialIsPreview = isHtmlSnippet,
            onDismiss = { isFullscreenPreviewOpen = false },
            onEdit = { isFullscreenPreviewOpen = false },
            onToggleStar = { isStarred = !isStarred },
            onSyncGit = { },
            onToast = { }
        )
    }
}
