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

    val surfaceBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xE0131B2A),
                    Color(0xD00A0F1A)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFF1F5F9)
                )
            )
        }
    }

    val borderBrush = remember(isDark, isExpanded) {
        if (isExpanded) {
            Brush.linearGradient(
                colors = listOf(
                    BrandBlue.copy(alpha = 0.55f),
                    BrandPurple.copy(alpha = 0.35f)
                )
            )
        } else {
            if (isDark) {
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.16f),
                        Color.White.copy(alpha = 0.04f)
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
    }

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
                // 菜单按钮（仅对非根目录提供重命名/解散）
                if (!isRootUnfiled && (onRename != null || onDelete != null)) {
                    Box {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                isMenuOpen = true
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.More.outlined,
                                contentDescription = "文件夹选项",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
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
                }

                Spacer(modifier = Modifier.width(4.dp))

                // 旋转展开指示箭头
                Icon(
                    imageVector = AppIcons.Action.ArrowDown,
                    contentDescription = if (isExpanded) "折叠" else "展开",
                    tint = if (isExpanded) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(rotationAngle)
                )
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
 * 方案 B：画廊下钻导航面包屑条 (Breadcrumb Bar)
 *
 * 带有物理 BackHandler 拦截支持，下钻后提供平滑退回根目录的单手体验
 */
@Composable
fun FolderBreadcrumbBar(
    currentPath: String,
    isDark: Boolean,
    onNavigateUp: () -> Unit,
    onRenameCurrentFolder: (() -> Unit)? = null,
    onDeleteCurrentFolder: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    // 注册硬件/手势返回键拦截：处于下钻状态时按返回键退回上一级
    BackHandler(enabled = true) {
        onNavigateUp()
    }

    val surfaceBrush = remember(isDark) {
        if (isDark) {
            Brush.horizontalGradient(
                colors = listOf(
                    Color(0x2838BDF8),
                    Color(0x18818CF8)
                )
            )
        } else {
            Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFEFF6FF),
                    Color(0xFFEEF2FF)
                )
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(surfaceBrush)
            .border(
                1.dp,
                BrandBlue.copy(alpha = 0.35f),
                RoundedCornerShape(14.dp)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // 返回根目录按钮
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .bouncyClickable(
                        scaleDown = 0.92f,
                        hapticStyle = HapticStyle.TICK,
                        onClick = onNavigateUp
                    )
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Action.Back,
                    contentDescription = "返回根目录",
                    tint = BrandBlue,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "文件仓库",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = BrandBlue
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "/",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = currentPath,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // 针对当前文件夹的重命名与删除快捷操作
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onRenameCurrentFolder != null) {
                    IconButton(
                        onClick = onRenameCurrentFolder,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Rename.outlined,
                            contentDescription = "重命名",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
                if (onDeleteCurrentFolder != null) {
                    IconButton(
                        onClick = onDeleteCurrentFolder,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Delete.outlined,
                            contentDescription = "解散",
                            tint = BrandRose,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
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
