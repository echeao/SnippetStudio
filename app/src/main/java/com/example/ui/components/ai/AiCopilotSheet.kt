package com.example.ui.components.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
@Composable
fun AiCopilotSheet(
    viewModel: AiAssistantViewModel,
    fileName: String = "",
    currentCode: String,
    currentLanguage: String,
    isSelection: Boolean = false,
    onDismiss: () -> Unit,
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

    // 🌟 全屏沉浸视窗状态（支持动态展开与收缩回浮岛）
    var isFullscreen by rememberSaveable { mutableStateOf(false) }

    // 动效控制器：0f = 隐藏/底部，1f = 展开就位
    val animProgress = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    // 自定义追问提示词输入状态
    var customInstruction by remember { mutableStateOf("") }

    // Diff 审查比对弹窗待审阅代码状态
    var codeForDiffReview by remember { mutableStateOf<String?>(null) }

    // 🌟 启发式规则智能动作推荐列表（代码或语言变动时重新计算）
    val recommendedActions = remember(currentCode, currentLanguage) {
        AiActionRecommender.getRecommendedActions(currentCode, currentLanguage)
    }

    // 悬浮微晶 45° 迎光反射边框材质
    val specularBorderBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.08f),
                    Color(0x15FFFFFF),
                    Color(0x05000000)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White,
                    Color(0xFFE2E8F0),
                    Color(0xFFCBD5E1)
                )
            )
        }
    }

    // 主底板与代码容器背景色
    val surfaceBg = if (isDark) Color(0xFF0C111C) else Color(0xFFFFFFFF)
    val inputBg = if (isDark) Color(0xFF131A26) else Color(0xFFF1F5F9)
    val codeBlockBg = if (isDark) Color(0xFF070B12) else Color(0xFFF8FAFC)

    // 挂载时播放平滑进场动画与仿生触感反馈
    LaunchedEffect(Unit) {
        haptics.quickRise()
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = HyperOsSpringSpecs.WindowEnter
        )
    }

    // 优雅退出退场逻辑接管
    val dismissWithAnimation: () -> Unit = {
        if (!isDismissing) {
            isDismissing = true
            viewModel.stopStreaming()
            coroutineScope.launch {
                animProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = HyperOsSpringSpecs.WindowExit
                )
                onDismiss()
            }
        }
    }

    // 拦截物理返回键与手势返回
    BackHandler(enabled = !isDismissing) {
        if (isFullscreen) {
            // 全屏状态下优先退回悬浮浮岛模式
            haptics.tick()
            isFullscreen = false
        } else {
            dismissWithAnimation()
        }
    }

    // 严格计算系统底部手势横条与软键盘避让间距
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val isImeVisible = imeBottom > 0.dp
    val floatingBottomPadding = if (isImeVisible) 8.dp else maxOf(navBarBottom + 12.dp, 16.dp)

    // 🌟 全屏切换动画参数平滑插值
    val cornerRadius by animateDpAsState(
        targetValue = if (isFullscreen) 0.dp else 30.dp,
        animationSpec = HyperOsSpringSpecs.fluidBouncy(),
        label = "cornerRadius"
    )
    val horizontalPadding by animateDpAsState(
        targetValue = if (isFullscreen) 0.dp else 16.dp,
        animationSpec = HyperOsSpringSpecs.fluidBouncy(),
        label = "horizontalPadding"
    )
    val bottomMargin by animateDpAsState(
        targetValue = if (isFullscreen) 0.dp else floatingBottomPadding,
        animationSpec = HyperOsSpringSpecs.fluidBouncy(),
        label = "bottomMargin"
    )

    // 🌟 全屏同窗 Overlay 根容器（全屏时 100% 满屏无缝铺展，浮岛时保留优雅悬浮阴影）
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isFullscreen) surfaceBg else Color.Black.copy(alpha = 0.62f * animProgress.value)
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !isDismissing && !isFullscreen
            ) {
                haptics.tick()
                dismissWithAnimation()
            }
            .then(
                if (isFullscreen) {
                    Modifier
                } else {
                    Modifier
                        .statusBarsPadding() // 浮岛模式避让状态栏与挖孔
                        .padding(top = 10.dp)
                        .imePadding()
                }
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        val islandModifier = if (isFullscreen) {
            Modifier.fillMaxSize()
        } else {
            Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding)
                .padding(bottom = bottomMargin)
                .heightIn(min = 300.dp, max = 590.dp)
        }

        Surface(
            modifier = islandModifier
                .graphicsLayer {
                    translationY = (1f - animProgress.value) * 160.dp.toPx()
                    val s = 0.94f + 0.06f * animProgress.value
                    scaleX = s
                    scaleY = s
                    alpha = animProgress.value
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = false
                ) {} // 拦截内部点击冒泡
                .then(
                    if (isFullscreen) {
                        Modifier // 全屏模式去除圆角与边框，直角贴边铺满
                    } else {
                        Modifier
                            .clip(RoundedCornerShape(cornerRadius))
                            .border(
                                width = 1.dp,
                                brush = specularBorderBrush,
                                shape = RoundedCornerShape(cornerRadius)
                            )
                    }
                ),
            color = surfaceBg,
            shadowElevation = if (isFullscreen) 0.dp else 24.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isFullscreen) {
                            Modifier
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        } else {
                            Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                        }
                    )
            ) {
                // 1. 顶部专业微晶标题栏与视窗模式控制组 (全屏模式沉浸式 TopAppBar 呈现)
                Row(
                    modifier = Modifier.fillMaxWidth(),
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
                                    isFullscreen = false
                                },
                                modifier = Modifier
                                    .size(34.dp)
                                    .bouncyPress(scaleDown = 0.88f)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.Back,
                                    contentDescription = "返回浮岛",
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
                                // 🌟 方案 A：顶栏常驻代码文件名胶囊徽章（超长弹性省略）
                                if (fileName.isNotBlank()) {
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .weight(1f, fill = false)
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(
                                                if (isDark) Color.White.copy(alpha = 0.08f)
                                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
                                            )
                                            .padding(horizontal = 5.dp, vertical = 1.5.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Editor.Code.outlined,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                                            modifier = Modifier.size(10.5.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = fileName,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            // 🌟 方案 A：副标题融合模型信息与当前代码规模（选区/全文行数）
                            val cleanProvider = aiConfig.provider.displayName.substringBefore(" (")
                            val lineCount = remember(currentCode) { currentCode.lines().size }
                            val scopeInfo = if (isSelection) "选区 $lineCount 行" else "全文 $lineCount 行"
                            Text(
                                text = if (aiConfig.isReady) "$cleanProvider · ${aiConfig.modelName} · $scopeInfo" else "未配置 API Key (点击前往设置)",
                                fontSize = 10.5.sp,
                                color = if (aiConfig.isReady) MaterialTheme.colorScheme.onSurfaceVariant else BrandAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.clickable(enabled = !aiConfig.isReady) {
                                    haptics.tick()
                                    dismissWithAnimation()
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

                        // 浮岛 ↔ 全屏视界切换
                        IconButton(
                            onClick = {
                                haptics.tick()
                                isFullscreen = !isFullscreen
                            },
                            modifier = Modifier
                                .size(30.dp)
                                .bouncyPress(scaleDown = 0.88f)
                        ) {
                            Icon(
                                imageVector = if (isFullscreen) AppIcons.Editor.FullscreenExit.outlined else AppIcons.Editor.Fullscreen.outlined,
                                contentDescription = if (isFullscreen) "还原为浮岛" else "全屏视界",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        // 关闭退出
                        IconButton(
                            onClick = {
                                haptics.tick()
                                dismissWithAnimation()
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

                // 当新消息产生或流式输出时平滑贴底滚动
                LaunchedEffect(chatMessages.size, (chatMessages.lastOrNull() as? AiMessage.Assistant)?.content?.length) {
                    if (chatMessages.isNotEmpty()) {
                        listState.animateScrollToItem(chatMessages.size - 1)
                    }
                }

                val middleBoxModifier = if (isFullscreen) {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(vertical = 4.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(codeBlockBg)
                        .border(
                            width = 1.dp,
                            color = if (isDark) Color.White.copy(alpha = 0.05f) else Color.Black.copy(alpha = 0.05f),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                }

                Box(modifier = middleBoxModifier) {
                    if (chatMessages.isEmpty()) {
                        // 🌟 方案 B：空状态首屏微晶代码上下文微卡与引导
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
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
                                                    .background(BrandBlue.copy(alpha = 0.15f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = AppIcons.Editor.Code.outlined,
                                                    contentDescription = null,
                                                    tint = BrandBlue,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (fileName.isNotBlank()) fileName else "当前代码片段",
                                                    fontSize = 13.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "$currentLanguage · ${if (isSelection) "局部选区模式" else "完整文件模式"}",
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
                                                text = "上下文已就绪",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = BrandEmerald
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))
                                    val charCount = currentCode.length
                                    val lineCount = remember(currentCode) { currentCode.lines().size }
                                    Text(
                                        text = "代码规模：$lineCount 行 · $charCount 字符",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = if (aiConfig.isReady) "轻点下方快捷胶囊或输入自定义要求，AI 伴写将围绕上述代码展开连续深度分析" else "请先前往设置中心配置 API Key",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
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
                                                            onReviewCode = { code -> codeForDiffReview = code }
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

                Spacer(modifier = Modifier.height(10.dp))

                // 3. 底部交互区：启发式推荐动作胶囊行 (动态排序 + 首位推荐高亮)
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

                // 4. 底部常驻自由追问指令输入栏（支持连续多轮提问）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(inputBg)
                        .border(
                            width = 1.dp,
                            color = if (customInstruction.isNotBlank()) BrandBlue.copy(alpha = 0.5f) else (if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 11.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = customInstruction,
                        onValueChange = { customInstruction = it },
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

                    Spacer(modifier = Modifier.width(6.dp))

                    // 发送 / 中止按钮
                    if (streamState is AiStreamState.Streaming) {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                viewModel.stopStreaming()
                            },
                            modifier = Modifier
                                .size(28.dp)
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
                        IconButton(
                            onClick = {
                                if (customInstruction.isNotBlank()) {
                                    haptics.tick()
                                    val textToSend = customInstruction.trim()
                                    customInstruction = ""
                                    viewModel.sendMessage(
                                        userText = textToSend,
                                        code = currentCode,
                                        language = currentLanguage
                                    )
                                }
                            },
                            enabled = customInstruction.isNotBlank(),
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (customInstruction.isNotBlank()) BrandBlue else Color.Transparent
                                )
                                .bouncyPress(scaleDown = 0.88f)
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.ArrowUp,
                                contentDescription = "发送指令",
                                tint = if (customInstruction.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.3f),
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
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
                dismissWithAnimation()
                Toast.makeText(context, "已成功采纳 AI 优化代码！", Toast.LENGTH_SHORT).show()
            }
        )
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
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(11.dp),
        color = if (isRecommended) tint.copy(alpha = 0.16f) else tint.copy(alpha = if (enabled) 0.08f else 0.04f),
        border = BorderStroke(
            width = if (isRecommended) 1.2.dp else 0.8.dp,
            color = if (isRecommended) tint.copy(alpha = 0.65f) else tint.copy(alpha = if (enabled) 0.25f else 0.08f)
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
                Spacer(modifier = Modifier.width(4.dp))
            }
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) tint else tint.copy(alpha = 0.35f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(4.5.dp))
            Text(
                text = title,
                fontSize = 11.5.sp,
                fontWeight = if (isRecommended) FontWeight.Bold else FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            )
        }
    }
}
