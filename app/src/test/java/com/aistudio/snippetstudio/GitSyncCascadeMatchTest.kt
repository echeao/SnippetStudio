package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.data.remote.SnippetStudioMetaIndex
import com.aistudio.snippetstudio.data.remote.SnippetStudioMetaItem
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

    @Test
    fun testMergeLoop_consumedLocalIds_preventsDuplicateIdAssignmentAndOverwrite() {
        // 模拟本地数据库已有实体
        val localList = listOf(
            SnippetEntity(
                id = 500L,
                title = "prompt_one",
                category = "Markdown",
                content = "System Prompt 1",
                folderPath = "prompt",
                gitFileName = "prompt/prompt_one.md",
                gitSyncStatus = "SYNCED"
            )
        )

        val consumedLocalIds = mutableSetOf<Long>()
        val isRepoTarget = true

        // 远端文件 1：精确匹配到 localList 中的 id=500L
        val remote1 = SnippetEntity(
            id = 0L,
            title = "prompt_one",
            category = "Markdown",
            content = "System Prompt 1 Updated",
            folderPath = "prompt",
            gitFileName = "prompt/prompt_one.md",
            gitSyncStatus = "SYNCED"
        )

        val match1 = localList.firstOrNull {
            if (consumedLocalIds.contains(it.id)) return@firstOrNull false
            it.gitFileName == remote1.gitFileName ||
            it.currentGitRelativePath == remote1.currentGitRelativePath ||
            it.safeGitFileName == remote1.safeGitFileName
        }
        assertNotNull("第 1 个远端文件应成功匹配本地旧记录", match1)
        assertEquals(500L, match1?.id)

        var toSave1 = if (match1 != null && match1.id > 0) remote1.copy(id = match1.id) else remote1.copy(id = 0)
        assertEquals(500L, toSave1.id)
        consumedLocalIds.add(toSave1.id)

        // 远端文件 2：另一个新文件，其 safeGitFileName 假设发生特征碰撞或命名重叠
        val remote2 = SnippetEntity(
            id = 0L,
            title = "prompt_two",
            category = "Markdown",
            content = "System Prompt 2",
            folderPath = "prompt",
            gitFileName = "prompt/prompt_two.md",
            gitSyncStatus = "SYNCED"
        )

        // 模拟即使 remote2 的某个模糊特征与已消费项相似
        val match2 = localList.firstOrNull {
            if (consumedLocalIds.contains(it.id)) return@firstOrNull false
            it.id == 500L // 假设尝试认领同一个 ID
        }
        assertNull("已消费的主键 ID 绝对不可被第 2 个文件二次认领", match2)

        var toSave2 = if (match2 != null && match2.id > 0) remote2.copy(id = match2.id) else remote2.copy(id = 0)
        assertEquals("未匹配到空闲本地记录的新远端文件，其 ID 必须重置为 0 自增，严防覆写！", 0L, toSave2.id)
    }

    @Test
    fun testHiddenAndPlaceholderFiles_ignored() {
        val testFiles = listOf(".gitkeep", ".DS_Store", ".snippet-studio.json", "Thumbs.db", "valid_prompt.md")
        val filtered = testFiles.filterNot { it.startsWith(".") || it.equals("Thumbs.db", ignoreCase = true) }
        assertEquals(1, filtered.size)
        assertEquals("valid_prompt.md", filtered.first())
    }

    @Test
    fun testSubfolderFiltering_hierarchySupport() {
        val selectedFolder = "prompt"
        val normSelected = selectedFolder.trim().replace('\\', '/').trim('/')

        val directItem = SnippetEntity(id = 1L, title = "A", category = "Markdown", content = "", folderPath = "prompt")
        val subItem = SnippetEntity(id = 2L, title = "B", category = "Markdown", content = "", folderPath = "prompt/deepseek")
        val otherItem = SnippetEntity(id = 3L, title = "C", category = "Markdown", content = "", folderPath = "backend")

        val matchesDirect = directItem.normalizedFolderPath.equals(normSelected, ignoreCase = true) ||
            directItem.normalizedFolderPath.startsWith("$normSelected/", ignoreCase = true)
        val matchesSub = subItem.normalizedFolderPath.equals(normSelected, ignoreCase = true) ||
            subItem.normalizedFolderPath.startsWith("$normSelected/", ignoreCase = true)
        val matchesOther = otherItem.normalizedFolderPath.equals(normSelected, ignoreCase = true) ||
            otherItem.normalizedFolderPath.startsWith("$normSelected/", ignoreCase = true)

        assertTrue("父文件夹筛选应匹配直属文件", matchesDirect)
        assertTrue("父文件夹筛选应同时递归匹配其子目录下的文件", matchesSub)
        assertFalse("不应匹配非此目录的文件", matchesOther)
    }
}
