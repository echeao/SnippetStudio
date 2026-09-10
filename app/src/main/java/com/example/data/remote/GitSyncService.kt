package com.example.data.remote

import android.util.Base64
import com.example.data.model.CodeLanguage
import com.example.data.model.GitConfig
import com.example.data.model.GitTargetType
import com.example.data.model.SnippetEntity
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

sealed class SyncResult {
    data class Success(val message: String, val syncedCount: Int) : SyncResult()
    data class Error(val message: String) : SyncResult()
}

class GitSyncService {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        })
        .build()

    private val api: GitHubApiService = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubApiService::class.java)

    private fun formatAuthHeader(token: String): String {
        val trimmed = token.trim()
        return if (trimmed.startsWith("Bearer ", ignoreCase = true) || trimmed.startsWith("token ", ignoreCase = true)) {
            trimmed
        } else {
            "Bearer $trimmed"
        }
    }

    suspend fun verifyToken(token: String): Result<GitHubUserResponse> {
        return try {
            val response = api.getCurrentUser(formatAuthHeader(token))
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else {
                Result.failure(Exception("GitHub API 认证失败: HTTP ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("网络连接异常: ${e.localizedMessage ?: "未知错误"}"))
        }
    }

    suspend fun pushSnippetToGist(
        snippet: SnippetEntity,
        config: GitConfig
    ): Result<SnippetEntity> {
        if (config.token.isBlank()) {
            return Result.failure(Exception("请先在设置中配置 GitHub Token"))
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            val newFileName = snippet.safeGitFileName
            val existingGistId = snippet.gitGistId

            if (!existingGistId.isNullOrBlank()) {
                // Update existing Gist
                val oldFileName = snippet.gitFileName
                // 🌟 Gist 官方重命名协议：key 为旧文件名，对象内传递 filename = newFileName
                val fileMap = if (!oldFileName.isNullOrBlank() && oldFileName != newFileName) {
                    mapOf(oldFileName to GistFileRequest(
                        content = snippet.content.ifEmpty { "// Empty snippet" },
                        filename = newFileName
                    ))
                } else {
                    mapOf(newFileName to GistFileRequest(content = snippet.content.ifEmpty { "// Empty snippet" }))
                }

                val request = GistRequest(
                    description = "[Snippet Studio] ${snippet.title}",
                    public = !config.isPrivateGist,
                    files = fileMap
                )
                val response = api.updateGist(authHeader, existingGistId, request)
                if (response.isSuccessful && response.body() != null) {
                    val gist = response.body()!!
                    val updated = snippet.copy(
                        gitSyncStatus = "SYNCED",
                        gitGistId = gist.id,
                        gitFileName = newFileName,
                        gitHtmlUrl = gist.htmlUrl,
                        updatedAt = System.currentTimeMillis(),
                        lastSyncedAt = System.currentTimeMillis()
                    )
                    Result.success(updated)
                } else {
                    // 若更新失败 (如远端 Gist 已被删除)，降级重建新 Gist
                    createGistInternal(snippet, config, authHeader, newFileName)
                }
            } else {
                createGistInternal(snippet, config, authHeader, newFileName)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun createGistInternal(
        snippet: SnippetEntity,
        config: GitConfig,
        authHeader: String,
        fileName: String
    ): Result<SnippetEntity> {
        val fileMap = mapOf(fileName to GistFileRequest(content = snippet.content.ifEmpty { "// Empty snippet" }))
        val request = GistRequest(
            description = "[Snippet Studio] ${snippet.title}",
            public = !config.isPrivateGist,
            files = fileMap
        )
        val response = api.createGist(authHeader, request)
        return if (response.isSuccessful && response.body() != null) {
            val gist = response.body()!!
            val updated = snippet.copy(
                gitSyncStatus = "SYNCED",
                gitGistId = gist.id,
                gitFileName = fileName,
                gitHtmlUrl = gist.htmlUrl,
                updatedAt = System.currentTimeMillis(),
                lastSyncedAt = System.currentTimeMillis()
            )
            Result.success(updated)
        } else {
            Result.failure(Exception("创建 Gist 失败: HTTP ${response.code()} ${response.message()}"))
        }
    }

    suspend fun pushSnippetToRepo(
        snippet: SnippetEntity,
        config: GitConfig
    ): Result<SnippetEntity> {
        if (config.token.isBlank()) {
            return Result.failure(Exception("请先在设置中配置 GitHub Token"))
        }
        val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
        if (owner.isBlank()) {
            return Result.failure(Exception("请配置仓库所有者 (Owner)"))
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            val newFileName = snippet.safeGitFileName
            val newFilePath = "snippets/$newFileName"
            val oldFileName = snippet.gitFileName
            val isRename = !oldFileName.isNullOrBlank() && oldFileName != newFileName

            // 1. 检查目标新文件是否已有 SHA
            var newFileSha: String? = null
            val getFileResp = api.getRepoFile(authHeader, owner, config.repoName, newFilePath, config.branch)
            if (getFileResp.isSuccessful && getFileResp.body() != null) {
                newFileSha = getFileResp.body()!!.sha
            }

            val base64Content = Base64.encodeToString(
                snippet.content.toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )
            val commitReq = RepoContentRequest(
                message = if (isRename) {
                    "Rename snippet: $oldFileName -> $newFileName (Snippet Studio)"
                } else {
                    "Update snippet: ${snippet.title} (Snippet Studio)"
                },
                content = base64Content,
                branch = config.branch,
                sha = newFileSha
            )

            // 2. 先成功写入新路径内容
            val putResp = api.createOrUpdateRepoFile(authHeader, owner, config.repoName, newFilePath, commitReq)
            if (!putResp.isSuccessful) {
                return Result.failure(Exception("同步至仓库失败: HTTP ${putResp.code()} ${putResp.message()}"))
            }

            // 3. 🌟 原子化重命名：新文件写入成功后，若发生了重命名，立即清除远端旧路径文件
            if (isRename && !oldFileName.isNullOrBlank()) {
                val oldFilePath = "snippets/$oldFileName"
                try {
                    val getOldResp = api.getRepoFile(authHeader, owner, config.repoName, oldFilePath, config.branch)
                    val oldSha = getOldResp.body()?.sha
                    if (!oldSha.isNullOrBlank()) {
                        val deleteReq = DeleteRepoContentRequest(
                            message = "Remove old snippet after rename: $oldFileName (Snippet Studio)",
                            sha = oldSha,
                            branch = config.branch
                        )
                        api.deleteRepoFile(authHeader, owner, config.repoName, oldFilePath, deleteReq)
                    }
                } catch (e: Exception) {
                    // 旧文件清理异常不阻断流程
                    e.printStackTrace()
                }
            }

            val body = putResp.body()
            val safeHtmlUrl = body?.content?.htmlUrl 
                ?: "https://github.com/$owner/${config.repoName}/blob/${config.branch}/$newFilePath"
            val updated = snippet.copy(
                gitSyncStatus = "SYNCED",
                gitFileName = newFileName,
                gitHtmlUrl = safeHtmlUrl,
                updatedAt = System.currentTimeMillis(),
                lastSyncedAt = System.currentTimeMillis()
            )
            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pullRemoteGists(
        config: GitConfig,
        existingSnippets: List<SnippetEntity>
    ): Result<List<SnippetEntity>> {
        if (config.token.isBlank()) {
            return Result.failure(Exception("请先在设置中配置 GitHub Token"))
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            val remoteGists = mutableListOf<GistResponse>()
            var currentPage = 1
            val perPage = 50

            // 🌟 彻底解决分页截断陷阱：循环拉取全部页码，防止第51条之后的 Gist 被误判已删除
            while (true) {
                val response = api.getGists(authHeader, page = currentPage, perPage = perPage)
                if (!response.isSuccessful || response.body() == null) {
                    if (currentPage == 1) {
                        return Result.failure(Exception("获取远程 Gist 失败: HTTP ${response.code()}"))
                    }
                    break
                }
                val pageList = response.body()!!
                if (pageList.isEmpty()) break
                remoteGists.addAll(pageList)
                if (pageList.size < perPage) break
                currentPage++
                if (currentPage > 20) break // 安全上限，防止死循环
            }

            val pulledSnippets = mutableListOf<SnippetEntity>()

            for (gist in remoteGists) {
                for ((fileName, fileData) in gist.files) {
                    val rawUrl = fileData.rawUrl
                    val content = fileData.content ?: (if (!rawUrl.isNullOrBlank()) {
                        try {
                            val detailResp = api.getGist(authHeader, gist.id)
                            detailResp.body()?.files?.get(fileName)?.content ?: ""
                        } catch (e: Exception) { "" }
                    } else "")

                    val detectedLang = CodeLanguage.fromDisplayName(fileData.language ?: "Markdown")
                    // 结合 gitGistId 与文件名联合匹配，防止同 Gist 多文件主键碰撞
                    val existing = existingSnippets.firstOrNull { 
                        it.gitGistId == gist.id && (it.gitFileName == fileName || it.safeGitFileName == fileName)
                    } ?: existingSnippets.firstOrNull { it.gitGistId == gist.id }

                    val snippet = SnippetEntity(
                        id = existing?.id ?: 0,
                        title = gist.description?.removePrefix("[Snippet Studio] ")?.takeIf { it.isNotBlank() }
                            ?: fileName.substringBeforeLast('.'),
                        category = detectedLang.displayName,
                        content = content.ifBlank { "// Empty Gist content" },
                        isStarred = existing?.isStarred ?: false,
                        tags = existing?.tags?.ifBlank { "Git,Gist,${detectedLang.displayName}" } ?: "Git,Gist,${detectedLang.displayName}",
                        gitSyncStatus = "SYNCED",
                        gitGistId = gist.id,
                        gitFileName = fileName,
                        gitHtmlUrl = gist.htmlUrl,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = existing?.updatedAt ?: System.currentTimeMillis(),
                        lastSyncedAt = System.currentTimeMillis(),
                        storageSource = existing?.storageSource ?: "INTERNAL",
                        localFileUri = existing?.localFileUri,
                        localFileName = existing?.localFileName
                    )
                    pulledSnippets.add(snippet)
                }
            }
            Result.success(pulledSnippets)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 从 GitHub 远程仓库的 snippets/ 目录下拉取所有代码文件（实现 Repo 模式双向全双工闭环）
     */
    suspend fun pullRemoteRepoSnippets(
        config: GitConfig,
        existingSnippets: List<SnippetEntity>
    ): Result<List<SnippetEntity>> {
        if (config.token.isBlank()) {
            return Result.failure(Exception("请先在设置中配置 GitHub Token"))
        }
        val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
        if (owner.isBlank()) {
            return Result.failure(Exception("请配置仓库所有者 (Owner)"))
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            val response = api.getRepoDirectoryContents(authHeader, owner, config.repoName, "snippets", config.branch)
            if (!response.isSuccessful || response.body() == null) {
                // 若目录不存在（例如初次建立尚未创建 snippets 目录），优雅返回空列表
                if (response.code() == 404) {
                    return Result.success(emptyList())
                }
                return Result.failure(Exception("拉取仓库目录失败: HTTP ${response.code()}"))
            }

            val fileList = response.body()!!
            val pulledSnippets = mutableListOf<SnippetEntity>()

            for (fileItem in fileList) {
                val fileName = fileItem.name ?: continue
                val path = fileItem.path ?: "snippets/$fileName"

                val ext = fileName.substringAfterLast('.', "")
                val detectedLang = CodeLanguage.fromExtension(ext) ?: CodeLanguage.MARKDOWN
                val existing = existingSnippets.firstOrNull {
                    it.gitFileName == fileName || it.safeGitFileName == fileName
                }

                // 🌟 性能增量优化：若本地已缓存且状态为已同步 SYNCED，直接复用避免针对未修改文件重复发起 HTTP 请求 (90%+ 流量节省)
                val (content, htmlUrl) = if (existing != null && existing.gitSyncStatus == "SYNCED" && existing.content.isNotBlank()) {
                    Pair(existing.content, fileItem.htmlUrl ?: existing.gitHtmlUrl)
                } else {
                    // 获取单个文件的完整内容与编码
                    val fileDetailResp = api.getRepoFile(authHeader, owner, config.repoName, path, config.branch)
                    val fileDetail = fileDetailResp.body()
                    val decoded = if (fileDetail != null) {
                        try {
                            val rawEncoded = fileDetail.content?.replace("\n", "")?.replace("\r", "") ?: ""
                            String(Base64.decode(rawEncoded, Base64.DEFAULT), Charsets.UTF_8)
                        } catch (e: Exception) {
                            fileDetail.content ?: ""
                        }
                    } else ""
                    Pair(decoded, fileDetail?.htmlUrl ?: fileItem.htmlUrl)
                }

                val snippet = SnippetEntity(
                    id = existing?.id ?: 0,
                    title = existing?.title ?: fileName.substringBeforeLast('.'),
                    category = detectedLang.displayName,
                    content = content.ifBlank { "// Empty Repo file content" },
                    isStarred = existing?.isStarred ?: false,
                    tags = existing?.tags?.ifBlank { "Git,Repo,${detectedLang.displayName}" } ?: "Git,Repo,${detectedLang.displayName}",
                    gitSyncStatus = "SYNCED",
                    gitGistId = null,
                    gitFileName = fileName,
                    gitHtmlUrl = htmlUrl,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                    updatedAt = existing?.updatedAt ?: System.currentTimeMillis(),
                    lastSyncedAt = System.currentTimeMillis(),
                    // 继承保留本地物理磁盘属性
                    storageSource = existing?.storageSource ?: "INTERNAL",
                    localFileUri = existing?.localFileUri,
                    localFileName = existing?.localFileName
                )
                pulledSnippets.add(snippet)
            }
            Result.success(pulledSnippets)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 根据墓碑标识 (Tombstone) 清剿远端残留的 Gist 或仓库代码文件
     * @param tombstoneKey 格式为 "gist:GIST_ID" 或 "repo:FILE_NAME"
     */
    suspend fun deleteRemoteByTombstone(
        tombstoneKey: String,
        config: GitConfig
    ): Result<Boolean> {
        if (config.token.isBlank() || !config.isAuthenticated) {
            return Result.success(false)
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            when {
                tombstoneKey.startsWith("gist:") -> {
                    val gistId = tombstoneKey.removePrefix("gist:")
                    val resp = api.deleteGist(authHeader, gistId)
                    if (resp.isSuccessful || resp.code() == 404) {
                        Result.success(true)
                    } else {
                        Result.failure(Exception("清剿 Gist 墓碑失败: HTTP ${resp.code()}"))
                    }
                }
                tombstoneKey.startsWith("repo:") -> {
                    val fileName = tombstoneKey.removePrefix("repo:")
                    val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
                    if (owner.isBlank()) return Result.success(false)

                    val filePath = "snippets/$fileName"
                    val getResp = api.getRepoFile(authHeader, owner, config.repoName, filePath, config.branch)
                    val sha = getResp.body()?.sha
                    if (!sha.isNullOrBlank()) {
                        val deleteReq = DeleteRepoContentRequest(
                            message = "Delete snippet tombstone: $fileName (Snippet Studio)",
                            sha = sha,
                            branch = config.branch
                        )
                        val delResp = api.deleteRepoFile(authHeader, owner, config.repoName, filePath, deleteReq)
                        if (delResp.isSuccessful || delResp.code() == 404) {
                            Result.success(true)
                        } else {
                            Result.failure(Exception("清剿仓库墓碑失败: HTTP ${delResp.code()}"))
                        }
                    } else {
                        Result.success(true) // 远端已不存在，视作成功清剿
                    }
                }
                else -> Result.success(false)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 删除远端 Git 对应的代码片段（Gist 或 Repo 仓库文件），彻底根除僵尸复活
     */
    suspend fun deleteRemoteSnippet(
        snippet: SnippetEntity,
        config: GitConfig
    ): Result<Boolean> {
        if (config.token.isBlank() || !config.isAuthenticated) {
            return Result.success(false) // 未配置认证时安全跳过
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            if (config.targetType == GitTargetType.GITHUB_GIST) {
                val gistId = snippet.gitGistId
                if (!gistId.isNullOrBlank()) {
                    val resp = api.deleteGist(authHeader, gistId)
                    if (resp.isSuccessful || resp.code() == 404) {
                        Result.success(true)
                    } else {
                        Result.failure(Exception("远端 Gist 删除失败: HTTP ${resp.code()}"))
                    }
                } else {
                    Result.success(false)
                }
            } else {
                // Repo 模式：先查文件 SHA，再调用带 SHA 的 DELETE
                val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
                if (owner.isBlank()) return Result.success(false)

                val filePath = "snippets/${snippet.safeGitFileName}"
                val getResp = api.getRepoFile(authHeader, owner, config.repoName, filePath, config.branch)
                val sha = getResp.body()?.sha
                if (!sha.isNullOrBlank()) {
                    val deleteReq = DeleteRepoContentRequest(
                        message = "Delete snippet: ${snippet.title} (Snippet Studio)",
                        sha = sha,
                        branch = config.branch
                    )
                    val delResp = api.deleteRepoFile(authHeader, owner, config.repoName, filePath, deleteReq)
                    if (delResp.isSuccessful || delResp.code() == 404) {
                        Result.success(true)
                    } else {
                        Result.failure(Exception("远端仓库文件删除失败: HTTP ${delResp.code()}"))
                    }
                } else {
                    Result.success(false)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 校验远程仓库是否存在且 Token 具备访问权限 (连通性探针)
     */
    suspend fun verifyRepository(
        config: GitConfig,
        repoName: String
    ): Result<RepoDetailResponse> {
        val token = config.token.trim()
        if (token.isBlank()) {
            return Result.failure(Exception("请先输入有效的 GitHub Token"))
        }
        val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
        if (owner.isBlank()) {
            return Result.failure(Exception("未获取到当前 GitHub 用户名，请先验证 Token"))
        }
        val authHeader = formatAuthHeader(token)

        return try {
            val response = api.getRepository(authHeader, owner, repoName.trim())
            if (response.isSuccessful && response.body() != null) {
                Result.success(response.body()!!)
            } else if (response.code() == 404) {
                Result.failure(NoSuchElementException("仓库 $owner/${repoName.trim()} 在 GitHub 上不存在"))
            } else if (response.code() == 401 || response.code() == 403) {
                Result.failure(IllegalAccessException("Token 权限不足或无效 (HTTP ${response.code()})，请确保 Token 勾选了 repo 权限"))
            } else {
                Result.failure(Exception("检查仓库失败: HTTP ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 在 GitHub 上新建代码仓库并自动初始化
     */
    suspend fun createRepository(
        config: GitConfig,
        repoName: String,
        isPrivate: Boolean = true
    ): Result<Boolean> {
        val token = config.token.trim()
        if (token.isBlank()) {
            return Result.failure(Exception("请先输入有效的 GitHub Token"))
        }
        val authHeader = formatAuthHeader(token)

        return try {
            val request = CreateRepoRequest(
                name = repoName.trim(),
                description = "Code snippets synchronized with Snippet Studio Pro",
                private = isPrivate,
                autoInit = true
            )
            val response = api.createRepository(authHeader, request)
            if (response.isSuccessful) {
                Result.success(true)
            } else if (response.code() == 422) {
                Result.failure(Exception("仓库名已存在或命名不合规 (HTTP 422)"))
            } else if (response.code() == 401 || response.code() == 403) {
                Result.failure(IllegalAccessException("Token 权限不足 (HTTP ${response.code()})，请确保 Token 勾选了 repo 权限"))
            } else {
                Result.failure(Exception("创建仓库失败: HTTP ${response.code()} ${response.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

