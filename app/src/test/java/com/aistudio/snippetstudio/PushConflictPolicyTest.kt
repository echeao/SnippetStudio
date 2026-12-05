package com.aistudio.snippetstudio

import com.aistudio.snippetstudio.data.remote.PushConflictPolicy
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PushConflictPolicyTest {

    @Test
    fun keepLocalWithClearedBaseWasPreviouslyBlockedForever() {
        // 旧实现把 baseSha 置空来表达“强制覆盖”，却正好命中「基准未知的脏推送」守卫，
        // 于是裁决推送永远失败、冲突每轮复现。
        val legacyGuard = PushConflictPolicy.isConflict(
            remoteSha = "r-sha",
            baseSha = null,
            localSha = "l-sha",
            localStatus = "MODIFIED",
            remoteContentBlank = false
        )
        assertTrue(legacyGuard)

        val resolved = PushConflictPolicy.isConflict(
            remoteSha = "r-sha",
            baseSha = null,
            localSha = "l-sha",
            localStatus = "MODIFIED",
            remoteContentBlank = false,
            forceOverwrite = true
        )
        assertFalse(resolved)
    }

    @Test
    fun untouchedBaseWithForceStillOverwritesDivergedRemote() {
        assertFalse(
            PushConflictPolicy.isConflict(
                remoteSha = "r2",
                baseSha = "b1",
                localSha = "l1",
                localStatus = "CONFLICT",
                remoteContentBlank = false,
                forceOverwrite = true
            )
        )
    }

    @Test
    fun cleanSyncedRowNeverConflicts() {
        assertFalse(
            PushConflictPolicy.isConflict(
                remoteSha = "same",
                baseSha = "same",
                localSha = "same",
                localStatus = "SYNCED",
                remoteContentBlank = false
            )
        )
    }

    @Test
    fun thirdPartyRemoteChangeWithLocalEditIsConflict() {
        assertTrue(
            PushConflictPolicy.isConflict(
                remoteSha = "remote-new",
                baseSha = "remote-old",
                localSha = "local-edit",
                localStatus = "MODIFIED",
                remoteContentBlank = false
            )
        )
    }

    @Test
    fun unknownBaseAgainstNonBlankRemoteIsProtected() {
        assertTrue(
            PushConflictPolicy.isConflict(
                remoteSha = "r",
                baseSha = null,
                localSha = "l",
                localStatus = "LOCAL_ONLY",
                remoteContentBlank = false
            )
        )
    }

    @Test
    fun unknownBaseAgainstBlankRemoteCanOverwrite() {
        assertFalse(
            PushConflictPolicy.isConflict(
                remoteSha = "r",
                baseSha = null,
                localSha = "l",
                localStatus = "LOCAL_ONLY",
                remoteContentBlank = true
            )
        )
    }

    @Test
    fun absentRemoteFileIsPlainCreate() {
        assertFalse(
            PushConflictPolicy.isConflict(
                remoteSha = null,
                baseSha = null,
                localSha = "l",
                localStatus = "LOCAL_ONLY",
                remoteContentBlank = false
            )
        )
    }
}
