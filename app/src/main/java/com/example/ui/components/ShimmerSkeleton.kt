package com.example.ui.components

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
import com.example.ui.theme.CardShapeLarge
import com.example.ui.theme.CardShapeMedium
import com.example.ui.theme.tactileCardSurface
import com.example.ui.theme.ShimmerState
import com.example.ui.theme.rememberShimmerState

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
 * 标准大尺寸代码片段卡片的骨架屏占位（SnippetCardSkeleton）
 * 模拟完整卡片的 Header、CodePreview 与 Footer 标签结构
 *
 * @param isDark 是否使用深色主题调色
 * @param modifier 外部布局修饰符
 */
@Composable
fun SnippetCardSkeleton(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    // 步骤一：在卡片作用域内生成单例微光状态，子元素全量复用
    val shimmer = rememberShimmerState(isDark = isDark)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            // 步骤二：应用拟物微凸质感与边缘微弱描边
            .tactileCardSurface(
                isDark = isDark,
                shape = CardShapeLarge,
                elevation = 4.dp
            ),
        color = Color.Transparent
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // 步骤三：头部元数据区（左侧语言图标+标题/时间，右侧操作按钮）
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 左侧语言图标与文字占位
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 语言图标占位方块 (36dp)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        // 主标题文本骨架 (130dp * 16dp)
                        Box(
                            modifier = Modifier
                                .width(130.dp)
                                .height(16.dp)
                                .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        // 次级时间戳文本骨架 (80dp * 10dp)
                        Box(
                            modifier = Modifier
                                .width(80.dp)
                                .height(10.dp)
                                .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                        )
                    }
                }

                // 右侧收藏与更多操作圆形图标占位 (24dp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .shimmerPlaceholder(shimmer = shimmer, shape = CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .shimmerPlaceholder(shimmer = shimmer, shape = CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 步骤四：中间核心代码预览区占位矩形 (84dp 高度)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(12.dp))
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 步骤五：底部标签与分类信息条占位
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 语言标签胶囊占位 (64dp * 18dp)
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(18.dp)
                        .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(6.dp))
                )

                // 字符统计或同步状态占位 (72dp * 14dp)
                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(14.dp)
                        .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                )
            }
        }
    }
}

/**
 * 紧凑型列表代码片段卡片的骨架屏占位（CompactSnippetCardSkeleton）
 * 专为小屏密集瀑布流或文件夹树形展开设计，优化纵向空间利用率
 */
@Composable
fun CompactSnippetCardSkeleton(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    // 步骤一：创建卡片级共享微光状态
    val shimmer = rememberShimmerState(isDark = isDark)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            // 步骤二：采用中等圆角 CardShapeMedium
            .tactileCardSurface(
                isDark = isDark,
                shape = CardShapeMedium,
                elevation = 2.dp
            ),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 步骤三：左侧方形图标占位 (38dp)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(10.dp))
            )

            Spacer(modifier = Modifier.width(11.dp))

            // 步骤四：中段文本与标签垂直布局
            Column(modifier = Modifier.weight(1f)) {
                // 顶行：标题与日期占位
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(14.dp)
                            .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                    )
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(10.dp)
                            .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(3.dp))
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // 中间行：代码首行摘要占位（75% 弹性宽度）
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(11.dp)
                        .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(3.dp))
                )

                Spacer(modifier = Modifier.height(6.dp))

                // 底部行：双标签小药丸占位
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(13.dp)
                            .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                    )
                    Box(
                        modifier = Modifier
                            .width(55.dp)
                            .height(13.dp)
                            .shimmerPlaceholder(shimmer = shimmer, shape = RoundedCornerShape(4.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // 步骤五：右侧末尾动作图标占位 (24dp)
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .shimmerPlaceholder(shimmer = shimmer, shape = CircleShape)
            )
        }
    }
}
