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

/**
 * =========================================================================================
 * 架构分层：网络与远程同步层 (Remote Sync Engine Layer)
 * 模块定位：GitHub 双向同步引擎与冲突检测器 (Git Bi-directional Sync Engine)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 为什么移动端代码同步需要「乐观并发控制」(Optimistic Concurrency Control - OCC)？
 *    - 开发者在多台设备（如手机、平板、桌面 IDE）上可能同时编辑同一个代码片段；
 *    - 如果手机端盲目将本地内容 `PUT` 强推覆盖 GitHub 远端，会导致用户在桌面端刚提交的高精代码被无情抹掉；
 *    - 解决方案：引入三方指纹防覆盖算法（3-Way SHA Fingerprinting）：
 *      记录上次同步时的基准指纹 [SnippetEntity.baseSha]；
 *      当本次尝试推送时，先向 GitHub 查询远端最新的 [remoteSha]：
 *      a) 若 `remoteSha == baseSha`：说明期间远端没有任何并发修改，可安全推送；
 *      b) 若 `remoteSha != baseSha` 且 `localSha != remoteSha`：判定为【真并发冲突 (True Conflict)】！
 *         抛出 [GitConflictException]，携带云端最新代码暂存，交给 UI 层 [ConflictResolutionDialog] 供用户自主裁决。
 * 2. 状态驱动密封类 (Sealed Class)：
 *    - [SyncResult] 利用 Kotlin 密封类表达穷尽的结果状态（Success、Error、Conflict），
 *      在 ViewModel 中通过 `when (result)` 语法可实现 100% 分支覆盖检查，无需 else 保底。
 * 3. 网络协议与编码细节：
 *    - Base64 编码必须指定 `Base64.NO_WRAP`，防止换行符破坏 JSON 序列化；
 *    - 分页拉取（Pagination）防止超 30/50 条截断造成存量数据被误判删除；
 *    - 仓库文件重命名在 Git REST 体系下通过「新路径写入 + 旧路径校验删除」的原子两阶段提交实现。
 * =========================================================================================
 */

/**
 * 同步操作结果密封类
 */
sealed class SyncResult {
    /**
     * 同步成功
     * @property message 成功提示文案
     * @property syncedCount 成功同步条目计数
     */
    data class Success(val message: String, val syncedCount: Int) : SyncResult()

    /**
     * 同步失败
     * @property message 失败原因摘要
     */
    data class Error(val message: String) : SyncResult()

    /**
     * 发现版本冲突
     * @property message 冲突警示文案
     * @property conflictSnippets 发生冲突的代码片段列表
     */
    data class Conflict(val message: String, val conflictSnippets: List<SnippetEntity>) : SyncResult()
}

/**
 * 远程冲突保护异常：当远端 SHA 与基准 SHA 不一致且本地也有修改时抛出，携带远端冲突代码供 UI 裁决
 *
 * @property message 异常描述
 * @property conflictSnippet 注入了云端最新代码的片段实体
 */
class GitConflictException(
    override val message: String,
    val conflictSnippet: SnippetEntity
) : Exception(message)

