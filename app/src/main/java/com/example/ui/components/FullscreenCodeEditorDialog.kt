package com.example.ui.components

import android.content.Context
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.WrapText
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import android.graphics.Rect
import android.view.View
import android.view.ViewTreeObserver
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import com.example.data.model.SnippetEntity
import com.example.ui.syntax.CodeFormatter
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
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
@Composable
fun FullscreenCodeEditorDialog(
    snippet: SnippetEntity?,
    themeType: CodeThemeType,
    localFolderName: String? = null,
    onDismiss: () -> Unit,
    onSave: (id: Long, title: String, category: String, content: String, isStarred: Boolean, tags: String) -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val keyboardController = LocalSoftwareKeyboardController.current
    val themeColors = remember(themeType) { CodeThemes.getTheme(themeType) }

    var title by remember(snippet) { mutableStateOf(snippet?.title ?: "") }
    var selectedCategory by remember(snippet) { mutableStateOf(snippet?.category ?: "Markdown") }
    var content by remember(snippet) { mutableStateOf(snippet?.content ?: "") }
    var isStarred by remember(snippet) { mutableStateOf(snippet?.isStarred ?: false) }
    var tags by remember(snippet) { mutableStateOf(snippet?.tags ?: "") }

    var isWordWrap by remember { mutableStateOf(false) }
    var isEditorPreviewMode by remember(selectedCategory) { mutableStateOf(false) }
    var isFullscreenPreviewOpen by remember { mutableStateOf(false) }
    var editorRef by remember { mutableStateOf<CodeEditor?>(null) }
    var isLanguageMenuExpanded by remember { mutableStateOf(false) }

    val isMarkdownSnippet = remember(selectedCategory) {
        selectedCategory.equals("Markdown", ignoreCase = true)
    }

    val isHtmlSnippet = remember(selectedCategory, content) {
        selectedCategory.equals("HTML", ignoreCase = true) ||
            content.contains("<html", ignoreCase = true) ||
            content.contains("<!DOCTYPE", ignoreCase = true) ||
            content.contains("<div", ignoreCase = true)
    }

    val isPreviewSupported = isHtmlSnippet || isMarkdownSnippet

    val lineCount = remember(content) { content.split("\n").size }
    val charCount = remember(content) { content.length }
    val byteCount = remember(content) { content.toByteArray(Charsets.UTF_8).size }

    // 针对小米全面屏手势与软键盘动态测量的真实 Insets 状态
    val density = LocalDensity.current
    var imeBottomInsetDp by remember { mutableStateOf(0.dp) }
    var navBottomInsetDp by remember { mutableStateOf(0.dp) }

    BackHandler {
        onDismiss()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val view = LocalView.current
        DisposableEffect(view, themeType) {
            var parent = view.parent
            var insetsControllerRef: WindowInsetsControllerCompat? = null
            var layoutListenerRef: ViewTreeObserver.OnGlobalLayoutListener? = null
            var targetDecorView: View? = null

            while (parent != null) {
                if (parent is DialogWindowProvider) {
                    val window = parent.window
                    val decorView = window.decorView
                    targetDecorView = decorView

                    window.setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    window.setDimAmount(0f)
                    window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    @Suppress("DEPRECATION")
                    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING)
                    @Suppress("DEPRECATION")
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT

                    // 针对小米17（HyperOS 3）系统状态栏正常常驻显示，适配亮暗主题与打孔屏
                    val insetsController = WindowCompat.getInsetsController(window, decorView)
                    insetsControllerRef = insetsController
                    val isDark = (themeType != CodeThemeType.CLEAN_LIGHT)
                    insetsController.isAppearanceLightStatusBars = !isDark
                    insetsController.isAppearanceLightNavigationBars = !isDark

                    // 正常显示系统状态栏（时间、电量、网络），消除顶部留白空悬
                    insetsController.show(WindowInsetsCompat.Type.statusBars())

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        window.attributes = window.attributes.apply {
                            layoutInDisplayCutoutMode =
                                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        }
                    }

                    // 实时双轨精准监听软键盘与系统手势导航条高度
                    fun updateInsets() {
                        val rootInsets = ViewCompat.getRootWindowInsets(decorView)
                        val imePx = rootInsets?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
                        val navPx = rootInsets?.getInsets(WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
                        if (imePx > 0) {
                            imeBottomInsetDp = with(density) { imePx.toDp() }
                        } else {
                            val rect = Rect()
                            decorView.getWindowVisibleDisplayFrame(rect)
                            val heightDiff = decorView.rootView.height - rect.bottom
                            val heightDiffDp = with(density) { heightDiff.toDp() }
                            imeBottomInsetDp = if (heightDiffDp > 100.dp) heightDiffDp else 0.dp
                        }
                        if (navPx > 0) {
                            navBottomInsetDp = with(density) { navPx.toDp() }
                        }
                    }

                    ViewCompat.setOnApplyWindowInsetsListener(decorView) { _, insets ->
                        val imePx = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
                        val navPx = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
                        imeBottomInsetDp = with(density) { imePx.toDp() }
                        if (navPx > 0) {
                            navBottomInsetDp = with(density) { navPx.toDp() }
                        }
                        insets
                    }

                    val layoutListener = ViewTreeObserver.OnGlobalLayoutListener {
                        updateInsets()
                    }
                    layoutListenerRef = layoutListener
                    decorView.viewTreeObserver.addOnGlobalLayoutListener(layoutListener)
                    updateInsets()
                    break
                }
                parent = parent.parent
            }
            onDispose {
                insetsControllerRef?.show(WindowInsetsCompat.Type.statusBars())
                layoutListenerRef?.let { listener ->
                    targetDecorView?.viewTreeObserver?.removeOnGlobalLayoutListener(listener)
                }
            }
        }

        // 键盘收起时：保底留出 20.dp 全面屏手势小白条专属沉浸底座，彻底托起按键与状态行；
        // 键盘弹起时：手势小白条已被软键盘覆盖，底座高度归 0，符号栏严丝合缝紧贴键盘顶沿。
        val isKeyboardVisible = imeBottomInsetDp > 0.dp
        val gestureBottomPadding = if (isKeyboardVisible) 0.dp else maxOf(navBottomInsetDp, 20.dp)

        // 沉浸式根容器：100% 充满全屏窗口，完全涂覆 surface 背景色，彻底杜绝顶部状态栏区域透出底层主界面
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.statusBars.union(WindowInsets.displayCutout)
                    )
                    .padding(bottom = imeBottomInsetDp)
            ) {
                // 1. 顶部操作栏（精简且功能完备：返回/保存/格式化/折行/预览）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                onDismiss()
                            },
                            modifier = Modifier
                                .size(36.dp)
                                .bouncyPress(scaleDown = 0.88f)
                                .testTag("editor_cancel_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))

                        Text(
                            text = if (snippet?.id != null && snippet.id > 0) "编辑代码" else "新建代码",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    // 右侧工具快捷键组
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // 代码自动折行开关
                        IconButton(
                            onClick = {
                                haptics.tick()
                                isWordWrap = !isWordWrap
                                Toast.makeText(
                                    context,
                                    if (isWordWrap) "已开启自动折行" else "已开启横向滚动",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .bouncyPress(scaleDown = 0.86f)
                                .testTag("editor_btn_word_wrap")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.WrapText,
                                contentDescription = "折行切换",
                                tint = if (isWordWrap) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // 一键代码格式化美化
                        IconButton(
                            onClick = {
                                haptics.confirm()
                                val targetLang = CodeLanguage.fromDisplayName(selectedCategory)
                                val formatted = CodeFormatter.format(content, targetLang)
                                content = formatted
                                Toast.makeText(context, "✨ 代码已格式化排版", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .bouncyPress(scaleDown = 0.86f)
                                .testTag("editor_btn_format")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoFixHigh,
                                contentDescription = "代码排版",
                                tint = BrandBlue,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // 全屏预览
                        IconButton(
                            onClick = {
                                haptics.tick()
                                isFullscreenPreviewOpen = true
                            },
                            modifier = Modifier
                                .size(34.dp)
                                .bouncyPress(scaleDown = 0.86f)
                                .testTag("editor_btn_fullscreen")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Fullscreen,
                                contentDescription = "全屏预览",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // 保存主操作按钮
                        FilledTonalButton(
                            onClick = {
                                haptics.success()
                                onSave(
                                    snippet?.id ?: 0L,
                                    title,
                                    selectedCategory,
                                    content,
                                    isStarred,
                                    tags
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = BrandBlue,
                                contentColor = Color.White
                            ),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .bouncyPress(scaleDown = 0.92f)
                                .testTag("editor_save_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Done,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("保存", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 2. 标题输入与元数据栏（标题 + 紧凑微晶语言下拉胶囊 + 星标收藏）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        textStyle = TextStyle(
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        singleLine = true,
                        cursorBrush = SolidColor(BrandBlue),
                        decorationBox = { innerTextField ->
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (title.isEmpty()) {
                                    Text(
                                        text = "片段名称...",
                                        fontSize = 15.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                }
                                innerTextField()
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("editor_title_input")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // 紧凑型微晶语言下拉胶囊（收纳低频语言切换，彻底腾出纵向宝贵代码编辑空间）
                    Box {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .bouncyClickable(
                                    scaleDown = 0.94f,
                                    hapticStyle = HapticStyle.TICK,
                                    onClick = {
                                        haptics.tick()
                                        isLanguageMenuExpanded = true
                                    }
                                )
                                .testTag("btn_language_dropdown")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = selectedCategory,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.width(2.dp))
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = "选择语言",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        // 下拉语言选择菜单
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
                                            color = if (isSelected) BrandBlue else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = BrandBlue,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        haptics.confirm()
                                        selectedCategory = lang.displayName
                                        if (content.isBlank() || content == CodeLanguage.fromDisplayName(selectedCategory).defaultTemplate) {
                                            content = lang.defaultTemplate
                                        }
                                        isLanguageMenuExpanded = false
                                    },
                                    modifier = Modifier.testTag("menu_lang_${lang.displayName.lowercase()}")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    IconButton(
                        onClick = {
                            haptics.confirm()
                            isStarred = !isStarred
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .bouncyPress(scaleDown = 0.86f)
                    ) {
                        Icon(
                            imageVector = if (isStarred) Icons.Default.Star else Icons.Default.StarBorder,
                            contentDescription = "Star",
                            tint = if (isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 目标存储位置提示（若选定了本地磁盘仓库或当前文件来源于本地磁盘）
                val currentStorageSource = snippet?.storageSource ?: if (!localFolderName.isNullOrBlank()) "LOCAL_DISK" else "INTERNAL"
                if (currentStorageSource == "LOCAL_DISK" || !localFolderName.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Folder,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        val storageText = if (snippet?.localFileName != null) {
                            "本地磁盘文件: ${localFolderName ?: "本地仓库"}/${snippet.localFileName}"
                        } else if (!localFolderName.isNullOrBlank()) {
                            "新文件将保存至本地磁盘: $localFolderName"
                        } else {
                            "已关联手机本地磁盘"
                        }
                        Text(
                            text = storageText,
                            fontSize = 11.sp,
                            color = BrandBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 4. HTML / Markdown 实时预览 Tab 分段选择器（遵循 Xiaomi 17 物理动量规范，纯 graphicsLayer 驱动弹簧滑块）
                if (isPreviewSupported) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                            .padding(2.5.dp)
                    ) {
                        val tabWidth = maxWidth / 2
                        val targetIndex = if (isEditorPreviewMode) 1f else 0f
                        // 物理弹簧阻尼：dampingRatio = 0.8f, stiffness = 400f
                        val indicatorProgress by animateFloatAsState(
                            targetValue = targetIndex,
                            animationSpec = spring(
                                dampingRatio = 0.8f,
                                stiffness = 400f
                            ),
                            label = "SegmentedIndicatorProgress"
                        )

                        // 物理滑动指示器滑块：使用 graphicsLayer 纯 GPU 位移，杜绝 Measure/Layout 额外重组开销
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surface,
                            shadowElevation = 1.5.dp,
                            modifier = Modifier
                                .width(tabWidth)
                                .height(32.dp)
                                .graphicsLayer {
                                    translationX = indicatorProgress * size.width
                                }
                        ) {}

                        // 上层交互与文字内容（结合触感反馈与微动弹簧）
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Tab 1: 编写源码
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .bouncyClickable(
                                        scaleDown = 0.96f,
                                        hapticStyle = HapticStyle.TICK,
                                        onClick = {
                                            if (isEditorPreviewMode) {
                                                haptics.tick()
                                                isEditorPreviewMode = false
                                            }
                                        }
                                    )
                                    .testTag("tab_editor_code"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Code,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (!isEditorPreviewMode) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "编写源码",
                                        fontSize = 11.5.sp,
                                        fontWeight = if (!isEditorPreviewMode) FontWeight.Bold else FontWeight.Normal,
                                        color = if (!isEditorPreviewMode) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // Tab 2: 渲染预览
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(8.dp))
                                    .bouncyClickable(
                                        scaleDown = 0.96f,
                                        hapticStyle = HapticStyle.TICK,
                                        onClick = {
                                            if (!isEditorPreviewMode) {
                                                haptics.tick()
                                                isEditorPreviewMode = true
                                            }
                                        }
                                    )
                                    .testTag("tab_editor_preview"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Preview,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (isEditorPreviewMode) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isMarkdownSnippet) "Markdown 渲染" else "实时网页预览",
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isEditorPreviewMode) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isEditorPreviewMode) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. 核心代码编辑器画卷（占满全部垂直剩余空间）
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    if (isPreviewSupported && isEditorPreviewMode) {
                        HtmlPreviewView(
                            htmlContent = content,
                            contentType = if (isMarkdownSnippet) PreviewContentType.MARKDOWN else PreviewContentType.HTML,
                            previewBg = if (themeType == CodeThemeType.CLEAN_LIGHT) PreviewBackground.LIGHT else PreviewBackground.OLED_BLACK,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        val codeLang = remember(selectedCategory) {
                            CodeLanguage.fromDisplayName(selectedCategory)
                        }
                        SoraCodeEditorView(
                            content = content,
                            language = codeLang,
                            themeType = themeType,
                            isDarkTheme = themeType != CodeThemeType.CLEAN_LIGHT,
                            isReadOnly = false,
                            isWordWrap = isWordWrap,
                            hasBorder = false,
                            hasRoundedCorners = false,
                            onContentChange = { newContent ->
                                content = newContent
                            },
                            onEditorReady = { editor ->
                                editorRef = editor
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // 6 & 7. 移动端快捷输入辅助符号条 + 状态信息行 + 全面屏手势安全底座（统一 Dock 封装）
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // 仅在非渲染模式（编写源码模式）展示快捷输入辅助符号条；渲染只读模式下平滑折叠，杜绝误触与内容篡改
                        AnimatedVisibility(
                            visible = !isEditorPreviewMode,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            CodeSymbolAccessoryBar(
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
                                onUndo = {
                                    haptics.tick()
                                    try {
                                        if (editorRef?.canUndo() == true) {
                                            editorRef?.undo()
                                        } else {
                                            Toast.makeText(context, "已无更早撤销历史", Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (_: Exception) {}
                                },
                                onRedo = {
                                    haptics.tick()
                                    try {
                                        if (editorRef?.canRedo() == true) {
                                            editorRef?.redo()
                                        } else {
                                            Toast.makeText(context, "已无重做历史", Toast.LENGTH_SHORT).show()
                                        }
                                    } catch (_: Exception) {}
                                },
                                onHideKeyboard = {
                                    haptics.tick()
                                    keyboardController?.hide()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .padding(vertical = 4.dp)
                            )
                        }

                        // 7. 状态信息行（字符统计 / 编码）
                        // 左右边距 18dp 防窄边框误触，垂直匀称居中呈现于手势小白条上方
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(horizontal = 18.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$charCount 字符 · $lineCount 行 · $byteCount 字节",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "UTF-8 · $selectedCategory",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // 8. 全面屏手势横条沉浸底座（仅在键盘收起时垫高 20dp，手势小白条安坐于此，绝不遮挡按键与状态）
                        if (gestureBottomPadding > 0.dp) {
                            Spacer(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(gestureBottomPadding)
                                    .background(MaterialTheme.colorScheme.surface)
                            )
                        }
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
            onDismiss = { isFullscreenPreviewOpen = false },
            onEdit = { isFullscreenPreviewOpen = false },
            onToggleStar = { isStarred = !isStarred },
            onSyncGit = { },
            onToast = { }
        )
    }
}

/**
 * 编程快捷辅助键盘栏：针对小米等移动设备输入长括号、冒号、分号等难找符号的专属提效工具条
 */
@Composable
fun CodeSymbolAccessoryBar(
    onInsertSymbol: (String) -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onHideKeyboard: () -> Unit,
    modifier: Modifier = Modifier
) {
    val symbols = remember {
        listOf("Tab", "{", "}", "(", ")", "[", "]", "<", ">", "=", "\"", "'", ":", ";", "/", "\\", "_", "!", "?", "#", "$", "%", "&", "|", "+", "-", "*", "`")
    }

    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 撤销 Undo
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onUndo() }
                .testTag("editor_bar_undo")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Undo,
                    contentDescription = "撤销",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 重做 Redo
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onRedo() }
                .testTag("editor_bar_redo")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Redo,
                    contentDescription = "重做",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        // 收起键盘
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable { onHideKeyboard() }
                .testTag("editor_bar_hide_kbd")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.KeyboardHide,
                    contentDescription = "收起键盘",
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 分隔微线
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(18.dp)
                .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        )

        // 常用编程符号列表
        symbols.forEach { sym ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable {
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
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
