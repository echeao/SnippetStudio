package com.aistudio.snippetstudio.ui.components.sync

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.ui.components.SyncGlowTrack
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import androidx.compose.ui.graphics.RectangleShape
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperOsBackdropState
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropGlass
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics

/**
 * HyperOS 4 云同步与存储去栏化悬浮圆球 + 羽化渐隐顶栏 (GitSyncStickyTopBar)
 *
 * - 与 [SettingsStickyTopBar] 保持 100% 一致的澎湃悬浮液态玻璃导航语言；
 * - 去除传统硬分割线，改用同色温垂直羽化渐变遮罩，左侧独立 40dp 悬浮圆球，正中央渐显标题；
 * - 右侧常驻自适应状态微晶胶囊，同步期间顶部保留 2dp 零重组 GPU [SyncGlowTrack] 流光进度条。
 */
@Composable
fun GitSyncStickyTopBar(
    showCompactTitle: Boolean,
    statusBarTop: Dp,
    isDark: Boolean,
    isCloudMode: Boolean,
    isConnected: Boolean,
    isSyncing: Boolean,
    formattedLastSync: String,
    hasLocalFolder: Boolean,
    isLocalFolderEnabled: Boolean,
    onNavigateBack: (() -> Unit)?,
    onScrollToTop: () -> Unit,
    backdropState: HyperOsBackdropState? = null,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    val revealAlphaState = animateFloatAsState(
        targetValue = if (showCompactTitle) 1f else 0f,
        animationSpec = spring(dampingRatio = 1.0f, stiffness = 480f),
        label = "git_sync_sticky_title_alpha"
    )
    val barBgColor = MaterialTheme.colorScheme.background
    val fadeScrimBrush = remember(barBgColor) {
        Brush.verticalGradient(
            0.00f to barBgColor.copy(alpha = 0.98f),
            0.68f to barBgColor.copy(alpha = 0.90f),
            0.86f to barBgColor.copy(alpha = 0.45f),
            1.00f to Color.Transparent
        )
    }
    val orbFillColor = if (isDark) {
        Color(0xFF1C1C1E).copy(alpha = if (showCompactTitle) 0.88f else 0.62f)
    } else {
        Color.White.copy(alpha = if (showCompactTitle) 0.94f else 0.72f)
    }
    val orbBorderColor = if (isDark) {
        Color.White.copy(alpha = if (showCompactTitle) 0.14f else 0.08f)
    } else {
        Color.Black.copy(alpha = if (showCompactTitle) 0.06f else 0.04f)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        // 1. 同色温顶部羽化渐隐遮罩（零硬分割线）
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(statusBarTop + 72.dp)
                .graphicsLayer {
                    alpha = revealAlphaState.value
                }
                .background(fadeScrimBrush)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = statusBarTop)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .padding(horizontal = 18.dp)
            ) {
                // 正中央渐显紧凑标题 + 轻触回顶
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onScrollToTop
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "云同步",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        letterSpacing = (-0.2).sp,
                        modifier = Modifier.graphicsLayer {
                            val p = revealAlphaState.value
                            alpha = p
                            translationY = (1f - p) * 6.dp.toPx()
                        }
                    )
                }

                // 左侧独立悬浮微晶玻璃圆球返回按钮
                if (onNavigateBack != null) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(40.dp)
                            .bouncyPress(scaleDown = 0.88f)
                            .shadow(
                                elevation = if (showCompactTitle) (if (isDark) 6.dp else 8.dp) else (if (isDark) 2.dp else 3.dp),
                                shape = CircleShape,
                                ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                                spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.12f)
                            )
                            .clip(CircleShape)
                            .background(orbFillColor)
                            .border(0.6.dp, orbBorderColor, CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {
                                    haptics.tick()
                                    onNavigateBack()
                                }
                            )
                            .testTag("btn_git_sync_back")
                    ) {
                        Icon(
                            imageVector = AppIcons.Action.Back,
                            contentDescription = "返回",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // 右上角常驻自适应状态微晶胶囊
                Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                    SyncStatusCapsule(
                        isDark = isDark,
                        isCloudMode = isCloudMode,
                        isConnected = isConnected,
                        isSyncing = isSyncing,
                        formattedLastSync = formattedLastSync,
                        hasLocalFolder = hasLocalFolder,
                        isLocalFolderEnabled = isLocalFolderEnabled
                    )
                }
            }

            // 同步进行中才显现的 2dp 顶部微光进度条（非同步时彻底透明无硬线）
            if (isSyncing) {
                SyncGlowTrack(
                    isSyncing = true,
                    height = 2.dp
                )
            }
        }
    }
}

