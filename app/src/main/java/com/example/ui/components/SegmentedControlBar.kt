package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FolderLayoutMode
import com.example.data.model.ModernFolderStyle
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.SoftAmbientShadowWarm
import com.example.ui.theme.SoftSpotShadowWarm
import com.example.ui.util.bouncyPress
import com.example.ui.util.rememberAppHaptics
import kotlin.math.roundToInt

/**
 * 仓库双大视图分段模式定义（纯粹画廊 ⇋ 极客树形）
 */
enum class RepositorySegmentMode(val displayName: String) {
    GALLERY("画廊"),
    TREE("树形");

    companion object {
        fun from(layoutMode: FolderLayoutMode, modernStyle: ModernFolderStyle = ModernFolderStyle.GALLERY): RepositorySegmentMode {
            return if (layoutMode == FolderLayoutMode.CLASSIC_TREE) {
                TREE
            } else {
                GALLERY
            }
        }
    }
}

/**
 * 🌟 现代微晶分段滑块控制器 (SegmentedControlBar)
 *
 * 借鉴千问 Web 原型顶栏三态分段选择器（Segmented Control）设计，融合 iOS 与 HyperOS 物理弹簧：
 * 1. 【高奢微晶滑块底槽】：外壳采用超低饱和冷灰磨砂胶囊槽，深色贴合 PureOledBlack；
 * 2. 【120Hz 弹簧惯性滑块】：内部微晶实色滑块由 Spring 物理模型驱动，伴随滑动阻尼平滑跟手；
 * 3. 【Xiaomi 17 机械卡扣触感】：每次分段切换均触发 haptics.tick() 原生线性马达震动；
 * 4. 【字重与对比度渐变】：当前选中项为加粗高对比度文本，未选项目柔和淡出。
 */
@Composable
fun SegmentedControlBar(
    currentMode: RepositorySegmentMode,
    onModeSelected: (RepositorySegmentMode) -> Unit,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val haptics = rememberAppHaptics()
    val modes = remember { RepositorySegmentMode.entries }
    val selectedIndex = modes.indexOf(currentMode).coerceAtLeast(0)

    // 滑块底槽尺寸规格 (高度锁定为 34dp，圆角 11dp)
    val containerShape = RoundedCornerShape(11.dp)
    val thumbShape = RoundedCornerShape(9.dp)

    val slotBgColor = if (isDark) Color(0x18FFFFFF) else Color(0x0F111827)
    val slotBorderColor = if (isDark) Color(0x1AFFFFFF) else Color(0x0A000000)

    val thumbBgColor = if (isDark) Color(0xFF222938) else Color.White
    val thumbBorderColor = if (isDark) Color(0x28FFFFFF) else Color(0x14000000)

    Surface(
        shape = containerShape,
        color = slotBgColor,
        border = androidx.compose.foundation.BorderStroke(0.75.dp, slotBorderColor),
        modifier = modifier
            .height(34.dp)
            .clip(containerShape)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(2.5.dp)
        ) {
            val totalWidthPx = constraints.maxWidth.toFloat()
            val segmentWidthPx = totalWidthPx / modes.size

            // 🌟 120Hz 物理弹簧滑块位置插值 (走 graphicsLayer 硬件加速位移)
            val thumbOffsetPx by animateFloatAsState(
                targetValue = selectedIndex * segmentWidthPx,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "segmented_thumb_offset"
            )

            // 🌟 实体微晶滑块底板 (带有晨曦暖微投影与高光微切边)
            Box(
                modifier = Modifier
                    .width((maxWidth / modes.size))
                    .fillMaxHeight()
                    .graphicsLayer {
                        translationX = thumbOffsetPx
                    }
                    .then(
                        if (!isDark) {
                            Modifier.shadow(
                                elevation = 2.dp,
                                shape = thumbShape,
                                ambientColor = SoftAmbientShadowWarm,
                                spotColor = SoftSpotShadowWarm
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(thumbShape)
                    .background(thumbBgColor)
                    .border(0.6.dp, thumbBorderColor, thumbShape)
            )

            // 🌟 三态文本点击热区
            Row(modifier = Modifier.fillMaxSize()) {
                modes.forEachIndexed { index, mode ->
                    val isSelected = index == selectedIndex
                    val interactionSource = remember { MutableInteractionSource() }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .bouncyPress(scaleDown = 0.94f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                if (!isSelected) {
                                    haptics.tick()
                                    onModeSelected(mode)
                                }
                            }
                            .testTag("seg_item_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.displayName,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) {
                                if (isDark) Color.White else Color(0xFF111827)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.68f)
                            }
                        )
                    }
                }
            }
        }
    }
}
