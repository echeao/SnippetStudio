package com.aistudio.snippetstudio

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.aistudio.snippetstudio.ui.screens.MainAppScreen
import com.aistudio.snippetstudio.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 主界面 Roborazzi 截图回归测试
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class MainAppScreenshotTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun app_main_screenshot() {
    composeTestRule.setContent { MyApplicationTheme { MainAppScreen() } }

    composeTestRule.onRoot().captureRoboImage(filePath = "src/test/screenshots/main_app.png")
  }
}
