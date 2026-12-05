package com.aistudio.snippetstudio

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * 应用基础资源加载 Robolectric 回归测试
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppResourcesRobolectricTest {

  @Test
  fun `read app name from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Snippet Studio", appName)
  }
}
