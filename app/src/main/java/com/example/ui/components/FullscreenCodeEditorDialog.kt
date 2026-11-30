package com.example.ui.components

import android.app.Activity
import android.content.Context
import com.example.ui.components.ai.AiCopilotSheet
import com.example.ui.components.ai.AiCopilotMinimizedPill
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import com.example.ui.components.icon.AppIcons
import com.example.ui.components.icon.AnimatedStateIcon
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.model.CodeFontType
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.CodeWhitespaceMode
import com.example.data.model.SnippetEntity
import com.example.ui.syntax.CodeFormatter
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.CardShapeLarge
import com.example.ui.theme.CardShapeMedium
import com.example.ui.theme.HyperNoteSurfaceDark
import com.example.ui.theme.HyperNoteSurfaceLight
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import io.github.rosemoe.sora.widget.CodeEditor

/**
 * 专为现代全面屏旗舰（如小米 17 / HyperOS 窄边框全面屏）量身重构的沉浸式专业全屏代码编辑器。
 *
 * 核心设计：
 * 1. 彻底打破底栏弹窗限制：采用满屏沉浸式无界架构，100% 独占视窗，手势完全隔离，滑动手势顺滑如丝；
 * 2. 紧凑精炼的顶部元数据栏：收录标题、语言切换与状态，节省 90% 以上视界留给代码；
 * 3. 编程辅助符号与操作栏（Symbol Bar）：提供撤销 (Undo)、重做 (Redo)、Tab 缩进、常见符号一键输入（{} () [] <> = ; " ' /）、收起软键盘；
 * 4. 移动端自动折行 (Word Wrap) 切换：长行阅读无压力；
 * 5. 一键格式化代码排版与 HTML 实时预览集成。
 */
import androidx.compose.runtime.rememberCoroutineScope
import com.example.ui.util.HyperOsSpringSpecs
import kotlinx.coroutines.launch

