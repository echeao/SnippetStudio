package com.aistudio.snippetstudio.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.aistudio.snippetstudio.BuildConfig
import com.aistudio.snippetstudio.data.model.CodeLanguage
import com.aistudio.snippetstudio.data.model.SnippetEntity
import com.aistudio.snippetstudio.data.model.SnippetTemplateEntity
import com.aistudio.snippetstudio.data.model.SyncHistoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import com.aistudio.snippetstudio.data.model.SnippetSnapshotEntity
import kotlinx.coroutines.launch

/**
 * =========================================================================================
 * 架构分层：本地数据持久层 (Local Data Layer)
 * 模块定位：Room 数据库核心中枢 (Room Database Hub)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 什么是 Jetpack Room？
 *    - Room 是 Google 官方推荐的 SQLite 对象关系映射 (ORM) 抽象库。
 *    - 核心优势：
 *      a) 编译期 SQL 语法静态检查（在 `ksp` / 编译阶段就捕获拼写错误，杜绝运行时 Crash）；
 *      b) 原生支持响应式编程（直接返回 Kotlin Coroutines `Flow<T>`，当底层数据变更时自动向 UI 管道推流）；
 *      c) 简化的数据库版本迁移 (Migration) 与事务抽象。
 * 2. 数据库版本演进与平滑迁移 (Migration)：
 *    - 随着业务迭代，表结构增加字段（如 [folder_path]、[base_sha]）或新增表（如 [snippet_snapshots]）；
 *    - 编写无损 [Migration] 脚本，通过 SQL ALTER TABLE 增量更新，杜绝线上升级时清除用户本地数据。
 * 3. 线程安全双重校验锁单例模式 (Double-Checked Locking Singleton)：
 *    - 使用 `@Volatile` 关键字禁止 JVM 指令重排序，保证所有线程读取 [INSTANCE] 时始终看到最新已初始化对象；
 *    - 通过 `synchronized(this)` 临界区防止多线程并发构建重复的 Database 实例，节省内存开销。
 * =========================================================================================
 */
