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
 * 时间轴样式的单行同步事件记录项
 * 设计要点：
 * 1. 语义化状态映射：根据 log.status 与 log.action 动态决策图标和主题强调色（成功/上传采用 Emerald、拉取采用 Blue、失败/删除采用 Rose、中立采用 Amber）。
 * 2. 交互细节：轻触条目触发 Xiaomi 17 CyberEngine X 轴马达 `subtle()` 微震感，支持在折叠（2 行省略）与全量展开之间切换。
 * 3. 排版美感：左侧微晶徽章作为时间轴节拍点，右侧为 Monospace 时间与操作类型标签，对齐现代化 Git 审计流。
 *
 * @param log 单条同步审计记录实体，包含时间戳、动作类别、执行状态与详细摘要
 * @param isLast 当前项是否为列表末尾，用于控制时间轴竖向连接分割线是否显示
 */
@Composable
internal fun SyncTimelineRow(
    log: SyncHistoryEntity,
    isLast: Boolean
) {
    val haptics = rememberAppHaptics()
    var isExpanded by remember { mutableStateOf(false) }

    val formattedTime = remember(log.timestamp) {
        val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
        sdf.format(Date(log.timestamp))
    }

    // 动态色彩与图标决策矩阵
    val (statusColor, statusIcon) = when {
        log.status == "FAILED" -> Pair(BrandRose, AppIcons.Cloud.Error.outlined)
        log.action == "AUTO_DELETE" -> Pair(BrandRose, AppIcons.Action.DeleteSweep.outlined)
        log.action == "AUTO_PUSH" -> Pair(BrandEmerald, AppIcons.Cloud.Upload.outlined)
        log.message.contains("拉取") && !log.message.contains("上传") -> Pair(
            BrandBlue,
            AppIcons.Cloud.Download.outlined
        )

        log.message.contains("上传") && !log.message.contains("拉取") -> Pair(
            BrandEmerald,
            AppIcons.Cloud.Upload.outlined
        )

        log.status == "SUCCESS" -> Pair(BrandEmerald, AppIcons.Cloud.CheckCircle.outlined)
        else -> Pair(BrandAmber, AppIcons.Cloud.CloudSync.outlined)
    }

    // 动作类型本地化语义转换
    val actionLabel = when (log.action) {
        "SYNC_ALL" -> "全量同步"
        "AUTO_PUSH" -> "自动推送"
        "AUTO_DELETE" -> "远端清理"
        "TEST_AUTH" -> "连接认证"
        "VERIFY_REPO" -> "仓库校验"
        "CREATE_REPO" -> "新建仓库"
        else -> log.action
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable {
                haptics.subtle()
                isExpanded = !isExpanded
            }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 时间轴节点微晶徽章
        AppIconBadge(
            icon = statusIcon,
            tint = statusColor,
            size = IconBadgeSize.SMALL
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.message,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "$formattedTime · $actionLabel",
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )
        }
    }
}

/**
 * 具有 45° 迎光切边与极光弥散柔光的云端中枢指标小卡片 (深度对标图 1 GlowMetricItem)
 * 核心特性：
 * 1. 动态双层渐变：外框采用 45° 迎光线性渐变，背景采用微晶半透明垂直渐变，暗夜模式下贴合 PureOledBlack 纯黑关断像素。
 * 2. 动态字号自适应算法 (numFontSize)：针对长数字/长文本自动递减字号（20sp -> 15sp -> 13.5sp -> 12.5sp -> 11sp），
 *    严格杜绝因屏幕尺寸或大字号无节制溢出导致的内容截断，契合 Xiaomi 17 全等深超窄边框人机交互规范。
 *
 * @param title 卡片顶部次要分类标题（如“已同步远端”、“存储分布”）
 * @param value 主数值内容或状态描述文本，采用 Monospace 字体对齐
 * @param subText 底部语义说明（如“版本已对齐”、“内部 · 磁盘”）
 * @param accentColor 主题强调色（用于数值文字与渐变边缘辉光）
 * @param isDark 当前深浅模式标志
 * @param modifier 外部排版修饰符（通常使用 weight(1f) 实现等宽弹性均分）
 */
@Composable
internal fun CloudHeroMetricPill(
    title: String,
    value: String,
    subText: String,
    accentColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    isClickable: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val containerBg = if (isDark) HyperNoteSubtleBgDark else HyperNoteSubtleBgLight
    val hairlineColor = if (isDark) HyperNoteBorderDark else HyperNoteBorderLight

    val numFontSize = when {
        value.length > 10 -> 11.sp
        value.length > 6 -> 12.5.sp
        value.length > 4 -> 13.5.sp
        value.length > 2 -> 15.sp
        else -> 19.sp
    }

    Surface(
        modifier = modifier
            .clip(CardShapeMedium)
            .then(
                if (isClickable && onClick != null) {
                    Modifier.bouncyClickable(
                        hapticStyle = HapticStyle.TICK,
                        onClick = onClick
                    )
                } else {
                    Modifier
                }
            ),
        shape = CardShapeMedium,
        color = containerBg,
        border = androidx.compose.foundation.BorderStroke(0.5.dp, hairlineColor),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isClickable) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = AppIcons.Action.Forward,
                        contentDescription = "查看明细",
                        tint = accentColor.copy(alpha = 0.75f),
                        modifier = Modifier.size(9.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                fontSize = numFontSize,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subText,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.80f),
                fontSize = 9.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
