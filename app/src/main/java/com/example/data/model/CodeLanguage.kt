package com.example.data.model

enum class CodeLanguage(
    val displayName: String,
    val extension: String,
    val fileIconName: String,
    val mimeType: String,
    val defaultTemplate: String
) {
    MARKDOWN(
        displayName = "Markdown",
        extension = "md",
        fileIconName = "article",
        mimeType = "text/markdown",
        defaultTemplate = """# 笔记与代码备忘
        
## 核心特性
- [x] 快速记录代码片段
- [x] 实时语法高亮
- [ ] 同步到远程 Git 仓库

```kotlin
fun main() {
    println("Hello, Snippet Studio!")
}
```
"""
    ),
    JAVASCRIPT(
        displayName = "JavaScript",
        extension = "js",
        fileIconName = "file_js",
        mimeType = "application/javascript",
        defaultTemplate = """// 异步网络请求处理工具
async function fetchSnippetData(endpoint) {
    try {
        const response = await fetch(endpoint, {
            headers: { 'Accept': 'application/json' }
        });
        if (!response.ok) {
            throw new Error(`HTTP Error: ${'$'}{response.status}`);
        }
        const data = await response.json();
        console.log("Data retrieved successfully", data);
        return data;
    } catch (err) {
        console.error("Failed to fetch snippet data:", err);
        return null;
    }
}
"""
    ),
    KOTLIN(
        displayName = "Kotlin",
        extension = "kt",
        fileIconName = "file_kt",
        mimeType = "text/x-kotlin",
        defaultTemplate = """package com.example.snippet

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

data class CodeSnippet(
    val id: Long,
    val title: String,
    val language: String,
    val isStarred: Boolean = false
)

class SnippetService {
    fun streamSnippets(): Flow<List<CodeSnippet>> = flow {
        val list = listOf(
            CodeSnippet(1, "Retrofit Config", "Kotlin", true),
            CodeSnippet(2, "Compose Glassmorphism", "Kotlin", false)
        )
        emit(list)
    }
}
"""
    ),
    JAVA(
        displayName = "Java",
        extension = "java",
        fileIconName = "file_java",
        mimeType = "text/x-java-source",
        defaultTemplate = """package com.example.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Java 代码片段记录与业务服务
 */
public class SnippetRecord {
    private final Long id;
    private final String title;
    private final String language;
    private final LocalDateTime updatedAt;

    public SnippetRecord(Long id, String title, String language) {
        this.id = id;
        this.title = title;
        this.language = language;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    @Override
    public String toString() {
        return String.format("SnippetRecord[id=%d, title='%s', lang='%s', time=%s]", 
            id, title, language, updatedAt);
    }

    public static void main(String[] args) {
        SnippetRecord record = new SnippetRecord(101L, "Spring Boot Microservice", "Java");
        System.out.println("Initialized: " + record);
    }
}
"""
    ),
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
    <title>Snippet Studio Card</title>
    <style>
        .glass-card {
            background: rgba(255, 255, 255, 0.85);
            backdrop-filter: blur(20px);
            border-radius: 16px;
            padding: 24px;
            box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1);
        }
    </style>
