package com.aistudio.snippetstudio.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aistudio.snippetstudio.data.model.AiConfig
import com.aistudio.snippetstudio.data.model.AiProvider
import com.aistudio.snippetstudio.ui.components.AppSegmentedControl
import com.aistudio.snippetstudio.ui.components.icon.AppIcons
import com.aistudio.snippetstudio.ui.components.SettingChipBadge
import com.aistudio.snippetstudio.ui.components.SettingSwitchRow
import com.aistudio.snippetstudio.ui.theme.BrandAmber
import com.aistudio.snippetstudio.ui.theme.BrandBlue
import com.aistudio.snippetstudio.ui.theme.BrandCyan
import com.aistudio.snippetstudio.ui.theme.BrandEmerald
import com.aistudio.snippetstudio.ui.theme.BrandRose
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteBorderLight
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgDark
import com.aistudio.snippetstudio.ui.theme.HyperNoteSearchBgLight
import com.aistudio.snippetstudio.ui.util.bouncyClickable
import com.aistudio.snippetstudio.ui.util.HapticStyle
import com.aistudio.snippetstudio.ui.util.rememberAppHaptics
import com.aistudio.snippetstudio.ui.viewmodel.SnippetUiState

/**
 * AI 智能伴写中枢全量配置底纸内容 (AiConfig Floating Island Sheet Content)
 *
 * 从 SettingsTab 垂直拆出，独立承载服务商切换、模型名、API Key 密文输入、Temperature 滑块与连通性诊断。
 */
