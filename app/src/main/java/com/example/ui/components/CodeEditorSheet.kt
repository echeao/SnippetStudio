package com.example.ui.components

import androidx.compose.runtime.Composable
import com.example.data.model.CodeFontType
import com.example.data.model.CodeThemeType
import com.example.data.model.SnippetEntity

/**
 * 兼容性转发组件：将原有的代码编辑入口全面代理到 [FullscreenCodeEditorDialog] 沉浸式全屏编辑器
 */
@Composable
fun CodeEditorSheet(
    snippet: SnippetEntity?,
    themeType: CodeThemeType,
    codeFont: CodeFontType = CodeFontType.SYSTEM_MONOSPACE,
    localFolderName: String? = null,
    isWordWrap: Boolean = false,
    onToggleWordWrap: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onOpenSnapshotHistory: ((SnippetEntity) -> Unit)? = null,
    onSave: (id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit
) {
    FullscreenCodeEditorDialog(
        snippet = snippet,
        themeType = themeType,
        codeFont = codeFont,
        localFolderName = localFolderName,
        isWordWrap = isWordWrap,
        onToggleWordWrap = onToggleWordWrap,
        onDismiss = onDismiss,
        onOpenSnapshotHistory = onOpenSnapshotHistory,
        onSave = onSave
    )
}
