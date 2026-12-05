package com.aistudio.snippetstudio.data.remote

import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.data.model.SnippetEntity

/**
 * 跨端同步标签与远端路径策略。
 * 保持纯函数实现，便于 JVM 单元测试覆盖同步合并边界。
 */
object SyncTagPolicy {

    private val LEGACY_PREFIXES = listOf("Git,Repo,", "Git,Gist,")

    /** 受支持语言的显示名集合，用于识别「语言名被当成标签」的自动注入。 */
    private val SUPPORTED_LANGUAGE_NAMES: Set<String> =
        CodeLanguage.entries.map { it.displayName.lowercase() }.toSet()

    /**
     * 旧版客户端自动生成的标签形如 Git,Repo,Markdown 或 Git,Gist,Python。
     * 仅做整串精确匹配，绝不拆分或删除用户自定义的混合标签。
     */
    fun isLegacyAutoTag(tags: String, category: String): Boolean {
        val trimmed = tags.trim()
        if (trimmed.isEmpty()) return false
        return LEGACY_PREFIXES.any { trimmed == it + category }
    }

    /**
     * 极速保存等历史路径曾把语言分类直接写成标签（如 HTML / Markdown / Prompt）。
     * 仅当标签整串恰好是受支持语言名（不含逗号）时判定为自动标签，保留用户的混合标签。
     */
    fun isBareLanguageTag(tags: String): Boolean {
        val trimmed = tags.trim()
        if (trimmed.isEmpty() || trimmed.contains(',')) return false
        return trimmed.lowercase() in SUPPORTED_LANGUAGE_NAMES
    }

    /**
     * 发布前归一化标签，避免旧自动标签与语言名注入通过任何一条写入路径重新流入远端。
     */
    fun sanitizeTags(tags: String, category: String): String {
        val trimmed = tags.trim()
        if (trimmed.isEmpty()) return ""
        if (isLegacyAutoTag(trimmed, category)) return ""
        if (isBareLanguageTag(trimmed)) return ""
        return trimmed
    }

    /**
     * 合并标签的三态语义：
     * - meta 条目不存在 / tags 字段缺失 / meta 读取失败 -> 保留本地值；
     * - meta 条目存在且 tags 为空串 -> 用户显式清空，覆盖本地；
     * - meta 条目存在且 tags 有值 -> 远端优先，但旧自动标签归一为空。
     */
    fun resolveTags(metaItem: SnippetStudioMetaItem?, existingTags: String?, category: String): String {
        if (metaItem == null) return existingTags ?: ""
        val remoteTags = metaItem.tags ?: return existingTags ?: ""
        return sanitizeTags(remoteTags, category)
    }

    /**
     * 元数据索引 key 必须来自已记录的远端路径，禁止用标题实时推导出的文件名，
     * 否则标题与远端文件名不一致时会产生孤儿 key 或把标签贴到别的片段上。
     */
    fun metaKey(snippet: SnippetEntity): String? {
        val recorded = snippet.gitFileName?.trim().orEmpty()
        if (recorded.isBlank()) return null
        val relative = recorded.removePrefix("snippets/").trim('/')
        if (relative.isBlank()) return null
        return "snippets/$relative"
    }

    /**
     * 计算推送目标路径。
     * 当标题、文件夹与语言相对已记录的远端路径均未变化时，严格沿用原路径与扩展名，
     * 避免 config.yaml 被识别为 Markdown 后重命名成 config.md 并删除原文件。
     */
    fun resolvePushFilePath(snippet: SnippetEntity): String {
        val recorded = metaKey(snippet) ?: return snippet.safeGitFilePath
        val relative = recorded.removePrefix("snippets/")
        val recordedName = relative.substringAfterLast('/')
        val recordedBase = recordedName.substringBeforeLast('.', recordedName)
        val recordedExt = recordedName.substringAfterLast('.', "")
        val recordedFolder = relative.substringBeforeLast('/', "")
        val recordedLanguage = CodeLanguage.fromExtension(recordedExt)

        val titleChanged = SnippetEntity.sanitizeFileName(recordedBase) !=
            SnippetEntity.sanitizeFileName(snippet.title, "snippet_${snippet.id}")
        val folderChanged = !recordedFolder.equals(snippet.normalizedFolderPath, ignoreCase = true)
        val languageChanged = recordedLanguage != null &&
            recordedLanguage != CodeLanguage.fromDisplayName(snippet.category)

        return if (titleChanged || folderChanged || languageChanged) {
            snippet.safeGitFilePath
        } else {
            recorded
        }
    }
}
