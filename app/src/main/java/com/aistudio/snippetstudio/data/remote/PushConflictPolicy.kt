package com.aistudio.snippetstudio.data.remote

/**
 * 推送侧乐观并发拦截（OCC）纯判定器。
 *
 * 与网络层解耦，用于区分「自动脏推送」与「用户显式裁决覆盖」两种意图：
 * 前者必须拦截以免覆盖他端提交，后者已由用户授权，不得再被基准指纹守卫挡住。
 */
object PushConflictPolicy {

    /**
     * @param remoteSha 目标路径当前远端 Blob 指纹；null 表示远端尚无该文件
     * @param baseSha 本地记录的基准指纹；null 表示从未同步或基准未知
     * @param localSha 本地正文指纹
     * @param localStatus 本地同步状态
     * @param remoteContentBlank 远端正文是否为空
     * @param forceOverwrite 用户已显式裁决以本地为准，授权强制覆盖远端
     */
    fun isConflict(
        remoteSha: String?,
        baseSha: String?,
        localSha: String,
        localStatus: String,
        remoteContentBlank: Boolean,
        forceOverwrite: Boolean = false
    ): Boolean {
        if (forceOverwrite) return false
        if (remoteSha == null) return false

        val divergedFromBase = baseSha != null && baseSha != remoteSha && localSha != remoteSha
        val unknownBaseAndDirty = baseSha == null &&
            localStatus != "SYNCED" &&
            localSha != remoteSha &&
            !remoteContentBlank

        return divergedFromBase || unknownBaseAndDirty
    }
}
