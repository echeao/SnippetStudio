package com.aistudio.snippetstudio.ui.screens.gitsync

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.documentfile.provider.DocumentFile
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.widthIn
import com.aistudio.snippetstudio.data.model.GitConfig
import com.aistudio.snippetstudio.data.model.GitTargetType
import com.aistudio.snippetstudio.data.model.SyncHistoryEntity
import com.aistudio.snippetstudio.ui.components.AppSegmentedControl
import com.aistudio.snippetstudio.ui.components.DangerGroupCard
import com.aistudio.snippetstudio.ui.components.SettingChipBadge
import com.aistudio.snippetstudio.ui.components.SettingDivider
import com.aistudio.snippetstudio.ui.components.SettingGroupCard
import com.aistudio.snippetstudio.ui.components.SettingRowItem
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import com.aistudio.snippetstudio.ui.components.SettingSectionHeader
import com.aistudio.snippetstudio.ui.components.sync.GitSyncPrimaryActionButton
import com.aistudio.snippetstudio.ui.components.sync.GitSyncStickyTopBar
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropSource
import com.aistudio.snippetstudio.ui.theme.rememberHyperOsBackdropState
import com.aistudio.snippetstudio.ui.components.SettingSwitchRow
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.CardShapeIsland
import com.aistudio.snippetstudio.ui.theme.CardShapeLarge
import com.aistudio.snippetstudio.ui.theme.CardShapeMedium
import com.aistudio.snippetstudio.ui.theme.CardShapePill
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import com.aistudio.snippetstudio.ui.theme.PureOledBlack
import com.aistudio.snippetstudio.ui.theme.hyperNoteCardSurface
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.data.remote.RemoteCheckStatus
import com.aistudio.snippetstudio.data.remote.RemoteCommitSummary
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import com.aistudio.snippetstudio.ui.viewmodel.SnippetUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 远端提交变更感知卡片 (Remote Commit Sensor Card)
 *
 * 【设计哲学与工程指标】
 * 1. 0 消耗轻量探针：对接 ETag (If-None-Match) 304 缓存体系，本地与云端代码仓库感知开销降至最低。
 * 2. 差异化状态反馈：
 *    - BEHIND: 存在未拉取的远端提交，以 BrandBlue / BrandCyan 科技感渐变边框高亮，呈现 Commit 摘要与作者，提供【立即拉取】动作；
 *    - UP_TO_DATE: 已与云端 HEAD 保持一致，呈现翠绿色稳态微标，并展示短 SHA 与防重刷新的快速感知入口；
 *    - CHECKING: 静默探测中，以微小进度环平滑过渡；
 *    - OFFLINE / EMPTY_REPO / IDLE: 友好降级兜底。
 * 3. Xiaomi 17 屏幕工效学：
 *    - 纯黑与深暗色适配、避免常驻无限高刷动画以允许 LTPO 降频、触摸回弹阻尼 [bouncyClickable]。
 *
 * @param uiState 全局 UI 状态，获取远端感知状态、最新 Commit 实体及同步运行锁
 * @param isDark 当前是否处于暗夜深色主题
 * @param onCheck 触发手动探针检查回调
 * @param onPull 触发单向拉取远端变更回调
 * @param modifier 外部修饰符
 */
