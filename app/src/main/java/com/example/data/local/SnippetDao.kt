package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.SnippetEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SnippetDao {
    @Query("SELECT * FROM snippets ORDER BY updated_at DESC")
    fun getAllSnippets(): Flow<List<SnippetEntity>>

    @Query("SELECT * FROM snippets WHERE id = :id LIMIT 1")
    suspend fun getSnippetById(id: Long): SnippetEntity?

    @Query("SELECT * FROM snippets WHERE is_starred = 1 ORDER BY updated_at DESC")
    fun getStarredSnippets(): Flow<List<SnippetEntity>>

    @Query("SELECT * FROM snippets WHERE category = :category ORDER BY updated_at DESC")
    fun getSnippetsByCategory(category: String): Flow<List<SnippetEntity>>

    @Query("SELECT * FROM snippets WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' ORDER BY updated_at DESC")
    fun searchSnippets(query: String): Flow<List<SnippetEntity>>

    @Query("SELECT COUNT(*) FROM snippets")
    fun getTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM snippets WHERE is_starred = 1")
    fun getStarredCount(): Flow<Int>

    @Query("SELECT DISTINCT category FROM snippets")
    fun getAllCategories(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnippet(snippet: SnippetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(snippets: List<SnippetEntity>): List<Long>

    @Update
    suspend fun updateSnippet(snippet: SnippetEntity)

    @Update
    suspend fun updateSnippets(snippets: List<SnippetEntity>)

    @Delete
    suspend fun deleteSnippet(snippet: SnippetEntity)

    @Query("DELETE FROM snippets WHERE id = :id")
    suspend fun deleteSnippetById(id: Long)

    @Query("UPDATE snippets SET is_starred = CASE WHEN is_starred = 1 THEN 0 ELSE 1 END WHERE id = :id")
    suspend fun toggleStar(id: Long)

    @Query("DELETE FROM snippets")
    suspend fun deleteAllSnippets()

    @Query("SELECT * FROM snippets WHERE local_file_uri = :uri LIMIT 1")
    suspend fun getSnippetByLocalUri(uri: String): SnippetEntity?

    @Query("DELETE FROM snippets WHERE storage_source = 'LOCAL_DISK'")
    suspend fun deleteLocalDiskSnippets()

    @Query("SELECT * FROM snippets")
    suspend fun getAllSnippetsList(): List<SnippetEntity>

    @Query("SELECT DISTINCT folder_path FROM snippets WHERE folder_path != '' ORDER BY folder_path ASC")
    fun getAllFolderPaths(): Flow<List<String>>

    @Query("SELECT * FROM snippets WHERE folder_path = :folderPath ORDER BY updated_at DESC")
    fun getSnippetsByFolder(folderPath: String): Flow<List<SnippetEntity>>

    @Query("UPDATE snippets SET folder_path = :newFolder, updated_at = :updatedAt WHERE id = :id")
    suspend fun updateSnippetFolder(id: Long, newFolder: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE snippets SET folder_path = :newFolder, updated_at = :updatedAt WHERE folder_path = :oldFolder")
    suspend fun renameFolderPath(oldFolder: String, newFolder: String, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE snippets SET folder_path = '', updated_at = :updatedAt WHERE folder_path = :folder")
    suspend fun clearFolderAssociation(folder: String, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM snippets WHERE folder_path = :folder")
    suspend fun deleteSnippetsByFolder(folder: String)
}
