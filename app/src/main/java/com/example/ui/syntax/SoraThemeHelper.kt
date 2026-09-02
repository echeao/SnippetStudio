package com.example.ui.syntax

import androidx.compose.ui.graphics.toArgb
import com.example.data.model.CodeThemeType
import com.example.data.model.CodeThemes
import io.github.rosemoe.sora.widget.schemes.EditorColorScheme

/**
 * Sora-Editor 配色方案映射助手
 * 将 Snippet Studio 的主题模型精确映射为 Sora CodeEditor 的配色方案
 */
object SoraThemeHelper {

    /**
     * 根据当前选中的代码主题类型创建并配置 EditorColorScheme
     *
     * @param themeType 代码主题类型 (Tokyo Night, GitHub Dark, Nord, Monokai, Clean Light)
     * @param isDarkTheme 宿主环境是否为暗夜模式
     * @return 配置完毕的 EditorColorScheme
     */
    fun createColorScheme(themeType: CodeThemeType, isDarkTheme: Boolean): EditorColorScheme {
        val theme = CodeThemes.getTheme(themeType)
        val scheme = EditorColorScheme()

        // 1. 基础背景与行号槽色彩
        val bgArgb = theme.background.toArgb()
        val gutterArgb = theme.gutterBackground.toArgb()
        val fgArgb = theme.foreground.toArgb()
        val lineNumArgb = theme.lineNumbers.toArgb()

        scheme.setColor(EditorColorScheme.WHOLE_BACKGROUND, bgArgb)
        scheme.setColor(EditorColorScheme.LINE_NUMBER_BACKGROUND, gutterArgb)
        scheme.setColor(EditorColorScheme.LINE_NUMBER, lineNumArgb)
        scheme.setColor(EditorColorScheme.LINE_NUMBER_CURRENT, theme.keyword.toArgb())
        scheme.setColor(EditorColorScheme.LINE_DIVIDER, gutterArgb)
        scheme.setColor(EditorColorScheme.TEXT_NORMAL, fgArgb)

        // 2. 当前行高亮与缩进参考线
        val currentLineAlpha = if (themeType == CodeThemeType.CLEAN_LIGHT) 0x18 else 0x22
        val currentLineColor = (currentLineAlpha shl 24) or (fgArgb and 0x00FFFFFF)
        scheme.setColor(EditorColorScheme.CURRENT_LINE, currentLineColor)

        val blockLineColor = if (themeType == CodeThemeType.CLEAN_LIGHT) 0x20000000 else 0x20FFFFFF
        scheme.setColor(EditorColorScheme.BLOCK_LINE, blockLineColor)
        scheme.setColor(EditorColorScheme.BLOCK_LINE_CURRENT, theme.keyword.toArgb())

        // 3. 光标与选区色彩
        scheme.setColor(EditorColorScheme.SELECTION_INSERT, theme.keyword.toArgb())
        scheme.setColor(EditorColorScheme.SELECTION_HANDLE, theme.keyword.toArgb())
        val selBgColor = if (themeType == CodeThemeType.CLEAN_LIGHT) 0x4038BDF8 else 0x4038BDF8
        scheme.setColor(EditorColorScheme.SELECTED_TEXT_BACKGROUND, selBgColor)
        scheme.setColor(EditorColorScheme.MATCHED_TEXT_BACKGROUND, 0x33F59E0B)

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