@Composable
fun FullscreenCodeEditorDialog(
    snippet: SnippetEntity?,
    themeType: CodeThemeType,
    codeFont: CodeFontType = CodeFontType.SYSTEM_MONOSPACE,
    isAppDarkTheme: Boolean = false,
    localFolderName: String? = null,
    isWordWrap: Boolean = false,
    onToggleWordWrap: (() -> Unit)? = null,
    whitespaceMode: CodeWhitespaceMode = CodeWhitespaceMode.NONE,
    onCycleWhitespaceMode: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onOpenSnapshotHistory: ((SnippetEntity) -> Unit)? = null,
    onSyncGit: ((SnippetEntity) -> Unit)? = null,
    onExportLocalFolder: ((SnippetEntity) -> Unit)? = null,
    onOpenConflict: ((SnippetEntity) -> Unit)? = null,
    onToast: ((String) -> Unit)? = null,
    onSave: (id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit
) {
    // Android 上下文对象
    val context = LocalContext.current
    // 统一轻盈灵动提示条派发器（淘汰杂乱的原生灰黑 Toast）
    val showFeedback: (String) -> Unit = { msg ->
        onToast?.invoke(msg) ?: Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
    }
    // 注入触觉反馈调度器：用于物理微震、操作确认与保存成功震感
    val haptics = rememberAppHaptics()
    // 本地持久化配置项（如折行配置、上次所选语言等）
    val preferences = remember { com.example.data.local.GitPreferences(context) }
    // 软件键盘控制器：用于点击收起键盘或特定操作时主动隐藏软键盘
    val keyboardController = LocalSoftwareKeyboardController.current
    // 缓存当前选定代码主题的色彩方案（支持 AUTO_FOLLOW 自动跟随昼夜外观，实现通体纯白/纯黑纸面编辑）
    val effectiveThemeType = remember(themeType, isAppDarkTheme) {
        themeType.resolve(isAppDarkTheme)
    }
    val themeColors = remember(effectiveThemeType, isAppDarkTheme) {
        CodeThemes.getTheme(effectiveThemeType, isAppDarkTheme)
    }
    val coroutineScope = rememberCoroutineScope()

    // 🌟 HyperOS 物理动量引擎进退场核心控制器：0f = 屏幕底部隐退状态，1f = 满屏沉浸展开就位
    val animProgress = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    // 🚀 挂载后立即激发流体进场动画（Xiaomi 17 120Hz LTPO 满帧渲染，动画结束后LTPO降频至1Hz）
    LaunchedEffect(Unit) {
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = HyperOsSpringSpecs.WindowEnter
        )
    }

    // 统一退场动效接管函数：先播放向下滑入消失与微缩退场，动画完成后安全执行对应业务回调，彻底告别闪退硬切
    val dismissWithAnimation: (onEndAction: () -> Unit) -> Unit = remember(isDismissing) {
        { onEndAction ->
            if (!isDismissing) {
                isDismissing = true
                coroutineScope.launch {
                    animProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = HyperOsSpringSpecs.WindowExit
                    )
                    onEndAction()
                }
            }
        }
    }

    // 状态机：标题、分类、正文、星标与标签
    var title by remember(snippet) { mutableStateOf(snippet?.title ?: "") }
    var selectedCategory by remember(snippet) { mutableStateOf(snippet?.category ?: "Markdown") }
    var content by remember(snippet) { mutableStateOf(snippet?.content ?: "") }
    var isStarred by remember(snippet) { mutableStateOf(snippet?.isStarred ?: false) }
    var tags by remember(snippet) { mutableStateOf(snippet?.tags ?: "") }
    // 🌟 标签编辑管理弹窗显隐与临时编辑缓冲区
    var isTagEditDialogOpen by remember { mutableStateOf(false) }
    var tempTagsInput by remember { mutableStateOf("") }

    // 记录初始标题，用于判断新建时用户是否主动改写过标题
    val initialTitle = remember(snippet) { snippet?.title ?: "" }
    // 记录用户是否主动修改过标题（用于新建代码时，切换语言自动联动同步默认占位标题）
    var hasUserEditedTitle by remember(snippet) { mutableStateOf(false) }

    // 🌟 原生 Sora 编辑器句柄（提前至自动保存逻辑之前声明，供退出时防抖兜底最终正文）
    var editorRef by remember { mutableStateOf<CodeEditor?>(null) }

    // 🌟 编辑器/详情预览模式：已有 Markdown / HTML 片段默认先以清爽渲染态直达阅读，支持一键切换编辑
    val isExistingSnippetInit = snippet != null && snippet.id > 0L
    val initialPreviewSupported = remember(snippet?.id, selectedCategory) {
        isExistingSnippetInit && (
            selectedCategory.equals("Markdown", ignoreCase = true) ||
                selectedCategory.equals("HTML", ignoreCase = true) ||
                content.contains("<html", ignoreCase = true) ||
                content.contains("<!DOCTYPE", ignoreCase = true) ||
                content.contains("<div", ignoreCase = true)
            )
    }
    var isEditorPreviewMode by remember(snippet?.id) { mutableStateOf(initialPreviewSupported) }

    // 🌟 退出自动保存函数：若存在变动或新建有效内容则自动落盘并排队触发静默推送备份，绝不丢数据
    val handleExitWithAutoSave: () -> Unit = {
        // 🚀 防抖兜底：仅在编辑态下直接从原生 Sora 编辑器同步最终正文（避免预览态下旧编辑视图文本覆盖任务勾选结果）
        if (!isEditorPreviewMode) {
            editorRef?.let { editor ->
                content = editor.text.toString()
            }
        }
        // 步骤 1：判断当前是否属于已存在的历史代码片段（id > 0）
        val isExistingSnippet = snippet != null && snippet.id > 0L
        // 步骤 2：对已存在代码实体进行脏数据差分检验（内容、标题、语言、标签或收藏态是否发生变动）
        val hasChangesOnExisting = isExistingSnippet && (
            content != snippet!!.content ||
            title != snippet.title ||
            selectedCategory != snippet.category ||
            tags != snippet.tags ||
            isStarred != snippet.isStarred
        )
        // 🌟 核心防空文件策略：新建片段时，只有在用户输入了非空正文、或用户主动修改了标题时才视为有效内容并保存；
        // 若正文全空且标题仍为系统自动赋予的初始默认占位标题（或空白），则判定为取消新建，直接关闭退出，绝不留底生成空文件！
        val hasExplicitTitleChange = title.isNotBlank() && title.trim() != initialTitle.trim()
        val hasMeaningfulContent = content.isNotBlank()
        val hasContentOnNew = !isExistingSnippet && (hasMeaningfulContent || hasExplicitTitleChange)

        // 步骤 3：播放平滑弹簧收起退出动画，动画结束后再真正执行落盘或退出逻辑
        dismissWithAnimation {
            if (hasChangesOnExisting) {
                // 已有代码修改：轻触 tick 反馈并触发保存落盘
                haptics.tick()
                onSave(snippet!!.id, title, selectedCategory, content, isStarred, tags)
            } else if (hasContentOnNew) {
                // 新建有效代码：confirm 触感确认并提交新建（id 传 0L 由 Room 自增生成）
                haptics.confirm()
                onSave(0L, title, selectedCategory, content, isStarred, tags)
            } else {
                // 无效空内容退出：直接销毁退场，不产生物理空文件
                haptics.tick()
                onDismiss()
            }
        }
    }
    // 全屏巨幕预览模态框显隐状态
    var isFullscreenPreviewOpen by remember { mutableStateOf(false) }
    // 🌟 AI 智能伴写微晶浮岛弹窗显隐状态
    var isAiCopilotOpen by remember { mutableStateOf(false) }
    // 🌟 AI 智能伴写最小化微晶呼吸胶囊状态 (以 snippet?.id 作用域隔离)
    var isAiMinimized by rememberSaveable(snippet?.id) { mutableStateOf(false) }

    // 🌟 状态生命周期提升 (State Hoisting)：将 aiViewModel 提升至全屏编辑器根级作用域 (以 snippet?.id 为键缓存)
    // 彻底根除「关闭 AI 弹窗查看代码效果后，重新打开对话历史全部丢失」的根本缺陷
    val aiViewModel = remember(snippet?.id) {
        val aiPrefs = com.example.data.local.AiPreferences(context)
        val aiRepo = com.example.data.repository.AiAssistantRepository(aiPrefs)
        com.example.ui.viewmodel.AiAssistantViewModel(aiRepo)
    }
    // 底层 Sora CodeEditor 控件句柄上方已在自动保存逻辑前声明（editorRef）
    // 语言下拉选单展开状态
    var isLanguageMenuExpanded by remember { mutableStateOf(false) }

    // 智能推断：当前是否为 Markdown 格式
    val isMarkdownSnippet = remember(selectedCategory) {
        selectedCategory.equals("Markdown", ignoreCase = true)
    }

    // 智能推断：当前是否为 HTML 格式或包含 HTML DOM 标签特征
    val isHtmlSnippet = remember(selectedCategory, content) {
        selectedCategory.equals("HTML", ignoreCase = true) ||
            content.contains("<html", ignoreCase = true) ||
            content.contains("<!DOCTYPE", ignoreCase = true) ||
            content.contains("<div", ignoreCase = true)
    }

    // 是否支持一键渲染预览
    val isPreviewSupported = isHtmlSnippet || isMarkdownSnippet

    // 🌟 性能调优：采用零堆分配单趟计数，杜绝打字时高频调用 split("\n") 与 toByteArray 导致海量 String/byte 数组垃圾与 GC 停顿
    val lineCount = remember(content) {
        if (content.isEmpty()) 1
        else {
            var count = 1
            for (i in 0 until content.length) {
                if (content[i] == '\n') count++
            }
            count
        }
    }
    // 字符数：直接通过内部 String.length 零开销读取
    val charCount = remember(content) { content.length }
    // 字节数：根据 UTF-8 变长编码单趟迭代累加，彻底杜绝 toByteArray() 频繁分配大 byte 数组
    val byteCount = remember(content) {
        var bytes = 0
        for (i in 0 until content.length) {
            val code = content[i].code
            bytes += when {
                code <= 0x7F -> 1
                code <= 0x7FF -> 2
                Character.isHighSurrogate(content[i]) -> 2 // 代理对结合
                else -> 3
            }
        }
        bytes
    }

    val view = LocalView.current
    val density = LocalDensity.current
    val isDark = (effectiveThemeType != CodeThemeType.CLEAN_LIGHT)
    val hostPrimaryColor = MaterialTheme.colorScheme.primary
    // 编辑页自洽视觉色盘：完全由当前画布真实明暗（isDark）驱动前景/分割线/占位/符号栏配色，
    // 彻底切断「深色背景配黑字、纯白纸面配浅灰字」的跨主题色差错位。
    val editorPageBg = remember(isDark, themeType, themeColors) {
        if (!isDark) {
            Color.White
        } else if (themeType == CodeThemeType.AUTO_FOLLOW) {
            Color.Black
        } else {
            themeColors.background
        }
    }
    val chrome = remember(isDark, editorPageBg, isAppDarkTheme, hostPrimaryColor) {
        if (!isDark) {
            EditorChromePalette(
                background = editorPageBg,
                primaryText = Color(0xFF18181B),
                secondaryText = Color(0xFF3F3F46),
                mutedText = Color(0xFF6B7280),
                placeholderText = Color(0xFF9CA3AF),
                divider = Color(0x1818181B),
                pillBg = Color(0xFFF3F2EE),
                pillBorder = Color(0x1818181B),
                barBg = Color(0xFFF4F3EF),
                keyBg = Color.White,
                keyBorder = Color(0x1A18181B),
                accent = if (!isAppDarkTheme) hostPrimaryColor else Color(0xFFD97706)
            )
        } else {
            EditorChromePalette(
                background = editorPageBg,
                primaryText = Color(0xFFF4F4F5),
                secondaryText = Color(0xFFD4D4D8),
                mutedText = Color(0xFFA1A1AA),
                placeholderText = Color(0xFF71717A),
                divider = Color(0x24FFFFFF),
                pillBg = Color(0xFF1F2024),
                pillBorder = Color(0x28FFFFFF),
                barBg = Color(0xFF141518),
                keyBg = Color(0xFF23252A),
                keyBorder = Color(0x26FFFFFF),
                accent = if (isAppDarkTheme) hostPrimaryColor else Color(0xFFFFB536)
            )
        }
    }

    // 拦截物理返回键与全面屏边缘手势返回（退出时优先触发物理回落动效）
    BackHandler(enabled = !isDismissing) {
        handleExitWithAutoSave()
    }

    // 🌟 沉浸式状态栏与导航栏图标风格协同：
    // 根据当前编辑器的代码主题类型（亮/暗）动态调度状态栏图标亮暗模式；
    // 退出全屏编辑器时在 onDispose 中自动将宿主 Activity 恢复为原始状态
    DisposableEffect(view, isDark) {
        val activity = context as? Activity ?: (view.context as? Activity)
        val window = activity?.window
        val insetsController = window?.let { WindowCompat.getInsetsController(it, view) }
        val originalLightStatus = insetsController?.isAppearanceLightStatusBars
        val originalLightNav = insetsController?.isAppearanceLightNavigationBars

        insetsController?.isAppearanceLightStatusBars = !isDark
        insetsController?.isAppearanceLightNavigationBars = !isDark

        onDispose {
            if (originalLightStatus != null) {
                insetsController?.isAppearanceLightStatusBars = originalLightStatus
            }
            if (originalLightNav != null) {
                insetsController?.isAppearanceLightNavigationBars = originalLightNav
            }
        }
    }

    // 动态计算手势横条与系统导航栏高度（遵循 Xiaomi 17 & HyperOS 全面屏与大 R 角规范）
    // 键盘未弹出时：保底留出 20.dp 全面屏手势小白条专属沉浸底座，彻底托起按键与状态行；
    // 键盘弹起时：由 Modifier.imePadding() 优雅顶起，底座高度归 0，符号栏严丝合缝紧贴键盘顶沿。
    val navBottomInsetDp = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottomInsetPx = WindowInsets.ime.getBottom(density)
    val isKeyboardVisible = imeBottomInsetPx > 0
    val gestureBottomPadding = if (isKeyboardVisible) 0.dp else maxOf(navBottomInsetDp, 20.dp)

    // 🌟 沉浸式同窗全景浮层根容器 (In-Window Overlay)：
    // 100% 充满宿主 Activity Window，与宿主共享同一个 Edge-to-Edge Window，
    // 完全涂覆 surface 纯净背景色，从物理根源彻底消灭原生 DialogWindow 带来的状态栏色差与镂空透视！
    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
            .graphicsLayer {
                // 🚀 120Hz 满帧零 GC：纯 GPU 硬件图层位移、缩放与透明度变换，不触发 Compose Measure/Layout
                val progress = animProgress.value
                val transY = (1f - progress) * size.height * 0.22f
                translationY = transY
                val s = 0.94f + 0.06f * progress
                scaleX = s
                scaleY = s
                alpha = progress.coerceIn(0f, 1f)
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {} // 彻底阻断任何空白区域手势穿透到底层界面
            ),
        color = chrome.background,
        contentColor = chrome.primaryText
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.statusBars.union(WindowInsets.displayCutout)
                    )
                    .imePadding()
            ) {
                // 1. HyperOS 4 笔记式极简顶栏（左侧返回自动保存，右侧：预览/编辑切换 + AI + 更多 + 轻完成勾）
                val menuPrimaryColor = MaterialTheme.colorScheme.primary
                val isExistingRecord = snippet != null && snippet.id > 0L
                val hasUnsavedChanges = if (isExistingRecord) {
                    content != snippet!!.content ||
                        title != snippet.title ||
                        selectedCategory != snippet.category ||
                        tags != snippet.tags ||
                        isStarred != snippet.isStarred
                } else {
                    content.isNotBlank() || (title.isNotBlank() && title.trim() != initialTitle.trim())
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            handleExitWithAutoSave()
                        },
                        modifier = Modifier
                            .size(42.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .testTag("editor_cancel_btn")
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Back,
                            contentDescription = "返回并自动保存",
                            tint = chrome.primaryText,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    // 右侧极简动作区（统一 42dp 舒适触控热区）
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // 1. Markdown/HTML 一键预览切换 或 纯代码一键复制
                        if (isPreviewSupported) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isEditorPreviewMode) chrome.accent.copy(alpha = 0.16f) else chrome.pillBg,
                                modifier = Modifier
                                    .heightIn(min = 36.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .then(
                                        if (!isEditorPreviewMode) {
                                            Modifier.border(0.6.dp, chrome.pillBorder, RoundedCornerShape(16.dp))
                                        } else {
                                            Modifier
                                        }
                                    )
                                    .bouncyClickable(
                                        scaleDown = 0.94f,
                                        hapticStyle = HapticStyle.TICK,
                                        onClick = {
                                            if (!isEditorPreviewMode) {
                                                keyboardController?.hide()
                                            }
                                            isEditorPreviewMode = !isEditorPreviewMode
                                        }
                                    )
                                    .testTag(if (isEditorPreviewMode) "tab_editor_code" else "tab_editor_preview")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isEditorPreviewMode) AppIcons.Action.Edit.outlined else AppIcons.Editor.Preview.outlined,
                                        contentDescription = null,
                                        tint = if (isEditorPreviewMode) chrome.accent else chrome.secondaryText,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isEditorPreviewMode) "编辑" else "预览",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isEditorPreviewMode) chrome.accent else chrome.secondaryText
                                    )
                                }
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    haptics.success()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                    clipboard.setPrimaryClip(android.content.ClipData.newPlainText("code", content))
                                    showFeedback("已复制全文")
                                },
                                modifier = Modifier
                                    .size(42.dp)
                                    .bouncyPress(scaleDown = 0.86f)
                                    .testTag("editor_btn_copy")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.Copy.outlined,
                                    contentDescription = "复制源码",
                                    tint = chrome.secondaryText,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // 2. AI 智能伴写
                        IconButton(
                            onClick = {
                                haptics.quickRise()
                                isAiCopilotOpen = true
                                isAiMinimized = false
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .bouncyPress(scaleDown = 0.86f)
                                .testTag("editor_btn_ai_copilot")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = "AI 智能伴写",
                                tint = chrome.accent,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // 3. 更多选项菜单（统一收纳格式化、星标、同步、导出、快照、标签、折行、空格）
                        var isMoreMenuExpanded by remember { mutableStateOf(false) }
                        Box {
                            IconButton(
                                onClick = {
                                    haptics.tick()
                                    isMoreMenuExpanded = true
                                },
                                modifier = Modifier
                                    .size(42.dp)
                                    .bouncyPress(scaleDown = 0.86f)
                                    .testTag("editor_btn_more")
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.More.outlined,
                                    contentDescription = "更多选项",
                                    tint = chrome.secondaryText,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = isMoreMenuExpanded,
                                onDismissRequest = { isMoreMenuExpanded = false },
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(0.6.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                            ) {
                                // 收藏星标
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = if (isStarred) "取消星标收藏" else "标星收藏",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.Action.Star.select(isStarred),
                                            contentDescription = null,
                                            tint = if (isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isMoreMenuExpanded = false
                                        haptics.confirm()
                                        isStarred = !isStarred
                                    }
                                )

                                // 一键代码排版格式化
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "代码格式化排版",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.Editor.Format.outlined,
                                            contentDescription = null,
                                            tint = menuPrimaryColor,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isMoreMenuExpanded = false
                                        haptics.confirm()
                                        val targetLang = CodeLanguage.fromDisplayName(selectedCategory)
                                        val formatted = CodeFormatter.format(content, targetLang)
                                        content = formatted
                                        editorRef?.setText(formatted)
                                        showFeedback("代码已完成排版优化")
                                    }
                                )

                                // 复制全文
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "复制全部内容",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.Action.Copy.outlined,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isMoreMenuExpanded = false
                                        haptics.success()
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        clipboard.setPrimaryClip(android.content.ClipData.newPlainText("code", content))
                                        showFeedback("已复制全文")
                                    }
                                )

                                // 历史快照时光机
                                if (snippet != null && snippet.id > 0 && onOpenSnapshotHistory != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "历史快照时光机",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = AppIcons.State.History,
                                                contentDescription = null,
                                                tint = menuPrimaryColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            isMoreMenuExpanded = false
                                            haptics.tick()
                                            onOpenSnapshotHistory(snippet)
                                        }
                                    )
                                }

                                // 单文件 Git 同步
                                if (snippet != null && snippet.id > 0 && onSyncGit != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "同步到 Git 云端",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = AppIcons.Cloud.CloudSync.outlined,
                                                contentDescription = null,
                                                tint = menuPrimaryColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            isMoreMenuExpanded = false
                                            haptics.confirm()
                                            onSyncGit(snippet)
                                        }
                                    )
                                }

                                // 导出至本地 SAF 目录
                                if (snippet != null && snippet.id > 0 && onExportLocalFolder != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "导出至本地文件夹",
                                                fontSize = 13.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = AppIcons.Action.Export.outlined,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        },
                                        onClick = {
                                            isMoreMenuExpanded = false
                                            haptics.confirm()
                                            onExportLocalFolder(snippet)
                                        }
                                    )
                                }

                                // 自动折行切换
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("自动折行", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Text(
                                                text = if (isWordWrap) "开启" else "关闭",
                                                fontSize = 11.5.sp,
                                                color = if (isWordWrap) menuPrimaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.Editor.WrapText,
                                            contentDescription = null,
                                            tint = if (isWordWrap) menuPrimaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isMoreMenuExpanded = false
                                        haptics.tick()
                                        val next = !isWordWrap
                                        if (onToggleWordWrap != null) {
                                            onToggleWordWrap()
                                        } else {
                                            preferences.saveIsWordWrap(next)
                                        }
                                        showFeedback(if (next) "已开启自动折行" else "已开启横向滚动")
                                    }
                                )

                                // 空格显示模式循环切换
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("空格显示", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Text(
                                                text = whitespaceMode.displayName,
                                                fontSize = 11.5.sp,
                                                color = if (whitespaceMode != CodeWhitespaceMode.NONE) menuPrimaryColor else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        val isWhitespaceActive = whitespaceMode != CodeWhitespaceMode.NONE
                                        Icon(
                                            imageVector = if (isWhitespaceActive) AppIcons.Editor.Whitespace.filled else AppIcons.Editor.Whitespace.outlined,
                                            contentDescription = null,
                                            tint = if (isWhitespaceActive) menuPrimaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isMoreMenuExpanded = false
                                        haptics.tick()
                                        if (onCycleWhitespaceMode != null) {
                                            onCycleWhitespaceMode()
                                        } else {
                                            val next = whitespaceMode.cycleNext()
                                            preferences.saveWhitespaceMode(next)
                                            showFeedback("空格显示：${next.displayName}")
                                        }
                                    }
                                )

                                // 全屏纯净网页/富文本预览
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "沉浸全屏视图",
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.Editor.Fullscreen.outlined,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isMoreMenuExpanded = false
                                        haptics.tick()
                                        isFullscreenPreviewOpen = true
                                    }
                                )

                                // 标签管理选项
                                DropdownMenuItem(
                                    text = {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text("片段标签", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Text(
                                                text = if (tags.isNotBlank()) tags else "未设置",
                                                fontSize = 11.5.sp,
                                                color = if (tags.isNotBlank()) menuPrimaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = AppIcons.Action.Edit.outlined,
                                            contentDescription = null,
                                            tint = if (tags.isNotBlank()) menuPrimaryColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        isMoreMenuExpanded = false
                                        haptics.tick()
                                        tempTagsInput = tags
                                        isTagEditDialogOpen = true
                                    }
                                )
                            }
                        }

                        // 4. 轻量保存完成勾（有变更时呈现柔和主题色圆底，状态一眼可辨）
                        IconButton(
                            onClick = {
                                haptics.success()
                                if (!isEditorPreviewMode) {
                                    editorRef?.let { editor -> content = editor.text.toString() }
                                }
                                dismissWithAnimation {
                                    onSave(
                                        snippet?.id ?: 0L,
                                        title,
                                        selectedCategory,
                                        content,
                                        isStarred,
                                        tags
                                    )
                                }
                            },
                            enabled = !isDismissing,
                            modifier = Modifier
                                .size(42.dp)
                                .then(
                                    if (hasUnsavedChanges) {
                                        Modifier
                                            .padding(3.dp)
                                            .clip(CircleShape)
                                            .background(chrome.accent.copy(alpha = 0.14f))
                                    } else Modifier
                                )
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("editor_save_btn")
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.Check,
                                contentDescription = "保存完成",
                                tint = if (hasUnsavedChanges) chrome.accent else chrome.secondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // 2. 类小米笔记纸面抬头：无边框大号标题 + 单行元信息条（时间 · 字数 · 语言下拉 · 标签）+ 极细分割线
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = {
                            title = it
                            hasUserEditedTitle = true
                        },
                        textStyle = TextStyle(
                            fontSize = 21.sp,
                            lineHeight = 27.sp,
                            fontWeight = FontWeight.Bold,
                            color = chrome.primaryText,
                            letterSpacing = (-0.3).sp
                        ),
                        maxLines = 2,
                        cursorBrush = SolidColor(chrome.accent),
                        decorationBox = { innerTextField ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (title.isEmpty()) {
                                    Text(
                                        text = "标题",
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = chrome.placeholderText
                                    )
                                }
                                innerTextField()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("editor_title_input")
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    val displayTimestamp = remember(snippet?.updatedAt) {
                        val ts = snippet?.updatedAt ?: System.currentTimeMillis()
                        formatSnippetDate(ts).ifBlank { "刚刚" }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "$displayTimestamp  ·  $charCount 字",
                            style = TextStyle(
                                fontSize = 12.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = chrome.mutedText
                        )

                        Text(
                            text = "·",
                            fontSize = 12.sp,
                            color = chrome.placeholderText
                        )

                        // 轻量化可点击语言胶囊（浅强调底色，点击热区与层级更清楚）
                        Box {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(chrome.accent.copy(alpha = 0.10f))
                                    .bouncyClickable(
                                        scaleDown = 0.95f,
                                        hapticStyle = HapticStyle.TICK,
                                        onClick = {
                                            haptics.tick()
                                            isLanguageMenuExpanded = true
                                        }
                                    )
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                                    .testTag("btn_language_dropdown")
                            ) {
                                Text(
                                    text = selectedCategory,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = chrome.accent
                                )
                                Icon(
                                    imageVector = AppIcons.Action.ArrowDown,
                                    contentDescription = "选择语言",
                                    tint = chrome.accent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = isLanguageMenuExpanded,
                                onDismissRequest = { isLanguageMenuExpanded = false },
                                modifier = Modifier
                                    .background(MaterialTheme.colorScheme.surface)
                                    .heightIn(max = 320.dp)
                            ) {
                                CodeLanguage.entries.forEach { lang ->
                                    val isSelected = selectedCategory.equals(lang.displayName, ignoreCase = true)
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = lang.displayName,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) menuPrimaryColor else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        trailingIcon = if (isSelected) {
                                            {
                                                Icon(
                                                    imageVector = AppIcons.Action.Check,
                                                    contentDescription = null,
                                                    tint = menuPrimaryColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        } else null,
                                        onClick = {
                                            haptics.confirm()
                                            val oldCategory = selectedCategory
                                            val newCategory = lang.displayName
                                            selectedCategory = newCategory
                                            isLanguageMenuExpanded = false

                                            val isNewSnippet = snippet == null || snippet.id == 0L
                                            val isDefaultTitle = !hasUserEditedTitle && (
                                                title.isBlank() ||
                                                    title == initialTitle ||
                                                    title.startsWith("${oldCategory}_", ignoreCase = true) ||
                                                    title.equals(oldCategory, ignoreCase = true)
                                                )
                                            if (isNewSnippet && isDefaultTitle) {
                                                val suffix = when {
                                                    title.startsWith("${oldCategory}_", ignoreCase = true) -> title.substringAfter("${oldCategory}_")
                                                    initialTitle.startsWith("${oldCategory}_", ignoreCase = true) -> initialTitle.substringAfter("${oldCategory}_")
                                                    else -> System.currentTimeMillis().toString().takeLast(4)
                                                }
                                                title = "${newCategory}_$suffix"
                                            }
                                        },
                                        modifier = Modifier.testTag("menu_lang_${lang.displayName.lowercase()}")
                                    )
                                }
                            }
                        }

                        if (tags.isNotBlank()) {
                            Text(
                                text = "#$tags",
                                fontSize = 11.5.sp,
                                color = chrome.accent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clip(RoundedCornerShape(6.dp))
                                    .bouncyClickable(
                                        scaleDown = 0.95f,
                                        hapticStyle = HapticStyle.TICK,
                                        onClick = {
                                            haptics.tick()
                                            tempTagsInput = tags
                                            isTagEditDialogOpen = true
                                        }
                                    )
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                                    .testTag("btn_tag_chip")
                            )
                        }
                    }

                    // 抬头与正文区的微分隔线：让标题栏与代码/笔记输入画卷边界分明
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 2.dp)
                            .height(0.6.dp)
                            .background(chrome.divider)
                    )

                    // Git 冲突温和提示条（直达冲突裁决弹窗）
                    if (snippet?.gitSyncStatus == "CONFLICT" && onOpenConflict != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = BrandAmber.copy(alpha = 0.14f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .bouncyClickable(
                                    scaleDown = 0.98f,
                                    hapticStyle = HapticStyle.CONFIRM,
                                    onClick = { onOpenConflict(snippet) }
                                )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = AppIcons.State.Warning,
                                    contentDescription = null,
                                    tint = BrandAmber,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "检测到远端版本冲突 · 点击对比并裁决",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = BrandAmber
                                )
                            }
                        }
                    }
                }

                // 步骤五：核心代码编辑器画卷（通过 weight(1f) 撑满全部纵向可视空间）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (isPreviewSupported && isEditorPreviewMode) {
                        // 模式 A：富文本 / Markdown / HTML 离线沙箱安全预览
                        HtmlPreviewView(
                            htmlContent = content,
                            contentType = if (isMarkdownSnippet) PreviewContentType.MARKDOWN else PreviewContentType.HTML,
                            // 浅色下通体纯白纸面，暗色下贴合 OLED 纯黑关断像素
                            previewBg = if (effectiveThemeType == CodeThemeType.CLEAN_LIGHT) PreviewBackground.LIGHT else PreviewBackground.OLED_BLACK,
                            modifier = Modifier.fillMaxSize(),
                            // 实时任务列表复选框双向回写：勾选/取消勾选时自动同步更新源码文本与底层编辑器缓冲区
                            onTaskToggle = { lineIndex, isChecked ->
                                val updated = com.example.ui.markdown.MarkdownTaskHelper.toggleTaskAtLine(
                                    content = content,
                                    targetLineIndex = lineIndex,
                                    isChecked = isChecked
                                )
                                if (updated != content) {
                                    content = updated
                                    editorRef?.setText(updated)
                                }
                            }
                        )
                    } else {
                        // 模式 B：高性能原生代码编辑器（基于 Sora Editor 嵌入封装）
                        val codeLang = remember(selectedCategory) {
                            CodeLanguage.fromDisplayName(selectedCategory)
                        }
                        SoraCodeEditorView(
                            content = content,
                            language = codeLang,
                            themeType = themeType,
                            codeFont = codeFont,
                            isDarkTheme = isDark,
                            isReadOnly = false,
                            isWordWrap = isWordWrap,
                            whitespaceMode = whitespaceMode,
                            hasBorder = false,
                            hasRoundedCorners = false,
                            // 用户键入变动回调：实时更新 Compose 状态机
                            onContentChange = { newContent ->
                                content = newContent
                            },
                            // 编辑器生命周期就绪回调：捕获底层原生 View 句柄用于高级操作
                            onEditorReady = { editor ->
                                editorRef = editor
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                        // 正文为空时显示极轻的引导占位提示（透传触摸事件，不阻挡 Sora Editor 落焦输入）
                        if (content.isEmpty()) {
                            Text(
                                text = "输入正文或代码…",
                                color = chrome.placeholderText,
                                fontSize = 14.sp,
                                modifier = Modifier.padding(start = 52.dp, top = 6.dp)
                            )
                        }
                    }
                }

                // 步骤六与七：移动端快捷输入辅助符号条 + 实时状态信息行 + 全面屏手势小白条安全底座（统一 Dock 封装）
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = chrome.background,
                    contentColor = chrome.primaryText
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // 仅在编辑态且软键盘弹出时展示符号辅助栏；收起键盘或预览时还回整屏留白
                        AnimatedVisibility(
                            visible = !isEditorPreviewMode && isKeyboardVisible,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            // 快捷辅助符号栏：支持撤销、重做、收起键盘与各语言高频符号输入
                            CodeSymbolAccessoryBar(
                                category = selectedCategory,
                                chrome = chrome,
                                // 插入符号回调：优先通过 Sora CodeEditor 插入光标处，降级为末尾追加
                                onInsertSymbol = { sym ->
                                    haptics.tick()
                                    editorRef?.let { ed ->
                                        try {
                                            ed.insertText(sym, sym.length)
                                        } catch (_: Exception) {
                                            content += sym
                                        }
                                    } ?: run {
                                        content += sym
                                    }
                                },
                                // 撤销 Undo 操作
                                onUndo = {
                                    haptics.tick()
                                    try {
                                        if (editorRef?.canUndo() == true) {
                                            editorRef?.undo()
                                        } else {
                                            showFeedback("已无更早撤销历史")
                                        }
                                    } catch (_: Exception) {}
                                },
                                // 重做 Redo 操作
                                onRedo = {
                                    haptics.tick()
                                    try {
                                        if (editorRef?.canRedo() == true) {
                                            editorRef?.redo()
                                        } else {
                                            showFeedback("已无重做历史")
                                        }
                                    } catch (_: Exception) {}
                                },
                                // 主动收起软键盘
                                onHideKeyboard = {
                                    haptics.tick()
                                    keyboardController?.hide()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(chrome.barBg)
                                    .padding(vertical = 4.dp)
                            )
                        }

                        // 步骤七：收起键盘时保留一行高可读状态提示（顶部辅以 0.6dp 极细分割线区分正文与底座）
                        if (!isKeyboardVisible) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(0.6.dp)
                                    .background(chrome.divider)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(chrome.background)
                                    .padding(horizontal = 20.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$charCount 字 · $lineCount 行 · $byteCount B",
                                    style = TextStyle(
                                        fontSize = 11.5.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = chrome.mutedText
                                )
                                Text(
                                    text = selectedCategory,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = chrome.mutedText
                                )
                            }
                        }

                        // 步骤八：全面屏手势横条沉浸底座（仅在键盘收起时垫高 20dp，小白条悬浮于此，防止遮挡）
                        if (gestureBottomPadding > 0.dp) {
                            Spacer(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(gestureBottomPadding)
                                    .background(chrome.background)
                            )
                        }
                    }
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
            initialIsPreview = isPreviewSupported,
            isWordWrap = isWordWrap,
            onToggleWordWrap = onToggleWordWrap,
            onDismiss = { isFullscreenPreviewOpen = false },
            onEdit = { isFullscreenPreviewOpen = false },
            onSave = { _, _, _, updated, _, _ ->
                content = updated
                editorRef?.setText(updated)
            },
            onToggleStar = { isStarred = !isStarred },
            onSyncGit = { },
            onToast = { msg -> showFeedback(msg) }
        )
    }

    // 🌟 AI 智能伴写悬浮微晶浮岛弹窗挂载 (复用提升到根级作用域的 aiViewModel，永不丢失会话上下文)
    if (isAiCopilotOpen) {
        val targetSnippetCode = remember(content, editorRef) {
            val ed = editorRef
            if (ed != null && ed.cursor.isSelected) {
                try {
                    val selText = ed.text.subSequence(ed.cursor.left, ed.cursor.right).toString()
                    if (selText.isNotBlank()) selText else content
                } catch (_: Exception) {
                    content
                }
            } else {
                content
            }
        }

        // 🌟 判定当前伴写上下文是局部选区还是整篇代码
        val isSelection = remember(editorRef, targetSnippetCode, content) {
            editorRef?.cursor?.isSelected == true && targetSnippetCode != content
        }
        // 🌟 提取当前代码文件名/片段标题
        val effectiveFileName = remember(title, snippet) {
            if (title.isNotBlank()) title else snippet?.title ?: "代码片段"
        }

        AiCopilotSheet(
            viewModel = aiViewModel,
            fileName = effectiveFileName,
            currentCode = targetSnippetCode,
            currentLanguage = selectedCategory,
            isSelection = isSelection,
            onDismiss = {
                isAiCopilotOpen = false
                isAiMinimized = false
            },
            onMinimize = {
                isAiCopilotOpen = false
                isAiMinimized = true
            },
            onInsertCode = { textToInsert ->
                editorRef?.let { ed ->
                    try {
                        ed.insertText(textToInsert, textToInsert.length)
                    } catch (_: Exception) {
                        content += "\n$textToInsert"
                    }
                } ?: run {
                    content += "\n$textToInsert"
                }
                showFeedback("已插入 AI 生成内容")
            },
            onReplaceCode = { newCode ->
                content = newCode
                editorRef?.setText(newCode)
            },
            onOpenSettings = {
                showFeedback("请前往「设置」页配置 AI 凭证")
            }
        )
    }
    } // 关闭 Column

    // 🌟 路线 2：微晶悬浮呼吸胶囊（当 AI 对话被最小化时，浮动在屏幕右下方）
    // 用户可在编辑器内自由滑动查看代码、验证改动；再次轻触瞬间满血恢复展开
    if (isAiMinimized && !isAiCopilotOpen) {
        AiCopilotMinimizedPill(
            viewModel = aiViewModel,
            onExpand = {
                isAiMinimized = false
                isAiCopilotOpen = true
            },
            onClose = {
                isAiMinimized = false
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 86.dp)
                .navigationBarsPadding()
                .imePadding()
        )
    }

    // 🌟 片段标签管理弹窗（所见即所得，支持自由编辑与一键清空）
    if (isTagEditDialogOpen) {
        AlertDialog(
            onDismissRequest = { isTagEditDialogOpen = false },
            title = {
                Text(
                    text = "片段标签管理",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "多个标签请使用逗号分隔；若需移除标签，清空输入框并保存即可。",
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = tempTagsInput,
                        onValueChange = { tempTagsInput = it },
                        placeholder = { Text("例如：CSS, 动画, 工具函数", fontSize = 13.sp) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = CardShapeMedium
                    )
                }
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        haptics.confirm()
                        tags = tempTagsInput.trim()
                        isTagEditDialogOpen = false
                        showFeedback(if (tags.isNotBlank()) "标签已更新" else "标签已清空")
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("保存", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        haptics.tick()
                        tempTagsInput = ""
                    }
                ) {
                    Text("清空", fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                }
            },
            containerColor = if (isAppDarkTheme) HyperNoteSurfaceDark else HyperNoteSurfaceLight,
            textContentColor = MaterialTheme.colorScheme.onSurface,
            shape = RoundedCornerShape(24.dp)
        )
    }
    } // 关闭 Box
}

