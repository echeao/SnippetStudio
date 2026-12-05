package com.aistudio.snippetstudio.data.model

/**
 * =========================================================================================
 * 架构分层：数据模型层 (Data Model Layer)
 * 模块定位：编程语言元数据枚举 (Language Metadata & Preset Templates)
 *
 * 【新人导读与 Android 原生开发要点】：
 * 1. 语法系统字典映射：
 *    - 将编程语言的显示名称（如 "Kotlin"）、文件扩展名（如 "kt"）、图标键名（如 "file_kt"）、
 *      MIME 类型（如 "text/x-kotlin"）与代表性开箱即用工业级模板进行集中绑定。
 * 2. 跨模块协作：
 *    - 驱动 [SyntaxHighlighter] 进行正则表达式分词匹配；
 *    - 驱动 [LocalDiskStorageService] 与 [GitSyncService] 生成物理文件后缀；
 *    - 驱动 [SoraLanguageHelper] 挂载 TextMate 语法定义。
 * 3. 性能注意：
 *    - 枚举遍历在 Kotlin 1.9+ 推荐使用 `entries` 代替旧的 `values()`，
 *      因为 `entries` 返回预分配的不变列表，消除了每次调用分配新数组的 GC 开销。
 * =========================================================================================
 *
 * @property displayName UI 显示的语言名称
 * @property extension 物理代码文件标准扩展名（不含点）
 * @property fileIconName 对应的矢量图标键名
 * @property mimeType 标准 MIME 内容类型
 * @property defaultTemplate 新建该语言代码片段时的初始样板代码
 */
