package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ripple
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ModernFolderStyle
import com.example.ui.components.icon.AppIcons
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandPurple
import com.example.ui.theme.BrandRose
import com.example.ui.theme.CardShapeLarge
import com.example.ui.theme.CardShapeMedium
import com.example.ui.theme.tactileCardSurface
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics

/**
 * 方案 A：微晶手风琴折叠分组标头卡片
 *
 * 设计特性：
 * 1. 52dp 满宽整行触控热区，极大降低误触概率；
 * 2. Chevron 旋转动画采用 120Hz 物理弹簧模型 (Spring.StiffnessMediumLow)；
 * 3. 微晶磨砂质感 (Pure OLED Black 关断省电)，带柔光边缘切线与操作菜单。
 */
@Composable
fun FolderAccordionHeader(
    folderName: String,
    snippetCount: Int,
    isExpanded: Boolean,
    isDark: Boolean,
    onToggleExpand: () -> Unit,
    onRename: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    var isMenuOpen by remember { mutableStateOf(false) }

    val rotationAngle by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "chevron_rotate"
    )

    val isRootUnfiled = folderName.isBlank()
    val displayTitle = if (isRootUnfiled) "根目录 (未归档)" else folderName

    Surface(
        shape = CardShapeMedium,
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .tactileCardSurface(
                isDark = isDark,
                shape = CardShapeMedium,
                elevation = 2.dp
            )
            .bouncyClickable(
                scaleDown = 0.97f,
                hapticStyle = HapticStyle.TICK,
                onLongClick = if (!isRootUnfiled && (onRename != null || onDelete != null)) {
                    {
                        haptics.confirm()
                        isMenuOpen = true
                    }
                } else null,
                onClick = onToggleExpand
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                // 文件夹图标 (展开态与收起态平滑切换)
                Surface(
                    shape = CircleShape,
                    color = BrandBlue.copy(alpha = if (isExpanded) 0.22f else 0.12f),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isExpanded) AppIcons.Settings.FolderOpen.outlined else AppIcons.Settings.Folder.outlined,
                            contentDescription = null,
                            tint = if (isExpanded) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = displayTitle,
                            fontSize = 14.sp,
                            fontWeight = if (isExpanded) FontWeight.Bold else FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 🌟 视觉降噪：片段计数胶囊采用统一中性冷灰阶，消除展开时的过饱和刺眼蓝色，让位给核心层级信息
                val countBadgeBg = if (isDark) Color(0x18FFFFFF) else Color(0xFFF1F5F9)
                val countBadgeText = if (isDark) Color(0xFF94A3B8) else Color(0xFF64748B)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = countBadgeBg
                ) {
                    Text(
                        text = "$snippetCount 项",
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = countBadgeText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // 🌟 菜单按钮：独立 28dp 微晶圆形操作岛，并与展开箭头拉开 10dp 黄金物理防误触隔离
                if (!isRootUnfiled && (onRename != null || onDelete != null)) {
                    Box(contentAlignment = Alignment.Center) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) Color(0x18FFFFFF) else Color(0x0E000000),
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .bouncyPress(scaleDown = 0.85f)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = ripple(bounded = true, radius = 14.dp),
                                    onClick = {
                                        haptics.tick()
                                        isMenuOpen = true
                                    }
                                )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = AppIcons.Action.More.outlined,
                                    contentDescription = "文件夹选项",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = isMenuOpen,
                            onDismissRequest = { isMenuOpen = false }
                        ) {
                            if (onRename != null) {
                                DropdownMenuItem(
                                    text = { Text("重命名文件夹", fontSize = 13.sp) },
                                    leadingIcon = {
                                        Icon(AppIcons.Action.Rename.outlined, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        onRename()
                                    }
                                )
                            }
                            if (onDelete != null) {
                                DropdownMenuItem(
                                    text = { Text("解散文件夹", color = BrandRose, fontSize = 13.sp) },
                                    leadingIcon = {
                                        Icon(AppIcons.Action.Delete.outlined, contentDescription = null, tint = BrandRose, modifier = Modifier.size(16.dp))
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))
                }

                // 旋转展开指示箭头 (24dp 居中安全交互框)
                Box(
                    modifier = Modifier.size(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = AppIcons.Action.ArrowDown,
                        contentDescription = if (isExpanded) "折叠" else "展开",
                        tint = if (isExpanded) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(rotationAngle)
                    )
                }
            }
        }
    }
}

/**
 * 方案 B：双层画廊下钻大卡片
 *
 * 采用 2 列大卡片网格布局，微晶透光，单手触控靶心 >= 80dp，绝对零误触
 */
