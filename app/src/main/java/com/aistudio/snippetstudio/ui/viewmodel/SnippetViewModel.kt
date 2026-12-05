package com.aistudio.snippetstudio.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aistudio.snippetstudio.data.local.AppDatabase
import com.aistudio.snippetstudio.data.local.GitPreferences
import com.aistudio.snippetstudio.data.local.LocalDiskStorageService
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
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.data.model.SnippetTemplateEntity
import com.aistudio.snippetstudio.data.model.ThemeBundle
import com.aistudio.snippetstudio.data.model.SnippetSnapshotEntity
import com.aistudio.snippetstudio.data.model.SyncHistoryEntity
import com.aistudio.snippetstudio.data.remote.GitConflictException
import com.aistudio.snippetstudio.data.remote.SyncResult
import com.aistudio.snippetstudio.data.remote.RemoteCheckStatus
import com.aistudio.snippetstudio.data.remote.RemoteCommitSummary
import com.aistudio.snippetstudio.data.remote.RemoteCommitCheckResult
import com.aistudio.snippetstudio.data.local.AiPreferences
import com.aistudio.snippetstudio.data.model.AiConfig
import com.aistudio.snippetstudio.data.model.AiProvider
import com.aistudio.snippetstudio.di.AppContainer
import com.aistudio.snippetstudio.data.repository.AiAssistantRepository
import com.aistudio.snippetstudio.data.repository.SnippetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import androidx.compose.runtime.Immutable
import com.aistudio.snippetstudio.ui.components.QuickCreateDraft
import com.aistudio.snippetstudio.ui.syntax.CodeSnippetSniffer
import com.aistudio.snippetstudio.ui.util.QuickSnippetSource

/**
 * =========================================================================================
 * 架构分层：业务表现与状态机层 (Presentation & ViewModel Layer)
 * 模块定位：SnippetStudio 全局状态管理中枢 (MVI / MVVM State Central Hub)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 为什么采用 MVI / 单向数据流 (Unidirectional Data Flow - UDF)？
 *    - 传统开发中散落的大量 `var` 变量容易导致 UI 状态与底层数据脱节；
 *    - 本架构中，所有界面渲染的唯一依据就是单一不可变状态快照 [SnippetUiState]；
 *    - UI 发生任何用户事件（输入、点击、切换 Tab）均通过单向方法调用告知 ViewModel，
 *      ViewModel 经由 Flow 管道计算后发射全新的 [SnippetUiState]，Compose 组件自动响应重组。
 * 2. 搜索防抖与性能流水线隔离 (`debounce` + `combine`)：
 *    - 开发者在软键盘上快速打字时，每秒可能产生 5~10 次按键事件；
 *    - 通过 `_searchQuery.debounce(100L).distinctUntilChanged()`，将高频瞬时输入合并，
 *      仅在输入停顿 100ms 后才触发底层代码列表的全文过滤与重排序；
 *    - 同时将过滤计算（[filteredDataFlow]）与 UI 瞬态操作（如 Toast 弹出、弹窗开关）彻底物理隔离，
 *      杜绝因为弹窗动画触发昂贵的千行代码重新排序，保障 120Hz 满帧不掉帧。
 * 3. 黄金协程生命周期策略 (`SharingStarted.WhileSubscribed(5000)`)：
 *    - 为什么设置 5000ms 宽限期？
 *      在 Android 屏幕旋转、自由小窗切换或短暂切出应用时，Compose 订阅者会瞬间断开并重新连接。
 *      设置 5 秒超时可以避免在配置变更时反复重建上游数据库 Flow 管道，既兼顾了无缝秒开，
 *      又保证了在用户彻底切出应用后自动注销数据库监听以节省电量。
 * =========================================================================================
 */

/**
 * 列表排序维度枚举选项
 */
enum class SortOption(val displayName: String) {
    /** 最近修改时间倒序（最新变动居首） */
    RECENT("最近修改"),
    /** 标题字母/拼音字典序升序 */
    TITLE("名称排序"),
    /** 编程语言语法分类字典序 */
    LANGUAGE("语法分类"),
    /** 已加星收藏优先置顶，其次按时间倒序 */
    STARRED_FIRST("星标优先")
}

/**
 * 全局 UI 统一不可变状态快照 (Single Immutable State Snapshot)
 * 标注 `@Immutable` 确保 Compose 运行时进行最彻底的重组跳过优化
 */
@Immutable
data class SnippetUiState(
    /** 全量代码片段集合 */
    val snippets: List<SnippetEntity> = emptyList(),
    /** 经当前搜索词、文件夹及分类过滤并排序后的代码片段列表 */
    val filteredSnippets: List<SnippetEntity> = emptyList(),
    /** 最近编辑活跃代码片段（常用于首页仪表盘快捷卡片展示） */
    val recentSnippets: List<SnippetEntity> = emptyList(),
    /** 可用的快捷模板集合 */
    val templates: List<SnippetTemplateEntity> = emptyList(),
    /** 代码库片段总数计数 */
    val totalCount: Int = 0,
    /** 收藏夹片段总数计数 */
    val starredCount: Int = 0,
    /** 当前系统支持的代码语言总数 */
    val supportedLanguagesCount: Int = CodeLanguage.entries.size,
    /** GitHub 账户与远端同步配置 */
    val gitConfig: GitConfig = GitConfig(),
    /** 当前选定的代码语法着色主题 */
    val currentTheme: CodeThemeType = CodeThemeType.AUTO_FOLLOW,
    /** 当前选定的等宽代码字体 */
    val codeFont: CodeFontType = CodeFontType.SYSTEM_MONOSPACE,
    /** 全局深浅色外观模式（系统/明亮/深色） */
    val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    /** 全景流光环境氛围主题 */
    val atmosphereTheme: AtmosphereTheme = AtmosphereTheme.HYPER_CLEAN,
    /** Material You 动态壁纸取色是否启用（Android 12+ 专属功能） */
    val isDynamicColor: Boolean = false,
    /** 全局品牌配色主题（控制整体应用主色调/容器色等 Material3 颜色体系） */
    val appColorTheme: AppColorTheme = AppColorTheme.HYPER_WARM,
    /** 最近的同步与备份审计日志列表 */
    val syncHistory: List<SyncHistoryEntity> = emptyList(),
    /** 离线积压或待清剿的远端删除墓碑标识集合 (格式如 repo:FILE_PATH 或 gist:GIST_ID) */
    val pendingDeletions: Set<String> = emptySet(),
    /** 当前激活的主导航视图索引 (1:主屏笔记列表, 2:Git同步二级页, 3:设置二级页) */
    val activeTab: Int = 1,
    /** 当前搜索栏输入的关键词 */
    val searchQuery: String = "",
    /** 当前选中的语法/状态过滤标签 ("all", "favorite", "synced" 或具体语言名) */
    val selectedFilterTag: String = "all",
    /** 当前选中的文件夹路径（null 查看全部，"" 查看根目录未分类） */
    val selectedFolder: String? = null,
    /** 系统中存在的所有文件夹列表 */
    val allFolders: List<String> = emptyList(),
    /** 当前选中的排序规则 */
    val sortOption: SortOption = SortOption.RECENT,
    /** 是否正在执行全量数据加载 */
    val isLoading: Boolean = false,
    /** 是否正在执行网络 Git 同步 */
    val isSyncing: Boolean = false,
    /** 是否正在执行 GitHub Token 鉴权探针测试 */
    val isTestingAuth: Boolean = false,
    /** 基础代码编辑底部抽屉是否展开 */
    val isEditorOpen: Boolean = false,
    /** 当前正在编辑的代码片段实体 */
    val editingSnippet: SnippetEntity? = null,
    /** 底部代码查看抽屉是否展开 */
    val isViewerOpen: Boolean = false,
    /** 当前正在查看的代码片段实体 */
    val viewingSnippet: SnippetEntity? = null,
    /** 轻提示消息文案（消费后自动重置为 null） */
    val toastMessage: String? = null,
    /** 模板管理器弹窗是否打开 */
    val isTemplateManagerOpen: Boolean = false,
    /** 当前正在编辑的模板实体 */
    val editingTemplate: SnippetTemplateEntity? = null,
    /** 文件库是否启用紧凑视图模式 */
    val isCompactView: Boolean = false,
    /** 文件库是否启用双列笔记瀑布流视图模式 */
    val isMasonryView: Boolean = false,
    /** 文件夹主布局架构模式（现代化视图 / 极客资源管理器树） */
    val folderLayoutMode: FolderLayoutMode = FolderLayoutMode.MODERN,
    /** 现代化视图下的展示样式（手风琴折叠 / 画廊大卡片） */
    val modernFolderStyle: ModernFolderStyle = ModernFolderStyle.ACCORDION,
    /** 手风琴折叠模式下已展开的文件夹路径集合 */
    val expandedFolders: Set<String> = setOf(""),
    /** 画廊视图模式下当前下钻深入的文件夹路径 */
    val galleryCurrentPath: String? = null,
    /** SAF 本地挂载目录 Uri 字符串 */
    val localFolderUri: String? = null,
    /** SAF 本地挂载目录展示名称 */
    val localFolderName: String? = null,
    /** 本地物理磁盘同步模式是否激活 */
    val isLocalFolderEnabled: Boolean = false,
    /** 悬浮极速新建抽屉是否打开 */
    val isQuickCreateOpen: Boolean = false,
    /** 极速新建草稿内容 */
    val quickCreateDraft: QuickCreateDraft? = null,
    /** 正在进行重命名的代码片段 */
    val snippetToRename: SnippetEntity? = null,
    /** 正在进行跨目录移动的代码片段 */
    val snippetToMove: SnippetEntity? = null,
    /** 正在进行重命名的文件夹路径 */
    val folderToRename: String? = null,
    /** 正在进行确认删除的文件夹路径 */
    val folderToDelete: String? = null,
    /** 发生版本冲突待用户裁决的代码片段 */
    val conflictSnippet: SnippetEntity? = null,
    /** 当前正在查看历史快照时光机的代码片段 */
    val snapshotHistorySnippet: SnippetEntity? = null,
    /** 当前片段关联的历史版本快照列表（最多 2 条） */
    val currentSnapshots: List<com.aistudio.snippetstudio.data.model.SnippetSnapshotEntity> = emptyList(),
    /** 仿生线性马达触觉反馈是否启用 */
    val isHapticFeedbackEnabled: Boolean = true,
    /** 代码查看器与编辑器自动折行开关 */
    val isWordWrap: Boolean = false,
    /** 代码查看器与编辑器的空格渲染显示模式 (对标 VS Code) */
    val whitespaceMode: CodeWhitespaceMode = CodeWhitespaceMode.NONE,
    /** 点击展开 HTML 卡片时默认是否直接进入网页预览（true: 网页预览，false: 代码查看） */
    val htmlDefaultOpenPreview: Boolean = true,
    /** AI 智能伴写配置实体 */
    val aiConfig: AiConfig = AiConfig(),
    /** 远端 Git Commit 轻量检查状态 (IDLE, CHECKING, UP_TO_DATE, BEHIND, EMPTY_REPO, ERROR) */
    val remoteCheckStatus: RemoteCheckStatus = RemoteCheckStatus.IDLE,
    /** 是否感知到远端存在新提交 (用于在导航栏与同步中心呈现小蓝点与提示) */
    val hasRemoteUpdate: Boolean = false,
    /** 远端最新 Commit 摘要信息 */
    val latestRemoteCommit: RemoteCommitSummary? = null,
    /** 上次执行远端检查的时间戳 */
    val lastRemoteCheckTime: Long = 0L
)


