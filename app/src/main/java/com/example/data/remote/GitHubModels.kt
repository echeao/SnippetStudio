package com.example.data.remote

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

/**
 * =========================================================================================
 * 架构分层：远程网络数据传输对象层 (Remote DTO Layer)
 * 模块定位：GitHub API 请求与响应序列化模型集合 (Moshi Data Transfer Objects)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 现代 JSON 序列化库选型 (Moshi vs Gson/Jackson)：
 *    - 为什么选用 Square 公司的 Moshi？
 *      a) 完美的 Kotlin 原生支持（非空类型安全、默认参数值感知）；
 *      b) 编译期代码生成（`@JsonClass(generateAdapter = true)`）：
 *         在编译期由 KSP 生成专用的 `JsonAdapter`，运行阶段完全零反射（Zero Reflection），
 *         大幅度降低 Android 移动端冷启动耗时与内存分配。
 * 2. 字段重命名注解用法（`@param:Json`）：
 *    - 当使用 Kotlin 主构造函数声明属性时，若需要自定义 JSON 键名（例如下划线命名 `avatar_url`），
 *      需标注 `@param:Json(name = "avatar_url")` 作用于构造参数，确保 Moshi 代码生成器正确绑定。
 * =========================================================================================
 */

/**
 * GitHub 用户基本资料 API 响应实体 (/user)
 *
 * @property login GitHub 登录用户名（如 "octocat"）
 * @property id 用户的唯一数字 ID
 * @property name 用户的对外公开显示昵称
 * @property avatarUrl 用户头像网络图片 CDN 地址
 * @property htmlUrl 用户的个人主页网址
 * @property publicGists 公开 Gist 代码片段数量
 * @property publicRepos 公开 Git 仓库数量
 * @property bio 个人签名或简介
 */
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

/**
 * GitHub Gist 详情与列表响应实体 (/gists/{id})
 *
 * @property id Gist 唯一哈希字符串（32 位十六进制）
 * @property description 片段简介说明
 * @property public 是否为公开 Gist（true 公开，false 私有加密）
 * @property htmlUrl 网页端查看直达链接
 * @property createdAt 创建时间（ISO 8601 UTC 字符串）
 * @property updatedAt 最近修改时间
 * @property files Gist 内部包含的文件名到文件详情实体的键值对字典
 */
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

/**
 * Gist 单个文件响应实体
 *
 * @property filename 物理文件名（含后缀）
 * @property type 文件 MIME 类型
 * @property language 识别出的编程语言名称
 * @property rawUrl 原始内容直链 URL
 * @property size 文本字节大小
 * @property content 完整的代码文本内容
 */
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

/**
 * 创建或更新 Gist 的请求载荷
 *
 * @property description 描述说明
 * @property public 是否公开
 * @property files 待提交的文件变动字典
 */
@JsonClass(generateAdapter = true)
data class GistRequest(
    val description: String,
    val public: Boolean,
    val files: Map<String, GistFileRequest>
)

/**
 * Gist 文件编辑载荷
 *
 * 【重命名协议】：
 * 若需要将文件重命名，在 [GistRequest.files] 的 Map 中，key 传入旧文件名，
 * 对象内部的 [filename] 传入目标新文件名。
 *
 * @property content 最新代码文本（若传 null 则表示从 Gist 中删除该文件）
 * @property filename 重命名时的目标新物理文件名
 */
@JsonClass(generateAdapter = true)
data class GistFileRequest(
    val content: String,
    val filename: String? = null
)

/**
 * 仓库文件创建/修改请求载荷 (PUT /repos/{owner}/{repo}/contents/{path})
 *
 * @property message Git Commit 提交日志说明
 * @property content Base64 编码后的文件文本内容
 * @property branch 提交目标分支，默认 "main"
 * @property sha 覆写更新时必须提供待覆写文件在远端当前最新的 Blob SHA，新建文件时传 null
 */
@JsonClass(generateAdapter = true)
data class RepoContentRequest(
    val message: String,
    val content: String,
    val branch: String = "main",
    val sha: String? = null
)

/**
 * 仓库文件/目录查询响应实体 (GET /repos/{owner}/{repo}/contents/{path})
 *
 * @property name 文件或目录名
 * @property path 仓库中的相对完整路径
 * @property sha 该文件的 Git Blob SHA 校验哈希值
 * @property size 文件字节数
 * @property type 实体类型："file" 表示普通文件，"dir" 表示目录
 * @property htmlUrl 网页版直链
 * @property content 远端返回的文件 Base64 文本正文（目录时为 null）
 * @property encoding 编码方式，通常为 "base64"
 */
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
 * GitHub 仓库创建或更新文件官方复合响应体
 */
@JsonClass(generateAdapter = true)
data class RepoCreateOrUpdateFileResponse(
    val content: RepoFileDetailItem? = null,
    val commit: RepoCommitSummary? = null
)

/**
 * 成功写入后的文件详情项
 */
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

/**
 * 伴随文件写入生成的 Git Commit 摘要
 */
@JsonClass(generateAdapter = true)
data class RepoCommitSummary(
    val sha: String? = null,
    @param:Json(name = "html_url")
    val htmlUrl: String? = null
)

/**
 * 新建代码仓库请求载荷 (/user/repos)
 *
 * @property name 仓库名称
 * @property description 仓库简短描述
 * @property private 是否设为私有仓库
 * @property autoInit 是否自动生成初始 README 提交初始化 main 分支
 */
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
 *
 * @property message Git 提交日志说明
 * @property sha 待删除文件的最新 Blob SHA 校验哈希（GitHub 强制要求校验，防并发误删）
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
 *
 * @property name 仓库名
 * @property description 描述
 * @property private 是否私有
 * @property defaultBranch 默认主分支名称（如 "main" 或 "master"）
 * @property htmlUrl 仓库网页主页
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

/**
 * .snippet-studio.json 仓库全局元数据索引文件结构
 * 与 Web 端 SnippetMetaIndex 完全对齐，承载跨端星标与多维标签
 */
@JsonClass(generateAdapter = true)
data class SnippetStudioMetaIndex(
    val version: Int = 1,
    val snippets: Map<String, SnippetStudioMetaItem> = emptyMap()
)

/**
 * .snippet-studio.json 单个代码片段的元数据条目
 * 与 Web 端 SnippetMeta 完全对齐
 */
@JsonClass(generateAdapter = true)
data class SnippetStudioMetaItem(
    val starred: Boolean = false,
    val tags: String = "",
    @param:Json(name = "createdAt")
    val createdAt: Long = System.currentTimeMillis(),
    @param:Json(name = "updatedAt")
    val updatedAt: Long = System.currentTimeMillis()
)
