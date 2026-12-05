package com.aistudio.snippetstudio.data.remote

import com.aistudio.snippetstudio.data.model.SnippetEntity

/**
 * .snippet-studio.json 的增量补丁逻辑。
 * 与网络读写解耦，确保 prune 条件与 key 归一化可被单元测试直接验证。
 */
object MetaIndexPatch {

    private const val ROOT_PREFIX = "snippets/"

    private fun canonical(path: String): String {
        val trimmed = path.trim().removePrefix(ROOT_PREFIX).trim('/')
        return if (trimmed.isBlank()) "" else "$ROOT_PREFIX$trimmed"
    }

    fun apply(
        base: SnippetStudioMetaIndex,
        changedSnippets: List<SnippetEntity>,
        deletedPaths: Set<String> = emptySet(),
        livePaths: Set<String>? = null
    ): SnippetStudioMetaIndex {
        val map = base.snippets.toMutableMap()

        for (deleted in deletedPaths) {
            val canonicalPath = canonical(deleted)
            if (canonicalPath.isNotBlank()) {
                map.remove(canonicalPath)
                map.remove(canonicalPath.removePrefix(ROOT_PREFIX))
            }
        }

        // 仅在远端列表确认为完整时才清理孤儿 key，避免一次不完整扫描误删其他设备的元数据。
        if (livePaths != null) {
            val liveCanonical = livePaths.mapNotNull { path ->
                canonical(path).takeIf { it.isNotBlank() }
            }.toSet()
            val iterator = map.keys.iterator()
            while (iterator.hasNext()) {
                val key = iterator.next()
                val canonicalKey = canonical(key)
                if (canonicalKey.isNotBlank() && canonicalKey.startsWith(ROOT_PREFIX) &&
                    !liveCanonical.contains(canonicalKey)
                ) {
                    iterator.remove()
                }
            }
        }

        for (snippet in changedSnippets) {
            val key = SyncTagPolicy.metaKey(snippet) ?: continue
            map[key] = SnippetStudioMetaItem(
                starred = snippet.isStarred,
                tags = SyncTagPolicy.sanitizeTags(snippet.tags, snippet.category),
                createdAt = snippet.createdAt,
                updatedAt = snippet.updatedAt
            )
        }

        return base.copy(snippets = map)
    }
}
