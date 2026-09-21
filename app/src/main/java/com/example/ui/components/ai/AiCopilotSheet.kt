package com.example.ui.components.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.model.AiActionType
import com.example.data.model.AiMessage
import com.example.data.repository.AiActionRecommender
import com.example.ui.components.icon.AppIcons
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.util.HyperOsSpringSpecs
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import com.example.ui.viewmodel.AiAssistantViewModel
import com.example.ui.viewmodel.AiStreamState
import kotlinx.coroutines.launch

/**
 * =========================================================================================
 * 架构分层：UI 交互面板层 (Interactive UI Sheet Layer)
 * 模块定位：全屏代码编辑器「AI 智能伴写」多轮对话微晶悬浮浮岛 / 全屏巨幕面板
 *
 * 【Xiaomi 17 & HyperOS 软硬件调校与第二阶段架构要点】：
 * 1. 视界模式自由切换 (Floating Detached Island ↔ Fullscreen Viewer)：
 *    - 默认以微晶悬浮浮岛形态展示 (max 420dp 宽，max 580dp 高)；
 *    - 点击全屏按钮后，通过弹性弹簧动画平滑延展为全屏沉浸视窗，释放宽广的纵向与横向空间；
 *    - 严格避让状态栏前置挖孔与底部系统手势条 (WindowInsets.statusBarsPadding / navigationBars)。
 * 2. 多轮对话时间线架构 (Chat Bubble Stream)：
 *    - 使用 [LazyColumn] 渲染时间线，并严格指定 stable key (UUID)；
 *    - 用户消息靠右对齐展示胶囊徽章与追问文本；AI 回复靠左铺开；
 *    - 120Hz 极致性能保护铁律：流式打字机阶段气泡仅做等宽纯文本增量刷新，生成完毕后原地
 *      升格为 [MarkdownContent] 富文本与独立代码块操作面板 (CodeBlockPanel)。
 * 3. 启发式智能动作推荐引擎 (Rule-based Action Recommender)：
 *    - 基于当前上下文代码的语法特征动态计算 5 大快捷胶囊的推荐次序，首位胶囊附带高光标徽；
 *    - 用户一键即可触发针对性生成任务。
 * 4. 仿生触觉反馈体系 (CyberEngine Haptics)：
 *    - 进场退场、全屏切换、胶囊点击、流式完成及错误阻尼均精准绑定触感原语。
 * =========================================================================================
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiCopilotSheet(
    viewModel: AiAssistantViewModel,
    fileName: String = "",
    currentCode: String,
    currentLanguage: String,
    isSelection: Boolean = false,
    onDismiss: () -> Unit,
    onMinimize: (() -> Unit)? = null, // 🌟 收起为微晶悬浮胶囊回调 (保持流式生成不中断)
    onInsertCode: (code: String) -> Unit,
    onReplaceCode: (newCode: String) -> Unit,
    onOpenSettings: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    val coroutineScope = rememberCoroutineScope()

    val aiConfig by viewModel.aiConfigFlow.collectAsState()
    val streamState by viewModel.streamState.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()

    // 判断当前主题深浅色
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    // 🌟 全屏沉浸视窗状态（支持动态展开与收缩回标准抽屉）
    var isFullscreen by rememberSaveable { mutableStateOf(false) }

    // 自定义追问提示词输入状态
    var customInstruction by remember { mutableStateOf("") }

    // Diff 审查比对弹窗待审阅代码状态
    var codeForDiffReview by remember { mutableStateOf<String?>(null) }

    // 🌟 启发式规则智能动作推荐列表（代码或语言变动时重新计算）
    val recommendedActions = remember(currentCode, currentLanguage) {
        AiActionRecommender.getRecommendedActions(currentCode, currentLanguage)
    }

    // 主底板与代码容器背景色
    val surfaceBg = if (isDark) Color(0xFF0C111C) else Color(0xFFFFFFFF)
    val inputBg = if (isDark) Color(0xFF131A26) else Color(0xFFF1F5F9)
    val codeBlockBg = if (isDark) Color(0xFF070B12) else Color(0xFFF8FAFC)
    // 标准 M3 SheetState
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )

    // 平滑关闭逻辑 (主动停止后台流式生成)
    val dismissWithAnimation: () -> Unit = {
        coroutineScope.launch {
            viewModel.stopStreaming()
            try {
                sheetState.hide()
            } finally {
                onDismiss()
            }
        }
    }

    // 🌟 平滑收起为微晶胶囊逻辑 (注意：保持后台流式生成不中断！)
    val minimizeWithAnimation: () -> Unit = {
        if (isFullscreen) {
            isFullscreen = false
            onMinimize?.invoke()
        } else {
            coroutineScope.launch {
                try {
                    sheetState.hide()
                } finally {
                    onMinimize?.invoke()
                }
            }
        }
    }

    // 拦截物理返回键与手势返回
    BackHandler(enabled = true) {
        if (isFullscreen) {
            // 全屏状态下优先退回标准抽屉模式
            haptics.tick()
            isFullscreen = false
        } else {
            dismissWithAnimation()
        }
    }

    // 🌟 双视窗解耦架构（根除 M3 AnchoredDraggable 尺寸突变崩溃）：
    // 1. 全屏沉浸模式由全屏 Dialog 承载，拥有独立 Window，不与 BottomSheet 手势产生冲突；
    // 2. 抽屉模式由标准 ModalBottomSheet 承载，尺寸稳定，永远不会丢失 Anchor。
    if (isFullscreen) {
        Dialog(
            onDismissRequest = {
                haptics.tick()
                isFullscreen = false
            },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            val view = LocalView.current

            // 🌟 核心自愈机制：穿透接管宿主 Dialog Window，铺满硬件视窗并消除黑色状态栏与遮罩
            DisposableEffect(view, isDark) {
                val window = findDialogWindow(view)
                if (window != null) {
                    val decorView = window.decorView

                    // 1. 穿透接管硬件窗口物理像素，彻底突破状态栏与导航栏限制，清除背景暗化与遮罩
                    window.setLayout(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    window.setDimAmount(0f)
                    window.setBackgroundDrawable(ColorDrawable(android.graphics.Color.TRANSPARENT))
                    @Suppress("DEPRECATION")
                    window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
                    @Suppress("DEPRECATION")
                    window.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
                    window.addFlags(
                        WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS or
                        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
                    )
                    WindowCompat.setDecorFitsSystemWindows(window, false)
                    @Suppress("DEPRECATION")
                    window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
                    @Suppress("DEPRECATION")
                    window.statusBarColor = android.graphics.Color.TRANSPARENT
                    @Suppress("DEPRECATION")
                    window.navigationBarColor = android.graphics.Color.TRANSPARENT

                    // 2. 状态栏与导航栏图标自适应浅色/暗色模式（彻底解决黑条与反色断层）
                    val insetsController = WindowCompat.getInsetsController(window, decorView)
                    insetsController.isAppearanceLightStatusBars = !isDark
                    insetsController.isAppearanceLightNavigationBars = !isDark

                    // 3. 突破前置挖孔屏限制（Display Cutout 允许覆盖刘海与微孔区域）
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val lp = window.attributes
                        lp.layoutInDisplayCutoutMode =
                            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                        window.attributes = lp
                    }
                }
                onDispose { }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(surfaceBg)
            ) {
                AiCopilotSheetContent(
                    isFullscreen = true,
                    onToggleFullscreen = {
                        haptics.tick()
                        isFullscreen = false
                    },
                    onDismiss = {
                        viewModel.stopStreaming()
                        onDismiss()
                    },
                    onMinimize = if (onMinimize != null) minimizeWithAnimation else null,
                    viewModel = viewModel,
                    fileName = fileName,
                    currentCode = currentCode,
                    currentLanguage = currentLanguage,
                    isSelection = isSelection,
                    customInstruction = customInstruction,
                    onCustomInstructionChange = { customInstruction = it },
                    onInsertCode = onInsertCode,
                    onOpenSettings = onOpenSettings,
                    onRequestDiffReview = { code -> codeForDiffReview = code }
                )
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            sheetState = sheetState,
            shape = RoundedCornerShape(
                topStart = 28.dp,
                topEnd = 28.dp,
                bottomStart = 0.dp,
                bottomEnd = 0.dp
            ),
            containerColor = surfaceBg,
            tonalElevation = 2.dp,
            scrimColor = if (isDark) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.35f),
            dragHandle = {
                // 统一微晶胶囊指示把手 (居中 38dp x 4.5dp，与 SettingsTab / SnippetActionSheet 规范一致)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp, bottom = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 38.dp, height = 4.5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
                    )
                }
            }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.85f)
            ) {
                AiCopilotSheetContent(
                    isFullscreen = false,
                    onToggleFullscreen = {
                        haptics.tick()
                        isFullscreen = true
                    },
                    onDismiss = dismissWithAnimation,
                    onMinimize = if (onMinimize != null) minimizeWithAnimation else null,
                    viewModel = viewModel,
                    fileName = fileName,
                    currentCode = currentCode,
                    currentLanguage = currentLanguage,
                    isSelection = isSelection,
                    customInstruction = customInstruction,
                    onCustomInstructionChange = { customInstruction = it },
                    onInsertCode = onInsertCode,
                    onOpenSettings = onOpenSettings,
                    onRequestDiffReview = { code -> codeForDiffReview = code }
                )
            }
        }
    }

    // 联动触发 Diff 审查比对弹窗
    codeForDiffReview?.let { optimizedCode ->
        AiDiffReviewDialog(
            originalCode = currentCode,
            aiOptimizedCode = optimizedCode,
            onDismiss = {
                codeForDiffReview = null
            },
            onApplyAccept = { accepted ->
                codeForDiffReview = null
                onReplaceCode(accepted)
                if (isFullscreen) {
                    onDismiss()
                } else {
                    dismissWithAnimation()
                }
                Toast.makeText(context, "已成功采纳 AI 优化代码！", Toast.LENGTH_SHORT).show()
            }
        )
    }
}

/**
 * AI 智能伴写中枢核心展示与交互面板（支持抽屉与全屏沉浸自适应）
 */
