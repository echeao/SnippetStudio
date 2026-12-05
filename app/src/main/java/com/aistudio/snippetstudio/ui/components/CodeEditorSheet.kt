package com.aistudio.snippetstudio.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import com.aistudio.snippetstudio.ui.util.CardTransitionAnchor
import com.aistudio.snippetstudio.data.model.CodeFontType
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.CodeWhitespaceMode
import com.aistudio.snippetstudio.data.model.SnippetEntity

/**
 * 代码片段编辑模态代理底纸 (CodeEditorSheet)
 *
 * 【架构设计与现代 Android 教学定位】
 * 本组件运用了软件设计模式中的 **适配器模式 / 代理模式 (Adapter / Proxy Pattern)**：
 * 1. **向后兼容与平滑渐进式重构**：
 *    - 在 SnippetStudio 早期版本中，代码编辑采用 Material 3 标准 `ModalBottomSheet` 承载；
 *    - 随着代码量增多与全面屏演进，底部半屏弹窗在复杂代码编写时受输入法软键盘顶起 (IME resize)、
 *      横向长代码截断等物理空间限制，体验受阻；
 *    - 为避免在全工程各调用处发生大规模破坏性修改 (Breaking Change)，保留本组件签名与契约不变，
 *      内部透明委托给新一代具备独占视窗的 [FullscreenCodeEditorDialog] 沉浸式全屏专业编辑器。
 * 2. **零运行时开销**：
 *    - Kotlin 编译器对纯函数代理进行内联与尾调用优化，不产生额外的 Composable 重组开销或内存对象分配。
 *
 * @param snippet 当前待编辑的代码片段实体（新建时可为 null）
 * @param themeType 代码语法高亮主题
 * @param codeFont 代码编辑器等宽字体
 * @param localFolderName 当前所属的本地物理文件夹名称（若有）
 * @param isWordWrap 当前是否激活长代码行自动换行
 * @param onToggleWordWrap 切换自动换行状态回调
 * @param whitespaceMode 代码空格渲染显示模式 (对标 VS Code)
 * @param onCycleWhitespaceMode 快捷循环切换空格显示模式回调
 * @param htmlDefaultOpenPreview 点击展开 HTML 卡片时默认是否直接进入网页预览
 * @param externalTransitionProgress 外部主屏共享的浮层进退场进度状态（0f~1f），用于 120Hz 零重组同步驱动底层景深
 * @param onDismissStart 退场动画启动瞬间回调，用于提前联动主屏悬浮控件平滑恢复
 * @param onDismiss 退出编辑态回调
 * @param onOpenSnapshotHistory 打开版本时光机历史快照列表
 * @param onSave 保存代码修改（包含 id、标题、分类、内容、收藏态、标签）
 */
@Composable
fun CodeEditorSheet(
    snippet: SnippetEntity?,
    themeType: CodeThemeType,
    codeFont: CodeFontType = CodeFontType.SYSTEM_MONOSPACE,
    isAppDarkTheme: Boolean = false,
    localFolderName: String? = null,
    isWordWrap: Boolean = false,
    onToggleWordWrap: (() -> Unit)? = null,
    whitespaceMode: CodeWhitespaceMode = CodeWhitespaceMode.NONE,
    onCycleWhitespaceMode: (() -> Unit)? = null,
    htmlDefaultOpenPreview: Boolean = true,
    externalTransitionProgress: MutableFloatState? = null,
    anchor: CardTransitionAnchor? = null,
    onDismissStart: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onOpenSnapshotHistory: ((SnippetEntity) -> Unit)? = null,
    onSyncGit: ((SnippetEntity) -> Unit)? = null,
    onExportLocalFolder: ((SnippetEntity) -> Unit)? = null,
    onOpenConflict: ((SnippetEntity) -> Unit)? = null,
    onToast: ((String) -> Unit)? = null,
    onUpdateCodeTheme: ((CodeThemeType) -> Unit)? = null,
    onSave: (id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit
) {
    FullscreenCodeEditorDialog(
        snippet = snippet,
        themeType = themeType,
        codeFont = codeFont,
        isAppDarkTheme = isAppDarkTheme,
        localFolderName = localFolderName,
        isWordWrap = isWordWrap,
        onToggleWordWrap = onToggleWordWrap,
        whitespaceMode = whitespaceMode,
        onCycleWhitespaceMode = onCycleWhitespaceMode,
        htmlDefaultOpenPreview = htmlDefaultOpenPreview,
        externalTransitionProgress = externalTransitionProgress,
        anchor = anchor,
        onDismissStart = onDismissStart,
        onDismiss = onDismiss,
        onOpenSnapshotHistory = onOpenSnapshotHistory,
        onSyncGit = onSyncGit,
        onExportLocalFolder = onExportLocalFolder,
        onOpenConflict = onOpenConflict,
        onToast = onToast,
        onUpdateCodeTheme = onUpdateCodeTheme,
        onSave = onSave
    )
}
