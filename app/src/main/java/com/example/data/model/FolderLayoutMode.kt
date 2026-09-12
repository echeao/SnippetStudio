package com.example.data.model

/**
 * 文件仓库主布局架构模式枚举
 * 采用物理隔离设计，彻底解决复杂手势与返回栈冲突
 */
enum class FolderLayoutMode(val displayName: String, val description: String) {
    /**
     * 现代化视图 (推荐)：包含微晶手风琴与双层画廊，针对移动端触控防误触与单手操作优化
     */
    MODERN("现代化视图 (推荐)", "手风琴折叠与画廊卡片，针对移动端触控优化"),

    /**
     * 极客资源管理器树：类似桌面 IDE 的多层目录树，层级结构严谨清晰
     */
    CLASSIC_TREE("极客资源管理器树", "类似桌面 IDE 的目录树，层级结构严谨")
}

/**
 * 现代化视图下的子展示样式枚举
 */
enum class ModernFolderStyle(val displayName: String) {
    /**
     * 方案 A：微晶手风琴折叠分组列表
     */
    ACCORDION("手风琴列表"),

    /**
     * 方案 B：双层画廊下钻大卡片网格
     */
    GALLERY("画廊卡片")
}
