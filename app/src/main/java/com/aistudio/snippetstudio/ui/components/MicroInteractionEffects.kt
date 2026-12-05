package com.aistudio.snippetstudio.ui.components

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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandPurple
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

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
    // 步骤一：创建触觉原语与动画爆发开关（记录上一次收藏状态，避免列表复用已收藏卡片进入视口时误播爆发动画）
    val haptics = rememberAppHaptics()
    var previousStarred by remember(snippetId) { mutableStateOf(isStarred) }
    var isTriggeredBurst by remember(snippetId) { mutableStateOf(false) }

    // 步骤二：五角星本体物理弹簧 Pop 缩放动效（保持 State 引用，延迟至 graphicsLayer 读取实现 0 重组）
    val starScaleState = animateFloatAsState(
        targetValue = if (isTriggeredBurst) 1.32f else 1.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        finishedListener = { isTriggeredBurst = false },
        label = "burst_star_scale"
    )

    // 步骤三：外部扩散波纹光环状态控制器 (仅在点亮收藏瞬间激活并自释放)
    val ringAlpha = remember(snippetId) { Animatable(0f) }
    val ringScale = remember(snippetId) { Animatable(0.5f) }

    // 步骤四：仅在 false -> true 真实点亮跃迁时触发并发波纹动画
    LaunchedEffect(snippetId, isStarred) {
        val transitionedToStarred = !previousStarred && isStarred
        previousStarred = isStarred
        if (transitionedToStarred) {
            isTriggeredBurst = true
            // 并发协程分支 A：透明度从 0.85 衰减至 0（耗时 180ms，符合 baseline-ui <=200ms 约束）
            launch {
                ringAlpha.snapTo(0.85f)
                ringAlpha.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
            }
            // 并发协程分支 B：光环半径从 0.5x 膨胀至 1.65x（耗时 180ms）
            launch {
                ringScale.snapTo(0.5f)
                ringScale.animateTo(
                    targetValue = 1.65f,
                    animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    // 步骤五：外层交互图标按钮（附加 0.85x 弹性按压反馈）
    // 🌟 Draw 阶段零分配：描边参数在组合阶段一次性预构造并缓存，动画帧内不再 new Stroke 临时对象
    val density = LocalDensity.current
    val burstStroke = remember(density) { with(density) { Stroke(width = 1.8.dp.toPx()) } }
    IconButton(
        onClick = {
            // 小米 17 非对称触感：点亮发送坚实机械卡扣，取消发送柔和轻触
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
            // 步骤六：Canvas 脉冲波纹环渲染（状态读取严格下沉到 DrawScope，动画帧期间 0 次组合重组）
            Canvas(modifier = Modifier.fillMaxSize()) {
                val alpha = ringAlpha.value
                if (alpha > 0.01f) {
                    val maxRadius = min(this.size.width, this.size.height) / 2f
                    drawCircle(
                        color = BrandAmber.copy(alpha = alpha),
                        radius = maxRadius * ringScale.value,
                        style = burstStroke
                    )
                }
            }

            // 步骤七：五角星主体渲染（在 graphicsLayer 内延迟读取 State，零重组零重排）
            Icon(
                imageVector = if (isStarred) AppIcons.Action.Star.filled else AppIcons.Action.Star.outlined,
                contentDescription = if (isStarred) "已收藏" else "收藏",
                tint = if (isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .size(iconSize)
                    .graphicsLayer {
                        val s = starScaleState.value
                        scaleX = s
                        scaleY = s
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
    // 步骤一：记录当前复制成功状态
    var hasCopied by remember { mutableStateOf(false) }

    // 步骤二：成功复制后启动 1400ms 定时器自动复位回复制图标
    LaunchedEffect(hasCopied) {
        if (hasCopied) {
            delay(1400)
            hasCopied = false
        }
    }

    // 步骤三：按钮交互与剪贴板写操作
    IconButton(
        onClick = {
            hasCopied = true
            // 发射小米 17 CyberEngine 成功双击震动
            haptics.success()
            // 写入 Android 系统原生剪贴板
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
        // 步骤四：通过 AnimatedContent 实现图标形态无缝蜕变切换
        AnimatedContent(
            targetState = hasCopied,
            transitionSpec = {
                (fadeIn(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
                    .togetherWith(fadeOut(animationSpec = spring(stiffness = Spring.StiffnessMediumLow)))
            },
            label = "copy_morph"
        ) { copied ->
            if (copied) {
                // 成功态：翡翠绿对勾图标
                Icon(
                    imageVector = AppIcons.Action.Check,
                    contentDescription = "已复制",
                    tint = BrandEmerald,
                    modifier = Modifier.size(iconSize)
                )
            } else {
                // 闲置态：描边复制图标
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
/**
 * 旗舰级同步状态指示微光流（SyncGlowTrack）
 *
 * 【性能优化与架构规范】：
 * 1. 120Hz 零 GC 纯 GPU 位移：
 *    - 严禁在 Canvas/DrawScope 内部每帧动态创建 Brush 和 List；
 *    - 通过 [remember] 静态缓存单色渐变画刷，并通过 [Modifier.graphicsLayer] 的 translationX 驱动位移，
 *      完全将动效交付给 GPU 合成器，杜绝 GC STW 停顿与重排掉帧。
 * 2. baseline-ui 色彩克制规范：
 *    - 剔除廉价的多彩紫蓝渐变，采用纯粹冷萃旗舰蓝微晶渐变，契合 Xiaomi 17 P3 广色域。
 * 3. LTPO 屏幕节能保护：
 *    - 当未处于同步状态时立即退出组合，释放无限动画资源，让屏幕迅速回落至 1Hz 深度省电。
 */
@Composable
fun SyncGlowTrack(
    isSyncing: Boolean,
    modifier: Modifier = Modifier,
    height: Dp = 2.dp
) {
    // 步骤一：未同步时立即快速返回，彻底终止无限动画，保障 LTPO 1Hz 降频节能
    if (!isSyncing) return

    // 步骤二：驱动 0f..1f 的归一化无间断循环进度（保留 State 引用，延迟至 graphicsLayer 读取实现 0 重组）
    val infiniteTransition = rememberInfiniteTransition(label = "sync_glow_infinite")
    val cycleProgressState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sync_glow_progress"
    )

    // 步骤三：静态缓存单色微晶流光画刷，消除每一帧的 Brush 内存分配
    val glowBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                BrandBlue.copy(alpha = 0.92f),
                Color.Transparent
            )
        )
    }

    // 步骤四：通过硬件加速图层隔离，使用 graphicsLayer 驱动位移
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RectangleShape)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize()
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat()
            val beamWidthPx = totalWidthPx * 0.65f
            val density = androidx.compose.ui.platform.LocalDensity.current
            val beamWidthDp = with(density) { beamWidthPx.toDp() }

            Spacer(
                modifier = Modifier
                    .width(beamWidthDp)
                    .fillMaxHeight()
                    .graphicsLayer {
                        // 从左侧视口外 (-beamWidthPx) 平滑滑行至右侧视口外 (+totalWidthPx)
                        translationX = -beamWidthPx + (totalWidthPx + beamWidthPx) * cycleProgressState.value
                    }
                    .background(glowBrush)
            )
        }
    }
}

