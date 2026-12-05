package com.aistudio.snippetstudio.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * =========================================================================================
 * 架构分层：远程网络数据源层 (Remote Data Layer)
 * 模块定位：GitHub 官方 REST API 声明式 Retrofit 接口
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 声明式 HTTP 客户端 (Retrofit 2)：
 *    - Retrofit 将 RESTful HTTP API 转化为强类型的 Java/Kotlin 接口方法；
 *    - 配合 Kotlin Coroutines，将方法声明为 `suspend`，底层自动进行异步网络分发，
 *      返回 `Response<T>` 包装对象，可同时访问 HTTP 状态码（code）、响应头（headers）与解析后的实体（body）。
 * 2. 踩坑与高级注解用法：
 *    - 路径多级斜杠编码（`@Path(value = "path", encoded = true)`）：
 *      GitHub Contents API 的路径形如 `repos/{owner}/{repo}/contents/snippets/algorithms/quick.py`，
 *      若不指定 `encoded = true`，Retrofit 会默认对路径中的斜杠 `/` 进行 URL 编码转义为 `%2F`，
 *      导致 GitHub 路由识别失败抛出 404；
 *    - DELETE 请求携带请求体（`@retrofit2.http.HTTP(method = "DELETE", ..., hasBody = true)`）：
 *      标准 HTTP 协议通常不推荐 DELETE 携带 Request Body，Retrofit 原生 `@DELETE` 会直接禁止携带 `@Body`。
 *      但 GitHub API 删除文件规范强制要求传入包含 `sha` 与 `message` 的 JSON 载荷；
 *      因此必须采用底层 `@HTTP` 注解并显式声明 `hasBody = true`。
 * =========================================================================================
 */
interface GitHubApiService {

    /**
     * 获取当前已认证用户的基本资料与权限探针
     *
     * @param authHeader Bearer 认证头（"Bearer ghp_xxxx"）
     * @return 包含用户名、头像及仓库计数的用户资料实体响应
     */
    @GET("user")
    suspend fun getCurrentUser(
        @Header("Authorization") authHeader: String
    ): Response<GitHubUserResponse>

    // =========================================================================
    // 1. GitHub Gist 独立代码片段 API
    // =========================================================================

    /**
     * 分页查询当前用户的所有 Gist 代码片段列表
     *
     * @param authHeader Bearer 认证头
     * @param page 分页页码，从 1 开始
     * @param perPage 每页返回记录数上限
     */
    @GET("gists")
    suspend fun getGists(
        @Header("Authorization") authHeader: String,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 30
    ): Response<List<GistResponse>>

    /**
     * 根据 Gist ID 获取单个代码片段的完整内容与多文件映射
     *
     * @param authHeader Bearer 认证头
     * @param gistId GitHub Gist 唯一哈希字符串
     */
    @GET("gists/{gist_id}")
    suspend fun getGist(
        @Header("Authorization") authHeader: String,
        @Path("gist_id") gistId: String
    ): Response<GistResponse>

    /**
     * 创建一个全新的 Gist 代码片段
     *
     * @param authHeader Bearer 认证头
     * @param request 包含说明、公开/私有属性及文件内容映射的请求载荷
     */
    @POST("gists")
    suspend fun createGist(
        @Header("Authorization") authHeader: String,
        @Body request: GistRequest
    ): Response<GistResponse>

    /**
     * 更新已有 Gist（支持增量修改文件内容、重命名文件及删除文件）
     *
     * @param authHeader Bearer 认证头
     * @param gistId 目标 Gist 唯一标识
     * @param request 待更新的请求体
     */
    @PATCH("gists/{gist_id}")
    suspend fun updateGist(
        @Header("Authorization") authHeader: String,
        @Path("gist_id") gistId: String,
        @Body request: GistRequest
    ): Response<GistResponse>

    /**
     * 物理删除指定的 Gist
     *
     * @param authHeader Bearer 认证头
     * @param gistId 待删除 Gist 标识
     */
    @DELETE("gists/{gist_id}")
    suspend fun deleteGist(
        @Header("Authorization") authHeader: String,
        @Path("gist_id") gistId: String
    ): Response<ResponseBody>

    // =========================================================================
    // 2. GitHub 仓库文件树与内容管理 API (Contents API)
    // =========================================================================

