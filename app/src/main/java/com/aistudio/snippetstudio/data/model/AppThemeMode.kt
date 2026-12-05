package com.aistudio.snippetstudio.data.model

/**
 * =========================================================================================
 * 架构分层：数据模型层 (Data Model Layer)
 * 模块定位：应用暗黑/明亮外观模式枚举 (App Dark/Light Theme Mode)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. Android 暗黑主题标准：
 *    - Android 10 (API 29) 引入系统级暗黑模式（System-wide Dark Theme）。
 *    - 应用通常提供三态选项：跟随系统 ([SYSTEM])、强制浅色 ([LIGHT])、强制深色 ([DARK])。
 * 2. 状态驱动主题切换：
 *    - 在 Jetpack Compose 中，通过 `isSystemInDarkTheme()` 监听系统状态，
 *      结合用户持久化偏好动态选择传递给 `MaterialTheme(colorScheme = ...)`。
 * 3. 硬件节能与护眼：
 *    - 在 Xiaomi 17 等顶级 1.5K/2K OLED 屏幕上，暗黑模式配合纯黑底色能够完全关断发光二极管，
 *      大幅延长续航时间并降低暗光环境下的视觉疲劳。
 * =========================================================================================
 *
 * @property displayName UI 设置面板中展示的友好本地化标题
 */
enum class AppThemeMode(val displayName: String) {
    /**
     * 跟随系统设置：随 Android 系统全局深浅色切换而自动实时联动
     */
    SYSTEM("跟随系统"),

    /**
     * 明亮白昼模式：强制使用高对比度的清新明亮配色方案
     */
    LIGHT("明亮白昼"),

    /**
     * 暗夜深色模式：强制使用深度护眼且对 OLED 像素关断节能的深色方案
     */
    DARK("暗夜深色")
}