@Composable
internal fun ColumnScope.SettingsAiConfigSheetContent(
    uiState: SnippetUiState,
    isDarkTheme: Boolean,
    onUpdateAiConfig: (AiConfig) -> Unit,
    onTestAiConnection: (((Boolean, String) -> Unit) -> Unit),
    onClose: () -> Unit
) {
    val haptics = rememberAppHaptics()
    // 顶部标题栏与完成按键
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = AppIcons.Editor.AiSparkle,
                    contentDescription = null,
                    tint = BrandCyan,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "AI 智能伴写配置",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "服务商 · API Key · 连通性测试",
                fontSize = 11.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 右上角轻透微晶“完成”胶囊
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = BrandCyan.copy(alpha = if (isDarkTheme) 0.16f else 0.10f),
            modifier = Modifier.bouncyClickable(
                scaleDown = 0.92f,
                hapticStyle = HapticStyle.CONFIRM,
                onClick = { onClose() }
            )
        ) {
            Text(
                text = "完成",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = BrandCyan,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }

    // 抽屉内部可滚动配置列表
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .weight(1f, fill = false)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 0. AI 伴写服务总开关微晶卡片 (Master Switch Card)
        val aiPanelFill = if (isDarkTheme) Color.White.copy(alpha = 0.055f) else Color.White.copy(alpha = 0.58f)
        val aiPanelBorder = if (isDarkTheme) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = aiPanelFill,
            border = androidx.compose.foundation.BorderStroke(0.6.dp, aiPanelBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            SettingSwitchRow(
                title = "启用 AI 伴写服务",
                subtitle = if (uiState.aiConfig.isEnabled) {
                    "代码补全与智能排错已激活"
                } else {
                    "已暂停 · 配置与密钥保留不变"
                },
                icon = AppIcons.Editor.AiSparkle,
                iconTint = if (uiState.aiConfig.isEnabled) BrandCyan else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                    alpha = 0.5f
                ),
                checked = uiState.aiConfig.isEnabled,
                enabled = true,
                onCheckedChange = {
                    haptics.confirm()
                    onUpdateAiConfig(uiState.aiConfig.copy(isEnabled = !uiState.aiConfig.isEnabled))
                },
                modifier = Modifier.testTag("switch_ai_enabled")
            )
        }

        // 1. 模型服务商选择器 (Provider Segmented Control)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "模型服务商",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = uiState.aiConfig.provider.displayName,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = BrandCyan
                )
            }

            val providers = listOf(
                AiProvider.DEEPSEEK to "DeepSeek",
                AiProvider.OPENAI to "OpenAI",
                AiProvider.CUSTOM to "自定义"
            )
            val selectedIdx =
                providers.indexOfFirst { it.first == uiState.aiConfig.provider }.coerceAtLeast(0)

            AppSegmentedControl(
                items = providers,
                selectedIndex = selectedIdx,
                onItemSelected = { idx ->
                    val newProvider = providers[idx].first
                    val newModel =
                        if (newProvider != AiProvider.CUSTOM) newProvider.defaultModel else uiState.aiConfig.modelName
                    onUpdateAiConfig(uiState.aiConfig.copy(provider = newProvider, modelName = newModel))
                },
                itemLabel = { it.second }
            )
        }

        // 自定义 Base URL（仅当选择自定义服务商时以平滑微晶输入条展开）
        val aiFieldBg = if (isDarkTheme) HyperNoteSearchBgDark else HyperNoteSearchBgLight
        val aiFieldBorder = if (isDarkTheme) HyperNoteBorderDark else HyperNoteBorderLight
        val aiAccentColor = MaterialTheme.colorScheme.primary

        if (uiState.aiConfig.provider == AiProvider.CUSTOM) {
            var customUrlInput by remember(uiState.aiConfig.customBaseUrl) { mutableStateOf(uiState.aiConfig.customBaseUrl) }
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = "自定义 API 代理端点 (Base URL)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(aiFieldBg)
                        .border(
                            width = 0.8.dp,
                            color = aiFieldBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = customUrlInput,
                        onValueChange = {
                            customUrlInput = it
                            onUpdateAiConfig(uiState.aiConfig.copy(customBaseUrl = it.trim()))
                        },
                        textStyle = TextStyle(
                            fontSize = 12.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(aiAccentColor),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (customUrlInput.isEmpty()) {
                                Text(
                                    text = "https://api.openai.com/v1/",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                            inner()
                        }
                    )
                }
            }
        }

        // 2. 选用模型版本 (Model Selection & Chips)
        var modelNameInput by remember(uiState.aiConfig.modelName) { mutableStateOf(uiState.aiConfig.modelName) }
        var isCustomModelExpanded by remember { mutableStateOf(false) }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "选用模型",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                SettingChipBadge(
                    text = uiState.aiConfig.modelName.ifBlank { "未指定" },
                    tint = aiAccentColor,
                    isMonospace = true
                )
            }

            if (uiState.aiConfig.provider.supportedModels.isNotEmpty()) {
                val isOtherSelected = !uiState.aiConfig.provider.supportedModels.any {
                    it.equals(
                        uiState.aiConfig.modelName,
                        ignoreCase = true
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    uiState.aiConfig.provider.supportedModels.forEach { model ->
                        val isSelected = uiState.aiConfig.modelName.equals(model, ignoreCase = true)
                        Surface(
                            shape = RoundedCornerShape(9.dp),
                            color = if (isSelected) aiAccentColor.copy(alpha = 0.12f) else aiPanelFill,
                            border = androidx.compose.foundation.BorderStroke(
                                0.8.dp,
                                if (isSelected) aiAccentColor.copy(alpha = 0.55f) else aiPanelBorder
                            ),
                            modifier = Modifier.bouncyClickable(
                                scaleDown = 0.94f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = {
                                    isCustomModelExpanded = false
                                    onUpdateAiConfig(uiState.aiConfig.copy(modelName = model))
                                }
                            )
                        ) {
                            Text(
                                text = model,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) aiAccentColor else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // 自定义模型入口微晶胶囊（单行防折行）
                    Surface(
                        shape = RoundedCornerShape(9.dp),
                        color = if (isOtherSelected || isCustomModelExpanded) aiAccentColor.copy(alpha = 0.12f) else aiPanelFill,
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            if (isOtherSelected || isCustomModelExpanded) aiAccentColor.copy(alpha = 0.55f) else aiPanelBorder
                        ),
                        modifier = Modifier.bouncyClickable(
                            scaleDown = 0.94f,
                            hapticStyle = HapticStyle.TICK,
                            onClick = {
                                isCustomModelExpanded = !isCustomModelExpanded
                            }
                        )
                    ) {
                        Text(
                            text = "自定义",
                            fontSize = 11.5.sp,
                            fontWeight = if (isOtherSelected || isCustomModelExpanded) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isOtherSelected || isCustomModelExpanded) aiAccentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                        )
                    }
                }

                if (isOtherSelected || isCustomModelExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(aiFieldBg)
                            .border(
                                width = 0.8.dp,
                                color = aiFieldBorder,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = modelNameInput,
                            onValueChange = {
                                modelNameInput = it
                                onUpdateAiConfig(uiState.aiConfig.copy(modelName = it.trim()))
                            },
                            textStyle = TextStyle(
                                fontSize = 12.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(aiAccentColor),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (modelNameInput.isEmpty()) {
                                    Text(
                                        text = "输入自定义模型标识...",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                }
                                inner()
                            }
                        )
                    }
                }
            } else {
                // 自定义模型输入框
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(aiFieldBg)
                        .border(
                            width = 0.8.dp,
                            color = aiFieldBorder,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicTextField(
                        value = modelNameInput,
                        onValueChange = {
                            modelNameInput = it
                            onUpdateAiConfig(uiState.aiConfig.copy(modelName = it.trim()))
                        },
                        textStyle = TextStyle(
                            fontSize = 12.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(aiAccentColor),
                        modifier = Modifier.weight(1f),
                        decorationBox = { inner ->
                            if (modelNameInput.isEmpty()) {
                                Text(
                                    text = "例如：llama3.1 / mistral / deepseek-chat",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                )
                            }
                            inner()
                        }
                    )
                }
            }
        }

        // 3. 安全凭据与连通性一体舱 (Secured Key & Connection Hub)
        var isApiKeyVisible by remember { mutableStateOf(false) }
        var isEditingApiKey by remember { mutableStateOf(false) }
        var apiKeyInput by remember(uiState.aiConfig.apiKey) { mutableStateOf(uiState.aiConfig.apiKey) }
        val isApiKeyLocked = uiState.aiConfig.apiKey.isNotBlank() && !isEditingApiKey

        var isTesting by remember { mutableStateOf(false) }
        var testResultText by remember { mutableStateOf<String?>(null) }
        var isTestSuccess by remember { mutableStateOf(false) }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = aiPanelFill,
            border = androidx.compose.foundation.BorderStroke(0.6.dp, aiPanelBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // 舱顶标题与安全状态
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = AppIcons.Cloud.Lock.outlined,
                            contentDescription = null,
                            tint = if (uiState.aiConfig.apiKey.isNotBlank()) BrandEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "API Key 凭证",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = if (uiState.aiConfig.apiKey.isNotBlank()) "已加密保护" else "未配置",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (uiState.aiConfig.apiKey.isNotBlank()) BrandEmerald else BrandAmber
                    )
                }

                // 凭据栏：锁定态 vs 编辑态
                if (isApiKeyLocked) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isDarkTheme) Color(0x1510B981) else Color(0x0A10B981))
                            .border(
                                width = 0.8.dp,
                                color = BrandEmerald.copy(alpha = if (isDarkTheme) 0.3f else 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val maskedText = remember(uiState.aiConfig.apiKey, isApiKeyVisible) {
                            if (isApiKeyVisible) {
                                uiState.aiConfig.apiKey
                            } else {
                                val raw = uiState.aiConfig.apiKey
                                if (raw.length > 8) {
                                    "${raw.take(3)}••••••••••••••••${raw.takeLast(4)}"
                                } else {
                                    "••••••••••••••••"
                                }
                            }
                        }
                        Text(
                            text = maskedText,
                            fontSize = 12.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = {
                                haptics.tick()
                                isApiKeyVisible = !isApiKeyVisible
                            },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = if (isApiKeyVisible) AppIcons.Cloud.Visibility else AppIcons.Cloud.VisibilityOff,
                                contentDescription = if (isApiKeyVisible) "隐藏密钥" else "查看密钥",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(2.dp))

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.bouncyClickable(
                                scaleDown = 0.92f,
                                hapticStyle = HapticStyle.TICK,
                                onClick = {
                                    apiKeyInput = uiState.aiConfig.apiKey
                                    isEditingApiKey = true
                                }
                            )
                        ) {
                            Text(
                                text = "更换",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = aiAccentColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(aiFieldBg)
                            .border(
                                width = 0.8.dp,
                                color = aiFieldBorder,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BasicTextField(
                            value = apiKeyInput,
                            onValueChange = {
                                apiKeyInput = it
                                onUpdateAiConfig(uiState.aiConfig.copy(apiKey = it.trim()))
                            },
                            textStyle = TextStyle(
                                fontSize = 12.5.sp,
                                fontFamily = FontFamily.Monospace,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            visualTransformation = if (isApiKeyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            cursorBrush = SolidColor(aiAccentColor),
                            modifier = Modifier.weight(1f),
                            decorationBox = { inner ->
                                if (apiKeyInput.isEmpty()) {
                                    Text(
                                        text = "sk-xxxxxxxx...",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                }
                                inner()
                            }
                        )

                        IconButton(
                            onClick = {
                                haptics.tick()
                                isApiKeyVisible = !isApiKeyVisible
                            },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = if (isApiKeyVisible) AppIcons.Cloud.Visibility else AppIcons.Cloud.VisibilityOff,
                                contentDescription = if (isApiKeyVisible) "隐藏密码" else "显示密码",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                        }

                        if (uiState.aiConfig.apiKey.isNotBlank()) {
                            Spacer(modifier = Modifier.width(2.dp))
                            Text(
                                text = "取消",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .bouncyClickable(
                                        scaleDown = 0.92f,
                                        hapticStyle = HapticStyle.TICK,
                                        onClick = {
                                            apiKeyInput = uiState.aiConfig.apiKey
                                            isEditingApiKey = false
                                        }
                                    )
                                    .padding(horizontal = 6.dp, vertical = 3.5.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(3.dp))

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = BrandBlue.copy(alpha = 0.15f),
                            modifier = Modifier.bouncyClickable(
                                scaleDown = 0.92f,
                                hapticStyle = HapticStyle.CONFIRM,
                                onClick = {
                                    val trimmed = apiKeyInput.trim()
                                    onUpdateAiConfig(uiState.aiConfig.copy(apiKey = trimmed))
                                    isEditingApiKey = false
                                }
                            )
                        ) {
                            Text(
                                text = "锁定",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = BrandBlue,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.5.dp)
                            )
                        }
                    }
                }

                // 连通性测试与即时状态行
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (uiState.aiConfig.apiKey.isNotBlank()) BrandBlue.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(
                            alpha = 0.35f
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            if (uiState.aiConfig.apiKey.isNotBlank()) BrandBlue.copy(alpha = 0.25f) else Color.Transparent
                        ),
                        modifier = Modifier.bouncyClickable(
                            scaleDown = 0.93f,
                            hapticStyle = HapticStyle.TICK,
                            enabled = !isTesting && uiState.aiConfig.apiKey.isNotBlank(),
                            onClick = {
                                isTesting = true
                                testResultText = null
                                onTestAiConnection { success, message ->
                                    isTesting = false
                                    isTestSuccess = success
                                    testResultText = message
                                    if (success) haptics.confirm() else haptics.heavy()
                                }
                            }
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isTesting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.6.dp,
                                    color = BrandBlue
                                )
                                Text(
                                    text = "正在握手...",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = BrandBlue
                                )
                            } else {
                                Icon(
                                    imageVector = AppIcons.Nav.GitSync.outlined,
                                    contentDescription = null,
                                    tint = if (uiState.aiConfig.apiKey.isNotBlank()) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                        alpha = 0.45f
                                    ),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "测试连接",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (uiState.aiConfig.apiKey.isNotBlank()) BrandBlue else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                        alpha = 0.45f
                                    )
                                )
                            }
                        }
                    }

                    // 连通反馈微徽标
                    if (testResultText != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background((if (isTestSuccess) BrandEmerald else BrandRose).copy(alpha = 0.12f))
                                .padding(horizontal = 8.dp, vertical = 4.5.dp)
                        ) {
                            Icon(
                                imageVector = if (isTestSuccess) AppIcons.Editor.AiSparkle else AppIcons.Cloud.Lock.outlined,
                                contentDescription = null,
                                tint = if (isTestSuccess) BrandEmerald else BrandRose,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = testResultText ?: "",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isTestSuccess) BrandEmerald else BrandRose,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Text(
                            text = "验证 Key 与网关连通性",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }

                // 底部安全存证说明
                Text(
                    text = "凭证加密保存在本地沙盒，请求直达模型网关，不经由任何第三方",
                    fontSize = 10.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            }
        }
    }
}
