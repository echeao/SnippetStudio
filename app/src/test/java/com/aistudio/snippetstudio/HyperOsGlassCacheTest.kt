package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.ui.theme.GlassBlurRecordGate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 毛玻璃重录节流闸门单元测试：
 * 验证首次必录、静态浮岛内部重绘命中缓存跳过重录，以及各决定因素变更时精确触发重录
 */
class HyperOsGlassCacheTest {

    @Test
    fun testStaticRedrawHitsCacheAndSkipsRerecord() {
        val gate = GlassBlurRecordGate()

        // 首次绘制必须录制
        assertTrue(
            gate.shouldRecordAndMark(
                sourceVersion = 1L,
                dx = 16f,
                dy = 420f,
                width = 360f,
                height = 240f,
                blurPx = 66f,
                baseColorArgb = 0xFF0A0B0E.toInt()
            )
        )

        // 底层静止且几何/主题未变（例如弹窗内点击按钮变色、打字重绘），应命中缓存跳过重录
        assertFalse(
            gate.shouldRecordAndMark(
                sourceVersion = 1L,
                dx = 16f,
                dy = 420f,
                width = 360f,
                height = 240f,
                blurPx = 66f,
                baseColorArgb = 0xFF0A0B0E.toInt()
            )
        )
    }

    @Test
    fun testAnyVisualDependencyChangeInvalidatesCache() {
        val gate = GlassBlurRecordGate()
        assertTrue(gate.shouldRecordAndMark(1L, 0f, 100f, 300f, 200f, 60f, 0xFFF3F4F6.toInt()))

        // 1. 底层背景重绘（版本号递增）
        assertTrue(gate.shouldRecordAndMark(2L, 0f, 100f, 300f, 200f, 60f, 0xFFF3F4F6.toInt()))
        assertFalse(gate.shouldRecordAndMark(2L, 0f, 100f, 300f, 200f, 60f, 0xFFF3F4F6.toInt()))

        // 2. 浮岛位移（如拖拽或滚动）
        assertTrue(gate.shouldRecordAndMark(2L, 0f, 112.5f, 300f, 200f, 60f, 0xFFF3F4F6.toInt()))

        // 3. 浮岛尺寸变化（如自由小窗缩放）
        assertTrue(gate.shouldRecordAndMark(2L, 0f, 112.5f, 320f, 200f, 60f, 0xFFF3F4F6.toInt()))

        // 4. 模糊半径变化
        assertTrue(gate.shouldRecordAndMark(2L, 0f, 112.5f, 320f, 200f, 72f, 0xFFF3F4F6.toInt()))

        // 5. 深浅色主题基底变化
        assertTrue(gate.shouldRecordAndMark(2L, 0f, 112.5f, 320f, 200f, 72f, 0xFF0A0B0E.toInt()))
        assertFalse(gate.shouldRecordAndMark(2L, 0f, 112.5f, 320f, 200f, 72f, 0xFF0A0B0E.toInt()))
    }
}
