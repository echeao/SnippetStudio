package com.aistudio.snippetstudio.ui.util

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.Constraints
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 遵循 Apple WWDC Fluid Interfaces 物理动效标准的弹簧规格预设
 * 将动画视作与物理世界的真实交互：
 * - 无动量投射的常规 UI 位移严格使用临界阻尼 (Critically Damped, 1.0f)，杜绝多余晃动与眩晕；
 * - 手势释放抛甩与微交互使用受控轻微回弹；
 * - 按键按压遵循高频快速下沉与灵动回弹。
 */
object AppleSpringSpecs {
    /**
     * 临界阻尼弹簧 (Critically Damped, dampingRatio = 1.0f)
     * 特点：绝对无超调晃动 (Zero Overshoot)，极速平顺、干净利落到位（约 160ms）。
     * 适用于：底部导航 Dock 游标滑动、Tab 页面切换、开关滑动、面板平移展开。
     */
    val CriticallyDamped = spring<Float>(
        dampingRatio = 1.0f,
        stiffness = Spring.StiffnessMedium
    )

    /**
     * 带动量投射的微回弹弹簧 (Interactive Momentum, dampingRatio = 0.85f)
     * 特点：在手指甩出 (Flick / Throw) 或拖拽释放时，敏捷复位并伴随极克制的微小物理惯性。
     * 适用于：手势抛甩卡片、Toast 弹出下落、浮层拖拽吸附。
     */
    val InteractiveMomentum = spring<Float>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMedium
    )

    /**
     * 物理按键瞬态弹簧 (Bouncy Press, dampingRatio = 0.82f, stiffness = 1500f)
     * 特点：手指按下敏捷收缩下沉，松开时如微型机械轴体清脆复位（约 120ms），彻底告别黏手与迟滞感。
     * 适用于：卡片微缩、浮动 FAB、图标按压形变。
     */
    val BouncyPress = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = Spring.StiffnessMedium
    )

    /**
     * 底部浮层与抽屉弹簧 (Sheet / Drawer Spring, dampingRatio = 0.82f, stiffness = 380f)
     * 严格遵循 Apple WWDC 2018 Fluid Interfaces 官方推荐规范 (Damping 0.8, Response 0.3s)
     * 特点：兼具大行程位移的平滑速度过渡与落定位点时的微弱果冻吸附感。
     * 适用于：底部快速新建抽屉 (QuickCreateSheet)、代码全屏查看器下落、弹窗浮层展开。
     */
    val SheetSpring = spring<Float>(
        dampingRatio = 0.82f,
        stiffness = 380f
    )

    /**
     * 泛型临界阻尼弹簧构造器（适用于 Dp、Offset、IntOffset、Float 等）
     */
    fun <T> criticallyDamped() = spring<T>(
        dampingRatio = 1.0f,
        stiffness = Spring.StiffnessMedium
    )

    /**
     * 泛型微回弹动量弹簧构造器
     */
    fun <T> momentum() = spring<T>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMediumLow
    )

    /**
     * 泛型抽屉浮层弹簧构造器
     */
    fun <T> sheet() = spring<T>(
        dampingRatio = 0.82f,
        stiffness = 380f
    )
}

/**
 * 触觉触感类型选项（深度适配小米17 CyberEngine X轴马达原生物理波形）
 */
enum class HapticStyle {
    NONE,
    TICK,
    SELECTION_TICK,    // 🌟 极轻表冠微刻度（高频晶莹透明，<3ms）
    SUBTLE,            // 超轻低语级触碰微震
    LIGHT_IMPACT,      // 🌟 轻度实体敲击（轻微动开关质感）
    CONFIRM,           // 中度机械卡扣打击
    DUAL_PHASE,        // 🌟 Apple 实体微动按键双段式触感（按下微压下沉 + 抬手清脆卡扣回弹）
    SPIN,              // 机械滚轮微感
    QUICK_RISE,        // 上升段落阻尼感
    HEAVY,             // 重度深沉质感冲击
    SUCCESS            // 经典 35ms 机械双联卡扣
}

/**
 * 物理弹簧微动效修饰符 (Physics-based Bouncy Press Modifier - Modifier.Node 零子组合实现)
 *
 * 相比旧版 `Modifier.composed`，完全消除每次挂载/重组时的子组合开销与 State 分配：
 * 1. 若传入 [interactionSource]，在 Node 协程中直接收集 PressInteraction 驱动 GPU 缩放；
 * 2. 若未传入，则在 PointerEventPass.Initial 无侵入旁路监听按下/抬起，不抢占子组件或外部点击事件；
 * 3. 通过 `placeWithLayer` 将 scaleX/scaleY 彻底隔离在 GPU 图层，120Hz 满帧且 0 重组。
 */
fun Modifier.bouncyPress(
    scaleDown: Float = 0.95f,
    interactionSource: MutableInteractionSource? = null
): Modifier = this.then(BouncyPressElement(scaleDown, interactionSource))

