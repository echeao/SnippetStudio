package com.aistudio.snippetstudio.ui.syntax

import androidx.compose.ui.graphics.toArgb
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.CodeThemes
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

/**
 * =========================================================================================
 * 架构分层：UI 编辑器适配层 (Editor Integration Layer)
 * 模块定位：Sora Editor 工业级编辑器配色方案桥接适配器 (Sora Editor Color Scheme Bridge)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 混合渲染中的色彩空间桥接 (Color Space Bridging)：
 *    - Jetpack Compose 使用 `androidx.compose.ui.graphics.Color`（携带色彩空间信息，支持 DCI-P3 广色域）；
 *    - 底层 Sora Editor 是一个继承自 Android 原生 `android.view.View` 的高性能重绘组件，
 *      其色彩表使用传统的 32 位 ARGB 整数 (`Int`)；
 *    - 本适配器通过 `.toArgb()` 将 Compose 主题色板无缝映射至 Sora 的 [EditorColorScheme]，
 *      确保全屏编辑模式与纯 Compose 静态预览卡片的视觉色调达到 100% 像素级一致。
 * 2. 编辑器光标、行高亮与缩进导轨设计：
 *    - 针对深浅色模式动态计算当前行高亮（CURRENT_LINE）与缩进对齐线（BLOCK_LINE）的 Alpha 阶梯。
 * =========================================================================================
 */
object SoraThemeHelper {

    /**
     * 根据当前选中的代码主题类型创建并配置 EditorColorScheme
     *
     * @param themeType 代码主题类型 [CodeThemeType]
     * @param isDarkTheme 宿主环境是否为暗夜模式
     * @return 配置完毕的 [EditorColorScheme] 实例
     */
    fun createColorScheme(themeType: CodeThemeType, isDarkTheme: Boolean): EditorColorScheme {
        val resolvedType = themeType.resolve(isDarkTheme)
        val theme = CodeThemes.getTheme(resolvedType, isDarkTheme)
        val isLightScheme = resolvedType == CodeThemeType.CLEAN_LIGHT
        // 显式传入深浅模式标志位，确保 Sora 内部弹窗、滚条与高亮逻辑识别真实的暗夜/日间属性
        val scheme = object : EditorColorScheme(!isLightScheme) {}

        // 1. 基础背景与行号槽色彩（深色自动映射模式下底部纯黑，浅色通体纯白纸面）
        val bgArgb = if (!isLightScheme && isDarkTheme && themeType == CodeThemeType.AUTO_FOLLOW) {
            android.graphics.Color.BLACK
        } else {
            theme.background.toArgb()
        }
        val gutterArgb = if (!isLightScheme && isDarkTheme && themeType == CodeThemeType.AUTO_FOLLOW) {
            android.graphics.Color.BLACK
        } else {
            theme.gutterBackground.toArgb()
        }
        val fgArgb = theme.foreground.toArgb()
        val lineNumArgb = theme.lineNumbers.toArgb()
        // 行号分割线使用克制的半透明微线，既分隔代码槽与正文，又不抢占视觉焦点
        val dividerColor = if (isLightScheme) 0x1A18181B else 0x1FFFFFFF

        scheme.setColor(EditorColorScheme.WHOLE_BACKGROUND, bgArgb)
        scheme.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, gutterArgb)
        scheme.setColor(EditorColorScheme.LINE_NUMBER, lineNumArgb)
        scheme.setColor(EditorColorScheme.LINE_NUMBER_CURRENT, theme.keyword.toArgb())
        scheme.setColor(EditorColorScheme.LINE_DIVIDER, dividerColor)
        scheme.setColor(EditorColorScheme.TEXT_NORMAL, fgArgb)

        // 2. 当前行高亮与缩进参考线（浅色注入淡暖琥珀晕染，深色注入清晰微亮高亮）
        val currentLineColor = if (isLightScheme) 0x12EA9612 else 0x1AFFFFFF
        scheme.setColor(EditorColorScheme.CURRENT_LINE, currentLineColor)

