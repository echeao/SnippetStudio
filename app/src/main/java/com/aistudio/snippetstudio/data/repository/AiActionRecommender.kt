package com.aistudio.snippetstudio.data.repository

import com.aistudio.snippetstudio.data.model.AiActionType

/**
 * =========================================================================================
 * 架构分层：业务仓库辅助层 (Repository Helper Layer)
 * 模块定位：基于代码语法特征的本地轻量级启发式 AI 动作推荐引擎
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 严格遵循《依赖克制原则》与高性能零开销：
 *    - 严禁引入重型 AST 抽象语法树解析库或外部云端推荐服务；
 *    - 纯粹基于高效正则与字符串特征扫描（执行耗时 < 1ms），在主线程与协程中均可瞬时完成，
 *      完全不阻碍 Xiaomi 17 屏幕 120Hz 刷新与触控响应。
 * 2. 启发式决策规则集：
 *    - 【测试缺失】如果代码包含函数或类但完全未包含 `@Test`、`assert` 等断言，置顶推荐「生成测试」；
 *    - 【异常与待办】如果代码包含 `TODO`、`FIXME`、`catch`、`throw`，置顶推荐「错误排查」；
 *    - 【注释稀疏】如果注释密度极低且存在函数定义，置顶推荐「补充注释」；
 *    - 【长代码重构】如果代码行数大于 25 行，置顶推荐「重构优化」；
 *    - 【短代码兜底】默认推荐通用「代码解释」。
 * =========================================================================================
 */
object AiActionRecommender {

    /**
     * 根据当前选中的代码片段与其编程语言，动态计算并返回排序后的推荐动作列表
     *
     * @param code 用户选中或当前打开的代码文本
     * @param language 编程语言（如 Kotlin、Java、Python 等）
     * @return 按推荐优先级从高到低排列的 [AiActionType] 列表（列表首位为最推荐动作）
     */
    fun getRecommendedActions(code: String, language: String): List<AiActionType> {
        val trimmedCode = code.trim()
        if (trimmedCode.isEmpty()) {
            return defaultActions()
        }

        val lines = trimmedCode.lines()
        val lineCount = lines.size
        val charCount = trimmedCode.length

        // 默认动作基准权重（保持原有顺序权重平衡）
        val scoreMap = mutableMapOf(
            AiActionType.EXPLAIN to 10,
            AiActionType.REFACTOR to 10,
            AiActionType.FIX_BUG to 10,
            AiActionType.ADD_COMMENTS to 10,
            AiActionType.GENERATE_UNIT_TEST to 10
        )

        // 1. 检查是否包含函数或类声明
        val hasDefinition = lines.any { line ->
            val l = line.trim()
            l.startsWith("fun ") || l.startsWith("def ") || l.startsWith("function ") ||
                    l.startsWith("class ") || l.contains("public ") || l.contains("private ") ||
                    l.startsWith("func ") || l.startsWith("fn ")
        }

        // 2. 检查测试特征
        val hasTestKeywords = trimmedCode.contains("@Test", ignoreCase = true) ||
                trimmedCode.contains("assert", ignoreCase = true) ||
                trimmedCode.contains("fun test", ignoreCase = true) ||
                trimmedCode.contains("it(\"", ignoreCase = true) ||
                trimmedCode.contains("test(\"", ignoreCase = true)

        if (hasDefinition && !hasTestKeywords && charCount >= 30) {
            // 拥有实体逻辑但完全未编写测试用例，强烈推荐生成测试
            scoreMap[AiActionType.GENERATE_UNIT_TEST] = scoreMap.getValue(AiActionType.GENERATE_UNIT_TEST) + 35
        }

        // 3. 检查 Bug / 异常 / TODO 特征
        val hasBugKeywords = trimmedCode.contains("TODO", ignoreCase = false) ||
                trimmedCode.contains("FIXME", ignoreCase = false) ||
                trimmedCode.contains("throw ", ignoreCase = true) ||
                trimmedCode.contains("catch", ignoreCase = true) ||
                trimmedCode.contains("Exception", ignoreCase = false) ||
                trimmedCode.contains("!!", ignoreCase = false)

        if (hasBugKeywords) {
            scoreMap[AiActionType.FIX_BUG] = scoreMap.getValue(AiActionType.FIX_BUG) + 32
        }

        // 4. 检查注释覆盖率
        val commentLinesCount = lines.count { line ->
            val l = line.trim()
            l.startsWith("//") || l.startsWith("#") || l.startsWith("/*") || l.startsWith("*")
        }
        val commentRatio = if (lineCount > 0) commentLinesCount.toFloat() / lineCount else 0f
        if (hasDefinition && commentRatio < 0.08f && lineCount >= 6) {
            // 代码较长但缺乏必要注释
            scoreMap[AiActionType.ADD_COMMENTS] = scoreMap.getValue(AiActionType.ADD_COMMENTS) + 26
        }

        // 5. 检查重构特征（行数多或单行长）
        if (lineCount >= 25 || charCount >= 450) {
            scoreMap[AiActionType.REFACTOR] = scoreMap.getValue(AiActionType.REFACTOR) + 22
        }

        // 6. 简短代码优先推荐解释
        if (lineCount <= 12 && charCount < 200) {
            scoreMap[AiActionType.EXPLAIN] = scoreMap.getValue(AiActionType.EXPLAIN) + 15
        }

        // 按照得分降序排列并返回列表
        return scoreMap.entries
            .sortedByDescending { it.value }
            .map { it.key }
    }

    /**
     * 兜底默认顺序
     */
    fun defaultActions(): List<AiActionType> {
        return listOf(
            AiActionType.EXPLAIN,
            AiActionType.REFACTOR,
            AiActionType.FIX_BUG,
            AiActionType.ADD_COMMENTS,
            AiActionType.GENERATE_UNIT_TEST
        )
    }
}
