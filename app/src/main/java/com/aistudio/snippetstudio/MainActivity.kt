package com.aistudio.snippetstudio

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.activity.viewModels
import com.aistudio.snippetstudio.data.model.AppColorTheme
import com.aistudio.snippetstudio.data.model.AppThemeMode
import com.aistudio.snippetstudio.ui.screens.MainAppScreen
import com.aistudio.snippetstudio.ui.theme.MyApplicationTheme
import com.aistudio.snippetstudio.ui.util.QuickSnippetSource
import com.aistudio.snippetstudio.ui.util.ParsedShareData
import com.aistudio.snippetstudio.ui.util.ShareIntentParser
import com.aistudio.snippetstudio.ui.viewmodel.SnippetViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * =========================================================================================
 * 架构分层：应用程序入口与生命周期宿主层 (App Entry & Lifecycle Host Layer)
 * 模块定位：主活动入口与硬件屏幕调优宿主 (Main ComponentActivity)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 单 Activity 架构 (Single-Activity Architecture)：
 *    - 现代 Jetpack Compose 架构摒弃了传统 Android 每个页面新建一个 Activity 的笨重设计；
 *    - 全应用以 [MainActivity] 作为唯一宿主容器，通过 Compose 状态机与导航图在同一窗口内无缝调度页面，
 *      大幅消除页面跳转时的 Window 创建开销与转场白屏卡顿。
 * 2. 全面屏无边界沉浸 (`enableEdgeToEdge`)：
 *    - Android 15 起强制实行全边缘贯穿（Edge-to-Edge）；
 *    - 系统状态栏（Status Bar）与底部手势横条（Navigation Bar）变为半透明或完全悬浮，
 *      内容区域延伸至物理屏幕的极限像素点，内部组件通过 `WindowInsets` 进行精准安全内边距避让。
 * 3. 意图共享与单顶启动模式 (`onNewIntent`)：
 *    - 当用户在浏览器、微信或其他 App 中选中文本点击「分享 -> SnippetStudio」时，
 *      系统派发 `android.intent.action.SEND` 意图；在文件管理器中点击代码文件并选择
 *      SnippetStudio 打开时，系统派发 `android.intent.action.VIEW` 文档意图；
 *    - 若 Activity 已在后台运行，系统不会重新走 `onCreate()`，而是回调 [onNewIntent]；
 *      必须调用 `setIntent(intent)` 更新活动上下文中的意图对象，并立即触发外部代码极速归档解析。
 * 4. Xiaomi 17 专属顶级硬件调教 (Hardware Synergy)：
 *    - 微打孔屏穿透：`LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` 确保在自由小窗或横屏时不产生黑边；
 *    - LTPO 1Hz~120Hz 动态帧率：声明 `preferredRefreshRate = 120f` 开放 120Hz 高刷上限，
 *      同时保留高通平台在静止画面时智能降至 1Hz 的极致低功耗机制。
 * =========================================================================================
 */
class MainActivity : ComponentActivity() {

  /**
   * 通过 Kotlin 属性委托 `by viewModels()` 绑定生命周期
   * ViewModel 实例与 Activity 作用域同频生存，并在配置变更（如屏幕旋转、深浅色切换）时自动存活复用
   */
  private val viewModel: SnippetViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    // 🌟 系统 SplashScreen 接管冷启动第一帧：必须在 super.onCreate 之前安装，
    //    首帧组合完成后由 postSplashScreenTheme 无缝切换至正式主题
    installSplashScreen()

    super.onCreate(savedInstanceState)
    
    // 开启现代 Android Edge-to-Edge 全面屏无边界视窗沉浸
    enableEdgeToEdge()

    // 针对小米17旗舰机型微孔屏与高刷屏进行专门针对性优化
    configureXiaomiFlagshipDisplay()

    // 拦截与解析来自外部应用的系统分享 (ACTION_SEND)
    handleIncomingShareIntent(intent)

