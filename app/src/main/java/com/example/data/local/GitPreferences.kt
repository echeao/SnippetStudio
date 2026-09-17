package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AppThemeMode
import com.example.data.model.AtmosphereTheme
import com.example.data.model.CodeFontType
import com.example.data.model.CodeThemeType
import com.example.data.model.FolderLayoutMode
import com.example.data.model.ModernFolderStyle
import com.example.data.model.GitConfig
import com.example.data.model.GitTargetType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

    init {
        // 启动时将本地持久化的触觉开关偏好同步至仿生触觉引擎全局总闸
        com.example.ui.util.AppHapticFeedback.isGlobalHapticsEnabled = loadIsHapticEnabled()
    }

    private fun loadIsHapticEnabled(): Boolean {
        return prefs.getBoolean("app_haptic_feedback_enabled", true)
    }

    private fun loadIsWordWrap(): Boolean {
        return prefs.getBoolean("code_editor_word_wrap", false)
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

    private fun loadAppThemeMode(): AppThemeMode {
        val modeStr = prefs.getString("app_night_mode_setting", AppThemeMode.SYSTEM.name)
        return try {
            AppThemeMode.valueOf(modeStr ?: AppThemeMode.SYSTEM.name)
        } catch (e: Exception) {
            AppThemeMode.SYSTEM
        }
    }

    private fun loadAtmosphereTheme(): AtmosphereTheme {
        val themeStr = prefs.getString("app_atmosphere_theme_setting", AtmosphereTheme.DAWN.name)
        return try {
            AtmosphereTheme.valueOf(themeStr ?: AtmosphereTheme.DAWN.name)
        } catch (e: Exception) {
            AtmosphereTheme.DAWN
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
            token = prefs.getString("git_token", "") ?: "",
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
        val themeStr = prefs.getString("app_code_theme", CodeThemeType.TOKYO_NIGHT.name)
        return try {
            CodeThemeType.valueOf(themeStr ?: CodeThemeType.TOKYO_NIGHT.name)
        } catch (e: Exception) {
            CodeThemeType.TOKYO_NIGHT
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

    fun saveConfig(config: GitConfig) {
        prefs.edit()
            .putString("git_token", config.token)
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

    fun saveTheme(theme: CodeThemeType) {
        prefs.edit().putString("app_code_theme", theme.name).apply()
        _themeFlow.value = theme
    }

    fun saveCodeFont(font: CodeFontType) {
        prefs.edit().putString("app_code_font", font.name).apply()
        _codeFontFlow.value = font
    }

    fun saveAppThemeMode(mode: AppThemeMode) {
        prefs.edit().putString("app_night_mode_setting", mode.name).apply()
        _appThemeModeFlow.value = mode
    }

    fun saveAtmosphereTheme(theme: AtmosphereTheme) {
        prefs.edit().putString("app_atmosphere_theme_setting", theme.name).apply()
        _atmosphereThemeFlow.value = theme
    }

    fun saveIsCompactView(isCompact: Boolean) {
        prefs.edit().putBoolean("files_is_compact_view", isCompact).apply()
        _isCompactViewFlow.value = isCompact
    }

    fun saveFolderLayoutMode(mode: FolderLayoutMode) {
        prefs.edit().putString("files_folder_layout_mode", mode.name).apply()
        _folderLayoutModeFlow.value = mode
    }

    fun saveModernFolderStyle(style: ModernFolderStyle) {
        prefs.edit().putString("files_modern_folder_style", style.name).apply()
        _modernFolderStyleFlow.value = style
    }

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
        com.example.ui.util.AppHapticFeedback.isGlobalHapticsEnabled = enabled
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

    fun clearAuth() {
        prefs.edit()
            .remove("git_token")
            .remove("git_username")
            .remove("git_avatar_url")
            .remove("git_is_authenticated")
            .remove("git_is_repo_verified")
            .apply()
        _gitConfigFlow.value = loadConfig()
    }

    /**
     * 添加待删除远端对象的墓碑记录 (Tombstone)，防御离线删除导致的死而复生
     * @param tombstoneKey 标识格式："gist:GIST_ID" 或 "repo:FILE_NAME"
     */
    fun addPendingRemoteDeletion(tombstoneKey: String) {
        val current = prefs.getStringSet("pending_remote_deletions", emptySet()) ?: emptySet()
        val updated = HashSet(current).apply { add(tombstoneKey) }
        prefs.edit().putStringSet("pending_remote_deletions", updated).apply()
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
        }
    }
}
