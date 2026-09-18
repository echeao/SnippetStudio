package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.SnippetEntity
import com.example.ui.components.icon.AppIcons
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.theme.CardShapeLarge
import com.example.ui.theme.CardShapeMedium
import com.example.ui.theme.CardShapeSmall
import com.example.ui.theme.tactileCardSurface
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 🌟 SnippetStudio 统一微晶动作浮岛 (SnippetActionSheet)
 *
 * 遵循 Xiaomi 17 & HyperOS 专属 UI 设计与硬件协同规范：
 * 1. 【告别遮挡与水土不服】：彻底拔除桌面级 DropdownMenu，从屏幕下半部大拇指黄金触控区呼出；
 * 2. 【头部上下文确认预览】：高亮展示正在操作的代码片段标题、语言图标徽标、所在目录与行数/大小；
 * 3. 【触控热区与安全防误触】：大圆角微晶卡片，52dp 舒适点击高度；删除等危险操作物理隔离并施加重感触觉；
 * 4. 【CyberEngine 触觉原语协同】：一键复制伴随 confirm()，危险操作伴随 heavy()。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnippetActionSheet(
    snippet: SnippetEntity,
    onDismissRequest: () -> Unit,
    onCopySnippet: () -> Unit,
    onToggleStar: () -> Unit,
    onRename: () -> Unit,
    onMoveToFolder: () -> Unit,
    onDelete: () -> Unit,
    onExportLocalFolder: (() -> Unit)? = null,
    onSyncGit: (() -> Unit)? = null,
    isDarkTheme: Boolean
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val haptics = rememberAppHaptics()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var hasCopied by remember { mutableStateOf(false) }

    val lineCount = remember(snippet.content) {
        if (snippet.content.isEmpty()) 1 else snippet.content.count { it == '\n' } + 1
    }
    val byteSize = remember(snippet.content) {
        snippet.content.toByteArray(Charsets.UTF_8).size
    }
    val byteSizeLabel = remember(byteSize) {
        if (byteSize < 1024) "$byteSize B" else "${String.format("%.1f", byteSize / 1024f)} KB"
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.5.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                )
            }
        },
        scrimColor = if (isDarkTheme) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = screenHeight * 0.85f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = navBarBottom + 20.dp)
        ) {
            // ==========================================
            // 1. 头部上下文确认浮岛 (Header Context Preview)
            // ==========================================
            Surface(
                shape = CardShapeMedium,
                color = Color.Transparent,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .tactileCardSurface(
                        isDark = isDarkTheme,
                        shape = CardShapeMedium,
                        elevation = 2.dp
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LanguageBadge(
                        category = snippet.category,
                        size = 40.dp
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snippet.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // 文件夹指示
                            if (snippet.normalizedFolderPath.isNotBlank()) {
                                FolderTagBadge(
                                    folderPath = snippet.normalizedFolderPath,
                                    isDark = isDarkTheme
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isDarkTheme) Color(0x18FFFFFF) else Color(0x0C000000)
                                ) {
                                    Text(
                                        text = "根目录未归档",
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            // 行数与大小微标签
                            Text(
                                text = "$lineCount 行 · $byteSizeLabel",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==========================================
            // 2. 常用操作分组卡片 (Actions Bento Grid)
            // ==========================================
            Text(
                text = "快捷操作",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                letterSpacing = 0.5.sp,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )

            Surface(
                shape = CardShapeMedium,
                color = Color.Transparent,
                shadowElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .tactileCardSurface(
                        isDark = isDarkTheme,
                        shape = CardShapeMedium,
                        elevation = 2.dp
                    )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // 动作 1：一键复制完整代码
                    ActionRowItem(
                        icon = if (hasCopied) AppIcons.Action.Check else AppIcons.Action.Copy.outlined,
                        iconTint = if (hasCopied) BrandEmerald else BrandBlue,
                        title = if (hasCopied) "已成功复制到剪贴板！" else "复制完整代码",
                        subtitle = "$lineCount 行代码片段内容",
                        testTag = "action_sheet_copy",
                        onClick = {
                            haptics.confirm()
                            hasCopied = true
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("code", snippet.content)
                            clipboard.setPrimaryClip(clip)
                            onCopySnippet()
                            coroutineScope.launch {
                                delay(1200)
                                onDismissRequest()
                            }
                        }
                    )

                    HorizontalSeparator(isDark = isDarkTheme)

                    // 动作 2：星标收藏状态切换
                    ActionRowItem(
                        icon = if (snippet.isStarred) AppIcons.Action.Star.filled else AppIcons.Action.Star.outlined,
                        iconTint = if (snippet.isStarred) BrandAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        title = if (snippet.isStarred) "取消星标收藏" else "设为星标收藏",
                        subtitle = if (snippet.isStarred) "从常用收藏列表中移出" else "置顶优先并在卡片常驻点亮",
                        testTag = "action_sheet_toggle_star",
                        onClick = {
                            haptics.confirm()
                            onToggleStar()
                            onDismissRequest()
                        }
                    )

                    HorizontalSeparator(isDark = isDarkTheme)

                    // 动作 3：重命名标题
                    ActionRowItem(
                        icon = AppIcons.Action.Rename.outlined,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        title = "重命名标题",
                        subtitle = "修改该代码片段的展示名称",
                        testTag = "action_sheet_rename",
                        onClick = {
                            haptics.tick()
                            onDismissRequest()
                            onRename()
                        }
                    )

                    HorizontalSeparator(isDark = isDarkTheme)

                    // 动作 4：移动至文件夹
                    ActionRowItem(
                        icon = AppIcons.Settings.Folder.outlined,
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        title = "移动至文件夹...",
                        subtitle = "归档或调整所在分类目录结构",
                        testTag = "action_sheet_move_folder",
                        onClick = {
                            haptics.tick()
                            onDismissRequest()
                            onMoveToFolder()
                        }
                    )

                    // 可选动作 5：落盘至手机文件夹
                    if (onExportLocalFolder != null && snippet.storageSource != "LOCAL_DISK") {
                        HorizontalSeparator(isDark = isDarkTheme)
                        ActionRowItem(
                            icon = AppIcons.Action.Export.outlined,
                            iconTint = BrandEmerald,
                            title = "落盘至手机文件夹",
                            subtitle = "导出为独立源码物理文件",
                            testTag = "action_sheet_export_disk",
                            onClick = {
                                haptics.confirm()
                                onDismissRequest()
                                onExportLocalFolder()
                            }
                        )
                    }

                    // 可选动作 6：同步至 Git
                    if (onSyncGit != null) {
                        HorizontalSeparator(isDark = isDarkTheme)
                        ActionRowItem(
                            icon = AppIcons.Cloud.CloudSync.outlined,
                            iconTint = BrandBlue,
                            title = "同步至 Git 远程仓库",
                            subtitle = "触发即时版本推送与归档",
                            testTag = "action_sheet_sync_git",
                            onClick = {
                                haptics.confirm()
                                onDismissRequest()
                                onSyncGit()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ==========================================
            // 3. 危险操作区 (Danger Zone)
            // ==========================================
            Surface(
                shape = CardShapeMedium,
                color = BrandRose.copy(alpha = if (isDarkTheme) 0.12f else 0.08f),
                border = androidx.compose.foundation.BorderStroke(
                    0.8.dp,
                    BrandRose.copy(alpha = if (isDarkTheme) 0.30f else 0.18f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncyClickable(
                        scaleDown = 0.96f,
                        hapticStyle = HapticStyle.HEAVY,
                        onClick = {
                            haptics.heavy()
                            onDismissRequest()
                            onDelete()
                        }
                    )
                    .testTag("action_sheet_delete_snippet")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(BrandRose.copy(alpha = if (isDarkTheme) 0.22f else 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Delete.outlined,
                            contentDescription = "删除代码片段",
                            tint = BrandRose,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "删除代码片段",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandRose
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "移出仓库并清理相关本地索引，操作不可逆",
                            fontSize = 11.5.sp,
                            color = BrandRose.copy(alpha = 0.8f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * 动作项行组件
 */
@Composable
private fun ActionRowItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bouncyClickable(
                scaleDown = 0.98f,
                hapticStyle = HapticStyle.TICK,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 13.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(17.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = AppIcons.Action.Forward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.size(15.dp)
        )
    }
}

/**
 * 极简微晶内嵌分割线
 */
@Composable
private fun HorizontalSeparator(isDark: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(if (isDark) Color(0x18FFFFFF) else Color(0x0C000000))
    )
}
