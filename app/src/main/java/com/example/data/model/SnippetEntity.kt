package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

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
    val lineCount: Int
        get() = content.split("\n").size

    val byteCount: Int
        get() = content.toByteArray(Charsets.UTF_8).size

    val characterCount: Int
        get() = content.length

    val safeGitFileName: String
        get() {
            val base = (if (gitFileName.isNullOrBlank()) title else gitFileName)
                .replace("[^a-zA-Z0-9._-]".toRegex(), "_")
                .trim('_')
            val lang = CodeLanguage.fromDisplayName(category)
            val ext = lang.extension
            return if (base.endsWith(".$ext", ignoreCase = true)) {
                base
            } else {
                "${if (base.isEmpty()) "snippet_${id}" else base}.$ext"
            }
        }
}