/**
 * 全屏编辑页自洽界面色盘
 * 与编辑画布真实明暗（[CodeThemeType] + 宿主深浅）绑定，确保顶栏、标题、元信息、分割线与键盘符号栏对比度始终清晰一致
 */
@Immutable
data class EditorChromePalette(
    val background: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val placeholderText: Color,
    val divider: Color,
    val pillBg: Color,
    val pillBorder: Color,
    val barBg: Color,
    val keyBg: Color,
    val keyBorder: Color,
    val accent: Color
)

/**
 * 编程快捷辅助键盘栏 (CodeSymbolAccessoryBar)
 *
 * 【移动端输入痛点与硬件协同设计】
 * 1. 移动端软键盘输入大括号 {}、方括号 []、反引号 `、lambda 箭头 ->、分号 ; 极为繁琐且容易输错；
 * 2. 本组件针对当前编辑的语言上下文，智能动态派发该语言最核心的高频语法符号列表；
 * 3. 敲击每个符号按键触发 selectionTick 清脆微动机械触感，带来如客制化机械键盘般的击键确认感。
 *
 * @param onInsertSymbol 插入符号文本回调
 * @param onUndo 触发撤销操作回调
 * @param onRedo 触发重做操作回调
 * @param onHideKeyboard 主动收起输入法软键盘回调
 * @param category 当前代码片段的语法分类（如 kotlin、python、markdown 等）
 * @param chrome 编辑页自洽视觉色盘，传入时按编辑画布明暗独立着色，默认沿用宿主主题
 * @param modifier 外部布局修饰符
 */
