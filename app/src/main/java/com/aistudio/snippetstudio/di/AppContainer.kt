package com.aistudio.snippetstudio.di

import android.content.Context
import com.aistudio.snippetstudio.BuildConfig
import com.aistudio.snippetstudio.data.local.AiPreferences
import com.aistudio.snippetstudio.data.local.AppDatabase
import com.aistudio.snippetstudio.data.local.GitPreferences
import com.aistudio.snippetstudio.data.local.LocalDiskStorageService
import com.aistudio.snippetstudio.data.remote.GitSyncService
import com.aistudio.snippetstudio.data.remote.ai.AiStreamClient
import com.aistudio.snippetstudio.data.repository.AiAssistantRepository
import com.aistudio.snippetstudio.data.repository.SnippetRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit

/**
 * =========================================================================================
 * 架构分层：应用级轻量依赖装配容器 (Lightweight Manual DI Container)
 * 模块定位：进程内单一可信依赖中枢（零重型第三方 DI 框架依赖）
 *
 * 【设计目标】：
 * 1. 连接池与线程池共享：全应用共享同一底层 [OkHttpClient] 连接池与 Dispatcher，
 *    通过 `newBuilder()` 为 Git 同步与 AI SSE 流式对话分别派生独立超时策略，避免重复开线程池。
 * 2. 偏好与仓库单例收敛：全应用唯一持有 [GitPreferences]、[AiPreferences]、[SnippetRepository]
 *    与 [AiAssistantRepository]，彻底消除查看器/编辑器/设置页各自 new 偏好实例导致的状态流割裂。
 * 3. 惰性按需初始化：非首帧必需的网络客户端与 AI 仓库采用 `lazy` 延迟创建，保护冷启动速度。
 * =========================================================================================
 */
class AppContainer private constructor(appContext: Context) {

    private val applicationContext: Context = appContext.applicationContext

    /** 应用级后台协程作用域，用于数据库建库/自愈等与具体界面无关的持久化任务 */
    val applicationScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** 进程内共享的底层 OkHttpClient（复用同一个 ConnectionPool 与 Dispatcher） */
    val sharedOkHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder().build()
    }

    /** 进程内共享的 Moshi JSON 引擎 */
    val sharedMoshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    val database: AppDatabase by lazy {
        AppDatabase.getDatabase(applicationContext, applicationScope)
    }

    val gitPreferences: GitPreferences by lazy {
        GitPreferences(applicationContext)
    }

    val aiPreferences: AiPreferences by lazy {
        AiPreferences(applicationContext)
    }

    val localDiskStorageService: LocalDiskStorageService by lazy {
        LocalDiskStorageService(applicationContext)
    }

    val gitSyncService: GitSyncService by lazy {
        GitSyncService(
            baseOkHttpClient = createGitOkHttpClient(sharedOkHttpClient),
            moshi = sharedMoshi
        )
    }

    val aiStreamClient: AiStreamClient by lazy {
        AiStreamClient(
            okHttpClient = createAiOkHttpClient(sharedOkHttpClient),
            moshi = sharedMoshi
        )
    }

    val snippetRepository: SnippetRepository by lazy {
        SnippetRepository(
            snippetDao = database.snippetDao(),
            syncHistoryDao = database.syncHistoryDao(),
            templateDao = database.snippetTemplateDao(),
            gitPreferences = gitPreferences,
            localDiskStorageService = localDiskStorageService,
            snippetSnapshotDao = database.snippetSnapshotDao(),
            gitSyncService = gitSyncService
        )
    }

    val aiAssistantRepository: AiAssistantRepository by lazy {
        AiAssistantRepository(
            preferences = aiPreferences,
            client = aiStreamClient
        )
    }

    companion object {
        @Volatile
        private var INSTANCE: AppContainer? = null

        /**
         * 获取进程内全局唯一的 [AppContainer] 实例（双重校验锁线程安全）
         */
        fun getInstance(context: Context): AppContainer {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: AppContainer(context.applicationContext).also { INSTANCE = it }
            }
        }

        /**
         * 基于共享底层连接池派生 Git 同步专用客户端（15s 连接 / 20s 读取，Debug 挂载脱敏日志）
         */
        internal fun createGitOkHttpClient(
            baseClient: OkHttpClient,
            enableDebugLogging: Boolean = BuildConfig.DEBUG
        ): OkHttpClient {
            return baseClient.newBuilder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(20, TimeUnit.SECONDS)
                .apply {
                    if (enableDebugLogging) {
                        addInterceptor(HttpLoggingInterceptor().apply {
                            redactHeader("Authorization")
                            level = HttpLoggingInterceptor.Level.BASIC
                        })
                    }
                }
                .build()
        }

        /**
         * 基于共享底层连接池派生 AI SSE 流式专用客户端（15s 连接 / 60s 读取 / 30s 写入）
         */
        internal fun createAiOkHttpClient(baseClient: OkHttpClient): OkHttpClient {
            return baseClient.newBuilder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .build()
        }
    }
}
