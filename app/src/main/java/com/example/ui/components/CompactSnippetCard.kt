package com.example.ui.components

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
import com.example.ui.components.icon.AppIcons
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardShapeMedium
import com.example.ui.theme.tactileCardSurface
import com.example.ui.theme.PorcelainCodeGutter
import com.example.ui.theme.DarkCodeGutter
import com.example.data.model.SnippetEntity
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.theme.CodeTypography
import com.example.ui.util.AppleSpringSpecs
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 紧凑型代码片段卡片 (CompactSnippetCard) - 高奢微晶连体动作带版 (Scheme A Refined)
 *
 * 核心美学与防透光标准：
 * 1. 【彻底根除透色漏底】：表层卡片采用 100% 实体纯色垫底，同时底层动作条在未滑动静止状态时透明度强制归零（完全不绘制），杜绝任何物理透色印痕；
 * 2. 【高奢微晶连体动作带】：三段与卡片 100% 齐高的渐变色块（暖金、翠绿、曜石黑），最右侧贴合卡片 18dp 圆角自然闭合；
 * 3. 【图标+精密排版标签 (Icon + Label)】：每个动作块由“19dp 精致白矢图标 + 10.5sp 优雅排版文字”垂直居中排列，彻底告别空洞与生硬感；
 * 4. 【微晶半透明内嵌分割线】：动作块之间配有 0.6dp 的半透白分割线，如同精密折叠工具刀般的严谨秩序感；
 * 5. 【120Hz GPU 硬件位移与触觉卡扣】：位移全量由 graphicsLayer 驱动，跨越 50% 展开门槛精确触发 haptics.tick() 机械反馈。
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
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptics = rememberAppHaptics()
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

    // 🌟 1. 45° 迎光微晶高光切边（复用着色器，120Hz 零重绘 GC 开销）
    val specularBorderBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.08f),
                    Color(0x18FFFFFF),
                    Color(0x06000000)
                ),
                start = androidx.compose.ui.geometry.Offset.Zero,
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White,
                    Color(0xFFE2E8F0),
                    Color(0xFFE2E8F0)
                ),
                start = androidx.compose.ui.geometry.Offset.Zero,
                end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
            )
        }
    }

    // 🌟 2. 极光纯净微晶雾面基底
    val frostedSurfaceBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xB8151D2A),
                    Color(0x9E0E1422)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFAFFFFFF),
                    Color(0xEEF8FAFF)
                )
            )
        }
    }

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
            .clip(RoundedCornerShape(18.dp))
    ) {
        // =========================================================================
        // 层级 1：底层 3 颗独立微晶柔光悬浮胶囊 (Floating Glass Capsules)
        // 彻底消灭连体直角拼缝，每颗胶囊自带 13dp 圆角与微晶高光切边，独立悬浮灵动透气
        // =========================================================================
        val progress = (-offsetX.value / revealWidthPx).coerceIn(0f, 1f)

        if (progress > 0.001f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        alpha = progress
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

                    // 3. 更多选项独立微晶悬浮胶囊 (淡雅浅冰蓝微晶底 + 科技钴蓝图文，挂载 DropdownMenu)
                    Box {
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
                                isMenuOpen = true
                            },
                            testTag = "compact_card_swipe_more_${snippet.id}"
                        )

                        // 挂载完整操作菜单
                        if (isMenuOpen) {
                            DropdownMenu(
                                expanded = isMenuOpen,
                                onDismissRequest = { isMenuOpen = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = AppIcons.Action.Edit.outlined,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("查看 / 编辑代码", fontSize = 13.5.sp)
                                        }
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        coroutineScope.launch {
                                             offsetX.animateTo(0f, animationSpec = AppleSpringSpecs.CriticallyDamped)
                                            onExpandedChanged(false)
                                        }
                                        onClick()
                                    }
                                )

                                if (onRename != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = AppIcons.Action.Rename.outlined,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("重命名标题", fontSize = 13.5.sp)
                                            }
                                        },
                                        onClick = {
                                            isMenuOpen = false
                                            haptics.tick()
                                            coroutineScope.launch {
                                                offsetX.animateTo(0f, animationSpec = AppleSpringSpecs.CriticallyDamped)
                                                onExpandedChanged(false)
                                            }
                                            onRename()
                                        },
                                        modifier = Modifier.testTag("compact_menu_rename_${snippet.id}")
                                    )
                                }

                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = if (hasCopied) AppIcons.Action.Check else AppIcons.Action.Copy.outlined,
                                                contentDescription = null,
                                                tint = if (hasCopied) BrandEmerald else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(if (hasCopied) "已复制" else "复制完整代码", fontSize = 13.5.sp)
                                        }
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        hasCopied = true
                                        haptics.success()
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = ClipData.newPlainText("code", snippet.content)
                                        clipboard.setPrimaryClip(clip)
                                        onCopy()
                                    }
                                )

                                if (onSyncGit != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = AppIcons.Cloud.CloudSync.outlined,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("同步至 Git", fontSize = 13.5.sp)
                                            }
                                        },
                                        onClick = {
                                            isMenuOpen = false
                                            onSyncGit()
                                        }
                                    )
                                }

                                if (snippet.storageSource != "LOCAL_DISK" && onExportLocalFolder != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = AppIcons.Action.Export.outlined,
                                                    contentDescription = null,
                                                    tint = BrandEmerald,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("落盘至手机文件夹", fontSize = 13.5.sp)
                                            }
                                        },
                                        onClick = {
                                            isMenuOpen = false
                                            haptics.confirm()
                                            onExportLocalFolder()
                                        }
                                    )
                                }

                                if (onMoveToFolder != null) {
                                    DropdownMenuItem(
                                        text = {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = AppIcons.Settings.Folder.outlined,
                                                    contentDescription = null,
                                                    tint = BrandBlue,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("移动至文件夹...", fontSize = 13.5.sp)
                                            }
                                        },
                                        onClick = {
                                            isMenuOpen = false
                                            haptics.tick()
                                            coroutineScope.launch {
                                                offsetX.animateTo(0f, animationSpec = AppleSpringSpecs.CriticallyDamped)
                                                onExpandedChanged(false)
                                            }
                                            onMoveToFolder()
                                        },
                                        modifier = Modifier.testTag("compact_menu_move_folder_${snippet.id}")
                                    )
                                }

                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = AppIcons.Action.Delete.outlined,
                                                contentDescription = null,
                                                tint = BrandRose,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                "删除代码片段",
                                                fontSize = 13.5.sp,
                                                color = BrandRose,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        haptics.heavy()
                                        onDelete()
                                    },
                                    modifier = Modifier.testTag("compact_card_delete_${snippet.id}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // =========================================================================
        // 层级 2：表层卡片主体 (Foreground Card Surface)
        // 关键防透机制：100% 实色纯色底板 (Color.White / Color(0xFF0C101A)) 垫底，杜绝任何透光！
        // =========================================================================
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX.value
                }
                .tactileCardSurface(
                    isDark = isDark,
                    shape = CardShapeMedium,
                    elevation = 3.dp
                )
                .pointerInput(snippet.id) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            hasTickedThreshold = false
                        },
                        onDragEnd = {
                            coroutineScope.launch {
                                val currentX = offsetX.value
                                // 达到展开宽度的 35% 判定为吸附展开，否则弹回 0f
                                val shouldExpand = currentX < -revealWidthPx * 0.35f
                                val targetX = if (shouldExpand) -revealWidthPx else 0f

                                if (shouldExpand != isRevealed) {
                                    onExpandedChanged(shouldExpand)
                                }

                                offsetX.animateTo(
                                    targetValue = targetX,
                                    animationSpec = AppleSpringSpecs.CriticallyDamped
                                )
                            }
                        },
                        onDragCancel = {
                            coroutineScope.launch {
                                val targetX = if (isRevealed) -revealWidthPx else 0f
                                offsetX.animateTo(
                                    targetValue = targetX,
                                    animationSpec = AppleSpringSpecs.CriticallyDamped
                                )
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            coroutineScope.launch {
                                val current = offsetX.value
                                val raw = current + dragAmount
                                val newOffset = if (raw > 0f) {
                                    // 向右拖拽施加 0.12f 强物理阻尼，最大回弹距离不超过 16dp
                                    (raw * 0.12f).coerceAtMost(with(density) { 16.dp.toPx() })
                                } else if (raw < -revealWidthPx) {
                                    // 🌟 物理橡皮筋弹性阻尼（Rubber-Banding Drag）：超出展开宽度后采用对数衰减阻尼，最大形变不超过 32dp
                                    val overDrag = -(raw + revealWidthPx)
                                    val maxOverDragPx = with(density) { 32.dp.toPx() }
                                    val stretchRatio = (overDrag / maxOverDragPx).coerceIn(0f, 1f)
                                    // 🌟 动态注入流体张力触感：手指越拉越紧时马达频率与幅值递增
                                    haptics.dragFriction(stretchRatio)
                                    -revealWidthPx - (overDrag * 0.22f).coerceAtMost(maxOverDragPx)
                                } else {
                                    raw
                                }

                                // 越过 50% 临界门槛时触发一次清脆机械卡扣触感
                                val midThreshold = -revealWidthPx * 0.5f
                                if ((current > midThreshold && newOffset <= midThreshold) ||
                                    (current < midThreshold && newOffset >= midThreshold)) {
                                    if (!hasTickedThreshold) {
                                        haptics.mediumImpact()
                                        hasTickedThreshold = true
                                    }
                                }

                                offsetX.snapTo(newOffset)
                            }
                        }
                    )
                }
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = {
                        // 防误触保护：若当前卡片处于展开状态，点击卡片主体仅触发安全收回，不打开详情
                        if (offsetX.value < -10f || isRevealed) {
                            haptics.tick()
                            coroutineScope.launch {
                                offsetX.animateTo(0f, animationSpec = AppleSpringSpecs.CriticallyDamped)
                                onExpandedChanged(false)
                            }
                        } else {
                            haptics.tick()
                            onClick()
                        }
                    },
                    onLongClick = {
                        // 保底入口：长按直接呼出更多菜单
                        haptics.confirm()
                        isMenuOpen = true
                    }
                )
                .testTag("compact_snippet_card_${snippet.id}"),
            color = Color.Transparent,
            shadowElevation = 0.dp
        ) {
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
                    // 标题行：独占完整横向空间，精致字距紧缩
                    Text(
                        text = snippet.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 18.sp,
                        letterSpacing = (-0.2).sp,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(5.5.dp))

                    // 底部极简元数据栏：左侧纯粹语言药丸与文件夹微晶药丸，右侧状态徽标+智能相对时间（两端对齐）
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            // Category Mini Pill (纯粹语言微晶药丸，不显示行数)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = langColor.copy(alpha = 0.12f),
                                border = androidx.compose.foundation.BorderStroke(
                                    0.75.dp,
                                    langColor.copy(alpha = 0.22f)
                                )
                            ) {
                                Text(
                                    text = snippet.category,
                                    style = CodeTypography.tagMonospace.copy(fontSize = 10.sp),
                                    color = langColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }

                            if (snippet.normalizedFolderPath.isNotBlank()) {
                                val folderBg = if (isDark) Color(0x18FFFFFF) else Color(0xFFF1F5F9)
                                val folderColor = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = folderBg,
                                    modifier = Modifier.clip(RoundedCornerShape(6.dp))
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 4.5.dp, vertical = 1.dp)
                                    ) {
                                        Icon(
                                            imageVector = AppIcons.Settings.Folder.outlined,
                                            contentDescription = null,
                                            tint = folderColor,
                                            modifier = Modifier.size(9.5.dp)
                                        )
                                        Spacer(modifier = Modifier.width(3.dp))
                                        Text(
                                            text = snippet.normalizedFolderPath,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = folderColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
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
    progress: Float,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(40.dp)
            .height(46.dp)
            .graphicsLayer {
                alpha = progress
                scaleX = 0.84f + 0.16f * progress
                scaleY = 0.84f + 0.16f * progress
            }
            .bouncyPress(scaleDown = 0.88f)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = backgroundColor,
        border = androidx.compose.foundation.BorderStroke(0.8.dp, borderColor),
        shadowElevation = 0.dp,
        onClick = onClick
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