enum class CodeLanguage(
    val displayName: String,
    val extension: String,
    val fileIconName: String,
    val mimeType: String,
    val defaultTemplate: String
) {
    // =========================================================================
    // 语言枚举项定义区 (Language Enum Entries)
    // 每个枚举实例均封装了：显示名、物理扩展名、图标、MIME 类型以及工程级模板
    // =========================================================================

    /**
     * Markdown 富文本标记语言
     * - 应用场景：架构设计决策记录 (ADR)、README 撰写、需求规格说明与技术笔记
     * - 特性：支持渲染 GFM 扩展语法、LaTeX 数学公式与 Mermaid 架构时序图
     */
    MARKDOWN(
        displayName = "Markdown",
        extension = "md",
        fileIconName = "article",
        mimeType = "text/markdown",
        defaultTemplate = """# ADR-042: 离线代码片段本地持久化与增量同步架构设计

> **状态**: `Accepted` | **日期**: 2026-09-13 | **负责人**: @Architecture-Team

## 1. 背景与上下文 (Context)
随着移动端代码片段数量突破万级，原有的单层内存缓存策略出现偶发性 GC 卡顿，且跨端多设备同步时缺乏冲突检测机制。需要设计兼顾 120Hz 流畅渲染与多端一致性的持久化方案。

## 2. 方案技术权衡 (Trade-offs)

| 评估维度 | 方案 A: 纯 SQLite+WAL (当前方案) | 方案 B: 纯 JSON 本地文件 |
| :--- | :--- | :--- |
| **首屏检索延迟** | **< 4ms (B-Tree 索引)** | ~80ms (全量解析) |
| **并发事务隔离** | **ACID 级别强保障** | 需手写文件锁，易竞争 |
| **存储膨胀率** | 紧凑，极低碎片率 | 文本冗余高 |

## 3. 架构数据流图 (Workflow)

```mermaid
sequenceDiagram
    autonumber
    actor User as 开发者
    participant UI as 120Hz Compose UI
    participant VM as SnippetViewModel
    participant DB as SQLite / Room 存储引擎
    
    User->>UI: 编辑/保存代码片段
    UI->>VM: dispatch(SaveAction)
    VM->>DB: 事务写入 & 更新 FTS4 全文索引
    DB-->>VM: 成功回调 (Id, Timestamp)
    VM-->>UI: StateFlow 状态发射，零 GC 刷新
```

## 4. 落地实施清单
- [x] 完成数据库 Migration 脚本回归测试
- [x] 验证冷启动 10,000 条数据加载耗时 < 16ms
- [ ] 接入增量 Git Commit 同步管道
"""
    ),

    /**
     * JavaScript 动态脚本语言
     * - 应用场景：Web 前端交互逻辑、Node.js 后端服务、轻量自动化脚本
     * - 语法支持：ESNext 语法、异步 Promise、Async/Await 及 AbortSignal 控制流
     */
    JAVASCRIPT(
        displayName = "JavaScript",
        extension = "js",
        fileIconName = "file_js",
        mimeType = "application/javascript",
        defaultTemplate = """/**
 * 现代健壮异步 Fetch 客户端：支持 AbortSignal 超时与指数退避重试
 */
async function resilientFetch(url, options = {}, retries = 3, timeoutMs = 8000) {
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), timeoutMs);

    try {
        const response = await fetch(url, {
            ...options,
            signal: controller.signal,
            headers: { 'Accept': 'application/json', ...(options.headers || {}) }
        });

        if (!response.ok) {
            throw new Error(`HTTP [${'$'}{response.status}] ${'$'}{response.statusText}`);
        }
        return await response.json();
    } catch (err) {
        const isAbort = err.name === 'AbortError';
        if (retries > 0 && !isAbort) {
            const delay = Math.min(1000 * 2 ** (3 - retries), 5000);
            await new Promise(resolve => setTimeout(resolve, delay));
            return resilientFetch(url, options, retries - 1, timeoutMs);
        }
        throw isAbort ? new Error(`Request timeout after ${'$'}{timeoutMs}ms`) : err;
    } finally {
        clearTimeout(timeoutId);
    }
}
"""
    ),

    /**
     * TypeScript 强类型超集
     * - 应用场景：大型前端工程、React / Vue 强类型组件、企业级全栈应用
     * - 特性：内置类型保护、泛型萃取、Discriminated Union 区分联合类型
     */
    TYPESCRIPT(
        displayName = "TypeScript",
        extension = "ts",
        fileIconName = "file_ts",
        mimeType = "application/typescript",
        defaultTemplate = """/**
 * 现代 TypeScript 5+ 类型安全异步结果管道 (Result Pattern)
 */
export type Result<T, E = Error> =
    | { readonly success: true; readonly data: T }
    | { readonly success: false; readonly error: E };

export interface FetchOptions<T> {
    readonly timeoutMs?: number;
    readonly parser: (raw: unknown) => T;
}

export async function safeFetchPipeline<T>(
    url: string,
    options: FetchOptions<T>
): Promise<Result<T, Error>> {
    const { timeoutMs = 5000, parser } = options;
    const controller = new AbortController();
    const timer = setTimeout(() => controller.abort(), timeoutMs);

    try {
        const res = await fetch(url, { signal: controller.signal });
        if (!res.ok) {
            return {
                success: false,
                error: new Error(`[HTTP ${'$'}{res.status}] ${'$'}{res.statusText}`)
            };
        }
        const json: unknown = await res.json();
        return { success: true, data: parser(json) };
    } catch (err: unknown) {
        return {
            success: false,
            error: err instanceof Error ? err : new Error(String(err))
        };
    } finally {
        clearTimeout(timer);
    }
}
"""
    ),

    /**
     * Kotlin 现代多平台静态类型语言
     * - 应用场景：Android 官方原生开发推荐语言、KMP 跨平台逻辑共享、Ktor 云原生后端
     * - 关键机制：协程轻量级并发（Flow）、数据类、扩展函数与空安全类型系统
     */
    KOTLIN(
        displayName = "Kotlin",
        extension = "kt",
        fileIconName = "file_kt",
        mimeType = "text/x-kotlin",
        defaultTemplate = """package com.example.feature.snippet

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 现代 MVI / 响应式架构：不可变状态流管理范式
 */
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String, val cause: Throwable? = null) : UiState<Nothing>
}

class SnippetStateManager<T>(
    private val scope: CoroutineScope,
    private val fetcher: suspend () -> T
) {
    private val _uiState = MutableStateFlow<UiState<T>>(UiState.Loading)
    val uiState = _uiState.asStateFlow()

    fun refresh() {
        scope.launch {
            _uiState.update { UiState.Loading }
            runCatching { fetcher() }
                .onSuccess { data -> _uiState.update { UiState.Success(data) } }
                .onFailure { err -> _uiState.update { UiState.Error(err.localizedMessage ?: "Unknown", err) } }
        }
    }
}
"""
    ),

    /**
     * Java 面向对象企业级开发基石
     * - 应用场景：Android 历史代码资产兼容、Spring Boot 微服务架构与大数据基座
     * - 特性：示例结合 Java 21+ 虚拟线程与不可变 Record 语法
     */
    JAVA(
        displayName = "Java",
        extension = "java",
        fileIconName = "file_java",
        mimeType = "text/x-java-source",
        defaultTemplate = """package com.example.service;

import java.time.Instant;
import java.util.concurrent.*;
import java.util.List;

/**
 * 现代 Java 21+ 虚拟线程与不可变数据模型
 */
public class ModernServiceEngine {

    public record SnippetPayload(
        String id,
        String language,
        String content,
        Instant createdAt
    ) {}

    public static CompletableFuture<List<SnippetPayload>> fetchBatchAsync(List<String> ids) {
        // 利用 Java 21 虚拟线程执行器实现超轻量高并发
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var tasks = ids.stream()
                .map(id -> CompletableFuture.supplyAsync(() -> 
                    new SnippetPayload(id, "Java", "System payload for " + id, Instant.now()), executor))
                .toList();

            return CompletableFuture.allOf(tasks.toArray(CompletableFuture[]::new))
                .thenApply(v -> tasks.stream().map(CompletableFuture::join).toList());
        }
    }
}
"""
    ),

    /**
     * HTML 超文本标记语言
     * - 应用场景：Web 结构骨架、内嵌混合网页组件、移动端 WebView 载荷
     */
    HTML(
        displayName = "HTML",
        extension = "html",
        fileIconName = "file_html",
        mimeType = "text/html",
        defaultTemplate = """<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Modern Glassmorphism Component</title>
    <style>
        :root {
            --primary: #06b6d4;
            --bg-dark: #0f172a;
            --glass-bg: rgba(30, 41, 59, 0.7);
            --border: rgba(255, 255, 255, 0.1);
        }
        * { box-sizing: border-box; margin: 0; padding: 0; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
            background: radial-gradient(circle at 50% 0%, #1e293b, var(--bg-dark));
            color: #f8fafc;
            display: grid;
            place-items: center;
            min-height: 100vh;
            padding: 1.5rem;
        }
        .card {
            background: var(--glass-bg);
            backdrop-filter: blur(16px);
            -webkit-backdrop-filter: blur(16px);
            border: 1px solid var(--border);
            border-radius: 16px;
            padding: 2rem;
            max-width: 480px;
            box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.5), 0 8px 10px -6px rgba(0, 0, 0, 0.5);
            transition: transform 0.3s cubic-bezier(0.34, 1.56, 0.64, 1);
        }
        .card:hover { transform: translateY(-4px); }
        h1 { font-size: 1.5rem; font-weight: 700; color: #fff; margin-bottom: 0.5rem; }
        p { color: #94a3b8; font-size: 0.95rem; line-height: 1.6; margin-bottom: 1.5rem; }
        .badge {
            display: inline-flex;
            align-items: center;
            padding: 0.25rem 0.75rem;
            border-radius: 9999px;
            font-size: 0.75rem;
            font-weight: 600;
            background: rgba(6, 182, 212, 0.15);
            color: var(--primary);
            border: 1px solid rgba(6, 182, 212, 0.3);
            margin-bottom: 1rem;
        }
    </style>
</head>
<body>
    <div class="card">
        <span class="tag">Production Ready</span>
        <h2>⚡ Modern Glass Card</h2>
        <p>纯 CSS 亚像素级毛玻璃自适应组件。支持原生硬件加速与暗黑模式自然融合。</p>
        <button class="action-btn" onclick="this.textContent = 'Active State Triggered!'">点击体验响应</button>
    </div>
</body>
</html>
"""
    ),
    PYTHON(
        displayName = "Python",
        extension = "py",
        fileIconName = "file_py",
        mimeType = "text/x-python",
        defaultTemplate = """from __future__ import annotations
import asyncio
from dataclasses import dataclass
from typing import Sequence, TypeVar

T = TypeVar("T")

@dataclass(slots=True, frozen=True)
class PipelineResult:
    task_id: str
    status: str
    payload: dict[str, str | int]

async def fetch_worker(client_id: str, delay: float) -> PipelineResult:
    \"\"\"模拟现代非阻塞高并发异步 I/O 工作单元\"\"\"
    await asyncio.sleep(delay)
    return PipelineResult(
        task_id=client_id,
        status="SUCCESS",
        payload={"processed_at": 1726000000, "worker": client_id}
    )

async def main(tasks: Sequence[tuple[str, float]]) -> list[PipelineResult]:
    # Python 3.11+ 现代结构化并发模型
    async with asyncio.TaskGroup() as tg:
        coroutines = [tg.create_task(fetch_worker(tid, delay)) for tid, delay in tasks]
    return [task.result() for task in coroutines]

if __name__ == "__main__":
    jobs = [("task-alpha", 0.1), ("task-beta", 0.15)]
    results = asyncio.run(main(jobs))
    print(f"Pipeline executed successfully: ${'$'}{len(results)} jobs done.")
"""
    ),
    PROMPT(
        displayName = "Prompt",
        extension = "txt",
        fileIconName = "sparkle",
        mimeType = "text/plain",
        defaultTemplate = """<system_prompt>
<role>
资深系统架构师与代码质量审查专家（Staff Software Engineer）
</role>

<context>
你正在对关键业务微服务模块进行严格的代码审查（Code Review）。目标是在保证最高性能与内存安全的同时，提升模块的可维护性与架构扩展性。
</context>

<workflow>
在输出最终结论前，请严格遵循以下思考链（Chain of Thought）：
1. 架构定位：识别代码的分层归属与职责边界（SRP 原则）。
2. 缺陷排查：检查是否存在并发竞争、内存泄露、协程泄漏及异常静默吞没。
3. 性能优化：评估时间/空间复杂度，提出重组或缓存优化方案。
4. 改进重构：给出兼顾向后兼容性的最佳工程落地代码。
</workflow>

<constraints>
- 必须遵循 SOLID 设计原则与语言官方现代化编程规范。
- 拒绝模棱两可的泛泛而谈，每个建议必须指出具体的代码行与重构落地代码。
- 严禁引入非必要的重量级外部依赖。
</constraints>

<output_schema format="markdown">
### 1. 架构健康度诊断与关键风险
### 2. 逐项优化建议与根因分析
### 3. 重构后的生产级推荐实现代码
</output_schema>
</system_prompt>
"""
    ),
    SQL(
        displayName = "SQL",
        extension = "sql",
        fileIconName = "file_sql",
        mimeType = "application/sql",
        defaultTemplate = """-- 现代分析型 SQL：CTE 公用表表达式与多维度窗口分析函数
WITH snippet_metrics AS (
    SELECT 
        id,
        title,
        category,
        length(content) AS content_length,
        created_at,
        ROW_NUMBER() OVER(PARTITION BY category ORDER BY updated_at DESC) AS recency_rank,
        AVG(length(content)) OVER(PARTITION BY category) AS avg_category_length
    FROM snippets
    WHERE is_starred = 1
),
ranked_performance AS (
    SELECT 
        *,
        content_length - avg_category_length AS diff_from_mean,
        DENSE_RANK() OVER(ORDER BY content_length DESC) AS global_size_rank
    FROM snippet_metrics
)
SELECT 
    id,
    title,
    category,
    content_length,
    ROUND(diff_from_mean, 2) AS length_deviation,
    global_size_rank
FROM ranked_performance
WHERE recency_rank <= 3
ORDER BY category ASC, recency_rank ASC;
"""
    ),
    JSON(
        displayName = "JSON",
        extension = "json",
        fileIconName = "file_json",
        mimeType = "application/json",
        defaultTemplate = """{
  "code": 200,
  "message": "Operation completed successfully",
  "data": {
    "collection": "snippets",
    "items": [
      {
        "id": "snp_940182",
        "title": "MVI Architecture Template",
        "language": "Kotlin",
        "is_starred": true,
        "metrics": { "lines": 42, "views": 128 },
        "tags": ["Android", "Architecture", "Compose"]
      }
    ]
  },
  "pagination": {
    "has_more": true,
    "next_cursor": "eyJpZCI6OTQwMTgyfQ==",
    "total_count": 156
  },
  "trace_id": "req_01h9v8wz58k2819x"
}
"""
    ),
    CSS(
        displayName = "CSS",
        extension = "css",
        fileIconName = "file_css",
        mimeType = "text/css",
        defaultTemplate = """:root {
    --brand-primary: hsl(217, 91%, 60%);
    --surface-bg: hsl(222, 47%, 11%);
    --text-main: hsl(210, 40%, 98%);
    --radius-md: 14px;
    --transition-snappy: 200ms cubic-bezier(0.16, 1, 0.3, 1);
}

.snippet-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(clamp(280px, 40vw, 360px), 1fr));
    gap: 1.25rem;
    padding: 1.5rem;
}

.snippet-card {
    background: var(--surface-bg);
    border: 1px solid hsl(217, 33%, 20%);
    border-radius: var(--radius-md);
    padding: 1.25rem;
    transition: transform var(--transition-snappy), border-color var(--transition-snappy);
    will-change: transform;
}

.snippet-card:hover {
    transform: translateY(-2px);
    border-color: var(--brand-primary);
}
"""
    ),
    RUST(
        displayName = "Rust",
        extension = "rs",
        fileIconName = "file_rs",
        mimeType = "text/x-rust",
        defaultTemplate = """use std::fmt;
use std::time::{SystemTime, UNIX_EPOCH};

#[derive(Debug)]
pub enum StudioError {
    EmptyContent,
    StorageFailure(String),
}

impl fmt::Display for StudioError {
    fn fmt(&self, f: &mut fmt::Formatter<'_>) -> fmt::Result {
        match self {
            Self::EmptyContent => write!(f, "Snippet content cannot be empty"),
            Self::StorageFailure(msg) => write!(f, "Storage I/O failed: {msg}"),
        }
    }
}

impl std::error::Error for StudioError {}

#[derive(Debug, Clone)]
pub struct SnippetRecord {
    pub id: u64,
    pub title: String,
    pub timestamp: u64,
}

impl SnippetRecord {
    pub fn new(id: u64, title: &str) -> Result<Self, StudioError> {
        if title.trim().is_empty() {
            return Err(StudioError::EmptyContent);
        }
        let now = SystemTime::now()
            .duration_since(UNIX_EPOCH)
            .map_err(|e| StudioError::StorageFailure(e.to_string()))?
            .as_secs();

        Ok(Self {
            id,
            title: title.to_string(),
            timestamp: now,
        })
    }
}
"""
    ),
    GO(
        displayName = "Go",
        extension = "go",
        fileIconName = "file_go",
        mimeType = "text/x-go",
        defaultTemplate = """package main

import (
	"context"
	"fmt"
	"sync"
	"time"
)

type Job struct {
	ID    int
	Input string
}

type Result struct {
	JobID  int
	Output string
	Err    error
}

func Worker(ctx context.Context, id int, jobs <-chan Job, results chan<- Result, wg *sync.WaitGroup) {
	defer wg.Done()
	for {
		select {
		case <-ctx.Done():
			return
		case job, ok := <-jobs:
			if !ok {
				return
			}
			// 执行工作处理并返回结果
			results <- Result{JobID: job.ID, Output: fmt.Sprintf("Worker [%d] processed: %s", id, job.Input)}
		}
	}
}

func main() {
	ctx, cancel := context.WithTimeout(context.Background(), 2*time.Second)
	defer cancel()

	jobs := make(chan Job, 10)
	results := make(chan Result, 10)
	var wg sync.WaitGroup

	for w := 1; w <= 3; w++ {
		wg.Add(1)
		go Worker(ctx, w, jobs, results, &wg)
	}

	for j := 1; j <= 5; j++ {
		jobs <- Job{ID: j, Input: fmt.Sprintf("Snippet-Task-%d", j)}
	}
	close(jobs)
	wg.Wait()
	close(results)
}
"""
    ),
    SHELL(
        displayName = "Shell",
        extension = "sh",
        fileIconName = "file_sh",
        mimeType = "application/x-sh",
        defaultTemplate = """#!/usr/bin/env bash
# 生产级代码片段本地与远程增量同步守护脚本
set -euo pipefail
IFS=${'$'}'\\n\\t'

readonly LOCK_FILE="/tmp/snippet_studio_sync.lock"
readonly LOG_TAG="[SnippetStudio-Sync]"

log_info() { printf "\\033[32m%s [INFO] %s\\033[0m\\n" "${'$'}LOG_TAG" "${'$'}*"; }
log_err()  { printf "\\033[31m%s [ERROR] %s\\033[0m\\n" "${'$'}LOG_TAG" "${'$'}*" >&2; }

cleanup() {
    rm -f "${'$'}LOCK_FILE"
    log_info "资源清理完成，释放执行锁。"
}
trap cleanup EXIT INT TERM

# 防重入互斥锁控制
if [ -e "${'$'}LOCK_FILE" ]; then
    log_err "已有同步任务运行中 (Lock: ${'$'}LOCK_FILE)，退出本次执行。"
    exit 1
fi
touch "${'$'}LOCK_FILE"

log_info "开始执行增量代码片段归档与健康校验..."
# 核心业务逻辑执行区
log_info "所有任务执行成功完成。"
"""
    );

    companion object {
        /**
         * 跨平台与输入兼容的语言枚举解析器
         *
         * 【新人导读与核心算法步骤】：
         * 1. 严格名称匹配：优先采用不区分大小写的全名比对（如 "TypeScript" 或 "typescript"）；
         * 2. 后缀降级尝试：若用户或输入源传递的是文件后缀格式（如 "ts"），则自动调用 [fromExtension]；
         * 3. 稳健安全兜底：若前两步均未命中，系统拒绝抛出 NoSuchElementException，而是保底回退为 [MARKDOWN]。
         *    这一设计确保即使遇到极冷门文件格式，UI 高亮解析器与编辑器组件仍能以 Markdown 富文本或纯文本安全渲染，
         *    彻底杜绝因未知扩展名引发的空指针或白屏崩溃。
         *
         * @param name 语言名称（例如 "Kotlin", "python", "TypeScript"）或文件扩展名
         * @return 匹配的 [CodeLanguage]，若无法匹配则保底返回通用富文本格式 [MARKDOWN]
         */
        fun fromDisplayName(name: String): CodeLanguage {
            // 步骤一：在 Kotlin 1.9+ entries 不可变列表中高效线性检索 displayName
            val matchedByName = entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) }
            if (matchedByName != null) {
                // 命中显示名，直接返回实例
                return matchedByName
            }

            // 步骤二：若显示名未命中，尝试将输入视作文件扩展名进行次级探测
            val matchedByExt = fromExtension(name)
            if (matchedByExt != null) {
                // 命中扩展名，返回对应语言
                return matchedByExt
            }

            // 步骤三：双重判定均落空时的防御性兜底（默认降级为 Markdown）
            return MARKDOWN
        }

        /**
         * 根据物理文件扩展名解析对应的 [CodeLanguage] 枚举实例。
         *
         * 【新人导读与核心算法步骤】：
         * 1. 文本净化规整：使用 `removePrefix(".")` 自动剔除可能携带的前缀圆点（如 ".kt" -> "kt"），
         *    并转为全小写，避免跨系统（Windows/Linux/macOS）文件系统大小写敏感度差异导致的匹配失误；
         * 2. 不变集合遍历：利用 `entries` 预分配静态只读列表进行不区分大小写的高性能匹配；
         * 3. 可空返回语义：若输入为不支持的专有扩展名，显式返回 `null`，将决断权交由上层调用方（如采用二进制展示或弹窗提示）。
         *
         * @param ext 文件后缀字符串（可带或不带前导点，如 ".kt" 或 "py"）
         * @return 匹配的 [CodeLanguage]，若不支持该扩展名则返回 null
         */
        fun fromExtension(ext: String): CodeLanguage? {
            // 步骤一：输入字符串标准化（去点号前缀并转全小写）
            val cleanExt = ext.removePrefix(".").lowercase()
            // 步骤二：在 entries 列表中匹配 extension 属性
            return entries.firstOrNull { it.extension.equals(cleanExt, ignoreCase = true) }
        }
    }
}
