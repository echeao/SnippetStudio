package com.aistudio.snippetstudio.ui.util

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * Xiaomi 17 & HyperOS 澎湃原装级物理动效预设体系 (HyperOS Fluid Spring Specs)
 *
 * 遵循小米澎湃OS（HyperOS）系统级动效哲学：
 * 1. 【自然物理与连续性 (Continuity)】：以质量、刚度与阻尼驱动真实物理反馈，随时响应用户二次输入并可无级打断（Interruptible）；
 * 2. 【临界阻尼防眩晕 (Zero Overshoot)】：大行程位移（如页面切换、Tab栏游标）严格采用临界阻尼（dampingRatio = 1.0f），到位干净利落，杜绝晃动；
 * 3. 【流体展翼微回弹 (Subtle Bounce)】：视窗弹出、微晶浮岛展开与气泡提示在收敛末端带有轻微弹性，赋予界面生命力；
 * 4. 【120Hz LTPO 满帧与零 GC】：所有动效状态严格在 GPU 图层（graphicsLayer）消费，动画完成后状态归零，屏幕立刻降频至 1Hz 深度节能。
 */
object HyperOsSpringSpecs {

    /**
     * HyperOS 退场备用流体贝塞尔曲线
     */
    val WindowExitEasing = CubicBezierEasing(0.22f, 0.0f, 0.12f, 1.0f)

    /**
     * 全屏与浮岛视窗流体进场弹簧 (Window Enter Spring)
     * 刚度 430f，阻尼比 0.90f，收敛阈值 0.002f
     * 特点：初速度敏捷爆发，容器从卡片原地撑开稳健利落，接近终点时精准收敛以协助 LTPO 1Hz 降频。
     */
    val WindowEnter = spring<Float>(
        dampingRatio = 0.90f,
        stiffness = 430f,
        visibilityThreshold = 0.002f
    )

    /**
     * 全屏视窗干脆物理退场弹簧 (Window Exit Spring)
     * 刚度 560f，近临界阻尼 0.96f：相比固定时长 tween，在预测性返回松手接力时能自然衔接速度，
     * 归位精准干净、无尾段拖泥带水。
     */
    val WindowExit: AnimationSpec<Float> = spring(
        dampingRatio = 0.96f,
        stiffness = 560f,
        visibilityThreshold = 0.002f
    )

    /**
     * Tab 页面空间位移连续弹簧 (Tab Continuous Fluid Spring)
     */
    val TabFluidOffset = spring<IntOffset>(
        dampingRatio = 1.0f,
        stiffness = 480f
    )

    val TabFluidFloat = spring<Float>(
        dampingRatio = 1.0f,
        stiffness = 480f
    )

    /**
     * 底部导航 Dock 游标流动弹簧 (Dock Pill Spring)
     */
    val DockPill = spring<Float>(
        dampingRatio = 1.0f,
        stiffness = 500f,
        visibilityThreshold = 0.5f
    )

    /**
     * 底栏与操作项图标激活微动弹簧 (Dock Icon Tactile Bounce)
     */
    val DockIconBounce = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = 580f
    )

    /**
     * 触控实体微动按压弹簧 (Bouncy Tactile Press)
     */
    val BouncyTactile = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 620f
    )

    /**
     * 灵动展翼流体拉伸弹簧 (Island Wing Expand)
     */
    val IslandWing = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 420f
    )

    fun <T> criticallyDamped(stiffness: Float = 500f) = spring<T>(
        dampingRatio = 1.0f,
        stiffness = stiffness
    )

    fun <T> fluidBouncy(dampingRatio: Float = 0.84f, stiffness: Float = 420f) = spring<T>(
        dampingRatio = dampingRatio,
        stiffness = stiffness
    )

    /**
     * 列表项重排临界阻尼弹簧 (List Item Placement Spring)
     */
    val ListItemPlacement = spring<IntOffset>(
        dampingRatio = 1.0f,
        stiffness = 460f
    )

    val ListItemFade = spring<Float>(
        dampingRatio = 1.0f,
        stiffness = 520f
    )
}

/**
 * 卡片/按钮视觉锚点几何快照 (Window 坐标系像素矩形)
 * 用于驱动全屏编辑页与检视器从原卡片真实边界平滑生长，关闭时精准缩回原卡片矩形框。
 */
@Immutable
data class CardTransitionAnchor(
    val boundsInWindow: Rect,
    val cornerRadiusDp: Float = 20f,
    val snippetId: Long? = null
) {
    val center: Offset get() = boundsInWindow.center
}

/**
 * 卡片/按钮视觉锚点上报器 (Window 坐标系矩形快照)
 */
val LocalTransitionAnchorRecorder = compositionLocalOf<((CardTransitionAnchor) -> Unit)?> { null }

/**
 * 当前正在执行容器变换的卡片交接状态提供器：(activeSnippetId, transitionProgress)
 * 仅在列表卡片的 `graphicsLayer` 内部延迟读取，实现 0 重组无缝隐身与归位显影交接。
 */
val LocalCardTransitionHandoff = compositionLocalOf<(() -> Pair<Long?, Float>)?> { null }

