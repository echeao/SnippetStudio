package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.example.data.model.CodeLanguage
import com.example.data.model.SnippetEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

data class LocalFolderScanResult(
    val title: String,
    val category: String,
    val content: String,
    val fileName: String,
    val fileUriString: String,
    val lastModified: Long
)

/**
 * 手机本地磁盘文件夹存储服务 (LocalDiskStorageService)
 *
 * 遵循 Android Storage Access Framework (SAF) 标准，利用 DocumentFile 在用户授权的文件夹树下进行
 * 零权限违规、全隔离的本地文件读写与双向同步，零卡顿流式 IO。
 */
class LocalDiskStorageService(private val context: Context) {

    /**
     * 对用户选定的文件夹树 Uri 进行持久化授权保存
     */
    fun takePersistablePermissions(treeUri: Uri) {
        val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            context.contentResolver.takePersistableUriPermission(treeUri, takeFlags)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 释放持久化授权
     */
    fun releasePersistablePermissions(treeUri: Uri) {
        val releaseFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        try {
            context.contentResolver.releasePersistableUriPermission(treeUri, releaseFlags)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    /**
     * 在选定的本地磁盘文件夹下创建并写入新代码文件
     * @return 创建成功的文件 Uri 字符串与实际文件名，失败则返回 null
     */
    suspend fun createSnippetFile(
        treeUriString: String,
        title: String,
        category: String,
        content: String
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val treeUri = Uri.parse(treeUriString)
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext null
            if (!rootDoc.canWrite()) return@withContext null

            val lang = CodeLanguage.fromDisplayName(category)
            val ext = lang.extension
            val sanitizedBase = title.replace("[^a-zA-Z0-9._\u4e00-\u9fa5-]".toRegex(), "_").trim('_').ifBlank { "snippet" }
            
            // 避免同名覆盖，自动计算安全文件名
            var targetFileName = if (sanitizedBase.endsWith(".$ext", ignoreCase = true)) sanitizedBase else "$sanitizedBase.$ext"
            var counter = 1
            while (rootDoc.findFile(targetFileName) != null) {
                val nameWithoutExt = if (sanitizedBase.endsWith(".$ext", ignoreCase = true)) {
                    sanitizedBase.removeSuffix(".$ext")
                } else sanitizedBase
                targetFileName = "${nameWithoutExt}_$counter.$ext"
                counter++
            }

            // 创建文件：针对非 txt 的代码文件统一采用 application/octet-stream，杜绝 Android SAF 强行追加 .txt 导致 xxx.md.txt
            val mimeType = if (ext.equals("txt", ignoreCase = true)) "text/plain" else "application/octet-stream"
            val newFileDoc = rootDoc.createFile(mimeType, targetFileName) ?: return@withContext null

            // 工业级双重防御：若特定定制 ROM 仍强行在扩展名后追加了 .txt，自动调用 renameTo 剥离多余后缀
            val createdName = newFileDoc.name ?: targetFileName
            val finalFileName = if (createdName.endsWith(".$ext.txt", ignoreCase = true)) {
                if (newFileDoc.renameTo(targetFileName)) targetFileName else createdName
            } else {
                createdName
            }

            context.contentResolver.openOutputStream(newFileDoc.uri, "wt")?.use { outputStream ->
                outputStream.write(content.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }

            Pair(newFileDoc.uri.toString(), finalFileName)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 智能幂等导出或绑定代码文件至本地磁盘目录
     *
     * 核心安全机制：
     * 1. 探测目标目录下是否已存在同名物理文件；
     * 2. 若存在且内容完全一致，直接复用其持久化 Uri，实现 0 I/O 极速幂等绑定；
     * 3. 若存在且内容不同，安全原位覆写更新，杜绝产生 xxx_1_2.kt 冗余膨胀文件；
     * 4. 若不存在则以 application/octet-stream 安全创建，防止产生 .txt 双后缀。
     *
     * @return 成功返回 Pair(fileUriString, fileName)，失败返回 null
     */
    suspend fun exportOrBindSnippetFile(
        treeUriString: String,
        title: String,
        category: String,
        content: String
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val treeUri = Uri.parse(treeUriString)
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext null
            if (!rootDoc.canWrite()) return@withContext null

            val lang = CodeLanguage.fromDisplayName(category)
            val ext = lang.extension
            val sanitizedBase = title.replace("[^a-zA-Z0-9._\\u4e00-\\u9fa5-]".toRegex(), "_").trim('_').ifBlank { "snippet" }
            val targetFileName = if (sanitizedBase.endsWith(".$ext", ignoreCase = true)) sanitizedBase else "$sanitizedBase.$ext"

            // 1. 幂等探测：检查是否已存在同名文件
            val existingDoc = rootDoc.findFile(targetFileName)
            if (existingDoc != null && existingDoc.isFile) {
                // 读取已存在文件内容对比
                val existingContent = readFileContent(existingDoc.uri, maxBytes = 512 * 1024)
                if (existingContent == content) {
                    // 内容完全一致，直接幂等复用已有物理文件
                    return@withContext Pair(existingDoc.uri.toString(), existingDoc.name ?: targetFileName)
                } else {
                    // 内容不同，原位覆写更新该文件
                    context.contentResolver.openOutputStream(existingDoc.uri, "wt")?.use { outputStream ->
                        outputStream.write(content.toByteArray(Charsets.UTF_8))
                        outputStream.flush()
                    }
                    return@withContext Pair(existingDoc.uri.toString(), existingDoc.name ?: targetFileName)
                }
            }

            // 2. 文件不存在，创建新物理文件（带双重扩展名防追加防御）
            val mimeType = if (ext.equals("txt", ignoreCase = true)) "text/plain" else "application/octet-stream"
            val newFileDoc = rootDoc.createFile(mimeType, targetFileName) ?: return@withContext null

            val createdName = newFileDoc.name ?: targetFileName
            val finalFileName = if (createdName.endsWith(".$ext.txt", ignoreCase = true)) {
                if (newFileDoc.renameTo(targetFileName)) targetFileName else createdName
            } else {
                createdName
            }

            context.contentResolver.openOutputStream(newFileDoc.uri, "wt")?.use { outputStream ->
                outputStream.write(content.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }

            Pair(newFileDoc.uri.toString(), finalFileName)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 更新已存在于本地磁盘的代码文件内容
     */
    suspend fun updateSnippetFile(
        fileUriString: String,
        content: String
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val fileUri = Uri.parse(fileUriString)
            context.contentResolver.openOutputStream(fileUri, "wt")?.use { outputStream ->
                outputStream.write(content.toByteArray(Charsets.UTF_8))
                outputStream.flush()
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * 重命名已存在于手机本地磁盘的文件（全面保障标题修改与物理文件名双向一致性）
     *
     * 针对 Android SAF（Storage Access Framework）深度适配：
     * 1. 优先调用 DocumentsContract.renameDocument 原位重命名，零 I/O 成本秒级完成；
     * 2. 若当前存储提供者不支持原位重命名，优雅降级为创建新文件 + 流式转移内容 + 删除旧文件；
     * 3. 自动规避同名文件覆盖，进行智能索引递增（如 note_1.md）；
     * 4. 自动防御并移除某些定制 ROM 强制追加的 .txt 双后缀。
     *
     * @return 成功返回 Pair(newUriString, newFileName)，失败返回 null
     */
    suspend fun renameSnippetFile(
        treeUriString: String?,
        fileUriString: String,
        currentFileName: String?,
        newTitle: String,
        category: String
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val lang = CodeLanguage.fromDisplayName(category)
            val ext = lang.extension
            val sanitizedBase = newTitle.replace("[^a-zA-Z0-9._\\u4e00-\\u9fa5-]".toRegex(), "_").trim('_').ifBlank { "snippet" }
            val targetFileName = if (sanitizedBase.endsWith(".$ext", ignoreCase = true)) sanitizedBase else "$sanitizedBase.$ext"

            // 若文件名完全一致，直接幂等返回
            if (!currentFileName.isNullOrBlank() && currentFileName.equals(targetFileName, ignoreCase = true)) {
                return@withContext Pair(fileUriString, currentFileName)
            }

            val fileUri = Uri.parse(fileUriString)
            var targetDoc: DocumentFile? = null
            var rootDoc: DocumentFile? = null

            if (!treeUriString.isNullOrBlank()) {
                rootDoc = DocumentFile.fromTreeUri(context, Uri.parse(treeUriString))
                if (rootDoc != null && !currentFileName.isNullOrBlank()) {
                    targetDoc = rootDoc.findFile(currentFileName)
                }
            }

            if (targetDoc == null) {
                targetDoc = DocumentFile.fromSingleUri(context, fileUri)
            }

            // 计算防重名安全文件名
            var safeFileName = targetFileName
            if (rootDoc != null) {
                var counter = 1
                val nameWithoutExt = if (sanitizedBase.endsWith(".$ext", ignoreCase = true)) sanitizedBase.removeSuffix(".$ext") else sanitizedBase
                var existingConflict = rootDoc.findFile(safeFileName)
                while (existingConflict != null && existingConflict.uri != fileUri) {
                    safeFileName = "${nameWithoutExt}_$counter.$ext"
                    counter++
                    existingConflict = rootDoc.findFile(safeFileName)
                }
            }

            // 策略 1: 优先尝试系统原生 DocumentsContract.renameDocument
            try {
                val renamedUri = android.provider.DocumentsContract.renameDocument(
                    context.contentResolver,
                    fileUri,
                    safeFileName
                )
                if (renamedUri != null) {
                    val finalDoc = DocumentFile.fromSingleUri(context, renamedUri)
                    val finalName = finalDoc?.name ?: safeFileName
                    return@withContext Pair(renamedUri.toString(), finalName)
                }
            } catch (e: Exception) {
                // 部分 provider 不支持原位 rename 会抛出异常，继续降级
            }

            // 策略 2: DocumentFile.renameTo 尝试
            if (targetDoc != null && targetDoc.exists()) {
                val renamed = targetDoc.renameTo(safeFileName)
                if (renamed) {
                    val finalName = targetDoc.name ?: safeFileName
                    return@withContext Pair(targetDoc.uri.toString(), finalName)
                }
            }

            // 策略 3: 若原位重命名受限，在根目录下创建新文件迁移内容并删除旧文件，保障 100% 重命名成功
            if (rootDoc != null && rootDoc.canWrite() && targetDoc != null && targetDoc.exists()) {
                val existingContent = readFileContent(fileUri, maxBytes = 10 * 1024 * 1024)
                val mimeType = if (ext.equals("txt", ignoreCase = true)) "text/plain" else "application/octet-stream"
                val newDoc = rootDoc.createFile(mimeType, safeFileName)
                if (newDoc != null) {
                    val createdName = newDoc.name ?: safeFileName
                    val finalFileName = if (createdName.endsWith(".$ext.txt", ignoreCase = true)) {
                        if (newDoc.renameTo(safeFileName)) safeFileName else createdName
                    } else {
                        createdName
                    }

                    context.contentResolver.openOutputStream(newDoc.uri, "wt")?.use { out ->
                        out.write(existingContent.toByteArray(Charsets.UTF_8))
                        out.flush()
                    }

                    // 删除旧文件
                    try {
                        targetDoc.delete()
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }

                    return@withContext Pair(newDoc.uri.toString(), finalFileName)
                }
            }

            null
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * 删除本地磁盘中的代码文件
     */
    suspend fun deleteSnippetFile(fileUriString: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val fileUri = Uri.parse(fileUriString)
            val doc = DocumentFile.fromSingleUri(context, fileUri)
            doc?.delete() ?: false
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    /**
     * 扫描本地目录下的代码文件并解析其基础信息
     */
    suspend fun scanLocalDirectory(treeUriString: String): List<LocalFolderScanResult> = withContext(Dispatchers.IO) {
        val results = mutableListOf<LocalFolderScanResult>()
        try {
            val treeUri = Uri.parse(treeUriString)
            val rootDoc = DocumentFile.fromTreeUri(context, treeUri) ?: return@withContext emptyList()
            val files = rootDoc.listFiles()

            // 扩展名到语言映射表
            val extMap = mapOf(
                "kt" to "Kotlin",
                "java" to "Java",
                "py" to "Python",
                "js" to "JavaScript",
                "ts" to "TypeScript",
                "html" to "HTML",
                "css" to "CSS",
                "json" to "JSON",
                "sql" to "SQL",
                "md" to "Markdown",
                "sh" to "Shell",
                "txt" to "Markdown"
            )

            for (file in files) {
                if (file.isFile && file.name != null) {
                    val name = file.name ?: continue
                    val ext = name.substringAfterLast('.', "").lowercase()
                    val category = extMap[ext] ?: continue // 仅导入支持的代码语言类型文件

                    // 读取文件文本内容 (上限 256KB 保护，防止巨型文件阻碍主线程)
                    val content = readFileContent(file.uri, maxBytes = 256 * 1024)
                    val title = name.substringBeforeLast('.')

                    results.add(
                        LocalFolderScanResult(
                            title = title,
                            category = category,
                            content = content,
                            fileName = name,
                            fileUriString = file.uri.toString(),
                            lastModified = file.lastModified()
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        results
    }

    private fun readFileContent(fileUri: Uri, maxBytes: Int): String {
        return try {
            context.contentResolver.openInputStream(fileUri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                    val sb = StringBuilder()
                    var bytesRead = 0
                    var line = reader.readLine()
                    while (line != null && bytesRead < maxBytes) {
                        sb.append(line).append("\n")
                        bytesRead += line.toByteArray(Charsets.UTF_8).size
                        line = reader.readLine()
                    }
                    sb.toString().trimEnd()
                }
            } ?: ""
        } catch (e: Exception) {
            ""
        }
    }
}