</head>
<body>
    <div class="glass-card">
        <h2>⚡ Modern Glass Effect</h2>
        <p>Crafted with clean UI and high contrast typography.</p>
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
        defaultTemplate = """import os
import json
from typing import List, Dict, Optional

class SnippetManager:
    def __init__(self, storage_dir: str = "./snippets"):
        self.storage_dir = storage_dir
        os.makedirs(self.storage_dir, exist_ok=True)
        
    def export_snippets(self, snippets: List[Dict]) -> bool:
        \"\"\"Export local code snippets to JSON file.\"\"\"
        target_path = os.path.join(self.storage_dir, "backup.json")
        with open(target_path, "w", encoding="utf-8") as f:
            json.dump(snippets, f, ensure_ascii=False, indent=2)
        print(f"Successfully exported {len(snippets)} snippets to {target_path}")
        return True

if __name__ == "__main__":
    manager = SnippetManager()
    print("Snippet manager initialized.")
"""
    ),
    PROMPT(
        displayName = "Prompt",
        extension = "txt",
        fileIconName = "sparkle",
        mimeType = "text/plain",
        defaultTemplate = """# Role: Senior Android Architect & Code Reviewer

## Objective:
Analyze the provided Kotlin / Jetpack Compose code snippet for:
1. Performance optimizations (recomposition hygiene, remember, derivedStateOf)
2. Architecture patterns (Clean MVI / MVVM, unidirectional data flow)
3. Material 3 compliance and edge-to-edge best practices

## Input Constraints:
- Provide actionable, refactored code blocks
- Explain the 'Why' behind every architectural decision
"""
    ),
    SQL(
        displayName = "SQL",
        extension = "sql",
        fileIconName = "file_sql",
        mimeType = "application/sql",
        defaultTemplate = """-- 创建代码片段表结构
CREATE TABLE IF NOT EXISTS snippets (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    title TEXT NOT NULL,
    language TEXT NOT NULL,
    content TEXT NOT NULL,
    is_starred INTEGER DEFAULT 0,
    git_sync_status TEXT DEFAULT 'LOCAL_ONLY',
    created_at INTEGER NOT NULL,
    updated_at INTEGER NOT NULL
);

-- 创建快速查询索引
CREATE INDEX IF NOT EXISTS idx_snippets_lang ON snippets(language);
CREATE INDEX IF NOT EXISTS idx_snippets_starred ON snippets(is_starred);

-- 查询所有星标片段
SELECT id, title, language, updated_at
FROM snippets
WHERE is_starred = 1
ORDER BY updated_at DESC;
"""
    ),
    JSON(
        displayName = "JSON",
        extension = "json",
        fileIconName = "file_json",
        mimeType = "application/json",
        defaultTemplate = """{
  "app": "Snippet Studio",
  "version": "1.0.0",
  "sync": {
    "provider": "GitHub Gists",
    "autoSync": true,
    "lastSynced": "2026-09-02T10:30:00Z"
  },
  "settings": {
    "theme": "Tokyo Night",
    "editorFontSize": 14,
    "lineNumbers": true
  }
}
"""
    ),
    CSS(
        displayName = "CSS",
        extension = "css",
        fileIconName = "file_css",
        mimeType = "text/css",
        defaultTemplate = """:root {
    --primary-glow: #38bdf8;
    --card-surface: rgba(30, 41, 59, 0.8);
    --border-subtle: rgba(255, 255, 255, 0.1);
}

.code-container {
    display: flex;
    flex-direction: column;
    background: var(--card-surface);
    border: 1px solid var(--border-subtle);
    border-radius: 12px;
    padding: 16px;
    font-family: 'SF Mono', Consolas, monospace;
}
"""
    ),
    RUST(
        displayName = "Rust",
        extension = "rs",
        fileIconName = "file_rs",
        mimeType = "text/x-rust",
        defaultTemplate = """use std::collections::HashMap;

#[derive(Debug, Clone)]
pub struct Snippet {
    pub id: u64,
    pub title: String,
    pub content: String,
    pub starred: bool,
}

pub fn filter_starred(snippets: &[Snippet]) -> Vec<&Snippet> {
    snippets.iter().filter(|s| s.starred).collect()
}

fn main() {
    println!("Snippet Studio Rust Engine Ready");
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
	"encoding/json"
	"fmt"
	"time"
)

type Snippet struct {
	ID        int64     `json:"id"`
	Title     string    `json:"title"`
	Language  string    `json:"language"`
	UpdatedAt time.Time `json:"updated_at"`
}

func main() {
	s := Snippet{
		ID:        101,
		Title:     "Go Git Sync Handler",
		Language:  "Go",
		UpdatedAt: time.Now(),
	}
	data, _ := json.MarshalIndent(s, "", "  ")
	fmt.Println(string(data))
}
"""
    ),
    SHELL(
        displayName = "Shell",
        extension = "sh",
        fileIconName = "file_sh",
        mimeType = "application/x-sh",
        defaultTemplate = """#!/usr/bin/env bash
# Git snippet backup automated script
set -euo pipefail

REPO_DIR="${'$'}{HOME}/.snippet_studio_git"
echo "==> Syncing snippets to remote Git repository..."

if [ ! -d "${'$'}REPO_DIR" ]; then
    git clone https://github.com/user/my-snippets.git "${'$'}REPO_DIR"
fi

cd "${'$'}REPO_DIR"
git pull origin main --rebase
git add .
git commit -m "Auto sync code snippets - $(date +'%Y-%m-%d %H:%M:%S')" || true
git push origin main

echo "==> Done!"
"""
    );

    companion object {
        fun fromDisplayName(name: String): CodeLanguage {
            return entries.firstOrNull { it.displayName.equals(name, ignoreCase = true) }
                ?: fromExtension(name)
                ?: MARKDOWN
        }

        fun fromExtension(ext: String): CodeLanguage? {
            val cleanExt = ext.removePrefix(".").lowercase()
            return entries.firstOrNull { it.extension.equals(cleanExt, ignoreCase = true) }
        }
    }
}
