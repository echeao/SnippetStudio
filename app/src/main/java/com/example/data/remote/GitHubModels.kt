package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class GitHubUserResponse(
    val login: String,
    val id: Long,
    val name: String?,
    @param:Json(name = "avatar_url")
    val avatarUrl: String?,
    @param:Json(name = "html_url")
    val htmlUrl: String?,
    @param:Json(name = "public_gists")
    val publicGists: Int = 0,
    @param:Json(name = "public_repos")
    val publicRepos: Int = 0,
    val bio: String?
)

@JsonClass(generateAdapter = true)
data class GistResponse(
    val id: String,
    val description: String?,
    val public: Boolean,
    @param:Json(name = "html_url")
    val htmlUrl: String,
    @param:Json(name = "created_at")
    val createdAt: String?,
    @param:Json(name = "updated_at")
    val updatedAt: String?,
    val files: Map<String, GistFileResponse>
)

@JsonClass(generateAdapter = true)
data class GistFileResponse(
    val filename: String?,
    val type: String?,
    val language: String?,
    @param:Json(name = "raw_url")
    val rawUrl: String?,
    val size: Int?,
    val content: String?
)

@JsonClass(generateAdapter = true)
data class GistRequest(
    val description: String,
    val public: Boolean,
    val files: Map<String, GistFileRequest>
)

@JsonClass(generateAdapter = true)
data class GistFileRequest(
    val content: String,
    val filename: String? = null
)

@JsonClass(generateAdapter = true)
data class RepoContentRequest(
    val message: String,
    val content: String, // Base64 encoded content
    val branch: String = "main",
    val sha: String? = null
)

@JsonClass(generateAdapter = true)
data class RepoContentResponse(
    val name: String?,
    val path: String?,
    val sha: String?,
    val size: Int?,
    val type: String? = "file",
    @param:Json(name = "html_url")
    val htmlUrl: String?,
    val content: String?,
    val encoding: String?
)

/**
 * GitHub 创建或更新仓库文件 (PUT /repos/{owner}/{repo}/contents/{path}) 官方复合响应体
 */
@JsonClass(generateAdapter = true)
data class RepoCreateOrUpdateFileResponse(
    val content: RepoFileDetailItem? = null,
    val commit: RepoCommitSummary? = null
)

@JsonClass(generateAdapter = true)
data class RepoFileDetailItem(
    val name: String? = null,
    val path: String? = null,
    val sha: String? = null,
    val size: Int? = null,
    @param:Json(name = "html_url")
    val htmlUrl: String? = null,
    @param:Json(name = "download_url")
    val downloadUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class RepoCommitSummary(
    val sha: String? = null,
    @param:Json(name = "html_url")
    val htmlUrl: String? = null
)

@JsonClass(generateAdapter = true)
data class CreateRepoRequest(
    val name: String,
    val description: String = "Code snippets synchronized with Snippet Studio Pro",
    val private: Boolean = true,
    @param:Json(name = "auto_init")
    val autoInit: Boolean = true
)

/**
 * 删除 GitHub 仓库指定路径文件的请求载荷
 * @property message Git 提交日志说明
 * @property sha 待删除文件的最新 Blob SHA 校验哈希（GitHub 强制要求校验）
 * @property branch 提交目标分支，默认 "main"
 */
@JsonClass(generateAdapter = true)
data class DeleteRepoContentRequest(
    val message: String,
    val sha: String,
    val branch: String = "main"
)

/**
 * GitHub 仓库详细元数据响应体
 */
@JsonClass(generateAdapter = true)
data class RepoDetailResponse(
    val name: String,
    val description: String? = null,
    val private: Boolean = true,
    @param:Json(name = "default_branch")
    val defaultBranch: String = "main",
    @param:Json(name = "html_url")
    val htmlUrl: String? = null
)
