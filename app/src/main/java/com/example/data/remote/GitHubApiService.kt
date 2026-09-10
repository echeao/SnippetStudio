package com.example.data.remote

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

interface GitHubApiService {

    @GET("user")
    suspend fun getCurrentUser(
        @Header("Authorization") authHeader: String
    ): Response<GitHubUserResponse>

    // --- Gist APIs ---

    @GET("gists")
    suspend fun getGists(
        @Header("Authorization") authHeader: String,
        @Query("page") page: Int = 1,
        @Query("per_page") perPage: Int = 30
    ): Response<List<GistResponse>>

    @GET("gists/{gist_id}")
    suspend fun getGist(
        @Header("Authorization") authHeader: String,
        @Path("gist_id") gistId: String
    ): Response<GistResponse>

    @POST("gists")
    suspend fun createGist(
        @Header("Authorization") authHeader: String,
        @Body request: GistRequest
    ): Response<GistResponse>

    @PATCH("gists/{gist_id}")
    suspend fun updateGist(
        @Header("Authorization") authHeader: String,
        @Path("gist_id") gistId: String,
        @Body request: GistRequest
    ): Response<GistResponse>

    @DELETE("gists/{gist_id}")
    suspend fun deleteGist(
        @Header("Authorization") authHeader: String,
        @Path("gist_id") gistId: String
    ): Response<ResponseBody>

    // --- Repository Contents APIs ---

    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getRepoFile(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Query("ref") ref: String = "main"
    ): Response<RepoContentResponse>

    /**
     * 获取 GitHub 仓库指定目录下所有文件列表（用于仓库模式双向下拉拉取）
     */
    @GET("repos/{owner}/{repo}/contents/{path}")
    suspend fun getRepoDirectoryContents(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Query("ref") ref: String = "main"
    ): Response<List<RepoContentResponse>>

    @PUT("repos/{owner}/{repo}/contents/{path}")
    suspend fun createOrUpdateRepoFile(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Body request: RepoContentRequest
    ): Response<RepoCreateOrUpdateFileResponse>

    /**
     * 删除 GitHub 仓库指定路径的文件（使用 @HTTP 注解携带含 SHA 的请求体）
     */
    @retrofit2.http.HTTP(method = "DELETE", path = "repos/{owner}/{repo}/contents/{path}", hasBody = true)
    suspend fun deleteRepoFile(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Path(value = "path", encoded = true) path: String,
        @Body request: DeleteRepoContentRequest
    ): Response<ResponseBody>

    @POST("user/repos")
    suspend fun createRepository(
        @Header("Authorization") authHeader: String,
        @Body request: CreateRepoRequest
    ): Response<ResponseBody>

    /**
     * 获取仓库详细信息（用于连通性探针，判断仓库是否存在、是否私有以及默认分支）
     */
    @GET("repos/{owner}/{repo}")
    suspend fun getRepository(
        @Header("Authorization") authHeader: String,
        @Path("owner") owner: String,
        @Path("repo") repo: String
    ): Response<RepoDetailResponse>
}
