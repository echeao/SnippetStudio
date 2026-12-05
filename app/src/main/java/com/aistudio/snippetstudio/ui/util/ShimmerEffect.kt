package com.aistudio.snippetstudio.ui.util

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate

private const val SHIMMER_PERIOD_PX = 600f

/**
 * 旗舰级 120Hz 柔和微光扫掠骨架屏动效 (Skeleton Shimmer Modifier)
 *
 * 【底层渲染与硬件协同原理】：
 * 1. 消除冷启动与加载白屏：在网络请求或数据库慢查询过程中，以动态微光骨架屏占据视口，极大降低用户主观等待焦虑；
 * 2. 零 GC 绘制管线：渐变 Brush 以 [TileMode.Repeated] 预记忆缓存，动画位移仅在 Draw 阶段通过
 *    Canvas translate 消费 State，绝不每帧分配 Brush，也不触发任何组合重组；
 * 3. 小米 17 屏幕视觉特调：暗黑模式下采用深邃的太空蓝黑色彩阶梯，高光处适度提升对比度，在 LTPO OLED 屏上呈现如流光般的奢华质感。
 *
 * @param isLoading 当前是否处于加载状态，若为 false 则快速旁路（Fast Return）原 Modifier，避免无谓的动画重组
 */
fun Modifier.shimmerLoading(
    isLoading: Boolean = true
): Modifier = composed {
    // 步骤一：若已结束加载，立即返回自身，注销无限动画循环以促使 LTPO 屏幕降频节能
    if (!isLoading) return@composed this

    // 步骤二：创建无限循环过渡动画状态机 (InfiniteTransition)
    val transition = rememberInfiniteTransition(label = "shimmer_transition")

    // 步骤三：驱动平移标量在完整图案周期内恒速循环（周期 1100ms，Restart 与 Linear 恒定速率平铺无缝衔接）
    val translateAnim by transition.animateFloat(
        initialValue = 0f,
        targetValue = SHIMMER_PERIOD_PX,
        animationSpec = infiniteRepeatable(
            // 采用线性匀速曲线 (LinearEasing)，确保空间平铺重启时速度向量守恒，杜绝周期接缝顿挫
            animation = tween(
                durationMillis = 1100,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_translate"
    )

    // 步骤四：通过 MaterialTheme 表面色亮度判定当前是否处于暗夜环境
    val isDark = MaterialTheme.colorScheme.surface.red < 0.5f

    // 步骤五：三段式流光渐变（两端深，中央亮）以 Repeated 平铺预记忆，全生命周期仅分配一次
    val brush = remember(isDark) {
        val shimmerColors = if (isDark) {
            listOf(
                Color(0xFF131A2B), // 底色：深海蓝黑
                Color(0xFF222D46), // 高光：微光掠过亮青蓝
                Color(0xFF131A2B)  // 尾部：回归深海蓝黑
            )
        } else {
            listOf(
                Color(0xFFE2E8F0), // 浅灰底色
                Color(0xFFF1F5F9), // 亮白微光
                Color(0xFFE2E8F0)  // 浅灰底色
            )
        }
        Brush.linearGradient(
            colors = shimmerColors,
            start = Offset.Zero,
            end = Offset(SHIMMER_PERIOD_PX, SHIMMER_PERIOD_PX),
            tileMode = TileMode.Repeated
        )
    }

    // 步骤六：位移仅在 Draw 阶段读取 State 并平移画布，零 Brush 分配、零组合重组
    this
        .clipToBounds()
        .drawBehind {
            translate(translateAnim, translateAnim) {
                drawRect(
                    brush = brush,
                    topLeft = Offset(-SHIMMER_PERIOD_PX, -SHIMMER_PERIOD_PX),
                    size = Size(
                        size.width + SHIMMER_PERIOD_PX * 2f,
                        size.height + SHIMMER_PERIOD_PX * 2f
                    )
                )
            }
        }
}
