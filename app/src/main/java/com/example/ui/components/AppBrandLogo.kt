package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.util.bouncyPress

/**
 * SnippetStudio 旗舰级品牌标识组件 (AppBrandLogo)
 *
 * 核心设计：
 * 1. 深度贴合 Xiaomi 17 HyperOS 3 超椭圆曲率美学，默认比例为连续大圆角（基于 22.5% 曲率半径）；
 * 2. 真实叠加渲染 [ic_launcher_background] 与 [ic_launcher_foreground]，与桌面系统图标实现 1:1 无缝质感还原；
 * 3. 具备触控弹性微回弹与 OLED 悬浮景深投影。
 *
 * @param size 图标物理尺寸（宽度与高度等比），默认 72dp
 * @param modifier 外部修饰符
 * @param onClick 可选的点击事件触发回调
 */
@Composable
fun AppBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    onClick: (() -> Unit)? = null
) {
    // 契合 HyperOS 3 超椭圆连续大圆角 (按尺寸等比计算，基准 72dp -> 18dp)
    val cornerRadius = size * 0.24f
    val shape = RoundedCornerShape(cornerRadius)

    val clickableModifier = if (onClick != null) {
        modifier.bouncyPress(scaleDown = 0.94f)
    } else {
        modifier
    }

    Box(
        modifier = clickableModifier
            .size(size)
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = Color(0x3300F2FE),
                spotColor = Color(0x4D8B5CF6)
            )
            .clip(shape)
            .background(Color(0xFF05070E))
            .border(
                width = 1.dp,
                color = Color(0x2AFFFFFF),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        // 底层：深空纯黑 OLED 渐变与辐射冷光
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            modifier = Modifier.fillMaxSize()
        )

        // 前景：高精微晶琉璃代码超级符号 S (DCI-P3 霓虹青至极光紫罗兰)
        Image(
            painter = painterResource(id = R.mipmap.ic_launcher_foreground),
            contentDescription = "SnippetStudio 品牌标识",
            modifier = Modifier.fillMaxSize()
        )
    }
}