private data class BouncyPressElement(
    val scaleDown: Float,
    val interactionSource: MutableInteractionSource?
) : ModifierNodeElement<BouncyPressNode>() {
    override fun create(): BouncyPressNode = BouncyPressNode(scaleDown, interactionSource)

    override fun update(node: BouncyPressNode) {
        node.updateParams(scaleDown, interactionSource)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "bouncyPress"
        properties["scaleDown"] = scaleDown
        properties["interactionSource"] = interactionSource
    }
}

private class BouncyPressNode(
    private var scaleDown: Float,
    private var interactionSource: MutableInteractionSource?
) : DelegatingNode(), LayoutModifierNode {

    private val scaleAnim = Animatable(1f)
    private var interactionJob: Job? = null
    private var scaleJob: Job? = null

    private val pointerInputNode = delegate(
        SuspendingPointerInputModifierNode {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (interactionSource == null) {
                    animateScaleTo(scaleDown)
                    waitForUpOrCancellation(pass = PointerEventPass.Initial)
                    animateScaleTo(1f)
                }
            }
        }
    )

    override fun onAttach() {
        super.onAttach()
        startCollectingInteractions()
    }

    override fun onDetach() {
        interactionJob?.cancel()
        interactionJob = null
        scaleJob?.cancel()
        scaleJob = null
        super.onDetach()
    }

    fun updateParams(newScaleDown: Float, newInteractionSource: MutableInteractionSource?) {
        val sourceChanged = interactionSource !== newInteractionSource
        scaleDown = newScaleDown
        interactionSource = newInteractionSource
        if (sourceChanged && isAttached) {
            startCollectingInteractions()
        }
    }

    private fun startCollectingInteractions() {
        interactionJob?.cancel()
        interactionJob = null
        val source = interactionSource ?: return
        interactionJob = coroutineScope.launch {
            var activePressCount = 0
            source.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        activePressCount++
                        animateScaleTo(scaleDown)
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        activePressCount = (activePressCount - 1).coerceAtLeast(0)
                        if (activePressCount == 0) {
                            animateScaleTo(1f)
                        }
                    }
                }
            }
        }
    }

    private fun animateScaleTo(target: Float) {
        if (!isAttached) return
        scaleJob?.cancel()
        scaleJob = coroutineScope.launch {
            scaleAnim.animateTo(
                targetValue = target,
                animationSpec = AppleSpringSpecs.BouncyPress
            )
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
            }
        }
    }
}

/**
 * 整合了 Apple WWDC Fluid Interfaces 物理弹簧按压反馈与 Xiaomi 17 CyberEngine 仿生触觉系统
 * （Modifier.Node 零子组合重构版）：
 * 1. 【零子组合开销】：全项目近 200 处调用不再经过 `Modifier.composed`，大幅降低列表滚动首帧组合耗时；
 * 2. 【物理视觉跟随】：按压时通过 GPU `placeWithLayer` 瞬态微缩沉降，松手或被父级滚动接管时弹性回弹，120Hz 零重组；
 * 3. 【滑动零误震】：仅在 `detectTapGestures` 有效点击确认时发射单次机械卡扣，滚动时马达保持绝对静默；
 * 4. 【完整无障碍与测试语义】：通过 `SemanticsModifierNode` 暴露 `Role.Button`、`onClick` 与 `onLongClick`。
 */
fun Modifier.bouncyClickable(
    enabled: Boolean = true,
    scaleDown: Float = 0.95f,
    hapticStyle: HapticStyle = HapticStyle.LIGHT_IMPACT,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit
): Modifier = this.then(
    BouncyClickableElement(
        enabled = enabled,
        scaleDown = scaleDown,
        hapticStyle = hapticStyle,
        onLongClick = onLongClick,
        onClick = onClick
    )
)

private class BouncyClickableElement(
    val enabled: Boolean,
    val scaleDown: Float,
    val hapticStyle: HapticStyle,
    val onLongClick: (() -> Unit)?,
    val onClick: () -> Unit
) : ModifierNodeElement<BouncyClickableNode>() {
    override fun create(): BouncyClickableNode = BouncyClickableNode(
        enabled = enabled,
        scaleDown = scaleDown,
        hapticStyle = hapticStyle,
        onLongClick = onLongClick,
        onClick = onClick
    )

    override fun update(node: BouncyClickableNode) {
        node.updateParams(
            enabled = enabled,
            scaleDown = scaleDown,
            hapticStyle = hapticStyle,
            onLongClick = onLongClick,
            onClick = onClick
        )
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is BouncyClickableElement) return false
        return enabled == other.enabled &&
            scaleDown == other.scaleDown &&
            hapticStyle == other.hapticStyle &&
            onLongClick == other.onLongClick &&
            onClick == other.onClick
    }

    override fun hashCode(): Int {
        var result = enabled.hashCode()
        result = 31 * result + scaleDown.hashCode()
        result = 31 * result + hapticStyle.hashCode()
        result = 31 * result + (onLongClick?.hashCode() ?: 0)
        result = 31 * result + onClick.hashCode()
        return result
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "bouncyClickable"
        properties["enabled"] = enabled
        properties["scaleDown"] = scaleDown
        properties["hapticStyle"] = hapticStyle
        properties["hasLongClick"] = onLongClick != null
    }
}

