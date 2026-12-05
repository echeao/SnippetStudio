package com.aistudio.snippetstudio.data.model

import androidx.compose.runtime.Immutable

/**
 * =========================================================================================
 * 架构分层：领域模型层 (Domain Model Layer)
 * 模块定位：AI 智能伴写与大模型交互配置模型 (AI Copilot Configuration Models)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 契约中立与协议抽象：
 *    - 现代大模型服务商（DeepSeek、OpenAI、Kimi、通义千问等）普遍遵循 OpenAI 兼容标准 HTTP REST/SSE 协议；
 *    - 通过将服务商抽象为 [AiProvider]，支持开箱即用的预设端点，同时支持通过 [AiProvider.CUSTOM]
 *      直连任意自建中转网关或局域网 Ollama 服务。
 * 2. 状态稳定性注解 (@Immutable)：
 *    - 在 Jetpack Compose 响应式架构中，显式添加 `@Immutable` 注解向编译器声明该数据类的不可变性，
 *      在配置发生微小变更时最大程度跳过非关联 Composable 的多余重组，维持 120Hz 满帧流畅体验。
 * 3. 敏感安全红线 (BYOK 模式)：
 *    - 本模型严禁包含任何硬编码凭据，所有 API Key 均由用户自行配置并持久化于本地私有安全沙盒。
 * =========================================================================================
 */

/**
 * AI 服务提供商预设枚举
 *
 * @property displayName UI 展示名称
 * @property defaultBaseUrl 默认端点根路径（必须以斜杠结尾）
 * @property defaultModel 默认推荐模型名称
 * @property supportedModels 预置可选模型列表
 */
enum class AiProvider(
    val displayName: String,
    val defaultBaseUrl: String,
    val defaultModel: String,
    val supportedModels: List<String>
) {
    /** DeepSeek（首选推荐：代码理解拔尖、推理速度极快且性价比高） */
    DEEPSEEK(
        displayName = "DeepSeek (深度求索)",
        defaultBaseUrl = "https://api.deepseek.com/v1/",
        defaultModel = "deepseek-chat",
        supportedModels = listOf("deepseek-chat", "deepseek-reasoner")
    ),

    /** OpenAI 官方端点 */
    OPENAI(
        displayName = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1/",
        defaultModel = "gpt-4o-mini",
        supportedModels = listOf("gpt-4o-mini", "gpt-4o", "o3-mini")
    ),

    /** 自定义 / 局域网 Ollama / 私有代理 */
    CUSTOM(
        displayName = "自定义 (Custom / Ollama)",
        defaultBaseUrl = "https://api.openai.com/v1/",
        defaultModel = "gpt-4o-mini",
        supportedModels = emptyList()
    )
}

/**
 * AI 智能伴写预设动作类型
 *
 * @property title 按钮标题
 * @property description 动作简要描述
 * @property systemPromptInstruction 对应的提示词核心指令
 */
enum class AiActionType(
    val title: String,
    val description: String,
    val systemPromptInstruction: String
) {
    /** 解释代码：深入浅出分析逻辑流程、核心算法与复杂度 */
    EXPLAIN(
        title = "代码解释",
        description = "分析代码结构、业务逻辑与时空复杂度",
        systemPromptInstruction = "请作为资深软件架构师，对提供的代码进行清晰详尽的中文解析。说明其核心功能、主要分支逻辑、时间与空间复杂度，语言需通俗易懂、层次分明。"
    ),

    /** 重构优化：提升代码可读性、优雅度与运行性能 */
    REFACTOR(
        title = "重构优化",
        description = "重构冗余逻辑，提升性能与可维护性",
        systemPromptInstruction = "请对提供的代码进行专业级重构与优化。重点改进：消除代码坏味道、规避内存泄漏、减少无谓的临时对象分配、提升执行性能，并严格保持既有业务逻辑不变。请给出优化后的完整可运行代码，并简要列举优化要点。"
    ),

    /** 错误排查：寻找潜在 Bug、边界条件漏洞或异常隐患 */
    FIX_BUG(
        title = "错误排查",
        description = "检查潜在漏洞、空指针及语法错误并提供修复版本",
        systemPromptInstruction = "请审查提供的代码中存在的潜在 Bug、空安全风险、未处理边界条件或语法错误。明确指出问题所在原因，并输出修复后的完整代码。"
    ),

    /** 补充注释：为关键逻辑与函数补充清晰注释 */
    ADD_COMMENTS(
        title = "补充注释",
        description = "补齐规范中文注释与函数文档",
        systemPromptInstruction = "请为提供的代码补充规范、详尽的中文注释。涵盖模块职责、函数入参出参说明以及关键条件分支判断逻辑。保留原有代码结构，直接输出带有完备注释的完整代码。"
    ),

    /** 生成单元测试：为当前代码自动生成对应的单元测试用例与断言 */
    GENERATE_UNIT_TEST(
        title = "生成测试",
        description = "自动生成单元测试用例与边界覆盖",
        systemPromptInstruction = "请为提供的代码生成完整的单元测试用例。使用该语言最主流的测试框架（如 Kotlin 用 JUnit5 + MockK，Java 用 JUnit5 + Mockito，Python 用 pytest），覆盖正常路径、边界条件与异常场景。输出可直接运行的完整测试代码。"
    ),

    /** 自由指令：根据用户即兴自然语言指令处理代码 */
    CUSTOM_PROMPT(
        title = "自由指令",
        description = "基于自定义提示词处理当前代码",
        systemPromptInstruction = "你是一名全能的代码编写与软件工程助手，请严格按照用户的具体要求对代码进行分析或修改。"
    )
}

/**
 * AI 伴写全局配置实体
 *
 * @property isEnabled 是否启用 AI 伴写功能
 * @property provider 所选用的服务商
 * @property customBaseUrl 自定义端点地址（当 provider 为 CUSTOM 时生效）
 * @property apiKey 用户自行填写的 API 凭证密钥
 * @property modelName 当前生效的模型标识
 * @property temperature 采样多样性温度（0.0 ~ 1.0，代码类推荐 0.2~0.4）
 * @property maxTokens 单次响应最大 Token 限制
 */
@Immutable
data class AiConfig(
    val isEnabled: Boolean = true,
    val provider: AiProvider = AiProvider.DEEPSEEK,
    val customBaseUrl: String = "",
    val apiKey: String = "",
    val modelName: String = "deepseek-chat",
    val temperature: Float = 0.3f,
    val maxTokens: Int = 4096
) {
    /**
     * 计算并获取规整化后的 API Base URL
     * 自动确保 URL 以 "/" 结尾，避免拼接路径时产生双斜杠或丢失端点
     */
    val effectiveBaseUrl: String
        get() {
            val raw = when (provider) {
                AiProvider.DEEPSEEK -> provider.defaultBaseUrl
                AiProvider.OPENAI -> provider.defaultBaseUrl
                AiProvider.CUSTOM -> customBaseUrl.trim().ifBlank { provider.defaultBaseUrl }
            }
            return if (raw.endsWith("/")) raw else "$raw/"
        }

    /**
     * 校验当前配置是否已就绪可调用
     */
    val isReady: Boolean
        get() = isEnabled && apiKey.isNotBlank()
}