@Composable
fun FolderGalleryCard(
    folderName: String,
    snippetCount: Int,
    isDark: Boolean,
    onClick: () -> Unit,
    onRename: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    var isMenuOpen by remember { mutableStateOf(false) }

    val bgBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF141E30),
                    Color(0xFF0F172A)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFF8FAFC)
                )
            )
        }
    }

    val borderBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    BrandBlue.copy(alpha = 0.35f),
                    BrandPurple.copy(alpha = 0.15f),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFE2E8F0),
                    Color(0xFFCBD5E1)
                )
            )
        }
    }

    Surface(
        shape = CardShapeLarge,
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .tactileCardSurface(
                isDark = isDark,
                shape = CardShapeLarge,
                elevation = 4.dp
            )
            .bouncyClickable(
                scaleDown = 0.94f,
                hapticStyle = HapticStyle.QUICK_RISE,
                onClick = onClick
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 炫彩文件夹发光徽章
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandBlue.copy(alpha = 0.16f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Settings.Folder.outlined,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                // 更多操作按钮
                if (onRename != null || onDelete != null) {
                    Box {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                isMenuOpen = true
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.More.outlined,
                                contentDescription = "操作",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = isMenuOpen,
                            onDismissRequest = { isMenuOpen = false }
                        ) {
                            if (onRename != null) {
                                DropdownMenuItem(
                                    text = { Text("重命名", fontSize = 13.sp) },
                                    leadingIcon = {
                                        Icon(AppIcons.Action.Rename.outlined, contentDescription = null, modifier = Modifier.size(16.dp))
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        onRename()
                                    }
                                )
                            }
                            if (onDelete != null) {
                                DropdownMenuItem(
                                    text = { Text("解散文件夹", color = BrandRose, fontSize = 13.sp) },
                                    leadingIcon = {
                                        Icon(AppIcons.Action.Delete.outlined, contentDescription = null, tint = BrandRose, modifier = Modifier.size(16.dp))
                                    },
                                    onClick = {
                                        isMenuOpen = false
                                        onDelete()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column {
                Text(
                    text = folderName,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "$snippetCount 个代码片段",
                    fontSize = 11.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 方案 A：画廊下钻导航微晶自适应药丸胶囊 (Floating Breadcrumb Pill)
 *
 * 设计特性：
 * 1. 紧凑灵动药丸胶囊形态 (wrapContentWidth + 18dp 全圆角)，宽度紧随路径自适应；
 * 2. 彻底消灭通栏横向大面积空旷感，呈现出悬浮动态微晶标签的高级质感；
 * 3. 全胶囊整体接入 bouncyClickable 物理弹簧阻尼与卡扣触感，手指任意轻触均可回退上一级；
 * 4. 注册硬件与手势 BackHandler 拦截，提供沉浸式物理返回支持。
 */
@Composable
fun FolderBreadcrumbBar(
    currentPath: String,
    isDark: Boolean,
    onNavigateUp: () -> Unit,
    modifier: Modifier = Modifier
) {
    // 注册硬件/手势返回键拦截：处于下钻状态时按返回键退回上一级
    BackHandler(enabled = true) {
        onNavigateUp()
    }

    val surfaceColor = if (isDark) Color(0xF5131A28) else Color(0xFAFFFFFF)
    val borderColor = if (isDark) Color.White.copy(alpha = 0.12f) else BrandBlue.copy(alpha = 0.14f)
    val shape = RoundedCornerShape(18.dp)

    Surface(
        shape = shape,
        color = surfaceColor,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = modifier
            .wrapContentWidth()
            .clip(shape)
            .border(
                0.8.dp,
                borderColor,
                shape
            )
            .bouncyClickable(
                scaleDown = 0.94f,
                hapticStyle = HapticStyle.TICK,
                onClick = onNavigateUp
            )
    ) {
        Row(
            modifier = Modifier
                .padding(start = 5.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 微晶返回箭头指示徽标
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(BrandBlue.copy(alpha = if (isDark) 0.20f else 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = AppIcons.Action.Back,
                    contentDescription = "返回上一级",
                    tint = BrandBlue,
                    modifier = Modifier.size(13.5.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "文件仓库",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = BrandBlue
            )

            Spacer(modifier = Modifier.width(5.dp))

            Text(
                text = "/",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f)
            )

            Spacer(modifier = Modifier.width(5.dp))

            Text(
                text = currentPath,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 全应用统一的微型微晶所属文件夹徽标 (FolderTagBadge - Micro Edition)
 * 采用 5dp 微圆角、8.5dp 超微图标与 9sp 紧凑字号，辅以极淡透光羽化基底，
 * 与左侧日期形成优雅副级信息排布，彻底消除抢占视线的厚重色块感。
 */
@Composable
fun FolderTagBadge(
    folderPath: String,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    if (folderPath.isBlank()) return
    val badgeBg = if (isDark) Color(0x1238BDF8) else Color(0x0C0284C7)
    val badgeBorder = if (isDark) Color(0x2038BDF8) else Color(0x160284C7)
    val badgeTint = if (isDark) Color(0xFF93C5FD) else Color(0xFF0369A1)

    Surface(
        shape = RoundedCornerShape(5.dp),
        color = badgeBg,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, badgeBorder),
        modifier = modifier.clip(RoundedCornerShape(5.dp))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
        ) {
            Icon(
                imageVector = AppIcons.Settings.Folder.outlined,
                contentDescription = null,
                tint = badgeTint.copy(alpha = 0.85f),
                modifier = Modifier.size(8.5.dp)
            )
            Spacer(modifier = Modifier.width(2.5.dp))
            Text(
                text = folderPath,
                fontSize = 9.sp,
                fontWeight = FontWeight.Normal,
                color = badgeTint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * 现代视图二合一切换微晶胶囊控制器
 * [ ≡ 手风琴列表 ] ⇋ [ ⊞ 画廊卡片 ]
 */
@Composable
fun ModernFolderStyleTogglePill(
    currentStyle: ModernFolderStyle,
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isDark) Color(0x22FFFFFF) else Color(0x80F1F5F9),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (isDark) Color(0x28FFFFFF) else Color(0xFFE2E8F0)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .bouncyClickable(
                scaleDown = 0.92f,
                hapticStyle = HapticStyle.TICK,
                onClick = {
                    haptics.tick()
                    onToggle()
                }
            )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        ) {
            Icon(
                imageVector = if (currentStyle == ModernFolderStyle.ACCORDION) AppIcons.Action.TableRows.outlined else AppIcons.Nav.Dashboard.outlined,
                contentDescription = null,
                tint = BrandBlue,
                modifier = Modifier.size(14.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = currentStyle.displayName,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = BrandBlue
            )
        }
    }
}