private class BouncyClickableNode(
    private var enabled: Boolean,
    private var scaleDown: Float,
    private var hapticStyle: HapticStyle,
    private var onLongClick: (() -> Unit)?,
    private var onClick: () -> Unit
) : DelegatingNode(),
    LayoutModifierNode,
    SemanticsModifierNode,
    CompositionLocalConsumerModifierNode {

    private val scaleAnim = Animatable(1f)
    private var scaleJob: Job? = null
    private var cachedHaptics: AppHapticFeedback? = null

    private val pointerInputNode = delegate(
        SuspendingPointerInputModifierNode {
            val hasLongPress = onLongClick != null
            detectTapGestures(
                onPress = {
                    if (!enabled) return@detectTapGestures
                    animateScaleTo(scaleDown)
                    try {
                        tryAwaitRelease()
                    } finally {
                        animateScaleTo(1f)
                    }
                },
                onLongPress = if (hasLongPress) {
                    {
                        if (enabled) {
                            triggerLongClick()
                        }
                    }
                } else {
                    null
                },
                onTap = {
                    if (enabled) {
                        triggerClick()
                    }
                }
            )
        }
    )

    override fun onDetach() {
        scaleJob?.cancel()
        scaleJob = null
        cachedHaptics = null
        super.onDetach()
    }

    fun updateParams(
        enabled: Boolean,
        scaleDown: Float,
        hapticStyle: HapticStyle,
        onLongClick: (() -> Unit)?,
        onClick: () -> Unit
    ) {
        val longClickPresenceChanged = (this.onLongClick != null) != (onLongClick != null)
        val disabledNow = this.enabled && !enabled
        this.enabled = enabled
        this.scaleDown = scaleDown
        this.hapticStyle = hapticStyle
        this.onLongClick = onLongClick
        this.onClick = onClick
        if (disabledNow && isAttached) {
            animateScaleTo(1f)
        }
        if (longClickPresenceChanged) {
            pointerInputNode.resetPointerInputHandler()
        }
    }

    private fun resolveHaptics(): AppHapticFeedback? {
        if (!isAttached) return null
        return cachedHaptics ?: AppHapticFeedback(
            context = currentValueOf(LocalContext),
            composeHaptics = currentValueOf(LocalHapticFeedback)
        ).also { cachedHaptics = it }
    }

    private fun performClickHaptic() {
        if (!enabled || hapticStyle == HapticStyle.NONE) return
        val haptics = resolveHaptics() ?: return
        when (hapticStyle) {
            HapticStyle.SELECTION_TICK -> haptics.selectionTick()
            HapticStyle.LIGHT_IMPACT -> haptics.lightImpact()
            HapticStyle.TICK -> haptics.tick()
            HapticStyle.SUBTLE -> haptics.subtle()
            HapticStyle.CONFIRM -> haptics.confirm()
            // 触控表面收敛为单次干脆扎实的机械轴体触底确认，告别按下抬起双震拖沓
            HapticStyle.DUAL_PHASE -> haptics.confirm()
            HapticStyle.SPIN -> haptics.spin()
            HapticStyle.QUICK_RISE -> haptics.quickRise()
            HapticStyle.HEAVY -> haptics.heavy()
            HapticStyle.SUCCESS -> haptics.success()
            HapticStyle.NONE -> Unit
        }
    }

    private fun triggerClick() {
        performClickHaptic()
        onClick()
    }

    private fun triggerLongClick() {
        resolveHaptics()?.heavy()
        onLongClick?.invoke()
    }

    private fun animateScaleTo(target: Float) {
        if (!isAttached) return
        scaleJob?.cancel()
        scaleJob = coroutineScope.launch {
            scaleAnim.animateTo(
                targetValue = target,
                animationSpec = AppleSpringSpecs.BouncyPress
            )
        }
    }

    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                val s = scaleAnim.value
                scaleX = s
                scaleY = s
            }
        }
    }

    override val shouldMergeDescendantSemantics: Boolean = true

    override fun SemanticsPropertyReceiver.applySemantics() {
        role = Role.Button
        if (!enabled) {
            disabled()
        }
        onClick(action = {
            if (enabled) {
                triggerClick()
                true
            } else {
                false
            }
        })
        if (onLongClick != null) {
            onLongClick(action = {
                if (enabled) {
                    triggerLongClick()
                    true
                } else {
                    false
                }
            })
        }
    }
}