/**
 * 纯 GPU 零重排容器变换动态裁剪形状 (CardContainerTransformClipShape)
 *
 * 在 `graphicsLayer` 均匀缩放（防文字拉伸）的基础上，按 `progress` 实时插值可视窗口高度与连续圆角：
 * - `p = 0f` 时在屏幕上的可视外框与原卡片 `boundsInWindow` 及 `cornerRadiusDp` 像素级吻合；
 * - `p = 1f` 时平滑延展为满屏并贴合 Xiaomi 17 物理大 R 角（36dp）。
 */
class CardContainerTransformClipShape(
    private val progressProvider: () -> Float,
    private val anchor: CardTransitionAnchor?,
    private val screenCornerRadiusDp: Float = 36f
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val p = progressProvider().coerceIn(0f, 1f)
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) {
            return Outline.Rectangle(Rect(0f, 0f, w, h))
        }

        val screenCornerPx = with(density) { screenCornerRadiusDp.dp.toPx() }
        if (anchor == null || anchor.boundsInWindow.width <= 1f || anchor.boundsInWindow.height <= 1f) {
            val r = lerp(with(density) { 28.dp.toPx() }, screenCornerPx, p)
            return Outline.Rounded(RoundRect(0f, 0f, w, h, CornerRadius(r, r)))
        }

        val startScale = (anchor.boundsInWindow.width / w).coerceIn(0.42f, 0.94f)
        val cardCornerPx = with(density) { anchor.cornerRadiusDp.dp.toPx() }
        // 在未缩放坐标系下计算初始裁剪高度，使得乘以 startScale 后在屏幕上精准等于卡片物理高度
        val startClipHeight = (anchor.boundsInWindow.height / startScale).coerceIn(h * 0.14f, h)
        val currentClipHeight = lerp(startClipHeight, h, p)
        val top = ((h - currentClipHeight) * 0.5f).coerceAtLeast(0f)
        val bottom = (top + currentClipHeight).coerceAtMost(h)
        // 反算未缩放圆角，使屏幕上视觉圆角从卡片 20dp 平滑过渡到 Xiaomi 17 36dp
        val startUnscaledCorner = (cardCornerPx / startScale).coerceAtMost(currentClipHeight * 0.48f)
        val currentCorner = lerp(startUnscaledCorner, screenCornerPx, p)

        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = top,
                right = w,
                bottom = bottom,
                cornerRadius = CornerRadius(currentCorner, currentCorner)
            )
        )
    }
}

/**
 * 应用 HyperOS 4 真·卡片矩形容器变换 GPU 图层修饰符 (hyperOsCardContainerTransform)
 *
 * 1. 全程固定 `TransformOrigin.Center`，侧滑预测性返回与松手提交退出零跳变；
 * 2. 均匀缩放 + 动态裁剪矩形，杜绝内容压扁变形；
 * 3. 满屏静止帧自动关闭 clip，零额外 GPU 开销。
 */
fun Modifier.hyperOsCardContainerTransform(
    progressProvider: () -> Float,
    anchor: CardTransitionAnchor?,
    clipShape: Shape,
    predictiveBackProgressProvider: () -> Float = { 0f },
    predictiveSwipeEdgeProvider: () -> Float = { 1f },
    isDismissingProvider: () -> Boolean = { false }
): Modifier = this.graphicsLayer {
    val rawProgress = progressProvider()
    val clamped = rawProgress.coerceIn(0f, 1f)
    val backP = predictiveBackProgressProvider().coerceIn(0f, 1f)
    val isDismissing = isDismissingProvider()

    transformOrigin = TransformOrigin.Center

    val w = size.width
    val h = size.height
    val hasValidAnchor = anchor != null &&
        anchor.boundsInWindow.width > 1f &&
        anchor.boundsInWindow.height > 1f &&
        w > 1f && h > 1f

    val startScale = if (hasValidAnchor) {
        (anchor!!.boundsInWindow.width / w).coerceIn(0.42f, 0.94f)
    } else {
        0.88f
    }

    val currentScale = lerp(startScale, 1f, rawProgress).coerceIn(0.35f, 1.04f)
    scaleX = currentScale
    scaleY = currentScale

    if (hasValidAnchor) {
        val anchorCenter = anchor!!.boundsInWindow.center
        val offsetFromCenterX = anchorCenter.x - w * 0.5f
        val offsetFromCenterY = anchorCenter.y - h * 0.5f
        // 锚点精确归位轨迹 + 预测性侧滑阻尼跟手（松手后 backP 平滑归零，彻底消除瞬移跳变）
        translationX = (1f - rawProgress) * offsetFromCenterX +
            backP * predictiveSwipeEdgeProvider() * w * 0.085f
        translationY = (1f - rawProgress) * offsetFromCenterY
    } else {
        translationX = backP * predictiveSwipeEdgeProvider() * w * 0.085f
        translationY = (1f - rawProgress) * h * 0.08f
    }

    shape = clipShape
    clip = clamped < 0.996f || backP > 0.001f

    // 进场前 18% 快速显影承接原卡片，退场最后 18% 丝滑淡出交接给原卡片
    alpha = if (isDismissing) {
        ((clamped - 0.05f) / 0.22f).coerceIn(0f, 1f)
    } else if (backP > 0.001f) {
        1f
    } else {
        (clamped / 0.20f).coerceIn(0f, 1f)
    }
}
