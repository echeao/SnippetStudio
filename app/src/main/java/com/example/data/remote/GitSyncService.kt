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
            val fileName = snippet.safeGitFileName
            val fileMap = mapOf(fileName to GistFileRequest(content = snippet.content.ifEmpty { "// Empty snippet" }))

            val existingGistId = snippet.gitGistId
            if (!existingGistId.isNullOrBlank()) {
                // Update existing Gist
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
                        gitHtmlUrl = gist.htmlUrl,
                        lastSyncedAt = System.currentTimeMillis()
                    )
                    Result.success(updated)
                } else {
                    // If update failed (e.g. 404 deleted remotely), fallback to creating new
                    createGistInternal(snippet, config, authHeader, fileMap)
                }
            } else {
                createGistInternal(snippet, config, authHeader, fileMap)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun createGistInternal(
        snippet: SnippetEntity,
        config: GitConfig,
        authHeader: String,
        fileMap: Map<String, GistFileRequest>
    ): Result<SnippetEntity> {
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
                gitHtmlUrl = gist.htmlUrl,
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
            val filePath = "snippets/${snippet.safeGitFileName}"
            
            // Check existing file SHA
            var sha: String? = null
            val getFileResp = api.getRepoFile(authHeader, owner, config.repoName, filePath, config.branch)
            if (getFileResp.isSuccessful && getFileResp.body() != null) {
                sha = getFileResp.body()!!.sha
            }

            val base64Content = Base64.encodeToString(
                snippet.content.toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )
            val commitReq = RepoContentRequest(
                message = "Update snippet: ${snippet.title} (Snippet Studio)",
                content = base64Content,
                branch = config.branch,
                sha = sha
            )
            val putResp = api.createOrUpdateRepoFile(authHeader, owner, config.repoName, filePath, commitReq)
            if (putResp.isSuccessful && putResp.body() != null) {
                val body = putResp.body()!!
                val updated = snippet.copy(
                    gitSyncStatus = "SYNCED",
                    gitHtmlUrl = body.htmlUrl,
                    lastSyncedAt = System.currentTimeMillis()
                )
                Result.success(updated)
            } else {
                Result.failure(Exception("同步至仓库失败: HTTP ${putResp.code()} ${putResp.message()}"))
            }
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
            val response = api.getGists(authHeader, page = 1, perPage = 50)
            if (!response.isSuccessful || response.body() == null) {
                return Result.failure(Exception("获取远程 Gist 失败: HTTP ${response.code()}"))
            }

            val remoteGists = response.body()!!
            val pulledSnippets = mutableListOf<SnippetEntity>()

            for (gist in remoteGists) {
                for ((fileName, fileData) in gist.files) {
                    val rawUrl = fileData.rawUrl
                    val content = fileData.content ?: (if (!rawUrl.isNullOrBlank()) {
                        // Fetch individual gist file content if not embedded
                        try {
                            val detailResp = api.getGist(authHeader, gist.id)
                            detailResp.body()?.files?.get(fileName)?.content ?: ""
                        } catch (e: Exception) { "" }
                    } else "")

                    val detectedLang = CodeLanguage.fromDisplayName(fileData.language ?: "Markdown")
                    val existing = existingSnippets.firstOrNull { it.gitGistId == gist.id }

                    val snippet = SnippetEntity(
                        id = existing?.id ?: 0,
                        title = gist.description?.removePrefix("[Snippet Studio] ")?.takeIf { it.isNotBlank() }
                            ?: fileName.substringBeforeLast('.'),
                        category = detectedLang.displayName,
                        content = content.ifBlank { "// Empty Gist content" },
                        isStarred = existing?.isStarred ?: false,
                        tags = "Git,Gist,${detectedLang.displayName}",
                        gitSyncStatus = "SYNCED",
                        gitGistId = gist.id,
                        gitFileName = fileName,
                        gitHtmlUrl = gist.htmlUrl,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        updatedAt = System.currentTimeMillis(),
                        lastSyncedAt = System.currentTimeMillis()
                    )
                    pulledSnippets.add(snippet)
                }
            }
            Result.success(pulledSnippets)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
