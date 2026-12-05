package com.aistudio.snippetstudio.data.local

import android.content.Context
import android.content.SharedPreferences
import com.aistudio.snippetstudio.data.model.AiConfig
import com.aistudio.snippetstudio.data.model.AiProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * =========================================================================================
 * 架构分层：本地数据持久层 (Local Data Layer)
 * 模块定位：AI 伴写服务配置与凭据持久化仓库 (AI Preferences Repository)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 响应式偏好模式 (Reactive SharedPreferences)：
 *    - 维护内部 [MutableStateFlow] 并向表现层暴露不可变的 [StateFlow]；
 *    - 当在设置面板中更新 API Key、模型或服务商时，配置变更立即广播给所有活跃的 Composable 组件，
 *      实现零延迟的响应式界面重绘。
 * 2. 异步落盘规范 (apply() 强制约束)：
 *    - 所有写入操作统一调用 `apply()` 执行异步落盘，严禁使用阻塞主线程的 `commit()`，
 *      杜绝在 Xiaomi 17 120Hz 高刷新率下的掉帧隐患。
 * 3. 敏感安全隔离：
 *    - 独立存放于私有沙盒文件 `snippet_ai_prefs.xml`，防止与其他业务配置互相混淆。
 * =========================================================================================
 */
class AiPreferences(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("snippet_ai_prefs", Context.MODE_PRIVATE)

    private val _aiConfigFlow = MutableStateFlow(loadConfig())
    val aiConfigFlow: StateFlow<AiConfig> = _aiConfigFlow.asStateFlow()

    /**
     * 从本地持久化存储加载完整配置实体
     */
    private fun loadConfig(): AiConfig {
        val isEnabled = prefs.getBoolean(KEY_IS_ENABLED, true)
        val providerStr = prefs.getString(KEY_PROVIDER, AiProvider.DEEPSEEK.name) ?: AiProvider.DEEPSEEK.name
        val provider = try {
            AiProvider.valueOf(providerStr)
        } catch (_: Exception) {
            AiProvider.DEEPSEEK
        }
        val customBaseUrl = prefs.getString(KEY_CUSTOM_BASE_URL, "") ?: ""
        val apiKey = SecretPreferenceCipher.readAndMigrate(prefs, KEY_API_KEY)
        val defaultModel = provider.defaultModel
        val modelName = prefs.getString(KEY_MODEL_NAME, defaultModel) ?: defaultModel
        val temperature = prefs.getFloat(KEY_TEMPERATURE, 0.3f)

        return AiConfig(
            isEnabled = isEnabled,
            provider = provider,
            customBaseUrl = customBaseUrl,
            apiKey = apiKey,
            modelName = modelName,
            temperature = temperature
        )
    }

    /**
     * 保存全局完整配置并立即更新 StateFlow 状态
     */
    fun saveConfig(config: AiConfig) {
        prefs.edit()
            .putBoolean(KEY_IS_ENABLED, config.isEnabled)
            .putString(KEY_PROVIDER, config.provider.name)
            .putString(KEY_CUSTOM_BASE_URL, config.customBaseUrl.trim())
            .putString(KEY_API_KEY, SecretPreferenceCipher.encrypt(config.apiKey.trim()))
            .putString(KEY_MODEL_NAME, config.modelName.trim())
            .putFloat(KEY_TEMPERATURE, config.temperature)
            .apply()

        _aiConfigFlow.value = config
    }

    /**
     * 快捷更新服务商
     */
    fun updateProvider(provider: AiProvider) {
        val current = _aiConfigFlow.value
        val newModel = if (provider != AiProvider.CUSTOM) provider.defaultModel else current.modelName
        val updated = current.copy(provider = provider, modelName = newModel)
        saveConfig(updated)
    }

    /**
     * 快捷更新 API Key
     */
    fun updateApiKey(apiKey: String) {
        val current = _aiConfigFlow.value
        val updated = current.copy(apiKey = apiKey.trim())
        saveConfig(updated)
    }

    /**
     * 快捷更新自定义 Base URL
     */
    fun updateCustomBaseUrl(baseUrl: String) {
        val current = _aiConfigFlow.value
        val updated = current.copy(customBaseUrl = baseUrl.trim())
        saveConfig(updated)
    }

    /**
     * 快捷更新模型名称
     */
    fun updateModelName(modelName: String) {
        val current = _aiConfigFlow.value
        val updated = current.copy(modelName = modelName.trim())
        saveConfig(updated)
    }

    /**
     * 快捷切换启用/禁用状态
     */
    fun toggleEnabled(enabled: Boolean) {
        val current = _aiConfigFlow.value
        val updated = current.copy(isEnabled = enabled)
        saveConfig(updated)
    }

    companion object {
        private const val KEY_IS_ENABLED = "ai_is_enabled"
        private const val KEY_PROVIDER = "ai_provider"
        private const val KEY_CUSTOM_BASE_URL = "ai_custom_base_url"
        private const val KEY_API_KEY = "ai_api_key"
        private const val KEY_MODEL_NAME = "ai_model_name"
        private const val KEY_TEMPERATURE = "ai_temperature"
    }
}
