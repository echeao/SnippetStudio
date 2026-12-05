package com.aistudio.snippetstudio.data.repository

import com.aistudio.snippetstudio.data.local.AppDatabase
import com.aistudio.snippetstudio.data.local.GitPreferences
import com.aistudio.snippetstudio.data.local.LocalDiskStorageService
import com.aistudio.snippetstudio.data.local.SnippetDao
import com.aistudio.snippetstudio.data.local.SnippetTemplateDao
import com.aistudio.snippetstudio.data.local.SyncHistoryDao
import com.aistudio.snippetstudio.data.model.AppColorTheme
import com.aistudio.snippetstudio.data.model.AppThemeMode
import com.aistudio.snippetstudio.data.model.AtmosphereTheme
import com.aistudio.snippetstudio.data.model.CodeFontType
import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.CodeWhitespaceMode
import com.aistudio.snippetstudio.data.model.FolderLayoutMode
import com.aistudio.snippetstudio.data.model.ModernFolderStyle
import com.aistudio.snippetstudio.data.model.GitConfig
import com.aistudio.snippetstudio.data.model.GitTargetType
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.data.model.SnippetTemplateEntity
import com.aistudio.snippetstudio.data.model.SyncHistoryEntity
import com.aistudio.snippetstudio.data.remote.GitSyncService
import com.aistudio.snippetstudio.data.remote.RepoPullOutcome
import com.aistudio.snippetstudio.data.remote.SyncResult
import com.aistudio.snippetstudio.data.remote.SyncTagPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

import com.aistudio.snippetstudio.data.local.SnippetSnapshotDao
import com.aistudio.snippetstudio.data.model.SnippetSnapshotEntity
import com.aistudio.snippetstudio.data.remote.GitConflictException

/**
 * =========================================================================================
 * 架构分层：业务领域与数据仓库层 (Domain & Repository Layer)
 * 模块定位：单一可信数据源核心中枢 (Single Source of Truth - SSOT Hub)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 什么是仓库模式 (Repository Pattern)？
 *    - 在 Google 官方应用架构指南（Guide to app architecture）中，Repository 协调不同的数据源：
 *      a) 本地 Room 数据库（应用私有持久化）；
 *      b) 本地磁盘文件（用户通过 Android SAF 授权挂载的外部目录）；
 *      c) 云端 Git 远程仓库（GitHub Gist / GitHub Repo）；
 *      d) 偏好配置（SharedPreferences / GitPreferences）。
 *    - 对上层（ViewModel / UI）屏蔽所有底层 I/O、协议转化与多源同步的复杂度，向上暴露纯净的只读 Flow。
 * 2. 协程并发与 SupervisorJob 异常隔离：
 *    - `repositoryScope = CoroutineScope(Dispatchers.IO + SupervisorJob())`：
 *      标准 CoroutineScope 中若一个子协程抛出未捕获异常，默认会导致整个 Scope 及其所有兄弟协程被级联取消（Cancellation）。
 *      使用 [SupervisorJob]，某个后台任务（如静默自动同步失败）发生的异常被完全隔离，
 *      绝对不会影响主业务数据写入或后续任务的调度。
 * 3. 响应式冷流聚合 (`combine`)：
 *    - 例如 [allFolders] 将来自数据库的持久化路径与用户临时创建的空目录流 [customFoldersFlow] 聚合，
 *      彻底解决了虚拟空目录因尚未包含代码文件而被 SQLite DISTINCT 判定为空的 UI 易失性难题。
 * =========================================================================================
 */
