package com.example.data.model

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Immutable
@Entity(tableName = "snippets")
data class SnippetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    val title: String,
    
    val category: String, // Language name (e.g. Markdown, JavaScript, Kotlin, etc.)
    
    val content: String,
    
    @ColumnInfo(name = "is_starred")
    val isStarred: Boolean = false,
    
    @ColumnInfo(name = "tags")
    val tags: String = "", // Comma separated tags
    
    @ColumnInfo(name = "git_sync_status")
    val gitSyncStatus: String = "LOCAL_ONLY", // "LOCAL_ONLY", "SYNCED", "MODIFIED", "ERROR"
    
    @ColumnInfo(name = "git_gist_id")
    val gitGistId: String? = null,
    
    @ColumnInfo(name = "git_file_name")
    val gitFileName: String? = null,
    
    @ColumnInfo(name = "git_html_url")
    val gitHtmlUrl: String? = null,
    
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    
    @ColumnInfo(name = "last_synced_at")
    val lastSyncedAt: Long? = null,

    @ColumnInfo(name = "storage_source")
    val storageSource: String = "INTERNAL", // "INTERNAL" 或 "LOCAL_DISK"

    @ColumnInfo(name = "local_file_uri")
    val localFileUri: String? = null,

    @ColumnInfo(name = "local_file_name")
    val localFileName: String? = null
) {
    /**
     * 高性能零堆分配行数统计：
     * 单趟扫描内容字符串中的换行符，避免每次滑动调用 split("\n") 产生大量临时 String 数组与对象垃圾
     */
    val lineCount: Int
        get() {
            if (content.isEmpty()) return 0
            var count = 1
            val len = content.length
            for (i in 0 until len) {
                if (content[i] == '\n') {
                    count++
                }
            }
            return count
        }

    /**
     * 高性能零堆分配 UTF-8 字节统计：
     * 基于 Unicode 码点范围单次数学累加计算，彻底避免 toByteArray() 分配完整堆数组
     */
    val byteCount: Int
        get() {
            val len = content.length
            if (len == 0) return 0
            var bytes = 0
            var i = 0
            while (i < len) {
                val c = content[i]
                when {
                    c.code <= 0x7F -> bytes += 1
                    c.code <= 0x7FF -> bytes += 2
                    Character.isHighSurrogate(c) -> {
                        bytes += 4
                        i++ // 代理对跳过后续低代理字符
                    }
                    else -> bytes += 3
                }
                i++
            }
            return bytes
        }

    val characterCount: Int
        get() = content.length

    val safeGitFileName: String
        get() {
            val base = (if (gitFileName.isNullOrBlank()) title else gitFileName)
                .replace(SAFE_FILENAME_REGEX, "_")
                .trim('_')
            val lang = CodeLanguage.fromDisplayName(category)
            val ext = lang.extension
            return if (base.endsWith(".$ext", ignoreCase = true)) {
                base
            } else {
                "${if (base.isEmpty()) "snippet_${id}" else base}.$ext"
            }
        }

    companion object {
        /**
         * 预编译静态文件名过滤正则，避免每次访问动态编译
         * 规范支持英文字母、数字、下划线、减号、点以及中文字符，避免纯中文标题被过滤清空导致退化为 snippet_${id}
         */
        private val SAFE_FILENAME_REGEX = Regex("[^a-zA-Z0-9._\\u4e00-\\u9fa5-]")
    }
}