/**
 * GitHub 双向同步服务核心驱动类
 */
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
                        baseSha = snippet.currentLocalGitSha,
                        conflictContent = null,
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
                baseSha = snippet.currentLocalGitSha,
                conflictContent = null,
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
            val newFilePath = snippet.safeGitFilePath // 动态计算含文件夹的完整远端路径，如 "snippets/algorithms/quicksort.py"
            val newRelativePath = snippet.currentGitRelativePath // 包含相对目录与安全文件名的精准路径，如 "algorithms/quicksort.py"
            val oldGitRecorded = snippet.gitFileName

            // 计算旧文件的可能路径（若旧记录未携带 snippets/ 前缀则自动补全，若此前携带了旧文件夹则保留匹配）
            val oldFilePath = if (!oldGitRecorded.isNullOrBlank()) {
                if (oldGitRecorded.startsWith("snippets/")) oldGitRecorded else "snippets/$oldGitRecorded"
            } else null
            val isPathChanged = oldFilePath != null && oldFilePath != newFilePath

            // 1. 检查目标新文件是否已有 SHA，并执行三方指纹防覆盖冲突探测
            var newFileSha: String? = null
            val getFileResp = api.getRepoFile(authHeader, owner, config.repoName, newFilePath, config.branch)
            if (getFileResp.isSuccessful && getFileResp.body() != null) {
                val remoteBody = getFileResp.body()!!
                val remoteSha = remoteBody.sha
                val remoteContentDecoded = try {
                    val raw = remoteBody.content?.replace("\n", "")?.replace("\r", "") ?: ""
                    String(Base64.decode(raw, Base64.DEFAULT), Charsets.UTF_8)
                } catch (e: Exception) { "" }

                val localSha = snippet.currentLocalGitSha
                val baseSha = snippet.baseSha

                // 🌟 三方指纹防覆盖拦截网 (OCC Guard)：
                // 若远端已被修改 (remoteSha != baseSha)，且本地也有新改动 (localSha != remoteSha)，严禁静默覆盖！
                val isConflict = remoteSha != null && (
                    (baseSha != null && remoteSha != baseSha && localSha != remoteSha) ||
                    (baseSha == null && snippet.gitSyncStatus != "SYNCED" && localSha != remoteSha && remoteContentDecoded.isNotBlank())
                )

                if (isConflict) {
                    val conflictSnippet = snippet.copy(
                        gitSyncStatus = "CONFLICT",
                        conflictContent = remoteContentDecoded,
                        updatedAt = System.currentTimeMillis()
                    )
                    return Result.failure(GitConflictException("远端代码已被修改，已安全拦截自动覆盖", conflictSnippet))
                }
                newFileSha = remoteSha
            }

            val base64Content = Base64.encodeToString(
                snippet.content.toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )
            val commitReq = RepoContentRequest(
                message = if (isPathChanged) {
                    "Move/Rename snippet: $oldFilePath -> $newFilePath (Snippet Studio)"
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

            // 3. 🌟 原子化迁移：新文件写入成功后，若发生了路径改变或重命名，立即清除远端旧路径文件
            if (isPathChanged && !oldFilePath.isNullOrBlank()) {
                try {
                    val getOldResp = api.getRepoFile(authHeader, owner, config.repoName, oldFilePath, config.branch)
                    val oldSha = getOldResp.body()?.sha
                    if (!oldSha.isNullOrBlank()) {
                        val deleteReq = DeleteRepoContentRequest(
                            message = "Remove old snippet after move/rename: $oldFilePath (Snippet Studio)",
                            sha = oldSha,
                            branch = config.branch
                        )
                        api.deleteRepoFile(authHeader, owner, config.repoName, oldFilePath, deleteReq)
                    }
                } catch (e: Exception) {
                    // 旧文件清理异常不阻断主流程
                    e.printStackTrace()
                }
            }

            val body = putResp.body()
            val safeHtmlUrl = body?.content?.htmlUrl 
                ?: "https://github.com/$owner/${config.repoName}/blob/${config.branch}/$newFilePath"
            val newRecordedSha = body?.content?.sha ?: snippet.currentLocalGitSha
            val updated = snippet.copy(
                gitSyncStatus = "SYNCED",
                gitFileName = newRelativePath, // 🌟 持久化存储完整相对子路径，保障下次跨目录移动能100%准确定位并清除旧文件
                gitHtmlUrl = safeHtmlUrl,
                baseSha = newRecordedSha, // 🌟 存储基准指纹，下次修改以此为据
                conflictContent = null, // 清理冲突暂存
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
     * 递归遍历获取 GitHub 仓库指定路径下的所有代码文件及相对文件夹归属
     */
    private suspend fun fetchRepoFilesRecursive(
        authHeader: String,
        owner: String,
        repo: String,
        path: String,
        branch: String,
        currentDepth: Int = 0,
        maxDepth: Int = 4
    ): List<Pair<RepoContentResponse, String>> {
        if (currentDepth > maxDepth) return emptyList()
        val response = api.getRepoDirectoryContents(authHeader, owner, repo, path, branch)
        if (!response.isSuccessful || response.body() == null) return emptyList()

        val items = response.body()!!
        val filePairs = mutableListOf<Pair<RepoContentResponse, String>>()

        for (item in items) {
            val itemName = item.name ?: continue
            val itemPath = item.path ?: "$path/$itemName"
            if (item.type == "dir") {
                // 子目录递归获取
                val subFiles = fetchRepoFilesRecursive(authHeader, owner, repo, itemPath, branch, currentDepth + 1, maxDepth)
                filePairs.addAll(subFiles)
            } else {
                // 计算相对于 "snippets/" 的文件夹相对路径
                // 例如: "snippets/algorithms/quicksort.py" -> "algorithms"
                // 例如: "snippets/quicksort.py" -> ""
                val cleanPath = itemPath.removePrefix("snippets/").removePrefix("snippets")
                val folder = if (cleanPath.contains('/')) {
                    cleanPath.substringBeforeLast('/').trim('/')
                } else {
                    ""
                }
                filePairs.add(Pair(item, folder))
            }
        }
        return filePairs
    }

    /**
     * 从 GitHub 远程仓库的 snippets/ 目录及各级子目录下递归拉取所有代码文件（打通 GitHub 文件夹双向全双工闭环）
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
            // 递归获取 snippets 目录下的所有文件与其所属的相对文件夹
            val filePairs = fetchRepoFilesRecursive(authHeader, owner, config.repoName, "snippets", config.branch)
            val pulledSnippets = mutableListOf<SnippetEntity>()

            for ((fileItem, folder) in filePairs) {
                val fileName = fileItem.name ?: continue
                val path = fileItem.path ?: if (folder.isBlank()) "snippets/$fileName" else "snippets/$folder/$fileName"

                val ext = fileName.substringAfterLast('.', "")
                val detectedLang = CodeLanguage.fromExtension(ext) ?: CodeLanguage.MARKDOWN
                val relativePath = if (folder.isBlank()) fileName else "$folder/$fileName"

                // 🌟 严格路径匹配模型（彻底根除跨子目录同名文件的错误绑定竞态）
                val existing = existingSnippets.firstOrNull { local ->
                    val matchesFolder = local.normalizedFolderPath.equals(folder, ignoreCase = true)
                    val matchesFileName = local.safeGitFileName.equals(fileName, ignoreCase = true) ||
                                          local.gitFileName?.substringAfterLast('/')?.equals(fileName, ignoreCase = true) == true ||
                                          local.gitFileName?.equals(relativePath, ignoreCase = true) == true
                    matchesFolder && matchesFileName
                } ?: existingSnippets.firstOrNull { local ->
                    // 仅当本地与远程同属根目录（空文件夹）且名称匹配时才允许兜底匹配，绝不跨子目录误认
                    folder.isBlank() && local.normalizedFolderPath.isBlank() &&
                    (local.safeGitFileName.equals(fileName, ignoreCase = true) || local.title.equals(fileName.substringBeforeLast('.'), ignoreCase = true))
                }

                // 🌟 三方指纹比对与增量优化：
                val remoteItemSha = fileItem.sha
                val isLocalCleanAndSynced = existing != null &&
                    existing.gitSyncStatus == "SYNCED" &&
                    existing.content.isNotBlank() &&
                    !remoteItemSha.isNullOrBlank() &&
                    existing.baseSha == remoteItemSha

                val (remoteContent, htmlUrl, actualRemoteSha) = if (isLocalCleanAndSynced) {
                    Triple(existing!!.content, fileItem.htmlUrl ?: existing.gitHtmlUrl, remoteItemSha)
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
                    val fileSha = fileDetail?.sha ?: remoteItemSha ?: SnippetEntity.computeGitBlobSha(decoded)
                    Triple(decoded, fileDetail?.htmlUrl ?: fileItem.htmlUrl, fileSha)
                }

                // 🌟 精准决策：判断是安全拉取还是触发冲突保护
                val finalContent: String
                val finalSyncStatus: String
                val finalConflictContent: String?
                val finalBaseSha: String?

                if (existing == null) {
                    finalContent = remoteContent.ifBlank { "// Empty Repo file content" }
                    finalSyncStatus = "SYNCED"
                    finalConflictContent = null
                    finalBaseSha = actualRemoteSha
                } else {
                    val localSha = existing.currentLocalGitSha
                    val baseSha = existing.baseSha
                    val isBothModified = (existing.gitSyncStatus == "MODIFIED" || existing.gitSyncStatus == "LOCAL_ONLY" || existing.gitSyncStatus == "CONFLICT") &&
                        !baseSha.isNullOrBlank() &&
                        baseSha != actualRemoteSha &&
                        localSha != actualRemoteSha &&
                        localSha != baseSha

                    val isLocalModified = existing.gitSyncStatus == "MODIFIED" || existing.gitSyncStatus == "LOCAL_ONLY" || existing.gitSyncStatus == "CONFLICT"
                    val isConflict = isBothModified || (isLocalModified && localSha != actualRemoteSha)

                    if (localSha == actualRemoteSha) {
                        // 双方内容实质相同
                        finalContent = existing.content
                        finalSyncStatus = "SYNCED"
                        finalConflictContent = null
                        finalBaseSha = actualRemoteSha
                    } else if (isConflict) {
                        // 🌟 双方同时发生异动或本地新片段与远端同名冲突：拦截自动覆写，保留本地并暂存远端内容以备 Diff 对比与裁决
                        finalContent = existing.content
                        finalSyncStatus = "CONFLICT"
                        finalConflictContent = remoteContent
                        finalBaseSha = baseSha ?: actualRemoteSha
                    } else {
                        // 本地未修改，安全吸收远端更新
                        finalContent = remoteContent.ifBlank { "// Empty Repo file content" }
                        finalSyncStatus = "SYNCED"
                        finalConflictContent = null
                        finalBaseSha = actualRemoteSha
                    }
                }

                val snippet = SnippetEntity(
                    id = existing?.id ?: 0,
                    title = existing?.title ?: fileName.substringBeforeLast('.'),
                    category = detectedLang.displayName,
                    content = finalContent,
                    isStarred = existing?.isStarred ?: false,
                    tags = existing?.tags?.ifBlank { "Git,Repo,${detectedLang.displayName}" } ?: "Git,Repo,${detectedLang.displayName}",
                    gitSyncStatus = finalSyncStatus,
                    gitGistId = null,
                    gitFileName = relativePath, // 🌟 存储全相对子路径，保持三端路径映射完全一致
                    gitHtmlUrl = htmlUrl,
                    baseSha = finalBaseSha,
                    conflictContent = finalConflictContent,
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis(),
                    lastSyncedAt = System.currentTimeMillis(),
                    // 继承保留本地物理磁盘属性
                    storageSource = existing?.storageSource ?: "INTERNAL",
                    localFileUri = existing?.localFileUri,
                    localFileName = existing?.localFileName,
                    folderPath = if (folder.isNotBlank()) folder else (existing?.folderPath ?: "")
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
     * @param tombstoneKey 格式为 "gist:GIST_ID" 或 "repo:FILE_PATH"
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
                    val relPath = tombstoneKey.removePrefix("repo:")
                    val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
                    if (owner.isBlank()) return Result.success(false)

                    val filePath = if (relPath.startsWith("snippets/")) relPath else "snippets/$relPath"
                    val getResp = api.getRepoFile(authHeader, owner, config.repoName, filePath, config.branch)
                    val sha = getResp.body()?.sha
                    if (!sha.isNullOrBlank()) {
                        val deleteReq = DeleteRepoContentRequest(
                            message = "Delete snippet tombstone: $relPath (Snippet Studio)",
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

