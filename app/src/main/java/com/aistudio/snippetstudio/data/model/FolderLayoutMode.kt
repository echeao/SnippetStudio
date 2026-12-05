package com.aistudio.snippetstudio.data.model

/**
 * =========================================================================================
 * 架构分层：数据模型层 (Data Model Layer)
 * 模块定位：文件仓库主布局架构与交互模式枚举 (Folder Layout & Presentation Style)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 触屏交互与桌面端 IDE 的范式差异：
 *    - 桌面端 IDE（如 IntelliJ / VS Code）习惯使用紧凑的无限层级深度树状视图（Tree View）。
 *    - 但在移动端（尤其是单手握持 6.36~6.7 英寸全面屏），深层树的水平缩进容易导致文件名截断，
 *      且多指触控容易引发滚动与展开/收起手势冲突。
 * 2. 双模架构设计：
 *    - [MODERN]：现代化移动优先布局，拆分为微晶手风琴 ([ModernFolderStyle.ACCORDION]) 与
 *      画廊卡片下钻 ([ModernFolderStyle.GALLERY])，横向宽度利用率高达 100%，符合 Material 3 移动体验。
 *    - [CLASSIC_TREE]：极客经典树，满足重度极客开发者查看深度嵌套目录结构的需求。
 * =========================================================================================
 *
 * @property displayName UI 切换器中展示的模式名称
 * @property description 模式特性的辅助说明文案
 */
enum class FolderLayoutMode(val displayName: String, val description: String) {
    /**
     * 现代化视图 (移动端优先推荐)：包含微晶手风琴与双层画廊，针对单手触控防误触优化
     */
    MODERN("现代化视图 (推荐)", "手风琴折叠与画廊卡片，针对移动端触控优化"),

    /**
     * 极客资源管理器树：类似桌面 IDE 的多层目录树，层级结构严谨清晰
     */
    CLASSIC_TREE("极客资源管理器树", "类似桌面 IDE 的目录树，层级结构严谨")
}

/**
 * 现代化视图下的子展示样式枚举
 *
 * @property displayName UI 切换器显示的样式名称
 */
enum class ModernFolderStyle(val displayName: String) {
    /**
     * 手风琴折叠分组列表：支持快速展开/收起指定目录组
     */
    ACCORDION("手风琴列表"),

    /**
     * 双层画廊下钻大卡片网格：类似相册与文件管理器的大图标目录视觉导航
     */
    GALLERY("画廊卡片")
}
