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
import androidx.compose.foundation.layout.widthIn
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
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandRose
import com.example.ui.theme.HyperNoteBorderDark
import com.example.ui.theme.HyperNoteSurfaceDark
import com.example.ui.theme.HyperNoteSurfaceLight
import com.example.ui.util.HapticStyle
import com.example.ui.util.bouncyClickable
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
    // Android 上下文对象，用于获取系统级 ClipboardManager 服务
    val context = LocalContext.current
    // 协程作用域：用于在复制成功后执行延时微动效与自动平滑关闭抽屉
    val coroutineScope = rememberCoroutineScope()
    // 注入触觉反馈调度器：协同 CyberEngine 线性马达输出不同层级的触感原语
    val haptics = rememberAppHaptics()
    // 抽屉状态控制器：跳过半展开阶段直接全展开，提供更沉浸的一体化操作面板
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    // 获取屏幕配置：用于计算弹窗的最大高度，防止超大屏幕或横屏下弹窗溢出
    val configuration = LocalConfiguration.current
    val screenHeight = configuration.screenHeightDp.dp
    // 动态读取系统导航栏底垫高度，确保手势横条 (Gesture Bar) 不遮挡危险操作按钮
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // 本地状态：标记当前是否已触发复制，驱动行项图标向翡翠绿对勾平滑蜕变
    var hasCopied by remember { mutableStateOf(false) }

    // 内存衍生状态：计算代码总行数（以换行符 '\n' 为分界）
    val lineCount = remember(snippet.content) {
        if (snippet.content.isEmpty()) 1 else snippet.content.count { it == '\n' } + 1
    }
    // 内存衍生状态：按 UTF-8 编码计算代码物理字节数
    val byteSize = remember(snippet.content) {
        snippet.content.toByteArray(Charsets.UTF_8).size
    }
    // 字节大小标签格式化：小于 1KB 显示 B，大于 1KB 显示保留一位小数的 KB
    val byteSizeLabel = remember(byteSize) {
        if (byteSize < 1024) "$byteSize B" else "${String.format("%.1f", byteSize / 1024f)} KB"
    }

    // 步骤一：遵循 Xiaomi 17 四周闭合悬浮微晶浮岛规范（避让 40dp 物理大 R 角与手势条）
    val islandSurface = if (isDarkTheme) HyperNoteSurfaceDark else HyperNoteSurfaceLight
    val blockBg = if (isDarkTheme) Color(0xFF222225) else Color(0xFFF3F2EE)
    val blockShape = RoundedCornerShape(18.dp)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = Color.Transparent,
        tonalElevation = 0.dp,
        dragHandle = null,
        // 遮罩蒙层色彩：在暗色模式下采用 65% OLED 纯黑遮罩，高对比且关断背景像素
        scrimColor = if (isDarkTheme) Color.Black.copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.30f)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = islandSurface,
            shadowElevation = if (isDarkTheme) 0.dp else 10.dp,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(bottom = navBarBottom + 14.dp)
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .heightIn(max = screenHeight * 0.82f)
                .then(
                    if (isDarkTheme) Modifier.border(0.6.dp, HyperNoteBorderDark, RoundedCornerShape(28.dp))
                    else Modifier
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                // ==========================================
                // 1. 头部上下文确认浮岛 (Header Context Preview)
                // ==========================================
                Surface(
                    shape = blockShape,
                    color = blockBg,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // 语言色彩徽标：快速确认语法类型
                        LanguageBadge(
                            category = snippet.category,
                            size = 40.dp
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            // 代码片段标题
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
                                // 归档文件夹路径指示微胶囊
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

                Spacer(modifier = Modifier.height(14.dp))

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
                    shape = blockShape,
                    color = blockBg,
                    shadowElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // 动作 1：一键复制完整代码并向系统剪贴板写入
                        ActionRowItem(
                            icon = if (hasCopied) AppIcons.Action.Check else AppIcons.Action.Copy.outlined,
                            iconTint = if (hasCopied) BrandEmerald else MaterialTheme.colorScheme.primary,
                            title = if (hasCopied) "已成功复制到剪贴板！" else "复制完整代码",
                            subtitle = "$lineCount 行代码片段内容",
                            testTag = "action_sheet_copy",
                            onClick = {
                                // 激发确认震感，反馈已成功捕获点击
                                haptics.confirm()
                                hasCopied = true
                                // 调用系统剪贴板服务放置纯文本
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val clip = ClipData.newPlainText("code", snippet.content)
                                clipboard.setPrimaryClip(clip)
                                // 触发外部回调
                                onCopySnippet()
                                // 启动协程：在展示成功状态 1200ms 后自动平滑收起底部抽屉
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

                        // 可选动作 5：落盘至手机物理存储文件夹（仅非本地磁盘源时可见）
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

                        // 可选动作 6：即时同步推送至 Git 远程仓库
                        if (onSyncGit != null) {
                            HorizontalSeparator(isDark = isDarkTheme)
                            ActionRowItem(
                                icon = AppIcons.Cloud.CloudSync.outlined,
                                iconTint = MaterialTheme.colorScheme.primary,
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

                Spacer(modifier = Modifier.height(14.dp))

                // ==========================================
                // 3. 危险操作区 (Danger Zone) —— 物理隔离与强警示
                // ==========================================
                Surface(
                    shape = blockShape,
                    color = BrandRose.copy(alpha = if (isDarkTheme) 0.12f else 0.08f),
                    border = androidx.compose.foundation.BorderStroke(
                        0.8.dp,
                        BrandRose.copy(alpha = if (isDarkTheme) 0.30f else 0.18f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(blockShape)
                        .bouncyClickable(
                            scaleDown = 0.96f,
                            hapticStyle = HapticStyle.HEAVY,
                            onClick = {
                                // 激发 heavy 强阻尼震感，并在关闭面板后弹出二次删除确认弹窗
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
}

/**
 * 动作项行组件 (ActionRowItem)
 *
 * 统一封装操作浮岛内的可点击条目，内嵌弹性下压微交互与右箭头导向指示。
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
        // 左侧图标微晶圆角容器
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

        // 中间主副文本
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

        // 右侧展开/点击指示微箭头
        Icon(
            imageVector = AppIcons.Action.Forward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
            modifier = Modifier.size(15.dp)
        )
    }
}

/**
 * 极简微晶内嵌分割线 (HorizontalSeparator)
 *
 * 根据深浅主题自适应 0.6dp 极细微高光边缘，防止视觉过载。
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

