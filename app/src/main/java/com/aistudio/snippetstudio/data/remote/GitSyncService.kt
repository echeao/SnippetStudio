package com.aistudio.snippetstudio.data.remote

import android.util.Base64
import com.aistudio.snippetstudio.BuildConfig
import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.data.model.GitConfig
import com.aistudio.snippetstudio.data.model.GitTargetType
import com.aistudio.snippetstudio.data.model.SnippetEntity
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
 * 元数据索引读取结果的三态表达。
 * 必须区分「文件不存在」与「读取/解析失败」，否则一次网络抖动或格式异常就会让后续写入清空其他端的元数据。
 */
sealed interface MetaIndexFetch {
    data class Found(val index: SnippetStudioMetaIndex, val sha: String) : MetaIndexFetch
    data object NotFound : MetaIndexFetch
    data class Failed(val cause: Exception) : MetaIndexFetch
}

/**
 * 仓库拉取的完整结果，携带元数据可用性与远端列表完整性，
 * 供上层决定是否执行删除对账与元数据回写。
 */
data class RepoPullOutcome(
    val snippets: List<SnippetEntity>,
    val metaIndex: SnippetStudioMetaIndex?,
    val metaAvailable: Boolean,
    val listedPaths: Set<String>,
    val listingComplete: Boolean
)

/**
 * GitHub 双向同步服务核心驱动类
 *
 * @param baseOkHttpClient 可选外部传入的共享 OkHttpClient（通过 `AppContainer` 复用连接池与线程池）
 * @param moshi 可选外部传入的共享 Moshi JSON 序列化引擎
 */
