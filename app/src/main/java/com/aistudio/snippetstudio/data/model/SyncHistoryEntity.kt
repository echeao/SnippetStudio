package com.aistudio.snippetstudio.data.model

import androidx.compose.runtime.Immutable
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * =========================================================================================
 * 架构分层：数据模型层 (Data Model Layer)
 * 模块定位：Git 同步与备份审计历史实体 (Room Entity)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 同步审计模型设计：
 *    - 无论网络请求成功还是抛出异常，所有与云端/外部磁盘的批量交互均应留下审计记录。
 *    - 在 Android 端开发中，这对于网络故障排查、冲突复盘以及用户体验（展示最近同步时间线）至关重要。
 * 2. 状态机枚举映射：
 *    - 记录操作动作 [action]（如推送、拉取、认证测试）、执行状态 [status]（运行中、成功、失败）
 *      以及具体影响条数 [syncedCount]。
 * =========================================================================================
 */
@Immutable
@Entity(tableName = "sync_history")
data class SyncHistoryEntity(
    /**
     * 主键自增唯一 ID
     */
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,

    /**
     * 操作发生的时间戳（毫秒级 Epoch）
     */
    val timestamp: Long = System.currentTimeMillis(),

    /**
     * 执行的同步动作类型：
     * - "PUSH_GISTS": 推送本地代码片段到 GitHub Gists
     * - "PULL_GISTS": 从 GitHub Gists 拉取最新代码片段
     * - "PUSH_REPO": 同步全量代码片段至 GitHub Git 仓库
     * - "TEST_AUTH": 测试 GitHub PAT 令牌有效性
     * - "EXPORT_BACKUP": 导出离线备份数据
     */
    val action: String,

    /**
     * 执行结果状态：
     * - "SUCCESS": 成功完成
     * - "FAILED": 发生异常中断
     * - "RUNNING": 正在异步执行中
     */
    val status: String,

    /**
     * 业务提示信息或异常摘要（例如 "成功同步 12 个片段" 或 "401 Bad credentials"）
     */
    val message: String,

    /**
     * 本次操作成功同步/影响的代码片段条数
     */
    val syncedCount: Int = 0
)
