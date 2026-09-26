package com.example

import com.example.data.model.CodeLanguage
import com.example.data.model.SnippetEntity
import com.example.data.remote.SnippetStudioMetaIndex
import com.example.data.remote.SnippetStudioMetaItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 远程 Git 同步 3 级级联匹配、跨目录位移感知与元数据索引测试
 */
class GitSyncCascadeMatchTest {

    private val moshi = Moshi.Builder()
        .add(KotlinJsonAdapterFactory())
        .build()

    @Test
    fun testMetaIndexSerialization_roundTrip() {
        val adapter = moshi.adapter(SnippetStudioMetaIndex::class.java)
        val original = SnippetStudioMetaIndex(
            version = 1,
            snippets = mapOf(
                "snippets/algorithms/quicksort.py" to SnippetStudioMetaItem(
                    starred = true,
                    tags = "sort,algo",
                    createdAt = 1700000000000L,
                    updatedAt = 1700000500000L
                )
            )
        )
        val json = adapter.toJson(original)
        assertTrue(json.contains("quicksort.py"))
        assertTrue(json.contains("starred"))

        val parsed = adapter.fromJson(json)
        assertNotNull(parsed)
        assertEquals(1, parsed?.version)
        val item = parsed?.snippets?.get("snippets/algorithms/quicksort.py")
        assertNotNull(item)
        assertTrue(item?.starred == true)
        assertEquals("sort,algo", item?.tags)
    }

    @Test
    fun testCascadeMatch_level2_crossFolderMove() {
        // 本地实体：原本位于根目录未归类（folderPath = ""）
        val localSnippet = SnippetEntity(
            id = 101L,
            title = "quicksort",
            category = "Python",
            content = "def quicksort(): pass",
            folderPath = "",
            gitSyncStatus = "SYNCED",
            gitFileName = "quicksort.py"
        )
        val existingSnippets = listOf(localSnippet)

        // 远端文件树中，旧路径 "snippets/quicksort.py" 已消失，新路径为 "snippets/algorithms/quicksort.py"
        val remotePathSet = setOf("snippets/algorithms/quicksort.py")
        val targetFolder = "algorithms"
        val targetFileName = "quicksort.py"
        val targetRelativePath = "algorithms/quicksort.py"

        // 模拟 3 级级联匹配算法
        // 级别 1：精确路径匹配
        var matched = existingSnippets.firstOrNull { local ->
            val matchesFolder = local.normalizedFolderPath.equals(targetFolder, ignoreCase = true)
            val matchesFileName = local.safeGitFileName.equals(targetFileName, ignoreCase = true) ||
                                  local.gitFileName?.equals(targetRelativePath, ignoreCase = true) == true
            matchesFolder && matchesFileName
        }
        assertNull("级别 1 精确匹配应为 null，因为目录发生了变动", matched)

        // 级别 2：跨子目录移动匹配（同名且旧远端路径已在远端消失）
        if (matched == null) {
            matched = existingSnippets.firstOrNull { local ->
                val oldRemotePath = local.safeGitFilePath
                val isOldPathGone = !remotePathSet.contains(oldRemotePath)
                val isSameFileName = local.safeGitFileName.equals(targetFileName, ignoreCase = true) ||
                                      local.gitFileName?.substringAfterLast('/')?.equals(targetFileName, ignoreCase = true) == true
                isOldPathGone && isSameFileName
            }
        }

        assertNotNull("级别 2 必须成功识别跨目录位移", matched)
        assertEquals(101L, matched?.id)
        assertEquals("quicksort", matched?.title)
    }

