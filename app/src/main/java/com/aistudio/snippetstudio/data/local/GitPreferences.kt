package com.aistudio.snippetstudio.data.local

import android.content.Context
import android.content.SharedPreferences
import com.aistudio.snippetstudio.data.model.AppColorTheme
import com.aistudio.snippetstudio.data.model.AppThemeMode
import com.aistudio.snippetstudio.data.model.AtmosphereTheme
import com.aistudio.snippetstudio.data.model.CodeFontType
import com.aistudio.snippetstudio.data.model.CodeThemeType
import com.aistudio.snippetstudio.data.model.CodeWhitespaceMode
import com.aistudio.snippetstudio.data.model.FolderLayoutMode
import com.aistudio.snippetstudio.data.model.ModernFolderStyle
import com.aistudio.snippetstudio.data.model.GitConfig
import com.aistudio.snippetstudio.data.model.GitTargetType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * =========================================================================================
 * 架构分层：本地数据持久层 (Local Data Layer)
 * 模块定位：偏好设置与安全凭证持久化仓库 (Preferences & Secrets Repository)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 响应式偏好设计模式 (Reactive SharedPreferences)：
 *    - 传统的 Android [SharedPreferences] 仅支持同步的键值读取，在配合 Jetpack Compose 时，
 *      无法在数值改变时自发通知 UI 重组。
 *    - 本类通过为每个配置项挂载一个内部 [MutableStateFlow] 并向外暴露只读的 [StateFlow]，
 *      在 `apply()` 写入磁盘的同时发射新状态，使 Compose 组件（如 `collectAsState()`）能够实时捕获配置变更。
 * 2. 异步提交规范 (`apply()` vs `commit()`)：
 *    - 所有写入操作强制使用 `apply()`（异步提交到后台磁盘 IO 线程），
 *      严禁使用会阻塞当前调用线程导致主线程掉帧甚至 ANR 的 `commit()`。
 * 3. 离线优先中的“墓碑机制” (Tombstone Pattern)：
 *    - 在弱网或离线环境下，若用户在本地删除了某个已同步至 GitHub 的代码片段，系统不能简单将其擦除；
 *    - 否则当下一次从云端执行 `Pull` 拉取时，由于云端仍存在该文件，会导致已删除的代码“死而复生”；
 *    - 本类通过持久化保存“待清理墓碑集合”（[pending_remote_deletions]），
 *      确保在下一次联网同步时，将删除意图传达给 GitHub API 并在远端彻底销毁。
 * =========================================================================================
 */
class GitPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("snippet_git_prefs", Context.MODE_PRIVATE)

    private val _gitConfigFlow = MutableStateFlow(loadConfig())
    val gitConfigFlow: StateFlow<GitConfig> = _gitConfigFlow.asStateFlow()

    private val _themeFlow = MutableStateFlow(loadTheme())
    val themeFlow: StateFlow<CodeThemeType> = _themeFlow.asStateFlow()

    private val _codeFontFlow = MutableStateFlow(loadCodeFont())
    val codeFontFlow: StateFlow<CodeFontType> = _codeFontFlow.asStateFlow()

    private val _appThemeModeFlow = MutableStateFlow(loadAppThemeMode())
    val appThemeModeFlow: StateFlow<AppThemeMode> = _appThemeModeFlow.asStateFlow()

    private val _atmosphereThemeFlow = MutableStateFlow(loadAtmosphereTheme())
    val atmosphereThemeFlow: StateFlow<AtmosphereTheme> = _atmosphereThemeFlow.asStateFlow()

    private val _isCompactViewFlow = MutableStateFlow(loadIsCompactView())
    val isCompactViewFlow: StateFlow<Boolean> = _isCompactViewFlow.asStateFlow()

    private val _isMasonryViewFlow = MutableStateFlow(loadIsMasonryView())
    val isMasonryViewFlow: StateFlow<Boolean> = _isMasonryViewFlow.asStateFlow()

    private val _folderLayoutModeFlow = MutableStateFlow(loadFolderLayoutMode())
    val folderLayoutModeFlow: StateFlow<FolderLayoutMode> = _folderLayoutModeFlow.asStateFlow()

    private val _modernFolderStyleFlow = MutableStateFlow(loadModernFolderStyle())
    val modernFolderStyleFlow: StateFlow<ModernFolderStyle> = _modernFolderStyleFlow.asStateFlow()

    private val _localFolderUriFlow = MutableStateFlow(prefs.getString("local_folder_uri", null))
    val localFolderUriFlow: StateFlow<String?> = _localFolderUriFlow.asStateFlow()

    private val _localFolderNameFlow = MutableStateFlow(prefs.getString("local_folder_name", null))
    val localFolderNameFlow: StateFlow<String?> = _localFolderNameFlow.asStateFlow()

    private val _isLocalFolderEnabledFlow = MutableStateFlow(prefs.getBoolean("is_local_folder_enabled", false))
    val isLocalFolderEnabledFlow: StateFlow<Boolean> = _isLocalFolderEnabledFlow.asStateFlow()

    private val _isHapticEnabledFlow = MutableStateFlow(loadIsHapticEnabled())
    val isHapticEnabledFlow: StateFlow<Boolean> = _isHapticEnabledFlow.asStateFlow()

    private val _isWordWrapFlow = MutableStateFlow(loadIsWordWrap())
    val isWordWrapFlow: StateFlow<Boolean> = _isWordWrapFlow.asStateFlow()

    private val _whitespaceModeFlow = MutableStateFlow(loadWhitespaceMode())
    val whitespaceModeFlow: StateFlow<CodeWhitespaceMode> = _whitespaceModeFlow.asStateFlow()

    /** 点击展开 HTML 卡片时默认是否直接进入网页预览（true: 网页预览，false: 代码查看） */
    private val _htmlDefaultOpenPreviewFlow = MutableStateFlow(loadHtmlDefaultOpenPreview())
    val htmlDefaultOpenPreviewFlow: StateFlow<Boolean> = _htmlDefaultOpenPreviewFlow.asStateFlow()

    /** 全局实时透底毛玻璃特效开关（默认开启，Android 12+ 走硬件 RenderEffect） */
    private val _isGlassBlurEnabledFlow = MutableStateFlow(loadIsGlassBlurEnabled())
    val isGlassBlurEnabledFlow: StateFlow<Boolean> = _isGlassBlurEnabledFlow.asStateFlow()

    // Material You 动态壁纸取色开关（Android 12+ 专属）
    private val _isDynamicColorFlow = MutableStateFlow(loadIsDynamicColor())
    val isDynamicColorFlow: StateFlow<Boolean> = _isDynamicColorFlow.asStateFlow()

    /**
     * 从持久化存储读取 Material You 动态取色开关状态
     * 默认关闭，以维持 SnippetStudio 定制科技感调性；用户可在设置页主动开启
     */
    private fun loadIsDynamicColor(): Boolean {
        return prefs.getBoolean("app_dynamic_color_enabled", false)
    }

    /**
     * 保存 Material You 动态壁纸取色开关状态
     *
     * @param enabled true 开启 Android 12+ 动态壁纸色彩提取；false 使用品牌自定义配色
     */
    fun saveIsDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean("app_dynamic_color_enabled", enabled).apply()
        _isDynamicColorFlow.value = enabled
    }

    // 全局品牌配色主题偏好
    private val _appColorThemeFlow = MutableStateFlow(loadAppColorTheme())
    val appColorThemeFlow: StateFlow<AppColorTheme> = _appColorThemeFlow.asStateFlow()

    /**
     * 从持久化存储读取用户选定的全局品牌配色方案
     * 默认使用 HYPER_WARM（暖阳纸感）轻快主题
     */
    private fun loadAppColorTheme(): AppColorTheme {
        val themeStr = prefs.getString("app_color_theme", AppColorTheme.HYPER_WARM.name)
        return try {
            AppColorTheme.valueOf(themeStr ?: AppColorTheme.HYPER_WARM.name)
        } catch (e: Exception) {
            AppColorTheme.HYPER_WARM
        }
    }

    /**
     * 持久化保存用户选定的全局品牌配色方案
     *
     * @param theme 目标品牌配色方案枚举
     */
    fun saveAppColorTheme(theme: AppColorTheme) {
        prefs.edit().putString("app_color_theme", theme.name).apply()
        _appColorThemeFlow.value = theme
    }

    init {
        // 启动时将本地持久化的触觉开关偏好同步至仿生触觉引擎全局总闸
        com.aistudio.snippetstudio.ui.util.AppHapticFeedback.isGlobalHapticsEnabled = loadIsHapticEnabled()
    }

    private fun loadIsHapticEnabled(): Boolean {
        return prefs.getBoolean("app_haptic_feedback_enabled", true)
    }

    private fun loadIsWordWrap(): Boolean {
        return prefs.getBoolean("code_editor_word_wrap", false)
    }

    private fun loadWhitespaceMode(): CodeWhitespaceMode {
        val modeStr = prefs.getString("code_editor_whitespace_mode", CodeWhitespaceMode.NONE.id)
        return CodeWhitespaceMode.fromId(modeStr)
    }

    /**
     * 读取 HTML 卡片默认打开方式偏好
     * 默认返回 true（直接进入网页预览），与现有默认交互保持向后兼容
     */
    private fun loadHtmlDefaultOpenPreview(): Boolean {
        return prefs.getBoolean("html_default_open_preview", true)
    }

    private fun loadFolderLayoutMode(): FolderLayoutMode {
        val modeStr = prefs.getString("files_folder_layout_mode", FolderLayoutMode.MODERN.name)
        return try {
            FolderLayoutMode.valueOf(modeStr ?: FolderLayoutMode.MODERN.name)
        } catch (e: Exception) {
            FolderLayoutMode.MODERN
        }
    }

    private fun loadModernFolderStyle(): ModernFolderStyle {
        val styleStr = prefs.getString("files_modern_folder_style", ModernFolderStyle.ACCORDION.name)
        return try {
            ModernFolderStyle.valueOf(styleStr ?: ModernFolderStyle.ACCORDION.name)
        } catch (e: Exception) {
            ModernFolderStyle.ACCORDION
        }
    }

    private fun loadIsCompactView(): Boolean {
        return prefs.getBoolean("files_is_compact_view", false)
    }

    /**
     * 读取双列瀑布流网格视图开关偏好（默认关闭，即采用轻盈单列笔记卡片）
     */
    private fun loadIsMasonryView(): Boolean {
        return prefs.getBoolean("files_is_masonry_view", false)
    }

    private fun loadAppThemeMode(): AppThemeMode {
        val modeStr = prefs.getString("app_night_mode_setting", AppThemeMode.SYSTEM.name)
        return try {
            AppThemeMode.valueOf(modeStr ?: AppThemeMode.SYSTEM.name)
        } catch (e: Exception) {
            AppThemeMode.SYSTEM
        }
    }

    private fun loadAtmosphereTheme(): AtmosphereTheme {
        val themeStr = prefs.getString("app_atmosphere_theme_setting", AtmosphereTheme.HYPER_CLEAN.name)
        return try {
            AtmosphereTheme.valueOf(themeStr ?: AtmosphereTheme.HYPER_CLEAN.name)
        } catch (e: Exception) {
            AtmosphereTheme.HYPER_CLEAN
        }
    }

    private fun loadConfig(): GitConfig {
        val targetTypeStr = prefs.getString("git_target_type", GitTargetType.GITHUB_GIST.name)
        val targetType = try {
            GitTargetType.valueOf(targetTypeStr ?: GitTargetType.GITHUB_GIST.name)
        } catch (e: Exception) {
            GitTargetType.GITHUB_GIST
        }

        return GitConfig(
            token = SecretPreferenceCipher.readAndMigrate(prefs, "git_token"),
            username = prefs.getString("git_username", "") ?: "",
            targetType = targetType,
            repoOwner = prefs.getString("git_repo_owner", "") ?: "",
            repoName = prefs.getString("git_repo_name", "snippet-studio-vault") ?: "snippet-studio-vault",
            branch = prefs.getString("git_branch", "main") ?: "main",
            autoSyncOnSave = prefs.getBoolean("git_auto_sync", false),
            isPrivateGist = prefs.getBoolean("git_private_gist", true),
            lastSyncTime = prefs.getLong("git_last_sync_time", 0L),
            avatarUrl = prefs.getString("git_avatar_url", null),
            publicGistsCount = prefs.getInt("git_public_gists", 0),
            isAuthenticated = prefs.getBoolean("git_is_authenticated", false),
            isRepoVerified = prefs.getBoolean("git_is_repo_verified", false)
        )
    }

    private fun loadTheme(): CodeThemeType {
        // 一次性迁移旧版覆盖安装残留的静态暗色代码主题至 AUTO_FOLLOW，使浅色/暗色 App 默认保持同色温；
        // 迁移完成后永久尊重用户后续手动切换的独立暗色或浅色代码主题。
        if (!prefs.getBoolean("code_theme_auto_follow_migrated_v1", false)) {
            prefs.edit()
                .putString("app_code_theme", CodeThemeType.AUTO_FOLLOW.name)
                .putBoolean("code_theme_auto_follow_migrated_v1", true)
                .apply()
            return CodeThemeType.AUTO_FOLLOW
        }
        val themeStr = prefs.getString("app_code_theme", CodeThemeType.AUTO_FOLLOW.name)
        return try {
            CodeThemeType.valueOf(themeStr ?: CodeThemeType.AUTO_FOLLOW.name)
        } catch (e: Exception) {
            CodeThemeType.AUTO_FOLLOW
        }
    }

    private fun loadCodeFont(): CodeFontType {
        val fontStr = prefs.getString("app_code_font", CodeFontType.SYSTEM_MONOSPACE.name)
        return try {
            CodeFontType.valueOf(fontStr ?: CodeFontType.SYSTEM_MONOSPACE.name)
        } catch (e: Exception) {
            CodeFontType.SYSTEM_MONOSPACE
        }
    }

    /**
     * 持久化保存最新的 GitHub 账户与同步配置
     *
     * @param config 包含 PAT 令牌、用户名与仓库信息的 [GitConfig] 实体
     */
    fun saveConfig(config: GitConfig) {
        prefs.edit()
            .putString("git_token", SecretPreferenceCipher.encrypt(config.token))
            .putString("git_username", config.username)
            .putString("git_target_type", config.targetType.name)
            .putString("git_repo_owner", config.repoOwner)
            .putString("git_repo_name", config.repoName)
            .putString("git_branch", config.branch)
            .putBoolean("git_auto_sync", config.autoSyncOnSave)
            .putBoolean("git_private_gist", config.isPrivateGist)
            .putLong("git_last_sync_time", config.lastSyncTime)
            .putString("git_avatar_url", config.avatarUrl)
            .putInt("git_public_gists", config.publicGistsCount)
            .putBoolean("git_is_authenticated", config.isAuthenticated)
            .putBoolean("git_is_repo_verified", config.isRepoVerified)
            .apply()
        _gitConfigFlow.value = config
    }

    /**
     * 保存代码语法高亮主题偏好
     */
    fun saveTheme(theme: CodeThemeType) {
        prefs.edit()
            .putString("app_code_theme", theme.name)
            .putBoolean("code_theme_auto_follow_migrated_v1", true)
            .apply()
        _themeFlow.value = theme
    }

    /**
     * 保存等宽字体排版偏好
     */
    fun saveCodeFont(font: CodeFontType) {
        prefs.edit().putString("app_code_font", font.name).apply()
        _codeFontFlow.value = font
    }

    /**
     * 保存深浅色全局外观模式（跟随系统/明亮/深色）
     */
    fun saveAppThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("app_night_mode_setting", mode.name).apply()
        _appThemeModeFlow.value = mode
    }

    /**
     * 保存全景流光氛围渐变主题偏好
     */
    fun saveAtmosphereTheme(theme: AtmosphereTheme) {
        prefs.edit().putString("app_atmosphere_theme_setting", theme.name).apply()
        _atmosphereThemeFlow.value = theme
    }

    /**
     * 保存文件列表紧凑模式开关偏好
     */
    fun saveIsCompactView(isCompact: Boolean) {
        prefs.edit().putBoolean("files_is_compact_view", isCompact).apply()
        _isCompactViewFlow.value = isCompact
    }

    /**
     * 保存双列笔记瀑布流视图开关偏好
     */
    fun saveIsMasonryView(isMasonry: Boolean) {
        prefs.edit().putBoolean("files_is_masonry_view", isMasonry).apply()
        _isMasonryViewFlow.value = isMasonry
    }

    /**
     * 保存文件主架构布局（现代化视图 / 极客资源管理器树）
     */
    fun saveFolderLayoutMode(mode: FolderLayoutMode) {
        prefs.edit().putString("files_folder_layout_mode", mode.name).apply()
        _folderLayoutModeFlow.value = mode
    }

    /**
     * 保存现代化视图下的子样式（手风琴折叠 / 画廊卡片）
     */
    fun saveModernFolderStyle(style: ModernFolderStyle) {
        prefs.edit().putString("files_modern_folder_style", style.name).apply()
        _modernFolderStyleFlow.value = style
    }

    /**
     * 保存用户选定并授权的 SAF 物理根目录 Uri 与目录名称
     *
     * @param uriString DocumentFile tree Uri 字符串
     * @param folderName 目录直观展示名称
     */
    fun saveLocalFolder(uriString: String, folderName: String) {
        prefs.edit()
            .putString("local_folder_uri", uriString)
            .putString("local_folder_name", folderName)
            .putBoolean("is_local_folder_enabled", true)
            .apply()
        _localFolderUriFlow.value = uriString
        _localFolderNameFlow.value = folderName
        _isLocalFolderEnabledFlow.value = true
    }

    /**
     * 启用或停用物理本地磁盘同步模式
     */
    fun setLocalFolderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("is_local_folder_enabled", enabled).apply()
        _isLocalFolderEnabledFlow.value = enabled
    }

    /**
     * 保存仿生触觉反馈总开关偏好并实时同步硬件中枢
     *
     * @param enabled true 开启 CyberEngine 仿生线性马达振动，false 全局物理静默
     */
    fun saveIsHapticEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("app_haptic_feedback_enabled", enabled).apply()
        _isHapticEnabledFlow.value = enabled
        com.aistudio.snippetstudio.ui.util.AppHapticFeedback.isGlobalHapticsEnabled = enabled
    }

    /**
     * 保存代码编辑器与查看器的自动折行状态偏好
     *
     * @param enabled true 开启自动软折行，false 单行横向滚动
     */
    fun saveIsWordWrap(enabled: Boolean) {
        prefs.edit().putBoolean("code_editor_word_wrap", enabled).apply()
        _isWordWrapFlow.value = enabled
    }

    /**
     * 保存代码编辑区与查看区的空格渲染模式偏好 (对标 VS Code)
     *
     * @param mode 空格显示模式 [CodeWhitespaceMode]
     */
    fun saveWhitespaceMode(mode: CodeWhitespaceMode) {
        prefs.edit().putString("code_editor_whitespace_mode", mode.id).apply()
        _whitespaceModeFlow.value = mode
    }

    /**
     * 持久化保存 HTML 卡片默认打开方式偏好
     *
     * @param openPreview true 默认直接进入网页预览，false 默认直接进入代码查看
     */
    fun saveHtmlDefaultOpenPreview(openPreview: Boolean) {
        prefs.edit().putBoolean("html_default_open_preview", openPreview).apply()
        _htmlDefaultOpenPreviewFlow.value = openPreview
    }

    fun loadIsGlassBlurEnabled(): Boolean {
        return prefs.getBoolean("is_glass_blur_enabled", true)
    }

    fun saveIsGlassBlurEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("is_glass_blur_enabled", enabled).apply()
        _isGlassBlurEnabledFlow.value = enabled
    }

    /**
     * 解绑当前授权的本地文件夹
     */
    fun clearLocalFolder() {
        prefs.edit()
            .remove("local_folder_uri")
            .remove("local_folder_name")
            .putBoolean("is_local_folder_enabled", false)
            .apply()
        _localFolderUriFlow.value = null
        _localFolderNameFlow.value = null
        _isLocalFolderEnabledFlow.value = false
    }

    /**
     * 清除本地存储的 GitHub 认证令牌与用户信息
     */
    fun clearAuth() {
        prefs.edit()
            .remove("git_token")
            .remove("git_username")
            .remove("git_avatar_url")
            .remove("git_is_authenticated")
            .remove("git_is_repo_verified")
            .remove("git_last_synced_commit_sha")
            .remove("git_last_remote_etag")
            .apply()
        _gitConfigFlow.value = loadConfig()
    }

    // 待清理远端删除墓碑响应式流 (Tombstone Flow)
    private val _pendingDeletionsFlow = MutableStateFlow(getPendingRemoteDeletions())
    val pendingDeletionsFlow: StateFlow<Set<String>> = _pendingDeletionsFlow.asStateFlow()

    /**
     * 添加待删除远端对象的墓碑记录 (Tombstone)，防御离线删除导致的死而复生
     * @param tombstoneKey 标识格式："gist:GIST_ID" 或 "repo:FILE_NAME"
     */
    fun addPendingRemoteDeletion(tombstoneKey: String) {
        val current = prefs.getStringSet("pending_remote_deletions", emptySet()) ?: emptySet()
        val updated = HashSet(current).apply { add(tombstoneKey) }
        prefs.edit().putStringSet("pending_remote_deletions", updated).apply()
        _pendingDeletionsFlow.value = updated
    }

    /**
     * 获取所有尚未从 GitHub 远端清理的墓碑集合
     */
    fun getPendingRemoteDeletions(): Set<String> {
        return prefs.getStringSet("pending_remote_deletions", emptySet()) ?: emptySet()
    }

    /**
     * 移除已被远端成功删除的墓碑记录
     */
    fun removePendingRemoteDeletion(tombstoneKey: String) {
        val current = prefs.getStringSet("pending_remote_deletions", emptySet()) ?: emptySet()
        if (current.contains(tombstoneKey)) {
            val updated = HashSet(current).apply { remove(tombstoneKey) }
            prefs.edit().putStringSet("pending_remote_deletions", updated).apply()
            _pendingDeletionsFlow.value = updated
        }
    }

    // =========================================================================
    // 轻量 Fetch 探针基准信息持久化 (Commit SHA & ETag)
    // =========================================================================

    /**
     * 读取本地最后一次成功对账或拉取的远端 Commit SHA
     */
    fun getLastSyncedCommitSha(): String? {
        return prefs.getString("git_last_synced_commit_sha", null)
    }

    /**
     * 保存本地最后一次成功对账或拉取的远端 Commit SHA
     */
    fun saveLastSyncedCommitSha(sha: String?) {
        prefs.edit().putString("git_last_synced_commit_sha", sha).apply()
    }

    /**
     * 读取本地最后一次探测的 ETag
     */
    fun getLastRemoteEtag(): String? {
        return prefs.getString("git_last_remote_etag", null)
    }

    /**
     * 保存本地最后一次探测的 ETag
     */
    fun saveLastRemoteEtag(etag: String?) {
        prefs.edit().putString("git_last_remote_etag", etag).apply()
    }
}