@Composable
internal fun RemoteCommitSensorCard(
    uiState: SnippetUiState,
    isDark: Boolean,
    onCheck: () -> Unit,
    onPull: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = uiState.remoteCheckStatus
    val hasUpdate = uiState.hasRemoteUpdate
    val commit = uiState.latestRemoteCommit

    val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceVariant = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val onPrimaryColor = MaterialTheme.colorScheme.onPrimary
    val onSurface = MaterialTheme.colorScheme.onSurface

    val cardBorderColor = when {
        hasUpdate || status == RemoteCheckStatus.BEHIND -> primaryColor.copy(alpha = if (isDark) 0.35f else 0.24f)
        status == RemoteCheckStatus.UP_TO_DATE -> BrandEmerald.copy(alpha = if (isDark) 0.30f else 0.22f)
        else -> if (isDark) HyperNoteBorderDark else HyperNoteBorderLight
    }

    val cardBackground = when {
        hasUpdate || status == RemoteCheckStatus.BEHIND -> {
            if (isDark) primaryColor.copy(alpha = 0.12f) else primaryColor.copy(alpha = 0.06f)
        }
        status == RemoteCheckStatus.UP_TO_DATE -> {
            if (isDark) BrandEmerald.copy(alpha = 0.10f) else BrandEmerald.copy(alpha = 0.06f)
        }
        else -> {
            if (isDark) HyperNoteSurfaceDark else HyperNoteSurfaceLight
        }
    }

    Surface(
        shape = CardShapeLarge,
        color = cardBackground,
        border = androidx.compose.foundation.BorderStroke(0.6.dp, cardBorderColor),
        modifier = modifier
            .fillMaxWidth()
            .clip(CardShapeLarge)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // 顶部状态行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    when {
                        status == RemoteCheckStatus.CHECKING -> {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = primaryColor
                            )
                            Text(
                                text = "正在探测云端仓库变更...",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryColor
                            )
                        }
                        hasUpdate || status == RemoteCheckStatus.BEHIND -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(primaryColor)
                            )
                            Text(
                                text = "云端发现新提交",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryColor
                            )
                        }
                        status == RemoteCheckStatus.UP_TO_DATE -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BrandEmerald)
                            )
                            Text(
                                text = "已与云端 HEAD 保持一致",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isDark) Color(0xFF6EE7B7) else BrandEmerald
                            )
                        }
                        status == RemoteCheckStatus.EMPTY_REPO -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(BrandAmber)
                            )
                            Text(
                                text = "云端为空仓库（尚未初始化提交）",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = if (isDark) Color(0xFFFCD34D) else BrandAmber
                            )
                        }
                        status == RemoteCheckStatus.ERROR -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(onSurfaceVariant)
                            )
                            Text(
                                text = "网络或鉴权异常，无法感知更新",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = onSurfaceVariant
                            )
                        }
                        else -> {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(onSurfaceVariant.copy(alpha = 0.5f))
                            )
                            Text(
                                text = "云端变更感知探针",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = onSurfaceVariant
                            )
                        }
                    }
                }

                // 右侧快速感知刷新按钮（放大至 36dp 热区）
                IconButton(
                    onClick = onCheck,
                    enabled = status != RemoteCheckStatus.CHECKING && !uiState.isSyncing,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Action.Refresh.outlined,
                        contentDescription = "检查更新",
                        tint = if (status == RemoteCheckStatus.CHECKING || uiState.isSyncing) {
                            onSurfaceVariant.copy(alpha = 0.4f)
                        } else {
                            primaryColor
                        },
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            // 中间详细内容展示：有新更新且含有 commit 摘要
            if (hasUpdate && commit != null) {
                Spacer(modifier = Modifier.height(10.dp))
                // 提交信息
                Text(
                    text = commit.message,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                // 提交元数据（作者、相对时间、短SHA）
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = commit.authorName,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = onSurfaceVariant
                    )
                    Text(
                        text = "•",
                        fontSize = 11.sp,
                        color = onSurfaceVariant.copy(alpha = 0.5f)
                    )
                    Text(
                        text = commit.relativeTime,
                        fontSize = 11.5.sp,
                        color = onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    // 短 SHA 微晶药丸标签
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = commit.shaShort,
                            fontSize = 10.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            color = onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // 操作按钮：立即拉取
                Button(
                    onClick = onPull,
                    enabled = !uiState.isSyncing && status != RemoteCheckStatus.CHECKING,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = onPrimaryColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                ) {
                    Icon(
                        imageVector = AppIcons.Cloud.Download.outlined,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = onPrimaryColor
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "立即拉取云端最新提交",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else if (status == RemoteCheckStatus.UP_TO_DATE && commit != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "最新提交: ${commit.message.take(28)}...",
                        fontSize = 11.5.sp,
                        color = onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = commit.shaShort,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            color = onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            } else if (status == RemoteCheckStatus.IDLE) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "轻量探针已就绪，点击右上角刷新可快速感知云端是否有新代码",
                    fontSize = 11.5.sp,
                    color = onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}


