package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.components.icon.AppIcons
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandPurple
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 🌟 极客微动效套件 1：多巴胺级收藏爆发按钮 (BurstStarButton)
 *
 * 借鉴千问 Web 原型中的 Pop 放大回弹与环形脉冲 (Burst Ring) 设计：
 * 1. 【120Hz 物理弹簧 Pop 缩放】：点亮时五角星由 1.0f 弹射至 1.35f 随后自然回落；
 * 2. 【Canvas 脉冲扩散波纹环】：点亮时发射一圈由透明度 0.85f -> 0f、半径 8dp -> 24dp 的琥珀金环，动画结束立即释放协程；
 * 3. 【Xiaomi 17 非对称触感原语】：点亮发送 confirm() 坚实卡扣，取消发送 subtle() 柔和轻微触感；
 * 4. 【LTPO 深度节能】：所有位移与缩放走 Modifier.graphicsLayer，无常驻无限重绘循环。
 */
@Composable
fun BurstStarButton(
    isStarred: Boolean,
    snippetId: Long,
    onToggleStar: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    iconSize: Dp = 16.5.dp
) {
    val haptics = rememberAppHaptics()
    var isTriggeredBurst by remember { mutableStateOf(false) }

    // 1. 五角星本体弹跳缩放
    val starScale by animateFloatAsState(
        targetValue = if (isTriggeredBurst) 1.32f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        finishedListener = { isTriggeredBurst = false },
        label = "burst_star_scale"
    )

    // 2. 外部扩散波纹光环状态控制器 (仅在点亮收藏瞬间激活)
    val ringAlpha = remember { Animatable(0f) }
    val ringScale = remember { Animatable(0.5f) }

    LaunchedEffect(isStarred) {
        if (isStarred) {
            isTriggeredBurst = true
            launch {
                ringAlpha.snapTo(0.85f)
                ringAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
            launch {
                ringScale.snapTo(0.5f)
                ringScale.animateTo(
                    targetValue = 1.65f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    IconButton(
        onClick = {
            if (!isStarred) {
                haptics.confirm()
            } else {
                haptics.subtle()
            }
            onToggleStar()
        },
        modifier = modifier
            .size(size)
            .bouncyPress(scaleDown = 0.85f)
            .testTag("card_star_$snippetId")
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            // 🌟 绘制扩散波纹环 (Burst Ring)，仅在 alpha > 0.01f 时绘制，绝不阻塞 LTPO 1Hz 降频
            if (ringAlpha.value > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxRadius = size.toPx() / 2f
                    drawCircle(
                        color = BrandAmber.copy(alpha = ringAlpha.value),
                        radius = maxRadius * ringScale.value,
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }

            // 🌟 五角星主体 (走 graphicsLayer 硬件加速缩放)
            Icon(
                imageVector = if (isStarred) AppIcons.Action.Star.filled else AppIcons.Action.Star.outlined,
                contentDescription = if (isStarred) "已收藏" else "收藏",
                tint = if (isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        scaleX = starScale
                        scaleY = starScale
                    }
            )
        }
    }
}

/**
 * 🌟 极客微动效套件 2：就地形态蜕变复制按钮 (MorphCopyButton)
 *
 * 借鉴千问 Web 原型中的 Copy -> Checkmark 图标就地翻转过渡：
 * 1. 【原地形态切换】：复制时图标通过 AnimatedContent 翻转变形为翡翠绿对勾（Checkmark）；
 * 2. 【自动平滑复位】：停留 1400ms 后自动回弹变回复制图标；
 * 3. 【Xiaomi 17 触感联动】：发射 haptics.success() 成功双击脉冲；
 * 4. 【系统剪贴板集成】：一键复制纯文本并触发外部 onCopy 回调。
 */
@Composable
fun MorphCopyButton(
    content: String,
    snippetId: Long,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    iconSize: Dp = 15.dp
) {
    val context = LocalContext.current
    val haptics = rememberAppHaptics()
    var hasCopied by remember { mutableStateOf(false) }

    LaunchedEffect(hasCopied) {
        if (hasCopied) {
            delay(1400)
            hasCopied = false
        }
    }

    IconButton(
        onClick = {
            hasCopied = true
            haptics.success()
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("code", content)
            clipboard.setPrimaryClip(clip)
            onCopy()
        },
        modifier = modifier
            .size(size)
            .bouncyPress(scaleDown = 0.85f)
            .testTag("card_copy_$snippetId")
    ) {
        AnimatedContent(
            targetState = hasCopied,
            transitionSpec = {
                (fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
                    .togetherWith(fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
            },
            label = "copy_morph"
        ) { copied ->
            if (copied) {
                Icon(
                    imageVector = AppIcons.Action.Check,
                    contentDescription = "已复制",
                    tint = BrandEmerald,
                    modifier = Modifier.size(iconSize)
                )
            } else {
                Icon(
                    imageVector = AppIcons.Action.Copy.outlined,
                    contentDescription = "复制",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * 🌟 极客微动效套件 3：吸顶栏底沿微光同步流 (SyncGlowTrack)
 *
 * 借鉴千问 Web 原型在吸顶工具栏底部的 2px 渐变微光流动条：
 * 1. 当处于同步或保存状态 (isSyncing == true) 时，双色渐变光带从左至右无缝平滑流动；
 * 2. 同步完成或静止时，透明度完全归 0 并不再绘制，确保屏幕 LTPO 降频至 1Hz 零功耗；
 * 3. 完美融入吸顶栏下边框，毫无多余占位感。
 */
@Composable
fun SyncGlowTrack(
    isSyncing: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp
) {
    if (!isSyncing) return

    val infiniteTransition = rememberInfiniteTransition(label = "sync_glow_infinite")
    val offsetProgress by infiniteTransition.animateFloat(
        initialValue = -1f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1300, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sync_glow_offset"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val startX = width * offsetProgress
            val endX = startX + width * 0.8f

            val glowBrush = Brush.linearGradient(
                colors = listOf(
                    Color.Transparent,
                    BrandBlue,
                    BrandPurple,
                    Color.Transparent
                ),
                start = Offset(startX, 0f),
                end = Offset(endX, 0f)
            )

            drawRect(brush = glowBrush)
        }
    }
}
