package com.aistudio.snippetstudio.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.aistudio.snippetstudio.data.model.SnippetEntity
import kotlinx.coroutines.flow.Flow

/**
 * =========================================================================================
 * 架构分层：本地数据持久层 (Local Data Layer)
 * 模块定位：代码片段数据访问对象 (Room Data Access Object - DAO)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 什么是 Room DAO？
 *    - DAO 是应用程序访问底层 SQLite 数据库的纯接口抽象。在编译阶段，Room 注解处理器（KSP）
 *      会为该接口自动生成具体的实现类（`SnippetDao_Impl.java`）。
 * 2. 响应式推流 (`Flow<T>`) vs 一次性挂起函数 (`suspend fun`)：
 *    - 返回 `Flow<List<SnippetEntity>>` 的方法（如 [getAllSnippets]）：
 *      利用 SQLite Table Observer 机制，建立一条常驻的响应式数据流管道。一旦有任何地方执行了插入、
 *      更新或删除操作，Room 会自动在后台线程重新运行查询，并将最新快照发射（emit）给下游 ViewModel，
 *      UI 层无需手动写 `refresh()`，天然实现双向数据同频响应。
 *    - 标注 `suspend` 的方法（如 [getSnippetById]、[insertSnippet]）：
 *      用于在 Kotlin 协程中执行一次性的 CRUD 任务，由 Room 自动调度至后台 IO 线程池执行，
 *      绝对不会阻塞 Android 主线程（Main Thread / UI Thread），保障 120Hz 流畅不掉帧。
 * 3. 高并发无锁原子 SQL 设计：
 *    - 例如 [toggleStar] 使用 `CASE WHEN is_starred = 1 THEN 0 ELSE 1 END` 纯 SQL 行级翻转，
 *      彻底杜绝了传统的「先 SELECT 读取 -> 内存取反 -> UPDATE 写回」导致的并发竞争覆盖（Race Condition）。
 * =========================================================================================
 */
@Dao
interface SnippetDao {

    /**
     * 响应式观察全量代码片段列表（按修改时间倒序排列，最新修改居首）
     *
     * @return 持续发射最新数据快照的冷流 [Flow]
     */
    @Query("SELECT * FROM snippets ORDER BY updated_at DESC")
    fun getAllSnippets(): Flow<List<SnippetEntity>>

    /**
     * 根据主键 ID 单次查询指定代码片段详情
     *
     * @param id 目标记录唯一自增 ID
     * @return 匹配的 [SnippetEntity]，不存在则返回 null
     */
    @Query("SELECT * FROM snippets WHERE id = :id LIMIT 1")
    suspend fun getSnippetById(id: Long): SnippetEntity?

    /**
     * 响应式观察已加星收藏的代码片段列表
     */
    @Query("SELECT * FROM snippets WHERE is_starred = 1 ORDER BY updated_at DESC")
    fun getStarredSnippets(): Flow<List<SnippetEntity>>

    /**
     * 响应式根据编程语言分类（如 "Kotlin", "Markdown"）过滤代码片段
     *
     * @param category 语言分类标识名
     */
    @Query("SELECT * FROM snippets WHERE category = :category ORDER BY updated_at DESC")
    fun getSnippetsByCategory(category: String): Flow<List<SnippetEntity>>

    /**
     * 多字段全文模糊检索（匹配标题、代码正文或标签）
     *
     * @param query 搜索关键词
     */
    @Query("SELECT * FROM snippets WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' ORDER BY updated_at DESC")
    fun searchSnippets(query: String): Flow<List<SnippetEntity>>

    /**
     * 实时统计代码库总量计数
     */
    @Query("SELECT COUNT(*) FROM snippets")
    fun getTotalCount(): Flow<Int>

    /**
     * 实时统计已收藏代码片段数量
     */
    @Query("SELECT COUNT(*) FROM snippets WHERE is_starred = 1")
    fun getStarredCount(): Flow<Int>

    /**
     * 实时获取当前代码库中已存在的所有非重复语言分类列表
     */
    @Query("SELECT DISTINCT category FROM snippets")
    fun getAllCategories(): Flow<List<String>>

    /**
     * 插入单个代码片段记录
     *
     * @param snippet 待插入实体（若主键已存在，采用 REPLACE 策略覆盖）
     * @return 新记录生成的自增行 ID
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippet(snippet: SnippetEntity): Long

    /**
     * 批量插入代码片段（常用于数据导入与批量云端拉取落盘）
     *
     * @param snippets 实体列表
     * @return 对应生成的行 ID 列表
     */
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(snippets: List<SnippetEntity>): List<Long>

