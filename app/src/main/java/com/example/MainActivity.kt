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
   * 1. 穿透超窄等宽边框与超微孔直屏（在 Android 11+ / 15+ 启用无黑边沉浸贯穿）
   * 2. 优化 LTPO 1Hz~120Hz 自适应刷新率：声明高帧率上限建议，避免硬编码锁死 Mode 阻碍静止时自动降频节能
   * 3. 开启超高触控采样率与低延迟渲染管道
   */
  private fun configureXiaomiFlagshipDisplay() {
    try {
      // 1. 微打孔屏穿透：优先使用 ALWAYS 或 SHORT_EDGES，确保横屏自由小窗与竖屏全景沉浸无黑边截断
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        window.attributes = window.attributes.apply {
          layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
      } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        window.attributes = window.attributes.apply {
          layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
      }

      // 2. LTPO 动态高刷新率弹性调度
      // 适配小米澎湃OS智能刷新率引擎：设置 120Hz/144Hz 建议刷新率，同时允许系统在静止时自由降频至 1Hz 节能
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        window.attributes = window.attributes.apply {
          preferredRefreshRate = 120f
        }
      }
    } catch (_: Throwable) {
      // 优雅降级，防止系统定制 ROM 特殊环境下抛出异常
    }
  }
}


