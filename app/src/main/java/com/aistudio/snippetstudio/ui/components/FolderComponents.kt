package com.aistudio.snippetstudio.ui.components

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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.ModernFolderStyle
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.BrandPurple
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.CardShapeLarge
import com.aistudio.snippetstudio.ui.theme.CardShapeMedium
import com.aistudio.snippetstudio.ui.theme.tactileCardSurface
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics

/**
 * 方案 A：微晶手风琴折叠分组标头卡片 (FolderAccordionHeader)
 *
 * 【架构设计与现代 Android 教学定位】
 * 在移动端单列流式列表中承载多级文件夹的经典手风琴 (Accordion) 交互：
 * 1. **52dp 满宽整行触控热区**：
 *    - 严格遵循 Material 3 与移动端工效学标准（最小触控靶心 >= 48dp），有效杜绝手持晃动时的误触；
 * 2. **120Hz LTPO 硬件级流畅物理弹簧动效**：
 *    - 折叠指示箭头 (Chevron) 旋转走 [graphicsLayer] 硬件加速，使用 `Spring.StiffnessMediumLow` 阻尼模型，
 *      让开合过程丝滑柔和；
 * 3. **小米17 OLED 节能纯黑微晶质感**：
 *    - 深色模式下底色贴近 OLED 纯黑，配合轻量微晶高光切边与上下文菜单。
 *
 * @param folderName 文件夹显示名称
 * @param snippetCount 内部包含的代码片段总数
 * @param isExpanded 当前是否处于展开状态
 * @param isDark 当前是否处于暗夜主题
 * @param onToggleExpand 点击切换展开/折叠回调
 * @param onRename 重命名该文件夹回调
 * @param onDelete 删除该文件夹回调
 * @param modifier 布局修饰符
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
            // 🌟 左侧：文件夹图标 + 满血横向弹性标题（释出右侧空间，消灭中长标题截断）
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 10.dp)
            ) {
                // 文件夹图标 (展开态与收起态平滑切换，轻量背景色)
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

                // 文件夹名称 (获得 100% 满血横向宽度，长短文本自适应，极具呼吸感)
                Text(
                    text = displayTitle,
                    fontSize = 14.sp,
                    fontWeight = if (isExpanded) FontWeight.Bold else FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            // 🌟 右侧：统一双元组 [片段计数胶囊] + [旋转展开指示箭头]
            // 彻底消除三点按钮在不同卡片间的宽度差异，实现全列表计数胶囊绝对垂直对齐
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                // 片段计数胶囊 (冷灰微晶胶囊，无论是否展开均规整居右)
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
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.5.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // 旋转展开指示箭头 (24dp 居中安全交互框，走 Modifier.graphicsLayer 纯硬件加速)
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
                            .graphicsLayer { rotationZ = rotationAngle }
                    )

                    // 🌟 长按弹出的专属管理菜单（支持重命名与解散）
                    if (!isRootUnfiled && (onRename != null || onDelete != null)) {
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
            }
        }
    }
}

/**
 * 方案 B：双层画廊下钻大卡片 (FolderGalleryCard)
 *
 * 【架构设计与现代 Android 教学定位】
 * 针对偏好视觉网格浏览的用户，提供类文件管理器的大卡片画廊体验：
 * 1. **双列自适应卡片网格**：
 *    - 触控靶心高度 >= 80dp，配合 [bouncyPress] 缩放阻尼；
 * 2. **微晶流光渐变背景**：
 *    - 深色模式采用幽蓝至纯黑线性渐变，突显质感同时契合 OLED 关断节能；
 * 3. **上下文菜单集成**：
 *    - 支持右上角快捷展开重命名与删除操作菜单。
 *
 * @param folderName 文件夹名称
 * @param snippetCount 文件夹内的代码片段数量
 * @param isDark 当前是否暗夜深色主题
 * @param onClick 点击下钻进入该文件夹回调
 * @param onRename 重命名触发回调
 * @param onDelete 删除文件夹触发回调
 * @param modifier 布局修饰符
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
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 炫彩文件夹发光徽章
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = BrandBlue.copy(alpha = 0.16f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = AppIcons.Settings.Folder.outlined,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(17.dp)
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
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = AppIcons.Action.More.outlined,
                                contentDescription = "操作",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Modifier.size(14.dp)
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

            Spacer(modifier = Modifier.height(8.dp))

            Column {
                Text(
                    text = folderName,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(1.5.dp))
                Text(
                    text = "$snippetCount 个代码片段",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

/**
 * 方案 A 高奢精雕版：画廊下钻导航微晶自适应水滴药丸胶囊 (FolderBreadcrumbBar)
 *
 * 【架构设计与现代 Android 教学定位】
 * 在多级目录钻取时承载类似桌面操作系统的面包屑路径导航与后退交互：
 * 1. **几何同心圆包裹设计**：
 *    - 左侧返回按钮为 24dp 纯正圆 (CircleShape)，外壳为 17dp 全圆角微晶胶囊；
 *    - 内圆中心与外圆弧半径严格重合在 17dp 黄金同心轴线上；
 * 2. **BackHandler 原生系统返回键拦截**：
 *    - 在组件内部直接声明 [BackHandler]，当处于下钻子目录时按下手机系统物理返回键或全面屏滑动手势时，
 *      优先触发逐级回退父目录，直至根目录才交回系统退出，符合 Android 导航堆栈预期；
 * 3. **45° 迎光微晶高光切线描边**：
 *    - 告别生硬线框，结合微量卡片浮动阴影与触觉回弹反馈。
 *
 * @param currentPath 当前下钻的文件夹完整路径
 * @param isDark 当前是否暗夜深色模式
 * @param onNavigateUp 触发向上一级父目录返回回调
 * @param modifier 布局修饰符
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

    val shape = RoundedCornerShape(17.dp)
    val surfaceColor = if (isDark) Color(0xF2101622) else Color(0xFDFEFFFF)

    // 🌟 迎光微晶高光切线描边画刷 (告别生硬单色线框，呈现出微晶宝石般的通透光泽)
    val borderBrush = remember(isDark) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.20f),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White,
                    BrandBlue.copy(alpha = 0.15f),
                    Color.Black.copy(alpha = 0.04f)
                )
            )
        }
    }

    Surface(
        shape = shape,
        color = surfaceColor,
        shadowElevation = if (isDark) 0.dp else 2.dp,
        modifier = modifier
            .wrapContentWidth()
            .clip(shape)
            .border(
                width = 0.75.dp,
                brush = borderBrush,
                shape = shape
            )
            .bouncyClickable(
                scaleDown = 0.95f,
                hapticStyle = HapticStyle.TICK,
                onClick = onNavigateUp
            )
    ) {
        Row(
            modifier = Modifier
                .padding(start = 5.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 🌟 24dp 纯正圆微晶返回指示徽标 (与外层 17dp 胶囊弧线极致同心包络)
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(BrandBlue.copy(alpha = if (isDark) 0.18f else 0.08f)),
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

            // 父级目录：文件仓库 (优雅微晶蓝次级信息)
            Text(
                text = "文件仓库",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isDark) BrandBlue.copy(alpha = 0.85f) else BrandBlue,
                letterSpacing = (-0.1).sp
            )

            Spacer(modifier = Modifier.width(5.dp))

            // 纤细半透分隔斜杠
            Text(
                text = "/",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
            )

            Spacer(modifier = Modifier.width(5.dp))

            // 当前子目录名 (高显加粗主级信息)
            Text(
                text = currentPath,
                fontSize = 12.5.sp,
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