/**
 * 核心数据管道输出包装类，实现重排序与过滤计算结果的完全隔离与缓存
 */
private data class FilteredData(
    val allSnippets: List<SnippetEntity> = emptyList(),
    val filteredSnippets: List<SnippetEntity> = emptyList(),
    val recentSnippets: List<SnippetEntity> = emptyList(),
    val starredCount: Int = 0
)

/**
 * SnippetStudio 全局业务 ViewModel
 */
class SnippetViewModel(application: Application) : AndroidViewModel(application) {

    // 统一从进程级轻量依赖容器获取单例，复用数据库连接、偏好状态流与网络线程池
    private val container = AppContainer.getInstance(application)
    private val preferences = container.gitPreferences
    private val localDiskService = container.localDiskStorageService

    /** 全局实时毛玻璃特效开关状态流 */
    val isGlassBlurEnabledStateFlow: StateFlow<Boolean> = preferences.isGlassBlurEnabledFlow

    fun setGlassBlurEnabled(enabled: Boolean) {
        preferences.saveIsGlassBlurEnabled(enabled)
    }

    private val repository = container.snippetRepository

    private val _activeTab = MutableStateFlow(1)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilterTag = MutableStateFlow("all")
    private val _sortOption = MutableStateFlow(SortOption.RECENT)
    private val _isSyncing = MutableStateFlow(false)
    private val _isTestingAuth = MutableStateFlow(false)
    private val _remoteCheckStatus = MutableStateFlow(RemoteCheckStatus.IDLE)
    private val _hasRemoteUpdate = MutableStateFlow(false)
    private val _latestRemoteCommit = MutableStateFlow<RemoteCommitSummary?>(null)
    private val _lastRemoteCheckTime = MutableStateFlow(0L)
    private val _isEditorOpen = MutableStateFlow(false)

    private val _editingSnippet = MutableStateFlow<SnippetEntity?>(null)
    private val _isViewerOpen = MutableStateFlow(false)
    private val _viewingSnippet = MutableStateFlow<SnippetEntity?>(null)
    private val _toastMessage = MutableStateFlow<String?>(null)
    private val _isTemplateManagerOpen = MutableStateFlow(false)
    private val _editingTemplate = MutableStateFlow<SnippetTemplateEntity?>(null)
    private val _isQuickCreateOpen = MutableStateFlow(false)
    private val _quickCreateDraft = MutableStateFlow<QuickCreateDraft?>(null)
    private val _snippetToRename = MutableStateFlow<SnippetEntity?>(null)
    private val _selectedFolder = MutableStateFlow<String?>(null) // null 为查看全部，"" 为根目录未分类，其余为特定文件夹
    private val _snippetToMove = MutableStateFlow<SnippetEntity?>(null)
    private val _folderToRename = MutableStateFlow<String?>(null)
    private val _folderToDelete = MutableStateFlow<String?>(null)
    private val _conflictSnippet = MutableStateFlow<SnippetEntity?>(null)
    private val _snapshotHistorySnippet = MutableStateFlow<SnippetEntity?>(null)
    private val _currentSnapshots = MutableStateFlow<List<com.aistudio.snippetstudio.data.model.SnippetSnapshotEntity>>(emptyList())
    private val _expandedFolders = MutableStateFlow<Set<String>>(setOf(""))
    private val _galleryCurrentPath = MutableStateFlow<String?>(null)

    init {
        // 应用启动后后台非阻塞静默调度轻量 Fetch 探针
        viewModelScope.launch {
            kotlinx.coroutines.delay(1200L) // 避开 Compose 首帧密集测量与绘制
            val config = repository.gitConfigFlow.first()
            if (config.isAuthenticated && config.token.isNotBlank() && config.isRepoVerified) {
                checkRemoteUpdates(silent = true)
            }
        }
    }

    // 搜索查询防抖流：隔离高频按键输入，打字即时响应而后台计算不掉帧
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    private val debouncedSearchQuery = _searchQuery
        .debounce(100L)
        .distinctUntilChanged()

    // 🌟 核心性能优化 1：独立的数据过滤与排序流水线
    // 仅在真实代码列表、搜索词、分类标签、选中文件夹或排序规则发生物理改变时触发计算，
    // 彻底解耦弹窗开关、Tab切换、Toast弹出等 UI 瞬态操作，杜绝多余的密集计算
    private val filteredDataFlow = combine(
        repository.allSnippets,
        debouncedSearchQuery,
        _selectedFilterTag,
        _selectedFolder,
        _sortOption
    ) { allSnippets, query, filterTag, selectedFolder, sort ->
        val trimmedQuery = query.trim()
        val hasSearch = trimmedQuery.isNotEmpty()

        val filtered = allSnippets.filter { snippet ->
            // 1. 文件夹筛选（支持包含子目录，与 Web 端递归统计行为保持同频）
            val matchesFolder = when {
                selectedFolder == null -> true // 查看全部
                selectedFolder == "" -> snippet.normalizedFolderPath.isEmpty() // 仅根目录
                else -> {
                    val normSelected = selectedFolder.trim().replace('\\', '/').trim('/')
                    snippet.normalizedFolderPath.equals(normSelected, ignoreCase = true) ||
                    snippet.normalizedFolderPath.startsWith("$normSelected/", ignoreCase = true)
                }
            }
            if (!matchesFolder) return@filter false

            // 2. 标签与语法筛选
            val matchesFilter = when {
                filterTag == "all" -> true
                filterTag == "favorite" -> snippet.isStarred
                filterTag == "synced" -> snippet.gitSyncStatus == "SYNCED"
                else -> snippet.category.equals(filterTag, ignoreCase = true)
            }
            if (!matchesFilter) return@filter false

            if (!hasSearch) return@filter true

            snippet.title.contains(trimmedQuery, ignoreCase = true) ||
                    snippet.content.contains(trimmedQuery, ignoreCase = true) ||
                    snippet.category.contains(trimmedQuery, ignoreCase = true) ||
                    snippet.tags.contains(trimmedQuery, ignoreCase = true)
        }.let { list ->
            when (sort) {
                SortOption.RECENT -> list.sortedByDescending { it.updatedAt }
                SortOption.TITLE -> list.sortedBy { it.title.lowercase() }
                SortOption.LANGUAGE -> list.sortedBy { it.category }
                SortOption.STARRED_FIRST -> list.sortedWith(
                    compareByDescending<SnippetEntity> { it.isStarred }.thenByDescending { it.updatedAt }
                )
            }
        }

        val recent = allSnippets.sortedByDescending { it.updatedAt }.take(3)
        val starred = allSnippets.count { it.isStarred }

        FilteredData(
            allSnippets = allSnippets,
            filteredSnippets = filtered,
            recentSnippets = recent,
            starredCount = starred
        )
    }.distinctUntilChanged()

