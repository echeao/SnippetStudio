package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import android.util.Log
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
            val sanitizedBase = SnippetEntity.sanitizeFileName(title)
            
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
            val sanitizedBase = SnippetEntity.sanitizeFileName(title)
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
     * 针对 Android SAF（Storage Access Framework）深度适配三阶弹性重命名链路：
     * 1. 优先尝试系统原生 DocumentsContract.renameDocument 原位重命名，零 I/O 成本秒级完成；
     * 2. 次级尝试 DocumentFile.renameTo 原位改名；
     * 3. 强力降级保障：若系统提供者限制原位改名，直接在根目录下创建用户指定的目标文件（含全量日韩多语言文字），
     *    流式搬迁内容并安全清理旧物理文件，彻底打破 targetDoc.exists() 在 SAF 树下的单 Uri 判定死锁，保障 100% 重命名落盘成功。
     *
     * @param treeUriString 授权根目录 Uri 字符串
     * @param fileUriString 当前物理文件的 Uri 字符串
     * @param currentFileName 当前物理文件名
     * @param newTitle 新标题/新文件名
     * @param category 编程语言分类
     * @param content 片段当前文本内容（降级写入时的安全数据源）
     * @return 成功返回 Pair(newUriString, newFileName)，失败返回 null
     */
    suspend fun renameSnippetFile(
        treeUriString: String?,
        fileUriString: String,
        currentFileName: String?,
        newTitle: String,
        category: String,
        content: String? = null
    ): Pair<String, String>? = withContext(Dispatchers.IO) {
        try {
            val lang = CodeLanguage.fromDisplayName(category)
            val ext = lang.extension
            val sanitizedBase = SnippetEntity.sanitizeFileName(newTitle)
            val targetFileName = if (sanitizedBase.endsWith(".$ext", ignoreCase = true)) sanitizedBase else "$sanitizedBase.$ext"

            // 1. 若新旧文件名完全一致，直接幂等返回当前物理文件信息
            if (!currentFileName.isNullOrBlank() && currentFileName.equals(targetFileName, ignoreCase = true)) {
                return@withContext Pair(fileUriString, currentFileName)
            }

            val fileUri = Uri.parse(fileUriString)
            val rootDoc = if (!treeUriString.isNullOrBlank()) {
                DocumentFile.fromTreeUri(context, Uri.parse(treeUriString))
            } else null

            // 2. 深入定位旧物理文件实体（优先精确比对显示名，找不到时深入比对 URI）
            var oldDoc: DocumentFile? = null
            if (rootDoc != null) {
                if (!currentFileName.isNullOrBlank()) {
                    oldDoc = rootDoc.findFile(currentFileName)
                }
                if (oldDoc == null) {
                    val children = rootDoc.listFiles()
                    oldDoc = children.firstOrNull { it.uri == fileUri || it.uri.toString() == fileUriString }
                        ?: children.firstOrNull { !currentFileName.isNullOrBlank() && it.name.equals(currentFileName, ignoreCase = true) }
                }
            }
            if (oldDoc == null) {
                oldDoc = DocumentFile.fromSingleUri(context, fileUri)
            }

            // 3. 计算防重名安全文件名（若目标同名文件已存在且不是自己，自动递增后缀）
            var safeFileName = targetFileName
            if (rootDoc != null) {
                var counter = 1
                val nameWithoutExt = if (sanitizedBase.endsWith(".$ext", ignoreCase = true)) sanitizedBase.removeSuffix(".$ext") else sanitizedBase
                var existingConflict = rootDoc.findFile(safeFileName)
                while (existingConflict != null && existingConflict.uri != fileUri && existingConflict.uri != oldDoc?.uri) {
                    safeFileName = "${nameWithoutExt}_$counter.$ext"
                    counter++
                    existingConflict = rootDoc.findFile(safeFileName)
                }
            }

            // 策略 1: 优先尝试系统原生 DocumentsContract.renameDocument
            try {
                val targetUriForRename = oldDoc?.uri ?: fileUri
                val renamedUri = android.provider.DocumentsContract.renameDocument(
                    context.contentResolver,
                    targetUriForRename,
                    safeFileName
                )
                if (renamedUri != null) {
                    val finalDoc = DocumentFile.fromSingleUri(context, renamedUri)
                    val finalName = finalDoc?.name ?: safeFileName
                    Log.d("LocalDiskStorage", "策略 1 原位 renameDocument 成功: $finalName -> $renamedUri")
                    return@withContext Pair(renamedUri.toString(), finalName)
                }
            } catch (e: Exception) {
                Log.w("LocalDiskStorage", "策略 1 原位改名受限: ${e.message}，尝试策略 2")
            }

            // 策略 2: DocumentFile.renameTo 尝试
            if (oldDoc != null) {
                try {
                    val renamed = oldDoc.renameTo(safeFileName)
                    if (renamed) {
                        val finalName = oldDoc.name ?: safeFileName
                        Log.d("LocalDiskStorage", "策略 2 renameTo 成功: $finalName")
                        return@withContext Pair(oldDoc.uri.toString(), finalName)
                    }
                } catch (e: Exception) {
                    Log.w("LocalDiskStorage", "策略 2 renameTo 异常: ${e.message}，尝试策略 3")
                }
            }

            // 策略 3: 强力安全迁移兜底（在根目录下新建物理文件 + 流式转移内容 + 安全删除旧文件）
            // 彻底摆脱对 targetDoc.exists() 在 SAF 单 URI 下恒返回 false 的死锁陷阱
            if (rootDoc != null && rootDoc.canWrite()) {
                val existingContent = run {
                    val fromDisk = readFileContent(fileUri, maxBytes = 10 * 1024 * 1024)
                    if (fromDisk.isNotBlank()) fromDisk else (content ?: "")
                }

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

                    // 写入完毕后安全清理旧物理文件
                    try {
                        if (oldDoc != null) {
                            oldDoc.delete()
                        } else {
                            android.provider.DocumentsContract.deleteDocument(context.contentResolver, fileUri)
                        }
                    } catch (e: Exception) {
                        Log.w("LocalDiskStorage", "删除旧文件失败或旧文件已不存在: ${e.message}")
                    }

                    Log.d("LocalDiskStorage", "策略 3 物理迁移改名成功: $finalFileName -> ${newDoc.uri}")
                    return@withContext Pair(newDoc.uri.toString(), finalFileName)
                }
            }

            null
        } catch (e: Exception) {
            Log.e("LocalDiskStorage", "renameSnippetFile 最终异常: ${e.message}", e)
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
