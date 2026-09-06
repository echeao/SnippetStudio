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
