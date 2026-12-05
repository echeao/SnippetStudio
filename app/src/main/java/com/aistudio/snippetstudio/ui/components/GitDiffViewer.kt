package com.aistudio.snippetstudio.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.ui.diff.DiffLine
import com.aistudio.snippetstudio.ui.diff.DiffLineType
import com.aistudio.snippetstudio.ui.diff.GitDiffEngine
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandRose

/**
 * 现代代码差异比对视窗组件 (GitDiffViewer)
 *
 * 【架构设计与现代 Android 教学定位】
 * 完美复刻 GitHub 与 VS Code 的标准 Unified Diff（统一差异比对）阅读体验：
 * 1. **异步协程计算与 produceState 响应式桥接**：
 *    - 当比对长达数千行的代码时，避免在主线程重组循环中执行 Myers LCS 算法；
 *    - 使用 [produceState] 将计算自动分发至后台 `Dispatchers.Default` 线程池，
 *      就绪后无缝推回 Compose 响应式流水线，主线程 120Hz 零卡顿；
 * 2. **双轨行号几何对齐 (Dual-Track Line Numbers)**：
 *    - 同时呈现原始旧行号与变更后新行号，精准标定变更位置；
 * 3. **极客红绿色彩语义与 OLED 纯黑衬底**：
 *    - 严格采用 [BrandEmerald] 翠绿与 [BrandRose] 洋红高光对比度色彩；
 *    - 纯黑衬底配合 DCI-P3 广色域显示，契合 Xiaomi 17 视觉与功耗调校标准。
 *
 * @param oldText 原始基准版本文本内容
 * @param newText 变更后的目标版本文本内容
 * @param modifier 外部布局修饰符
 * @param oldLabel 差异比对头部左侧版本名称（如“云端版本”）
 * @param newLabel 差异比对头部右侧版本名称（如“本地版本”）
 */
@Composable
fun GitDiffViewer(
    oldText: String,
    newText: String,
    modifier: Modifier = Modifier,
    oldLabel: String = "原始版本",
    newLabel: String = "当前版本"
) {
    val diffResultState = produceState<com.aistudio.snippetstudio.ui.diff.DiffResult?>(initialValue = null, key1 = oldText, key2 = newText) {
        value = withContext(Dispatchers.Default) {
            GitDiffEngine.computeDiff(oldText = oldText, newText = newText)
        }
    }
    val diffResult = diffResultState.value

    if (diffResult == null) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xFF0F141C)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "正在计算代码差异...",
                color = Color.White.copy(alpha = 0.5f),
                fontSize = 12.5.sp,
                fontFamily = FontFamily.Monospace
            )
        }
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF000000)) // 贴合 Xiaomi 17 PureOledBlack 关断像素
            .border(0.8.dp, Color(0x18FFFFFF), RoundedCornerShape(14.dp))
    ) {
        // 1. 差异统计条
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF111827))
                .padding(horizontal = 14.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Git 变更对比",
                    color = Color(0xFFE2E8F0),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$oldLabel ➔ $newLabel",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (diffResult.isIdentical) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF334155))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "内容完全一致",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                } else {
                    // 新增行统计
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x2810B981))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "+${diffResult.additionsCount}",
                            color = BrandEmerald,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // 删除行统计
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0x28F43F5E))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "-${diffResult.deletionsCount}",
                            color = BrandRose,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                }
            }
        }

        // 2. 差异行列表 (LazyColumn)
        if (diffResult.lines.isEmpty() && diffResult.isIdentical) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "两版本代码内容完全相同，无任何差异变更",
                    color = Color(0xFF64748B),
                    fontSize = 13.sp
                )
            }
        } else {
            // 🌟 工业级架构：共享单一横向滚动状态，使所有代码行的文本区左右同频联动，同时左侧双轨行号永远冻结居左
            val sharedHorizontalScroll = rememberScrollState()

            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF000000)) // 贴合 Xiaomi 17 PureOledBlack 关断像素
                ) {
                    // 显式指定行索引 key 与类型标记，保障长文件 Diff 滚动下 120Hz 零卡顿
                    itemsIndexed(
                        items = diffResult.lines,
                        key = { index, _ -> "diff_line_$index" },
                        contentType = { _, line -> "diff_line_${line.type.name}" }
                    ) { _, line ->
                        DiffLineRow(line = line, horizontalScrollState = sharedHorizontalScroll)
                    }
                    item(key = "diff_bottom_spacer", contentType = "spacer") {
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                }

                // 🌟 右侧代码边缘渐变淡出遮罩（提供横向滑动视觉隐喻，且不阻断用户手势交互）
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(18.dp)
                        .fillMaxHeight()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color(0xFF000000).copy(alpha = 0.85f))
                            )
                        )
                )
            }
        }
    }
}

/**
 * 单行 Diff 渲染组件：左侧双轨行号与符号固定，右侧代码正文横向滚动
 */
@Composable
private fun DiffLineRow(
    line: DiffLine,
    horizontalScrollState: androidx.compose.foundation.ScrollState
) {
    val (bgColor, textColor, symbolColor) = when (line.type) {
        DiffLineType.ADDED -> Triple(Color(0x2E10B981), Color(0xFF34D399), BrandEmerald)
        DiffLineType.DELETED -> Triple(Color(0x2EF43F5E), Color(0xFFFB7185), BrandRose)
        DiffLineType.UNCHANGED -> Triple(Color.Transparent, Color(0xFFE2E8F0), Color(0xFF64748B))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 🌟 1. 冻结左轨：旧行号 + 新行号 + 增删标记 (不参与横向滚动，永远留在左侧，防止滑动出画)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, end = 6.dp)
        ) {
            // 旧行号 (widthIn 自适应千行以上大代码)
            Text(
                text = line.oldLineNumber?.toString() ?: "",
                color = Color(0xFF64748B),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .widthIn(min = 30.dp)
                    .padding(end = 4.dp)
            )

            // 新行号
            Text(
                text = line.newLineNumber?.toString() ?: "",
                color = Color(0xFF94A3B8),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.End,
                modifier = Modifier
                    .widthIn(min = 30.dp)
                    .padding(end = 6.dp)
            )

            // 增删标记 (+ / - / 空格)
            Text(
                text = line.type.symbol,
                color = symbolColor,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(14.dp)
            )
        }

        // 竖向极细微晶分割线
        Box(
            modifier = Modifier
                .width(0.75.dp)
                .height(16.dp)
                .background(Color.White.copy(alpha = 0.08f))
        )

        // 🌟 2. 代码正文滑动轨：所有行共享 sharedHorizontalScroll，滑动手势左右同频且不阻断纵向 Lazy 虚拟化
        Box(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(horizontalScrollState)
                .padding(horizontal = 8.dp)
        ) {
            Text(
                text = line.text.ifEmpty { " " },
                color = textColor,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                lineHeight = 18.sp,
                softWrap = false
            )
        }
    }
}
