package com.aistudio.snippetstudio.data.model

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * =========================================================================================
 * 架构分层：数据模型层 (Data Model Layer)
 * 模块定位：代码语法高亮配色主题规范 (Syntax Highlighting Color Scheme)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 声明式色彩系统：
 *    - 现代 IDE 的代码着色依赖针对不同语法词元（Tokens）的语义化着色定义。
 *    - 在 Compose 中，颜色通过 `androidx.compose.ui.graphics.Color` 表达，使用 32 位 ARGB 十六进制值。
 * 2. 跨平台主题复现：
 *    - 内置业界主流的主题配色（Tokyo Night、GitHub Dark、Nord、Monokai 与 Clean Light），
 *      确保在移动端阅读代码时具备与桌面端 IDE (VS Code / Android Studio) 一致的沉浸质感。
 * 3. 性能优化契约：
 *    - 数据类标注 `@Immutable`，保证在传递给 [SyntaxHighlighter] 与 Compose 组件时不会引起多余的重组开销。
 * =========================================================================================
 */

/**
 * 代码着色主题枚举类型
 */
enum class CodeThemeType(val displayName: String) {
    /**
     * 跟随系统外观（默认）：浅色下通体纯白纸面，暗色下通体 OLED 深黑，消除进出编辑页割裂感
     */
    AUTO_FOLLOW("跟随外观"),

    /**
     * 东京夜色 (Tokyo Night)：经典深灰蓝底色，高对比度柔和冷暖荧光色系
     */
    TOKYO_NIGHT("Tokyo Night"),

    /**
     * GitHub 暗黑模式 (GitHub Dark)：高辨识度的开源开发者标准暗夜配色
     */
    GITHUB_DARK("GitHub Dark"),

    /**
     * 北欧极地 (Nord)：宁静优雅的冷调北极冰雪与极光色彩体系
     */
    NORD("Nord"),

    /**
     * 经典复古 (Monokai)：高饱和度荧光粉绿黄经典黑底高对比度配色
     */
    MONOKAI("Monokai"),

    /**
     * 纯白极简 (Clean Light)：高可读性明亮日光浅色代码主题
     */
    CLEAN_LIGHT("Clean Light");

    /**
     * 解析当前生效的实体主题：AUTO_FOLLOW 根据宿主外观自动映射为 CLEAN_LIGHT 或 GITHUB_DARK
     */
    fun resolve(isAppDark: Boolean): CodeThemeType {
        return if (this == AUTO_FOLLOW) {
            if (isAppDark) GITHUB_DARK else CLEAN_LIGHT
        } else {
            this
        }
    }
}

/**
 * 完整语法词元着色盘配置模型
 *
 * @property background 主编辑器视窗背景底色
 * @property gutterBackground 行号栏与边槽区域底色
 * @property foreground 默认普通正文与未匹配标识符颜色
 * @property lineNumbers 行号数字着色
 * @property keyword 语言关键字着色（如 val, fun, class, if, return）
 * @property string 字符串字面量着色（如 "hello world"）
 * @property function 函数与方法调用着色（如 doWork(), println()）
 * @property comment 注释文本着色（如单行双斜杠与多行注释块）
 * @property number 数字常量字面量着色（如 42, 3.14f）
 * @property type 类型声明与类名着色（如 String, List, SnippetEntity）
 * @property variable 局部变量与成员属性着色
 * @property punctuation 标点符号着色（如 {} () [] , ;）
 * @property tag HTML/XML 标签着色（如 <div>, <p>）
 * @property attribute HTML/XML/CSS 属性名着色（如 class, style, id）
 */
@Immutable
data class CodeThemeColors(
    val background: Color,
    val gutterBackground: Color,
    val foreground: Color,
    val lineNumbers: Color,
    val keyword: Color,
    val string: Color,
    val function: Color,
    val comment: Color,
    val number: Color,
    val type: Color,
    val variable: Color,
    val punctuation: Color,
    val tag: Color,
    val attribute: Color
)

/**
 * 代码主题工厂与预置主题单例表
 */
