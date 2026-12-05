package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.data.remote.SnippetStudioMetaItem
import com.aistudio.snippetstudio.data.remote.SyncTagPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncTagPolicyTest {

    private fun meta(tags: String?): SnippetStudioMetaItem =
        SnippetStudioMetaItem(starred = false, tags = tags, createdAt = 1L, updatedAt = 2L)

    @Test
    fun explicitBlankRemoteTagClearsLocalLegacyTag() {
        val merged = SyncTagPolicy.resolveTags(meta(""), "Git,Repo,Markdown", "Markdown")
        assertEquals("", merged)
    }

    @Test
    fun missingEntryPreservesLocalTags() {
        val merged = SyncTagPolicy.resolveTags(null, "mine", "Markdown")
        assertEquals("mine", merged)
    }

    @Test
    fun missingTagsFieldPreservesLocalTags() {
        val merged = SyncTagPolicy.resolveTags(meta(null), "mine", "Markdown")
        assertEquals("mine", merged)
    }

    @Test
    fun remoteLegacyAutoTagIsSanitized() {
        assertEquals("", SyncTagPolicy.sanitizeTags("Git,Repo,Python", "Python"))
        assertEquals("", SyncTagPolicy.sanitizeTags("Git,Gist,Java", "Java"))
        assertEquals("", SyncTagPolicy.sanitizeTags(" Git,Repo,Python ", "Python"))
    }

    @Test
    fun mixedUserTagsAreNeverStripped() {
        assertEquals("Git,Repo,Python,mine", SyncTagPolicy.sanitizeTags("Git,Repo,Python,mine", "Python"))
        assertEquals("repo", SyncTagPolicy.sanitizeTags("repo", "Python"))
        assertFalse(SyncTagPolicy.isLegacyAutoTag("Git,Repo,Kotlin", "Python"))
    }

    @Test
    fun bareLanguageTagIsRecognized() {
        assertTrue(SyncTagPolicy.isBareLanguageTag("HTML"))
        assertTrue(SyncTagPolicy.isBareLanguageTag(" markdown "))
        assertTrue(SyncTagPolicy.isBareLanguageTag("Prompt"))
        assertFalse(SyncTagPolicy.isBareLanguageTag("HTML,组件"))
        assertFalse(SyncTagPolicy.isBareLanguageTag("Docs,Notes,Markdown"))
        assertFalse(SyncTagPolicy.isBareLanguageTag(""))
        assertFalse(SyncTagPolicy.isBareLanguageTag("not-a-language"))
    }

    @Test
    fun bareLanguageTagIsStrippedOnWrite() {
        assertEquals("", SyncTagPolicy.sanitizeTags("HTML", "HTML"))
        assertEquals("", SyncTagPolicy.sanitizeTags(" Markdown ", "Markdown"))
        // 语言名标签无论与当前分类是否一致都应被剥离
        assertEquals("", SyncTagPolicy.sanitizeTags("Prompt", "HTML"))
        assertEquals("组件", SyncTagPolicy.sanitizeTags("组件", "HTML"))
    }

    @Test
    fun remoteBareLanguageTagClearsLocalTag() {
        assertEquals("", SyncTagPolicy.resolveTags(meta("HTML"), "custom", "HTML"))
        assertEquals("", SyncTagPolicy.resolveTags(meta("Markdown"), "Git,Repo,Markdown", "Markdown"))
        assertEquals("mine", SyncTagPolicy.resolveTags(meta("mine"), "old", "Markdown"))
    }

    @Test
    fun metaKeyUsesRecordedRemotePath() {
        val row = SnippetEntity(
            id = 1L,
            title = "Different Title",
            category = "Yaml",
            content = "",
            gitFileName = "cfg/config.yaml"
        )
        assertEquals("snippets/cfg/config.yaml", SyncTagPolicy.metaKey(row))

        val prefixed = row.copy(gitFileName = "snippets/cfg/config.yaml")
        assertEquals("snippets/cfg/config.yaml", SyncTagPolicy.metaKey(prefixed))

        assertNull(SyncTagPolicy.metaKey(row.copy(gitFileName = null)))
        assertNull(SyncTagPolicy.metaKey(row.copy(gitFileName = "  ")))
    }

    @Test
    fun pushPathPreservesUnknownExtension() {
        val row = SnippetEntity(
            id = 2L,
            title = "config",
            category = "Markdown",
            content = "a: 1",
            gitFileName = "cfg/config.yaml",
            folderPath = "cfg"
        )
        assertEquals("snippets/cfg/config.yaml", SyncTagPolicy.resolvePushFilePath(row))
    }

    @Test
    fun pushPathChangesOnlyOnRealLanguageChange() {
        val row = SnippetEntity(
            id = 3L,
            title = "quicksort",
            category = "Python",
            content = "print(1)",
            gitFileName = "algorithms/quicksort.py",
            folderPath = "algorithms"
        )
        assertEquals("snippets/algorithms/quicksort.py", SyncTagPolicy.resolvePushFilePath(row))
        assertEquals(
            "snippets/algorithms/quicksort.java",
            SyncTagPolicy.resolvePushFilePath(row.copy(category = "Java"))
        )
    }

    @Test
    fun pushPathFollowsRealRenameAndMove() {
        val row = SnippetEntity(
            id = 4L,
            title = "quicksort",
            category = "Python",
            content = "",
            gitFileName = "algorithms/quicksort.py",
            folderPath = "algorithms"
        )
        assertEquals(
            "snippets/algorithms/fast_sort.py",
            SyncTagPolicy.resolvePushFilePath(row.copy(title = "fast_sort"))
        )
        assertEquals(
            "snippets/sorting/quicksort.py",
            SyncTagPolicy.resolvePushFilePath(row.copy(folderPath = "sorting"))
        )
    }

    @Test
    fun localOnlyRowHasNoMetaKey() {
        val row = SnippetEntity(id = 5L, title = "draft", category = "Markdown", content = "")
        assertNull(SyncTagPolicy.metaKey(row))
        assertTrue(SyncTagPolicy.resolveTags(null, "", "Markdown").isEmpty())
    }
}
