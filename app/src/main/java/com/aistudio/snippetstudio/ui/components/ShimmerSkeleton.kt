package com.aistudio.snippetstudio.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.dp
import com.aistudio.snippetstudio.ui.theme.hyperNoteCardSurface
import com.aistudio.snippetstudio.ui.theme.ShimmerState
import com.aistudio.snippetstudio.ui.theme.rememberShimmerState

/**
 * 旗舰级流光骨架屏微动效修饰符（支持注入共享 [ShimmerState]，杜绝动画实例膨胀）
 *
 * 【性能优化建议】：
 * 当屏幕中存在多个骨架屏元素（如一个卡片内部有 5~8 个占位块）时，
 * 强烈推荐在外层通过 [rememberShimmerState] 创建单一的共享状态并逐层透传，
 * 这样可以将多个独立的无限动画调度合并为单一调度管线，节约系统 CPU/GPU 开销；
 * 渐变 Brush 预记忆零分配，位移仅在 Draw 阶段平移画布消费 State，
 * 保证小米 17 LTPO 屏幕在加载过程中依然保持满帧与低能耗。
 *
 * @param shimmer 共享的微光动效状态
 * @param shape 占位块的圆角几何形状
 */
fun Modifier.shimmerPlaceholder(
    shimmer: ShimmerState,
    shape: Shape = RoundedCornerShape(8.dp)
): Modifier {
    // 步骤一：圆角几何裁剪
    // 步骤二：Draw 阶段平移预记忆渐变画刷背景（零 Brush 分配、零组合重组）
    return this
        .clip(shape)
        .drawBehind {
            val period = shimmer.periodPx
            val offset = shimmer.currentOffset
            translate(offset, offset) {
                drawRect(
                    brush = shimmer.brush,
                    topLeft = Offset(-period, -period),
                    size = Size(
                        size.width + period * 2f,
                        size.height + period * 2f
                    )
                )
            }
        }
}

/**
 * 兼容单组件快速调用的修饰符重载
 *
 * @param shape 占位块圆角
 * @param isDark 是否处于暗夜模式
 */
@Composable
fun Modifier.shimmerPlaceholder(
    shape: Shape = RoundedCornerShape(8.dp),
    isDark: Boolean = true
): Modifier {
    // 自动在当前 Composable 作用域内创建专属的微光状态
    val shimmer = rememberShimmerState(isDark = isDark)
    return this.shimmerPlaceholder(shimmer = shimmer, shape = shape)
}

/**
 * 标准与瀑布流笔记/代码卡片的骨架屏占位（SnippetCardSkeleton）
 * 严格对齐新版 HyperOS 4 去框化净面 [SnippetCard] 结构：标题行 + 轻摘要文本行 + 单行弱化元信息底行，
 * 避免加载完成切换实体卡片时发生排版高度与视觉跳变。
 *
 * @param isDark 是否使用深色主题调色
 * @param isMasonryStyle 是否处于双列瀑布流紧凑形态
 * @param modifier 外部布局修饰符
 */
@Composable
fun SnippetCardSkeleton(
    isDark: Boolean,
    isMasonryStyle: Boolean = false,
    modifier: Modifier = Modifier
) {
    // 步骤一：在卡片作用域内生成单例微光状态，子元素全量复用
    val shimmer = rememberShimmerState(isDark = isDark)
    val cardShape = RoundedCornerShape(20.dp)
    val horizontalPad = if (isMasonryStyle) 14.dp else 17.dp
    val verticalPad = if (isMasonryStyle) 12.dp else 14.dp

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .hyperNoteCardSurface(
                isDark = isDark,
                shape = cardShape
            ),
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = horizontalPad, vertical = verticalPad)
        ) {
            // 步骤二：极简标题行骨架（左侧标题条 62% + 右侧更多微点）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.62f)
                        .height(if (isMasonryStyle) 15.dp else 16.dp)
                        .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(5.dp))
                )
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .shimmerPlaceholder(shimmer = shimmer, shape = CircleShape)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 步骤三：去框化轻摘要行骨架（不带旧版嵌套代码黑框）
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.94f)
                    .height(12.dp)
                    .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .height(12.dp)
                    .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
            )
            if (isMasonryStyle) {
                Spacer(modifier = Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.54f)
                        .height(12.dp)
                        .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 步骤四：底部单行弱化元信息条（语言微点 + 时间与分类 + 右侧微同步态）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .shimmerPlaceholder(shimmer = shimmer, shape = CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .width(if (isMasonryStyle) 76.dp else 108.dp)
                            .height(11.dp)
                            .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                    )
                }

                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .shimmerPlaceholder(shimmer = shimmer, shape = CircleShape)
                )
            }
        }
    }
}

/**
 * 紧凑型列表代码片段卡片的骨架屏占位（CompactSnippetCardSkeleton）
 * 严格对齐新版 16dp 圆角净面 [CompactSnippetCard] 高度与两行信息密度
 */
@Composable
fun CompactSnippetCardSkeleton(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    // 步骤一：创建卡片级共享微光状态
    val shimmer = rememberShimmerState(isDark = isDark)
    val cardShape = RoundedCornerShape(16.dp)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .hyperNoteCardSurface(
                isDark = isDark,
                shape = cardShape
            ),
        color = Color.Transparent,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 步骤二：左侧语言果冻微晶徽章占位 (36dp)
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(11.dp))
            )

            Spacer(modifier = Modifier.width(11.dp))

            // 步骤三：右侧标题行 + 单行底部元数据行占位
            Column(modifier = Modifier.weight(1f)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.58f)
                        .height(14.dp)
                        .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                )

                Spacer(modifier = Modifier.height(7.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .width(42.dp)
                                .height(12.dp)
                                .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                        )
                        Box(
                            modifier = Modifier
                                .width(58.dp)
                                .height(12.dp)
                                .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(48.dp)
                            .height(11.dp)
                            .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                    )
                }
            }
        }
    }
}
