package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.data.remote.MetaIndexPatch
import com.aistudio.snippetstudio.data.remote.SnippetStudioMetaIndex
import com.aistudio.snippetstudio.data.remote.SnippetStudioMetaItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MetaIndexPatchTest {

    private fun row(
        id: Long,
        title: String,
        tags: String = "",
        gitFileName: String? = "snippets/$title.md",
        category: String = "Markdown",
        starred: Boolean = false
    ) = SnippetEntity(
        id = id,
        title = title,
        category = category,
        content = "",
        tags = tags,
        isStarred = starred,
        gitSyncStatus = "SYNCED",
        gitFileName = gitFileName
    )

    @Test
    fun neverPrunesWithoutCompleteListing() {
        val base = SnippetStudioMetaIndex(
            snippets = mapOf(
                "snippets/old.md" to SnippetStudioMetaItem(tags = "keep"),
                "snippets/live.md" to SnippetStudioMetaItem(tags = "")
            )
        )
        val result = MetaIndexPatch.apply(
            base = base,
            changedSnippets = emptyList(),
            livePaths = null
        )
        assertTrue(result.snippets.containsKey("snippets/old.md"))
        assertEquals(2, result.snippets.size)
    }

    @Test
    fun prunesOrphansOnlyWithCompleteListing() {
        val base = SnippetStudioMetaIndex(
            snippets = mapOf(
                "snippets/old.md" to SnippetStudioMetaItem(tags = "x"),
                "snippets/live.md" to SnippetStudioMetaItem(tags = ""),
                "snippets/nested/live.py" to SnippetStudioMetaItem(tags = "")
            )
        )
        val result = MetaIndexPatch.apply(
            base = base,
            changedSnippets = emptyList(),
            livePaths = setOf("snippets/live.md", "snippets/nested/live.py")
        )
        assertFalse(result.snippets.containsKey("snippets/old.md"))
        assertEquals(2, result.snippets.size)
    }

    @Test
    fun skipsLocalOnlyRowsWithoutRecordedPath() {
        val localOnly = row(id = 1L, title = "draft", gitFileName = null)
        val result = MetaIndexPatch.apply(
            base = SnippetStudioMetaIndex(),
            changedSnippets = listOf(localOnly)
        )
        assertTrue(result.snippets.isEmpty())
    }

    @Test
    fun writesSanitizedTagsUnderRecordedKey() {
        val legacy = row(id = 2L, title = "note", tags = "Git,Repo,Markdown")
        val custom = row(id = 3L, title = "algo", tags = "mine", gitFileName = "snippets/algo.py", category = "Python")
        val result = MetaIndexPatch.apply(
            base = SnippetStudioMetaIndex(),
            changedSnippets = listOf(legacy, custom)
        )
        assertEquals("", result.snippets["snippets/note.md"]?.tags)
        assertEquals("mine", result.snippets["snippets/algo.py"]?.tags)
    }

    @Test
    fun removesBothPathAliasesOnDelete() {
        val base = SnippetStudioMetaIndex(
            snippets = mapOf(
                "snippets/foo.md" to SnippetStudioMetaItem(tags = ""),
                "foo.md" to SnippetStudioMetaItem(tags = "")
            )
        )
        val result = MetaIndexPatch.apply(
            base = base,
            changedSnippets = emptyList(),
            deletedPaths = setOf("foo.md")
        )
        assertNull(result.snippets["snippets/foo.md"])
        assertNull(result.snippets["foo.md"])
        assertTrue(result.snippets.isEmpty())
    }

    @Test
    fun unchangedPatchProducesEqualIndex() {
        val base = SnippetStudioMetaIndex(
            snippets = mapOf("snippets/keep.md" to SnippetStudioMetaItem(tags = "a"))
        )
        val result = MetaIndexPatch.apply(base = base, changedSnippets = emptyList())
        assertEquals(base, result)
    }
}
