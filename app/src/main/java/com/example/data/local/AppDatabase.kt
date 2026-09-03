package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.SnippetEntity
import com.example.data.model.SyncHistoryEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [SnippetEntity::class, SyncHistoryEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun snippetDao(): SnippetDao
    abstract fun syncHistoryDao(): SyncHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "snippet_studio_database"
                )
                .addCallback(AppDatabaseCallback(scope))
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
                INSTANCE = instance
                instance
            }
        }

        private class AppDatabaseCallback(
            private val scope: CoroutineScope
        ) : RoomDatabase.Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                INSTANCE?.let { database ->
                    scope.launch(Dispatchers.IO) {
                        populateInitialSnippets(database.snippetDao())
                    }
                }
            }

            suspend fun populateInitialSnippets(snippetDao: SnippetDao) {
                val now = System.currentTimeMillis()
                val sampleSnippets = listOf(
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
                        content = """package com.example.ui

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
                snippetDao.insertAll(sampleSnippets)
            }
        }
    }
}