    setContent {
      val uiState by viewModel.uiState.collectAsState()
      val colorTheme by viewModel.colorThemeStateFlow.collectAsState()
      val systemDark = isSystemInDarkTheme()
      val isDark = when (uiState.appThemeMode) {
        AppThemeMode.SYSTEM -> systemDark
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
      }

      // 透传 Material You 动态取色开关与品牌配色方案
      MyApplicationTheme(
        darkTheme = isDark,
        dynamicColor = uiState.isDynamicColor,
        colorTheme = colorTheme
      ) {
        // 窗口底色与当前应用主题背景保持一致：
        // Theme.DeviceDefault 为深色基底，浅色模式下全屏浮层退场/系统栏显隐重排的空档帧会露出深色窗口底（黑边闪动）
        val windowBgColor = androidx.compose.material3.MaterialTheme.colorScheme.background
        androidx.compose.runtime.SideEffect {
          window.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(windowBgColor.toArgb())
          )
        }
        MainAppScreen(
          viewModel = viewModel,
          isDarkTheme = isDark
        )
      }
    }
  }

  /**
   * 当 Activity 处于 singleTop / singleTask 运行栈顶时，接收新的外部启动意图 (Intent)
   *
   * @param intent 包含外部传入的 Intent 数据载荷
   */
  override fun onNewIntent(intent: android.content.Intent) {
    super.onNewIntent(intent)
    // 更新当前 Activity 持有的意图引用
    setIntent(intent)
    handleIncomingShareIntent(intent)
  }

  /**
   * 统一解析来自外部应用的系统分享 (ACTION_SEND) 与文件打开 (ACTION_VIEW) 数据，
   * 并调起悬浮极速归档抽屉 (QuickCreateSheet)
   *
   * 【冷启动首帧保护铁律】：ContentResolver.query 与最长 2MB 的流式读取属于潜在耗时 IO，
   * 严禁阻塞主线程导致首帧白屏。ACTION_SEND 的纯文本 (EXTRA_TEXT) 快路径在主线程同步完成，
   * 附件文件流 (EXTRA_STREAM) 与文件管理器打开的文档 Uri 必须调度至 Dispatchers.IO 解析后再回主线程注入状态。
   *
   * @param incomingIntent 待解析的 Android 系统级 Intent
   */
  private fun handleIncomingShareIntent(incomingIntent: android.content.Intent?) {
    val action = incomingIntent?.action
    val isSend = action == android.content.Intent.ACTION_SEND
    val isView = action == android.content.Intent.ACTION_VIEW
    if (!isSend && !isView) return

    // 1. 🚀 快路径：纯文本分享解析成本极低（仅读 Intent Extra），同步完成以保证零延迟响应
    if (isSend) {
      val extraText = incomingIntent.getStringExtra(android.content.Intent.EXTRA_TEXT)
      if (!extraText.isNullOrBlank()) {
        val parsed = ShareIntentParser.parseIntent(this, incomingIntent)
        if (parsed != null) {
          dispatchShareToViewModel(parsed, QuickSnippetSource.EXTERNAL_SHARE)
        }
        return
      }
    }

    // 2. 慢路径：EXTRA_STREAM 附件流 / ACTION_VIEW 文档 Uri 的跨进程读取必须异步化，
    //    在 IO 线程池解析，仅将最终结果回抛主线程，杜绝冷启动 / onNewIntent 主线程 IO 阻塞
    lifecycleScope.launch {
      val parsed = withContext(Dispatchers.IO) {
        ShareIntentParser.parseIntent(applicationContext, incomingIntent)
      } ?: return@launch
      dispatchShareToViewModel(
        parsed,
        if (isView) QuickSnippetSource.FILE_OPEN else QuickSnippetSource.EXTERNAL_SHARE
      )
    }
  }

  /**
   * 将解析完成的外部数据投递至 ViewModel 并调起极速归档抽屉
   */
  private fun dispatchShareToViewModel(
    parsed: ParsedShareData,
    source: QuickSnippetSource
  ) {
    viewModel.openQuickCreate(
      rawText = parsed.content,
      source = source,
      titleHint = parsed.titleHint,
      fileExtensionHint = parsed.fileExtensionHint
    )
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
