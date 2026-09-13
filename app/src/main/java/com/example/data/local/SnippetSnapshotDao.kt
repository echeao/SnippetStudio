package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.data.model.SnippetSnapshotEntity
import kotlinx.coroutines.flow.Flow

/**
 * 代码片段快照数据访问接口 (SnippetSnapshotDao)
 * 严格管理每个代码片段最多保留 2 次快照版本。
 */
@Dao
interface SnippetSnapshotDao {

    /**
     * 响应式监听指定代码片段的最近快照列表（按保存时间降序排列，最多 2 条）
     */
    @Query("SELECT * FROM snippet_snapshots WHERE snippet_id = :snippetId ORDER BY saved_at DESC LIMIT 2")
    fun getSnapshotsForSnippet(snippetId: Long): Flow<List<SnippetSnapshotEntity>>

    /**
     * 一次性同步获取指定代码片段的快照列表
     */
    @Query("SELECT * FROM snippet_snapshots WHERE snippet_id = :snippetId ORDER BY saved_at DESC LIMIT 2")
    suspend fun getSnapshotsList(snippetId: Long): List<SnippetSnapshotEntity>

    /**
     * 插入一条新的快照记录
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: SnippetSnapshotEntity): Long

    /**
     * 清理超过 2 条的历史快照，确保每个片段永远只存最新的 2 次备份
     */
    @Query("""
        DELETE FROM snippet_snapshots 
        WHERE snippet_id = :snippetId 
          AND id NOT IN (
            SELECT id FROM snippet_snapshots 
            WHERE snippet_id = :snippetId 
            ORDER BY saved_at DESC LIMIT 2
          )
    """)
    suspend fun trimOldSnapshots(snippetId: Long)

    /**
     * 事务操作：插入新快照并立即执行滚动淘汰，确保始终保持最多 2 次
     */
    @Transaction
    suspend fun recordSnapshot(snapshot: SnippetSnapshotEntity): Long {
        val insertedId = insert(snapshot)
        trimOldSnapshots(snapshot.snippetId)
        return insertedId
    }

    /**
     * 当代码片段被物理删除时，联动清空其关联的所有历史快照
     */
    @Query("DELETE FROM snippet_snapshots WHERE snippet_id = :snippetId")
    suspend fun deleteSnapshotsForSnippet(snippetId: Long)
}