object CodeThemes {
    /**
     * 东京夜色配色表
     */
    val TokyoNight = CodeThemeColors(
        background = Color(0xFF1E2430),
        gutterBackground = Color(0xFF161B24),
        foreground = Color(0xFFE2E8F0),
        lineNumbers = Color(0xFF64748B),
        keyword = Color(0xFF7AA2F7),
        string = Color(0xFF9ECE6A),
        function = Color(0xFF7DCFFF),
        comment = Color(0xFF6272A4),
        number = Color(0xFFFF9E64),
        type = Color(0xFFBB9AF7),
        variable = Color(0xFFE0AF68),
        punctuation = Color(0xFF89DDFF),
        tag = Color(0xFFF472B6),
        attribute = Color(0xFF2AC3DE)
    )

    /**
     * GitHub 暗黑配色表
     */
    val GitHubDark = CodeThemeColors(
        background = Color(0xFF0D1117),
        gutterBackground = Color(0xFF161B22),
        foreground = Color(0xFFE6EDF3),
        lineNumbers = Color(0xFF7D8590),
        keyword = Color(0xFFFF7B72),
        string = Color(0xFFA5D6FF),
        function = Color(0xFFD2A8FF),
        comment = Color(0xFF8B949E),
        number = Color(0xFF79C0FF),
        type = Color(0xFFFFA657),
        variable = Color(0xFF7EE787),
        punctuation = Color(0xFFC9D1D9),
        tag = Color(0xFF7EE787),
        attribute = Color(0xFF79C0FF)
    )

    /**
     * 北欧冰雪配色表
     */
    val Nord = CodeThemeColors(
        background = Color(0xFF2E3440),
        gutterBackground = Color(0xFF242933),
        foreground = Color(0xFFECEFF4),
        lineNumbers = Color(0xFF616E88),
        keyword = Color(0xFF81A1C1),
        string = Color(0xFFA3BE8C),
        function = Color(0xFF88C0D0),
        comment = Color(0xFF616E88),
        number = Color(0xFFB48EAD),
        type = Color(0xFF8FBCBB),
        variable = Color(0xFFD8DEE9),
        punctuation = Color(0xFF81A1C1),
        tag = Color(0xFFBF616A),
        attribute = Color(0xFFEBCB8B)
    )

    /**
     * 经典 Monokai 配色表
     */
    val Monokai = CodeThemeColors(
        background = Color(0xFF272822),
        gutterBackground = Color(0xFF1E1F1C),
        foreground = Color(0xFFF8F8F2),
        lineNumbers = Color(0xFF90908A),
        keyword = Color(0xFFF92672),
        string = Color(0xFFE6DB74),
        function = Color(0xFFA6E22E),
        comment = Color(0xFF75715E),
        number = Color(0xFFAE81FF),
        type = Color(0xFF66D9EF),
        variable = Color(0xFFFD971F),
        punctuation = Color(0xFFF8F8F2),
        tag = Color(0xFFF92672),
        attribute = Color(0xFFA6E22E)
    )

    /**
     * 清新日间浅色配色表（纯白纸面底色，与笔记编辑页浑然一体）
     */
    val CleanLight = CodeThemeColors(
        background = Color(0xFFFFFFFF),
        gutterBackground = Color(0xFFFFFFFF),
        foreground = Color(0xFF18181B),
        lineNumbers = Color(0xFF8A8A93),
        keyword = Color(0xFFC87000),
        string = Color(0xFF15803D),
        function = Color(0xFF6D28D9),
        comment = Color(0xFF6B7280),
        number = Color(0xFFEA580C),
        type = Color(0xFF0F766E),
        variable = Color(0xFF18181B),
        punctuation = Color(0xFF3F3F46),
        tag = Color(0xFFDC2626),
        attribute = Color(0xFF7E22CE)
    )

    /**
     * 根据主题类型枚举获取对应的着色盘配置
     *
     * @param type 目标主题类型 [CodeThemeType]
     * @param isAppDark 当前宿主应用是否处于深色模式（用于解析 AUTO_FOLLOW）
     * @return 对应的 [CodeThemeColors] 实例
     */
    fun getTheme(type: CodeThemeType, isAppDark: Boolean = false): CodeThemeColors {
        return when (type.resolve(isAppDark)) {
            CodeThemeType.AUTO_FOLLOW -> CleanLight
            CodeThemeType.TOKYO_NIGHT -> TokyoNight
            CodeThemeType.GITHUB_DARK -> GitHubDark
            CodeThemeType.NORD -> Nord
            CodeThemeType.MONOKAI -> Monokai
            CodeThemeType.CLEAN_LIGHT -> CleanLight
        }
    }
}
