package com.aistudio.snippetstudio.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aistudio.snippetstudio.data.model.SnippetTemplateEntity
import kotlinx.coroutines.flow.Flow

/**
 * =========================================================================================
 * 架构分层：本地数据持久层 (Local Data Layer)
 * 模块定位：快捷代码模板数据访问接口 (Snippet Template DAO)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 模板体系设计：
 *    - 开发者在手机上键入完整代码脚手架非常繁琐，模板提供了一键预填样板（如协程管道、React Hook、SQL 迁移）。
 *    - 区分系统内置模板（[isPreset] = true）与用户自定义模板，内置模板在升级时支持幂等自愈。
 * 2. 排序设计：
 *    - `ORDER BY sort_order ASC, created_at ASC`：支持用户手动在面板中上下拖拽调整权重。
 * =========================================================================================
 */
@Dao
interface SnippetTemplateDao {

    /**
     * 响应式监听所有模板列表（按排序权重与创建时间升序排列）
     */
    @Query("SELECT * FROM snippet_templates ORDER BY sort_order ASC, created_at ASC")
    fun getAllTemplates(): Flow<List<SnippetTemplateEntity>>

    /**
     * 根据主键 ID 单次查询单个模板
     *
     * @param id 模板唯一自增 ID
     */
    @Query("SELECT * FROM snippet_templates WHERE id = :id LIMIT 1")
    suspend fun getTemplateById(id: Long): SnippetTemplateEntity?

    /**
     * 插入单个模板
     *
     * @param template 待插入实体
     * @return 新生成的行 ID
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTemplate(template: SnippetTemplateEntity): Long

    /**
     * 批量插入模板列表（常用于重置预设或从备份恢复）
     *
     * @param templates 模板集合
     * @return 生成的主键 ID 列表
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(templates: List<SnippetTemplateEntity>): List<Long>

    /**
     * 更新已有模板字段
     */
    @Update
    suspend fun updateTemplate(template: SnippetTemplateEntity)

    /**
     * 删除指定模板实体
     */
    @Delete
    suspend fun deleteTemplate(template: SnippetTemplateEntity)

    /**
     * 根据主键 ID 精确删除模板
     *
     * @param id 目标模板 ID
     */
    @Query("DELETE FROM snippet_templates WHERE id = :id")
    suspend fun deleteTemplateById(id: Long)

    /**
     * 清空所有模板（主要用于恢复出厂初始预设）
     */
    @Query("DELETE FROM snippet_templates")
    suspend fun deleteAllTemplates()

    /**
     * 响应式统计可用模板总数
     */
    @Query("SELECT COUNT(*) FROM snippet_templates")
    fun getTemplatesCount(): Flow<Int>

    /**
     * 一次性挂起查询模板静态列表（供数据去重与自愈初始化使用）
     */
    @Query("SELECT * FROM snippet_templates ORDER BY sort_order ASC, created_at ASC")
    suspend fun getAllTemplatesList(): List<SnippetTemplateEntity>
}
