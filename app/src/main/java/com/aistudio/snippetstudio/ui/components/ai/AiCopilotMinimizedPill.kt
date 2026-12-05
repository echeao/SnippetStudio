package com.aistudio.snippetstudio.ui.components.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import com.aistudio.snippetstudio.ui.viewmodel.AiAssistantViewModel
import com.aistudio.snippetstudio.ui.viewmodel.AiStreamState

/**
 * =========================================================================================
 * 架构分层：UI 交互组件层 (Interactive UI Component Layer)
 * 模块定位：AI 伴写微晶最小化悬浮胶囊 (Floating Mini Pill / Bubble)
 *
 * 【业务背景与解决痛点】：
 * 1. 解决「关闭 AI 弹窗去编辑页看效果，重新打开后对话历史彻底丢失」的问题；
 * 2. 用户在 AI 窗口生成代码后，可一键将其「最小化」收纳为屏幕右侧边缘的微晶胶囊；
 * 3. 胶囊在后台持续监听流式打字机状态：
 *    - Streaming: 显示极细环形进度与实时字数，外环伴有柔和呼吸律动；
 *    - Success: 绿色成功徽标，提示已生成完毕；
 *    - Error: 琥珀色告警徽标；
 *    - Idle: 常规星芒徽标，显示“AI 伴写中”；
 * 4. 用户在代码编辑器中核对效果或修改代码时，无需关闭会话；再次轻触胶囊即可瞬间满血恢复展开；
 * 5. 支持点击右侧微型叉号彻底关闭。
 *
 * 【Xiaomi 17 & HyperOS 软硬件调校规范】：
 * - 位移与呼吸走 [Modifier.graphicsLayer]，杜绝触发底层编辑器重新重排（120Hz 满帧保护）；
 * - 左右安全内边距 16~18dp，避让曲面/窄边框边缘误触区；
 * - 触觉反馈：展开派发 [quickRise]，彻底关闭派发 [subtle]。
 * =========================================================================================
 *
 * @param viewModel AI 伴写视图状态中枢
 * @param onExpand 触发恢复展开全屏/浮岛对话视窗回调
 * @param onClose 触发彻底关闭悬浮胶囊回调
 * @param modifier 外部定位与边距修饰符
 */
@Composable
fun AiCopilotMinimizedPill(
    viewModel: AiAssistantViewModel,
    onExpand: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    val streamState by viewModel.streamState.collectAsState()
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    // 🌟 仅在流式生成中时启动微晶外边框渐变呼吸，避免闲置时占用 GPU/LTPO 刷新率
    val isStreaming = streamState is AiStreamState.Streaming
    val breathAnim = remember { Animatable(0.4f) }

    // 🚀 流畅度优化：流式期间的字符计数文本以 180ms 节流采样驱动，
    // 快速吐出的网络 chunk（可达数十次/秒）不再逐次重组悬浮胶囊，
    // 状态图标/色彩等低频形态仍由 streamState 精确驱动
    var streamingCharCount by remember { mutableIntStateOf(0) }
    LaunchedEffect(isStreaming) {
        if (!isStreaming) return@LaunchedEffect
        while (isActive) {
            val current = viewModel.streamState.value
            if (current is AiStreamState.Streaming) {
                streamingCharCount = current.fullText.length
            }
            delay(180)
        }
    }

    LaunchedEffect(isStreaming) {
        if (isStreaming) {
            breathAnim.animateTo(
                targetValue = 0.95f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                )
            )
        } else {
            breathAnim.snapTo(0.4f)
        }
    }

    // 动态确定当前主色彩调性（Streaming / Idle 跟随全局主题主色，告别强制荧光青撞色）
    val themePrimary = MaterialTheme.colorScheme.primary
    val accentColor = when (streamState) {
        is AiStreamState.Streaming -> themePrimary
        is AiStreamState.Success -> BrandEmerald
        is AiStreamState.Error -> BrandAmber
        is AiStreamState.Idle -> themePrimary
    }

    // 微晶底板色彩（与暖阳纸感 & 中性炭黑体系对齐）
    val pillBgColor = if (isDark) {
        HyperNoteSurfaceDark.copy(alpha = 0.95f)
    } else {
        HyperNoteSurfaceLight.copy(alpha = 0.96f)
    }

    // 边框描边笔刷（仅在 accentColor 改变时生成，流式期间全生命周期仅分配 1 次，零高频 GC）
    val borderBrush = remember(accentColor) {
        Brush.horizontalGradient(
            colors = listOf(
                accentColor,
                accentColor.copy(alpha = 0.55f)
            )
        )
    }

    Surface(
        modifier = modifier
            .bouncyPress(scaleDown = 0.94f)
            .drawWithContent {
                drawContent()
                // 🌟 Draw 阶段按 120Hz 满帧平滑读取 breathAnim.value，零组合重组、零 Brush 分配，彻底杜绝粗暴量化带来的频闪
                val alpha = if (isStreaming) breathAnim.value else 0.45f
                val strokeWidth = 1.dp.toPx()
                val halfStroke = strokeWidth / 2f
                val cornerRadiusPx = 22.dp.toPx()
                drawRoundRect(
                    brush = borderBrush,
                    topLeft = Offset(halfStroke, halfStroke),
                    size = Size(size.width - strokeWidth, size.height - strokeWidth),
                    cornerRadius = CornerRadius(cornerRadiusPx - halfStroke),
                    style = Stroke(width = strokeWidth),
                    alpha = alpha
                )
            },
        shape = RoundedCornerShape(22.dp),
        color = pillBgColor,
        shadowElevation = if (isDark) 0.dp else 8.dp
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .heightIn(min = 42.dp)
                .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
        ) {
            // 🌟 核心点击热区：点击图标与文字部分瞬时展开大视窗
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptics.quickRise()
                        onExpand()
                    }
                    .padding(vertical = 4.dp)
            ) {
                // 左侧状态徽标（统一使用圆头细线 AppIcons）
                when (streamState) {
                    is AiStreamState.Streaming -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            color = themePrimary,
                            strokeWidth = 2.dp
                        )
                    }
                    is AiStreamState.Success -> {
                        Icon(
                            imageVector = AppIcons.Cloud.CheckCircle.outlined,
                            contentDescription = "已完成",
                            tint = BrandEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    is AiStreamState.Error -> {
                        Icon(
                            imageVector = AppIcons.State.Warning,
                            contentDescription = "出错",
                            tint = BrandAmber,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    is AiStreamState.Idle -> {
                        Icon(
                            imageVector = AppIcons.Editor.AiSparkle,
                            contentDescription = "待命",
                            tint = themePrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(7.dp))

                // 中间信息文本描述（启用 tnum 等宽数字，消除生成字数递增时胶囊横向抽动）
                val statusTitle = when (streamState) {
                    is AiStreamState.Streaming -> "生成中 · ${streamingCharCount}字"
                    is AiStreamState.Success -> "已生成完毕"
                    is AiStreamState.Error -> "生成中断"
                    is AiStreamState.Idle -> "AI 伴写"
                }

                Text(
                    text = statusTitle,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            // 🌟 彻底关闭小叉号（独立点击响应，不触发展开）
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        haptics.subtle()
                        onClose()
                    }
            ) {
                Icon(
                    imageVector = AppIcons.Action.Close,
                    contentDescription = "关闭微晶胶囊",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