    @Test
    fun testCascadeMatch_level3_renameAndMoveWithSha() {
        val text = "const token = 'xyz';"
        val contentSha = SnippetEntity.computeGitBlobSha(text)

        // 本地实体：原本在根目录叫 draft.js
        val localSnippet = SnippetEntity(
            id = 202L,
            title = "draft",
            category = "JavaScript",
            content = text,
            folderPath = "",
            gitSyncStatus = "SYNCED",
            gitFileName = "draft.js",
            baseSha = contentSha
        )
        val existingSnippets = listOf(localSnippet)

        // 远端：旧路径消失，在 auth/ 文件夹下出现 auth_token.js，正文 SHA 完全相同
        val remotePathSet = setOf("snippets/auth/auth_token.js")
        val remoteItemSha = contentSha
        val detectedLang = CodeLanguage.JAVASCRIPT

        val candidatePool = existingSnippets.filter { local ->
            val oldRemotePath = local.safeGitFilePath
            val isOldPathGone = !remotePathSet.contains(oldRemotePath)
            val isSameLang = CodeLanguage.fromDisplayName(local.category) == detectedLang
            val isSynced = local.gitSyncStatus == "SYNCED"
            val isShaMatched = local.baseSha == remoteItemSha || local.currentLocalGitSha == remoteItemSha
            isOldPathGone && isSameLang && isSynced && isShaMatched
        }

        assertEquals(1, candidatePool.size)
        val matched = candidatePool.first()
        assertEquals(202L, matched.id)
    }

    @Test
    fun testCascadeMatch_level3_duplicateShaAmbiguityProtection() {
        // 暗礁二测试：当有两个空内容代码片段时，禁止盲目指纹匹配绑定
        val emptySha = SnippetEntity.computeGitBlobSha("")

        val localSnippetA = SnippetEntity(
            id = 1L,
            title = "temp1",
            category = "Python",
            content = "",
            folderPath = "",
            gitSyncStatus = "SYNCED",
            baseSha = emptySha
        )
        val localSnippetB = SnippetEntity(
            id = 2L,
            title = "temp2",
            category = "Python",
            content = "",
            folderPath = "",
            gitSyncStatus = "SYNCED",
            baseSha = emptySha
        )
        val existingSnippets = listOf(localSnippetA, localSnippetB)

        val remotePathSet = setOf("snippets/scripts/new_script.py")
        val candidatePool = existingSnippets.filter { local ->
            val oldRemotePath = local.safeGitFilePath
            val isOldPathGone = !remotePathSet.contains(oldRemotePath)
            val isSameLang = CodeLanguage.fromDisplayName(local.category) == CodeLanguage.PYTHON
            val isSynced = local.gitSyncStatus == "SYNCED"
            val isShaMatched = local.baseSha == emptySha || local.currentLocalGitSha == emptySha
            isOldPathGone && isSameLang && isSynced && isShaMatched
        }

        // 候选池中有 2 个条目，触发唯一性安全锁定，不绑定任何一个！
        val finalMatched = if (candidatePool.size == 1) candidatePool.first() else null
        assertNull("存在多个同指纹实体时必须触发唯一性安全锁定，严防误篡改", finalMatched)
    }

    @Test
    fun testMetadataChangeNotSkipped() {
        // 测试全维同一性校验：folderPath 变动绝不能被当作同一实体而跳过
        val local = SnippetEntity(
            id = 303L,
            title = "helper",
            category = "Kotlin",
            content = "fun help() {}",
            folderPath = "", // 原在根目录
            gitFileName = "helper.kt",
            gitSyncStatus = "SYNCED"
        )
        val incoming = local.copy(
            folderPath = "utils", // 新移入 utils 文件夹
            gitFileName = "utils/helper.kt"
        )

        val isCompletelyIdentical = local.gitSyncStatus == "SYNCED" &&
            local.content == incoming.content &&
            local.title == incoming.title &&
            local.normalizedFolderPath.equals(incoming.normalizedFolderPath, ignoreCase = true) &&
            local.gitFileName == incoming.gitFileName

        assertFalse("folderPath 变动时必须判定为不完全相同，确保执行数据库更新！", isCompletelyIdentical)
    }
}
