package com.example.data.model

import androidx.compose.runtime.Immutable

@Immutable
data class GitConfig(
    val token: String = "",
    val username: String = "",
    val targetType: GitTargetType = GitTargetType.GITHUB_GIST, // GITHUB_GIST or GITHUB_REPO
    val repoOwner: String = "",
    val repoName: String = "snippet-studio-vault",
    val branch: String = "main",
    val autoSyncOnSave: Boolean = false,
    val isPrivateGist: Boolean = true,
    val lastSyncTime: Long = 0L,
    val avatarUrl: String? = null,
    val publicGistsCount: Int = 0,
    val isAuthenticated: Boolean = false,
    val isRepoVerified: Boolean = false
)

enum class GitTargetType(val label: String, val description: String) {
    GITHUB_GIST("GitHub Gist (推荐)", "独立代码片段存储，支持公开或私有 Gist"),
    GITHUB_REPO("GitHub 仓库同步", "同步所有代码片段为 Git 仓库中的代码文件")
}
