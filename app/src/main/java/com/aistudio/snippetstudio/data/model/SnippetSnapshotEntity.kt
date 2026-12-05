package com.aistudio.snippetstudio.data.model

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * 代码片段轻量本地历史快照实体 (SnippetSnapshotEntity)
 * 专为“本地时光机”与“防意外覆盖”设计：
 * 单个代码片段严格保留最新的 2 次物理快照，超出自动滚动淘汰，极度节省存储。
 */
@Immutable
@Entity(
    tableName = "snippet_snapshots",
    indices = [
        Index(value = ["snippet_id"])
    ]
)
data class SnippetSnapshotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    @ColumnInfo(name = "snippet_id")
    val snippetId: Long,

    val title: String,

    val content: String,

    @ColumnInfo(name = "saved_at")
    val savedAt: Long = System.currentTimeMillis(),

    val reason: String = "编辑退出自动备份" // 触发原因，例如“编辑退出自动备份”、“同步前远端更新保护”、“冲突裁决安全副本”
)