    /**
     * 更新单个代码片段记录
     *
     * @param snippet 包含最新字段与有效 ID 的实体
     */
    @Update
    suspend fun updateSnippet(snippet: SnippetEntity)

    /**
     * 批量更新代码片段记录
     */
    @Update
    suspend fun updateSnippets(snippets: List<SnippetEntity>)

    /**
     * 删除单个代码片段实体
     */
    @Delete
    suspend fun deleteSnippet(snippet: SnippetEntity)

    /**
     * 根据主键 ID 精确物理删除单个代码片段
     *
     * @param id 目标记录 ID
     */
    @Query("DELETE FROM snippets WHERE id = :id")
    suspend fun deleteSnippetById(id: Long)

    /**
     * 原子翻转指定代码片段的收藏状态（加星/取消加星）
     *
     * 【原子无竞态设计】：
     * 直接在 SQLite 引擎层利用条件表达式原地切换，避免线程间数据读写不同步问题。
     *
     * @param id 目标记录 ID
     */
    @Query("UPDATE snippets SET is_starred = CASE WHEN is_starred = 1 THEN 0 ELSE 1 END WHERE id = :id")
    suspend fun toggleStar(id: Long)

    /**
     * 清空整张 snippets 表（常用于用户主动重置或离线恢复）
     */
    @Query("DELETE FROM snippets")
    suspend fun deleteAllSnippets()

    /**
     * 根据 Android SAF 物理文件 Uri 反向查找对应的代码实体
     *
     * @param uri DocumentFile 树状 Uri 字符串
     */
    @Query("SELECT * FROM snippets WHERE local_file_uri = :uri LIMIT 1")
    suspend fun getSnippetByLocalUri(uri: String): SnippetEntity?

    /**
     * 物理清理所有标记为来自外部本地磁盘挂载目录（LOCAL_DISK）的代码片段
     */
    @Query("DELETE FROM snippets WHERE storage_source = 'LOCAL_DISK'")
    suspend fun deleteLocalDiskSnippets()

    /**
     * 一次性获取全量代码片段列表（非响应式流，供后台同步与全量导出使用）
     */
    @Query("SELECT * FROM snippets")
    suspend fun getAllSnippetsList(): List<SnippetEntity>

    /**
     * 响应式获取当前系统中已存在的所有非空相对文件夹路径列表（字典升序）
     */
    @Query("SELECT DISTINCT folder_path FROM snippets WHERE folder_path != '' ORDER BY folder_path ASC")
    fun getAllFolderPaths(): Flow<List<String>>

    /**
     * 响应式查询指定文件夹下的所有代码片段
     *
     * @param folderPath 相对文件夹路径（空字符串表示根目录）
     */
    @Query("SELECT * FROM snippets WHERE folder_path = :folderPath ORDER BY updated_at DESC")
    fun getSnippetsByFolder(folderPath: String): Flow<List<SnippetEntity>>

    /**
     * 将单个代码片段迁移归档至新文件夹
     *
     * @param id 目标代码片段 ID
     * @param newFolder 目标新文件夹路径
     * @param updatedAt 变更时间戳
     */
    @Query("UPDATE snippets SET folder_path = :newFolder, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateSnippetFolder(id: Long, newFolder: String, updatedAt: Long = System.currentTimeMillis())

    /**
     * 批量重命名整个文件夹（级联更新其下所有归档代码片段的路径）
     *
     * @param oldFolder 原文件夹名称/路径
     * @param newFolder 目标新文件夹名称/路径
     * @param updatedAt 变更时间戳
     */
    @Query("UPDATE snippets SET folder_path = :newFolder, updated_at = :updatedAt WHERE folder_path = :oldFolder")
    suspend fun renameFolderPath(oldFolder: String, newFolder: String, updatedAt: Long = System.currentTimeMillis())

    /**
     * 解除指定文件夹内所有代码片段的目录绑定（批量移至根目录未分类区）
     *
     * @param folder 待解绑文件夹
     * @param updatedAt 变更时间戳
     */
    @Query("UPDATE snippets SET folder_path = '', updated_at = :updatedAt WHERE folder_path = :folder")
    suspend fun clearFolderAssociation(folder: String, updatedAt: Long = System.currentTimeMillis())

    /**
     * 物理级联删除指定文件夹下的所有代码片段
     *
     * @param folder 待删除文件夹路径
     */
    @Query("DELETE FROM snippets WHERE folder_path = :folder")
    suspend fun deleteSnippetsByFolder(folder: String)
}