@Composable
private fun AiCopilotSheetContent(
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onDismiss: () -> Unit,
    onMinimize: (() -> Unit)? = null, // 🌟 收起为微晶胶囊回调
    viewModel: AiAssistantViewModel,
    fileName: String,
    currentCode: String,
    currentLanguage: String,
    isSelection: Boolean,
    customInstruction: String,
    onCustomInstructionChange: (String) -> Unit,
    onInsertCode: (code: String) -> Unit,
    onOpenSettings: () -> Unit,
    onRequestDiffReview: (code: String) -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()

    val aiConfig by viewModel.aiConfigFlow.collectAsState()
    val streamState by viewModel.streamState.collectAsState()
    val chatMessages by viewModel.chatMessages.collectAsState()

    // 判断当前主题深浅色
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    // 🌟 启发式规则智能动作推荐列表（代码或语言变动时重新计算）
    val recommendedActions = remember(currentCode, currentLanguage) {
        AiActionRecommender.getRecommendedActions(currentCode, currentLanguage)
    }

    // 主底板与代码容器背景色
    val surfaceBg = if (isDark) Color(0xFF0C111C) else Color(0xFFFFFFFF)
    val inputBg = if (isDark) Color(0xFF131A26) else Color(0xFFF1F5F9)
    val codeBlockBg = if (isDark) Color(0xFF070B12) else Color(0xFFF8FAFC)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (isFullscreen) {
                    Modifier.statusBarsPadding()
                } else {
                    Modifier
                }
            )
    ) {
        // 1. 顶部专业微晶标题栏与视窗模式控制组 (全屏模式沉浸式 TopAppBar 呈现)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                if (isFullscreen) {
                    // 全屏沉浸模式：左侧显示返回浮岛按键
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onToggleFullscreen()
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .bouncyPress(scaleDown = 0.88f)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Back,
                            contentDescription = "返回抽屉",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                } else {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(BrandCyan.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Editor.Format.outlined,
                            contentDescription = null,
                            tint = BrandCyan,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(9.dp))
                }

                // 顶栏主信息区：左侧标题与精炼微晶标签，副标题展示精确文件与代码规模
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "AI 智能伴写",
                            fontSize = if (isFullscreen) 15.5.sp else 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        // 语言徽章（深浅自适应科技蓝）
                        Text(
                            text = currentLanguage,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = BrandBlue,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(BrandBlue.copy(alpha = 0.12f))
                                .padding(horizontal = 5.dp, vertical = 1.5.dp)
                        )
                        // 模型供应商微晶标徽（简洁单标，避免多重胶囊争抢视觉重心）
                        if (aiConfig.isReady) {
                            Spacer(modifier = Modifier.width(5.dp))
                            val cleanProvider = aiConfig.provider.displayName.substringBefore(" (")
                            Text(
                                text = cleanProvider,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = BrandCyan,
                                maxLines = 1,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(BrandCyan.copy(alpha = 0.10f))
                                    .padding(horizontal = 5.dp, vertical = 1.5.dp)
                            )
                        }
                    }

                    // 精炼副标题：清晰阐明「目标文件 · 选区/全文行数 · 字符规模」
                    val lineCount = remember(currentCode) { currentCode.lines().size }
                    val charCount = currentCode.length
                    val scopeInfo = if (isSelection) "选区 $lineCount 行" else "全文 $lineCount 行"
                    val displayFile = if (fileName.isNotBlank()) fileName else "当前代码"
                    Text(
                        text = if (aiConfig.isReady) "$displayFile · $scopeInfo · $charCount 字" else "未配置 API Key (点击前往设置)",
                        fontSize = 11.sp,
                        color = if (aiConfig.isReady) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f) else BrandAmber,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(enabled = !aiConfig.isReady) {
                            haptics.tick()
                            onDismiss()
                            onOpenSettings()
                        }
                    )
                }
            }

            // 右侧动作按钮组：清空对话、全屏切换与退出关闭
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // 清空当前多轮对话记录
                if (chatMessages.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            viewModel.clearConversation()
                            Toast.makeText(context, "已清空会话记录", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier
                            .size(30.dp)
                            .bouncyPress(scaleDown = 0.88f)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.DeleteSweep.outlined,
                            contentDescription = "清空对话",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // 🌟 收起为微晶悬浮胶囊 (保持后台流式生成持续进行)
                if (onMinimize != null) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            onMinimize()
                        },
                        modifier = Modifier
                            .size(30.dp)
                            .bouncyPress(scaleDown = 0.88f)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.ArrowDown,
                            contentDescription = "收起为悬浮胶囊",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }

                // 浮岛 ↔ 全屏视界切换
                IconButton(
                    onClick = {
                        haptics.tick()
                        onToggleFullscreen()
                    },
                    modifier = Modifier
                        .size(30.dp)
                        .bouncyPress(scaleDown = 0.88f)
                ) {
                    Icon(
                        imageVector = if (isFullscreen) AppIcons.Editor.FullscreenExit.outlined else AppIcons.Editor.Fullscreen.outlined,
                        contentDescription = if (isFullscreen) "还原为抽屉" else "全屏视界",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }

                // 关闭退出
                IconButton(
                    onClick = {
                        haptics.tick()
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(30.dp)
                        .bouncyPress(scaleDown = 0.88f)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Close,
                        contentDescription = "关闭",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. 核心中间展示视区：多轮对话时间线 (LazyColumn)
        val listState = rememberLazyListState()

        // 🌟 Xiaomi 17 120Hz 流式滚动性能调校：
        // 1. 当新气泡项挂载（size 变化）或生成完成状态突变时，触发一次平滑阻尼动画贴底；
        // 2. 在流式生成期间（字符 length 频繁递增），使用瞬时 scrollToItem 紧贴底部，
        //    彻底消灭每秒数十次 animateScrollToItem 引起的协程频繁打断与 Choreographer 掉帧。
        val lastAssistant = chatMessages.lastOrNull() as? AiMessage.Assistant
        val isLastStreaming = lastAssistant?.isStreaming == true
        val lastContentLength = lastAssistant?.content?.length ?: 0

        LaunchedEffect(chatMessages.size, isLastStreaming) {
            if (chatMessages.isNotEmpty()) {
                listState.animateScrollToItem(chatMessages.size - 1)
            }
        }

        LaunchedEffect(lastContentLength) {
            if (chatMessages.isNotEmpty() && isLastStreaming) {
                listState.scrollToItem(chatMessages.size - 1)
            }
        }

        val middleBoxModifier = if (isFullscreen) {
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 4.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(codeBlockBg)
                .border(
                    width = 1.dp,
                    color = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f),
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(horizontal = 10.dp, vertical = 8.dp)
        }

        Box(
            modifier = middleBoxModifier,
            contentAlignment = Alignment.Center
        ) {
            if (chatMessages.isEmpty()) {
                // 🌟 极客流首屏微晶上下文看板与启发式指引（消除重复冗余，强化上下文指标）
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDark) Color.White.copy(alpha = 0.04f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(BrandCyan.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Editor.Format.outlined,
                                            contentDescription = null,
                                            tint = BrandCyan,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "代码上下文挂载完毕",
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "$currentLanguage · ${if (isSelection) "局部选区分析" else "完整文件分析"}",
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // 上下文就绪状态指示标
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(BrandEmerald.copy(alpha = 0.12f))
                                        .padding(horizontal = 7.dp, vertical = 3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(BrandEmerald)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "就绪",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = BrandEmerald
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // 极客指标透视行：双槽位指标条
                            val charCount = currentCode.length
                            val lineCount = remember(currentCode) { currentCode.lines().size }
                            val heroAction = recommendedActions.firstOrNull()?.title ?: "错误排查"

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isDark) Color.White.copy(alpha = 0.03f)
                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "规模：$lineCount 行 · $charCount 字符",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "💡 推荐：$heroAction",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandCyan
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (aiConfig.isReady) "轻点下方快捷胶囊或输入自定义要求，AI 伴写将围绕上述上下文展开针对性优化" else "请先前往设置中心配置 API Key",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                }
            } else {
                // 🌟 多轮对话气泡流式展示
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 🌟 方案 B：多轮对话顶部常驻轻量上下文锚点卡片
                    item(key = "context_anchor_header") {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isDark) Color.White.copy(alpha = 0.03f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                            border = BorderStroke(
                                width = 0.6.dp,
                                color = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 2.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = AppIcons.Editor.Code.outlined,
                                        contentDescription = null,
                                        tint = BrandBlue,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "锚定代码：${if (fileName.isNotBlank()) fileName else "当前代码片段"}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val lineCount = remember(currentCode) { currentCode.lines().size }
                                Text(
                                    text = if (isSelection) "选区 $lineCount 行" else "全文 $lineCount 行",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                )
                            }
                        }
                    }

                    items(chatMessages, key = { it.id }) { message ->
                        when (message) {
                            is AiMessage.User -> {
                                // 用户消息：靠右排列
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 14.dp,
                                            topEnd = 3.dp,
                                            bottomStart = 14.dp,
                                            bottomEnd = 14.dp
                                        ),
                                        color = if (isDark) BrandBlue.copy(alpha = 0.20f) else BrandBlue.copy(alpha = 0.10f),
                                        border = BorderStroke(
                                            width = 0.8.dp,
                                            color = BrandBlue.copy(alpha = 0.35f)
                                        ),
                                        modifier = Modifier.widthIn(max = 300.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                                            if (message.action != null && message.action != AiActionType.CUSTOM_PROMPT) {
                                                Text(
                                                    text = "指令：${message.action.title}",
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = BrandBlue
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                            }
                                            Text(
                                                text = message.text,
                                                fontSize = 12.5.sp,
                                                lineHeight = 17.sp,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }

                            is AiMessage.Assistant -> {
                                // AI 助手回复：靠左全宽展开
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Start
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 3.dp,
                                            topEnd = 14.dp,
                                            bottomStart = 14.dp,
                                            bottomEnd = 14.dp
                                        ),
                                        color = if (isFullscreen) (if (isDark) Color(0xFF101623) else Color(0xFFF8FAFC)) else surfaceBg,
                                        border = BorderStroke(
                                            width = 0.8.dp,
                                            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(11.dp)) {
                                            if (message.errorMessage != null) {
                                                // 错误警示态
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        imageVector = AppIcons.State.Warning,
                                                        contentDescription = null,
                                                        tint = BrandRose,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "AI 伴写遇到问题",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = BrandRose
                                                    )
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = message.errorMessage,
                                                    fontSize = 11.5.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            } else if (message.isStreaming) {
                                                // 🌟 流式生成阶段：保持纯文本等宽渲染（120Hz 性能安全，杜绝逐字 Markdown 解析）
                                                Text(
                                                    text = message.content,
                                                    fontSize = 12.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    lineHeight = 18.sp,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    CircularProgressIndicator(
                                                        modifier = Modifier.size(10.dp),
                                                        strokeWidth = 1.8.dp,
                                                        color = BrandBlue
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(
                                                        text = "正在实时生成中 · ${message.content.length} 字",
                                                        fontSize = 10.5.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            } else {
                                                // 🌟 静态生成完成状态：无缝启用 Markdown 富文本与代码块操作面板
                                                MarkdownContent(
                                                    markdownText = message.content,
                                                    onCopyCode = { code ->
                                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                        val clip = ClipData.newPlainText("Code", code)
                                                        clipboard.setPrimaryClip(clip)
                                                        Toast.makeText(context, "已复制代码", Toast.LENGTH_SHORT).show()
                                                    },
                                                    onInsertCode = { code -> onInsertCode(code) },
                                                    onReviewCode = { code -> onRequestDiffReview(code) }
                                                )
                                                message.durationSeconds?.let { dur ->
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = "生成完毕 · 耗时 ${dur}s · 共 ${message.content.length} 字符",
                                                        fontSize = 9.5.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // =======================================================================
        // 3. 底部常驻吸底操作区 (Sticky Bottom Action Area)
        // 🌟 核心保底机制：独立于中间可伸缩视区，严格避让手势横条与软键盘，100% 完整露出！
        // =======================================================================
        val bottomAreaModifier = if (isFullscreen) {
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp)
                .padding(top = 4.dp, bottom = 20.dp)
        } else {
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp)
                .padding(top = 6.dp, bottom = 8.dp)
        }

        Column(
            modifier = bottomAreaModifier
        ) {
            // 3.1 启发式推荐动作胶囊行 (动态排序 + 首位推荐高亮)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                recommendedActions.forEachIndexed { index, action ->
                    val isRecommended = index == 0
                    val chipIcon = when (action) {
                        AiActionType.EXPLAIN -> AppIcons.State.Info
                        AiActionType.REFACTOR -> AppIcons.Cloud.Sync.outlined
                        AiActionType.FIX_BUG -> AppIcons.State.Warning
                        AiActionType.ADD_COMMENTS -> AppIcons.Action.Edit.outlined
                        AiActionType.GENERATE_UNIT_TEST -> AppIcons.Action.Check
                        AiActionType.CUSTOM_PROMPT -> AppIcons.Action.Search
                    }
                    val chipTint = when (action) {
                        AiActionType.EXPLAIN -> BrandBlue
                        AiActionType.REFACTOR -> BrandCyan
                        AiActionType.FIX_BUG -> BrandRose
                        AiActionType.ADD_COMMENTS -> BrandEmerald
                        AiActionType.GENERATE_UNIT_TEST -> BrandAmber
                        AiActionType.CUSTOM_PROMPT -> MaterialTheme.colorScheme.primary
                    }

                    ActionChip(
                        icon = chipIcon,
                        title = action.title,
                        tint = chipTint,
                        isRecommended = isRecommended,
                        enabled = streamState !is AiStreamState.Streaming,
                        onClick = {
                            haptics.tick()
                            viewModel.executeAction(
                                action = action,
                                code = currentCode,
                                language = currentLanguage
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 3.2 底部常驻自由追问指令输入栏（饱满药丸微晶造型 + 实体发送圆钮 + 清空触点）
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(inputBg)
                    .border(
                        width = 1.dp,
                        color = if (customInstruction.isNotBlank()) BrandBlue.copy(alpha = 0.5f) else (if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(16.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = customInstruction,
                    onValueChange = { onCustomInstructionChange(it) },
                    textStyle = TextStyle(
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(BrandBlue),
                    modifier = Modifier.weight(1f),
                    decorationBox = { innerTextField ->
                        if (customInstruction.isEmpty()) {
                            Text(
                                text = if (chatMessages.isEmpty()) "输入自定义要求（例如：改写为双指针算法）..." else "输入后续追问（例如：改写为递归实现）...",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                )

                // 快速清空输入内容按钮
                if (customInstruction.isNotEmpty()) {
                    IconButton(
                        onClick = {
                            haptics.subtle()
                            onCustomInstructionChange("")
                        },
                        modifier = Modifier
                            .size(24.dp)
                            .bouncyPress(scaleDown = 0.85f)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Close,
                            contentDescription = "清空输入",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                } else {
                    Spacer(modifier = Modifier.width(6.dp))
                }

                // 发送 / 中止按钮（实体微晶圆钮，彻底根除折叠角标歧义）
                if (streamState is AiStreamState.Streaming) {
                    IconButton(
                        onClick = {
                            haptics.tick()
                            viewModel.stopStreaming()
                        },
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(BrandRose.copy(alpha = 0.15f))
                            .bouncyPress(scaleDown = 0.88f)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Close,
                            contentDescription = "停止生成",
                            tint = BrandRose,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                } else {
                    val isReadyToSend = customInstruction.isNotBlank()
                    IconButton(
                        onClick = {
                            if (isReadyToSend) {
                                haptics.confirm()
                                val textToSend = customInstruction.trim()
                                onCustomInstructionChange("")
                                viewModel.sendMessage(
                                    userText = textToSend,
                                    code = currentCode,
                                    language = currentLanguage
                                )
                            }
                        },
                        enabled = isReadyToSend,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(
                                if (isReadyToSend) BrandBlue else (if (isDark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                            )
                            .bouncyPress(scaleDown = 0.88f)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.ArrowUp,
                            contentDescription = "发送指令",
                            tint = if (isReadyToSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 快捷胶囊操作按钮（单色专业矢量图标、精致微晶边框与智能推荐标签）
 */
@Composable
private fun ActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: Color,
    isRecommended: Boolean = false,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    // 🌟 极客双色调收敛规范：
    // 非推荐项采用通透微晶底色与中性边框，图标保留语义色彩；
    // 只有推荐项独享品牌色微光与加粗高光，消灭彩虹糖混乱感。
    val chipBg = if (isRecommended) {
        tint.copy(alpha = 0.14f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.05f) else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
    }
    val chipBorderColor = if (isRecommended) {
        tint.copy(alpha = 0.55f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(11.dp),
        color = chipBg,
        border = BorderStroke(
            width = if (isRecommended) 1.2.dp else 0.8.dp,
            color = chipBorderColor
        ),
        modifier = Modifier.bouncyPress(scaleDown = 0.92f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isRecommended) {
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(tint)
                )
                Spacer(modifier = Modifier.width(4.5.dp))
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) (if (isRecommended) tint else tint.copy(alpha = 0.9f)) else tint.copy(alpha = 0.35f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.5.dp))
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = if (isRecommended) FontWeight.Bold else FontWeight.Medium,
                color = if (isRecommended) {
                    if (enabled) tint else tint.copy(alpha = 0.45f)
                } else {
                    if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                }
            )
        }
    }
}

/**
 * 递归向上查找宿主 Dialog 的 android.view.Window 实例
 */
private fun findDialogWindow(view: View): android.view.Window? {
    var current: android.view.ViewParent? = view.parent
    while (current != null) {
        if (current is DialogWindowProvider) {
            return current.window
        }
        if (current is View) {
            val ctx = current.context
            if (ctx is android.app.Dialog) {
                return ctx.window
            }
            if (ctx is android.content.ContextWrapper) {
                var baseCtx: Context? = ctx.baseContext
                while (baseCtx is android.content.ContextWrapper) {
                    if (baseCtx is android.app.Dialog) return baseCtx.window
                    baseCtx = baseCtx.baseContext
                }
                if (baseCtx is android.app.Dialog) return baseCtx.window
            }
        }
        current = current.parent
    }
    return null
}
