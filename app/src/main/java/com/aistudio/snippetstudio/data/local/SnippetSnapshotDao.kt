package com.aistudio.snippetstudio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.aistudio.snippetstudio.data.model.SnippetSnapshotEntity
import kotlinx.coroutines.flow.Flow

/**
 * =========================================================================================
 * 架构分层：本地数据持久层 (Local Data Layer)
 * 模块定位：代码片段轻量版本快照时光机 DAO (Snippet Snapshot DAO)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 移动端本地时光机设计（Time-Travel Rollback）：
 *    - 开发者在手机端快速编辑或同步外部变更时，存在误触覆盖代码的风险。
 *    - 为避免像完整 Git 那样无限增长膨胀占用手机存储空间，采用严格的**「LRU 滚动保留两代快照」**策略：
 *      即每个代码片段永远只保留最近的 2 次历史版本（当前版本的上一版本与上上版本）。
 * 2. Room 事务注解 (`@Transaction`)：
 *    - 当一个业务操作包含多条 SQL 语句时（例如先执行 [insert] 写入新快照，再执行 [trimOldSnapshots] 清除老旧数据），
 *      若中途遭遇断电或进程强杀，可能导致数据不一致。
 *    - 在 DAO 接口默认方法上标注 `@Transaction`，Room 会自动将其包裹在 SQLite 的
 *      `BEGIN TRANSACTION ... COMMIT` 原子事务块中，若任何一步抛出异常则自动整体回滚（ROLLBACK）。
 * =========================================================================================
 */
@Dao
interface SnippetSnapshotDao {

    /**
     * 响应式监听指定代码片段的最近快照列表（按保存时间降序排列，最多 2 条）
     *
     * @param snippetId 关联的代码片段主键 ID
     * @return 历史快照列表流 [Flow]
     */
    @Query("SELECT * FROM snippet_snapshots WHERE snippet_id = :snippetId ORDER BY saved_at DESC LIMIT 2")
    fun getSnapshotsForSnippet(snippetId: Long): Flow<List<SnippetSnapshotEntity>>

    /**
     * 一次性获取指定代码片段的快照列表（非响应式流）
     *
     * @param snippetId 关联的代码片段主键 ID
     */
    @Query("SELECT * FROM snippet_snapshots WHERE snippet_id = :snippetId ORDER BY saved_at DESC LIMIT 2")
    suspend fun getSnapshotsList(snippetId: Long): List<SnippetSnapshotEntity>

    /**
     * 插入一条新的快照记录
     *
     * @param snapshot 待保存的快照实体
     * @return 新增快照记录的主键 ID
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(snapshot: SnippetSnapshotEntity): Long

    /**
     * 子查询淘汰算法：清理超过 2 条的历史快照，确保每个片段永远只存最新的 2 次物理备份
     *
     * @param snippetId 关联的代码片段主键 ID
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
     * 复合原子事务：插入新快照并立即执行滚动淘汰，确保始终保持最多 2 次
     *
     * @param snapshot 待记录快照
     * @return 插入成功的主键 ID
     */
    @Transaction
    suspend fun recordSnapshot(snapshot: SnippetSnapshotEntity): Long {
        val insertedId = insert(snapshot)
        trimOldSnapshots(snapshot.snippetId)
        return insertedId
    }

    /**
     * 级联清理：当代码片段被物理删除时，联动清空其关联的所有历史快照
     *
     * @param snippetId 关联的代码片段主键 ID
     */
    @Query("DELETE FROM snippet_snapshots WHERE snippet_id = :snippetId")
    suspend fun deleteSnapshotsForSnippet(snippetId: Long)
}
