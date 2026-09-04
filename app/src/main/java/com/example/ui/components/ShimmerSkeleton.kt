package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import com.example.ui.theme.rememberShimmerBrush

/**
 * 旗舰级流光骨架屏微动效修饰符（支持注入共享 Brush，杜绝动画实例膨胀）
 */
fun Modifier.shimmerPlaceholder(
    brush: Brush,
    shape: Shape = RoundedCornerShape(8.dp)
): Modifier {
    return this
        .clip(shape)
        .background(brush)
}

/**
 * 兼容单组件调用的修饰符
 */
@Composable
fun Modifier.shimmerPlaceholder(
    shape: Shape = RoundedCornerShape(8.dp),
    isDark: Boolean = true
): Modifier {
    val brush = rememberShimmerBrush(isDark = isDark)
    return this.shimmerPlaceholder(brush = brush, shape = shape)
}

/**
 * 代码片段卡片的骨架屏占位（单卡片统一共享微光 Transition）
 */
@Composable
fun SnippetCardSkeleton(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val shimmerBrush = rememberShimmerBrush(isDark = isDark)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                shape = RoundedCornerShape(18.dp)
            ),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) {
        Column(
            modifier = Modifier.padding(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Box(
                            modifier = Modifier
                                .width(130.dp)
                                .height(16.dp)
                                .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(4.dp))
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Box(
                            modifier = Modifier
                                .width(80.dp)
                                .height(10.dp)
                                .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(4.dp))
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .shimmerPlaceholder(brush = shimmerBrush, shape = CircleShape)
                    )
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .shimmerPlaceholder(brush = shimmerBrush, shape = CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Code box preview skeleton
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(84.dp)
                    .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(12.dp))
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Bottom pill skeleton
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(18.dp)
                        .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(6.dp))
                )

                Box(
                    modifier = Modifier
                        .width(72.dp)
                        .height(14.dp)
                        .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(4.dp))
                )
            }
        }
    }
}

/**
 * 紧凑型代码片段卡片的骨架屏占位（单卡片统一共享微光 Transition）
 */
@Composable
fun CompactSnippetCardSkeleton(
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val shimmerBrush = rememberShimmerBrush(isDark = isDark)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f),
                shape = RoundedCornerShape(14.dp)
            ),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(10.dp))
            )

            Spacer(modifier = Modifier.width(11.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(120.dp)
                            .height(14.dp)
                            .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(4.dp))
                    )
                    Box(
                        modifier = Modifier
                            .width(60.dp)
                            .height(10.dp)
                            .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(3.dp))
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .height(11.dp)
                        .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(3.dp))
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .width(42.dp)
                            .height(13.dp)
                            .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(4.dp))
                    )
                    Box(
                        modifier = Modifier
                            .width(55.dp)
                            .height(13.dp)
                            .shimmerPlaceholder(brush = shimmerBrush, shape = RoundedCornerShape(4.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(24.dp)
                    .shimmerPlaceholder(brush = shimmerBrush, shape = CircleShape)
            )
        }
    }
}