@Composable
fun CodeSymbolAccessoryBar(
    onInsertSymbol: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHideKeyboard: () -> Unit,
    category: String = "",
    chrome: EditorChromePalette? = null,
    modifier: Modifier = Modifier
) {
    // 注入触觉反馈调度器
    val haptics = rememberAppHaptics()
    // 智能符号表推导：根据语法语言定制符号流
    val symbols = remember(category) {
        val cat = category.trim().lowercase()
        when {
            // Markdown / 文档标记：标题井号、粗体、代码块、任务复选框、引用与超链接
            cat.contains("markdown") || cat == "md" -> {
                listOf("#", "##", "**", "`", "```", "- [ ] ", "> ", "|", "-", "1. ", "[]()", "![]()", "*", "---")
            }
            // Python：冒号、函数定义 def、类引用 self.、常用操作符与缩进 Tab
            cat.contains("python") || cat == "py" -> {
                listOf(":", "def ", "self.", "in ", "==", "!=", "+=", "(", ")", "[", "]", "{", "}", "\"", "'", "->", "_", "Tab")
            }
            // 🌟 JavaScript / TypeScript：必须优先于包含 "java" 的分支匹配，防止 "javascript" 错误截胡！
            // 专属符号：const、let、function 声明、ES6 箭头、严格全等、解构、反引号模板字符串与 Tab
            cat.contains("javascript") || cat.contains("typescript") || cat == "js" || cat == "ts" -> {
                listOf("const ", "let ", "function ", "=>", "===", "!==", "{", "}", "(", ")", "[", "]", ";", "`", "\"", "'", "$", "Tab")
            }
            // 🌟 Kotlin：现代移动端声明关键字（val/var）、fun 函数定义、空安全 ?. 与 Elvis ?: 操作符、方法引用 ::
            cat.contains("kotlin") || cat == "kt" -> {
                listOf("val ", "var ", "fun ", "?. ", "?:", "::", "->", "{", "}", "(", ")", "[", "]", ";", "=", "\"", "'", "$", "Tab")
            }
            // 🌟 Java：面向对象强类型经典语法（访问修饰符 public/private、类关键字 class、构造 new、返回与数据类型、注解 @ 与分号）
            cat == "java" -> {
                listOf("public ", "private ", "class ", "new ", "void ", "return ", "String ", "@", "->", ";", "{", "}", "(", ")", "[", "]", "=", "\"", "Tab")
            }
            // Rust：所有权修饰 let mut、生命周期、路径限定 :: 与引用 &
            cat.contains("rust") || cat == "rs" -> {
                listOf("fn ", "let mut ", "->", "=>", "::", "{", "}", "(", ")", "&", "*", ";", "_", "Tab")
            }
            // Go：短变量声明 :=、错误断言与并发通道
            cat.contains("go") || cat.contains("golang") -> {
                listOf("func ", ":=", "err != nil", "return ", "{", "}", "(", ")", "[", "]", "*", "&", ";", "Tab")
            }
            else -> {
                listOf("Tab", "{", "}", "(", ")", "[", "]", "<", ">", "=", "\"", "'", ":", ";", "/", "\\", "_", "!", "?", "#", "$", "%", "&", "|", "+", "-", "*", "`")
            }
        }
    }

    val keyBgColor = chrome?.keyBg ?: MaterialTheme.colorScheme.surface
    val keyBorderColor = chrome?.keyBorder ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
    val keyPrimaryTint = chrome?.primaryText ?: MaterialTheme.colorScheme.onSurface
    val keySecondaryTint = chrome?.secondaryText ?: MaterialTheme.colorScheme.onSurfaceVariant
    val dividerLineColor = chrome?.divider ?: MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)

    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 撤销 Undo
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = keyBgColor,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(0.6.dp, keyBorderColor, RoundedCornerShape(8.dp))
                .clickable {
                    haptics.lightImpact()
                    onUndo()
                }
                .testTag("editor_bar_undo")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Editor.Undo,
                    contentDescription = "撤销",
                    modifier = Modifier.size(16.dp),
                    tint = keyPrimaryTint
                )
            }
        }

        // 工具按键 2：重做 Redo 历史操作
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = keyBgColor,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(0.6.dp, keyBorderColor, RoundedCornerShape(8.dp))
                .clickable {
                    // 轻触震动反馈
                    haptics.lightImpact()
                    onRedo()
                }
                .testTag("editor_bar_redo")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Editor.Redo,
                    contentDescription = "重做",
                    modifier = Modifier.size(16.dp),
                    tint = keyPrimaryTint
                )
            }
        }

        // 工具按键 3：主动隐藏收起系统软键盘（释放下方视野便于沉浸阅读）
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = keyBgColor,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .border(0.6.dp, keyBorderColor, RoundedCornerShape(8.dp))
                .clickable {
                    // 微触感震动反馈
                    haptics.subtle()
                    onHideKeyboard()
                }
                .testTag("editor_bar_hide_kbd")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = AppIcons.Editor.HideKeyboard.outlined,
                    contentDescription = "收起键盘",
                    modifier = Modifier.size(16.dp),
                    tint = keySecondaryTint
                )
            }
        }

        // 竖向视觉分割微线：区分操作控制类按钮与符号插入类按钮
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(18.dp)
                .background(dividerLineColor)
        )

        // 动态语法符号流水按钮组（敲击伴随清脆微动机械触感，如客制化机械键盘青轴回弹）
        symbols.forEach { sym ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = keyBgColor,
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .border(0.6.dp, keyBorderColor, RoundedCornerShape(8.dp))
                    .clickable {
                        // 触发高频机械打字清脆刻度微震 selectionTick
                        haptics.selectionTick()
                        // 针对 Tab 特殊键自动展开为 4 个空格，保持统一的代码规范缩进
                        if (sym == "Tab") {
                            onInsertSymbol("    ")
                        } else {
                            onInsertSymbol(sym)
                        }
                    }
                    .testTag("editor_sym_$sym")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = if (sym.length > 1) 9.dp else 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = sym,
                        fontSize = 13.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        color = keyPrimaryTint
                    )
                }
            }
        }
        Spacer(modifier = Modifier.width(6.dp))
    }
}
