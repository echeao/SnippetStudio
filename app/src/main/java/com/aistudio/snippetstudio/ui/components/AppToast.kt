package com.aistudio.snippetstudio.ui.components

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.ui.theme.BrandRose
import kotlinx.coroutines.delay

/**
 * 现代顶部灵动岛微晶提示条气泡 (AppToast)
 *
 * 【架构设计与现代 Android 教学定位】
 * 彻底替换原生底部老旧的系统 Toast，带来类似 iOS 灵动岛通知的气泡体验：
 * 1. **屏幕挖孔与状态栏智能避让 (Cutout & StatusBar Safe Insets)**：
 *    - 针对小米17 居中微孔前摄，动态联合计算 [WindowInsets.statusBars] 与 [WindowInsets.displayCutout]，
 *      确保通知胶囊恰好悬浮在摄像头开孔下方黄金视线区，绝不发生物理重叠遮挡；
 * 2. **物理弹簧进退场阻尼动效**：
 *    - 进场：`slideInVertically` + `scaleIn` (0.92f -> 1.0f)，伴随轻微微晶物理回弹；
 *    - 退场：`slideOutVertically` + 临界阻尼平滑向顶部收回隐入；
 * 3. **自动倒计时与单向状态驱动**：
 *    - 通过 `LaunchedEffect(message)` 开启 2400ms 自动销毁倒计时，触发 [onDismiss] 回调清空全局状态。
 *
 * @param message 待展示的提示文本（为 null 时气泡收起）
 * @param onDismiss 气泡展示完毕关闭回调
 * @param modifier 外部布局修饰符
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

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = safeTop + 10.dp, start = 24.dp, end = 24.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = message != null,
            // 遵循 Apple Design 空间对称性与灵动岛胶囊物理动效：进场带受控惯性微弹，退场平滑原路收回
            enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
                slideInVertically(spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)) { -it } +
                androidx.compose.animation.scaleIn(
                    initialScale = 0.92f,
                    animationSpec = spring(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)
                ),
            exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(180)) +
                slideOutVertically(spring(dampingRatio = 1.0f, stiffness = Spring.StiffnessMediumLow)) { -it } +
                androidx.compose.animation.scaleOut(
                    targetScale = 0.92f,
                    animationSpec = spring(dampingRatio = 1.0f, stiffness = Spring.StiffnessMediumLow)
                )
        ) {
            if (message != null) {
                val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
                val isError = message.contains("失败") || message.contains("问题") || message.contains("异常")
                // 暖阳纸感与多主题适配：去除旧版硬编码赛博蓝黑底色，使用温润暖墨炭胶囊配当前主题主色/玫瑰红语义点缀
                val toastContainerColor = if (isDark) Color(0xF5242428) else Color(0xF51C1C1E)
                val toastBorderColor = if (isDark) Color(0x24FFFFFF) else Color(0x14FFFFFF)
                val accentTint = if (isError) BrandRose else MaterialTheme.colorScheme.primary

                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = toastContainerColor,
                    shadowElevation = if (isDark) 4.dp else 8.dp,
                    border = BorderStroke(if (isDark) 0.6.dp else 0.5.dp, toastBorderColor)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // 主题协同状态小圆标
                        Surface(
                            shape = CircleShape,
                            color = accentTint.copy(alpha = if (isError) 0.18f else 0.20f),
                            modifier = Modifier.size(20.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isError) {
                                        AppIcons.Cloud.Error.outlined
                                    } else {
                                        AppIcons.Cloud.CheckCircle.outlined
                                    },
                                    contentDescription = null,
                                    tint = accentTint,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        Text(
                            text = message,
                            color = Color.White,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}
