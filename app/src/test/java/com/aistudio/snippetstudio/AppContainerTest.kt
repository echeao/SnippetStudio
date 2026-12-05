package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.di.AppContainer
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 轻量依赖容器网络派生单元测试：
 * 验证 Git 与 AI 客户端共享同一底层 ConnectionPool 与 Dispatcher，且各自超时与日志策略互不干扰
 */
class AppContainerTest {

    @Test
    fun testDerivedOkHttpClientsSharePoolAndKeepIndependentTimeouts() {
        val shared = OkHttpClient.Builder().build()

        val gitDebugClient = AppContainer.createGitOkHttpClient(shared, enableDebugLogging = true)
        val gitReleaseClient = AppContainer.createGitOkHttpClient(shared, enableDebugLogging = false)
        val aiClient = AppContainer.createAiOkHttpClient(shared)

        // 1. 验证三者共享同一个底层连接池与调度器（零重复线程池开销）
        assertSame(shared.connectionPool, gitDebugClient.connectionPool)
        assertSame(shared.dispatcher, gitDebugClient.dispatcher)
        assertSame(shared.connectionPool, aiClient.connectionPool)
        assertSame(shared.dispatcher, aiClient.dispatcher)

        // 2. 验证超时配置按业务特征隔离
        assertEquals(15_000, gitDebugClient.connectTimeoutMillis)
        assertEquals(20_000, gitDebugClient.readTimeoutMillis)

        assertEquals(15_000, aiClient.connectTimeoutMillis)
        assertEquals(60_000, aiClient.readTimeoutMillis)
        assertEquals(30_000, aiClient.writeTimeoutMillis)

        // 3. 验证 Debug 与 Release 拦截器门控
        assertTrue("Debug Git 客户端应挂载日志拦截器", gitDebugClient.interceptors.isNotEmpty())
        assertTrue("Release Git 客户端不应挂载日志拦截器", gitReleaseClient.interceptors.isEmpty())
    }
}
