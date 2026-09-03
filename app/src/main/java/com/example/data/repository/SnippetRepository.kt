package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.GitPreferences
import com.example.data.local.LocalDiskStorageService
import com.example.data.local.SnippetDao
import com.example.data.local.SnippetTemplateDao
import com.example.data.local.SyncHistoryDao
import com.example.data.model.AppThemeMode
import com.example.data.model.CodeThemeType
import com.example.data.model.GitConfig
import com.example.data.model.GitTargetType
import com.example.data.model.SnippetEntity
import com.example.data.model.SnippetTemplateEntity
import com.example.data.model.SyncHistoryEntity
import com.example.data.remote.GitSyncService
import com.example.data.remote.SyncResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class SnippetRepository(
    private val snippetDao: SnippetDao,
    private val syncHistoryDao: SyncHistoryDao,
    private val templateDao: SnippetTemplateDao,
    private val gitPreferences: GitPreferences,
    private val localDiskStorageService: LocalDiskStorageService? = null,
    private val gitSyncService: GitSyncService = GitSyncService()
) {
    val allSnippets: Flow<List<SnippetEntity>> = snippetDao.getAllSnippets()
    val totalCount: Flow<Int> = snippetDao.getTotalCount()
    val starredCount: Flow<Int> = snippetDao.getStarredCount()
    val gitConfigFlow: Flow<GitConfig> = gitPreferences.gitConfigFlow
    val themeFlow: Flow<CodeThemeType> = gitPreferences.themeFlow
    val appThemeModeFlow: Flow<AppThemeMode> = gitPreferences.appThemeModeFlow
    val syncHistory: Flow<List<SyncHistoryEntity>> = syncHistoryDao.getRecentHistory()
    val allTemplates: Flow<List<SnippetTemplateEntity>> = templateDao.getAllTemplates()
    val isCompactViewFlow: Flow<Boolean> = gitPreferences.isCompactViewFlow
    val localFolderUriFlow: Flow<String?> = gitPreferences.localFolderUriFlow
    val localFolderNameFlow: Flow<String?> = gitPreferences.localFolderNameFlow
    val isLocalFolderEnabledFlow: Flow<Boolean> = gitPreferences.isLocalFolderEnabledFlow

    fun setCompactView(isCompact: Boolean) {
        gitPreferences.saveIsCompactView(isCompact)
    }

    /**
     * 保存选定的本地磁盘文件夹仓库
     */
    suspend fun setLocalFolderRepo(uriString: String, folderName: String) = withContext(Dispatchers.IO) {
        gitPreferences.saveLocalFolder(uriString, folderName)
        syncLocalFolderSnippets()
    }

    /**
     * 切换本地文件夹启用状态
     */
    fun setLocalFolderEnabled(enabled: Boolean) {
        gitPreferences.setLocalFolderEnabled(enabled)
    }

    /**
     * 解绑断开本地文件夹仓库
     */
    suspend fun clearLocalFolderRepo() = withContext(Dispatchers.IO) {
        val currentUri = gitPreferences.localFolderUriFlow.value
        if (currentUri != null && localDiskStorageService != null) {
            try {
                localDiskStorageService.releasePersistablePermissions(android.net.Uri.parse(currentUri))
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        gitPreferences.clearLocalFolder()
    }

    /**
     * 扫描本地磁盘文件夹并将新文件同步进代码库
     */
    suspend fun syncLocalFolderSnippets(): Int = withContext(Dispatchers.IO) {
        val uriStr = gitPreferences.localFolderUriFlow.value ?: return@withContext 0
        val service = localDiskStorageService ?: return@withContext 0
        val scanned = service.scanLocalDirectory(uriStr)

        var newImportCount = 0
        for (item in scanned) {
            val existing = snippetDao.getSnippetByLocalUri(item.fileUriString)
            if (existing == null) {
                val newSnippet = SnippetEntity(
                    title = item.title,
                    category = item.category,
                    content = item.content,
                    storageSource = "LOCAL_DISK",
                    localFileUri = item.fileUriString,
                    localFileName = item.fileName,
                    createdAt = item.lastModified,
                    updatedAt = item.lastModified
                )
                snippetDao.insertSnippet(newSnippet)
                newImportCount++
            } else if (existing.content != item.content) {
                // 本地磁盘外部被修改，同步回缓存
                val updatedSnippet = existing.copy(
                    content = item.content,
                    updatedAt = item.lastModified
                )
                snippetDao.updateSnippet(updatedSnippet)
            }
        }
        newImportCount
    }

    /**
     * 保存或更新代码模板
     */
    suspend fun saveTemplate(template: SnippetTemplateEntity): Long = withContext(Dispatchers.IO) {
        if (template.id == 0L) {
            templateDao.insertTemplate(template.copy(createdAt = System.currentTimeMillis()))
        } else {
            templateDao.updateTemplate(template)
            template.id
        }
    }

    /**
     * 删除指定的代码模板
     */
    suspend fun deleteTemplate(template: SnippetTemplateEntity) = withContext(Dispatchers.IO) {
        templateDao.deleteTemplate(template)
    }

    /**
     * 重置所有模板为出厂默认的 6 大主流语言预设
     */
    suspend fun resetDefaultTemplates() = withContext(Dispatchers.IO) {
        templateDao.deleteAllTemplates()
        templateDao.insertAll(AppDatabase.getDefaultPresetTemplates())
    }

    fun searchSnippets(query: String): Flow<List<SnippetEntity>> = snippetDao.searchSnippets(query)

    suspend fun getSnippetById(id: Long): SnippetEntity? = withContext(Dispatchers.IO) {
        snippetDao.getSnippetById(id)
    }

    suspend fun saveSnippet(snippet: SnippetEntity): Long = withContext(Dispatchers.IO) {
        val isLocalFolderEnabled = gitPreferences.isLocalFolderEnabledFlow.value
        val localFolderUri = gitPreferences.localFolderUriFlow.value

        var targetSnippet = snippet
        // 若当前启用了本地磁盘文件夹仓库，且服务可用
        if (isLocalFolderEnabled && !localFolderUri.isNullOrBlank() && localDiskStorageService != null) {
            if (targetSnippet.localFileUri.isNullOrBlank()) {
                // 新建磁盘文件
                val created = localDiskStorageService.createSnippetFile(
                    treeUriString = localFolderUri,
                    title = targetSnippet.title,
                    category = targetSnippet.category,
                    content = targetSnippet.content
                )
                if (created != null) {
                    targetSnippet = targetSnippet.copy(
                        storageSource = "LOCAL_DISK",
                        localFileUri = created.first,
                        localFileName = created.second
                    )
                }
            } else {
                // 更新现有磁盘文件
                localDiskStorageService.updateSnippetFile(
                    fileUriString = targetSnippet.localFileUri!!,
                    content = targetSnippet.content
                )
            }
        }

        val id = if (targetSnippet.id == 0L) {
            snippetDao.insertSnippet(targetSnippet.copy(createdAt = System.currentTimeMillis(), updatedAt = System.currentTimeMillis()))
        } else {
            snippetDao.updateSnippet(targetSnippet.copy(updatedAt = System.currentTimeMillis()))
            targetSnippet.id
        }

        val config = gitPreferences.gitConfigFlow.value
        if (config.autoSyncOnSave && config.isAuthenticated && config.token.isNotBlank()) {
            val freshSnippet = snippetDao.getSnippetById(id)
            if (freshSnippet != null) {
                syncSingleSnippet(freshSnippet)
            }
        }
        id
    }

    suspend fun deleteSnippet(snippet: SnippetEntity) = withContext(Dispatchers.IO) {
        if (snippet.storageSource == "LOCAL_DISK" && !snippet.localFileUri.isNullOrBlank() && localDiskStorageService != null) {
            try {
                localDiskStorageService.deleteSnippetFile(snippet.localFileUri)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        snippetDao.deleteSnippet(snippet)
    }

    suspend fun toggleStar(id: Long) = withContext(Dispatchers.IO) {
        snippetDao.toggleStar(id)
    }

    suspend fun updateGitConfig(config: GitConfig) = withContext(Dispatchers.IO) {
        gitPreferences.saveConfig(config)
    }

    suspend fun updateTheme(theme: CodeThemeType) = withContext(Dispatchers.IO) {
        gitPreferences.saveTheme(theme)
    }

    suspend fun updateAppThemeMode(mode: AppThemeMode) = withContext(Dispatchers.IO) {
        gitPreferences.saveAppThemeMode(mode)
    }

    suspend fun testGitConnection(token: String): Result<GitConfig> = withContext(Dispatchers.IO) {
        val result = gitSyncService.verifyToken(token)
        result.fold(
            onSuccess = { user ->
                val currentConfig = gitPreferences.gitConfigFlow.value
                val newConfig = currentConfig.copy(
                    token = token,
                    username = user.login,
                    avatarUrl = user.avatarUrl,
                    publicGistsCount = user.publicGists,
                    isAuthenticated = true
                )
                gitPreferences.saveConfig(newConfig)
                syncHistoryDao.insert(
                    SyncHistoryEntity(
                        action = "TEST_AUTH",
                        status = "SUCCESS",
                        message = "已连接 GitHub 用户 @${user.login} (${user.publicGists} Gists, ${user.publicRepos} Repos)"
                    )
                )
                Result.success(newConfig)
            },
            onFailure = { err ->
                syncHistoryDao.insert(
                    SyncHistoryEntity(
                        action = "TEST_AUTH",
                        status = "FAILED",
                        message = "认证失败: ${err.message}"
                    )
                )
                Result.failure(err)
            }
        )
    }

    suspend fun syncSingleSnippet(snippet: SnippetEntity): Result<SnippetEntity> = withContext(Dispatchers.IO) {
        val config = gitPreferences.gitConfigFlow.value
        val res = if (config.targetType == GitTargetType.GITHUB_GIST) {
            gitSyncService.pushSnippetToGist(snippet, config)
        } else {
            gitSyncService.pushSnippetToRepo(snippet, config)
        }

        res.fold(
            onSuccess = { updated ->
                snippetDao.updateSnippet(updated)
                Result.success(updated)
            },
            onFailure = { err ->
                val errorSnippet = snippet.copy(gitSyncStatus = "ERROR")
                snippetDao.updateSnippet(errorSnippet)
                Result.failure(err)
            }
        )
    }

    suspend fun syncAllSnippets(): SyncResult = withContext(Dispatchers.IO) {
        val config = gitPreferences.gitConfigFlow.value
        if (config.token.isBlank()) {
            val msg = "请先配置 GitHub Token 访问令牌"
            syncHistoryDao.insert(SyncHistoryEntity(action = "SYNC_ALL", status = "FAILED", message = msg))
            return@withContext SyncResult.Error(msg)
        }

        try {
            val localList = snippetDao.getAllSnippetsList()
            var pushSuccessCount = 0

            // 1. Push local snippets
            for (snippet in localList) {
                val pushRes = if (config.targetType == GitTargetType.GITHUB_GIST) {
                    gitSyncService.pushSnippetToGist(snippet, config)
                } else {
                    gitSyncService.pushSnippetToRepo(snippet, config)
                }
                pushRes.onSuccess { updated ->
                    snippetDao.updateSnippet(updated)
                    pushSuccessCount++
                }
            }

            // 2. Pull remote Gists if using Gist target
            var pulledCount = 0
            if (config.targetType == GitTargetType.GITHUB_GIST) {
                val pullRes = gitSyncService.pullRemoteGists(config, localList)
                pullRes.onSuccess { remoteList ->
                    for (remote in remoteList) {
                        snippetDao.insertSnippet(remote)
                        pulledCount++
                    }
                }
            }

            val updatedConfig = config.copy(lastSyncTime = System.currentTimeMillis())
            gitPreferences.saveConfig(updatedConfig)

            val summaryMsg = "同步成功: 上传 $pushSuccessCount 个片段, 拉取 $pulledCount 个片段"
            syncHistoryDao.insert(
                SyncHistoryEntity(
                    action = "SYNC_ALL",
                    status = "SUCCESS",
                    message = summaryMsg,
                    syncedCount = pushSuccessCount + pulledCount
                )
            )
            SyncResult.Success(summaryMsg, pushSuccessCount + pulledCount)
        } catch (e: Exception) {
            val errorMsg = "同步失败: ${e.localizedMessage ?: "未知错误"}"
            syncHistoryDao.insert(
                SyncHistoryEntity(
                    action = "SYNC_ALL",
                    status = "FAILED",
                    message = errorMsg
                )
            )
            SyncResult.Error(errorMsg)
        }
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        snippetDao.deleteAllSnippets()
        syncHistoryDao.clearHistory()
    }
}
