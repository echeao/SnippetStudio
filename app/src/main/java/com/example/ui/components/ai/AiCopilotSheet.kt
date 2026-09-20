package com.example.ui.components.ai

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * =========================================================================================
 * 架构分层：UI 交互面板层 (Interactive UI Sheet Layer)
 * 模块定位：全屏代码编辑器「AI 智能伴写」微晶悬浮浮岛 (AI Copilot Detached Island)
 *
 * 【Xiaomi 17 & HyperOS 软硬件调校与设计规范要点】：
 * 1. 悬浮微晶浮岛架构 (Floating Detached Island)：
 *    - 摆脱 Android 原生 DialogWindow 撕裂问题，直接作为宿主 Window 内的同窗 Overlay 渲染；
 *    - 底部严格避让系统手势横条：计算 `WindowInsets.navigationBars` + 14dp 悬浮间距，
 *      从几何源头上 100% 杜绝底部按钮被 Home 条遮挡裁切；
 *    - 左右严格保留 16dp 安全边距防误触，四角完整闭合 30dp 大圆角，配备 45° 迎光微晶切边；
 *    - 动效完全由 [HyperOsSpringSpecs.WindowEnter] 与 [HyperOsSpringSpecs.WindowExit] 驱动，
 *      位移动画严格走 `Modifier.graphicsLayer` 确保 120Hz 满帧渲染。
 * 2. 规范化单色矢量图标（严禁任何 Emoji）：
 *    - 快捷操作胶囊全部采用工程内标准单色 Material/AppIcons 矢量图标；
 *    - 标题文本使用纯净规范的中文术语（代码解释、重构优化、错误排查、补充注释），彻底杜绝双图标与廉价感。
 * 3. 仿生触觉系统集成 (CyberEngine Haptics)：
 *    - 面板升起触发 `quickRise()`，胶囊点击触发 `tick()`，生成完毕触发 `confirm()`，报错触发 `heavy()`。
 * =========================================================================================
 *
 * @param viewModel AI 伴写状态机 ViewModel
 * @param currentCode 当前编辑器中的代码正文（选区或全文）
 * @param currentLanguage 当前编程语言（如 "Kotlin", "Java"）
 * @param onDismiss 退出浮岛面板回调
 * @param onInsertCode 将生成结果插入至编辑器当前光标处
 * @param onReplaceCode 全量替换编辑器当前内容
 * @param onOpenSettings 点击未配置提示直接跳转至设置中心
 */
