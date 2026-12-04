package com.example.ui.util

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset

/**
 * Xiaomi 17 & HyperOS 澎湃原装级物理动效预设体系 (HyperOS Fluid Spring Specs)
 *
 * 遵循小米澎湃OS（HyperOS）系统级动效哲学：
 * 1. 【自然物理与连续性 (Continuity)】：以质量、刚度与阻尼驱动真实物理反馈，随时响应用户二次输入并可无级打断（Interruptible）；
 * 2. 【临界阻尼防眩晕 (Zero Overshoot)】：大行程位移（如页面切换、Tab栏游标）严格采用临界阻尼（dampingRatio = 1.0f），到位干净利落，杜绝晃动；
 * 3. 【流体展翼微回弹 (Subtle Bounce)】：视窗弹出、微晶浮岛展开与气泡提示在收敛末端带有 0.82f~0.85f 的轻微回弹，赋予界面生命力；
 * 4. 【120Hz LTPO 满帧与零 GC】：所有动效状态严格在 GPU 图层（graphicsLayer）消费，动画完成后状态归零，屏幕立刻降频至 1Hz 深度节能。
 */
object HyperOsSpringSpecs {

    /**
     * HyperOS 退场专用流体贝塞尔曲线 (Emphasized Exit Easing)
     * 快起柔收：前 40% 迅速脱离视觉焦点响应手势，后 60% 丝滑减速消融，无临界阻尼弹簧的长尾空等感。
     */
    val WindowExitEasing = CubicBezierEasing(0.22f, 0.0f, 0.12f, 1.0f)

    /**
     * 全屏与浮岛视窗流体进场弹簧 (Window Enter Spring)
     * 刚度 400f，阻尼比 0.88f，收敛阈值 0.002f
     * 特点：初速度敏捷爆发，大视窗展开克制稳健、无明显晃动感，并在接近终点时精准收敛以协助 LTPO 降频。
     */
    val WindowEnter = spring<Float>(
        dampingRatio = 0.88f,
        stiffness = 400f,
        visibilityThreshold = 0.002f
    )

    /**
     * 全屏与浮岛视窗干脆退场动效 (Window Exit Spec)
     * 220ms 流体贝塞尔曲线：快起柔收，配合圆角微缩与非线性淡出，彻底消除临界阻尼尾段拖尾与终点硬切感。
     */
    val WindowExit: AnimationSpec<Float> = tween(
        durationMillis = 220,
        easing = WindowExitEasing
    )

    /**
     * Tab 页面空间位移连续弹簧 (Tab Continuous Fluid Spring)
     * 临界阻尼 1.0f，刚度 480f
     * 特点：严格零超调、零眩晕（Zero Overshoot），支持在切页过程中随时响应反向或连续点击。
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
     * 临界阻尼 1.0f，刚度 500f，0.5f 像素能效阈值
     * 特点：游标在不同槽位间飞驰时精准吸附到位，彻底告别晃荡感，并在接近目标 0.5px 时及时收敛协助 LTPO 1Hz 降频。
     */
    val DockPill = spring<Float>(
        dampingRatio = 1.0f,
        stiffness = 500f,
        visibilityThreshold = 0.5f
    )

    /**
     * 底栏与操作项图标激活微动弹簧 (Dock Icon Tactile Bounce)
     * 阻尼 0.68f，刚度 580f
     * 特点：选中瞬间带有克制活泼的微弹跳，模拟澎湃OS微动图标响应。
     */
    val DockIconBounce = spring<Float>(
        dampingRatio = 0.68f,
        stiffness = 580f
    )

    /**
     * 触控实体微动按压弹簧 (Bouncy Tactile Press)
     * 阻尼 0.80f，刚度 620f
     * 特点：配合 Xiaomi 17 CyberEngine X 轴马达的 Pointer-Down 零延迟机制，按下瞬间迅速下沉，松手如机械轴体清脆弹起。
     */
    val BouncyTactile = spring<Float>(
        dampingRatio = 0.80f,
        stiffness = 620f
    )

    /**
     * 灵动展翼流体拉伸弹簧 (Island Wing Expand)
     * 阻尼 0.78f，刚度 420f
     * 特点：灵动岛展开与收拢时的张力形变。
     */
    val IslandWing = spring<Float>(
        dampingRatio = 0.78f,
        stiffness = 420f
    )

    /**
     * 泛型临界阻尼物理弹簧构造器
     */
    fun <T> criticallyDamped(stiffness: Float = 500f) = spring<T>(
        dampingRatio = 1.0f,
        stiffness = stiffness
    )

    /**
     * 泛型流体回弹物理弹簧构造器
     */
    fun <T> fluidBouncy(dampingRatio: Float = 0.84f, stiffness: Float = 420f) = spring<T>(
        dampingRatio = dampingRatio,
        stiffness = stiffness
    )

    /**
     * 列表项重排临界阻尼弹簧 (List Item Placement Spring)
     * 筛选、切换目录或排序时卡片无晃动平滑归位，契合 120Hz 高刷列表质感。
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
 * 卡片/按钮视觉锚点上报器 (Window 坐标系像素中心点)：
 * 点击卡片时零滚动开销上报自身窗口中心，用于驱动全屏详情/编辑页从原卡片位置自然展开与归位。
 */
val LocalTransitionAnchorRecorder = compositionLocalOf<((Offset) -> Unit)?> { null }
