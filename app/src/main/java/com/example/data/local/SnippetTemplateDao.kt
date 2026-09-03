package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.SnippetTemplateEntity
import kotlinx.coroutines.flow.Flow

/**
 * 快捷代码模板数据访问接口 (DAO)
 *
 * 提供模板的新增、编辑、删除、批量插入及响应式 Flow 查询能力。
 */
@Dao
interface SnippetTemplateDao {

    /**
     * 查询所有快捷模板，优先按自定义排序权重升序，权重相同按创建时间升序
     */
    @Query("SELECT * FROM snippet_templates ORDER BY sort_order ASC, created_at ASC")
    fun getAllTemplates(): Flow<List<SnippetTemplateEntity>>

    /**
     * 根据主键 ID 查询单个模板
     */
    @Query("SELECT * FROM snippet_templates WHERE id = :id LIMIT 1")
    suspend fun getTemplateById(id: Long): SnippetTemplateEntity?

    /**
     * 插入单个模板
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: SnippetTemplateEntity): Long

    /**
     * 批量插入模板列表
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<SnippetTemplateEntity>): List<Long>

    /**
     * 更新已有模板
     */
    @Update
    suspend fun updateTemplate(template: SnippetTemplateEntity)

    /**
     * 删除指定模板
     */
    @Delete
    suspend fun deleteTemplate(template: SnippetTemplateEntity)

    /**
     * 根据主键 ID 删除模板
     */
    @Query("DELETE FROM snippet_templates WHERE id = :id")
    suspend fun deleteTemplateById(id: Long)

    /**
     * 清空所有模板（主要用于恢复出厂初始预设）
     */
    @Query("DELETE FROM snippet_templates")
    suspend fun deleteAllTemplates()

    /**
     * 响应式统计模板总数
     */
    @Query("SELECT COUNT(*) FROM snippet_templates")
    fun getTemplatesCount(): Flow<Int>

    /**
     * 挂起一次性获取模板静态列表（供数据同步与检查使用）
     */
    @Query("SELECT * FROM snippet_templates ORDER BY sort_order ASC, created_at ASC")
    suspend fun getAllTemplatesList(): List<SnippetTemplateEntity>
}