@Database(
    entities = [SnippetEntity::class, SyncHistoryEntity::class, SnippetTemplateEntity::class, SnippetSnapshotEntity::class],
    version = 8,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    /**
     * 代码片段核心 DAO 接口
     */
    abstract fun snippetDao(): SnippetDao

    /**
     * 同步与备份审计历史 DAO 接口
     */
    abstract fun syncHistoryDao(): SyncHistoryDao

    /**
     * 快捷代码模板 DAO 接口
     */
    abstract fun snippetTemplateDao(): SnippetTemplateDao

    /**
     * 代码版本快照时光机 DAO 接口
     */
    abstract fun snippetSnapshotDao(): SnippetSnapshotDao

    companion object {
        /**
         * 进程内全局唯一数据库实例（@Volatile 确保跨 CPU 核心内存可见性）
         */
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * 数据库版本 3 -> 4 升级迁移脚本：
         * 为 snippets 表新增 folder_path 相对文件夹路径字段，默认值为空字符串
         */
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE snippets ADD COLUMN folder_path TEXT NOT NULL DEFAULT ''")
            }
        }

        /**
         * 数据库版本 4 -> 5 升级迁移脚本：
         * 为 folder_path 列建立 B-Tree 索引，将文件夹下钻层级查询提速至 O(log N)
         */
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE INDEX IF NOT EXISTS index_snippets_folder_path ON snippets(folder_path)")
            }
        }

        /**
         * 数据库版本 5 -> 6 升级迁移脚本：
         * 1. 新增 base_sha 校验指纹字段，支撑 Git 三向冲突检测；
         * 2. 新增 conflict_content 字段，驱动冲突差异可视化裁决；
         * 3. 动态创建 snippet_snapshots 轻量历史版本快照时光机表与外键索引。
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE snippets ADD COLUMN base_sha TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE snippets ADD COLUMN conflict_content TEXT DEFAULT NULL")
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS snippet_snapshots (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        snippet_id INTEGER NOT NULL,
                        title TEXT NOT NULL,
                        content TEXT NOT NULL,
                        saved_at INTEGER NOT NULL,
                        reason TEXT NOT NULL
                    )
                """.trimIndent())
                db.execSQL("CREATE INDEX IF NOT EXISTS index_snippet_snapshots_snippet_id ON snippet_snapshots(snippet_id)")
            }
        }

        /**
         * 数据库版本 6 -> 7 升级迁移脚本：
         * 清理旧版同步逻辑隐式注入的自动标签（Git,Repo,<语言> / Git,Gist,<语言>）。
         * 仅做整串精确匹配，且只处理已同步、有远端路径的记录，避免误伤用户自定义标签。
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    UPDATE snippets SET tags = ''
                    WHERE git_sync_status = 'SYNCED'
                      AND git_file_name IS NOT NULL
                      AND (tags = 'Git,Repo,' || category
                        OR tags = 'Git,Gist,' || category)
                    """.trimIndent()
                )
            }
        }

        /**
         * 数据库版本 7 -> 8 升级迁移脚本：
         * 清理旧版极速保存把语言分类写成标签的存量数据（如 HTML / Markdown / Prompt）。
         * 仅处理「整串恰好是受支持语言名且不含逗号」的记录，绝不误伤用户混合标签。
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val languageNames = CodeLanguage.entries
                    .map { it.displayName }
                    .distinct()
                    .joinToString(", ") { "'${it.replace("'", "''")}'" }
                db.execSQL(
                    "UPDATE snippets SET tags = '' " +
                        "WHERE tags <> '' AND instr(tags, ',') = 0 " +
                        "AND TRIM(tags) COLLATE NOCASE IN ($languageNames)"
                )
            }
        }

        /**
         * 获取全局唯一的 AppDatabase 单例实例
         *
         * @param context Android 上下文对象（内部会自动转为 applicationContext 防内存泄漏）
         * @param scope 绑定应用生命周期的协程作用域，用于执行建库回调与存量数据自愈
         * @return 线程安全的 [AppDatabase] 单例
         */
        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val builder = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "snippet_studio_database"
                )
                .addMigrations(MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8)
                .addCallback(AppDatabaseCallback(scope))

                // 安全防丢数据准则：仅在 Debug 开发构建允许破坏性删库兜底，
                // Release 生产构建严格要求完整 Migration 链路，杜绝升级误清用户本地离线代码库
                if (BuildConfig.DEBUG) {
                    builder.fallbackToDestructiveMigration(dropAllTables = true)
                }

                val instance = builder.build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * 获取系统出厂内置的 6 大主流语言快捷模板（指定固定主键 ID 以确保幂等性）
         */
        fun getDefaultPresetTemplates(): List<SnippetTemplateEntity> {
            return listOf(
                SnippetTemplateEntity(
                    id = 1L,
                    title = "Java",
                    description = "Java 21+ 虚拟线程与并发",
                    languageName = "Java",
                    templateContent = CodeLanguage.JAVA.defaultTemplate,
                    iconKey = "java",
                    colorHex = "#EA580C",
                    isPreset = true,
                    sortOrder = 0
                ),
                SnippetTemplateEntity(
                    id = 2L,
                    title = "TypeScript",
                    description = "现代异步管道 & 类型系统",
                    languageName = "TypeScript",
                    templateContent = CodeLanguage.TYPESCRIPT.defaultTemplate,
                    iconKey = "typescript",
                    colorHex = "#3178C6",
                    isPreset = true,
                    sortOrder = 1
                ),
                SnippetTemplateEntity(
                    id = 3L,
                    title = "JavaScript",
                    description = "现代异步并发与网络控制",
                    languageName = "JavaScript",
                    templateContent = CodeLanguage.JAVASCRIPT.defaultTemplate,
                    iconKey = "javascript",
                    colorHex = "#F59E0B",
                    isPreset = true,
                    sortOrder = 2
                ),
                SnippetTemplateEntity(
                    id = 4L,
                    title = "Prompt",
                    description = "AI 专家结构化思维链",
                    languageName = "Prompt",
                    templateContent = CodeLanguage.PROMPT.defaultTemplate,
                    iconKey = "prompt",
                    colorHex = "#06B6D4",
                    isPreset = true,
                    sortOrder = 3
                ),
                SnippetTemplateEntity(
                    id = 5L,
                    title = "Markdown",
                    description = "技术设计与架构决策 ADR",
                    languageName = "Markdown",
                    templateContent = CodeLanguage.MARKDOWN.defaultTemplate,
                    iconKey = "article",
                    colorHex = "#EC4899",
                    isPreset = true,
                    sortOrder = 4
                ),
                SnippetTemplateEntity(
                    id = 6L,
                    title = "HTML/Web",
                    description = "毛玻璃美学与交互组件",
                    languageName = "HTML",
                    templateContent = CodeLanguage.HTML.defaultTemplate,
                    iconKey = "web",
                    colorHex = "#3B82F6",
                    isPreset = true,
                    sortOrder = 5
                )
            )
        }

        /**
         * 获取官方演示示例代码（仅供用户在空状态下按需手动导入体验，建库时默认不自动写入）
         */
        fun getSampleSnippets(): List<SnippetEntity> {
            return AppDatabaseCallback.getSampleSnippets()
        }

        private class AppDatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        // 🌟 方案 A 架构解耦：首次安装不再向生产库 snippets 硬塞示例数据，保持绝对纯净 0 污染！
                        // 模板库 templates 正常初始化供用户随时一键选用
                        populateInitialTemplates(database.snippetTemplateDao())
                    }
                }
            }

            override fun onOpen(db: SupportSQLiteDatabase) {
                super.onOpen(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        val templateDao = database.snippetTemplateDao()
                        val allTemplates = templateDao.getAllTemplatesList()
                        if (allTemplates.isEmpty()) {
                            populateInitialTemplates(templateDao)
                        } else {
                            // 🌟 存量数据自愈去重机制：
                            // 检查并清洗由于早期并发回调导致的重复预设模板
                            val presetTemplates = allTemplates.filter { it.isPreset }
                            val groupedByTitle = presetTemplates.groupBy { it.title.trim().lowercase() }
                            for ((_, list) in groupedByTitle) {
                                if (list.size > 1) {
                                    // 仅保留首个模板，其余多余副本一并清理
                                    val duplicates = list.drop(1)
                                    for (dup in duplicates) {
                                        templateDao.deleteTemplateById(dup.id)
                                    }
                                }
                            }

                            // 🌟 智能平滑同步机制：
                            // 🌟 智能平滑同步机制：
                            // 若内置出厂模板（isPreset = true）仍存在，自动平滑升级其标题、语言、描述与内容为最新工业级代表性片段
                            // 绝不影响用户的任何自定义模板（isPreset = false）
                            val defaultPresets = getDefaultPresetTemplates().associateBy { it.id }
                            for (existing in presetTemplates) {
                                val latestDefault = defaultPresets[existing.id]
                                if (latestDefault != null) {
                                    // 仅当标题、语言、描述、模板内容、图标或主题色有演进更新时执行更新，避免无谓的 IO 写入开销
                                    if (existing.title != latestDefault.title ||
                                        existing.languageName != latestDefault.languageName ||
                                        existing.description != latestDefault.description ||
                                        existing.templateContent != latestDefault.templateContent ||
                                        existing.iconKey != latestDefault.iconKey ||
                                        existing.colorHex != latestDefault.colorHex
                                    ) {
                                        templateDao.updateTemplate(
                                            existing.copy(
                                                title = latestDefault.title,
                                                languageName = latestDefault.languageName,
                                                description = latestDefault.description,
                                                templateContent = latestDefault.templateContent,
                                                iconKey = latestDefault.iconKey,
                                                colorHex = latestDefault.colorHex
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            companion object {
                fun getSampleSnippets(): List<SnippetEntity> {
                val now = System.currentTimeMillis()
                return listOf(
                    SnippetEntity(
                        title = "Markdown_0902_0744",
                        category = "Markdown",
                        content = """# Hello Markdown
                        
This is a **Markdown** snippet created in *Snippet Studio*.
Support headings, lists, tables and codes easily with instant syntax coloring.

- [x] Local offline SQLite database
- [x] Smart syntax highlight engine
- [x] GitHub Gists & Repository Sync
""",
                        isStarred = false,
                        tags = "Docs,Notes,Markdown",
                        createdAt = now - 1000 * 60 * 60 * 2,
                        updatedAt = now - 1000 * 60 * 60 * 2
                    ),
                    SnippetEntity(
                        title = "系统通用文本_提示词",
                        category = "Prompt",
                        content = """You are an expert software developer and Android architect.
Please review the following architecture and provide constructive feedback on code modularity, security, and performance.

Guidelines:
1. Adhere to Material Design 3 and Clean MVVM
2. Ensure full edge-to-edge support
3. Validate memory hygiene & recomposition costs
""",
                        isStarred = true,
                        tags = "AI,Prompt,Review",
                        createdAt = now - 1000 * 60 * 60 * 5,
                        updatedAt = now - 1000 * 60 * 60 * 5
                    ),
                    SnippetEntity(
                        title = "2701-0831 订单打印服务",
                        category = "JavaScript",
                        content = """async function generatePdf(orderId) {
    const report = await api.fetchOrder(orderId);
    if (!report) {
        throw new Error("Order not found");
    }
    const document = renderer.buildDocument(report);
    console.log(`Report generated for ${'$'}{orderId}`);
    return document;
}
""",
                        isStarred = false,
                        tags = "NodeJS,Service,PDF",
                        createdAt = now - 1000 * 60 * 60 * 24,
                        updatedAt = now - 1000 * 60 * 60 * 24
                    ),
                    SnippetEntity(
                        title = "Modern Glass Card",
                        category = "HTML",
                        content = """<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Snippet Studio Card</title>
    <style>
        body {
            font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
            background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
            display: flex;
            align-items: center;
            justify-content: center;
            min-height: 80vh;
            margin: 0;
            padding: 16px;
        }
        .card {
            background: rgba(255, 255, 255, 0.08);
            backdrop-filter: blur(16px);
            border: 1px solid rgba(255, 255, 255, 0.15);
            border-radius: 20px;
            padding: 24px;
            color: #ffffff;
            box-shadow: 0 20px 40px rgba(0, 0, 0, 0.4);
            max-width: 320px;
            text-align: center;
        }
        .card h2 {
            margin: 0 0 8px 0;
            color: #38bdf8;
            font-size: 20px;
        }
        .card p {
            color: #94a3b8;
            font-size: 13.5px;
            line-height: 1.5;
        }
        .btn {
            background: #2563eb;
            color: white;
            border: none;
            padding: 10px 20px;
            border-radius: 10px;
            font-weight: 600;
            cursor: pointer;
            transition: 0.2s;
        }
        .btn:active {
            transform: scale(0.96);
        }
    </style>
</head>
<body>
    <div class="card">
        <h2>⚡ Snippet Studio</h2>
        <p>HTML 实时渲染预览已生效！支持完整 CSS3 样式与交互事件。</p>
        <button class="btn" onclick="alert('HTML 实时预览响应成功！')">点击体验交互</button>
    </div>
</body>
</html>
""",
                        isStarred = false,
                        tags = "Web,CSS,HTML",
                        createdAt = now - 1000 * 60 * 60 * 48,
                        updatedAt = now - 1000 * 60 * 60 * 48
                    ),
                    SnippetEntity(
                        title = "Java 并发线程池与业务处理",
                        category = "Java",
                        content = """package com.example.concurrent;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.time.Duration;

/**
 * 高性能 Java 异步任务调度处理服务
 */
public class AsyncDataProcessor {
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();

    public CompletableFuture<String> processRecordAsync(Long id, String payload) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                // 模拟耗时异步操作
                Thread.sleep(Duration.ofMillis(120));
                return String.format("Processed[id=%d, size=%d bytes]", id, payload.length());
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException("Task interrupted", e);
            }
        }, executor);
    }
}
""",
                        isStarred = true,
                        tags = "Java,Async,Concurrency",
                        createdAt = now - 1000 * 60 * 60 * 52,
                        updatedAt = now - 1000 * 60 * 60 * 52
                    ),
                    SnippetEntity(
                        title = "Compose 动态高亮扩展",
                        category = "Kotlin",
                        content = """package com.aistudio.snippetstudio.ui

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString

fun highlightKotlin(code: String): AnnotatedString {
    return buildAnnotatedString {
        append(code)
        // Highlighting token matching
    }
}
""",
                        isStarred = true,
                        tags = "Kotlin,Compose,UI",
                        createdAt = now - 1000 * 60 * 60 * 60,
                        updatedAt = now - 1000 * 60 * 60 * 60
                    ),
                    SnippetEntity(
                        title = "Git 自动备份脚本",
                        category = "Python",
                        content = """import requests
import json

def sync_to_github_gist(token: str, filename: str, content: str):
    headers = {"Authorization": f"Bearer {token}"}
    payload = {
        "description": "Snippet Studio Auto Sync",
        "public": False,
        "files": {filename: {"content": content}}
    }
    resp = requests.post("https://api.github.com/gists", json=payload, headers=headers)
    return resp.status_code == 201
""",
                        isStarred = false,
                        tags = "Git,Python,Automation",
                        createdAt = now - 1000 * 60 * 60 * 72,
                        updatedAt = now - 1000 * 60 * 60 * 72
                    )
                )
            }

            suspend fun populateInitialSnippets(snippetDao: SnippetDao) {
                snippetDao.insertAll(getSampleSnippets())
            }

            suspend fun populateInitialTemplates(templateDao: SnippetTemplateDao) {
                templateDao.insertAll(getDefaultPresetTemplates())
            }
        }
    }
    }
}
