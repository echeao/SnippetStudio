package com.aistudio.snippetstudio

import android.content.Context
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.aistudio.snippetstudio.data.local.AppDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Room 数据库版本迁移全链路回归测试 (v3 -> v8)：
 * 使用真实 SQLite 引擎从 v3 原始表结构出发，依次执行 MIGRATION_3_4 至 MIGRATION_7_8，
 * 验证新增字段、B-Tree 索引、历史快照表以及存量自动标签清洗逻辑（且不误伤用户自定义标签）。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AppDatabaseMigrationTest {

    @Test
    fun testFullMigrationChainFromV3ToV8PreservesDataAndCleansLegacyTags() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbName = "migration_test_v3_to_v8.db"
        context.deleteDatabase(dbName)

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(dbName)
                .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        // 构造 v3 原始 snippets 表结构（尚未包含 folder_path、base_sha、conflict_content）
                        db.execSQL(
                            """
                            CREATE TABLE IF NOT EXISTS snippets (
                                id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                                title TEXT NOT NULL,
                                category TEXT NOT NULL,
                                content TEXT NOT NULL,
                                is_starred INTEGER NOT NULL DEFAULT 0,
                                tags TEXT NOT NULL DEFAULT '',
                                git_sync_status TEXT NOT NULL DEFAULT 'LOCAL_ONLY',
                                git_gist_id TEXT,
                                git_file_name TEXT,
                                git_html_url TEXT,
                                created_at INTEGER NOT NULL,
                                updated_at INTEGER NOT NULL,
                                last_synced_at INTEGER,
                                storage_source TEXT NOT NULL DEFAULT 'INTERNAL',
                                local_file_uri TEXT
                            )
                            """.trimIndent()
                        )
                    }

                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        val db = helper.writableDatabase
        try {
            // 插入 4 条覆盖全部迁移分支的存量记录
            // 1. 旧版自动注入的 Git,Repo,<category> 标签（v6->v7 应被清空）
            db.execSQL(
                """
                INSERT INTO snippets (id, title, category, content, tags, git_sync_status, git_file_name, created_at, updated_at)
                VALUES (1, 'AutoTagRepo', 'Kotlin', 'fun a() {}', 'Git,Repo,Kotlin', 'SYNCED', 'snippets/AutoTagRepo.kt', 1000, 1000)
                """.trimIndent()
            )
            // 2. 旧版极速保存写入的纯语言名标签（v7->v8 应被清空）
            db.execSQL(
                """
                INSERT INTO snippets (id, title, category, content, tags, git_sync_status, git_file_name, created_at, updated_at)
                VALUES (2, 'PureLangTag', 'Markdown', '# Title', 'Markdown', 'LOCAL_ONLY', NULL, 1000, 1000)
                """.trimIndent()
            )
            // 3. 用户自定义混合标签（严禁被任何迁移误伤）
            db.execSQL(
                """
                INSERT INTO snippets (id, title, category, content, tags, git_sync_status, git_file_name, created_at, updated_at)
                VALUES (3, 'CustomMixed', 'Markdown', '# Keep', 'Markdown,Architecture', 'SYNCED', 'snippets/CustomMixed.md', 1000, 1000)
                """.trimIndent()
            )
            // 4. 用户自定义单标签（非语言名，严禁被误伤）
            db.execSQL(
                """
                INSERT INTO snippets (id, title, category, content, tags, git_sync_status, git_file_name, created_at, updated_at)
                VALUES (4, 'CustomSingle', 'Kotlin', 'val x = 1', 'Backend', 'LOCAL_ONLY', NULL, 1000, 1000)
                """.trimIndent()
            )

            // 依次执行完整迁移链路 v3 -> v4 -> v5 -> v6 -> v7 -> v8
            AppDatabase.MIGRATION_3_4.migrate(db)
            AppDatabase.MIGRATION_4_5.migrate(db)
            AppDatabase.MIGRATION_5_6.migrate(db)
            AppDatabase.MIGRATION_6_7.migrate(db)
            AppDatabase.MIGRATION_7_8.migrate(db)

            // 1. 校验 snippets 表新增字段与默认值
            val columns = mutableSetOf<String>()
            db.query("PRAGMA table_info(snippets)").use { cursor ->
                while (cursor.moveToNext()) {
                    columns.add(cursor.getString(cursor.getColumnIndexOrThrow("name")))
                }
            }
            assertTrue("应包含 folder_path 列", columns.contains("folder_path"))
            assertTrue("应包含 base_sha 列", columns.contains("base_sha"))
            assertTrue("应包含 conflict_content 列", columns.contains("conflict_content"))

            // 2. 校验两处 B-Tree 索引已创建
            val indexes = mutableSetOf<String>()
            db.query("SELECT name FROM sqlite_master WHERE type = 'index'").use { cursor ->
                while (cursor.moveToNext()) {
                    indexes.add(cursor.getString(0))
                }
            }
            assertTrue("应存在 folder_path 索引", indexes.contains("index_snippets_folder_path"))
            assertTrue("应存在 snippet_snapshots 外键索引", indexes.contains("index_snippet_snapshots_snippet_id"))

            // 3. 校验 snippet_snapshots 表可正常写入与查询
            db.execSQL(
                """
                INSERT INTO snippet_snapshots (snippet_id, title, content, saved_at, reason)
                VALUES (1, 'AutoTagRepo', 'fun a() {}', 2000, '迁移后快照测试')
                """.trimIndent()
            )
            db.query("SELECT COUNT(*) FROM snippet_snapshots").use { cursor ->
                assertTrue(cursor.moveToNext())
                assertEquals(1, cursor.getInt(0))
            }

            // 4. 校验 v6->v7 与 v7->v8 标签清洗精准度
            val tagsById = mutableMapOf<Long, String>()
            db.query("SELECT id, tags, folder_path FROM snippets").use { cursor ->
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(0)
                    tagsById[id] = cursor.getString(1)
                    assertEquals("存量记录 folder_path 默认应为空串", "", cursor.getString(2))
                }
            }
            assertEquals("旧版 Git,Repo,Kotlin 自动标签应被清空", "", tagsById[1L])
            assertEquals("旧版纯语言标签 Markdown 应被清空", "", tagsById[2L])
            assertEquals("用户混合标签必须完整保留", "Markdown,Architecture", tagsById[3L])
            assertEquals("用户自定义单标签必须完整保留", "Backend", tagsById[4L])
        } finally {
            db.close()
            helper.close()
            context.deleteDatabase(dbName)
        }
    }
}
