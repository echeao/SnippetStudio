package com.aistudio.snippetstudio.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.ui.theme.CardShapeMedium
import com.aistudio.snippetstudio.ui.theme.hyperNoteCardSurface
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.CodeTypography
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import com.aistudio.snippetstudio.ui.util.AppleSpringSpecs
import com.aistudio.snippetstudio.ui.util.CardTransitionAnchor
import com.aistudio.snippetstudio.ui.util.LocalCardTransitionHandoff
import com.aistudio.snippetstudio.ui.util.LocalTransitionAnchorRecorder
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 紧凑型代码片段卡片 (CompactSnippetCard) - 高奢微晶连体动作带版
 *
 * 【架构设计与现代 Android 教学定位】
 * 在高信息密度场景（如几百个代码片段快速扫视）下的极速浏览组件：
 * 1. **Swipe-to-Reveal 侧滑操作带手势机制**：
 *    - 采用 [detectHorizontalDragGestures] 监听手势，
 *    - 侧滑位移全量由 [graphicsLayer] 硬件加速驱动，绝不触发 Measure / Layout 重新布局；
 *    - 当滑移量跨越 50% 门槛时激发 [HapticStyle.TICK] 模拟真实的机械卡扣感；
 * 2. **互斥自动复位 (Exclusive Expansion)**：
 *    - [isRevealed] 状态提升至父级列表管理，当用户滚动列表或滑开另一张卡片时，
 *      当前展开卡片自动以 [AppleSpringSpecs.CriticallyDamped] 临界阻尼平滑复位收回；
 * 3. **极度紧凑的单行高度**：
 *    - 高度仅 68dp 左右，首屏可容纳 8~10 个条目，极大提升开发者资产检索效率。
 *
 * @param snippet 待渲染的代码实体
 * @param onClick 点击卡片打开详情回调
 * @param onToggleStar 点击星标触发收藏回调
 * @param onDelete 点击删除代码回调
 * @param onCopy 点击快捷复制代码回调
 * @param onSyncGit 触发单文件 Git 同步
 * @param onExportLocalFolder 导出至本地 SAF 物理目录
 * @param onRename 极速原地重命名触发
 * @param onMoveToFolder 归类移动至文件夹触发
 * @param isRevealed 当前卡片侧滑操作带是否处于展开态
 * @param onExpandedChanged 侧滑展开态变更通知父列表
 * @param showFolderTag 是否在卡片头部显示文件夹徽章
 * @param modifier 外部布局修饰符
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CompactSnippetCard(
    snippet: SnippetEntity,
    onClick: () -> Unit,
    onToggleStar: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit,
    onSyncGit: (() -> Unit)? = null,
    onExportLocalFolder: (() -> Unit)? = null,
    onRename: (() -> Unit)? = null,
    onMoveToFolder: (() -> Unit)? = null,
    isRevealed: Boolean = false,
    onExpandedChanged: (Boolean) -> Unit = {},
    showFolderTag: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = rememberAppHaptics()
    val anchorRecorder = LocalTransitionAnchorRecorder.current
    val cardTransitionHandoff = LocalCardTransitionHandoff.current
    var cardCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val interactionSource = remember { MutableInteractionSource() }

    var hasCopied by remember { mutableStateOf(false) }
    var isMenuOpen by remember { mutableStateOf(false) }

    // 展开区域总宽度：3个 42dp 独立微晶悬浮胶囊 + 间距与留白 = 148dp（紧凑屏黄金微晶规格）
    val revealWidthDp = 148.dp
    val revealWidthPx = with(density) { revealWidthDp.toPx() }

    // 动画横向位移驱动（负值代表向左滑出）
    val offsetX = remember { Animatable(0f) }
    var hasTickedThreshold by remember { mutableStateOf(false) }

    // 联动外部展开状态（列表滚动或其他卡片展开时触发自动平滑复位）
    LaunchedEffect(isRevealed) {
        val targetX = if (isRevealed) -revealWidthPx else 0f
        if (offsetX.value != targetX) {
            offsetX.animateTo(
                targetValue = targetX,
                animationSpec = AppleSpringSpecs.CriticallyDamped
            )
        }
    }

    // 复制成功状态倒计时恢复
    LaunchedEffect(hasCopied) {
        if (hasCopied) {
            delay(1600)
            hasCopied = false
        }
    }

    val formattedDate = remember(snippet.updatedAt) {
        formatSnippetDate(snippet.updatedAt)
    }

    val langColor = remember(snippet.category) { getLanguageColor(snippet.category) }

    val isDark = MaterialTheme.colorScheme.surface.let {
        (it.red * 0.299f + it.green * 0.587f + it.blue * 0.114f) < 0.5f
    }

    // 统一外层与前景卡片圆角为 16dp，消除侧滑露底时内外弧度不同心的问题
    val cardCornerShape = remember { RoundedCornerShape(16.dp) }

    // 🌟 4. 高阶悬浮微晶胶囊专属色彩体系（完全对齐 Dashboard 数据概览与浮岛微晶基调）
    val starBg = if (isDark) Color(0xFF2E1C07) else Color(0xFFFEF3C7)
    val starBorder = if (isDark) Color(0xFF78350F) else Color(0xFFFDE68A)
    val starContent = if (isDark) Color(0xFFFBBF24) else Color(0xFFD97706)

    val copyBg = if (isDark) Color(0xFF062D24) else Color(0xFFECFDF5)
    val copyBorder = if (isDark) Color(0xFF064E3B) else Color(0xFFA7F3D0)
    val copyContent = if (isDark) Color(0xFF34D399) else Color(0xFF059669)

    val moreBg = if (isDark) Color(0xFF0E1F36) else Color(0xFFEFF6FF)
    val moreBorder = if (isDark) Color(0xFF1E3A8A) else Color(0xFFBFDBFE)
    val moreContent = if (isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardCornerShape)
    ) {
        // =========================================================================
        // 层级 1：底层 3 颗独立微晶柔光悬浮胶囊 (Floating Glass Capsules)
        // 彻底消灭连体直角拼缝，每颗胶囊自带 13dp 圆角与微晶高光切边，独立悬浮灵动透气
        // =========================================================================
        // 🌟 侧滑进度仅在 Draw/Layer 阶段通过 lambda 消费 offsetX，拖动全程零组合重组
        val progress: () -> Float = { (-offsetX.value / revealWidthPx).coerceIn(0f, 1f) }

        @OptIn(ExperimentalComposeUiApi::class)
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    alpha = progress()
                }
                .semantics {
                    // 🌟 无障碍安全隔离：未侧滑拉出时从无障碍语义树中剔除，杜绝 TalkBack 朗读底层幽灵按钮
                    if (progress() <= 0.05f) {
                        hideFromAccessibility()
                    }
                },
            contentAlignment = Alignment.CenterEnd
        ) {
                Row(
                    modifier = Modifier
                        .padding(end = 8.dp)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. 收藏独立微晶悬浮胶囊 (浅暖琥珀微晶底 + 暖金高显图文)
                    FloatingActionCapsule(
                        icon = AppIcons.Action.Star.select(snippet.isStarred),
                        label = if (snippet.isStarred) "已收藏" else "收藏",
                        contentDescription = if (snippet.isStarred) "取消收藏" else "收藏",
                        backgroundColor = starBg,
                        borderColor = starBorder,
                        contentColor = starContent,
                        progress = progress,
                        onClick = {
                            // 🌟 情感化非对称触感：点亮收藏发射坚实卡扣，取消收藏降级为柔和轻震
                            if (!snippet.isStarred) {
                                haptics.confirm()
                            } else {
                                haptics.subtle()
                            }
                            onToggleStar()
                            // 🌟 物理流体交互时序：给予 180ms 视觉驻留（清晰捕捉微晶琥珀胶囊五角星点亮动画），随后以物理临界阻尼平滑收起展开抽屉
                            coroutineScope.launch {
                                delay(180)
                                offsetX.animateTo(0f, animationSpec = AppleSpringSpecs.CriticallyDamped)
                                onExpandedChanged(false)
                            }
                        },
                        testTag = "compact_card_swipe_star_${snippet.id}"
                    )

                    // 2. 复制独立微晶悬浮胶囊 (清爽浅翡翠薄荷微晶底 + 翠绿高显图文)
                    FloatingActionCapsule(
                        icon = if (hasCopied) AppIcons.Action.Check else AppIcons.Action.Copy.outlined,
                        label = if (hasCopied) "已复制" else "复制",
                        contentDescription = "复制代码",
                        backgroundColor = copyBg,
                        borderColor = copyBorder,
                        contentColor = copyContent,
                        progress = progress,
                        onClick = {
                            hasCopied = true
                            haptics.success()
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("code", snippet.content)
                            clipboard.setPrimaryClip(clip)
                            onCopy()
                        },
                        testTag = "compact_card_swipe_copy_${snippet.id}"
                    )

                    // 3. 更多选项独立微晶悬浮胶囊 (淡雅浅冰蓝微晶底 + 科技钴蓝图文，呼出微晶动作浮岛)
                    FloatingActionCapsule(
                        icon = AppIcons.Action.More.outlined,
                        label = "更多",
                        contentDescription = "更多选项",
                        backgroundColor = moreBg,
                        borderColor = moreBorder,
                        contentColor = moreContent,
                        progress = progress,
                        onClick = {
                            haptics.tick()
                            coroutineScope.launch {
                                offsetX.animateTo(0f, animationSpec = AppleSpringSpecs.CriticallyDamped)
                                onExpandedChanged(false)
                            }
                            isMenuOpen = true
                        },
                        testTag = "compact_card_swipe_more_${snippet.id}"
                    )
                }
        }

        // 挂载统一 HyperOS 4 锚点浮出轻菜单（右缘锚定在卡片右侧手指附近，不压暗全屏）
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 6.dp)
        ) {
            SnippetAnchorMenu(
                expanded = isMenuOpen,
                snippet = snippet,
                isDark = isDark,
                onDismissRequest = { isMenuOpen = false },
                onCopySnippet = onCopy,
                onToggleStar = onToggleStar,
                onRename = onRename,
                onMoveToFolder = onMoveToFolder,
                onExportLocalFolder = onExportLocalFolder,
                onSyncGit = onSyncGit,
                onDelete = onDelete
            )
        }

        // =========================================================================
        // 层级 2：表层卡片主体 (Foreground Card Surface)
        // 关键防透机制：100% 实色纯色底板 (Color.White / Color(0xFF0C101A)) 垫底，杜绝任何透光！
        // =========================================================================
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { coords -> cardCoordinates = coords }
                .graphicsLayer {
                    translationX = offsetX.value
                    val handoff = cardTransitionHandoff?.invoke()
                    if (handoff != null && handoff.first == snippet.id) {
                        val p = handoff.second.coerceIn(0f, 1f)
                        alpha = (1f - ((p - 0.06f) / 0.14f)).coerceIn(0f, 1f)
                    } else {
                        alpha = 1f
                    }
                }
                .hyperNoteCardSurface(
                    isDark = isDark,
                    shape = cardCornerShape
                )
                .pointerInput(snippet.id) {
                    // 步骤 1：利用 detectHorizontalDragGestures 监听水平侧滑手势
                    detectHorizontalDragGestures(
                        onDragStart = {
                            // 步骤 1.1：手势起始时重置 50% 机械卡扣触感触发标记
                            hasTickedThreshold = false
                        },
                        onDragEnd = {
                            coroutineScope.launch {
                                val currentX = offsetX.value
                                // 步骤 1.2：吸附判定（35% 临界阈值）
                                // 若滑移绝对距离超过展开宽度的 35%，判定为吸附并自动展开至 -revealWidthPx；否则自动回弹至 0f
                                val shouldExpand = currentX < -revealWidthPx * 0.35f
                                val targetX = if (shouldExpand) -revealWidthPx else 0f

                                // 步骤 1.3：通知父级列表互斥展开状态变更
                                if (shouldExpand != isRevealed) {
                                    onExpandedChanged(shouldExpand)
                                }

                                // 步骤 1.4：以 AppleSpringSpecs.CriticallyDamped 物理临界阻尼动画吸附就位
                                offsetX.animateTo(
                                    targetValue = targetX,
                                    animationSpec = AppleSpringSpecs.CriticallyDamped
                                )
                            }
                        },
                        onDragCancel = {
                            // 步骤 1.5：手势被系统外力中断（如来电或手势冲突），安全平滑复位
                            coroutineScope.launch {
                                val targetX = if (isRevealed) -revealWidthPx else 0f
                                offsetX.animateTo(
                                    targetValue = targetX,
                                    animationSpec = AppleSpringSpecs.CriticallyDamped
                                )
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            // 步骤 1.6：消费 pointerInput 事件，防止外层垂直滚动列表抢夺水平拖拽焦点
                            change.consume()
                            coroutineScope.launch {
                                val current = offsetX.value
                                val raw = current + dragAmount
                                val newOffset = if (raw > 0f) {
                                    // 阻尼分支 A：向右反向拖动 -> 施加 0.12f 强物理阻尼限制，最大回弹距离不超过 16dp
                                    (raw * 0.12f).coerceAtMost(with(density) { 16.dp.toPx() })
                                } else if (raw < -revealWidthPx) {
                                    // 阻尼分支 B：向左过度拖拽（超出展开宽度） -> 启用物理橡皮筋弹性阻尼（Rubber-Banding Drag）
                                    // 对超出部分进行对数衰减约束，形变上限锁定在 32dp 以内
                                    val overDrag = -(raw + revealWidthPx)
                                    val maxOverDragPx = with(density) { 32.dp.toPx() }
                                    val stretchRatio = (overDrag / maxOverDragPx).coerceIn(0f, 1f)
                                    // 🌟 动态注入流体张力触感：手指越拉越紧时马达频率与幅值递增
                                    haptics.dragFriction(stretchRatio)
                                    -revealWidthPx - (overDrag * 0.22f).coerceAtMost(maxOverDragPx)
                                } else {
                                    // 阻尼分支 C：在有效操作带区间内正常 1:1 跟手跟随
                                    raw
                                }

                                // 步骤 1.7：机械卡扣震动 - 当滑动穿越 50% 中线时，触发一次 mediumImpact 机械感触感
                                val midThreshold = -revealWidthPx * 0.5f
                                if ((current > midThreshold && newOffset <= midThreshold) ||
                                    (current < midThreshold && newOffset >= midThreshold)) {
                                    if (!hasTickedThreshold) {
                                        haptics.mediumImpact()
                                        hasTickedThreshold = true
                                    }
                                }

                                // 步骤 1.8：快速更新位移（由 graphicsLayer 硬件加速消费，0 重组布局开销）
                                offsetX.snapTo(newOffset)
                            }
                        }
                    )
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = {
                        // 步骤 2：点击事件防误触防护
                        // 若当前卡片处于展开操作带状态，点击卡片主体仅触发平滑收拢复位，绝不误触跳转进详情页！
                        if (offsetX.value < -10f || isRevealed) {
                            haptics.tick()
                            coroutineScope.launch {
                                offsetX.animateTo(0f, animationSpec = AppleSpringSpecs.CriticallyDamped)
                                onExpandedChanged(false)
                            }
                        } else {
                            // 卡片处于完全闭合状态，上报锚点并触发点击进入代码详情或编辑页
                            cardCoordinates?.takeIf { it.isAttached }?.let { coords ->
                                anchorRecorder?.invoke(CardTransitionAnchor(boundsInWindow = coords.boundsInWindow(), cornerRadiusDp = 16f, snippetId = snippet.id))
                            }
                            haptics.tick()
                            onClick()
                        }
                    },
                    onLongClick = {
                        // 步骤 3：长按手势响应 - 激发坚实触感并呼出微晶动作浮岛抽屉
                        haptics.confirm()
                        isMenuOpen = true
                    }
                )
                .testTag("compact_snippet_card_${snippet.id}"),
            color = Color.Transparent,
            shadowElevation = 0.dp
        ) {
            val lineCount = remember(snippet.content) {
                if (snippet.content.isEmpty()) 1 else snippet.content.count { it == '\n' } + 1
            }
            val byteSize = remember(snippet.content) {
                snippet.content.toByteArray(Charsets.UTF_8).size
            }
            val byteSizeLabel = remember(byteSize) {
                if (byteSize < 1024) "$byteSize B" else "${String.format("%.1f", byteSize / 1024f)} KB"
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. 语言果冻微晶 Squircle 徽章 (使用全量升级的 LanguageBadge)
                LanguageBadge(
                    category = snippet.category,
                    size = 36.dp
                )

                Spacer(modifier = Modifier.width(11.dp))

                // 2. 核心信息区：享受释放后的完整横向空间 (标题与底部元数据两端对齐)
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    // 标题行：左侧标题独占可用宽度，右侧优雅附带已收藏金星指示
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = snippet.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 18.sp,
                            letterSpacing = (-0.2).sp,
                            modifier = Modifier.weight(1f, fill = false)
                        )

                        if (snippet.isStarred) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = AppIcons.Action.Star.filled,
                                contentDescription = "已星标收藏",
                                tint = BrandAmber,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(5.5.dp))

                    // 底部元数据栏：左侧【目录标签/未归档微胶囊 + 代码行数大小】，右侧【状态徽标 + 智能相对时间】
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // 左侧：文件夹或未归档胶囊 + 行数与字节大小
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            // 文件夹徽标与未归档状态展示逻辑解耦：
                            // 1. 若已有归属文件夹：当 showFolderTag 为 true 时展示文件夹胶囊；下钻子目录（showFolderTag 为 false）时自然留白降噪，绝不显示「未归档」
                            // 2. 若真正位于根目录（normalizedFolderPath 为空）：仅在总览列表且允许显示目录标签时展示「未归档」
                            if (snippet.normalizedFolderPath.isNotBlank()) {
                                if (showFolderTag) {
                                    FolderTagBadge(
                                        folderPath = snippet.normalizedFolderPath,
                                        isDark = isDark
                                    )
                                }
                            } else if (showFolderTag) {
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (isDark) Color(0x18FFFFFF) else Color(0x0C000000)
                                ) {
                                    Text(
                                        text = "未归档",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                    )
                                }
                            }

                            Text(
                                text = "${lineCount}L · $byteSizeLabel",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
                            )
                        }

                        // 右侧：状态徽标在前 + 智能精简相对时间在最右侧
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // 存储来源与 Git 同步状态极简微图标徽标
                            StorageStatusBadge(snippet = snippet)

                            Text(
                                text = formattedDate,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 紧凑卡片独立微晶悬浮胶囊组件 (FloatingActionCapsule)
 * 采用 40dp 宽、52dp 高的微晶圆润胶囊形态 (RoundedCornerShape 13dp)，
 * 带有 0.8dp 微晶切边高光与弹性物理按压 (Bouncy Press)，彻底告别直角拼接
 */
@Composable
private fun FloatingActionCapsule(
    icon: ImageVector,
    label: String,
    contentDescription: String,
    backgroundColor: Color,
    borderColor: Color,
    contentColor: Color,
    progress: () -> Float,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(40.dp)
            .height(46.dp)
            .graphicsLayer {
                val p = progress()
                alpha = p
                scaleX = 0.84f + 0.16f * p
                scaleY = 0.84f + 0.16f * p
            }
            .bouncyPress(scaleDown = 0.88f)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        border = androidx.compose.foundation.BorderStroke(0.8.dp, borderColor),
        shadowElevation = 0.dp,
        onClick = {
            // 🌟 点击安全阻尼：仅在卡片真正侧滑展开（progress > 0.3f）后才响应点击，彻底阻断闭合状态下的误触穿透
            if (progress() > 0.3f) {
                onClick()
            }
        }
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = contentColor,
                modifier = Modifier.size(17.dp)
            )
            Spacer(modifier = Modifier.height(2.5.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                letterSpacing = 0.2.sp
            )
        }
    }
}