class SnippetRepository(
    private val snippetDao: SnippetDao,
    private val syncHistoryDao: SyncHistoryDao,
    private val templateDao: SnippetTemplateDao,
    private val gitPreferences: GitPreferences,
    private val localDiskStorageService: LocalDiskStorageService? = null,
    private val snippetSnapshotDao: SnippetSnapshotDao? = null,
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
    val atmosphereThemeFlow: Flow<AtmosphereTheme> = gitPreferences.atmosphereThemeFlow
    val syncHistory: Flow<List<SyncHistoryEntity>> = syncHistoryDao.getRecentHistory()
    val allTemplates: Flow<List<SnippetTemplateEntity>> = templateDao.getAllTemplates()
    val isCompactViewFlow: Flow<Boolean> = gitPreferences.isCompactViewFlow
    val isMasonryViewFlow: Flow<Boolean> = gitPreferences.isMasonryViewFlow
    val folderLayoutModeFlow: Flow<FolderLayoutMode> = gitPreferences.folderLayoutModeFlow
    val modernFolderStyleFlow: Flow<ModernFolderStyle> = gitPreferences.modernFolderStyleFlow
    val localFolderUriFlow: Flow<String?> = gitPreferences.localFolderUriFlow
    val localFolderNameFlow: Flow<String?> = gitPreferences.localFolderNameFlow
    val isLocalFolderEnabledFlow: Flow<Boolean> = gitPreferences.isLocalFolderEnabledFlow
    val isHapticEnabledFlow: Flow<Boolean> = gitPreferences.isHapticEnabledFlow
    val isWordWrapFlow: Flow<Boolean> = gitPreferences.isWordWrapFlow
    val whitespaceModeFlow: Flow<CodeWhitespaceMode> = gitPreferences.whitespaceModeFlow

    /** HTML 卡片默认打开方式 Flow（true: 网页预览，false: 代码查看） */
    val htmlDefaultOpenPreviewFlow: Flow<Boolean> = gitPreferences.htmlDefaultOpenPreviewFlow

    /** Material You 动态壁纸取色开关 Flow */
    val isDynamicColorFlow: Flow<Boolean> = gitPreferences.isDynamicColorFlow

    /** 待清理远端删除墓碑响应式 Flow */
    val pendingDeletionsFlow: StateFlow<Set<String>> = gitPreferences.pendingDeletionsFlow

    /** 设置 Material You 动态取色开关并持久化 */
    fun setDynamicColor(enabled: Boolean) {
        gitPreferences.saveIsDynamicColor(enabled)
    }

    /** 全局品牌配色主题 Flow */
    val appColorThemeFlow: Flow<AppColorTheme> = gitPreferences.appColorThemeFlow

    /** 更新全局品牌配色主题并持久化 */
    fun updateAppColorTheme(theme: AppColorTheme) {
        gitPreferences.saveAppColorTheme(theme)
    }

    fun setCompactView(isCompact: Boolean) {
        gitPreferences.saveIsCompactView(isCompact)
    }

    /**
     * 持久化设置双列瀑布流视图开关
     */
    fun setMasonryView(isMasonry: Boolean) {
        gitPreferences.saveIsMasonryView(isMasonry)
    }

    fun setFolderLayoutMode(mode: FolderLayoutMode) {
        gitPreferences.saveFolderLayoutMode(mode)
    }

    fun setModernFolderStyle(style: ModernFolderStyle) {
        gitPreferences.saveModernFolderStyle(style)
    }

    fun setHapticEnabled(enabled: Boolean) {
        gitPreferences.saveIsHapticEnabled(enabled)
    }

    fun setWordWrap(enabled: Boolean) {
        gitPreferences.saveIsWordWrap(enabled)
    }

    fun setWhitespaceMode(mode: CodeWhitespaceMode) {
        gitPreferences.saveWhitespaceMode(mode)
    }

    suspend fun updateWhitespaceMode(mode: CodeWhitespaceMode) = withContext(Dispatchers.IO) {
        gitPreferences.saveWhitespaceMode(mode)
    }

    /**
     * 持久化设置点击展开 HTML 卡片时的默认打开方式
     *
     * @param openPreview true 默认进入网页预览，false 默认进入代码查看
     */
    fun setHtmlDefaultOpenPreview(openPreview: Boolean) {
        gitPreferences.saveHtmlDefaultOpenPreview(openPreview)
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
        // 【步骤 1：探测手机本地磁盘 SAF 挂载配置与可用性】
        val isLocalFolderEnabled = gitPreferences.isLocalFolderEnabledFlow.value
        val localFolderUri = gitPreferences.localFolderUriFlow.value

        var targetSnippet = snippet
        // 若用户启用了手机本地磁盘文件夹，且授权服务正常运转，优先同步操作物理磁盘文件
        if (isLocalFolderEnabled && !localFolderUri.isNullOrBlank() && localDiskStorageService != null) {
            val oldSnippet = if (targetSnippet.id != 0L) snippetDao.getSnippetById(targetSnippet.id) else null
            val isFolderChanged = oldSnippet != null && oldSnippet.normalizedFolderPath != targetSnippet.normalizedFolderPath

            // 分支 A：若尚未在本地磁盘创建物理文件，执行首次落盘导出并绑定 URI
            if (targetSnippet.localFileUri.isNullOrBlank()) {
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
            } else if (isFolderChanged && !oldSnippet.localFileUri.isNullOrBlank() && !oldSnippet.localFileName.isNullOrBlank()) {
                // 分支 B：若发生了所属文件夹目录变更，调用 SAF 跨子目录物理迁移
                val oldUri = oldSnippet.localFileUri
                val oldName = oldSnippet.localFileName
                val moved = localDiskStorageService.moveSnippetFile(
                    treeUriString = localFolderUri,
                    currentUriString = oldUri,
                    currentFileName = oldName,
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
                // 分支 C：未换目录，检查是否修改了标题导致需要重命名物理磁盘文件名
                val lang = CodeLanguage.fromDisplayName(targetSnippet.category)
                val ext = lang.extension
                val sanitizedBase = SnippetEntity.sanitizeFileName(targetSnippet.title)
                val expectedFileName = if (sanitizedBase.endsWith(".$ext", ignoreCase = true)) sanitizedBase else "$sanitizedBase.$ext"

                val curUri = targetSnippet.localFileUri
                val curName = targetSnippet.localFileName
                if (!curName.isNullOrBlank() && !curName.equals(expectedFileName, ignoreCase = true)) {
                    val renamed = localDiskStorageService.renameSnippetFile(
                        treeUriString = localFolderUri,
                        fileUriString = curUri,
                        currentFileName = curName,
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

                // 物理文件内容就地覆盖更新
                targetSnippet.localFileUri?.let { validUri ->
                    localDiskStorageService.updateSnippetFile(
                        fileUriString = validUri,
                        content = targetSnippet.content
                    )
                }
            }
        }

        // 【步骤 2：版本时光机快照留档 (Snapshot Time Machine)】
        // 若为现有记录且内容发生实质变动，保存前自动捕获一份旧版本快照，作为移动端“后悔药”
        if (targetSnippet.id != 0L) {
            val oldSnippet = snippetDao.getSnippetById(targetSnippet.id)
            if (oldSnippet != null && oldSnippet.content != targetSnippet.content && oldSnippet.content.isNotBlank()) {
                recordLocalSnapshot(targetSnippet.id, oldSnippet.title, oldSnippet.content, "编辑退出自动备份")
            }
        }

        // 【步骤 3：Room 数据库原子写入】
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
     * 写入一条轻量本地历史快照（单片段上限 2 条，超出自动淘汰）
     */
    suspend fun recordLocalSnapshot(snippetId: Long, title: String, content: String, reason: String) = withContext(Dispatchers.IO) {
        if (snippetSnapshotDao != null && snippetId > 0 && content.isNotBlank()) {
            try {
                snippetSnapshotDao.recordSnapshot(
                    SnippetSnapshotEntity(
                        snippetId = snippetId,
                        title = title,
                        content = content,
                        savedAt = System.currentTimeMillis(),
                        reason = reason
                    )
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    /**
     * 响应式监听指定代码片段的最近 2 次历史快照
     */
    fun getSnapshotsForSnippet(snippetId: Long): Flow<List<SnippetSnapshotEntity>> {
        return snippetSnapshotDao?.getSnapshotsForSnippet(snippetId) ?: kotlinx.coroutines.flow.flowOf(emptyList())
    }

    /**
     * 从指定的历史快照还原代码片段内容（还原前自动为当前代码留存一份快照，支持反悔）
     */
    suspend fun restoreSnapshot(snippetId: Long, snapshot: SnippetSnapshotEntity): Result<SnippetEntity> = withContext(Dispatchers.IO) {
        val current = snippetDao.getSnippetById(snippetId)
            ?: return@withContext Result.failure(Exception("代码片段不存在"))

        // 还原前先存当前内容为快照
        recordLocalSnapshot(snippetId, current.title, current.content, "还原快照前自动留存")

        val restored = current.copy(
            content = snapshot.content,
            gitSyncStatus = "MODIFIED",
            updatedAt = System.currentTimeMillis()
        )
        snippetDao.updateSnippet(restored)

        // 协同写入本地磁盘文件
        if (restored.storageSource == "LOCAL_DISK" && !restored.localFileUri.isNullOrBlank() && localDiskStorageService != null) {
            try {
                localDiskStorageService.updateSnippetFile(restored.localFileUri, restored.content)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        Result.success(restored)
    }

    // ==========================================
    // 冲突保护与移动端小屏三选一裁决体系
    // ==========================================

    /**
     * 裁决选项 1：【保留本地修改】
     * 强制以手机本地当前内容覆盖云端，解除 CONFLICT 状态并触发异步推送
     */
    suspend fun resolveConflictKeepLocal(snippetId: Long): Result<SnippetEntity> = withContext(Dispatchers.IO) {
        val snippet = snippetDao.getSnippetById(snippetId)
            ?: return@withContext Result.failure(Exception("代码片段不存在"))

        val resolved = snippet.copy(
            gitSyncStatus = "MODIFIED",
            conflictContent = null,
            updatedAt = System.currentTimeMillis()
        )
        snippetDao.updateSnippet(resolved)

        // 触发推送覆盖：显式携带强制覆盖意图，基准指纹保持原值（不再置空），
        // 置空反而会命中「基准未知的脏推送」守卫而被拦截，导致冲突永不清算。
        val config = gitPreferences.gitConfigFlow.value
        val pushRes = if (config.targetType == GitTargetType.GITHUB_GIST) {
            gitSyncService.pushSnippetToGist(resolved, config)
        } else {
            gitSyncService.pushSnippetToRepo(resolved, config, forceOverwrite = true)
        }

        pushRes.onSuccess { updated ->
            snippetDao.updateSnippet(updated)
            syncHistoryDao.insert(
                SyncHistoryEntity(
                    action = "CONFLICT_RESOLVED",
                    status = "SUCCESS",
                    message = "冲突已裁决: [${snippet.title}] 已采用手机本地版本覆盖云端",
                    syncedCount = 1
                )
            )
        }.onFailure { err ->
            val remoteSha = (err as? GitConflictException)?.conflictSnippet
                ?.conflictContent?.let { SnippetEntity.computeGitBlobSha(it) }?.take(7)
            syncHistoryDao.insert(
                SyncHistoryEntity(
                    action = "CONFLICT_RESOLVED",
                    status = "FAILED",
                    message = "裁决推送失败: ${err.message}" +
                        " [本地 ${resolved.currentLocalGitSha.take(7)} / 云端 ${remoteSha ?: "未知"}]",
                    syncedCount = 0
                )
            )
        }
        pushRes
    }

    /**
     * 裁决选项 2：【采用远端版本】
     * 自动为本地当前未推送的内容保存一份安全快照，然后以远端最新内容刷新本地
     */
    suspend fun resolveConflictUseRemote(snippetId: Long): Result<SnippetEntity> = withContext(Dispatchers.IO) {
        val snippet = snippetDao.getSnippetById(snippetId)
            ?: return@withContext Result.failure(Exception("代码片段不存在"))
        val remoteContent = snippet.conflictContent
            ?: return@withContext Result.failure(Exception("未找到云端冲突暂存内容"))

        // 🌟 零丢失保障：吸收远端前，先把手机本地内容存为快照
        recordLocalSnapshot(snippetId, snippet.title, snippet.content, "冲突裁决采用远端前备份")

        val newSha = SnippetEntity.computeGitBlobSha(remoteContent)
        val resolved = snippet.copy(
            content = remoteContent,
            conflictContent = null,
            gitSyncStatus = "SYNCED",
            baseSha = newSha,
            updatedAt = System.currentTimeMillis(),
            lastSyncedAt = System.currentTimeMillis()
        )
        snippetDao.updateSnippet(resolved)

        // 协同写入本地磁盘物理文件
        if (resolved.storageSource == "LOCAL_DISK" && !resolved.localFileUri.isNullOrBlank() && localDiskStorageService != null) {
            try {
                localDiskStorageService.updateSnippetFile(resolved.localFileUri, resolved.content)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        syncHistoryDao.insert(
            SyncHistoryEntity(
                action = "CONFLICT_RESOLVED",
                status = "SUCCESS",
                message = "冲突已裁决: [${snippet.title}] 已采用云端最新版本（本地原内容已转存快照）",
                syncedCount = 1
            )
        )
        Result.success(resolved)
    }

    /**
     * 裁决选项 3：【两者兼留（另存副本）】
     * 本地当前片段解除冲突并保留当前修改，同时以云端内容新建一个独立片段，互不干扰
     */
    suspend fun resolveConflictKeepBoth(snippetId: Long): Result<Pair<SnippetEntity, SnippetEntity>> = withContext(Dispatchers.IO) {
        val snippet = snippetDao.getSnippetById(snippetId)
            ?: return@withContext Result.failure(Exception("代码片段不存在"))
        val remoteContent = snippet.conflictContent
            ?: return@withContext Result.failure(Exception("未找到云端冲突暂存内容"))

        // 1. 本地当前片段解除冲突标记，保留为 MODIFIED 待后续处理
        val localResolved = snippet.copy(
            conflictContent = null,
            gitSyncStatus = "MODIFIED",
            updatedAt = System.currentTimeMillis()
        )
        snippetDao.updateSnippet(localResolved)

        // 2. 将云端内容另存为一个新片段
        val copyTitle = "${snippet.title} (云端副本)"
        val remoteCopy = SnippetEntity(
            title = copyTitle,
            category = snippet.category,
            content = remoteContent,
            isStarred = false,
            tags = if (snippet.tags.isNotBlank()) "${snippet.tags},云端副本" else "云端副本",
            folderPath = snippet.folderPath,
            gitSyncStatus = "LOCAL_ONLY",
            baseSha = SnippetEntity.computeGitBlobSha(remoteContent),
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        val newId = snippetDao.insertSnippet(remoteCopy)
        val freshRemoteCopy = remoteCopy.copy(id = newId)

        syncHistoryDao.insert(
            SyncHistoryEntity(
                action = "CONFLICT_RESOLVED",
                status = "SUCCESS",
                message = "冲突已裁决: [${snippet.title}] 两者兼留，已另存为「$copyTitle」",
                syncedCount = 1
            )
        )
        Result.success(Pair(localResolved, freshRemoteCopy))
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

        // 3. 立即从本地 Room 数据库物理删除并清理关联的历史快照
        snippetDao.deleteSnippet(snippet)
        try {
            snippetSnapshotDao?.deleteSnapshotsForSnippet(snippet.id)
        } catch (e: Exception) {
            e.printStackTrace()
        }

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
        val prev = gitPreferences.gitConfigFlow.value
        val isTargetChanged = prev.targetType != config.targetType ||
                prev.repoOwner != config.repoOwner ||
                prev.repoName != config.repoName ||
                prev.branch != config.branch
        if (isTargetChanged) {
            gitPreferences.saveLastSyncedCommitSha(null)
            gitPreferences.saveLastRemoteEtag(null)
        }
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

    suspend fun updateAtmosphereTheme(theme: AtmosphereTheme) = withContext(Dispatchers.IO) {
        gitPreferences.saveAtmosphereTheme(theme)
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
                val conflictItemNames = mutableListOf<String>()
                var repoPullOutcome: RepoPullOutcome? = null
                val pullRes: Result<List<SnippetEntity>> = if (config.targetType == GitTargetType.GITHUB_GIST) {
                    gitSyncService.pullRemoteGists(config, initialLocalList)
                } else {
                    gitSyncService.pullRemoteRepoSnippets(config, initialLocalList).map { outcome ->
                        repoPullOutcome = outcome
                        outcome.snippets
                    }
                }

                // 🛡️ 拉取失败必须中止本次同步：否则后续推送会把本地旧数据覆盖到云端，
                // 删除对账也可能把「未成功列出」误判为「远端已删除」。
                val remoteList = pullRes.getOrElse { err ->
                    val msg = "拉取远端变更失败，已中止同步以保护本地数据: ${err.message ?: "网络异常"}"
                    syncHistoryDao.insert(
                        SyncHistoryEntity(action = "SYNC_ALL", status = "FAILED", message = msg)
                    )
                    return@withLock SyncResult.Error(msg)
                }

                run {
                    // 1. 建立远端资产相对路径与 Gist 标识哈希索引集
                    val isRepoTarget = config.targetType != GitTargetType.GITHUB_GIST
                    val remoteRelativePaths = HashSet<String>()
                    val remoteGistIds = HashSet<String>()
                    for (remote in remoteList) {
                        remote.gitFileName?.let {
                            remoteRelativePaths.add(it)
                            remoteRelativePaths.add(it.lowercase())
                            remoteRelativePaths.add("snippets/$it")
                            remoteRelativePaths.add("snippets/${it.lowercase()}")
                        }
                        val safeRel = remote.currentGitRelativePath
                        remoteRelativePaths.add(safeRel)
                        remoteRelativePaths.add(safeRel.lowercase())
                        remoteRelativePaths.add("snippets/$safeRel")
                        remoteRelativePaths.add("snippets/${safeRel.lowercase()}")
                        remote.gitGistId?.let { remoteGistIds.add(it) }
                    }
                    repoPullOutcome?.listedPaths?.forEach { path ->
                        remoteRelativePaths.add(path)
                        remoteRelativePaths.add(path.lowercase())
                        remoteRelativePaths.add(path.removePrefix("snippets/"))
                        remoteRelativePaths.add(path.removePrefix("snippets/").lowercase())
                    }
                    // 只有远端列表被确认完整时才允许执行删除对账。
                    val allowRemoteDeletion = repoPullOutcome?.listingComplete ?: true

                    // 追踪在拉取合流阶段已被消费（更新/继承/迁移）的本地实体 ID，防止被后续自愈删除误伤
                    val consumedLocalIds = mutableSetOf<Long>()

                    // 2. 正常拉取与合流远程更新
                    for (remote in remoteList) {
                        // 优先按远端已映射的本地 ID 查找，其次按路径/文件名或 GistId 查重
                        // 🚨 核心防覆写门禁：严格检查 !consumedLocalIds.contains(it.id)，确保本地主键单向 1-to-1 消费，杜绝多项覆写
                        val localExisting = if (remote.id > 0 && !consumedLocalIds.contains(remote.id)) {
                            initialLocalList.firstOrNull { it.id == remote.id && !consumedLocalIds.contains(it.id) }
                        } else null ?: initialLocalList.firstOrNull {
                            if (consumedLocalIds.contains(it.id)) return@firstOrNull false
                            if (!isRepoTarget) {
                                it.gitGistId == remote.gitGistId
                            } else {
                                it.gitFileName == remote.gitFileName ||
                                it.currentGitRelativePath == remote.currentGitRelativePath ||
                                it.safeGitFileName == remote.safeGitFileName
                            }
                        }

                        // 强制继承本地实体自增主键 ID；若无对应本地实体则强制置为 0，确保 Room 执行自增插入而非误撞覆盖
                        var toSave = if (localExisting != null && localExisting.id > 0) {
                            remote.copy(id = localExisting.id)
                        } else {
                            remote.copy(id = 0)
                        }

                        // 🌟 核心冲突保护拦截：若拉取探测已判定为 CONFLICT，绝对不覆盖本地原内容！
                        if (toSave.gitSyncStatus == "CONFLICT") {
                            if (localExisting != null) {
                                recordLocalSnapshot(localExisting.id, localExisting.title, localExisting.content, "冲突保护本地快照")
                            }
                            // 取证：三方指纹逐一记录，用于判定冲突究竟来自哪一侧的分叉
                            syncHistoryDao.insert(
                                SyncHistoryEntity(
                                    action = "CONFLICT_DETECTED",
                                    status = "CONFLICT",
                                    message = "冲突「${toSave.title}」: 基准 ${toSave.baseSha?.take(7) ?: "无"} / " +
                                        "本地 ${toSave.currentLocalGitSha.take(7)} / " +
                                        "云端 ${toSave.conflictContent?.let { SnippetEntity.computeGitBlobSha(it).take(7) } ?: "无"}",
                                    syncedCount = 0
                                )
                            )
                            val conflictInsertedId = snippetDao.insertSnippet(toSave)
                            val finalConflictId = if (toSave.id > 0) toSave.id else conflictInsertedId
                            conflictItemNames.add(toSave.title)
                            if (finalConflictId > 0) {
                                consumedLocalIds.add(finalConflictId)
                            }
                            continue
                        }

                        // 若本地有尚未推送的新改动且未与远端冲突，跳过以待后续步骤 3 推送
                        val isLocalDirty = localExisting != null && (
                            localExisting.gitSyncStatus == "MODIFIED" ||
                            localExisting.gitSyncStatus == "LOCAL_ONLY" ||
                            localExisting.gitSyncStatus == "ERROR"
                        )
                        if (isLocalDirty) {
                            consumedLocalIds.add(localExisting.id)
                            continue
                        }

                        // 🌟 全维同一性校验：只有当内容、标题、文件夹路径、相对文件名、星标及标签均 100% 同频时，才跳过 DB 写入
                        val isCompletelyIdentical = localExisting != null &&
                            localExisting.gitSyncStatus == "SYNCED" &&
                            localExisting.content == toSave.content &&
                            localExisting.title == toSave.title &&
                            localExisting.normalizedFolderPath.equals(toSave.normalizedFolderPath, ignoreCase = true) &&
                            localExisting.gitFileName == toSave.gitFileName &&
                            localExisting.isStarred == toSave.isStarred &&
                            localExisting.tags == toSave.tags

                        if (isCompletelyIdentical) {
                            consumedLocalIds.add(localExisting.id)
                            continue
                        }

                        // 吸收远端更新前，若本地原先有内容变动，为本地保存一次历史快照留底
                        if (localExisting != null && localExisting.content.isNotBlank() && localExisting.content != toSave.content) {
                            recordLocalSnapshot(localExisting.id, localExisting.title, localExisting.content, "云端更新前留档快照")
                        }

                        // 🌟 物理磁盘 SAF 协同迁移（满足暗礁三）：若目录归属发生变动且挂载了物理磁盘，同步位移物理文件
                        if (localExisting != null && localExisting.storageSource == "LOCAL_DISK" &&
                            !localExisting.localFileUri.isNullOrBlank() && !localExisting.localFileName.isNullOrBlank() &&
                            !localExisting.normalizedFolderPath.equals(toSave.normalizedFolderPath, ignoreCase = true) &&
                            localDiskStorageService != null) {
                            val isLocalFolderEnabled = gitPreferences.isLocalFolderEnabledFlow.value
                            val localFolderUri = gitPreferences.localFolderUriFlow.value
                            if (isLocalFolderEnabled && !localFolderUri.isNullOrBlank()) {
                                try {
                                    val moved = localDiskStorageService.moveSnippetFile(
                                        treeUriString = localFolderUri,
                                        currentUriString = localExisting.localFileUri,
                                        currentFileName = localExisting.localFileName,
                                        targetFolder = toSave.normalizedFolderPath,
                                        category = toSave.category,
                                        content = toSave.content
                                    )
                                    if (moved != null) {
                                        toSave = toSave.copy(localFileUri = moved.first, localFileName = moved.second)
                                    }
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        }

                        val insertedId = snippetDao.insertSnippet(toSave)
                        val finalSavedId = if (toSave.id > 0) toSave.id else insertedId
                        if (finalSavedId > 0) {
                            consumedLocalIds.add(finalSavedId)
                        }

                        // 反向穿透刷写物理磁盘内容
                        if (toSave.storageSource == "LOCAL_DISK" && !toSave.localFileUri.isNullOrBlank() && localDiskStorageService != null) {
                            try {
                                localDiskStorageService.updateSnippetFile(toSave.localFileUri, toSave.content)
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                        pulledCount++
                        pulledItemNames.add(toSave.title)
                    }

                    // 🌟 3. 远端删除协同同步 (Remote Deletion Reconciliation)
                    // 彻底终结幽灵复活倒灌：对于在远端已被删除且本地未做修改 (SYNCED) 的记录，执行本地安全清除
                    // 列表不完整时绝对不执行清除，防止一次 403/截断把本地资产全部误删。
                    if (allowRemoteDeletion) for (local in initialLocalList) {
                        if (consumedLocalIds.contains(local.id)) continue
                        if (local.gitSyncStatus == "SYNCED") {
                            val existsOnRemote = if (isRepoTarget) {
                                val fname = local.gitFileName ?: local.currentGitRelativePath
                                remoteRelativePaths.contains(fname) ||
                                remoteRelativePaths.contains(fname.lowercase()) ||
                                remoteRelativePaths.contains("snippets/$fname") ||
                                remoteRelativePaths.contains("snippets/${fname.lowercase()}")
                            } else {
                                local.gitGistId != null && remoteGistIds.contains(local.gitGistId)
                            }

                            if (!existsOnRemote) {
                                // 顺应云端删除意图，在本地执行物理清除，绝不标记为 LOCAL_ONLY 倒灌推送！
                                snippetDao.deleteSnippet(local)
                                if (local.storageSource == "LOCAL_DISK" && !local.localFileUri.isNullOrBlank() && localDiskStorageService != null) {
                                    try {
                                        localDiskStorageService.deleteSnippetFile(local.localFileUri)
                                    } catch (e: Exception) {
                                        e.printStackTrace()
                                    }
                                }
                            }
                        }
                    }
                }

                // 🌟 步骤 3：后推送本地增量 (Push Dirty Only)，严格排除任何处于 CONFLICT 状态的片段！
                val freshLocalList = snippetDao.getAllSnippetsList()
                val dirtySnippets = freshLocalList.filter {
                    (it.gitSyncStatus == "MODIFIED" || it.gitSyncStatus == "LOCAL_ONLY" || it.gitSyncStatus == "ERROR") &&
                    it.gitSyncStatus != "CONFLICT"
                }
                var pushSuccessCount = 0
                val pushedItemNames = mutableListOf<String>()

                for (snippet in dirtySnippets) {
                    kotlinx.coroutines.delay(60)

                    val pushRes = if (config.targetType == GitTargetType.GITHUB_GIST) {
                        gitSyncService.pushSnippetToGist(snippet, config)
                    } else {
                        // 全量同步结束时会统一批量提交元数据，避免逐条 GET/PUT 触发限流。
                        gitSyncService.pushSnippetToRepo(snippet, config, syncMetaIndex = false)
                    }
                    pushRes.onSuccess { updated ->
                        snippetDao.updateSnippet(updated)
                        pushSuccessCount++
                        pushedItemNames.add(snippet.title)
                    }.onFailure { err ->
                        if (err is GitConflictException) {
                            // 🌟 推送时命中远端被修改：立即标记为冲突并存快照
                            snippetDao.updateSnippet(err.conflictSnippet)
                            recordLocalSnapshot(err.conflictSnippet.id, snippet.title, snippet.content, "推送拦截冲突快照")
                            conflictItemNames.add(snippet.title)
                        } else {
                            val errorSnippet = snippet.copy(gitSyncStatus = "ERROR", updatedAt = System.currentTimeMillis())
                            snippetDao.updateSnippet(errorSnippet)
                        }
                    }
                }

                val updatedConfig = config.copy(lastSyncTime = System.currentTimeMillis())
                gitPreferences.saveConfig(updatedConfig)

                // 🌟 步骤 4：批处理提交元数据索引 (Batch Finalization)
                // 仅提交本次真正发生差异的条目，并复用拉取阶段的远端快照；
                // 元数据读取失败时直接跳过，绝不用空索引覆盖其他设备写入的内容。
                var metaSyncFailed = false
                val pullOutcome = repoPullOutcome
                if (config.targetType != GitTargetType.GITHUB_GIST && pullOutcome != null && pullOutcome.metaAvailable) {
                    try {
                        val remoteMetaSnapshot = pullOutcome.metaIndex?.snippets ?: emptyMap()
                        val changedMetaSnippets = snippetDao.getAllSnippetsList().filter { row ->
                            if (row.gitSyncStatus != "SYNCED") return@filter false
                            val key = SyncTagPolicy.metaKey(row) ?: return@filter false
                            val remoteItem = remoteMetaSnapshot[key]
                            remoteItem == null ||
                                remoteItem.starred != row.isStarred ||
                                (remoteItem.tags ?: "") != SyncTagPolicy.sanitizeTags(row.tags, row.category)
                        }
                        val livePaths = if (pullOutcome.listingComplete) pullOutcome.listedPaths else null
                        if (changedMetaSnippets.isNotEmpty() || livePaths != null) {
                            val metaResult = gitSyncService.batchUpdateMetaIndex(
                                config = config,
                                changedSnippets = changedMetaSnippets,
                                livePaths = livePaths
                            )
                            if (metaResult.isFailure) {
                                metaSyncFailed = true
                                metaResult.exceptionOrNull()?.printStackTrace()
                            }
                        }
                    } catch (e: Exception) {
                        metaSyncFailed = true
                        e.printStackTrace()
                    }
                }

                // 🌟 生成细粒度透明日志：若有文件变动或冲突，详细罗列清单
                val detailParts = mutableListOf<String>()
                if (pulledItemNames.isNotEmpty()) {
                    val pulledListStr = if (pulledItemNames.size <= 3) pulledItemNames.joinToString(", ") else "${pulledItemNames.take(3).joinToString(", ")}等${pulledItemNames.size}个"
                    detailParts.add("拉取更新: $pulledListStr")
                }
                if (pushedItemNames.isNotEmpty()) {
                    val pushedListStr = if (pushedItemNames.size <= 3) pushedItemNames.joinToString(", ") else "${pushedItemNames.take(3).joinToString(", ")}等${pushedItemNames.size}个"
                    detailParts.add("上传推送: $pushedListStr")
                }
                if (conflictItemNames.isNotEmpty()) {
                    val conflictListStr = if (conflictItemNames.size <= 3) conflictItemNames.joinToString(", ") else "${conflictItemNames.take(3).joinToString(", ")}等${conflictItemNames.size}个"
                    detailParts.add("⚠️ 存在冲突: $conflictListStr (已安全拦截)")
                }
                if (metaSyncFailed) {
                    detailParts.add("⚠️ 元数据索引未写入，将在下次同步重试")
                }

                val summaryMsg = if (detailParts.isNotEmpty()) {
                    "同步完成 (${detailParts.joinToString(" | ")})"
                } else {
                    "同步完成: 本地与云端已保持最新一致"
                }

                val finalStatus = if (conflictItemNames.isNotEmpty() || metaSyncFailed) "WARNING" else "SUCCESS"
                syncHistoryDao.insert(
                    SyncHistoryEntity(
                        action = "SYNC_ALL",
                        status = finalStatus,
                        message = summaryMsg,
                        syncedCount = pushSuccessCount + pulledCount
                    )
                )

                if (conflictItemNames.isNotEmpty()) {
                    val conflictSnippets = snippetDao.getAllSnippetsList().filter { it.gitSyncStatus == "CONFLICT" }
                    SyncResult.Conflict(summaryMsg, conflictSnippets)
                } else {
                    // 🌟 同步成功闭环：异步记录最新 Commit SHA 为当前基准
                    if (config.targetType != GitTargetType.GITHUB_GIST) {
                        try {
                            val probeRes = gitSyncService.checkRemoteHeadCommit(config, null, null)
                            probeRes.onSuccess { chk ->
                                if (chk is com.aistudio.snippetstudio.data.remote.RemoteCommitCheckResult.HasUpdate) {
                                    gitPreferences.saveLastSyncedCommitSha(chk.commitSummary.fullSha)
                                    chk.etag?.let { gitPreferences.saveLastRemoteEtag(it) }
                                }
                            }
                        } catch (e: Exception) {
                            // 静默容错
                        }
                    }
                    SyncResult.Success(summaryMsg, pushSuccessCount + pulledCount)
                }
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

    /**
     * 执行轻量 Fetch 探针，检查云端是否有新提交 (零全量扫描开销)
     */
    suspend fun checkRemoteUpdates(): Result<com.aistudio.snippetstudio.data.remote.RemoteCommitCheckResult> = withContext(Dispatchers.IO) {
        val config = gitPreferences.gitConfigFlow.value
        // 前置安全门禁：仅在已鉴权、目标为结构化代码仓库且仓库名不为空时才发起云端 HEAD Commit 探针
        if (!config.isAuthenticated || config.targetType != GitTargetType.GITHUB_REPO || config.repoName.isBlank()) {
            return@withContext Result.success(com.aistudio.snippetstudio.data.remote.RemoteCommitCheckResult.UpToDate)
        }
        val cachedSha = gitPreferences.getLastSyncedCommitSha()
        val cachedEtag = gitPreferences.getLastRemoteEtag()
        gitSyncService.checkRemoteHeadCommit(config, cachedSha, cachedEtag)
    }

    /**
     * 获取本地已持久化的基准 Commit SHA
     */
    fun getLastSyncedCommitSha(): String? = gitPreferences.getLastSyncedCommitSha()

    /**
     * 保存本地已持久化的基准 Commit SHA 与 ETag
     */
    fun saveLastSyncedCommitSha(sha: String?, etag: String? = null) {
        gitPreferences.saveLastSyncedCommitSha(sha)
        if (etag != null) {
            gitPreferences.saveLastRemoteEtag(etag)
        }
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        snippetDao.deleteAllSnippets()
        syncHistoryDao.clearHistory()
    }
}

