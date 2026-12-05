package com.aistudio.snippetstudio.ui.util

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * 外部输入与分享数据源类型
 */
enum class QuickSnippetSource(val displayName: String) {
    CLIPBOARD("剪贴板"),
    EXTERNAL_SHARE("外部分享"),
    FILE_OPEN("文件打开");

    /** 是否由应用外部唤起：保存后可选择返回原宿主应用 */
    val isExternal: Boolean
        get() = this != CLIPBOARD
}

/**
 * 解析外部分享 Intent 获取的标准数据结构
 *
 * @property content 代码正文文本
 * @property titleHint 标题线索（来自文件原始名或 EXTRA_SUBJECT）
 * @property fileExtensionHint 文件扩展名线索（如 "kt"、"py"、"json"）
 */
data class ParsedShareData(
    val content: String,
    val titleHint: String? = null,
    val fileExtensionHint: String? = null
)

/**
 * 跨应用分享意图解析器 (ShareIntentParser)
 *
 * 专门用于安全解析 Android 标准 ACTION_SEND 分享的纯文本/代码文件流，
 * 以及文件管理器通过 ACTION_VIEW 打开的代码文件 Uri。
 * 具备防超大文件溢出保护（上限 2MB 纯文本），以及从 ContentResolver 中安全提取物理文件名与扩展名。
 */
object ShareIntentParser {

    private const val MAX_FILE_READ_BYTES = 2 * 1024 * 1024 // 2MB 大小安全防溢出上限

    /**
     * 解析外部传入的 Intent（支持 ACTION_SEND 分享与 ACTION_VIEW 文件打开）
     *
     * @param context Android 上下文环境
     * @param intent 接收到的系统 Intent
     * @return 若成功解析出非空代码则返回 [ParsedShareData]，否则返回 null
     */
    fun parseIntent(context: Context, intent: Intent?): ParsedShareData? {
        return when (intent?.action) {
            Intent.ACTION_SEND -> parseSend(context, intent)
            Intent.ACTION_VIEW -> parseView(context, intent)
            else -> null
        }
    }

    /**
     * 解析 ACTION_SEND：优先取 EXTRA_TEXT，其次读取 EXTRA_STREAM 附件流
     */
    private fun parseSend(context: Context, intent: Intent): ParsedShareData? {
        // 1. 优先尝试提取直接附加的 EXTRA_TEXT 字符串
        val extraText = intent.getStringExtra(Intent.EXTRA_TEXT)
        val subject = intent.getStringExtra(Intent.EXTRA_SUBJECT)
            ?: intent.getStringExtra(Intent.EXTRA_TITLE)

        if (!extraText.isNullOrBlank()) {
            return ParsedShareData(
                content = extraText,
                titleHint = subject?.takeIf { it.isNotBlank() },
                fileExtensionHint = null
            )
        }

        // 2. 尝试提取通过 EXTRA_STREAM 传入的文件流 Uri
        val streamUri = intent.getStreamUri() ?: return null
        return readFromUri(context.contentResolver, streamUri, subject, intent.type)
    }

    /**
     * 解析 ACTION_VIEW：读取文件管理器点击打开时携带的文档 Uri
     */
    private fun parseView(context: Context, intent: Intent): ParsedShareData? {
        val uri = intent.data ?: intent.getStreamUri() ?: return null
        val subject = intent.getStringExtra(Intent.EXTRA_TITLE)
            ?: intent.getStringExtra(Intent.EXTRA_SUBJECT)
        return readFromUri(context.contentResolver, uri, subject, intent.type)
    }

    /**
     * 兼容不同 Android 版本读取 EXTRA_STREAM 的 Parcelable 载荷
     */
    private fun Intent.getStreamUri(): Uri? {
        @Suppress("DEPRECATION")
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
        } else {
            getParcelableExtra(Intent.EXTRA_STREAM)
        }
    }

    /**
     * 通过 ContentResolver 从 Uri 安全读取文本内容并提取文件名
     *
     * @param mimeType 外部提供的 MIME 类型，文件名缺少扩展名时作为兜底线索
     */
    fun readFromUri(
        contentResolver: ContentResolver,
        uri: Uri,
        fallbackSubject: String? = null,
        mimeType: String? = null
    ): ParsedShareData? {
        var fileName: String? = null

        // 尝试从 ContentResolver 查询真实物理文件名
        try {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex)
                    }
                }
            }
        } catch (_: Throwable) {
            // 优雅捕获权限或跨进程查询异常
        }

        // 少数提供方（含 file:// 场景）返回的是完整路径，这里统一剥离为纯文件名
        fileName = (if (fileName.isNullOrBlank()) uri.lastPathSegment else fileName)
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')

        // 提取扩展名：文件名优先，其次由具体的 MIME 类型反查（泛化类型不反查，避免覆盖内容嗅探）
        val ext = fileName?.substringAfterLast('.', "")?.takeIf { it.isNotBlank() }
            ?: extensionFromMimeType(mimeType)

        // 安全读取文件文本流
        val content = try {
            contentResolver.openInputStream(uri)?.use { inputStream ->
                val reader = BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8))
                val stringBuilder = StringBuilder()
                val buffer = CharArray(4096)
                var bytesRead = 0
                var totalBytes = 0

                while (reader.read(buffer).also { bytesRead = it } != -1) {
                    stringBuilder.append(buffer, 0, bytesRead)
                    totalBytes += bytesRead * 2 // 粗略字符字节估算
                    if (totalBytes > MAX_FILE_READ_BYTES) {
                        break // 触发防 OOM 截断保护
                    }
                }
                stringBuilder.toString()
            }
        } catch (_: Throwable) {
            null
        }

        if (content.isNullOrBlank()) {
            return null
        }

        return ParsedShareData(
            content = content,
            titleHint = fileName ?: fallbackSubject,
            fileExtensionHint = ext
        )
    }

    /**
     * 从具体 MIME 类型反查扩展名
     *
     * 仅采纳能确定语言的专有类型（如 text/x-kotlin）；text/plain、application/octet-stream
     * 等泛化类型返回 null，交由 [com.aistudio.snippetstudio.ui.syntax.CodeSnippetSniffer] 依据正文嗅探语言。
     */
    private fun extensionFromMimeType(mimeType: String?): String? {
        val normalized = mimeType?.substringBefore(';')?.trim()?.lowercase() ?: return null
        if (normalized.isBlank() ||
            normalized == "text/plain" ||
            normalized == "application/octet-stream" ||
            normalized == "*/*" ||
            normalized.endsWith("/*")
        ) {
            return null
        }
        return MimeTypeMap.getSingleton().getExtensionFromMimeType(normalized)
            ?.takeIf { it.isNotBlank() }
    }
}