    // =========================================================================
    // 领域状态解耦与冷热隔离 (Domain State Decomposition)
    // 彻底根除 31 个单体 Flow 混合扁平 Combine 造成的频繁 GC 与跨域震荡
    // =========================================================================

    val aiPreferences: AiPreferences = container.aiPreferences
    val aiRepository: AiAssistantRepository = container.aiAssistantRepository

    private data class PreferencesState(
        val gitConfig: GitConfig = GitConfig(),
        val currentTheme: CodeThemeType = CodeThemeType.AUTO_FOLLOW,
        val codeFont: CodeFontType = CodeFontType.SYSTEM_MONOSPACE,
        val appThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
        val atmosphereTheme: AtmosphereTheme = AtmosphereTheme.HYPER_CLEAN,
        val isCompactView: Boolean = false,
        val folderLayoutMode: FolderLayoutMode = FolderLayoutMode.MODERN,
        val modernFolderStyle: ModernFolderStyle = ModernFolderStyle.ACCORDION,
        val localFolderUri: String? = null,
        val localFolderName: String? = null,
        val isLocalFolderEnabled: Boolean = false,
        val isHapticEnabled: Boolean = true,
        val isWordWrap: Boolean = false,
        val whitespaceMode: CodeWhitespaceMode = CodeWhitespaceMode.NONE,
        val aiConfig: AiConfig = AiConfig(),
        val isDynamicColor: Boolean = false
    )

    private val preferencesStateFlow: StateFlow<PreferencesState> = combine(
        repository.gitConfigFlow,
        repository.themeFlow,
        repository.codeFontFlow,
        repository.appThemeModeFlow,
        repository.atmosphereThemeFlow,
        repository.isCompactViewFlow,
        repository.folderLayoutModeFlow,
        repository.modernFolderStyleFlow,
        repository.localFolderUriFlow,
        repository.localFolderNameFlow,
        repository.isLocalFolderEnabledFlow,
        repository.isHapticEnabledFlow,
        repository.isWordWrapFlow,
        repository.whitespaceModeFlow,
        aiPreferences.aiConfigFlow,
        repository.isDynamicColorFlow
    ) { args: Array<Any?> ->
        PreferencesState(
            gitConfig = args[0] as GitConfig,
            currentTheme = args[1] as CodeThemeType,
            codeFont = args[2] as CodeFontType,
            appThemeMode = args[3] as AppThemeMode,
            atmosphereTheme = args[4] as AtmosphereTheme,
            isCompactView = args[5] as Boolean,
            folderLayoutMode = args[6] as FolderLayoutMode,
            modernFolderStyle = args[7] as ModernFolderStyle,
            localFolderUri = args[8] as? String,
            localFolderName = args[9] as? String,
            isLocalFolderEnabled = args[10] as Boolean,
            isHapticEnabled = args[11] as Boolean,
            isWordWrap = args[12] as Boolean,
            whitespaceMode = args[13] as CodeWhitespaceMode,
            aiConfig = args[14] as AiConfig,
            isDynamicColor = args[15] as Boolean
        )
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        // 🌟 WhileSubscribed(5000)：按订阅驱动启动，杜绝无消费者时空转的 combine 链（首帧延迟 5s 保留态）
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = PreferencesState()
    )

