package com.aistudio.snippetstudio.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 零第三方依赖 · 原生 Jetpack Compose GPU 实时局部毛玻璃采样源状态 (HyperOsBackdropState)
 *
 * 底层基于 Android 12+ (API 31+) 硬件 RenderNode (`GraphicsLayer`) 与 `BlurEffect`：
 * 1. 通过 [hyperOsBackdropSource] 将背景内容录制进 GPU DisplayList，零 CPU 像素拷贝；
 * 2. 同级前景浮层通过 [hyperOsBackdropGlass] 仅截取并模糊自身矩形/圆形覆盖区域的实时像素；
 * 3. Android 11 及以下或关闭设置开关时，自动降级为高质感暖瓷/暗晶底板，0 额外开销。
 */
@Stable
class HyperOsBackdropState(
    val sourceLayer: GraphicsLayer
) {
    var sourceRootOffset by mutableStateOf(Offset.Zero)
    var hasRecorded by mutableStateOf(false)

    /**
     * 底层背景源绘制版本号（刻意不走 SnapshotState，避免在 drawWithContent 绘制阶段触发写状态循环）
     * 每次 [hyperOsBackdropSource] 重新录制 sourceLayer 时单调递增
     */
    var sourceVersion: Long = 0L
        internal set
}

/**
 * 零 GC 毛玻璃重录节流闸门 (GlassBlurRecordGate)
 *
 * 通过 `remember` 缓存单一可变实例，在绘制阶段比对决定模糊结果的 7 项签名参数：
 * 底层版本号、相对偏移 `(dx, dy)`、采样尺寸 `(width, height)`、模糊半径与不透明基底色。
 * 当底层静止且浮岛几何未变（例如弹窗内点击按钮变色、打字、水波纹重绘）时，
 * 直接复用 GPU 已缓存的 `blurLayer` RenderNode，避免每帧重复录制与高斯模糊计算。
 */
internal class GlassBlurRecordGate {
    private var initialized: Boolean = false
    private var lastSourceVersion: Long = -1L
    private var lastDx: Float = Float.NaN
    private var lastDy: Float = Float.NaN
    private var lastWidth: Float = Float.NaN
    private var lastHeight: Float = Float.NaN
    private var lastBlurPx: Float = Float.NaN
    private var lastBaseColorArgb: Int = 0

    /**
     * 判断本次绘制是否需要重新执行 `blurLayer.record`，并在需要重录时原地更新快照签名（0 临时对象分配）
     *
     * @return true 表示采样参数已变化，需要重新录制；false 表示完全命中缓存，可直接复用 `blurLayer`
     */
    fun shouldRecordAndMark(
        sourceVersion: Long,
        dx: Float,
        dy: Float,
        width: Float,
        height: Float,
        blurPx: Float,
        baseColorArgb: Int
    ): Boolean {
        val hit = initialized &&
            lastSourceVersion == sourceVersion &&
            lastDx == dx &&
            lastDy == dy &&
            lastWidth == width &&
            lastHeight == height &&
            lastBlurPx == blurPx &&
            lastBaseColorArgb == baseColorArgb
        if (hit) return false

        initialized = true
        lastSourceVersion = sourceVersion
        lastDx = dx
        lastDy = dy
        lastWidth = width
        lastHeight = height
        lastBlurPx = blurPx
        lastBaseColorArgb = baseColorArgb
        return true
    }
}

@Composable
fun rememberHyperOsBackdropState(): HyperOsBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { HyperOsBackdropState(layer) }
}

/**
 * 全局实时毛玻璃源状态（由同级背景层提供，禁止子节点对自身祖先递归采样）
 */
val LocalAppBackdropState = compositionLocalOf<HyperOsBackdropState?> { null }

/**
 * 全局「毛玻璃通透特效」总开关（支持设置页零重启实时切换）
 */
val LocalGlassBlurEnabled = compositionLocalOf { true }

/**
 * 将背景内容层标记为实时毛玻璃 GPU 采样源
 */
@Composable
fun Modifier.hyperOsBackdropSource(state: HyperOsBackdropState): Modifier {
    val blurEnabled = LocalGlassBlurEnabled.current
    if (!blurEnabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        return this
    }
    return this
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                state.sourceRootOffset = coords.positionInRoot()
            }
        }
        .drawWithContent {
            if (size.width > 1f && size.height > 1f) {
                state.sourceLayer.record {
                    this@drawWithContent.drawContent()
                }
                state.sourceVersion += 1L
                if (!state.hasRecorded) {
                    state.hasRecorded = true
                }
                drawLayer(state.sourceLayer)
            } else {
                drawContent()
            }
        }
}

/**
 * HyperOS 4 全局实时透底真毛玻璃修饰符 (hyperOsBackdropGlass)
 *
 * 1. Android 12+（Xiaomi 17 Android 15/16）执行实时硬件 GPU 局部背景模糊；
 * 2. 严格遵循 `shadow(clip = false) -> clip -> GPU backdrop blur + tint -> specular rim border` 顺序，零灰边伪影；
 * 3. 开启 [enableLiquidSheen] 时额外叠加菲涅尔液态玻璃斜向折射高光（专为双环扇形圆球定制）。
 */
