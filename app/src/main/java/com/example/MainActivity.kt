package com.example

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.AppThemeMode
import com.example.ui.screens.MainAppScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.SnippetViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    // 针对小米17旗舰机型微孔屏与高刷屏进行专门针对性优化
    configureXiaomiFlagshipDisplay()

    setContent {
      val viewModel: SnippetViewModel = viewModel()
      val uiState by viewModel.uiState.collectAsState()
      val systemDark = isSystemInDarkTheme()
      val isDark = when (uiState.appThemeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
      }

      MyApplicationTheme(darkTheme = isDark) {
        MainAppScreen(
          viewModel = viewModel,
          isDarkTheme = isDark
        )
      }
    }
  }

  /**
   * 针对小米17（Xiaomi 17 / HyperOS）的硬件与屏幕专属调校：
   * 1. 穿透超窄下巴与居中超微孔直屏（LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES）
   * 2. 锁定 120Hz/144Hz LTPO 极速渲染刷新模式，确保列表 fling 滑动与代码高亮无卡顿
   */
  private fun configureXiaomiFlagshipDisplay() {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        window.attributes = window.attributes.apply {
          layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
      }

      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val display = display
        val supportedModes = display?.supportedModes ?: emptyArray()
        val targetMode = supportedModes
          .filter { it.refreshRate >= 119.0f }
          .maxByOrNull { it.refreshRate }
        if (targetMode != null) {
          window.attributes = window.attributes.apply {
            preferredDisplayModeId = targetMode.modeId
          }
        }
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        window.attributes = window.attributes.apply {
          preferredRefreshRate = 120f
        }
      }
    } catch (_: Throwable) {
      // 优雅降级，防止系统无对应模式时崩溃
    }
  }
}