        val blockLineColor = if (isLightScheme) 0x16000000 else 0x1EFFFFFF
        scheme.setColor(EditorColorScheme.BLOCK_LINE, blockLineColor)
        scheme.setColor(EditorColorScheme.SIDE_BLOCK_LINE, blockLineColor)
        scheme.setColor(EditorColorScheme.BLOCK_LINE_CURRENT, theme.keyword.toArgb())

        // 不可见空白字符色彩（NON_PRINTABLE_CHAR）
        val nonPrintableAlpha = if (isLightScheme) 0x38 else 0x48
        val nonPrintableColor = (nonPrintableAlpha shl 24) or (theme.comment.toArgb() and 0x00FFFFFF)
        scheme.setColor(EditorColorScheme.NON_PRINTABLE_CHAR, nonPrintableColor)

        // 3. 光标、选区、行号浮板、滚动条与长按操作栏系统色槽
        scheme.setColor(EditorColorScheme.SELECTION_INSERT, theme.keyword.toArgb())
        scheme.setColor(EditorColorScheme.SELECTION_HANDLE, theme.keyword.toArgb())
        val selBgColor = if (isLightScheme) 0x38F5A623 else 0x40FFB536
        scheme.setColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND, selBgColor)
        // 保持选中区间仍沿用原本的语法高亮前景色，避免整块文本被抹成纯色
        scheme.setColor(EditorColorScheme.TEXT_SELECTED, 0x00000000)
        scheme.setColor(EditorColorScheme.MATCHED_TEXT_BACKGROUND, 0x33F59E0B)

        // 快速拖动滚动条时右侧显示的行号浮板
        scheme.setColor(
            EditorColorScheme.LINE_NUMBER_PANEL,
            if (isLightScheme) 0xFFE4E4E7.toInt() else 0xFF27272A.toInt()
        )
        scheme.setColor(
            EditorColorScheme.LINE_NUMBER_PANEL_TEXT,
            if (isLightScheme) 0xFF18181B.toInt() else 0xFFF4F4F5.toInt()
        )

        // 编辑器右侧垂直滚动条滑块与轨道
        scheme.setColor(
            EditorColorScheme.SCROLL_BAR_THUMB,
            if (isLightScheme) 0x4471717A else 0x44A1A1AA
        )
        scheme.setColor(
            EditorColorScheme.SCROLL_BAR_THUMB_PRESSED,
            if (isLightScheme) 0x8852525B.toInt() else 0x88E4E4E7.toInt()
        )
        scheme.setColor(EditorColorScheme.SCROLL_BAR_TRACK, 0x00000000)

        // 文本选中后的快捷操作悬浮菜单底色与图标色
        scheme.setColor(
            EditorColorScheme.TEXT_ACTION_WINDOW_BACKGROUND,
            if (isLightScheme) 0xFFFFFFFF.toInt() else 0xFF1F2024.toInt()
        )
        scheme.setColor(
            EditorColorScheme.TEXT_ACTION_WINDOW_ICON_COLOR,
            if (isLightScheme) 0xFF18181B.toInt() else 0xFFF4F4F5.toInt()
        )

        // 4. 括号匹配与指示高亮
        scheme.setColor(EditorColorScheme.HIGHLIGHTED_DELIMITERS_BACKGROUND, 0x2638BDF8)
        scheme.setColor(EditorColorScheme.HIGHLIGHTED_DELIMITERS_FOREGROUND, theme.keyword.toArgb())

        // 5. 核心语法 Token 着色
        scheme.setColor(EditorColorScheme.KEYWORD, theme.keyword.toArgb())
        scheme.setColor(EditorColorScheme.LITERAL, theme.string.toArgb())
        scheme.setColor(EditorColorScheme.COMMENT, theme.comment.toArgb())
        scheme.setColor(EditorColorScheme.OPERATOR, theme.punctuation.toArgb())
        scheme.setColor(EditorColorScheme.FUNCTION_NAME, theme.function.toArgb())
        scheme.setColor(EditorColorScheme.IDENTIFIER_NAME, fgArgb)
        scheme.setColor(EditorColorScheme.ATTRIBUTE_NAME, theme.attribute.toArgb())
        scheme.setColor(EditorColorScheme.ATTRIBUTE_VALUE, theme.string.toArgb())
        scheme.setColor(EditorColorScheme.HTML_TAG, theme.tag.toArgb())

        return scheme
    }
}
