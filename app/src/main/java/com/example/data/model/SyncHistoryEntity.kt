package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "sync_history")
data class SyncHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val action: String, // "PUSH_GISTS", "PULL_GISTS", "PUSH_REPO", "TEST_AUTH", "EXPORT_BACKUP"
    val status: String, // "SUCCESS", "FAILED", "RUNNING"
    val message: String,
    val syncedCount: Int = 0
)
