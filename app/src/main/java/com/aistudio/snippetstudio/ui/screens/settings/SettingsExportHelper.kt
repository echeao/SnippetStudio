package com.aistudio.snippetstudio.ui.screens.settings

import android.os.Build
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import com.aistudio.snippetstudio.data.model.AiConfig
import com.aistudio.snippetstudio.data.model.AiProvider
import com.aistudio.snippetstudio.data.model.AppColorTheme
import com.aistudio.snippetstudio.data.model.ThemeBundle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.icon.AppIconBadge
import com.aistudio.snippetstudio.ui.components.icon.IconBadgeSize
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.AppThemeMode
import com.aistudio.snippetstudio.data.model.AtmosphereTheme
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.CodeThemes
import com.aistudio.snippetstudio.data.model.FolderLayoutMode
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.graphics.Brush
import com.aistudio.snippetstudio.ui.components.AppSegmentedControl
import com.aistudio.snippetstudio.ui.components.SettingChipBadge
import com.aistudio.snippetstudio.ui.components.SettingDivider
import com.aistudio.snippetstudio.ui.components.SettingGroupCard
import com.aistudio.snippetstudio.ui.components.SettingRowItem
import androidx.compose.runtime.derivedStateOf
import com.aistudio.snippetstudio.ui.components.SettingSectionHeader
import com.aistudio.snippetstudio.ui.components.settings.SettingsFloatingIslandSheet
import com.aistudio.snippetstudio.ui.components.settings.SettingsMiniCodePreviewCard
import com.aistudio.snippetstudio.ui.components.settings.SettingsQuickStatusBento
import com.aistudio.snippetstudio.ui.components.settings.SettingsStickyTopBar
import com.aistudio.snippetstudio.ui.theme.LocalAppBackdropState
import com.aistudio.snippetstudio.ui.theme.hyperOsBackdropSource
import com.aistudio.snippetstudio.ui.theme.rememberHyperOsBackdropState
import com.aistudio.snippetstudio.ui.components.SettingSwitchRow
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandPurple
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.CardShapeIsland
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSubtleBgLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSurfaceLight
import androidx.compose.runtime.rememberCoroutineScope
import androidx.core.content.FileProvider
import com.aistudio.snippetstudio.data.model.CodeFontType
import com.aistudio.snippetstudio.data.model.CodeWhitespaceMode
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.bouncyPress
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import com.aistudio.snippetstudio.ui.viewmodel.SnippetUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * 构建全量代码资产的 Markdown 聚合备份文档
 *
 * 【设计哲学与工程实现】
 * 1. 采用 buildString 单趟缓冲区构建，避免多次 String 拼接分配临时对象；
 * 2. 注入全局时间戳与统计元数据头，方便在 Obsidian、Typora、VS Code 等主流编辑器中作为离线知识库直接归档；
 * 3. 严格使用三反引号并声明编程语言 category 小写类型，确保任意 Markdown 阅读器都能正常语法着色。
 *
 * @param snippets 待导出的全量代码片段实体列表
 * @return 规范化格式的 Markdown 全文字符串
 */
internal fun buildExportMarkdown(snippets: List<SnippetEntity>): String {
    val timeTag = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
    return buildString {
        // 步骤 1：写入总标题与导出环境元数据
        append("# Snippet Studio 代码资产导出合集\n\n")
        append("> 导出时间：$timeTag · 共包含 ${snippets.size} 个代码片段\n\n")

        // 步骤 2：流式遍历片段实体，排版为二级标题、标签与代码块
        snippets.forEach { s ->
            append("## ${s.title} (${s.category})\n\n")
            if (s.tags.isNotBlank()) {
                append("**标签**：`${s.tags}`\n\n")
            }
            append("```${s.category.lowercase()}\n")
            append(s.content)
            append("\n```\n\n---\n\n")
        }
    }
}

/**
 * 工业级安全分享逻辑：
 *
 * 【Android 系统稳定性避坑指南】
 * 1. 为什么不能直接向 Intent.putExtra(EXTRA_TEXT, text) 塞入大文本？
 *    Android 系统级 IPC 通信受 Binder 事务缓冲区最大 1MB 的物理限制（跨进程传递超过 512KB~1MB 时
 *    会直接抛出 TransactionTooLargeException 导致应用瞬时崩溃闪退！）；
 * 2. 安全解决方案：
 *    - 先将聚合文本写入应用私有缓存目录 (context.cacheDir) 下的临时 .md 文件；
 *    - 借助 [FileProvider] 生成经过系统数字签名的安全 `content://` Uri 凭据；
 *    - 授予目标 App `FLAG_GRANT_READ_URI_PERMISSION` 临时只读权限；
 *    - 并在目标系统无适配应用接收或 IO 异常时，自动安全降级为复制到剪贴板，保障 100% 用户体验。
 *
 * @param context Android 上下文环境
 * @param snippets 待导出的代码资产实体列表
 * @param onToast 状态轻提示回调
 * @param coroutineScope 协程作用域，用于执行异步磁盘 IO 写入
 */
internal fun performSafeExportShare(
    context: Context,
    snippets: List<SnippetEntity>,
    onToast: (String) -> Unit,
    coroutineScope: kotlinx.coroutines.CoroutineScope
) {
    coroutineScope.launch(Dispatchers.IO) {
        val bundle = buildExportMarkdown(snippets)
        try {
            // 步骤 1：在沙箱 cacheDir 写入临时落盘文件
            val cacheFile = File(context.cacheDir, "SnippetStudio_Export_${System.currentTimeMillis()}.md")
            cacheFile.writeText(bundle, Charsets.UTF_8)

            // 步骤 2：通过 FileProvider 生成对外部应用安全的 content:// Uri
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.provider",
                cacheFile
            )

            // 步骤 3：构建标准 ACTION_SEND 分享 Intent 并注入只读权限标记
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, contentUri)
                putExtra(Intent.EXTRA_SUBJECT, "Snippet Studio Backup")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

            // 步骤 4：调起系统级应用选择器 (System Intent Chooser)
            val chooser = Intent.createChooser(shareIntent, "分享代码片段合集")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

            withContext(Dispatchers.Main) {
                try {
                    context.startActivity(chooser)
                } catch (e: Exception) {
                    // 降级策略 A：若未找到可接收该 Intent 的第三方应用，将数据安全拷贝至系统剪贴板
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("snippets_backup", bundle))
                    onToast("未发现支持接收的应用，已安全复制到剪贴板！")
                }
            }
        } catch (e: Exception) {
            // 降级策略 B：若物理磁盘 IO 或 FileProvider 出现异常，执行兜底复制
            withContext(Dispatchers.Main) {
                try {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(ClipData.newPlainText("snippets_backup", bundle))
                    onToast("已将全部代码合集安全复制到剪贴板！")
                } catch (inner: Exception) {
                    onToast("导出备份失败: ${inner.message}")
                }
            }
        }
    }
}
