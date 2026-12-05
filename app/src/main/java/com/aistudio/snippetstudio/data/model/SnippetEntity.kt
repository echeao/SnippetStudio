package com.aistudio.snippetstudio.data.model

import androidx.compose.runtime.Immutable
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * =========================================================================================
 * 架构分层：数据模型层 (Data Model Layer)
 * 模块定位：代码片段核心数据实体 (Room Entity & Compose Immutable Model)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. Room 实体设计：
 *    - 使用 `@Entity` 注解声明 SQLite 关系表映射，通过 `tableName = "snippets"` 指定底层表名。
 *    - 通过 `indices = [Index(value = ["folder_path"])]` 为文件夹路径添加 B-Tree 索引，
 *      使得文件层级浏览与按目录过滤查询从全表线性扫描 O(N) 优化为索引二分查找 O(log N)。
 * 2. Jetpack Compose 性能优化（@Immutable 契约）：
 *    - 标注 `@Immutable` 告知 Compose 编译器当前 Data Class 实例化后所有字段均为只读（val），
 *      且任何改变都会产生新实例。这使得 Compose 运行时能够进行高效的「智能重组跳过 (Smart Recomposition Skipping)」，
 *      当列表项数据未发生实质变化时，避免冗余的 UI 树重绘，是保障 120Hz 满帧滚动的核心基石。
 * 3. 架构模式与单一职责：
 *    - 承载业务状态机：本地存储源（INTERNAL/LOCAL_DISK）、Git 同步状态（SYNCED/MODIFIED/ERROR）、
 *      三向冲突检测基准（baseSha、conflictContent）与文件夹树映射。
 * =========================================================================================
 */
