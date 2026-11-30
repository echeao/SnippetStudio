package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.components.icon.AppIcons
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandRose
import com.example.ui.theme.CardShapePill
import com.example.ui.theme.HyperNoteBorderDark
import kotlinx.coroutines.delay

/**
 * HyperOS 极简净面顶部灵动提示胶囊 (AppToast)
 *
 * 自动适配白昼暖纸纯白胶囊与暗夜深炭微轮廓胶囊，并根据文案语义动态匹配
 * 错误 (BrandRose) / 警告 (BrandAmber) / 常规成功 (Theme Primary) 状态色。
 */
@Composable
fun AppToast(
    message: String?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(message) {
        if (message != null) {
            delay(2400)
            onDismiss()
        }
    }

    // 避让顶部打孔摄像头与系统状态栏，确保通知气泡绝对不会与前摄重叠
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val safeTop = max(max(statusBarTop, cutoutTop), 44.dp)
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = safeTop + 10.dp, start = 24.dp, end = 24.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = message != null,
            enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                slideInVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)) { -it } +
                androidx.compose.animation.scaleIn(
                    initialScale = 0.94f,
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                ),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(180)) +
                slideOutVertically(spring(dampingRatio = 1.0f, stiffness = Spring.StiffnessMediumLow)) { -it } +
                androidx.compose.animation.scaleOut(
                    targetScale = 0.94f,
                    animationSpec = spring(dampingRatio = 1.0f, stiffness = Spring.StiffnessMediumLow)
                )
        ) {
            if (message != null) {
                val isError = message.contains("失败") || message.contains("问题") || message.contains("错误") || message.contains("异常")
                val isWarning = !isError && (message.contains("冲突") || message.contains("警告") || message.contains("未配置") || message.contains("未能"))
                val statusAccent = when {
                    isError -> BrandRose
                    isWarning -> BrandAmber
                    else -> MaterialTheme.colorScheme.primary
                }
                val containerBg = if (isDark) Color(0xF51E1E21) else Color(0xFCFFFFFF)
                val borderStroke = BorderStroke(
                    width = 0.6.dp,
                    color = if (isDark) HyperNoteBorderDark else Color(0x141C1917)
                )

                Surface(
                    shape = CardShapePill,
                    color = containerBg,
                    shadowElevation = if (isDark) 4.dp else 6.dp,
                    border = borderStroke
                ) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = statusAccent.copy(alpha = 0.14f),
                            modifier = Modifier.size(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isError || isWarning) {
                                        AppIcons.Cloud.Error.outlined
                                    } else {
                                        AppIcons.Cloud.CheckCircle.outlined
                                    },
                                    contentDescription = null,
                                    tint = statusAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