@Composable
fun Modifier.hyperOsBackdropGlass(
    shape: Shape,
    isDark: Boolean,
    blurRadius: Dp = 22.dp,
    tintAlphaLight: Float = 0.72f,
    tintAlphaDark: Float = 0.68f,
    shadowElevation: Dp = if (isDark) 12.dp else 10.dp,
    enableLiquidSheen: Boolean = false,
    accentRimColor: Color? = null,
    overrideBackdropState: HyperOsBackdropState? = null
): Modifier {
    val backdropState = overrideBackdropState ?: LocalAppBackdropState.current
    val blurEnabled = LocalGlassBlurEnabled.current
    val useRealBlur = backdropState != null && blurEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }

    val blurLayer = if (useRealBlur) rememberGraphicsLayer() else null
    // 与 blurLayer 实例绑定生命周期：仅当采样参数或底层版本变更时才重录，避免静态浮岛内部重绘反复触发 GPU 模糊
    val blurRecordGate = remember(blurLayer) { GlassBlurRecordGate() }
    // 缓存硬件模糊效果实例，避免在 drawWithContent 每帧重绘循环中重复分配 BlurEffect 对象（符合 Xiaomi 17 零 GC 规范）
    val blurEffect = remember(useRealBlur, blurPx) {
        if (useRealBlur) BlurEffect(blurPx, blurPx, TileMode.Clamp) else null
    }
    var myRootOffset by remember { mutableStateOf(Offset.Zero) }

    val opaqueBackdropBase = if (isDark) {
        Color(0xFF0A0B0E)
    } else {
        Color(0xFFF3F4F6)
    }

    val tintOverlayColor = if (isDark) {
        Color(0xFF1A1C22).copy(alpha = tintAlphaDark)
    } else {
        Color(0xFFFFFFFF).copy(alpha = tintAlphaLight)
    }

    val fallbackFill = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(listOf(Color(0xF522242A), Color(0xFA16181D)))
        } else {
            Brush.verticalGradient(listOf(Color(0xFCFFFFFF), Color(0xFAF9FAFB)))
        }
    }

    val liquidSheenBrush = remember(isDark, enableLiquidSheen) {
        if (!enableLiquidSheen) null
        else if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.28f),
                    Color.White.copy(alpha = 0.05f),
                    Color.Transparent,
                    Color.White.copy(alpha = 0.12f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.72f),
                    Color.White.copy(alpha = 0.16f),
                    Color.Transparent,
                    Color.White.copy(alpha = 0.34f)
                )
            )
        }
    }

    val rimBorder = remember(isDark, accentRimColor, enableLiquidSheen) {
        if (accentRimColor != null) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (isDark) 0.48f else 0.92f),
                    accentRimColor.copy(alpha = if (isDark) 0.50f else 0.36f)
                )
            )
        } else if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = if (enableLiquidSheen) 0.36f else 0.22f),
                    Color.White.copy(alpha = 0.07f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.94f),
                    Color(0x1E18181B)
                )
            )
        }
    }

    var mod = this
    if (shadowElevation > 0.dp) {
        mod = mod.shadow(
            elevation = shadowElevation,
            shape = shape,
            clip = false,
            ambientColor = Color.Black.copy(alpha = if (isDark) 0.44f else 0.10f),
            spotColor = Color.Black.copy(alpha = if (isDark) 0.54f else 0.14f)
        )
    }
    mod = mod.clip(shape)

    mod = if (useRealBlur && blurLayer != null && blurEffect != null) {
        mod
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    myRootOffset = coords.positionInRoot()
                }
            }
            .drawWithContent {
                if (backdropState.hasRecorded && size.width > 1f && size.height > 1f) {
                    val dx = myRootOffset.x - backdropState.sourceRootOffset.x
                    val dy = myRootOffset.y - backdropState.sourceRootOffset.y
                    if (blurLayer.renderEffect != blurEffect) {
                        blurLayer.renderEffect = blurEffect
                    }
                    val needsRecord = blurRecordGate.shouldRecordAndMark(
                        sourceVersion = backdropState.sourceVersion,
                        dx = dx,
                        dy = dy,
                        width = size.width,
                        height = size.height,
                        blurPx = blurPx,
                        baseColorArgb = opaqueBackdropBase.toArgb()
                    )
                    if (needsRecord) {
                        blurLayer.record {
                            // 先用不透明基底填满采样画布，杜绝 sourceLayer 透明区域在模糊后残留透明通道，
                            // 避免底层未模糊的锐利文字（如编辑页标题、主屏搜索框）穿透 1-tintAlpha 漏出
                            drawRect(color = opaqueBackdropBase)
                            translate(left = -dx, top = -dy) {
                                drawLayer(backdropState.sourceLayer)
                            }
                        }
                    }
                    // 确保毛玻璃层最终输出 alpha = 1.0，彻底消除边缘/首帧锐利穿透
                    drawRect(color = opaqueBackdropBase)
                    drawLayer(blurLayer)
                    drawRect(color = tintOverlayColor)
                    if (liquidSheenBrush != null) {
                        drawRect(brush = liquidSheenBrush)
                    }
                } else {
                    drawRect(brush = fallbackFill)
                }
                drawContent()
            }
    } else {
        var fb = mod.background(fallbackFill)
        if (liquidSheenBrush != null) {
            fb = fb.background(liquidSheenBrush)
        }
        fb
    }

    return mod.border(
        width = if (enableLiquidSheen) 1.05.dp else 0.8.dp,
        brush = rimBorder,
        shape = shape
    )
}
