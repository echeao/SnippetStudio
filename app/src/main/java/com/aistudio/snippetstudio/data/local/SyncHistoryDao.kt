package com.aistudio.snippetstudio.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.aistudio.snippetstudio.data.model.SyncHistoryEntity
import kotlinx.coroutines.flow.Flow

/**
 * =========================================================================================
 * 架构分层：本地数据持久层 (Local Data Layer)
 * 模块定位：同步审计日志数据访问接口 (Sync History DAO)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 移动端审计日志的容量控制（Cap Limit）：
 *    - 同步日志如果无限追加，会造成 SQLite 数据库文件无序增长。
 *    - 通过 `LIMIT 30` 确保 UI 仅拉取最近的 30 次同步记录，避免过大的列表内存占用。
 * =========================================================================================
 */
@Dao
interface SyncHistoryDao {

    /**
     * 响应式监听最近的同步历史记录（按时间戳降序排列，最多返回最近 30 条）
     */
    @Query("SELECT * FROM sync_history ORDER BY timestamp DESC LIMIT 30")
    fun getRecentHistory(): Flow<List<SyncHistoryEntity>>

    /**
     * 插入一条新的同步记录
     *
     * @param history 待记录的同步实体
     * @return 新增记录生成的主键 ID
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(history: SyncHistoryEntity): Long

    /**
     * 清空全部同步日志历史
     */
    @Query("DELETE FROM sync_history")
    suspend fun clearHistory()
}