@Immutable
@Entity(
    tableName = "snippets",
    indices = [
        Index(value = ["folder_path"])
    ]
)
data class SnippetEntity(
    /**
     * 主键自增 ID：Room 自动维护主键生成（0 表示未持久化新记录）
     */
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    
    /**
     * 代码片段标题（如 "快速排序算法" 或 "Retrofit 拦截器配置"）
     */
    val title: String,
    
    /**
     * 编程语言/语法分类名称（例如 "Kotlin", "Python", "Markdown", "JavaScript" 等）
     * 映射到 [CodeLanguage] 枚举以决定高亮着色、物理文件后缀及代码嗅探规则
     */
    val category: String,
    
    /**
     * 代码片段主体正文内容（纯文本字符串）
     */
    val content: String,
    
    /**
     * 是否加星收藏标记：作为快捷筛选器与列表优先排序的加权依据
     */
    @ColumnInfo(name = "is_starred")
    val isStarred: Boolean = false,
    
    /**
     * 逗号分隔的标签字符串（例如 "android,compose,network"），用于灵活的多维分类与全文检索
     */
    @ColumnInfo(name = "tags")
    val tags: String = "",
    
    /**
     * Git 同步状态枚举字符串：
     * - "LOCAL_ONLY": 仅存在于本地，尚未关联或同步至 GitHub
     * - "SYNCED": 本地内容与 GitHub 远端版本完全同频，无待提交修改
     * - "MODIFIED": 本地内容在上次同步后发生修改，有待推送变更
     * - "ERROR": 同步过程中发生网络或鉴权失败
     */
    @ColumnInfo(name = "git_sync_status")
    val gitSyncStatus: String = "LOCAL_ONLY",
    
    /**
     * 绑定的 GitHub Gist 唯一标识码（若同步目标为 Gist 时有效）
     */
    @ColumnInfo(name = "git_gist_id")
    val gitGistId: String? = null,
    
    /**
     * 上次成功同步到 Git 远端时的物理文件名（用于感知用户在本地重命名操作并驱动远端改名协议）
     */
    @ColumnInfo(name = "git_file_name")
    val gitFileName: String? = null,
    
    /**
     * GitHub 远端代码网页访问链接 (HTML URL)，供一键跳转浏览器查看
     */
    @ColumnInfo(name = "git_html_url")
    val gitHtmlUrl: String? = null,
    
    /**
     * 创建时间戳（毫秒级 Epoch 时间戳）
     */
    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis(),
    
    /**
     * 最近修改时间戳（毫秒级 Epoch 时间戳），用于按时间倒序排布
     */
    @ColumnInfo(name = "updated_at")
    val updatedAt: Long = System.currentTimeMillis(),
    
    /**
     * 最近一次成功同步完成的时间戳
     */
    @ColumnInfo(name = "last_synced_at")
    val lastSyncedAt: Long? = null,

    /**
     * 物理存储介质来源标记：
     * - "INTERNAL": 应用专属沙盒数据库（私有存储，卸载时清除）
     * - "LOCAL_DISK": 用户通过 Android SAF 授权挂载的外部存储文件夹（真实物理文件同步落盘）
     */
    @ColumnInfo(name = "storage_source")
    val storageSource: String = "INTERNAL",

    /**
     * SAF 物理文件的 Uri 字符串（仅当 [storageSource] == "LOCAL_DISK" 时有值）
     */
    @ColumnInfo(name = "local_file_uri")
    val localFileUri: String? = null,

    /**
     * SAF 物理文件在磁盘上的实际文件名（含扩展名，如 "QuickSort.kt"）
     */
    @ColumnInfo(name = "local_file_name")
    val localFileName: String? = null,

    /**
     * 所属层级相对文件夹路径（例如 "algorithms" 或 "backend/services"），
     * 空字符串 "" 表示位于项目根目录未归档
     */
    @ColumnInfo(name = "folder_path", defaultValue = "")
    val folderPath: String = "",

    /**
     * 上次同步成功时远端 Git Blob 的 SHA-1 校验指纹。
     * 【三向合并核心原理】：
     * 当本地发起推送时，若远端当前文件的 SHA-1 与此 [baseSha] 不一致，
     * 说明远端在此期间被第三方并发修改，系统将判定为冲突并阻断盲目强推覆盖。
     */
    @ColumnInfo(name = "base_sha")
    val baseSha: String? = null,

    /**
     * 冲突发生时，拉取暂存的云端最新正文内容。
     * 专用于驱动 UI 层 [ConflictResolutionDialog] 进行行级差异比对与裁决。
     */
    @ColumnInfo(name = "conflict_content")
    val conflictContent: String? = null
) {
    /**
     * 规范化后的纯净文件夹路径（去除首尾斜杠与非法空白，统一转换为 Linux/Git 格式的正斜杠）
     */
    val normalizedFolderPath: String
        get() = folderPath.trim().replace('\\', '/').trim('/')

    /**
     * 实时获取当前代码片段期望映射的 Git 远端相对路径（含文件夹层级，例如 "snippets/algorithms/quicksort.py"）
     */
    val safeGitFilePath: String
        get() {
            val folder = normalizedFolderPath
            return if (folder.isBlank()) {
                "snippets/$safeGitFileName"
            } else {
                "snippets/$folder/$safeGitFileName"
            }
        }

    /**
     * 当前代码片段在 Git 仓库 snippets/ 目录下的相对子路径（含文件夹与文件名，例如 "algorithms/quicksort.py" 或 "quicksort.py"）
     */
    val currentGitRelativePath: String
        get() = if (normalizedFolderPath.isBlank()) safeGitFileName else "$normalizedFolderPath/$safeGitFileName"
    /**
     * 高性能零堆分配行数统计：
     * 单趟扫描内容字符串中的换行符，避免每次滑动调用 split("\n") 产生大量临时 String 数组与对象垃圾
     */
    val lineCount: Int
        get() {
            if (content.isEmpty()) return 0
            var count = 1
            val len = content.length
            for (i in 0 until len) {
                if (content[i] == '\n') {
                    count++
                }
            }
            return count
        }

    /**
     * 高性能零堆分配 UTF-8 字节统计：
     * 基于 Unicode 码点范围单次数学累加计算，彻底避免 toByteArray() 分配完整堆数组
     */
    val byteCount: Int
        get() {
            val len = content.length
            if (len == 0) return 0
            var bytes = 0
            var i = 0
            while (i < len) {
                val c = content[i]
                when {
                    c.code <= 0x7F -> bytes += 1
                    c.code <= 0x7FF -> bytes += 2
                    Character.isHighSurrogate(c) -> {
                        bytes += 4
                        i++ // 代理对跳过后续低代理字符
                    }
                    else -> bytes += 3
                }
                i++
            }
            return bytes
        }

    val characterCount: Int
        get() = content.length

    /**
     * 基于当前最新标题与编程语言动态计算的标准安全物理文件名
     */
    val currentCalculatedFileName: String
        get() {
            val base = sanitizeFileName(title, "snippet_${id}")
            val lang = CodeLanguage.fromDisplayName(category)
            val ext = lang.extension
            // 智能感知：若当前标题携带了已识别的其他语言旧扩展名（如由 Kotlin 切换为 Python），剥离旧扩展名
            var cleanBase = base
            for (otherLang in CodeLanguage.values()) {
                val otherExt = otherLang.extension
                if (otherExt.isNotBlank() && otherExt != ext && cleanBase.endsWith(".$otherExt", ignoreCase = true)) {
                    cleanBase = cleanBase.substring(0, cleanBase.length - otherExt.length - 1)
                    break
                }
            }
            return if (cleanBase.endsWith(".$ext", ignoreCase = true)) {
                cleanBase
            } else {
                "$cleanBase.$ext"
            }
        }

    /**
     * 实时获取当前代码片段期望映射的 Git 远端物理文件名（永远以当前最新标题为基准）
     */
    val safeGitFileName: String
        get() = currentCalculatedFileName

    /**
     * 判断远端物理文件名是否发生变更（此前已成功同步的旧文件名与当前计算出的新文件名不一致）
     */
    val hasGitFileNameChanged: Boolean
        get() = !gitFileName.isNullOrBlank() && gitFileName != currentCalculatedFileName

    companion object {
        /**
         * 操作系统与物理文件系统底层硬性非法字符正则（黑名单机制）
         * 严格过滤路径分隔符、控制字符及跨平台文件系统保留符：\ / : * ? " < > | 以及 ASCII 0~31 控制字符。
         * 完美保留全球多语言文字（中文、日文汉字、日文平假名/片假名/长音符、韩文、各类字母重音及正常标点符号）。
         */
        private val ILLEGAL_FILENAME_CHARS_REGEX = Regex("[\\\\/:*?\"<>|\\x00-\\x1F]")
        private val CONSECUTIVE_UNDERSCORES_REGEX = Regex("_+")

        /**
         * 全球化安全物理文件名净化器
         * 采用黑名单过滤操作系统底层冲突字符，彻底告别狭隘白名单对日语假名等字符的错误抹除，
         * 确保在 Android SAF / 物理磁盘保存与重命名时 100% 安全且保留原意。
         *
         * @param raw 原始文件名或标题
         * @param defaultFallback 当清洗后完全为空时的保底名，默认 "snippet"
         * @return 清洗后的安全文件名主干
         */
        fun sanitizeFileName(raw: String, defaultFallback: String = "snippet"): String {
            val cleaned = raw
                .replace(ILLEGAL_FILENAME_CHARS_REGEX, "_")
                .replace(CONSECUTIVE_UNDERSCORES_REGEX, "_")
                .trim { it <= ' ' || it == '.' || it == '_' }

            // 若清洗后为空，或完全不包含任何有效字母/数字/文字字符（如纯标点或纯特殊符号），优雅退化为保底文件名
            return if (cleaned.isBlank() || cleaned.none { it.isLetterOrDigit() }) {
                defaultFallback
            } else {
                cleaned
            }
        }

        /**
         * 全球化安全文件夹名称净化器
         * 严格过滤物理文件系统非法字符，允许中日韩等多语言命名与正斜杠层级分割，去除冗余空段与相对路径攻击（如 ..）
         */
        fun sanitizeFolderName(raw: String): String {
            return raw
                .replace(Regex("[\\\\:*?\"<>|\\x00-\\x1F]"), "_")
                .split('/')
                .map { part ->
                    part.trim { it <= ' ' || it == '.' }
                }
                .filter { it.isNotBlank() && it != "." && it != ".." }
                .joinToString("/")
        }

        /**
         * 零依赖纯原生计算文本内容对应的标准 Git Blob SHA-1
         * 算法与标准 Git / GitHub Contents API 的 file.sha 100% 绝对同频：
         * SHA-1("blob " + utf8Bytes.size + "\u0000" + content)
         */
        fun computeGitBlobSha(text: String): String {
            val normalized = if (text.contains('\r')) text.replace("\r\n", "\n").replace("\r", "\n") else text
            val utf8Bytes = normalized.toByteArray(Charsets.UTF_8)
            val header = "blob ${utf8Bytes.size}\u0000".toByteArray(Charsets.UTF_8)
            val md = java.security.MessageDigest.getInstance("SHA-1")
            md.update(header)
            md.update(utf8Bytes)
            val digest = md.digest()
            val sb = java.lang.StringBuilder(digest.size * 2)
            for (b in digest) {
                val hex = Integer.toHexString(b.toInt() and 0xFF)
                if (hex.length == 1) sb.append('0')
                sb.append(hex)
            }
            return sb.toString()
        }
    }

    /**
     * 获取当前代码片段在本地最新内容对应的 Git Blob SHA-1 指纹
     */
    val currentLocalGitSha: String
        get() = computeGitBlobSha(content)
}