    /**
     * 获取 GitHub 仓库中指定路径的单个物理文件元数据与 Base64 编码内容
     *
     * @param authHeader Bearer 认证头
     * @param owner 仓库拥有者（用户名或组织名）
     * @param repo 目标仓库名称
     * @param path 相对文件路径（支持多级目录，例如 "snippets/algorithms/sort.py"）
     * @param ref 目标 Git 分支名或 Commit SHA，默认 "main"
     */
    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getRepoFile(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Query("ref") ref: String = "main"
    ): Response<RepoContentResponse>

    /**
     * 获取 GitHub 仓库指定目录下的所有直接子文件与子目录列表
     *
     * @param authHeader Bearer 认证头
     * @param owner 仓库拥有者
     * @param repo 目标仓库名称
     * @param path 相对目录路径
     * @param ref 分支名称
     */
    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getRepoDirectoryContents(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Query("ref") ref: String = "main"
    ): Response<List<RepoContentResponse>>

    /**
     * 创建或覆写仓库中指定路径的代码文件（包含 Git Commit 生成与三向 SHA 校验）
     *
     * @param authHeader Bearer 认证头
     * @param owner 仓库拥有者
     * @param repo 目标仓库名称
     * @param path 目标相对文件路径
     * @param request 包含 Base64 编码内容、Commit 说明、目标分支及可选前置校验 sha 的载荷
     */
    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun createOrUpdateRepoFile(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Body request: RepoContentRequest
    ): Response<RepoCreateOrUpdateFileResponse>

    /**
     * 删除 GitHub 仓库指定路径的文件
     *
     * 【重要协议细节】：
     * GitHub 要求在 DELETE 时必须提供文件的最新 blob SHA 校验，以防止误删被第三方更新后的代码。
     *
     * @param authHeader Bearer 认证头
     * @param owner 仓库拥有者
     * @param repo 目标仓库名称
     * @param path 目标相对文件路径
     * @param request 包含 commit 提交说明与待删除目标当前 sha 的请求体
     */
    @retrofit2.http.HTTP(method = "DELETE", path = "repos/{owner}/{repo}/contents/{path}", hasBody = true)
    suspend fun deleteRepoFile(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Body request: DeleteRepoContentRequest
    ): Response<ResponseBody>

    /**
     * 自动在用户账户下新建用于同步的专属 Git 代码仓库
     *
     * @param authHeader Bearer 认证头
     * @param request 仓库创建参数（名称、描述、是否私有、是否自动创建 README 初始化等）
     */
    @POST("user/repos")
    suspend fun createRepository(
        @Header("Authorization") authHeader: String,
        @Body request: CreateRepoRequest
    ): Response<ResponseBody>

    /**
     * 获取仓库详细信息（用于连通性探针，判断仓库是否存在、是否私有以及默认分支）
     *
     * @param authHeader Bearer 认证头
     * @param owner 仓库拥有者
     * @param repo 目标仓库名
     */
    @GET("repos/{owner}/{repo}")
    suspend fun getRepository(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<RepoDetailResponse>

    // =========================================================================
    // 3. GitHub 提交记录探针 API (Commits API)
    // =========================================================================

    /**
     * 获取仓库指定分支的最新单次提交信息 (用于轻量 Fetch 探针)
     *
     * 【性能与架构亮点】：
     * 1. 支持传入 If-None-Match 请求头。若远端无任何新提交，服务端直接返回 HTTP 304，
     *    完全不消耗任何 GitHub 速率限制额度 (Rate Limit)，且耗费网络流量仅数十字节；
     * 2. 仅请求最新 1 条提交记录，毫秒级响应，彻底消灭全量文件树遍历的沉重开销。
     *
     * @param authHeader Bearer 认证头
     * @param ifNoneMatch 可选的本地已缓存 ETag 指纹
     * @param owner 仓库拥有者
     * @param repo 目标仓库名
     * @param branch 分支名称，默认 "main"
     */
    @GET("repos/{owner}/{repo}/commits/{branch}")
    suspend fun getLatestCommit(
        @Header("Authorization") authHeader: String,
        @Header("If-None-Match") ifNoneMatch: String? = null,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "branch", encoded = true) branch: String = "main"
    ): Response<GitHubCommitDetailResponse>
}

