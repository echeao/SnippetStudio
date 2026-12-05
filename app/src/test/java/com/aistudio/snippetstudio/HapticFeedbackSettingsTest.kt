package com.aistudio.snippetstudio

import android.content.Context
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.test.core.app.ApplicationProvider
import com.aistudio.snippetstudio.data.local.GitPreferences
import com.aistudio.snippetstudio.ui.util.AppHapticFeedback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 触觉反馈总开关与偏好设置持久化单元测试
 *
 * 验证：
 * 1. GitPreferences 触觉开关默认值及响应式 Flow 状态；
 * 2. 偏好设置写入对 AppHapticFeedback.isGlobalHapticsEnabled 全局总闸的实时单向同步；
 * 3. 触觉关闭状态下 AppHapticFeedback 原语调用的安全拦截与静音行为。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class HapticFeedbackSettingsTest {

    private class MockComposeHapticFeedback : HapticFeedback {
        var callCount = 0
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            callCount++
        }
    }

    @Test
    fun testHapticPreferenceDefaultAndToggle() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = GitPreferences(context)

        // 验证默认开箱即用为开启状态
        assertTrue("触觉反馈开关默认应为 true", prefs.isHapticEnabledFlow.value)
        assertTrue("AppHapticFeedback 全局总闸默认应为 true", AppHapticFeedback.isGlobalHapticsEnabled)

        // 切换为关闭状态
        prefs.saveIsHapticEnabled(false)
        assertFalse("调用关闭后 Flow 状态应更新为 false", prefs.isHapticEnabledFlow.value)
        assertFalse("AppHapticFeedback 全局总闸应同步更新为 false", AppHapticFeedback.isGlobalHapticsEnabled)

        // 重新开启
        prefs.saveIsHapticEnabled(true)
        assertTrue("重新开启后 Flow 状态应为 true", prefs.isHapticEnabledFlow.value)
        assertTrue("AppHapticFeedback 全局总闸应恢复为 true", AppHapticFeedback.isGlobalHapticsEnabled)
    }

    @Test
    fun testAppHapticFeedbackSilentWhenDisabled() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mockComposeHaptics = MockComposeHapticFeedback()
        val haptics = AppHapticFeedback(context, mockComposeHaptics)

        // 关闭全局触觉总闸
        AppHapticFeedback.isGlobalHapticsEnabled = false

        // 触发各类原语，验证全部安全拦截且没有触发 Compose Fallback 震动
        haptics.selectionTick()
        haptics.subtle()
        haptics.lightImpact()
        haptics.mediumImpact()
        haptics.heavy()
        haptics.pressDown()
        haptics.releaseUp()
        haptics.success()
        haptics.warning()
        haptics.error()
        haptics.dragFriction(0.8f)
        haptics.spin()
        haptics.quickRise()
        haptics.switchToggle(true)

        assertEquals("全局开关关闭时，任何触觉调用都不应触发底层震动", 0, mockComposeHaptics.callCount)

        // 恢复默认状态，防止影响后续测试
        AppHapticFeedback.isGlobalHapticsEnabled = true
    }

    @Test
    fun testAppHapticFeedbackThrottlingAndSingleFire() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val mockComposeHaptics = MockComposeHapticFeedback()
        val haptics = AppHapticFeedback(context, mockComposeHaptics)

        AppHapticFeedback.isGlobalHapticsEnabled = true

        // 连续瞬态触发两次，验证门禁与急刹防抖逻辑能够平稳运行不抛异常
        haptics.selectionTick()
        haptics.selectionTick()
        haptics.confirm()
        haptics.success()
    }
}