    /** 双列瀑布流视图独立状态流（避免超过 combine 16 参数限制） */
    val isMasonryViewStateFlow: StateFlow<Boolean> = repository.isMasonryViewFlow
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    /** 品牌配色主题独立状态流（避免超过 combine 16 参数限制）*/
    val colorThemeStateFlow: StateFlow<AppColorTheme> = repository.appColorThemeFlow
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = AppColorTheme.HYPER_WARM
        )

    /** HTML 卡片默认打开方式独立状态流（避免超过 combine 16 参数限制） */
    val htmlDefaultOpenPreviewStateFlow: StateFlow<Boolean> = repository.htmlDefaultOpenPreviewFlow
        .distinctUntilChanged()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = true
        )

    private data class ModalState(
        val isEditorOpen: Boolean = false,
        val editingSnippet: SnippetEntity? = null,
        val isViewerOpen: Boolean = false,
        val viewingSnippet: SnippetEntity? = null,
        val toastMessage: String? = null,
        val isTemplateManagerOpen: Boolean = false,
        val editingTemplate: SnippetTemplateEntity? = null,
        val isQuickCreateOpen: Boolean = false,
        val quickCreateDraft: QuickCreateDraft? = null,
        val snippetToRename: SnippetEntity? = null,
        val snippetToMove: SnippetEntity? = null,
        val folderToRename: String? = null,
        val folderToDelete: String? = null,
        val conflictSnippet: SnippetEntity? = null,
        val snapshotHistorySnippet: SnippetEntity? = null,
        val currentSnapshots: List<com.aistudio.snippetstudio.data.model.SnippetSnapshotEntity> = emptyList()
    )

    private val modalStateFlow: StateFlow<ModalState> = combine(
        _isEditorOpen,
        _editingSnippet,
        _isViewerOpen,
        _viewingSnippet,
        _toastMessage,
        _isTemplateManagerOpen,
        _editingTemplate,
        _isQuickCreateOpen,
        _quickCreateDraft,
        _snippetToRename,
        _snippetToMove,
        _folderToRename,
        _folderToDelete,
        _conflictSnippet,
        _snapshotHistorySnippet,
        _currentSnapshots
    ) { args: Array<Any?> ->
        ModalState(
            isEditorOpen = args[0] as Boolean,
            editingSnippet = args[1] as? SnippetEntity,
            isViewerOpen = args[2] as Boolean,
            viewingSnippet = args[3] as? SnippetEntity,
            toastMessage = args[4] as? String,
            isTemplateManagerOpen = args[5] as Boolean,
            editingTemplate = args[6] as? SnippetTemplateEntity,
            isQuickCreateOpen = args[7] as Boolean,
            quickCreateDraft = args[8] as? QuickCreateDraft,
            snippetToRename = args[9] as? SnippetEntity,
            snippetToMove = args[10] as? SnippetEntity,
            folderToRename = args[11] as? String,
            folderToDelete = args[12] as? String,
            conflictSnippet = args[13] as? SnippetEntity,
            snapshotHistorySnippet = args[14] as? SnippetEntity,
            currentSnapshots = (args[15] as? List<*>)?.filterIsInstance<SnippetSnapshotEntity>() ?: emptyList()
        )
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = ModalState()
    )

    private data class FolderNavState(
        val selectedFolder: String? = null,
        val expandedFolders: Set<String> = setOf(""),
        val galleryCurrentPath: String? = null
    )

    private val folderNavStateFlow: StateFlow<FolderNavState> = combine(
        _selectedFolder,
        _expandedFolders,
        _galleryCurrentPath
    ) { folder, expanded, galleryPath ->
        FolderNavState(
            selectedFolder = folder,
            expandedFolders = expanded,
            galleryCurrentPath = galleryPath
        )
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FolderNavState()
    )

    private data class SyncOperationState(
        val isSyncing: Boolean = false,
        val isTestingAuth: Boolean = false,
        val remoteCheckStatus: RemoteCheckStatus = RemoteCheckStatus.IDLE,
        val hasRemoteUpdate: Boolean = false,
        val latestRemoteCommit: RemoteCommitSummary? = null,
        val lastRemoteCheckTime: Long = 0L,
        val pendingDeletions: Set<String> = emptySet()
    )

    private val syncOperationStateFlow: StateFlow<SyncOperationState> = combine(
        _isSyncing,
        _isTestingAuth,
        _remoteCheckStatus,
        _hasRemoteUpdate,
        _latestRemoteCommit,
        _lastRemoteCheckTime,
        repository.pendingDeletionsFlow
    ) { args: Array<Any?> ->
        @Suppress("UNCHECKED_CAST")
        SyncOperationState(
            isSyncing = args[0] as Boolean,
            isTestingAuth = args[1] as Boolean,
            remoteCheckStatus = args[2] as RemoteCheckStatus,
            hasRemoteUpdate = args[3] as Boolean,
            latestRemoteCommit = args[4] as? RemoteCommitSummary,
            lastRemoteCheckTime = args[5] as Long,
            pendingDeletions = (args[6] as? Set<*>)?.filterIsInstance<String>()?.toSet() ?: emptySet()
        )
    }.distinctUntilChanged().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SyncOperationState()
    )

    val uiState: StateFlow<SnippetUiState> = combine(
        filteredDataFlow,
        preferencesStateFlow,
        modalStateFlow,
        folderNavStateFlow,
        syncOperationStateFlow,
        repository.syncHistory,
        repository.allTemplates,
        repository.allFolders,
        _activeTab,
        _selectedFilterTag,
        _sortOption,
        colorThemeStateFlow,
        isMasonryViewStateFlow,
        htmlDefaultOpenPreviewStateFlow
    ) { args: Array<Any?> ->
        val filteredData = args[0] as FilteredData
        val prefs = args[1] as PreferencesState
        val modals = args[2] as ModalState
        val folderNav = args[3] as FolderNavState
        val syncOp = args[4] as SyncOperationState
        @Suppress("UNCHECKED_CAST")
        val syncHistory = args[5] as List<SyncHistoryEntity>
        @Suppress("UNCHECKED_CAST")
        val allTemplates = args[6] as List<SnippetTemplateEntity>
        @Suppress("UNCHECKED_CAST")
        val allFolders = args[7] as List<String>
        val activeTab = args[8] as Int
        val filterTag = args[9] as String
        val sort = args[10] as SortOption
        val colorTheme = args[11] as AppColorTheme
        val isMasonryView = args[12] as Boolean
        val htmlDefaultOpenPreview = args[13] as Boolean

        SnippetUiState(
            snippets = filteredData.allSnippets,
            filteredSnippets = filteredData.filteredSnippets,
            recentSnippets = filteredData.recentSnippets,
            templates = allTemplates,
            totalCount = filteredData.allSnippets.size,
            starredCount = filteredData.starredCount,
            gitConfig = prefs.gitConfig,
            currentTheme = prefs.currentTheme,
            codeFont = prefs.codeFont,
            appThemeMode = prefs.appThemeMode,
            atmosphereTheme = prefs.atmosphereTheme,
            isDynamicColor = prefs.isDynamicColor,
            appColorTheme = colorTheme,
            syncHistory = syncHistory,
            pendingDeletions = syncOp.pendingDeletions,
            activeTab = activeTab,
            searchQuery = _searchQuery.value,
            selectedFilterTag = filterTag,
            selectedFolder = folderNav.selectedFolder,
            allFolders = allFolders,
            sortOption = sort,
            isSyncing = syncOp.isSyncing,
            isTestingAuth = syncOp.isTestingAuth,
            remoteCheckStatus = syncOp.remoteCheckStatus,
            hasRemoteUpdate = syncOp.hasRemoteUpdate,
            latestRemoteCommit = syncOp.latestRemoteCommit,
            lastRemoteCheckTime = syncOp.lastRemoteCheckTime,
            isEditorOpen = modals.isEditorOpen,
            editingSnippet = modals.editingSnippet,
            isViewerOpen = modals.isViewerOpen,
            viewingSnippet = modals.viewingSnippet,
            toastMessage = modals.toastMessage,
            isTemplateManagerOpen = modals.isTemplateManagerOpen,
            editingTemplate = modals.editingTemplate,
            isCompactView = prefs.isCompactView,
            isMasonryView = isMasonryView,
            folderLayoutMode = prefs.folderLayoutMode,
            modernFolderStyle = prefs.modernFolderStyle,
            expandedFolders = folderNav.expandedFolders,
            galleryCurrentPath = folderNav.galleryCurrentPath,
            localFolderUri = prefs.localFolderUri,
            localFolderName = prefs.localFolderName,
            isLocalFolderEnabled = prefs.isLocalFolderEnabled,
            isQuickCreateOpen = modals.isQuickCreateOpen,
            quickCreateDraft = modals.quickCreateDraft,
            snippetToRename = modals.snippetToRename,
            snippetToMove = modals.snippetToMove,
            folderToRename = modals.folderToRename,
            folderToDelete = modals.folderToDelete,
            conflictSnippet = modals.conflictSnippet,
            snapshotHistorySnippet = modals.snapshotHistorySnippet,
            currentSnapshots = modals.currentSnapshots,
            isHapticFeedbackEnabled = prefs.isHapticEnabled,
            isWordWrap = prefs.isWordWrap,
            whitespaceMode = prefs.whitespaceMode,
            htmlDefaultOpenPreview = htmlDefaultOpenPreview,
            aiConfig = prefs.aiConfig
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),

        initialValue = SnippetUiState()
    )

    fun updateAiConfig(config: AiConfig) {
        aiPreferences.saveConfig(config)
    }

    fun updateAiApiKey(apiKey: String) {
        aiPreferences.updateApiKey(apiKey)
    }

    fun updateAiProvider(provider: AiProvider) {
        aiPreferences.updateProvider(provider)
    }

    fun updateAiModelName(modelName: String) {
        aiPreferences.updateModelName(modelName)
    }

    fun updateAiCustomBaseUrl(baseUrl: String) {
        aiPreferences.updateCustomBaseUrl(baseUrl)
    }

    fun toggleAiEnabled(enabled: Boolean) {
        aiPreferences.toggleEnabled(enabled)
    }

    fun testAiConnection(onResult: (Boolean, String) -> Unit) {
        viewModelScope.launch {
            val result = aiRepository.testConnection()
            result.fold(
                onSuccess = { onResult(true, it) },
                onFailure = { onResult(false, it.localizedMessage ?: "连接失败") }
            )
        }
    }

    fun toggleFilesViewMode() {
        val current = uiState.value.isCompactView
        repository.setCompactView(!current)
    }

    fun setFilesViewMode(isCompact: Boolean) {
        repository.setCompactView(isCompact)
    }

    /**
     * 统一切换主屏列表展示形态（轻盈单列 / 双列笔记瀑布流 / 紧凑行表）
     * 并自动退出极客目录树回到笔记卡片流
     */
    fun setNoteListMode(isCompact: Boolean, isMasonry: Boolean) {
        repository.setCompactView(isCompact)
        repository.setMasonryView(isMasonry)
        if (uiState.value.folderLayoutMode != FolderLayoutMode.MODERN) {
            repository.setFolderLayoutMode(FolderLayoutMode.MODERN)
        }
    }

    fun setFolderLayoutMode(mode: FolderLayoutMode) {
        repository.setFolderLayoutMode(mode)
    }

    fun setModernFolderStyle(style: ModernFolderStyle) {
        repository.setModernFolderStyle(style)
    }

    fun toggleModernFolderStyle() {
        val current = uiState.value.modernFolderStyle
        val next = if (current == ModernFolderStyle.ACCORDION) ModernFolderStyle.GALLERY else ModernFolderStyle.ACCORDION
        repository.setModernFolderStyle(next)
    }

    fun toggleFolderExpansion(folder: String) {
        val current = _expandedFolders.value
        _expandedFolders.value = if (current.contains(folder)) {
            current - folder
        } else {
            current + folder
        }
    }

    fun expandAllFolders(folders: List<String>) {
        _expandedFolders.value = folders.toSet() + ""
    }

    fun collapseAllFolders() {
        _expandedFolders.value = emptySet()
    }

    fun navigateIntoGalleryFolder(folder: String) {
        _galleryCurrentPath.value = folder
    }

    fun navigateUpGalleryFolder() {
        val current = _galleryCurrentPath.value ?: return
        val normalized = current.trim().replace('\\', '/').trim('/')
        val lastSlash = normalized.lastIndexOf('/')
        if (lastSlash > 0) {
            _galleryCurrentPath.value = normalized.substring(0, lastSlash)
        } else {
            _galleryCurrentPath.value = null
        }
    }

    /**
     * 用户通过 SAF 选择手机本地磁盘文件夹后的回调处理
     */
    fun onLocalFolderSelected(treeUri: android.net.Uri, folderName: String) {
        localDiskService.takePersistablePermissions(treeUri)
        viewModelScope.launch {
            repository.setLocalFolderRepo(treeUri.toString(), folderName)
            showToast("已绑定本地磁盘目录: $folderName")
        }
    }

    /**
     * 手动扫描与刷新本地磁盘文件夹内的代码文件
     */
    fun scanLocalFolderRepo() {
        viewModelScope.launch {
            val count = repository.syncLocalFolderSnippets()
            if (count > 0) {
                showToast("已扫描导入 $count 个本地代码文件")
            } else {
                showToast("本地文件夹扫描完成，已是最新状态")
            }
        }
    }

    /**
     * 切换本地文件夹仓库开关状态
     */
    fun toggleLocalFolderEnabled() {
        val current = uiState.value.isLocalFolderEnabled
        repository.setLocalFolderEnabled(!current)
        showToast(if (!current) "已启用本地磁盘目录保存" else "已切换回内置数据库模式")
    }

    /**
     * 解绑断开当前选定的本地磁盘文件夹
     */
    fun unlinkLocalFolderRepo() {
        viewModelScope.launch {
            repository.clearLocalFolderRepo()
            showToast("已断开本地磁盘目录关联")
        }
    }

    /**
     * 批量将所有尚未落盘的代码片段导出至本地文件夹
     */
    fun exportAllToLocalFolder() {
        viewModelScope.launch {
            val result = repository.exportAllInternalSnippetsToLocalFolder()
            result.fold(
                onSuccess = { res ->
                    if (res.totalEligible == 0) {
                        showToast("所有代码片段均已在本地文件夹中落盘")
                    } else {
                        _viewingSnippet.value?.let { cur ->
                            repository.getSnippetById(cur.id)?.let { updated ->
                                _viewingSnippet.value = updated
                            }
                        }
                        showToast("已成功将 ${res.successCount} 个代码片段导出至本地文件夹")
                    }
                },
                onFailure = { err ->
                    showToast("导出失败: ${err.message ?: "未知错误"}")
                }
            )
        }
    }

    /**
     * 单篇导出并绑定至本地文件夹
     */
    fun exportSnippetToLocalFolder(snippet: SnippetEntity) {
        viewModelScope.launch {
            val result = repository.exportSingleSnippetToLocalFolder(snippet)
            result.fold(
                onSuccess = {
                    if (_viewingSnippet.value?.id == snippet.id) {
                        repository.getSnippetById(snippet.id)?.let { updated ->
                            _viewingSnippet.value = updated
                        }
                    }
                    showToast("已成功落盘至手机本地文件夹")
                },
                onFailure = { err ->
                    showToast("导出失败: ${err.message ?: "权限受限"}")
                }
            )
        }
    }

    fun setActiveTab(tab: Int) {
        _activeTab.value = tab
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setFilterTag(tag: String) {
        _selectedFilterTag.value = tag
    }

    fun setSortOption(sort: SortOption) {
        _sortOption.value = sort
    }

    fun openNewEditor(
        templateLang: CodeLanguage? = null,
        initialTitle: String? = null,
        initialContent: String? = null
    ) {
        val lang = templateLang ?: CodeLanguage.MARKDOWN
        val snippet = SnippetEntity(
            id = 0,
            title = initialTitle ?: "${lang.displayName}_${System.currentTimeMillis().toString().takeLast(4)}",
            category = lang.displayName,
            content = initialContent ?: "", // 🌟 空白开局，输入纯净无负担，绝不强行插入模板代码干扰创作
            isStarred = false,
            tags = "" // 🌟 保持纯净无标签，绝不擅自将编程语言作为标签隐式注入
        )
        _editingSnippet.value = snippet
        _isEditorOpen.value = true
    }

    fun openEditEditor(snippet: SnippetEntity) {
        _editingSnippet.value = snippet
        _isEditorOpen.value = true
    }

    fun closeEditor() {
        _isEditorOpen.value = false
        _editingSnippet.value = null
    }

    fun openRenameDialog(snippet: SnippetEntity) {
        _snippetToRename.value = snippet
    }

    fun closeRenameDialog() {
        _snippetToRename.value = null
    }

    /**
     * 重命名代码片段（支持在卡片与详情页中无需进入编辑页直接修改标题，并协同手机物理文件改名）
     */
    fun renameSnippet(id: Long, newTitle: String) {
        viewModelScope.launch {
            val result = repository.renameSnippet(id, newTitle)
            result.onSuccess { updated ->
                closeRenameDialog()
                // 若当前正处于代码详情查看界面，即时同步详情状态
                if (_viewingSnippet.value?.id == id) {
                    _viewingSnippet.value = updated
                }
                showToast("标题已修改为：$newTitle")
            }.onFailure { err ->
                showToast(err.message ?: "重命名失败")
            }
        }
    }

    /**
     * 清空 Git 同步历史日志
     */
    fun clearSyncHistory() {
        viewModelScope.launch {
            repository.clearSyncHistory()
            showToast("已清空同步日志")
        }
    }

    /**
     * 打开快捷模板管理弹窗
     * @param templateToEdit 若传入则直接进入该模板的编辑表单，若为空则打开管理列表
     */
    fun openTemplateManager(templateToEdit: SnippetTemplateEntity? = null) {
        _editingTemplate.value = templateToEdit
        _isTemplateManagerOpen.value = true
    }

    /**
     * 关闭快捷模板管理弹窗
     */
    fun closeTemplateManager() {
        _isTemplateManagerOpen.value = false
        _editingTemplate.value = null
    }

    /**
     * 设置当前正在编辑的模板（为 null 时返回管理列表）
     */
    fun setEditingTemplate(template: SnippetTemplateEntity?) {
        _editingTemplate.value = template
    }

    /**
     * 打开极速代码归档草稿弹窗（剪贴板或外部分享统一接入点）
     *
     * @param rawText 待分析归档的代码正文
     * @param source 数据来源类型（剪贴板 / 外部分享）
     * @param titleHint 外部提供的标题线索（如文件名或主题）
     * @param fileExtensionHint 外部提供的文件后缀线索（如 "kt", "py", "sql"）
     */
    fun openQuickCreate(
        rawText: String,
        source: QuickSnippetSource,
        titleHint: String? = null,
        fileExtensionHint: String? = null
    ) {
        val sniffed = CodeSnippetSniffer.sniff(
            rawText = rawText,
            titleHint = titleHint,
            fileExtensionHint = fileExtensionHint
        )
        _quickCreateDraft.value = QuickCreateDraft(
            source = source,
            title = sniffed.title,
            category = sniffed.language.displayName,
            content = sniffed.sanitizedContent,
            isStarred = false,
            tags = sniffed.tags
        )
        _isQuickCreateOpen.value = true
    }

    /**
     * 从系统剪贴板主动探测并打开极速归档弹窗
     *
     * @param context Android 上下文环境
     * @return 若成功读取并唤起返回 true，剪切板为空则返回 false
     */
    fun openQuickCreateFromClipboard(context: android.content.Context): Boolean {
        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
        val clip = clipboard?.primaryClip
        if (clip != null && clip.itemCount > 0) {
            val text = clip.getItemAt(0)?.coerceToText(context)?.toString()
            if (!text.isNullOrBlank()) {
                openQuickCreate(
                    rawText = text,
                    source = QuickSnippetSource.CLIPBOARD
                )
                return true
            }
        }
        showToast("剪贴板中未检测到有效文本内容")
        return false
    }

    /**
     * 关闭极速代码归档弹窗
     */
    fun closeQuickCreate() {
        _isQuickCreateOpen.value = false
        _quickCreateDraft.value = null
    }

    /**
     * 极速保存草稿到数据库或本地磁盘
     */
    fun quickSaveDraft(
        title: String,
        category: String,
        content: String,
        isStarred: Boolean,
        tags: String
    ) {
        saveSnippet(
            id = 0,
            title = title,
            category = category,
            content = content,
            isStarred = isStarred,
            tags = tags
        )
        closeQuickCreate()
        showToast("已成功保存代码片段: $title")
    }

    /**
     * 基于快捷模板快速创建新代码片段
     */
    fun createSnippetFromTemplate(template: SnippetTemplateEntity) {
        val lang = CodeLanguage.fromDisplayName(template.languageName)
        val initialTitle = "${template.title}_${System.currentTimeMillis().toString().takeLast(4)}"
        openNewEditor(
            templateLang = lang,
            initialTitle = initialTitle,
            initialContent = template.templateContent
        )
    }

    /**
     * 保存或更新代码模板
     */
    fun saveTemplate(
        id: Long,
        title: String,
        description: String,
        languageName: String,
        templateContent: String,
        iconKey: String,
        colorHex: String
    ) {
        viewModelScope.launch {
            val cleanTitle = title.trim().ifBlank { "${languageName}_模板" }
            val cleanDesc = description.trim().ifBlank { "自定义代码模板" }
            val cleanContent = templateContent.ifBlank { "// 空模板内容" }

            val template = SnippetTemplateEntity(
                id = id,
                title = cleanTitle,
                description = cleanDesc,
                languageName = languageName,
                templateContent = cleanContent,
                iconKey = iconKey,
                colorHex = colorHex,
                isPreset = false
            )
            repository.saveTemplate(template)
            _editingTemplate.value = null
            showToast(if (id > 0L) "模板已成功更新" else "自定义模板创建成功")
        }
    }

    /**
     * 删除指定的代码模板
     */
    fun deleteTemplate(template: SnippetTemplateEntity) {
        viewModelScope.launch {
            repository.deleteTemplate(template)
            if (_editingTemplate.value?.id == template.id) {
                _editingTemplate.value = null
            }
            showToast("模板已删除")
        }
    }

    /**
     * 恢复出厂默认预设模板
     */
    fun resetDefaultTemplates() {
        viewModelScope.launch {
            repository.resetDefaultTemplates()
            showToast("已恢复出厂默认预设模板")
        }
    }

    fun openViewer(snippet: SnippetEntity) {
        // 单层直达：跳过半屏模态抽屉，直接打开统一全屏详情/编辑页（保留实时最新实体匹配）
        val latest = uiState.value.snippets.firstOrNull { it.id == snippet.id } ?: snippet
        _editingSnippet.value = latest
        _isEditorOpen.value = true
    }

    fun closeViewer() {
        _isViewerOpen.value = false
        _viewingSnippet.value = null
    }

    fun saveSnippet(
        id: Long,
        title: String,
        category: String,
        content: String,
        isStarred: Boolean,
        tags: String,
        folderPath: String? = null
    ) {
        viewModelScope.launch {
            // 【步骤 1：防御性文本清洗与兜底】
            // 剔除标题两端多余空格；若标题为空，以语言类别加后缀自动补齐，防止数据库存入无名空标题
            val cleanTitle = title.trim().ifBlank { "${category}_片段" }
            val cleanContent = content.ifBlank { "// 空代码片段" }

            // 【步骤 2：加载基准快照并计算目标所属目录】
            // 若为更新操作 (id > 0)，从数据库中提取当前原貌；若为新建，existing 为 null
            val existing = if (id > 0) repository.getSnippetById(id) else null
            // 目录优先级：显式指定 > 现有记录原目录 > 当前视图选中的目录
            val effectiveFolder = folderPath ?: existing?.folderPath ?: (_selectedFolder.value ?: "")

            // 【步骤 3：脏数据检查 (Dirty Checking)】
            // 检查内容、标题、语言分类、标签或目录是否发生了实质性变更，避免无意义的频繁版本刷新
            val isDirty = existing != null && (
                existing.content != cleanContent ||
                existing.title != cleanTitle ||
                existing.category != category ||
                existing.tags != tags ||
                existing.folderPath != effectiveFolder
            )
            // 若产生实质性变动，将 Git 同步状态由 SYNCED 降级为 MODIFIED；若为纯新建，标记为 LOCAL_ONLY
            val newSyncStatus = if (isDirty) "MODIFIED" else (existing?.gitSyncStatus ?: "LOCAL_ONLY")

            // 【步骤 4：组装不可变数据实体 (Immutable Entity)】
            val snippet = SnippetEntity(
                id = id,
                title = cleanTitle,
                category = category,
                content = cleanContent,
                isStarred = isStarred,
                tags = tags,
                gitSyncStatus = newSyncStatus,
                gitGistId = existing?.gitGistId,
                gitFileName = existing?.gitFileName,
                gitHtmlUrl = existing?.gitHtmlUrl,
                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis(),
                lastSyncedAt = existing?.lastSyncedAt,
                // 保留已有物理磁盘文件关联（URI 与文件名），防止覆盖保存时分叉新建冲突副本
                storageSource = existing?.storageSource ?: "INTERNAL",
                localFileUri = existing?.localFileUri,
                localFileName = existing?.localFileName,
                folderPath = effectiveFolder,
                // 继承三向并发同步的基准指纹 baseSha，若原记录无 baseSha 则以 currentLocalGitSha 幂等自愈
                baseSha = existing?.baseSha ?: (if (existing?.gitSyncStatus == "SYNCED") existing.currentLocalGitSha else null),
                conflictContent = existing?.conflictContent
            )

            // 【步骤 5：持久化到仓库并触发本地 SAF 磁盘写入】
            val savedId = repository.saveSnippet(snippet)
            val freshSnippet = snippet.copy(id = savedId)

            // 【步骤 6：前台 UI 内存状态实时同频】
            // 若用户正打开查看器模态窗，立即原地刷入最新实体，彻底消灭“修改后返回依然看到旧数据”的脏读问题
            if (_viewingSnippet.value?.id == savedId) {
                _viewingSnippet.value = freshSnippet
            }

            // 【步骤 7：收拢弹窗并弹出状态反馈】
            closeEditor()
            showToast(if (id > 0) "修改已保存" else "已创建新代码片段")
        }
    }

    // ==========================================
    // 文件夹管理体系交互入口 (Folder Architecture)
    // ==========================================

    /**
     * 切换当前文件仓库选中的文件夹标签
     * @param folder null 表示查看全部，"" 表示根目录，其余字符串为特定文件夹
     */
    fun selectFolder(folder: String?) {
        _selectedFolder.value = folder
    }

    /**
     * 打开代码片段移动至文件夹弹窗
     */
    fun openMoveFolderDialog(snippet: SnippetEntity) {
        _snippetToMove.value = snippet
    }

    /**
     * 关闭移动文件夹弹窗
     */
    fun closeMoveFolderDialog() {
        _snippetToMove.value = null
    }

    /**
     * 将代码片段移动至目标文件夹
     */
    fun moveSnippetToFolder(snippet: SnippetEntity, targetFolder: String) {
        viewModelScope.launch {
            val res = repository.moveSnippetToFolder(snippet.id, targetFolder)
            res.fold(
                onSuccess = { updated ->
                    val targetDisplay = if (targetFolder.isBlank()) "根目录" else "文件夹「$targetFolder」"
                    showToast("已移动至 $targetDisplay")
                    if (_viewingSnippet.value?.id == snippet.id) {
                        _viewingSnippet.value = updated
                    }
                },
                onFailure = { error ->
                    showToast("移动失败: ${error.message}")
                }
            )
            _snippetToMove.value = null
        }
    }

    /**
     * 打开新建文件夹弹窗
     */
    fun openCreateFolderDialog() {
        _folderToRename.value = ""
    }

    /**
     * 打开重命名文件夹弹窗
     */
    fun openRenameFolderDialog(folder: String) {
        _folderToRename.value = folder
    }

    /**
     * 关闭重命名文件夹弹窗
     */
    fun closeRenameFolderDialog() {
        _folderToRename.value = null
    }

    /**
     * 执行重命名文件夹
     */
    fun renameFolder(oldFolder: String, newFolder: String) {
        viewModelScope.launch {
            val res = repository.renameFolder(oldFolder, newFolder)
            res.fold(
                onSuccess = { count ->
                    showToast("文件夹已重命名为「$newFolder」（更新 $count 个片段）")
                    if (_selectedFolder.value == oldFolder) {
                        _selectedFolder.value = newFolder
                    }
                },
                onFailure = { error ->
                    showToast("重命名失败: ${error.message}")
                }
            )
            _folderToRename.value = null
        }
    }

    /**
     * 打开删除/解散文件夹二次确认弹窗
     */
    fun openDeleteFolderDialog(folder: String) {
        _folderToDelete.value = folder
    }

    /**
     * 关闭删除文件夹弹窗
     */
    fun closeDeleteFolderDialog() {
        _folderToDelete.value = null
    }

    /**
     * 执行删除/解散文件夹
     * @param deleteSnippets true: 连同内部片段一并删除; false: 仅解散文件夹，片段移至根目录
     */
    fun deleteFolder(folder: String, deleteSnippets: Boolean) {
        viewModelScope.launch {
            val res = repository.deleteFolder(folder, deleteSnippets)
            res.fold(
                onSuccess = { count ->
                    val msg = if (deleteSnippets) "已删除文件夹「$folder」及 $count 个片段" else "已解散文件夹「$folder」，$count 个片段已归入根目录"
                    showToast(msg)
                    if (_selectedFolder.value == folder) {
                        _selectedFolder.value = null
                    }
                },
                onFailure = { error ->
                    showToast("删除失败: ${error.message}")
                }
            )
            _folderToDelete.value = null
        }
    }

    /**
     * 极速创建新文件夹
     * 注册到自定义文件夹中，自动加入展开集合，关闭弹窗，并恢复/维持全局全量可见模式（_selectedFolder = null），
     * 彻底根除因单文件夹过滤导致已有代码在新建后“被清空消失”的致命 Bug。
     */
    fun createFolder(folderName: String) {
        val sanitized = SnippetEntity.sanitizeFolderName(folderName)
        if (sanitized.isBlank()) {
            showToast("文件夹名称不能为空")
            return
        }
        repository.registerCustomFolder(sanitized)
        // 🌟 自动加入展开集合，方便用户在树形或手风琴中立刻看到新创建的文件夹节点
        _expandedFolders.value = _expandedFolders.value + sanitized
        // 🌟 确保全局代码不被单文件夹拦截，维持全量展示，根除已存代码片段在新建后消失的严重 Bug
        _selectedFolder.value = null
        // 🌟 干净利落地关闭新建文件夹弹窗
        _folderToRename.value = null
        showToast("已创建文件夹「$sanitized」")
    }

    fun deleteSnippet(snippet: SnippetEntity) {
        viewModelScope.launch {
            repository.deleteSnippet(snippet)
            if (_viewingSnippet.value?.id == snippet.id) {
                closeViewer()
            }
            showToast("代码片段已删除")
        }
    }

    fun toggleStar(id: Long) {
        viewModelScope.launch {
            repository.toggleStar(id)
            val updated = repository.getSnippetById(id)
            if (updated != null) {
                showToast(if (updated.isStarred) "已加入星标收藏" else "已移出收藏")
                if (_viewingSnippet.value?.id == id) {
                    _viewingSnippet.value = updated
                }
            }
        }
    }

    fun syncAll() {
        viewModelScope.launch {
            // 步骤 1：激活全局同步指示器状态并提示用户
            _isSyncing.value = true
            showToast("正在连接 Git 进行双向同步...")

            // 步骤 2：在后台 IO 协程中执行全量双向流水线（拉取、比对、推送）
            val result = repository.syncAllSnippets()
            _isSyncing.value = false

            // 步骤 3：根据密封类结果 (SyncResult) 进行模式匹配与状态分发
            when (result) {
                is SyncResult.Success -> {
                    _hasRemoteUpdate.value = false
                    _remoteCheckStatus.value = RemoteCheckStatus.UP_TO_DATE
                    showToast(result.message)
                }
                is SyncResult.Conflict -> {
                    // 若检测到远端已被他人或多端修改，弹出冲突警告并自动调起冲突裁决弹窗
                    showToast(result.message)
                    result.conflictSnippets.firstOrNull()?.let {
                        _conflictSnippet.value = it
                    }
                }
                is SyncResult.Error -> showToast("同步遇到问题: ${result.message}")
            }
        }
    }

    private var lastProbeCallTime = 0L

    /**
     * 轻量级感知远端最新提交 (Fetch 探针)
     *
     * 【Xiaomi 17 能耗与交互特性】：
     * 1. 30 秒冷却防抖：静默探针在 30 秒内仅执行一次网络 I/O，杜绝高频唤醒射频芯片；
     * 2. 完全非阻塞：网络请求走 Dispatchers.IO，绝不阻塞 Compose 120Hz 渲染；
     * 3. 弱网/断网 100% 静默兜底，不弹窗破坏用户心流。
     *
     * @param silent true: 后台静默执行，不弹 Toast 提示；false: 用户手动点击刷新，提供即时 Toast 与触感
     */
    fun checkRemoteUpdates(silent: Boolean = true) {
        val config = uiState.value.gitConfig
        if (!config.isAuthenticated || config.targetType != com.aistudio.snippetstudio.data.model.GitTargetType.GITHUB_REPO || config.repoName.isBlank()) {
            if (!silent) {
                showToast("仅在关联 GitHub 代码仓库模式下支持感知云端最新提交")
            }
            return
        }

        val now = System.currentTimeMillis()
        if (silent && (now - lastProbeCallTime < 30_000L)) {
            return
        }
        lastProbeCallTime = now

        viewModelScope.launch {
            _remoteCheckStatus.value = RemoteCheckStatus.CHECKING
            val res = repository.checkRemoteUpdates()
            res.fold(
                onSuccess = { checkResult ->
                    _lastRemoteCheckTime.value = System.currentTimeMillis()
                    when (checkResult) {
                        is RemoteCommitCheckResult.UpToDate -> {
                            _remoteCheckStatus.value = RemoteCheckStatus.UP_TO_DATE
                            _hasRemoteUpdate.value = false
                            if (!silent) {
                                showToast("已与云端最新提交保持一致")
                            }
                        }
                        is RemoteCommitCheckResult.HasUpdate -> {
                            _remoteCheckStatus.value = RemoteCheckStatus.BEHIND
                            _hasRemoteUpdate.value = true
                            _latestRemoteCommit.value = checkResult.commitSummary
                            if (!silent) {
                                showToast("发现远端新提交: ${checkResult.commitSummary.message}")
                            }
                        }
                        is RemoteCommitCheckResult.EmptyRepo -> {
                            _remoteCheckStatus.value = RemoteCheckStatus.EMPTY_REPO
                            _hasRemoteUpdate.value = false
                            if (!silent) {
                                showToast("远端仓库为空或分支尚未创建")
                            }
                        }
                        is RemoteCommitCheckResult.Failure -> {
                            _remoteCheckStatus.value = RemoteCheckStatus.ERROR
                            if (!silent) {
                                showToast("检查更新失败: ${checkResult.message}")
                            }
                        }
                    }
                },
                onFailure = { err ->
                    _lastRemoteCheckTime.value = System.currentTimeMillis()
                    _remoteCheckStatus.value = RemoteCheckStatus.ERROR
                    if (!silent) {
                        showToast("检查更新异常: ${err.message ?: "网络超时"}")
                    }
                }
            )
        }
    }

    /**
     * 一键拉取远端更新 (Pull)
     */
    fun pullRemoteUpdates() {
        syncAll()
    }


    fun syncSingleSnippet(snippet: SnippetEntity) {
        viewModelScope.launch {
            // 步骤 1：激活单文件同步状态
            _isSyncing.value = true
            showToast("正在同步到 Git 远程...")

            // 步骤 2：执行单个文件的远端推拉
            val result = repository.syncSingleSnippet(snippet)
            _isSyncing.value = false

            // 步骤 3：Result 结果折叠处理
            result.fold(
                onSuccess = { updated ->
                    showToast("同步成功! 远程链接已生成")
                    // 若用户正打开此卡片详情，原地刷新实体数据
                    if (_viewingSnippet.value?.id == updated.id) {
                        _viewingSnippet.value = updated
                    }
                },
                onFailure = { err ->
                    if (err is GitConflictException) {
                        // 命中乐观锁三向冲突：拦截静默覆盖，展开三向 Diff 冲突对话框
                        showToast("⚠️ 检测到远端代码已被修改，已安全拦截覆盖")
                        _conflictSnippet.value = err.conflictSnippet
                    } else {
                        showToast("同步失败: ${err.message}")
                    }
                }
            )
        }
    }

    // ==========================================
    // 冲突裁决与本地时光机快照操作体系
    // ==========================================

    fun openConflictDialog(snippet: SnippetEntity) {
        _conflictSnippet.value = snippet
    }

    fun closeConflictDialog() {
        _conflictSnippet.value = null
    }

    fun resolveConflictKeepLocal(snippetId: Long) {
        viewModelScope.launch {
            // 裁决分支 A：以本地为准强制覆盖远端（Ours Win）
            val res = repository.resolveConflictKeepLocal(snippetId)
            closeConflictDialog()
            res.fold(
                onSuccess = { updated ->
                    if (_viewingSnippet.value?.id == snippetId) {
                        _viewingSnippet.value = updated
                    }
                    showToast("已保留本地修改并覆盖云端")
                },
                onFailure = { err ->
                    showToast("推送失败: ${err.message}")
                }
            )
        }
    }

    fun resolveConflictUseRemote(snippetId: Long) {
        viewModelScope.launch {
            // 裁决分支 B：采用云端版本（Theirs Win），覆盖前自动将本地内容存为快照
            val res = repository.resolveConflictUseRemote(snippetId)
            closeConflictDialog()
            res.fold(
                onSuccess = { updated ->
                    if (_viewingSnippet.value?.id == snippetId) {
                        _viewingSnippet.value = updated
                    }
                    showToast("已采用云端最新版本，本地原内容已安全转存为快照")
                },
                onFailure = { err ->
                    showToast("裁决失败: ${err.message}")
                }
            )
        }
    }

    fun resolveConflictKeepBoth(snippetId: Long) {
        viewModelScope.launch {
            // 裁决分支 C：两者兼留，本地版本保持不变，同时将远端内容另存为新片段副本
            val res = repository.resolveConflictKeepBoth(snippetId)
            closeConflictDialog()
            res.fold(
                onSuccess = { (local, copy) ->
                    if (_viewingSnippet.value?.id == snippetId) {
                        _viewingSnippet.value = local
                    }
                    showToast("两者兼留：已另存副本「${copy.title}」")
                },
                onFailure = { err ->
                    showToast("裁决失败: ${err.message}")
                }
            )
        }
    }

    fun openSnapshotHistory(snippet: SnippetEntity) {
        _snapshotHistorySnippet.value = snippet
        viewModelScope.launch {
            repository.getSnapshotsForSnippet(snippet.id).collect { list ->
                _currentSnapshots.value = list
            }
        }
    }

    fun closeSnapshotHistory() {
        _snapshotHistorySnippet.value = null
        _currentSnapshots.value = emptyList()
    }

    fun restoreSnapshot(snippetId: Long, snapshot: com.aistudio.snippetstudio.data.model.SnippetSnapshotEntity) {
        viewModelScope.launch {
            val res = repository.restoreSnapshot(snippetId, snapshot)
            closeSnapshotHistory()
            res.fold(
                onSuccess = { updated ->
                    if (_viewingSnippet.value?.id == snippetId) {
                        _viewingSnippet.value = updated
                    }
                    if (_editingSnippet.value?.id == snippetId) {
                        _editingSnippet.value = updated
                    }
                    showToast("已成功还原到历史版本并留存备份快照")
                },
                onFailure = { err ->
                    showToast("还原失败: ${err.message}")
                }
            )
        }
    }

    fun testGitAuth(token: String) {
        viewModelScope.launch {
            _isTestingAuth.value = true
            showToast("正在验证 GitHub Token...")
            val result = repository.testGitConnection(token)
            _isTestingAuth.value = false
            result.fold(
                onSuccess = { config ->
                    showToast("认证成功! 欢迎 @${config.username}")
                },
                onFailure = { err ->
                    showToast("认证失败: ${err.message}")
                }
            )
        }
    }

    fun updateGitConfig(config: GitConfig) {
        viewModelScope.launch {
            repository.updateGitConfig(config)
            showToast("Git 配置已更新")
        }
    }

    /**
     * 触发远程代码仓库连通性探针校验
     */
    fun verifyRepository(
        repoName: String,
        branch: String,
        onSuccess: (GitConfig) -> Unit = {},
        onError: (Throwable) -> Unit = {}
    ) {
        viewModelScope.launch {
            showToast("正在探测远程仓库连通性...")
            val result = repository.verifyRepository(repoName, branch)
            result.fold(
                onSuccess = { config ->
                    showToast("仓库连通成功! 已锁定绑定状态")
                    onSuccess(config)
                },
                onFailure = { err ->
                    showToast("校验失败: ${err.message}")
                    onError(err)
                }
            )
        }
    }

    /**
     * 在 GitHub 上一键创建私有仓库并直接绑定
     */
    fun createAndBindRepository(
        repoName: String,
        branch: String,
        onDone: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        viewModelScope.launch {
            showToast("正在 GitHub 上创建私有仓库...")
            val result = repository.createAndBindRepository(repoName, branch)
            result.fold(
                onSuccess = { config ->
                    showToast("私有仓库创建并绑定成功!")
                    onDone(true, "创建成功")
                },
                onFailure = { err ->
                    showToast("创建失败: ${err.message}")
                    onDone(false, err.message ?: "创建失败")
                }
            )
        }
    }

    /**
     * 断开与 GitHub 的连接，清除凭证并给出提示
     */
    fun disconnectGit() {
        viewModelScope.launch {
            repository.clearGitAuth()
            showToast("已成功断开 GitHub 连接")
        }
    }

    fun updateTheme(theme: CodeThemeType) {
        viewModelScope.launch {
            repository.updateTheme(theme)
            showToast("代码着色主题切换为 ${theme.displayName}")
        }
    }

    fun updateCodeFont(font: CodeFontType) {
        viewModelScope.launch {
            repository.updateCodeFont(font)
            showToast("代码显示字体已切换为 ${font.displayName}")
        }
    }

    fun setAppThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repository.updateAppThemeMode(mode)
            val msg = when (mode) {
                AppThemeMode.SYSTEM -> "已设置为跟随系统外观"
                AppThemeMode.LIGHT -> "已切换为明亮白昼模式"
                AppThemeMode.DARK -> "已切换为暗夜深色模式"
            }
            showToast(msg)
        }
    }

    fun setAtmosphereTheme(theme: AtmosphereTheme) {
        viewModelScope.launch {
            repository.updateAtmosphereTheme(theme)
            showToast("已应用「${theme.displayName}」环境流光")
        }
    }

    /**
     * 设置 Material You 动态壁纸取色开关
     *
     * @param enabled true 启用（Android 12+ 设备专享）；false 回归定制品牌配色
     */
    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            repository.setDynamicColor(enabled)
            showToast(if (enabled) "已启用 Material You 动态壁纸取色" else "已恢复品牌定制配色方案")
        }
    }

    /**
     * 切换全局品牌配色主题
     * 若当前处于 Material You 壁纸取色状态，主动切换品牌配色时自动退出壁纸取色，确保所选主题即刻生效
     *
     * @param theme 目标配色方案（5 套预设之一）
     */
    fun setAppColorTheme(theme: AppColorTheme) {
        viewModelScope.launch {
            val wasDynamicColor = uiState.value.isDynamicColor
            if (wasDynamicColor) {
                // 自动解除壁纸动态取色短路，使品牌色无缝接管
                repository.setDynamicColor(false)
                repository.updateAppColorTheme(theme)
                showToast("已切换为「${theme.displayName}」（已退出壁纸动态取色）")
            } else {
                repository.updateAppColorTheme(theme)
                showToast("已切换为「${theme.displayName}」配色方案")
            }
        }
    }

    /**
     * 一键应用主题套装联动包
     * 同时更新品牌配色、环境氛围与代码高亮三个维度，提供整体一致的视觉体验
     * 若当前处于壁纸取色状态，自动联动退出以确保套装色彩 100% 完整生效
     *
     * @param bundle 目标主题套装 [ThemeBundle]
     */
    fun applyThemeBundle(bundle: ThemeBundle) {
        viewModelScope.launch {
            if (uiState.value.isDynamicColor) {
                repository.setDynamicColor(false)
            }
            // 并行触发三个维度的持久化，响应式管道会自动下发至 UI
            repository.updateAppColorTheme(bundle.colorTheme)
            repository.updateAtmosphereTheme(bundle.atmosphereTheme)
            repository.updateTheme(bundle.codeTheme)
            showToast("已应用「${bundle.displayName}」主题套装")
        }
    }

    fun toggleAppThemeMode(isCurrentDark: Boolean) {
        viewModelScope.launch {
            val nextMode = if (isCurrentDark) AppThemeMode.LIGHT else AppThemeMode.DARK
            repository.updateAppThemeMode(nextMode)
            showToast(if (nextMode == AppThemeMode.DARK) "已切换为暗夜深色模式" else "已切换为明亮白昼模式")
        }
    }

    /**
     * 切换仿生触觉反馈总开关
     */
    fun toggleHapticFeedback() {
        val nextState = !uiState.value.isHapticFeedbackEnabled
        setHapticFeedbackEnabled(nextState)
    }

    /**
     * 显式设置仿生触觉反馈状态
     *
     * @param enabled true 开启 CyberEngine 仿生线性马达振动，false 全局物理静默
     */
    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setHapticEnabled(enabled)
            showToast(if (enabled) "仿生触觉反馈已开启" else "仿生触觉反馈已关闭")
        }
    }

    /**
     * 切换代码自动折行偏好并持久化
     */
    fun toggleWordWrap() {
        val next = !uiState.value.isWordWrap
        setWordWrap(next)
    }

    /**
     * 设置代码自动折行偏好并持久化
     */
    fun setWordWrap(enabled: Boolean) {
        viewModelScope.launch {
            repository.setWordWrap(enabled)
            showToast(if (enabled) "已开启自动折行" else "已切换横向滚动")
        }
    }

    /**
     * 快捷循环切换代码空格渲染模式 (对标 VS Code)
     * 切换路径：关闭 -> 边界缩进 (推荐) -> 全部显示 -> 关闭
     */
    fun cycleWhitespaceMode() {
        val next = uiState.value.whitespaceMode.cycleNext()
        setWhitespaceMode(next)
    }

    /**
     * 设置代码空格渲染模式并持久化
     *
     * @param mode 空格显示模式 [CodeWhitespaceMode]
     */
    fun setWhitespaceMode(mode: CodeWhitespaceMode) {
        viewModelScope.launch {
            repository.setWhitespaceMode(mode)
            showToast("空格显示：${mode.displayName}")
        }
    }

    /**
     * 别名方法：与 Settings 页面参数签名对齐
     */
    fun updateWhitespaceMode(mode: CodeWhitespaceMode) {
        setWhitespaceMode(mode)
    }

    /**
     * 设置点击展开 HTML 卡片时的默认打开方式并持久化
     *
     * @param openPreview true 默认进入网页预览，false 默认进入代码查看
     */
    fun setHtmlDefaultOpenPreview(openPreview: Boolean) {
        viewModelScope.launch {
            repository.setHtmlDefaultOpenPreview(openPreview)
            showToast(if (openPreview) "HTML 卡片默认：网页预览" else "HTML 卡片默认：代码查看")
        }
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            showToast("本地代码片段与同步记录已全部清空")
        }
    }

    /**
     * 一键按需载入官方演示示例代码
     */
    fun loadSampleSnippets() {
        viewModelScope.launch {
            val count = repository.loadSampleSnippets()
            showToast("已成功载入 $count 个演示示例")
        }
    }
}