class GitSyncService(
    baseOkHttpClient: OkHttpClient? = null,
    private val moshi: Moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()
) {

    private val okHttpClient: OkHttpClient = baseOkHttpClient ?: OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .apply {
            // 仅在 Debug 调试构建挂载网络日志拦截器，并强制脱敏 Authorization 鉴权头
            if (BuildConfig.DEBUG) {
                addInterceptor(HttpLoggingInterceptor().apply {
                    redactHeader("Authorization")
                    level = HttpLoggingInterceptor.Level.BASIC
                })
            }
        }
        .build()

    private val api: GitHubApiService = Retrofit.Builder()
        .baseUrl("https://api.github.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(GitHubApiService::class.java)

    private val metaIndexAdapter = moshi.adapter(SnippetStudioMetaIndex::class.java)

    /**
     * 从 GitHub 仓库拉取 .snippet-studio.json 元数据索引
     * @return Pair(解析后的索引实体, 文件的当前 SHA 指纹)
     */
    suspend fun fetchMetaIndex(
        authHeader: String,
        owner: String,
        repo: String,
        branch: String
    ): MetaIndexFetch {
        return try {
            val resp = api.getRepoFile(authHeader, owner, repo, ".snippet-studio.json", branch)
            if (resp.code() == 404) {
                MetaIndexFetch.NotFound
            } else if (resp.isSuccessful && resp.body() != null) {
                val body = resp.body()!!
                val raw = body.content?.replace("\n", "")?.replace("\r", "") ?: ""
                if (raw.isBlank()) {
                    MetaIndexFetch.Failed(Exception("元数据索引正文为空"))
                } else {
                    val json = String(Base64.decode(raw, Base64.DEFAULT), Charsets.UTF_8)
                    val parsed = metaIndexAdapter.fromJson(json)
                    val sha = body.sha
                    if (parsed != null && sha != null) {
                        MetaIndexFetch.Found(parsed, sha)
                    } else {
                        MetaIndexFetch.Failed(Exception("元数据索引解析结果为空"))
                    }
                }
            } else {
                MetaIndexFetch.Failed(Exception("读取元数据索引失败: HTTP ${resp.code()}"))
            }
        } catch (e: Exception) {
            MetaIndexFetch.Failed(e)
        }
    }

    /**
     * 将 .snippet-studio.json 元数据索引推送到 GitHub 仓库
     */
    suspend fun saveMetaIndex(
        authHeader: String,
        owner: String,
        repo: String,
        branch: String,
        metaIndex: SnippetStudioMetaIndex,
        existingSha: String?
    ): Result<String> {
        return try {
            val json = metaIndexAdapter.toJson(metaIndex)
            val base64 = Base64.encodeToString(json.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            val req = RepoContentRequest(
                message = "Sync metadata index: .snippet-studio.json (Snippet Studio)",
                content = base64,
                branch = branch,
                sha = existingSha
            )
            val putResp = api.createOrUpdateRepoFile(authHeader, owner, repo, ".snippet-studio.json", req)
            if (putResp.isSuccessful && putResp.body() != null) {
                Result.success(putResp.body()?.content?.sha ?: "")
            } else {
                Result.failure(Exception("保存元数据索引失败: HTTP ${putResp.code()} ${putResp.message()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 原子 CAS (Compare-And-Swap) 增量更新 .snippet-studio.json 元数据索引
     * 内置 3 次乐观重试，彻底杜绝 Web 端与手机端并发推送时的覆盖死锁
     */
    suspend fun updateMetaIndexPatch(
        authHeader: String,
        owner: String,
        repo: String,
        branch: String,
        patchAction: (SnippetStudioMetaIndex) -> SnippetStudioMetaIndex
    ): Result<Boolean> {
        var lastError: Exception? = null
        for (attempt in 1..3) {
            when (val fetched = fetchMetaIndex(authHeader, owner, repo, branch)) {
                is MetaIndexFetch.Failed -> {
                    // 读取失败时直接中止：拿空索引覆盖远端会清空其他设备写入的条目。
                    return Result.failure(fetched.cause)
                }
                is MetaIndexFetch.NotFound -> {
                    val updated = patchAction(SnippetStudioMetaIndex())
                    val saveRes = saveMetaIndex(authHeader, owner, repo, branch, updated, null)
                    if (saveRes.isSuccess) return Result.success(true)
                    lastError = saveRes.exceptionOrNull() as? Exception
                        ?: Exception("保存元数据索引失败")
                }
                is MetaIndexFetch.Found -> {
                    val updated = patchAction(fetched.index)
                    // 补丁没有产生任何变化时不浪费一次写请求。
                    if (updated == fetched.index) return Result.success(true)
                    val saveRes = saveMetaIndex(authHeader, owner, repo, branch, updated, fetched.sha)
                    if (saveRes.isSuccess) return Result.success(true)
                    lastError = saveRes.exceptionOrNull() as? Exception
                        ?: Exception("保存元数据索引失败")
                }
            }
            kotlinx.coroutines.delay(120L * attempt)
        }
        return Result.failure(lastError ?: Exception("元数据索引写入失败"))
    }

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
            // 步骤 1：格式化授权标头，GitHub REST API 强制要求以 "Bearer <token>" 传输
            val authHeader = formatAuthHeader(config.token)
            // 步骤 2：安全清洗文件名，过滤跨平台非法字符并基于语言扩展名标准化
            val newFileName = snippet.safeGitFileName
            val existingGistId = snippet.gitGistId

            if (!existingGistId.isNullOrBlank()) {
                // 步骤 3A：分支走向 - 存量 Gist 原位更新或重命名
                val oldFileName = snippet.gitFileName
                // 🌟 Gist 官方重命名协议：
                // GitHub Gist API 规定，若要对 Gist 内部某个文件重命名，请求体的 key 必须为「旧文件名」，
                // 并在对应的 GistFileRequest 对象中将 filename 字段赋值为「新文件名」；
                // 若 key 直接使用新文件名，Gist 会视作新增一个文件，从而导致旧文件残留形成僵尸文件。
                val fileMap = if (!oldFileName.isNullOrBlank() && oldFileName != newFileName) {
                    mapOf(oldFileName to GistFileRequest(
                        content = snippet.content.ifEmpty { "// Empty snippet" },
                        filename = newFileName
                    ))
                } else {
                    mapOf(newFileName to GistFileRequest(content = snippet.content.ifEmpty { "// Empty snippet" }))
                }

                // 步骤 4：装配更新 Gist 的 JSON Payload 请求载荷
                val request = GistRequest(
                    description = "[Snippet Studio] ${snippet.title}",
                    public = !config.isPrivateGist,
                    files = fileMap
                )
                val response = api.updateGist(authHeader, existingGistId, request)
                if (response.isSuccessful && response.body() != null) {
                    // 步骤 5：网络请求成功，提取 GitHub 回传的最全实体元数据并构建最新同步状态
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
                    // 步骤 6：容灾降级机制 - 若返回 404 等失败（通常是因为远端 Gist 在网页端被用户删除），
                    // 触发自愈链路：自动降级为创建全新的 Gist 并重新绑定 ID
                    createGistInternal(snippet, config, authHeader, newFileName)
                }
            } else {
                // 步骤 3B：分支走向 - 该片段此前未关联过 Gist，直接走首次创建流程
                createGistInternal(snippet, config, authHeader, newFileName)
            }
        } catch (e: Exception) {
            // 步骤 7：网络层（如无网络、DNS解析失败、超时）或解析层异常捕获并封装为 Result.failure
            Result.failure(e)
        }
    }

    private suspend fun createGistInternal(
        snippet: SnippetEntity,
        config: GitConfig,
        authHeader: String,
        fileName: String
    ): Result<SnippetEntity> {
        // 步骤 1：构造新建 Gist 单文件映射字典
        val fileMap = mapOf(fileName to GistFileRequest(content = snippet.content.ifEmpty { "// Empty snippet" }))
        // 步骤 2：装配新建 Gist 请求体，遵循用户的私密性（Public/Secret）设置
        val request = GistRequest(
            description = "[Snippet Studio] ${snippet.title}",
            public = !config.isPrivateGist,
            files = fileMap
        )
        // 步骤 3：调用 GitHub POST /gists 端点发起网络创建
        val response = api.createGist(authHeader, request)
        return if (response.isSuccessful && response.body() != null) {
            // 步骤 4：创建成功，绑定全新的 Gist ID 与 Web 访问 URL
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
            // 步骤 5：创建失败，提取 HTTP 响应码与错误摘要回抛
            Result.failure(Exception("创建 Gist 失败: HTTP ${response.code()} ${response.message()}"))
        }
    }

    suspend fun pushSnippetToRepo(
        snippet: SnippetEntity,
        config: GitConfig,
        syncMetaIndex: Boolean = true,
        forceOverwrite: Boolean = false
    ): Result<SnippetEntity> {
        // 步骤 1：入参前置校验（Token 与 Owner 必填性）
        if (config.token.isBlank()) {
            return Result.failure(Exception("请先在设置中配置 GitHub Token"))
        }
        val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
        if (owner.isBlank()) {
            return Result.failure(Exception("请配置仓库所有者 (Owner)"))
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            val newFilePath = SyncTagPolicy.resolvePushFilePath(snippet)
            val newRelativePath = newFilePath.removePrefix("snippets/")
            val newFileName = newRelativePath.substringAfterLast('/')
            val oldGitRecorded = snippet.gitFileName

            // 步骤 3：计算旧文件的远端绝对映射路径（用于后续判定是否发生了重命名或跨目录移动）
            val oldFilePath = if (!oldGitRecorded.isNullOrBlank()) {
                if (oldGitRecorded.startsWith("snippets/")) oldGitRecorded else "snippets/$oldGitRecorded"
            } else null
            val isPathChanged = oldFilePath != null && oldFilePath != newFilePath

            // 步骤 4：三方指纹乐观并发控制 (OCC) - 先向 GitHub 查询目标路径上现存文件的最新 Blob SHA
            var newFileSha: String? = null
            val getFileResp = api.getRepoFile(authHeader, owner, config.repoName, newFilePath, config.branch)
            if (getFileResp.isSuccessful && getFileResp.body() != null) {
                val remoteBody = getFileResp.body()!!
                val remoteSha = remoteBody.sha
                // 解码远端 Base64 正文（GitHub API 返回的文件正文带有换行符，需先清洗）
                val remoteContentDecoded = try {
                    val raw = remoteBody.content?.replace("\n", "")?.replace("\r", "") ?: ""
                    String(Base64.decode(raw, Base64.DEFAULT), Charsets.UTF_8)
                } catch (e: Exception) { "" }

                val localSha = snippet.currentLocalGitSha
                val baseSha = snippet.baseSha

                // 🌟 三方指纹防覆盖拦截网 (OCC 核心状态机)：
                // 判定标准见 PushConflictPolicy：本地基准与远端已分叉且本地另有改动时判冲突；
                // 用户显式裁决「保留本地」时携带 forceOverwrite，代表覆盖已获授权，不再拦截。
                val isConflict = PushConflictPolicy.isConflict(
                    remoteSha = remoteSha,
                    baseSha = baseSha,
                    localSha = localSha,
                    localStatus = snippet.gitSyncStatus,
                    remoteContentBlank = remoteContentDecoded.isBlank(),
                    forceOverwrite = forceOverwrite
                )

                if (isConflict) {
                    // 拦截自动推送覆盖，构建携带远端最新代码暂存的冲突实体并抛出异常
                    val conflictSnippet = snippet.copy(
                        gitSyncStatus = "CONFLICT",
                        conflictContent = remoteContentDecoded,
                        updatedAt = System.currentTimeMillis()
                    )
                    return Result.failure(GitConflictException("远端代码已被修改，已安全拦截自动覆盖", conflictSnippet))
                }
                newFileSha = remoteSha
            }

            // 步骤 5：正文 Base64 编码（强制指定 NO_WRAP 避免产生 \n 破坏 JSON 格式）
            val base64Content = Base64.encodeToString(
                snippet.content.toByteArray(Charsets.UTF_8),
                Base64.NO_WRAP
            )
            // 步骤 6：组装 GitHub REST API PUT /repos/{owner}/{repo}/contents/{path} 的 Commit 报文
            val commitReq = RepoContentRequest(
                message = if (isPathChanged) {
                    "Move/Rename snippet: $oldFilePath -> $newFilePath (Snippet Studio)"
                } else {
                    "Update snippet: ${snippet.title} (Snippet Studio)"
                },
                content = base64Content,
                branch = config.branch,
                sha = newFileSha // 若文件已存在必须带上原 SHA，否则 GitHub 会拒绝更新
            )

            // 步骤 7：两阶段提交阶段 1 - 先安全写入/更新新路径下的文件
            val putResp = api.createOrUpdateRepoFile(authHeader, owner, config.repoName, newFilePath, commitReq)
            if (!putResp.isSuccessful) {
                return Result.failure(Exception("同步至仓库失败: HTTP ${putResp.code()} ${putResp.message()}"))
            }

            // 步骤 8：两阶段提交阶段 2 - 原子化迁移清理：新文件写入成功后，若发生了跨子目录移动或更名，
            // 立即查询旧路径的 SHA 并调用 DELETE 彻底抹除旧文件，防止仓库出现孤儿残留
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
                    // 旧文件清理异常不阻断主流程（新文件已经落盘）
                    e.printStackTrace()
                }
            }

            // 步骤 9：更新本地实体的最新状态机字段（更新基准 SHA 与全相对路径）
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

            // 步骤 10：协同增量写回 .snippet-studio.json 元数据索引（支持单条同步时跨端星标与标签同频）
            // 全量同步场景由批次末尾统一提交，避免逐条 GET/PUT 触发 GitHub 限流。
            if (syncMetaIndex) try {
                updateMetaIndexPatch(authHeader, owner, config.repoName, config.branch) { current ->
                    val map = current.snippets.toMutableMap()
                    if (isPathChanged && !oldFilePath.isNullOrBlank()) {
                        map.remove(oldFilePath)
                        map.remove(oldFilePath.removePrefix("snippets/"))
                    }
                    map[newFilePath] = SnippetStudioMetaItem(
                        starred = updated.isStarred,
                        tags = SyncTagPolicy.sanitizeTags(updated.tags, updated.category),
                        createdAt = updated.createdAt,
                        updatedAt = updated.updatedAt
                    )
                    current.copy(snippets = map)
                }
            } catch (e: Exception) {
                // 元数据索引写入异常不阻断正文落盘成功
                e.printStackTrace()
            }

            Result.success(updated)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun pullRemoteGists(
        config: GitConfig,
        existingSnippets: List<SnippetEntity>
    ): Result<List<SnippetEntity>> {
        // 步骤 1：前置认证校验
        if (config.token.isBlank()) {
            return Result.failure(Exception("请先在设置中配置 GitHub Token"))
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            val remoteGists = mutableListOf<GistResponse>()
            var currentPage = 1
            val perPage = 50

            // 步骤 2：全量分页循环拉取 (Pagination Loop)
            // 🌟 彻底解决分页截断陷阱：GitHub Gist 默认分页大小为 30，最大为 100。
            // 若只拉第 1 页，第 51 条之后的 Gist 将在本地对比时被误判为「远端已删除」，从而导致致命的误删！
            // 此处采用自增游标循环拉取，直到返回空页或不满一整页为止。
            while (true) {
                val response = api.getGists(authHeader, page = currentPage, perPage = perPage)
                if (!response.isSuccessful || response.body() == null) {
                    // 任意一页失败都不能当作「剩余 Gist 已被删除」，否则会触发本地误删。
                    return Result.failure(Exception("获取远程 Gist 失败: HTTP ${response.code()}"))
                }
                val pageList = response.body()!!
                if (pageList.isEmpty()) break
                remoteGists.addAll(pageList)
                if (pageList.size < perPage) break
                currentPage++
                if (currentPage > 20) {
                    return Result.failure(Exception("Gist 数量超过安全上限，已中止同步以保护本地数据"))
                }
            }

            val pulledSnippets = mutableListOf<SnippetEntity>()

            // 步骤 3：遍历多文件 Gist 集合进行本地实体映射
            for (gist in remoteGists) {
                for ((fileName, fileData) in gist.files) {
                    // 步骤 3.1：内容按需提取 - 若列表接口中 content 为空（针对大文件 GitHub 会截断），
                    // 则利用 rawUrl 或单独发起 getGist 详情请求补偿加载
                    val rawUrl = fileData.rawUrl
                    val content = fileData.content ?: (if (!rawUrl.isNullOrBlank()) {
                        try {
                            val detailResp = api.getGist(authHeader, gist.id)
                            detailResp.body()?.files?.get(fileName)?.content ?: ""
                        } catch (e: Exception) { "" }
                    } else "")

                    val detectedLang = CodeLanguage.fromDisplayName(fileData.language ?: "Markdown")
                    // 步骤 3.2：联合主键匹配模型 - 结合 gitGistId 与物理文件名双向查重，防止同 Gist 多文件主键碰撞覆盖
                    val existing = existingSnippets.firstOrNull { 
                        it.gitGistId == gist.id && (it.gitFileName == fileName || it.safeGitFileName == fileName)
                    } ?: existingSnippets.firstOrNull { it.gitGistId == gist.id }

                    // 步骤 3.3：组装最新 Room 实体，若本地已存在则保留本地的主键 ID 与物理磁盘 SAF 挂载属性
                    val snippet = SnippetEntity(
                        id = existing?.id ?: 0,
                        title = gist.description?.removePrefix("[Snippet Studio] ")?.takeIf { it.isNotBlank() }
                            ?: fileName.substringBeforeLast('.'),
                        category = detectedLang.displayName,
                        content = content.ifBlank { "// Empty Gist content" },
                        isStarred = existing?.isStarred ?: false,
                        tags = existing?.tags ?: "",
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
    private data class RepoListing(
        val files: List<Pair<RepoContentResponse, String>>,
        val complete: Boolean
    )

    /**
     * 递归遍历获取 GitHub 仓库指定路径下的所有代码文件及相对文件夹归属。
     * 返回完整性标记：任何一层目录读取异常或触及 API 上限都不能被当作「远端文件已全部删除」。
     */
    private suspend fun fetchRepoFilesRecursive(
        authHeader: String,
        owner: String,
        repo: String,
        path: String,
        branch: String,
        currentDepth: Int = 0,
        maxDepth: Int = 4
    ): RepoListing {
        if (currentDepth > maxDepth) {
            return RepoListing(emptyList(), complete = false)
        }
        val response = api.getRepoDirectoryContents(authHeader, owner, repo, path, branch)
        if (response.code() == 404) {
            // 根目录不存在代表仓库尚未初始化 snippets/，属于合法的空状态；
            // 子目录在遍历途中消失则视为不完整，禁止据此执行删除对账。
            return RepoListing(emptyList(), complete = currentDepth == 0)
        }
        if (!response.isSuccessful || response.body() == null) {
            throw Exception("读取远端目录失败: HTTP ${response.code()} ${response.message()}")
        }

        val items = response.body()!!
        // GitHub Contents API 单目录最多返回 1000 条，达到上限意味着列表可能被截断。
        var complete = items.size < 1000
        val filePairs = mutableListOf<Pair<RepoContentResponse, String>>()

        for (item in items) {
            val itemName = item.name ?: continue
            val itemPath = item.path ?: "$path/$itemName"
            if (item.type == "dir") {
                val subListing = fetchRepoFilesRecursive(
                    authHeader, owner, repo, itemPath, branch, currentDepth + 1, maxDepth
                )
                if (!subListing.complete) complete = false
                filePairs.addAll(subListing.files)
            } else {
                val cleanPath = itemPath.removePrefix("snippets/").removePrefix("snippets")
                val folder = if (cleanPath.contains('/')) {
                    cleanPath.substringBeforeLast('/').trim('/')
                } else {
                    ""
                }
                filePairs.add(Pair(item, folder))
            }
        }
        return RepoListing(filePairs, complete)
    }

    /**
     * 从 GitHub 远程仓库的 snippets/ 目录及各级子目录下递归拉取所有代码文件（打通 GitHub 文件夹双向全双工闭环）
     */
    suspend fun pullRemoteRepoSnippets(
        config: GitConfig,
        existingSnippets: List<SnippetEntity>
    ): Result<RepoPullOutcome> {
        if (config.token.isBlank()) {
            return Result.failure(Exception("请先在设置中配置 GitHub Token"))
        }
        val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
        if (owner.isBlank()) {
            return Result.failure(Exception("请配置仓库所有者 (Owner)"))
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            // 步骤 0：先尝试拉取仓库根目录的 .snippet-studio.json 元数据索引，打通跨端星标与标签
            val metaFetch = fetchMetaIndex(authHeader, owner, config.repoName, config.branch)
            val remoteMeta = (metaFetch as? MetaIndexFetch.Found)?.index
            val metaAvailable = metaFetch !is MetaIndexFetch.Failed

            // 步骤 1：递归扫描 GitHub 仓库 snippets/ 及其各级子目录，返回全量文件元数据与相对路径对
            val listing = fetchRepoFilesRecursive(authHeader, owner, config.repoName, "snippets", config.branch)
            val filePairs = listing.files
            val pulledSnippets = mutableListOf<SnippetEntity>()

            // 建立远端物理路径索引集合（用于反向比对本地实体的原路径是否在远端已消失）
            val remotePathSet = filePairs.mapNotNull { pair ->
                val fName = pair.first.name ?: return@mapNotNull null
                if (fName.startsWith(".") || fName.equals("Thumbs.db", ignoreCase = true)) return@mapNotNull null
                pair.first.path ?: if (pair.second.isBlank()) "snippets/$fName" else "snippets/${pair.second}/$fName"
            }.toSet()

            // 追踪已成功匹配绑定的本地实体 ID，确保单向 1-to-1 精确映射，杜绝多重误绑
            val matchedLocalIds = mutableSetOf<Long>()

            // 步骤 2：逐项遍历远程文件进行本地比对与合并
            for ((fileItem, folder) in filePairs) {
                val fileName = fileItem.name ?: continue
                // 忽略以点号开头的隐藏/占位文件（如 .gitkeep, .DS_Store, .snippet-studio.json）或系统临时文件
                if (fileName.startsWith(".") || fileName.equals("Thumbs.db", ignoreCase = true)) {
                    continue
                }
                val fullPath = fileItem.path ?: if (folder.isBlank()) "snippets/$fileName" else "snippets/$folder/$fileName"

                val ext = fileName.substringAfterLast('.', "")
                val detectedLang = CodeLanguage.fromExtension(ext) ?: CodeLanguage.MARKDOWN
                val relativePath = if (folder.isBlank()) fileName else "$folder/$fileName"
                val remoteItemSha = fileItem.sha

                // 🌟 步骤 2.1：工业级 3 级渐进式级联匹配模型 (Cascade Match Model)
                // 级别 1（精确路径匹配）：归属文件夹相同且文件名相同，或者 recorded gitFileName 完全相同
                var existing = existingSnippets.firstOrNull { local ->
                    if (matchedLocalIds.contains(local.id)) return@firstOrNull false
                    val matchesFolder = local.normalizedFolderPath.equals(folder, ignoreCase = true)
                    val matchesFileName = local.safeGitFileName.equals(fileName, ignoreCase = true) ||
                                          local.gitFileName?.substringAfterLast('/')?.equals(fileName, ignoreCase = true) == true ||
                                          local.gitFileName?.equals(relativePath, ignoreCase = true) == true
                    matchesFolder && matchesFileName
                }

                // 级别 2（跨子目录位移匹配）：文件名相同，且该本地实体的旧远端完整路径在远端文件树中已被移除
                // 说明用户在 Web 端或另一台设备上将该文件移入了新文件夹（或从文件夹移回根目录）！
                if (existing == null) {
                    existing = existingSnippets.firstOrNull { local ->
                        if (matchedLocalIds.contains(local.id)) return@firstOrNull false
                        val oldRemotePath = SyncTagPolicy.metaKey(local) ?: local.safeGitFilePath
                        val isOldPathGone = !remotePathSet.contains(oldRemotePath)
                        val isSameFileName = local.safeGitFileName.equals(fileName, ignoreCase = true) ||
                                              local.gitFileName?.substringAfterLast('/')?.equals(fileName, ignoreCase = true) == true
                        isOldPathGone && isSameFileName
                    }
                }

                // 级别 3（Git Blob SHA 内容指纹唯一匹配）：文件名与路径均发生改变（改名+移动）
                // 严格安全约束：只在语言一致、状态为 SYNCED、旧路径已消失、且候选者【有且仅有 1 个】时才判定，严防空文件碰撞！
                if (existing == null && !remoteItemSha.isNullOrBlank()) {
                    val candidatePool = existingSnippets.filter { local ->
                        if (matchedLocalIds.contains(local.id)) return@filter false
                        val oldRemotePath = SyncTagPolicy.metaKey(local) ?: local.safeGitFilePath
                        val isOldPathGone = !remotePathSet.contains(oldRemotePath)
                        val isSameLang = CodeLanguage.fromDisplayName(local.category) == detectedLang
                        val isSynced = local.gitSyncStatus == "SYNCED"
                        val isShaMatched = local.baseSha == remoteItemSha || local.currentLocalGitSha == remoteItemSha
                        isOldPathGone && isSameLang && isSynced && isShaMatched
                    }
                    if (candidatePool.size == 1) {
                        existing = candidatePool.first()
                    }
                }

                // 锁定已匹配的本地实体 ID
                if (existing != null && existing.id > 0) {
                    matchedLocalIds.add(existing.id)
                }

                // 步骤 2.2：三方指纹增量优化 (OCC Fingerprint Optimization)
                // 若本地实体为干净已同步状态 (SYNCED)，且远程文件 SHA 与本地基准 SHA (baseSha) 完全一致，
                // 说明云端代码正文未发生任何变更，无需浪费带宽下载大文件正文，直接复用本地内存正文！
                val isLocalCleanAndSynced = existing != null &&
                    existing.gitSyncStatus == "SYNCED" &&
                    existing.content.isNotBlank() &&
                    !remoteItemSha.isNullOrBlank() &&
                    existing.baseSha == remoteItemSha

                val (remoteContent, htmlUrl, actualRemoteSha) = if (isLocalCleanAndSynced) {
                    Triple(existing!!.content, fileItem.htmlUrl ?: existing.gitHtmlUrl, remoteItemSha)
                } else {
                    // 步骤 2.3：若发生了变更或初次拉取，调用 getRepoFile 获取 Base64 编码并完成 UTF-8 解码
                    val fileDetailResp = api.getRepoFile(authHeader, owner, config.repoName, fullPath, config.branch)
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

                // 步骤 2.4：状态机核心分支裁决 (Decision Machine)
                val finalContent: String
                val finalSyncStatus: String
                val finalConflictContent: String?
                val finalBaseSha: String?

                if (existing == null) {
                    // 分支 A：本地无此条目 -> 纯新增拉取，直接吸收远端内容并置为 SYNCED
                    finalContent = remoteContent
                    finalSyncStatus = "SYNCED"
                    finalConflictContent = null
                    finalBaseSha = actualRemoteSha
                } else {
                    // 分支 B：本地已存在 -> 触发三方指纹冲突裁决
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
                        // 分支 B1：虽然两端都跑过流程，但实质代码字符内容完全相同 -> 视为已同频
                        finalContent = existing.content
                        finalSyncStatus = "SYNCED"
                        finalConflictContent = null
                        finalBaseSha = actualRemoteSha
                    } else if (isConflict) {
                        // 🌟 分支 B2：双端各自并发修改，发生真冲突 (True Conflict)！
                        finalContent = existing.content
                        finalSyncStatus = "CONFLICT"
                        finalConflictContent = remoteContent
                        finalBaseSha = baseSha ?: actualRemoteSha
                    } else {
                        // 分支 B3：本地未修改 (未产生脏数据) -> 安全吸收远端更新
                        finalContent = remoteContent
                        finalSyncStatus = "SYNCED"
                        finalConflictContent = null
                        finalBaseSha = actualRemoteSha
                    }
                }

                // 步骤 2.5：融合 .snippet-studio.json 中的元数据（星标与标签互通）
                val metaLookupKeys = listOfNotNull(
                    fullPath,
                    fullPath.removePrefix("snippets/"),
                    existing?.let { SyncTagPolicy.metaKey(it) }
                ).distinct()
                val metaItem = if (metaAvailable) {
                    metaLookupKeys.firstNotNullOfOrNull { remoteMeta?.snippets?.get(it) }
                } else null
                val isStarred = if (metaAvailable && metaItem != null) {
                    metaItem.starred
                } else {
                    existing?.isStarred ?: false
                }
                val tags = SyncTagPolicy.resolveTags(metaItem, existing?.tags, detectedLang.displayName)
                val createdAt = existing?.createdAt
                    ?: metaItem?.createdAt?.takeIf { it > 0 }
                    ?: System.currentTimeMillis()
                val updatedAt = maxOf(
                    existing?.updatedAt ?: 0L,
                    metaItem?.updatedAt?.takeIf { it > 0 } ?: 0L
                ).takeIf { it > 0 } ?: System.currentTimeMillis()

                // 步骤 2.6：组装融合实体，继承本地物理磁盘 SAF 属性，并强制刷新目标文件夹归属
                val snippet = SnippetEntity(
                    id = existing?.id ?: 0,
                    title = if (existing != null && existing.safeGitFileName.equals(fileName, ignoreCase = true)) {
                        existing.title
                    } else {
                        fileName.substringBeforeLast('.')
                    },
                    category = detectedLang.displayName,
                    content = finalContent,
                    isStarred = isStarred,
                    tags = tags,
                    gitSyncStatus = finalSyncStatus,
                    gitGistId = null,
                    gitFileName = relativePath, // 🌟 存储全相对子路径，保持双端路径映射完全一致
                    gitHtmlUrl = htmlUrl,
                    baseSha = finalBaseSha,
                    conflictContent = finalConflictContent,
                    createdAt = createdAt,
                    updatedAt = updatedAt,
                    lastSyncedAt = System.currentTimeMillis(),
                    // 继承保留本地物理磁盘属性
                    storageSource = existing?.storageSource ?: "INTERNAL",
                    localFileUri = existing?.localFileUri,
                    localFileName = existing?.localFileName,
                    folderPath = folder // 🌟 核心：强制同步远端最新文件夹（若在根目录则为 ""）
                )
                pulledSnippets.add(snippet)
            }
            Result.success(
                RepoPullOutcome(
                    snippets = pulledSnippets,
                    metaIndex = remoteMeta,
                    metaAvailable = metaAvailable,
                    listedPaths = remotePathSet,
                    listingComplete = listing.complete
                )
            )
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
                // 步骤 1：处理 Gist 类型的墓碑清理
                tombstoneKey.startsWith("gist:") -> {
                    val gistId = tombstoneKey.removePrefix("gist:")
                    val resp = api.deleteGist(authHeader, gistId)
                    // 若 204 No Content 或 404 Not Found（已被删）均视作成功
                    if (resp.isSuccessful || resp.code() == 404) {
                        Result.success(true)
                    } else {
                        Result.failure(Exception("清剿 Gist 墓碑失败: HTTP ${resp.code()}"))
                    }
                }
                // 步骤 2：处理 Repository 仓库文件类型的墓碑清理
                tombstoneKey.startsWith("repo:") -> {
                    val relPath = tombstoneKey.removePrefix("repo:")
                    val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
                    if (owner.isBlank()) return Result.success(false)

                    val filePath = if (relPath.startsWith("snippets/")) relPath else "snippets/$relPath"
                    // 步骤 2.1：Git REST 规范强制要求，删除文件必须携带该文件当前的 SHA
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
                            // 协同清理 .snippet-studio.json 中的对应条目
                            try {
                                updateMetaIndexPatch(authHeader, owner, config.repoName, config.branch) { current ->
                                    val map = current.snippets.toMutableMap()
                                    map.remove(filePath)
                                    map.remove(relPath)
                                    map.remove("snippets/$relPath")
                                    current.copy(snippets = map)
                                }
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                            Result.success(true)
                        } else {
                            Result.failure(Exception("清剿仓库墓碑失败: HTTP ${delResp.code()}"))
                        }
                    } else {
                        Result.success(true) // 远端已不存在该文件，视作已完成清剿
                    }
                }
                else -> Result.success(false)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 批量更新 .snippet-studio.json 元数据索引
     * 专供 SnippetRepository 在 syncAllSnippets 完成后进行单次批量事务提交，防范 GitHub 403 限流
     */
    suspend fun batchUpdateMetaIndex(
        config: GitConfig,
        changedSnippets: List<SnippetEntity>,
        deletedPaths: Set<String> = emptySet(),
        livePaths: Set<String>? = null
    ): Result<Boolean> {
        if (config.token.isBlank() || config.targetType == GitTargetType.GITHUB_GIST) {
            return Result.success(false)
        }
        if (changedSnippets.isEmpty() && deletedPaths.isEmpty() && livePaths == null) {
            return Result.success(true)
        }
        val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
        if (owner.isBlank()) return Result.success(false)
        val authHeader = formatAuthHeader(config.token)

        return updateMetaIndexPatch(authHeader, owner, config.repoName, config.branch) { current ->
            MetaIndexPatch.apply(
                base = current,
                changedSnippets = changedSnippets,
                deletedPaths = deletedPaths,
                livePaths = livePaths
            )
        }
    }

    /**
     * 删除远端 Git 对应的代码片段（Gist 或 Repo 仓库文件），彻底根除僵尸复活
     */
    suspend fun deleteRemoteSnippet(
        snippet: SnippetEntity,
        config: GitConfig
    ): Result<Boolean> {
        // 步骤 1：若用户未配置 Token 或认证未通过，静默返回 false，不发起无效网络调用
        if (config.token.isBlank() || !config.isAuthenticated) {
            return Result.success(false)
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            if (config.targetType == GitTargetType.GITHUB_GIST) {
                // 步骤 2A：Gist 模式删除 - 调用 DELETE /gists/{gist_id}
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
                // 步骤 2B：Repo 模式删除 - 必须先查取远端文件当前的 Blob SHA，再携带 SHA 调用 DELETE 端点
                val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
                if (owner.isBlank()) return Result.success(false)

                val filePath = SyncTagPolicy.metaKey(snippet)
                    ?: "snippets/${snippet.safeGitFileName}"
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
        // 步骤 1：输入数据前置清洗与非空校验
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
            // 步骤 2：调用 GitHub GET /repos/{owner}/{repo} 进行仓库探针检查
            val response = api.getRepository(authHeader, owner, repoName.trim())
            if (response.isSuccessful && response.body() != null) {
                // 步骤 2.1：仓库存在且具备读写访问权
                Result.success(response.body()!!)
            } else if (response.code() == 404) {
                // 步骤 2.2：目标仓库不存在
                Result.failure(NoSuchElementException("仓库 $owner/${repoName.trim()} 在 GitHub 上不存在"))
            } else if (response.code() == 401 || response.code() == 403) {
                // 步骤 2.3：认证失效或缺少 OAuth 范围权限 (需 repo 权限)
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
        // 步骤 1：Token 校验与授权标头格式化
        val token = config.token.trim()
        if (token.isBlank()) {
            return Result.failure(Exception("请先输入有效的 GitHub Token"))
        }
        val authHeader = formatAuthHeader(token)

        return try {
            // 步骤 2：装配新建仓库请求体（开启 autoInit 自动创建 README 与默认 main 分支，保障后续能直接提交 commit）
            val request = CreateRepoRequest(
                name = repoName.trim(),
                description = "Code snippets synchronized with Snippet Studio Pro",
                private = isPrivate,
                autoInit = true
            )
            // 步骤 3：调用 POST /user/repos 接口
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

    /**
     * 轻量级感知远端最新提交 (Fetch 探针)
     *
     * 【核心特性与防御机制】：
     * 1. 结合 If-None-Match 请求头：若远端无任何新提交，GitHub 直接返回 HTTP 304，
     *    完全不消耗任何 API 配额 (0 Rate Limit Cost)，网络下行仅数十字节；
     * 2. 拦截 HTTP 409 (Git Repository is empty) 与 404，平滑判定为 EmptyRepo 状态，绝不崩溃报红；
     * 3. 仅返回远端最新 1 次提交的摘要信息 (SHA-1、提交说明、作者、相对时间)，为 UI 提供清晰反馈。
     *
     * @param config Git 仓库配置
     * @param cachedSha 本地先前保存的最新 Commit SHA
     * @param cachedEtag 本地先前缓存的 HTTP ETag
     * @return [RemoteCommitCheckResult] 状态密封类
     */
    suspend fun checkRemoteHeadCommit(
        config: GitConfig,
        cachedSha: String?,
        cachedEtag: String?
    ): Result<RemoteCommitCheckResult> {
        if (config.token.isBlank()) {
            return Result.failure(Exception("请先在设置中配置 GitHub Token"))
        }
        val owner = if (config.repoOwner.isNotBlank()) config.repoOwner else config.username
        if (owner.isBlank()) {
            return Result.failure(Exception("请配置仓库拥有者 (Owner)"))
        }
        if (config.repoName.isBlank()) {
            return Result.failure(Exception("请配置仓库名称 (Repo)"))
        }

        return try {
            val authHeader = formatAuthHeader(config.token)
            val resp = api.getLatestCommit(
                authHeader = authHeader,
                ifNoneMatch = cachedEtag,
                owner = owner,
                repo = config.repoName,
                branch = config.branch
            )

            val code = resp.code()
            val newEtag = resp.headers()["ETag"]

            when {
                // 场景 1：命中 ETag 304 Not Modified
                code == 304 -> {
                    Result.success(RemoteCommitCheckResult.UpToDate)
                }
                // 场景 2：空仓库或分支不存在 (409 或 404)
                code == 409 || code == 404 -> {
                    Result.success(RemoteCommitCheckResult.EmptyRepo)
                }
                // 场景 3：获取到最新提交详情 (200 OK)
                resp.isSuccessful && resp.body() != null -> {
                    val body = resp.body()!!
                    val remoteSha = body.sha
                    val commitInfo = body.commit
                    val authorInfo = body.author ?: GitHubUserSimple(login = commitInfo.author?.name ?: "Git User")

                    // 比对 SHA 是否与本地已记录一致
                    if (!cachedSha.isNullOrBlank() && cachedSha.equals(remoteSha, ignoreCase = true)) {
                        Result.success(RemoteCommitCheckResult.UpToDate)
                    } else {
                        val messageTitle = commitInfo.message.lines().firstOrNull()?.trim() ?: "远端更新"
                        val authorName = authorInfo.login ?: commitInfo.author?.name ?: "Git User"
                        val commitDateRaw = commitInfo.author?.date ?: commitInfo.committer?.date ?: ""
                        val relativeTime = formatRelativeTimeFromIso(commitDateRaw)

                        val summary = RemoteCommitSummary(
                            shaShort = remoteSha.take(7),
                            fullSha = remoteSha,
                            message = messageTitle,
                            authorName = authorName,
                            avatarUrl = authorInfo.avatarUrl,
                            dateRaw = commitDateRaw,
                            relativeTime = relativeTime
                        )
                        Result.success(RemoteCommitCheckResult.HasUpdate(summary, newEtag))
                    }
                }
                code == 401 || code == 403 -> {
                    Result.failure(IllegalAccessException("Token 鉴权失败或权限不足 (HTTP $code)"))
                }
                else -> {
                    Result.failure(Exception("检查远端更新失败: HTTP $code ${resp.message()}"))
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * 将 ISO 8601 UTC 字符串转换为对用户友好的相对时间文本
     */
    private fun formatRelativeTimeFromIso(isoString: String): String {
        if (isoString.isBlank()) return "刚刚"
        return try {
            val clean = isoString.replace("Z", "+0000").replace(Regex("([+-]\\d{2}):(\\d{2})$"), "$1$2")
            val format = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssZ", java.util.Locale.US)
            val date = format.parse(clean) ?: return "刚刚"
            val diffMs = kotlin.math.max(0L, System.currentTimeMillis() - date.time)
            val diffSec = diffMs / 1000
            val diffMin = diffSec / 60
            val diffHour = diffMin / 60
            val diffDay = diffHour / 24

            when {
                diffSec < 60 -> "刚刚"
                diffMin < 60 -> "${diffMin} 分钟前"
                diffHour < 24 -> "${diffHour} 小时前"
                diffDay < 30 -> "${diffDay} 天前"
                else -> "${diffDay / 30} 个月前"
            }
        } catch (e: Exception) {
            "刚刚"
        }
    }
}


