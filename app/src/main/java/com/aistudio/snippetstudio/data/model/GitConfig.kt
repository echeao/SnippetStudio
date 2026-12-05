package com.aistudio.snippetstudio.data.model

import androidx.compose.runtime.Immutable

/**
 * =========================================================================================
 * 架构分层：数据模型层 (Data Model Layer)
 * 模块定位：GitHub 云端同步与仓库绑定配置模型 (Immutable Presentation Model)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 状态驱动 UI (State-driven UI)：
 *    - 作为 Compose UI 与持久化存储层（[GitPreferences]）之间的不可变桥梁。
 *    - 标注 `@Immutable` 确保在 Compose 组件中传递时不会引发不必要的重组。
 * 2. 安全与凭证敏感红线：
 *    - [token] 为用户的 GitHub Personal Access Token (PAT)，在日志打印或导出时必须脱敏。
 * 3. 同步模式区分：
 *    - 支持 [GitTargetType.GITHUB_GIST]（独立碎片化代码片段，易于分享）
 *    - 支持 [GitTargetType.GITHUB_REPO]（完整 Git 仓库模式，将代码按文件夹结构组织为物理文件并提交）
 * =========================================================================================
 */
@Immutable
data class GitConfig(
    /**
     * GitHub 个人访问令牌 (Personal Access Token, PAT)
     * 需具备 'gist' 权限（用于 Gist 模式）或 'repo' 权限（用于 Repo 模式）
     */
    val token: String = "",

    /**
     * 当前绑定的 GitHub 用户名（通过 API 自动校验拉取）
     */
    val username: String = "",

    /**
     * 当前选定的同步目标类型（Gist 或 完整代码仓库）
     */
    val targetType: GitTargetType = GitTargetType.GITHUB_GIST,

    /**
     * 目标仓库所属的所有者/组织名（若为空则默认使用当前 [username]）
     */
    val repoOwner: String = "",

    /**
     * 目标仓库名，默认 "snippet-studio-vault"
     */
    val repoName: String = "snippet-studio-vault",

    /**
     * 同步推送的目标分支，默认为 "main"
     */
    val branch: String = "main",

    /**
     * 是否开启保存时自动同步（在本地修改并保存片段时静默尝试后台推送）
     */
    val autoSyncOnSave: Boolean = false,

    /**
     * Gist 是否设为私有 (Secret Gist)：若为 true 则在 GitHub 上对未授权用户不可见
     */
    val isPrivateGist: Boolean = true,

    /**
     * 最近一次成功同步完成的时间戳
     */
    val lastSyncTime: Long = 0L,

    /**
     * GitHub 用户的头像 URL 地址（用于在设置与同步面板渲染圆形头像）
     */
    val avatarUrl: String? = null,

    /**
     * 用户在 GitHub 上的公开 Gist 计数统计
     */
    val publicGistsCount: Int = 0,

    /**
     * 当前 Token 鉴权状态：true 表示已通过 API `/user` 校验成功
     */
    val isAuthenticated: Boolean = false,

    /**
     * 目标仓库是否存在并具备写入权限的校验状态
     */
    val isRepoVerified: Boolean = false
)

/**
 * Git 同步目标类型枚举
 */
enum class GitTargetType(val label: String, val description: String) {
    /**
     * GitHub Gist 模式：每个代码片段独立保存为一个 Gist，适合快速片段同步
     */
    GITHUB_GIST("GitHub Gist (推荐)", "独立代码片段存储，支持公开或私有 Gist"),

    /**
     * GitHub 仓库模式：所有代码片段按层级目录结构统一提交至指定代码仓库中
     */
    GITHUB_REPO("GitHub 仓库同步", "同步所有代码片段为 Git 仓库中的代码文件")
}