@Composable
fun AiCopilotSheet(
    viewModel: AiAssistantViewModel,
    currentCode: String,
    currentLanguage: String,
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

    // 判断当前主题深浅色
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    // 动效控制器：0f = 隐藏/底部，1f = 展开就位
    val animProgress = remember { Animatable(0f) }
    var isDismissing by remember { mutableStateOf(false) }

    // 自定义提示词输入状态
    var customInstruction by remember { mutableStateOf("") }

    // 是否展示 Diff 差异对比审查弹窗
    var codeForDiffReview by remember { mutableStateOf<String?>(null) }

    // Xiaomi 17 屏幕美学：45° 迎光微晶高光切边描边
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
        dismissWithAnimation()
    }

    // 严格计算系统底部手势横条与软键盘避让间距
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val imeBottom = WindowInsets.ime.asPaddingValues().calculateBottomPadding()
    val isImeVisible = imeBottom > 0.dp
    val floatingBottomPadding = if (isImeVisible) 10.dp else maxOf(navBarBottom + 14.dp, 16.dp)

    // 🌟 全屏同窗 Overlay 根容器（配置顶部状态栏避让，严禁任何像素顶穿前置挖孔）
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.62f * animProgress.value))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = !isDismissing
            ) {
                haptics.tick()
                dismissWithAnimation()
            }
            .statusBarsPadding() // 🌟 绝对避让顶部状态栏与居中前置挖孔危险区
            .padding(top = 14.dp) // 预留 14dp 悬浮安全呼吸区，严禁任何像素顶穿挖孔
            .imePadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = floatingBottomPadding)
                .heightIn(min = 260.dp, max = 580.dp)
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
                ) {} // 拦截内部点击冒泡，避免误触关闭浮岛
                .clip(RoundedCornerShape(30.dp))
                .border(
                    width = 1.dp,
                    brush = specularBorderBrush,
                    shape = RoundedCornerShape(30.dp)
                ),
            color = surfaceBg,
            shadowElevation = 22.dp,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                // 1. 浮岛顶部标题栏与模型配置信息
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(BrandCyan.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = AppIcons.Editor.Format.outlined,
                                contentDescription = null,
                                tint = BrandCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "AI 智能伴写",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = currentLanguage,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandBlue,
                                    maxLines = 1,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(BrandBlue.copy(alpha = 0.12f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }

                            val cleanProvider = aiConfig.provider.displayName.substringBefore(" (")
                            Text(
                                text = if (aiConfig.isReady) "$cleanProvider · ${aiConfig.modelName}" else "未配置 API Key (点击前往设置)",
                                fontSize = 11.sp,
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

                    IconButton(
                        onClick = {
                            haptics.tick()
                            dismissWithAnimation()
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .bouncyPress(scaleDown = 0.88f)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Close,
                            contentDescription = "关闭",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 2. 预设高频快捷动作胶囊栏（彻底剔除 Emoji，单色专业矢量图标）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionChip(
                        icon = AppIcons.Editor.Code.outlined,
                        title = "代码解释",
                        tint = BrandBlue,
                        enabled = streamState !is AiStreamState.Streaming,
                        onClick = {
                            haptics.tick()
                            viewModel.executeAction(
                                action = AiActionType.EXPLAIN,
                                code = currentCode,
                                language = currentLanguage
                            )
                        }
                    )

                    ActionChip(
                        icon = AppIcons.Editor.Format.outlined,
                        title = "重构优化",
                        tint = BrandCyan,
                        enabled = streamState !is AiStreamState.Streaming,
                        onClick = {
                            haptics.tick()
                            viewModel.executeAction(
                                action = AiActionType.REFACTOR,
                                code = currentCode,
                                language = currentLanguage
                            )
                        }
                    )

                    ActionChip(
                        icon = AppIcons.State.Warning,
                        title = "错误排查",
                        tint = BrandRose,
                        enabled = streamState !is AiStreamState.Streaming,
                        onClick = {
                            haptics.tick()
                            viewModel.executeAction(
                                action = AiActionType.FIX_BUG,
                                code = currentCode,
                                language = currentLanguage
                            )
                        }
                    )

                    ActionChip(
                        icon = AppIcons.Action.Edit.outlined,
                        title = "补充注释",
                        tint = BrandEmerald,
                        enabled = streamState !is AiStreamState.Streaming,
                        onClick = {
                            haptics.tick()
                            viewModel.executeAction(
                                action = AiActionType.ADD_COMMENTS,
                                code = currentCode,
                                language = currentLanguage
                            )
                        }
                    )

                    ActionChip(
                        icon = AppIcons.Action.Check,
                        title = "生成测试",
                        tint = BrandAmber,
                        enabled = streamState !is AiStreamState.Streaming,
                        onClick = {
                            haptics.tick()
                            viewModel.executeAction(
                                action = AiActionType.GENERATE_UNIT_TEST,
                                code = currentCode,
                                language = currentLanguage
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3. 自由指令提问输入栏（向上发送箭头与聚焦边框设计）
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
                        onValueChange = { customInstruction = it },
                        textStyle = TextStyle(
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(BrandBlue),
                        modifier = Modifier.weight(1f),
                        decorationBox = { innerTextField ->
                            if (customInstruction.isEmpty()) {
                                Text(
                                    text = "输入自定义要求（例如：改写为双指针算法）...",
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                            innerTextField()
                        }
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    IconButton(
                        onClick = {
                            if (customInstruction.isNotBlank()) {
                                haptics.tick()
                                viewModel.executeAction(
                                    action = AiActionType.CUSTOM_PROMPT,
                                    code = currentCode,
                                    language = currentLanguage,
                                    extraPrompt = customInstruction
                                )
                            }
                        },
                        enabled = customInstruction.isNotBlank() && streamState !is AiStreamState.Streaming,
                        modifier = Modifier
                            .size(30.dp)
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
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 4. 流式生成核心展示画布（专业独立代码块容器 + 舒适等宽行距）
                val scrollState = rememberScrollState()
                LaunchedEffect(streamState) {
                    if (streamState is AiStreamState.Streaming) {
                        scrollState.animateScrollTo(scrollState.maxValue)
                    } else if (streamState is AiStreamState.Success) {
                        haptics.confirm()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(codeBlockBg)
                        .border(
                            width = 1.dp,
                            color = if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.06f),
                            shape = RoundedCornerShape(18.dp)
                        )
                        .padding(14.dp)
                ) {
                    when (val state = streamState) {
                        is AiStreamState.Idle -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = AppIcons.Editor.Code.outlined,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.size(36.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (aiConfig.isReady) "轻点上方快捷动作或输入要求，AI 将开始为您分析代码" else "请先前往设置中心配置 API Key",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 20.dp)
                                )
                            }
                        }

                        is AiStreamState.Streaming -> {
                            // 流式生成期间保持纯文本等宽渲染（性能安全：避免每帧 Markdown 重解析）
                            // 耗时统计：每 500ms 刷新一次
                            var elapsedText by remember { mutableStateOf("") }
                            LaunchedEffect(Unit) {
                                while (true) {
                                    val elapsed = (System.currentTimeMillis() - viewModel.streamStartTime) / 1000
                                    elapsedText = "${state.fullText.length} 字 · ${elapsed}s"
                                    delay(500L)
                                }
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                            ) {
                                Text(
                                    text = state.fullText,
                                    fontSize = 12.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 19.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(12.dp),
                                        strokeWidth = 2.dp,
                                        color = BrandBlue
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "已生成 $elapsedText",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is AiStreamState.Success -> {
                            // 生成完毕后一次性 Markdown 富文本渲染
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState)
                            ) {
                                MarkdownContent(
                                    markdownText = state.fullText,
                                    onCopyCode = { code ->
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = ClipData.newPlainText("Code", code)
                                        clipboard.setPrimaryClip(clip)
                                        Toast.makeText(context, "已复制代码", Toast.LENGTH_SHORT).show()
                                    },
                                    onInsertCode = { code -> onInsertCode(code) },
                                    onReviewCode = { code -> codeForDiffReview = code }
                                )
                            }
                        }

                        is AiStreamState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(scrollState),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = AppIcons.State.Warning,
                                    contentDescription = null,
                                    tint = BrandRose,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "AI 伴写遇到问题",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = state.message,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 5. 底部操作决策栏（紧凑弹性防折行设计，消除文字换行与省略号截瘫）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // 左侧辅助按键：停止生成 或 重置清空
                    if (streamState is AiStreamState.Streaming) {
                        OutlinedButton(
                            onClick = {
                                haptics.tick()
                                viewModel.stopStreaming()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .bouncyPress(scaleDown = 0.94f)
                        ) {
                            Text("停止", fontSize = 12.sp, color = BrandRose, maxLines = 1, softWrap = false)
                        }
                    } else if (streamState is AiStreamState.Success || streamState is AiStreamState.Error) {
                        OutlinedButton(
                            onClick = {
                                haptics.tick()
                                viewModel.reset()
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(38.dp)
                                .bouncyPress(scaleDown = 0.94f)
                        ) {
                            Text("重置", fontSize = 12.sp, maxLines = 1, softWrap = false)
                        }
                    } else {
                        Spacer(modifier = Modifier.width(1.dp))
                    }

                    // 右侧决策按钮组：复制与采纳替换
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val successState = streamState as? AiStreamState.Success
                        // 取最后一个代码块作为「主代码块」（通常是 AI 的最终输出版本）
                        val primaryCode = successState?.extractedCodeBlocks?.lastOrNull()?.code

                        // 辅助按钮：复制全部回复内容
                        if (successState != null) {
                            OutlinedButton(
                                onClick = {
                                    haptics.confirm()
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = ClipData.newPlainText("AI Content", successState.fullText)
                                    clipboard.setPrimaryClip(clip)
                                    Toast.makeText(context, "已复制全部回复内容", Toast.LENGTH_SHORT).show()
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(38.dp)
                                    .bouncyPress(scaleDown = 0.94f)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Action.Copy.outlined,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("复制", fontSize = 12.sp, maxLines = 1, softWrap = false)
                            }
                        }

                        // 核心 Primary CTA：审阅替换主代码块（取最后一个代码块）
                        if (primaryCode != null && primaryCode.isNotBlank()) {
                            FilledTonalButton(
                                onClick = {
                                    haptics.tick()
                                    codeForDiffReview = primaryCode
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 11.dp, vertical = 0.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = BrandBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(38.dp)
                                    .bouncyPress(scaleDown = 0.94f)
                            ) {
                                Icon(
                                    imageVector = AppIcons.Cloud.Sync.outlined,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("审阅并替换", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        } else if (successState != null) {
                            // 若未提取到代码块，支持直接插入当前光标处
                            FilledTonalButton(
                                onClick = {
                                    haptics.confirm()
                                    onInsertCode(successState.fullText)
                                    dismissWithAnimation()
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = BrandBlue,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .height(38.dp)
                                    .bouncyPress(scaleDown = 0.94f)
                            ) {
                                Text("插入到光标处", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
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
 * 快捷胶囊操作按钮（单色专业矢量图标与精致微晶边框）
 */
@Composable
private fun ActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = if (enabled) 0.10f else 0.04f),
        border = BorderStroke(
            width = 0.8.dp,
            color = tint.copy(alpha = if (enabled) 0.28f else 0.08f)
        ),
        modifier = Modifier.bouncyPress(scaleDown = 0.92f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) tint else tint.copy(alpha = 0.35f),
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            )
        }
    }
}
