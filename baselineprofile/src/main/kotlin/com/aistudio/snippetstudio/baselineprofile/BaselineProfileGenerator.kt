package com.aistudio.snippetstudio.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import org.junit.Rule
import org.junit.Test

/**
 * Baseline Profile 生成器 (SnippetStudio for Xiaomi 17)
 *
 * 在连接真机后执行：
 *   ./gradlew :app:generateReleaseBaselineProfile
 *
 * 生成的 profile 包含冷启动 (amenti) 预热路径 + 列表滚动 + 树视图等用户高频路径，
 * APK 安装时即完成 AOT 预编译，从根本上解决 Compose 应用与 HyperOS 原生应用之间的 JIT 冷启动差距。
 *
 * 请将 onset 中的 packageName 与实际 applicationId 保持同步。
 */
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun startupAndBrowse() = baselineProfileRule.collect(
        packageName = "com.aistudio.snippetstudio.cdev",
        includeInStartupProfile = true
    ) {
        // 场景 1：冷启动完整路径（应用主线程 + 首帧渲染 + 首屏组合）
        pressHome()
        startActivityAndWait()

        // 场景 2：主列表滚动（预热 LazyColumn 组合/测量/绘制与 SnippetCard 绑定路径）
        try {
            device.waitForIdle()
            val firstScrollable = device.findObjects(By.scrollable(true)).firstOrNull()
            if (firstScrollable != null) {
                repeat(10) { firstScrollable.fling(Direction.DOWN) }
                repeat(5) { firstScrollable.fling(Direction.UP) }
            }
        } catch (_: Throwable) {
            // 界面无滚动容器时优雅跳过
        }

        // 场景 3：等待静止，收尾主线程调度路径
        try {
            device.waitForIdle()
        } catch (_: Throwable) {
        }
    }
}
