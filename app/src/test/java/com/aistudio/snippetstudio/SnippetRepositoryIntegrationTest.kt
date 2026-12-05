package com.aistudio.snippetstudio

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.aistudio.snippetstudio.data.local.AppDatabase
import com.aistudio.snippetstudio.data.local.GitPreferences
import com.aistudio.snippetstudio.data.model.GitConfig
import com.aistudio.snippetstudio.data.model.GitTargetType
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.data.repository.SnippetRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * SnippetRepository 核心业务编排集成测试（基于真实内存 Room 数据库 + GitPreferences）：
 * 覆盖三向冲突裁决闭环、离线删除墓碑防复活、时光机快照恢复与文件夹级联操作
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SnippetRepositoryIntegrationTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var gitPrefs: GitPreferences
    private lateinit var repository: SnippetRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("snippet_git_prefs", Context.MODE_PRIVATE).edit().clear().commit()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        gitPrefs = GitPreferences(context)
        repository = SnippetRepository(
            snippetDao = db.snippetDao(),
            syncHistoryDao = db.syncHistoryDao(),
            templateDao = db.snippetTemplateDao(),
            gitPreferences = gitPrefs,
            localDiskStorageService = null,
            snippetSnapshotDao = db.snippetSnapshotDao()
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun testConflictResolutionKeepLocalUseRemoteAndKeepBoth() = runTest {
        // 1. 保留本地（离线/未鉴权场景）：立即解除本地 CONFLICT 状态转 MODIFIED，并记录推送失败审计日志
        val localId = db.snippetDao().insertSnippet(
            SnippetEntity(
                title = "ConflictA",
                category = "Kotlin",
                content = "val local = 1",
                gitSyncStatus = "CONFLICT",
                conflictContent = "val remote = 2"
            )
        )
        val keepLocalResult = repository.resolveConflictKeepLocal(localId)
        assertTrue("未配置 Token 时推送应返回失败结果以便提示用户联网重推", keepLocalResult.isFailure)
        val afterKeepLocal = db.snippetDao().getSnippetById(localId)!!
        assertEquals("val local = 1", afterKeepLocal.content)
        assertNull("本地冲突态应已解除", afterKeepLocal.conflictContent)
        assertEquals("MODIFIED", afterKeepLocal.gitSyncStatus)
        val histories = db.syncHistoryDao().getRecentHistory().first()
        assertTrue("应写入冲突裁决推送失败的审计记录", histories.any { it.action == "CONFLICT_RESOLVED" && it.status == "FAILED" })

        // 2. 采用远端：覆盖本地内容、状态转 SYNCED，且自动把原本地内容存为时光机快照
        val remoteId = db.snippetDao().insertSnippet(
            SnippetEntity(
                title = "ConflictB",
                category = "Kotlin",
                content = "val unsyncedLocal = 10",
                gitSyncStatus = "CONFLICT",
                conflictContent = "val cloudLatest = 20"
            )
        )
        val useRemote = repository.resolveConflictUseRemote(remoteId).getOrThrow()
        assertEquals("val cloudLatest = 20", useRemote.content)
        assertNull(useRemote.conflictContent)
        assertEquals("SYNCED", useRemote.gitSyncStatus)

        val snapshots = db.snippetSnapshotDao().getSnapshotsForSnippet(remoteId).first()
        assertEquals("采用远端前必须自动留存一份本地快照", 1, snapshots.size)
        assertEquals("val unsyncedLocal = 10", snapshots.first().content)

        // 3. 两者兼留：原件保留本地修改并解除冲突，同时生成一条包含远端内容的独立副本
        val bothId = db.snippetDao().insertSnippet(
            SnippetEntity(
                title = "ConflictC",
                category = "Python",
                content = "x = 'local'",
                gitSyncStatus = "CONFLICT",
                conflictContent = "x = 'remote'"
            )
        )
        val (keptLocal, remoteCopy) = repository.resolveConflictKeepBoth(bothId).getOrThrow()
        assertEquals("x = 'local'", keptLocal.content)
        assertNull(keptLocal.conflictContent)
        assertEquals("x = 'remote'", remoteCopy.content)
        assertTrue(remoteCopy.id != keptLocal.id)
    }

    @Test
    fun testDeleteSyncedSnippetRecordsTombstoneToPreventResurrection() = runTest {
        // 设定为未登录的 Repo 模式（验证离线删库时仅落墓碑、不触发网络请求）
        gitPrefs.saveConfig(
            GitConfig(
                token = "",
                isAuthenticated = false,
                targetType = GitTargetType.GITHUB_REPO,
                repoOwner = "echeao",
                repoName = "snippets"
            )
        )
        val insertedId = db.snippetDao().insertSnippet(
            SnippetEntity(
                title = "SyncedHelper",
                category = "Kotlin",
                content = "fun helper() = Unit",
                gitSyncStatus = "SYNCED",
                gitFileName = "snippets/SyncedHelper.kt"
            )
        )
        val entity = db.snippetDao().getSnippetById(insertedId)!!

        repository.deleteSnippet(entity)

        assertNull("本地数据库记录应已被物理删除", db.snippetDao().getSnippetById(insertedId))
        val tombstones = gitPrefs.pendingDeletionsFlow.value
        assertTrue(
            "删除已同步远端片段必须在墓碑集合登记 repo:snippets/SyncedHelper.kt",
            tombstones.contains("repo:snippets/SyncedHelper.kt")
        )
    }

    @Test
    fun testSnapshotRestoreAndFolderCascadeOperations() = runTest {
        // 1. 快照记录与时光机恢复
        val id = db.snippetDao().insertSnippet(
            SnippetEntity(
                title = "Algo",
                category = "Kotlin",
                content = "v1",
                folderPath = "Algorithms"
            )
        )
        repository.recordLocalSnapshot(id, "Algo", "v1", "手动备份")
        val updated = db.snippetDao().getSnippetById(id)!!.copy(content = "v2_broken")
        db.snippetDao().updateSnippet(updated)

        val snap = db.snippetSnapshotDao().getSnapshotsForSnippet(id).first().first()
        val restored = repository.restoreSnapshot(id, snap).getOrThrow()
        assertEquals("v1", restored.content)

        // 2. 文件夹重命名与非破坏性删除（移回根目录）
        val renamedCount = repository.renameFolder("Algorithms", "DSA").getOrThrow()
        assertEquals(1, renamedCount)
        assertEquals("DSA", db.snippetDao().getSnippetById(id)?.folderPath)

        val affected = repository.deleteFolder("DSA", deleteSnippets = false).getOrThrow()
        assertEquals(1, affected)
        val afterDelete = db.snippetDao().getSnippetById(id)
        assertNotNull("非破坏性删除文件夹不得删除片段本身", afterDelete)
        assertEquals("片段应安全移回根目录", "", afterDelete?.folderPath)
    }
}
