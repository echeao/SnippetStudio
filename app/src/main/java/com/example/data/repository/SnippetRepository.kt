package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.GitPreferences
import com.example.data.local.LocalDiskStorageService
import com.example.data.local.SnippetDao
import com.example.data.local.SnippetTemplateDao
import com.example.data.local.SyncHistoryDao
import com.example.data.model.AppThemeMode
import com.example.data.model.CodeFontType
import com.example.data.model.CodeLanguage
import com.example.data.model.CodeThemeType
import com.example.data.model.FolderLayoutMode
import com.example.data.model.ModernFolderStyle
import com.example.data.model.GitConfig
import com.example.data.model.GitTargetType
import com.example.data.model.SnippetEntity
import com.example.data.model.SnippetTemplateEntity
import com.example.data.model.SyncHistoryEntity
import com.example.data.remote.GitSyncService
import com.example.data.remote.SyncResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

class SnippetRepository(
    private val snippetDao: SnippetDao,
    private val syncHistoryDao: SyncHistoryDao,
    private val templateDao: SnippetTemplateDao,
    private val gitPreferences: GitPreferences,
    private val localDiskStorageService: LocalDiskStorageService? = null,
    private val gitSyncService: GitSyncService = GitSyncService()
) {
    // 仓库层独立的后台作业协程作用域 (绑定 SupervisorJob，异常隔离且不影响主作业)
    private val repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    // 显式创建的本地自定义空文件夹白名单集合（彻底解决虚拟动态目录在未存放任何代码片段时的易失性问题）
    private val customFoldersFlow = MutableStateFlow<Set<String>>(emptySet())

    val allSnippets: Flow<List<SnippetEntity>> = snippetDao.getAllSnippets()
    val totalCount: Flow<Int> = snippetDao.getTotalCount()
    val starredCount: Flow<Int> = snippetDao.getStarredCount()

    // 🌟 合并数据库已持久化文件夹与用户即时显式创建的空文件夹，保证导航岛常驻呈现
    val allFolders: Flow<List<String>> = combine(
        snippetDao.getAllFolderPaths(),
        customFoldersFlow
    ) { dbFolders, customFolders ->
        (dbFolders + customFolders).filter { it.isNotBlank() }.distinct().sorted()
    }
    val gitConfigFlow: Flow<GitConfig> = gitPreferences.gitConfigFlow
    val themeFlow: Flow<CodeThemeType> = gitPreferences.themeFlow
    val codeFontFlow: Flow<CodeFontType> = gitPreferences.codeFontFlow
    val appThemeModeFlow: Flow<AppThemeMode> = gitPreferences.appThemeModeFlow
    val syncHistory: Flow<List<SyncHistoryEntity>> = syncHistoryDao.getRecentHistory()
    val allTemplates: Flow<List<SnippetTemplateEntity>> = templateDao.getAllTemplates()
    val isCompactViewFlow: Flow<Boolean> = gitPreferences.isCompactViewFlow
    val folderLayoutModeFlow: Flow<FolderLayoutMode> = gitPreferences.folderLayoutModeFlow
    val modernFolderStyleFlow: Flow<ModernFolderStyle> = gitPreferences.modernFolderStyleFlow
    val localFolderUriFlow: Flow<String?> = gitPreferences.localFolderUriFlow
    val localFolderNameFlow: Flow<String?> = gitPreferences.localFolderNameFlow
    val isLocalFolderEnabledFlow: Flow<Boolean> = gitPreferences.isLocalFolderEnabledFlow

    fun setCompactView(isCompact: Boolean) {
        gitPreferences.saveIsCompactView(isCompact)
    }

    fun setFolderLayoutMode(mode: FolderLayoutMode) {
        gitPreferences.saveFolderLayoutMode(mode)
    }

    fun setModernFolderStyle(style: ModernFolderStyle) {
        gitPreferences.saveModernFolderStyle(style)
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
     * 扫描本地磁盘文件夹（递归目录树）并将新文件与子目录结构同步进代码库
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
                    folderPath = item.folderPath, // 继承本地磁盘扫出的子文件夹路径
                    createdAt = item.lastModified,
                    updatedAt = item.lastModified
                )
                snippetDao.insertSnippet(newSnippet)
                newImportCount++
            } else if (existing.content != item.content || existing.folderPath != item.folderPath) {
                // 本地磁盘外部被修改或移动了文件夹，同步回缓存，并标记为 MODIFIED 确保能推送至云端
                val updatedSnippet = existing.copy(
                    content = item.content,
                    folderPath = item.folderPath,
                    updatedAt = item.lastModified,
                    gitSyncStatus = "MODIFIED"
                )
                snippetDao.updateSnippet(updatedSnippet)
            }
        }

        // 🌟 工业级闭环关键机制：外部文件丢失防丢兜底（孤儿检测与安全降级）
        // 若用户在外部文件管理器中删除了物理文件，不盲目物理删除数据库记录，而是安全降级为内部存储 INTERNAL，保障数据安全不丢失！
        val scannedUris = scanned.map { it.fileUriString }.toSet()
        val allLocalSnippets = snippetDao.getAllSnippetsList().filter { it.storageSource == "LOCAL_DISK" }
        for (snippet in allLocalSnippets) {
            if (!snippet.localFileUri.isNullOrBlank() && snippet.localFileUri !in scannedUris) {
                val safeFallbackSnippet = snippet.copy(
                    storageSource = "INTERNAL",
                    localFileUri = null,
                    localFileName = null,
                    updatedAt = System.currentTimeMillis()
                )
                snippetDao.updateSnippet(safeFallbackSnippet)
            }
        }

        newImportCount
    }

    data class ExportFolderResult(
        val successCount: Int,
        val skippedCount: Int,
        val totalEligible: Int
    )

    /**
     * 批量将所有尚未落盘的内部代码片段导出并绑定至当前手机本地磁盘文件夹
     */
    suspend fun exportAllInternalSnippetsToLocalFolder(): Result<ExportFolderResult> = withContext(Dispatchers.IO) {
        val isEnabled = gitPreferences.isLocalFolderEnabledFlow.value
        val uriStr = gitPreferences.localFolderUriFlow.value
        val service = localDiskStorageService

        if (!isEnabled || uriStr.isNullOrBlank() || service == null) {
            return@withContext Result.failure(IllegalStateException("请先在设置中绑定并启用手机本地磁盘文件夹"))
        }

        val allSnippets = snippetDao.getAllSnippetsList()
        // 筛选仅内部未落盘的数据
        val eligible = allSnippets.filter { it.storageSource != "LOCAL_DISK" || it.localFileUri.isNullOrBlank() }
        if (eligible.isEmpty()) {
            return@withContext Result.success(ExportFolderResult(successCount = 0, skippedCount = allSnippets.size, totalEligible = 0))
        }

        var successCount = 0
        val updatedList = mutableListOf<SnippetEntity>()

        for (item in eligible) {
            val exported = service.exportOrBindSnippetFile(
                treeUriString = uriStr,
                title = item.title,
                category = item.category,
                content = item.content,
                folderPath = item.folderPath
            )
            if (exported != null) {
                updatedList.add(
                    item.copy(
                        storageSource = "LOCAL_DISK",
                        localFileUri = exported.first,
                        localFileName = exported.second,
                        updatedAt = System.currentTimeMillis()
                    )
                )
                successCount++
            }
        }

        if (updatedList.isNotEmpty()) {
            // 单次事务批量更新 Room 数据库，保障 120Hz 零频繁重组卡顿
            snippetDao.updateSnippets(updatedList)
        }

        Result.success(
            ExportFolderResult(
                successCount = successCount,
                skippedCount = allSnippets.size - eligible.size,
                totalEligible = eligible.size
            )
        )
    }

    /**
     * 将单篇内部代码片段导出并绑定至当前手机本地磁盘文件夹及子目录
     */
    suspend fun exportSingleSnippetToLocalFolder(snippet: SnippetEntity): Result<Boolean> = withContext(Dispatchers.IO) {
        val isEnabled = gitPreferences.isLocalFolderEnabledFlow.value
        val uriStr = gitPreferences.localFolderUriFlow.value
        val service = localDiskStorageService

        if (!isEnabled || uriStr.isNullOrBlank() || service == null) {
            return@withContext Result.failure(IllegalStateException("请先在设置中绑定并启用手机本地磁盘文件夹"))
        }

        val exported = service.exportOrBindSnippetFile(
            treeUriString = uriStr,
            title = snippet.title,
            category = snippet.category,
            content = snippet.content,
            folderPath = snippet.folderPath
        ) ?: return@withContext Result.failure(Exception("创建磁盘物理文件失败，请检查文件夹权限"))

        val updated = snippet.copy(
            storageSource = "LOCAL_DISK",
            localFileUri = exported.first,
            localFileName = exported.second,
            updatedAt = System.currentTimeMillis()
        )
        snippetDao.updateSnippet(updated)
        Result.success(true)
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

    /**
     * 按需导入官方演示示例代码（仅在用户主动触发体验时调用）
     */
    suspend fun loadSampleSnippets(): Int = withContext(Dispatchers.IO) {
        val samples = AppDatabase.getSampleSnippets()
        snippetDao.insertAll(samples)
        samples.size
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
            val oldSnippet = if (targetSnippet.id != 0L) snippetDao.getSnippetById(targetSnippet.id) else null
            val isFolderChanged = oldSnippet != null && oldSnippet.normalizedFolderPath != targetSnippet.normalizedFolderPath

            if (targetSnippet.localFileUri.isNullOrBlank()) {
                // 新建磁盘物理文件（写入指定子目录）
                val created = localDiskStorageService.exportOrBindSnippetFile(
                    treeUriString = localFolderUri,
                    title = targetSnippet.title,
                    category = targetSnippet.category,
                    content = targetSnippet.content,
                    folderPath = targetSnippet.folderPath
                )
                if (created != null) {
                    targetSnippet = targetSnippet.copy(
                        storageSource = "LOCAL_DISK",
                        localFileUri = created.first,
                        localFileName = created.second
                    )
                }
            } else if (isFolderChanged && !oldSnippet?.localFileUri.isNullOrBlank() && !oldSnippet?.localFileName.isNullOrBlank()) {
                // 跨文件夹物理迁移
                val moved = localDiskStorageService.moveSnippetFile(
                    treeUriString = localFolderUri,
                    currentUriString = oldSnippet!!.localFileUri!!,
                    currentFileName = oldSnippet.localFileName!!,
                    targetFolder = targetSnippet.folderPath,
                    category = targetSnippet.category,
                    content = targetSnippet.content
                )
                if (moved != null) {
                    targetSnippet = targetSnippet.copy(
                        localFileUri = moved.first,
                        localFileName = moved.second
                    )
                }
            } else {
                // 检查是否需要重命名磁盘物理文件名
                val lang = CodeLanguage.fromDisplayName(targetSnippet.category)
                val ext = lang.extension
                val sanitizedBase = SnippetEntity.sanitizeFileName(targetSnippet.title)
                val expectedFileName = if (sanitizedBase.endsWith(".$ext", ignoreCase = true)) sanitizedBase else "$sanitizedBase.$ext"

                if (!targetSnippet.localFileName.isNullOrBlank() && !targetSnippet.localFileName.equals(expectedFileName, ignoreCase = true)) {
                    val renamed = localDiskStorageService.renameSnippetFile(
                        treeUriString = localFolderUri,
                        fileUriString = targetSnippet.localFileUri!!,
                        currentFileName = targetSnippet.localFileName,
                        newTitle = targetSnippet.title,
                        category = targetSnippet.category,
                        content = targetSnippet.content,
                        folderPath = targetSnippet.folderPath
                    )
                    if (renamed != null) {
                        targetSnippet = targetSnippet.copy(
                            localFileUri = renamed.first,
                            localFileName = renamed.second
                        )
                    }
                }

                // 更新现有磁盘文件内容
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
        // 🌟 本地优先与乐观响应：Room 本地落盘瞬时完成，网络推送移交 repositoryScope 异步执行，绝不阻塞 UI 编辑弹窗关闭
        if (config.autoSyncOnSave && config.isAuthenticated && config.token.isNotBlank()) {
            repositoryScope.launch {
                enqueueSingleSnippetSync(id)
            }
        }
        id
    }

    /**
     * 快速重命名代码片段标题，并自动协同更新手机本地磁盘文件名称与 Git 状态
     */
    suspend fun renameSnippet(id: Long, newTitle: String): Result<SnippetEntity> = withContext(Dispatchers.IO) {
        val trimmedTitle = newTitle.trim()
        if (trimmedTitle.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("标题不能为空"))
        }

        val snippet = snippetDao.getSnippetById(id)
            ?: return@withContext Result.failure(IllegalArgumentException("未找到该代码片段"))

        if (snippet.title == trimmedTitle) {
            return@withContext Result.success(snippet)
        }

        var updatedSnippet = snippet.copy(
            title = trimmedTitle,
            updatedAt = System.currentTimeMillis(),
            // 确保标记为 MODIFIED，并将原有的已同步文件名保留在 gitFileName 中，以便推送时识别为重命名 (Old -> New)
            gitSyncStatus = if (snippet.gitSyncStatus == "SYNCED" || snippet.gitSyncStatus == "ERROR") "MODIFIED" else snippet.gitSyncStatus,
            gitFileName = snippet.gitFileName ?: snippet.safeGitFileName
        )

        // 协同更新手机本地磁盘物理文件名（三阶无感弹性重命名 + 未落盘时自动补全落盘）
        val isLocalFolderEnabled = gitPreferences.isLocalFolderEnabledFlow.value
        val localFolderUri = gitPreferences.localFolderUriFlow.value
        if (isLocalFolderEnabled && !localFolderUri.isNullOrBlank() && localDiskStorageService != null) {
            if (!snippet.localFileUri.isNullOrBlank()) {
                val renamed = localDiskStorageService.renameSnippetFile(
                    treeUriString = localFolderUri,
                    fileUriString = snippet.localFileUri,
                    currentFileName = snippet.localFileName,
                    newTitle = trimmedTitle,
                    category = snippet.category,
                    content = snippet.content
                )
                if (renamed != null) {
                    updatedSnippet = updatedSnippet.copy(
                        localFileUri = renamed.first,
                        localFileName = renamed.second
                    )
                }
            } else {
                // 弹性兜底：若该片段此前尚未生成物理文件，借由本次重命名契机直接落盘为新命名的物理文件
                val created = localDiskStorageService.exportOrBindSnippetFile(
                    treeUriString = localFolderUri,
                    title = trimmedTitle,
                    category = snippet.category,
                    content = snippet.content
                )
                if (created != null) {
                    updatedSnippet = updatedSnippet.copy(
                        storageSource = "LOCAL_DISK",
                        localFileUri = created.first,
                        localFileName = created.second
                    )
                }
            }
        }

        snippetDao.updateSnippet(updatedSnippet)

        // 若开启自动同步，异步触发同步
        val config = gitPreferences.gitConfigFlow.value
        if (config.autoSyncOnSave && config.isAuthenticated && config.token.isNotBlank()) {
            repositoryScope.launch {
                enqueueSingleSnippetSync(id)
            }
        }

        Result.success(updatedSnippet)
    }

    /**
     * 将代码片段移动至指定的文件夹，并协同更新本地磁盘物理子目录与 Git 状态
     */
    suspend fun moveSnippetToFolder(id: Long, newFolder: String): Result<SnippetEntity> = withContext(Dispatchers.IO) {
        val snippet = snippetDao.getSnippetById(id)
            ?: return@withContext Result.failure(IllegalArgumentException("未找到代码片段"))

        val sanitizedTargetFolder = SnippetEntity.sanitizeFolderName(newFolder)
        if (snippet.folderPath == sanitizedTargetFolder) {
            return@withContext Result.success(snippet)
        }

        var updatedSnippet = snippet.copy(
            folderPath = sanitizedTargetFolder,
            updatedAt = System.currentTimeMillis(),
            // 标记为 MODIFIED 以便将新路径推送至 GitHub
            gitSyncStatus = if (snippet.gitSyncStatus == "SYNCED" || snippet.gitSyncStatus == "ERROR") "MODIFIED" else snippet.gitSyncStatus,
            gitFileName = snippet.gitFileName ?: snippet.safeGitFileName
        )

        // 若已落盘本地磁盘，在手机本地磁盘上协同移动文件至新子目录
        val isLocalFolderEnabled = gitPreferences.isLocalFolderEnabledFlow.value
        val localFolderUri = gitPreferences.localFolderUriFlow.value
        if (isLocalFolderEnabled && !localFolderUri.isNullOrBlank() && localDiskStorageService != null) {
            if (!snippet.localFileUri.isNullOrBlank() && !snippet.localFileName.isNullOrBlank()) {
                val moved = localDiskStorageService.moveSnippetFile(
                    treeUriString = localFolderUri,
                    currentUriString = snippet.localFileUri,
                    currentFileName = snippet.localFileName,
                    targetFolder = sanitizedTargetFolder,
                    category = snippet.category,
                    content = snippet.content
                )
                if (moved != null) {
                    updatedSnippet = updatedSnippet.copy(
                        localFileUri = moved.first,
                        localFileName = moved.second
                    )
                }
            } else {
                // 尚未落盘时，直接在目标文件夹落盘
                val created = localDiskStorageService.exportOrBindSnippetFile(
                    treeUriString = localFolderUri,
                    title = snippet.title,
                    category = snippet.category,
                    content = snippet.content,
                    folderPath = sanitizedTargetFolder
                )
                if (created != null) {
                    updatedSnippet = updatedSnippet.copy(
                        storageSource = "LOCAL_DISK",
                        localFileUri = created.first,
                        localFileName = created.second
                    )
                }
            }
        }

        snippetDao.updateSnippet(updatedSnippet)

        // 若开启自动同步，后台推送新路径
        val config = gitPreferences.gitConfigFlow.value
        if (config.autoSyncOnSave && config.isAuthenticated && config.token.isNotBlank()) {
            repositoryScope.launch {
                enqueueSingleSnippetSync(id)
            }
        }

        Result.success(updatedSnippet)
    }

    /**
     * 重命名文件夹：将所有属于该文件夹的代码片段批量重命名至新文件夹
     */
    suspend fun renameFolder(oldFolder: String, newFolder: String): Result<Int> = withContext(Dispatchers.IO) {
        val sanitizedOld = SnippetEntity.sanitizeFolderName(oldFolder)
        val sanitizedNew = SnippetEntity.sanitizeFolderName(newFolder)
        if (sanitizedOld.isBlank() || sanitizedNew.isBlank() || sanitizedOld == sanitizedNew) {
            return@withContext Result.failure(IllegalArgumentException("文件夹名称无效"))
        }

        val snippetsInFolder = snippetDao.getAllSnippetsList().filter { it.normalizedFolderPath == sanitizedOld }
        for (snippet in snippetsInFolder) {
            moveSnippetToFolder(snippet.id, sanitizedNew)
        }
        // 同步更新显式空文件夹集合
        customFoldersFlow.value = customFoldersFlow.value - sanitizedOld + sanitizedNew
        Result.success(snippetsInFolder.size)
    }

    /**
     * 删除文件夹：
     * @param deleteSnippets 为 true 时连同文件夹内的片段一并删除；为 false 时解散文件夹（片段归入根目录）
     */
    suspend fun deleteFolder(folderName: String, deleteSnippets: Boolean): Result<Int> = withContext(Dispatchers.IO) {
        val sanitizedFolder = SnippetEntity.sanitizeFolderName(folderName)
        if (sanitizedFolder.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("文件夹名称无效"))
        }

        val snippetsInFolder = snippetDao.getAllSnippetsList().filter { it.normalizedFolderPath == sanitizedFolder }
        if (deleteSnippets) {
            for (snippet in snippetsInFolder) {
                deleteSnippet(snippet)
            }
        } else {
            for (snippet in snippetsInFolder) {
                moveSnippetToFolder(snippet.id, "")
            }
        }
        // 同步从显式空文件夹集合中移除
        customFoldersFlow.value = customFoldersFlow.value - sanitizedFolder
        Result.success(snippetsInFolder.size)
    }

    /**
     * 注册用户主动显式新建的空文件夹（确保在存入首个代码片段前常驻呈现于导航岛）
     */
    fun registerCustomFolder(folderName: String) {
        val sanitized = SnippetEntity.sanitizeFolderName(folderName)
        if (sanitized.isNotBlank()) {
            customFoldersFlow.value = customFoldersFlow.value + sanitized
        }
    }

    /**
     * 注销显式空文件夹
     */
    fun unregisterCustomFolder(folderName: String) {
        val sanitized = SnippetEntity.sanitizeFolderName(folderName)
        customFoldersFlow.value = customFoldersFlow.value - sanitized
    }

    /**
     * 清空 Git 同步历史日志
     */
    suspend fun clearSyncHistory() = withContext(Dispatchers.IO) {
        syncHistoryDao.clearHistory()
    }

    // 全局 Git 同步互斥锁：确保全量同步与后台单篇自动推送绝对串行执行，彻底根除 GitHub API 409 冲突
    private val globalSyncMutex = Mutex()
    // 针对单个代码片段推送的细粒度互斥锁缓存
    private val syncingSnippetMutex = ConcurrentHashMap<Long, Mutex>()

    private suspend fun enqueueSingleSnippetSync(id: Long) {
        val mutex = syncingSnippetMutex.computeIfAbsent(id) { Mutex() }
        mutex.lock()
        try {
            // 与全量同步互斥，防止同时间并发推送引发 409 Conflict
            globalSyncMutex.withLock {
                val freshSnippet = snippetDao.getSnippetById(id)
                if (freshSnippet != null && (freshSnippet.gitSyncStatus == "MODIFIED" || freshSnippet.gitSyncStatus == "LOCAL_ONLY" || freshSnippet.gitSyncStatus == "ERROR")) {
                    syncSingleSnippet(freshSnippet)
                }
            }
        } finally {
            mutex.unlock()
            syncingSnippetMutex.remove(id)
        }
    }

    /**
     * 清剿积压的远端待删除墓碑队列 (Pending Tombstones)
     * @return 成功清理的墓碑数量
     */
    private suspend fun flushPendingRemoteDeletions(config: GitConfig): Int {
        if (!config.isAuthenticated || config.token.isBlank()) return 0
        val tombstones = gitPreferences.getPendingRemoteDeletions()
        if (tombstones.isEmpty()) return 0

        var successCount = 0
        for (tombstoneKey in tombstones) {
            val res = gitSyncService.deleteRemoteByTombstone(tombstoneKey, config)
            if (res.isSuccess) {
                gitPreferences.removePendingRemoteDeletion(tombstoneKey)
                successCount++
            }
        }
        return successCount
    }

    suspend fun deleteSnippet(snippet: SnippetEntity) = withContext(Dispatchers.IO) {
        // 1. 删除手机磁盘物理文件
        if (snippet.storageSource == "LOCAL_DISK" && !snippet.localFileUri.isNullOrBlank() && localDiskStorageService != null) {
            try {
                localDiskStorageService.deleteSnippetFile(snippet.localFileUri)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        // 2. 🌟 工业级闭环关键机制：登记远端待删除墓碑 (Tombstone)
        // 根据当前目标平台精准分流登记，杜绝跨模式向空仓库路径发起畸变网络请求
        val currentConfig = gitPreferences.gitConfigFlow.value
        val gistId = snippet.gitGistId
        val gitFileName = snippet.gitFileName ?: snippet.safeGitFileName
        if (currentConfig.targetType == GitTargetType.GITHUB_GIST) {
            if (!gistId.isNullOrBlank()) {
                gitPreferences.addPendingRemoteDeletion("gist:$gistId")
            }
        } else {
            if (!snippet.gitHtmlUrl.isNullOrBlank() || snippet.gitSyncStatus == "SYNCED") {
                gitPreferences.addPendingRemoteDeletion("repo:$gitFileName")
            }
        }

        // 3. 立即从本地 Room 数据库物理删除（确保 UI 乐观更新，0毫秒瞬时响应关闭弹窗）
        snippetDao.deleteSnippet(snippet)

        // 4. 后台异步尝试立即清剿该墓碑并精准记录用户可读日志（若在线则秒删并记日志，若离线留待下次全量同步时统一清缴）
        val config = gitPreferences.gitConfigFlow.value
        if (config.isAuthenticated && config.token.isNotBlank()) {
            repositoryScope.launch {
                val cleanedCount = flushPendingRemoteDeletions(config)
                if (cleanedCount > 0) {
                    syncHistoryDao.insert(
                        SyncHistoryEntity(
                            action = "AUTO_DELETE",
                            status = "SUCCESS",
                            message = "远端删除: [${snippet.title}] 云端资源已成功清理"
                        )
                    )
                }
            }
        }
    }

    suspend fun toggleStar(id: Long) = withContext(Dispatchers.IO) {
        snippetDao.toggleStar(id)
    }

    suspend fun updateGitConfig(config: GitConfig) = withContext(Dispatchers.IO) {
        gitPreferences.saveConfig(config)
    }

    /**
     * 清除本地 GitHub 认证凭证与连接状态
     */
    suspend fun clearGitAuth() = withContext(Dispatchers.IO) {
        gitPreferences.clearAuth()
    }

    suspend fun updateTheme(theme: CodeThemeType) = withContext(Dispatchers.IO) {
        gitPreferences.saveTheme(theme)
    }

    suspend fun updateCodeFont(font: CodeFontType) = withContext(Dispatchers.IO) {
        gitPreferences.saveCodeFont(font)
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

    /**
     * 校验远程代码仓库（连通性探针），成功则自动落盘绑定配置并记录日志
     */
    suspend fun verifyRepository(repoName: String, branch: String): Result<GitConfig> = withContext(Dispatchers.IO) {
        val currentConfig = gitPreferences.gitConfigFlow.value
        val result = gitSyncService.verifyRepository(currentConfig, repoName)
        result.fold(
            onSuccess = { detail ->
                val actualBranch = branch.ifBlank { detail.defaultBranch }
                val updatedConfig = currentConfig.copy(
                    repoName = detail.name,
                    branch = actualBranch,
                    isRepoVerified = true
                )
                gitPreferences.saveConfig(updatedConfig)
                syncHistoryDao.insert(
                    SyncHistoryEntity(
                        action = "VERIFY_REPO",
                        status = "SUCCESS",
                        message = "成功关联并校验仓库 @${currentConfig.username}/${detail.name} (分支: $actualBranch)"
                    )
                )
                Result.success(updatedConfig)
            },
            onFailure = { err ->
                syncHistoryDao.insert(
                    SyncHistoryEntity(
                        action = "VERIFY_REPO",
                        status = "FAILED",
                        message = "校验仓库 $repoName 失败: ${err.message}"
                    )
                )
                Result.failure(err)
            }
        )
    }

    /**
     * 在 GitHub 上一键创建私有仓库并直接绑定
     */
    suspend fun createAndBindRepository(repoName: String, branch: String): Result<GitConfig> = withContext(Dispatchers.IO) {
        val currentConfig = gitPreferences.gitConfigFlow.value
        val createResult = gitSyncService.createRepository(currentConfig, repoName, isPrivate = true)
        createResult.fold(
            onSuccess = {
                val actualBranch = branch.ifBlank { "main" }
                val updatedConfig = currentConfig.copy(
                    repoName = repoName.trim(),
                    branch = actualBranch,
                    isRepoVerified = true
                )
                gitPreferences.saveConfig(updatedConfig)
                syncHistoryDao.insert(
                    SyncHistoryEntity(
                        action = "CREATE_REPO",
                        status = "SUCCESS",
                        message = "已成功新建私有仓库 @${currentConfig.username}/${repoName.trim()} 并完成绑定"
                    )
                )
                Result.success(updatedConfig)
            },
            onFailure = { err ->
                syncHistoryDao.insert(
                    SyncHistoryEntity(
                        action = "CREATE_REPO",
                        status = "FAILED",
                        message = "创建仓库 $repoName 失败: ${err.message}"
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
                // 🌟 单篇自动保存推送成功后，向同步历史注入流水记录，驱动时间轴实时同频
                syncHistoryDao.insert(
                    SyncHistoryEntity(
                        action = "AUTO_PUSH",
                        status = "SUCCESS",
                        message = "自动推送: [${snippet.title}] 已同步至云端",
                        syncedCount = 1
                    )
                )
                Result.success(updated)
            },
            onFailure = { err ->
                val errorSnippet = snippet.copy(gitSyncStatus = "ERROR", updatedAt = System.currentTimeMillis())
                snippetDao.updateSnippet(errorSnippet)
                syncHistoryDao.insert(
                    SyncHistoryEntity(
                        action = "AUTO_PUSH",
                        status = "FAILED",
                        message = "自动推送失败: [${snippet.title}] ${err.message ?: "网络异常"}",
                        syncedCount = 0
                    )
                )
                Result.failure(err)
            }
        )
    }

    suspend fun syncAllSnippets(): SyncResult = withContext(Dispatchers.IO) {
        globalSyncMutex.withLock {
            val config = gitPreferences.gitConfigFlow.value
            if (config.token.isBlank()) {
                val msg = "请先配置 GitHub Token 访问令牌"
                syncHistoryDao.insert(SyncHistoryEntity(action = "SYNC_ALL", status = "FAILED", message = msg))
                return@withLock SyncResult.Error(msg)
            }

            try {
                // 🌟 步骤 1：首要任务 —— 清剿所有积压的离线待删除墓碑 (Tombstones)，彻底杜绝复活
                flushPendingRemoteDeletions(config)

                // 🌟 步骤 2：先拉取远端变更 (Pull First)，吸收云端更新，彻底杜绝本地陈旧数据倒灌覆写云端！
                val initialLocalList = snippetDao.getAllSnippetsList()
                var pulledCount = 0
                val pulledItemNames = mutableListOf<String>()
                val pullRes = if (config.targetType == GitTargetType.GITHUB_GIST) {
                    gitSyncService.pullRemoteGists(config, initialLocalList)
                } else {
                    gitSyncService.pullRemoteRepoSnippets(config, initialLocalList)
                }

                pullRes.onSuccess { remoteList ->
                    // 1. 建立远端资产标识哈希索引集 (Remote Asset Identification Set)
                    val isRepoTarget = config.targetType != GitTargetType.GITHUB_GIST
                    val remoteFileNames = HashSet<String>()
                    val remoteGistIds = HashSet<String>()
                    for (remote in remoteList) {
                        remote.gitFileName?.let {
                            remoteFileNames.add(it)
                            remoteFileNames.add(it.lowercase())
                        }
                        remote.safeGitFileName.let {
                            remoteFileNames.add(it)
                            remoteFileNames.add(it.lowercase())
                        }
                        remote.gitGistId?.let { remoteGistIds.add(it) }
                    }

                    // 2. 正常拉取与合流远程更新
                    for (remote in remoteList) {
                        val localExisting = initialLocalList.firstOrNull {
                            if (!isRepoTarget) {
                                it.gitGistId == remote.gitGistId
                            } else {
                                it.gitFileName == remote.gitFileName || it.safeGitFileName == remote.safeGitFileName
                            }
                        }

                        // 🌟 核心防覆盖机制（脏数据绝对不可逆）：
                        // 若本地有尚未推送的新改动 (MODIFIED 或 LOCAL_ONLY 或 异常待重试 ERROR)，坚决跳过远程覆盖，保留本地优先待上推
                        val isLocalDirty = localExisting != null && (
                            localExisting.gitSyncStatus == "MODIFIED" ||
                            localExisting.gitSyncStatus == "LOCAL_ONLY" ||
                            localExisting.gitSyncStatus == "ERROR"
                        )
                        if (isLocalDirty) {
                            continue
                        }

                        // 若本地与远端内容、标题完全一致且已经是已同步状态，跳过无谓的 DB 重复写入
                        if (localExisting != null && localExisting.gitSyncStatus == "SYNCED" &&
                            localExisting.content == remote.content && localExisting.title == remote.title) {
                            continue
                        }

                        snippetDao.insertSnippet(remote)
                        // 反向穿透刷写物理磁盘
                        if (remote.storageSource == "LOCAL_DISK" && !remote.localFileUri.isNullOrBlank() && localDiskStorageService != null) {
                            try {
                                localDiskStorageService.updateSnippetFile(remote.localFileUri, remote.content)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                        pulledCount++
                        pulledItemNames.add(remote.title)
                    }

                    // 🌟 3. 远端删除协同自愈器 (Remote Reset & Orphan Reconciliation)
                    // 彻底切断“僵尸文件复活陷阱”：远端文件被删除时，本地优雅解除绑定降级为 LOCAL_ONLY，绝不自动重新上推倒灌云端
                    val toReconcile = mutableListOf<SnippetEntity>()
                    for (local in initialLocalList) {
                        if (local.gitSyncStatus == "SYNCED") {
                            val existsOnRemote = if (isRepoTarget) {
                                val fname = local.gitFileName ?: local.safeGitFileName
                                remoteFileNames.contains(fname) ||
                                remoteFileNames.contains(fname.lowercase()) ||
                                remoteFileNames.contains(local.safeGitFileName) ||
                                remoteFileNames.contains(local.safeGitFileName.lowercase())
                            } else {
                                local.gitGistId != null && remoteGistIds.contains(local.gitGistId)
                            }

                            if (!existsOnRemote) {
                                // 远端文件已被删除，本地优雅降级为本地私有片段，切断死循环上推
                                val reactivated = local.copy(
                                    gitSyncStatus = "LOCAL_ONLY",
                                    gitHtmlUrl = null,
                                    gitGistId = null,
                                    gitFileName = null,
                                    updatedAt = System.currentTimeMillis()
                                )
                                toReconcile.add(reactivated)
                            }
                        }
                    }

                    if (toReconcile.isNotEmpty()) {
                        snippetDao.updateSnippets(toReconcile)
                    }
                }

                // 🌟 步骤 3：后推送本地增量 (Push Dirty Only)，涵盖 MODIFIED、LOCAL_ONLY 以及异常重试 ERROR，绝不遗漏孤儿片段！
                val freshLocalList = snippetDao.getAllSnippetsList()
                val dirtySnippets = freshLocalList.filter {
                    it.gitSyncStatus == "MODIFIED" || it.gitSyncStatus == "LOCAL_ONLY" || it.gitSyncStatus == "ERROR"
                }
                var pushSuccessCount = 0
                val pushedItemNames = mutableListOf<String>()

                for (snippet in dirtySnippets) {
                    // 🌟 微延迟流控保护：防止短时间内并发密集请求触发 GitHub API Secondary Rate Limit
                    kotlinx.coroutines.delay(60)

                    val pushRes = if (config.targetType == GitTargetType.GITHUB_GIST) {
                        gitSyncService.pushSnippetToGist(snippet, config)
                    } else {
                        gitSyncService.pushSnippetToRepo(snippet, config)
                    }
                    pushRes.onSuccess { updated ->
                        snippetDao.updateSnippet(updated)
                        pushSuccessCount++
                        pushedItemNames.add(snippet.title)
                    }.onFailure { err ->
                        val errorSnippet = snippet.copy(gitSyncStatus = "ERROR", updatedAt = System.currentTimeMillis())
                        snippetDao.updateSnippet(errorSnippet)
                    }
                }

                val updatedConfig = config.copy(lastSyncTime = System.currentTimeMillis())
                gitPreferences.saveConfig(updatedConfig)

                // 🌟 生成细粒度透明日志：若有文件变动则详细罗列拉取与上传的具体清单
                val detailParts = mutableListOf<String>()
                if (pulledItemNames.isNotEmpty()) {
                    val pulledListStr = if (pulledItemNames.size <= 3) pulledItemNames.joinToString(", ") else "${pulledItemNames.take(3).joinToString(", ")}等${pulledItemNames.size}个"
                    detailParts.add("拉取更新: $pulledListStr")
                }
                if (pushedItemNames.isNotEmpty()) {
                    val pushedListStr = if (pushedItemNames.size <= 3) pushedItemNames.joinToString(", ") else "${pushedItemNames.take(3).joinToString(", ")}等${pushedItemNames.size}个"
                    detailParts.add("上传推送: $pushedListStr")
                }

                val summaryMsg = if (detailParts.isNotEmpty()) {
                    "同步成功 (${detailParts.joinToString(" | ")})"
                } else {
                    "同步完成: 本地与云端已保持最新一致"
                }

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
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        snippetDao.deleteAllSnippets()
        syncHistoryDao.clearHistory()
    }
}