@Composable
private fun SyncStatusCapsule(
    isDark: Boolean,
    isCloudMode: Boolean,
    isConnected: Boolean,
    isSyncing: Boolean,
    formattedLastSync: String,
    hasLocalFolder: Boolean,
    isLocalFolderEnabled: Boolean
) {
    if (isCloudMode) {
        if (isSyncing) {
            val primary = MaterialTheme.colorScheme.primary
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = primary.copy(alpha = if (isDark) 0.16f else 0.10f),
                modifier = Modifier.border(
                    width = 0.8.dp,
                    color = primary.copy(alpha = if (isDark) 0.36f else 0.25f),
                    shape = RoundedCornerShape(100.dp)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.5.dp)
                            .clip(CircleShape)
                            .background(primary)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "同步中...",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = primary
                    )
                }
            }
        } else if (isConnected && formattedLastSync.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = BrandEmerald.copy(alpha = if (isDark) 0.14f else 0.09f),
                modifier = Modifier.border(
                    width = 0.8.dp,
                    color = BrandEmerald.copy(alpha = if (isDark) 0.32f else 0.22f),
                    shape = RoundedCornerShape(100.dp)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.5.dp)
                            .clip(CircleShape)
                            .background(BrandEmerald)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (formattedLastSync == "尚未同步") "尚未同步" else "上次 $formattedLastSync",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (isDark) Color(0xFFE2E8F0) else Color(0xFF334155),
                        letterSpacing = (-0.2).sp
                    )
                }
            }
        } else if (!isConnected) {
            Surface(
                shape = RoundedCornerShape(100.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.25f else 0.45f),
                modifier = Modifier.border(
                    width = 0.8.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.30f),
                    shape = RoundedCornerShape(100.dp)
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    )
                    Spacer(modifier = Modifier.width(4.5.dp))
                    Text(
                        text = "未连接",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                    )
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(100.dp),
            color = (if (hasLocalFolder && isLocalFolderEnabled) BrandEmerald else MaterialTheme.colorScheme.surfaceVariant).copy(
                alpha = if (isDark) 0.16f else 0.22f
            ),
            modifier = Modifier.border(
                width = 0.8.dp,
                color = (if (hasLocalFolder && isLocalFolderEnabled) BrandEmerald else MaterialTheme.colorScheme.outlineVariant).copy(
                    alpha = 0.35f
                ),
                shape = RoundedCornerShape(100.dp)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(5.5.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                hasLocalFolder && isLocalFolderEnabled -> BrandEmerald
                                hasLocalFolder -> BrandAmber
                                else -> MaterialTheme.colorScheme.outline
                            }
                        )
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = when {
                        hasLocalFolder && isLocalFolderEnabled -> "已就绪"
                        hasLocalFolder -> "未激活"
                        else -> "未绑定"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (hasLocalFolder && isLocalFolderEnabled) BrandEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    letterSpacing = (-0.2).sp
                )
            }
        }
    }
}

/**
 * 动态语义双向同步主按钮 (GitSyncPrimaryActionButton)
 * 根据实时待推送与异常数量动态生成清晰文案，配齐 bouncyPress 物理按压与 CyberEngine confirm 触感。
 */
@Composable
fun GitSyncPrimaryActionButton(
    isSyncing: Boolean,
    pendingCount: Int,
    errorCount: Int,
    onSyncAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    val buttonLabel = when {
        errorCount > 0 -> "重试同步 · $errorCount 处异常待处理"
        pendingCount > 0 -> "立即双向同步 · $pendingCount 项待推送"
        else -> "检查并双向同步"
    }

    Button(
        onClick = {
            haptics.confirm()
            onSyncAll()
        },
        enabled = !isSyncing,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            // 同步禁用态显式保持主色调半透明底色，防止浅色模式下退化为浅灰底配纯白字导致不可见
            disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.68f),
            disabledContentColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (!isSyncing) Modifier.bouncyPress(scaleDown = 0.97f) else Modifier)
            .shadow(
                elevation = if (!isSyncing) 4.dp else 0.dp,
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("btn_sync_all_now")
    ) {
        if (isSyncing) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.2.dp
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = "正在同步代码库...",
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        } else {
            Icon(
                imageVector = AppIcons.Cloud.CloudSync.outlined,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = buttonLabel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
    }
}
