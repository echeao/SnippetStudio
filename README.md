# Snippet Studio 📱

<div align="center">

![Snippet Studio Banner](https://img.shields.io/badge/Snippet%20Studio-Code%20Manager-blue?style=for-the-badge&logo=android)

**专为开发者打造的现代化 Android 代码片段管理与 Git 云端同步利器**

[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Min SDK](https://img.shields.io/badge/Min%20SDK-24-informational?style=flat-square)](https://developer.android.com/)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-36-success?style=flat-square)](https://developer.android.com/)
[![Build Status](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-2088FF?style=flat-square&logo=githubactions&logoColor=white)](.github/workflows/build-apk.yml)
[![License](https://img.shields.io/badge/License-Apache%202.0-orange?style=flat-square)](LICENSE)

[功能特性](#-核心功能亮点) • [技术架构](#-技术架构一览) • [快速开始](#-快速开始) • [自动构建与打包](#-自动构建与-cicd) • [贡献指南](#-参与贡献)

</div>

---

## 📖 项目简介

**Snippet Studio** 是一款基于 **Jetpack Compose** 和 **Material 3** 规范构建的现代化 Android 应用。它旨在帮助开发者在移动端高效收集、查看、编辑与管理常用代码片段，并通过 **Git 远程仓库（GitHub / GitLab / Gitee 等）** 实现代码片段的跨设备双向同步与云端备份。

无论是在会议中记录关键代码段，还是在外出时查阅常用算法与配置，Snippet Studio 都能为您提供媲美桌面级编辑器的极速体验。

---

## ✨ 核心功能亮点

### 🎨 1. Material 3 现代化设计美学
- **主题适配**：原生支持沉浸式深色模式（Dark Theme）与浅色模式（Light Theme），随心切换。
- **流体交互**：采用精美圆角卡片、平滑过渡动画与响应式布局，界面精致利落。

### 📝 2. 专业级代码编辑与语法高亮
- **Sora Editor 深度集成**：基于高性能 `sora-editor` 与 `TextMate` 语法定义引擎，带来流畅的代码高亮体验。
- **多语言支持**：涵盖 Kotlin、Java、Python、JavaScript、TypeScript、C++、Rust、Go、HTML、CSS、SQL、JSON 等主流语言。
- **快捷工具栏**：支持一键缩进、代码格式化、复制与分享。

### 🔄 3. Git 远程仓库双向同步
- **多平台接入**：支持 GitHub、GitLab、Gitee 等任意标准 Git 托管平台。
- **安全认证**：采用 Personal Access Token (PAT) 本地安全存储与鉴权。
- **版本同步**：支持代码片段远程拉取（Pull）、推送（Push）、冲突检测与同步日志追踪。

### 🗂️ 4. 高性能本地存储与智能检索
- **Room 数据库持久化**：保证离线状态下的毫秒级快速读写。
- **智能筛选与检索**：支持多语言过滤、收藏置顶、创建时间排序与全文关键字即时搜索。

### 📊 5. 数据洞察与快速模板
- **语言占比统计**：直观展示各类语言代码片段的分布占比。
- **模板快捷预设**：内置常用算法、网络请求模板、常用配置，一键快速新建。

---

## 🛠️ 技术架构一览

本项目严格遵循现代 Android 开发的最佳实践与 Google 官方架构指南：

```
SnippetStudio/
├── app/
│   ├── src/main/java/com/example/
│   │   ├── data/                 # 数据层
│   │   │   ├── local/            # Room 数据库、DAO 与实体定义
│   │   │   ├── model/            # 核心领域模型与枚举
│   │   │   ├── remote/           # Git API / HTTP 远程通信
│   │   │   └── repository/       # 仓库层（单一数据源管理）
│   │   ├── ui/                   # 表现层 (Jetpack Compose)
│   │   │   ├── components/       # 可复用 UI 组件与卡片
│   │   │   ├── screens/          # 主屏与各功能选项卡 (Dashboard, Files, GitSync, Settings)
│   │   │   ├── syntax/           # Sora Editor 语法高亮扩展
│   │   │   ├── theme/            # Material 3 主题、色彩与排版定义
│   │   │   └── viewmodel/        # ViewModel 与 UI 状态管理 (StateFlow)
│   │   └── MainActivity.kt       # 单 Activity 入口
└── gradle/                       # Gradle 版本目录与依赖统一管理
```

### 核心技术栈清单

| 技术 / 组件 | 用途与说明 |
| :--- | :--- |
| **Kotlin 2.2** | 核心开发语言，享受现代协程与语法特性 |
| **Jetpack Compose** | 声明式 UI 框架，构建高性能 Material 3 界面 |
| **AndroidX Room (KSP)** | 嵌入式 SQLite ORM 数据库，结合 Flow 实现响应式查询 |
| **Sora Editor** | Android 移动端专业代码高亮与编辑引擎 |
| **Coroutines & Flow** | 异步并发处理与状态流响应式管道 |
| **Retrofit 2 & OkHttp 3** | RESTful 网络客户端与拦截器处理 |
| **Secrets Gradle Plugin** | 安全注入环境变量，防止敏感凭据外泄 |
| **GitHub Actions** | 自动化 CI 构建、测试与 APK 签名发布流水线 |

---

## 🚀 快速开始

### 1. 环境准备
在开始编译前，请确保您的开发环境满足以下要求：
- **JDK**：OpenJDK 17 或 Temurin 17
- **Android Studio**：Ladybug (2024.2.1) 或更高版本
- **Android SDK**：Compile SDK 36 (Android 15+), Min SDK 24 (Android 7.0+)

### 2. 克隆项目
```bash
git clone https://github.com/your-username/SnippetStudio.git
cd SnippetStudio
```

### 3. 配置环境变量（可选）
项目使用 `Secrets Gradle Plugin` 管理敏感变量。您可以根据需要创建 `.env` 文件：
```bash
# 复制示例配置文件
cp .env.example .env
```
> **说明**：如果未配置 `.env`，构建系统会自动使用 `.env.example` 中的默认配置，不影响基本功能编译。

### 4. 本地编译与运行
- **编译 Debug APK**：
  ```bash
  # Linux / macOS
  ./gradlew assembleDebug

  # Windows PowerShell
  .\gradlew.bat assembleDebug
  ```
- 编译生成的 APK 文件位于：`app/build/outputs/apk/debug/app-debug.apk`，并已同步归档至 `docs/app-debug.apk`。

---

## 📦 自动构建与 CI/CD

本项目集成了全面的 **GitHub Actions** 自动化工作流（CI/CD），位于 [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml)。

### 1. 自动触发场景
- **代码推送 (Push)**：每次推送到 `main` 或 `master` 分支时自动触发构建与检查。
- **发起 PR (Pull Request)**：提交 PR 时执行自动化编译测试。
- **版本发布 (Tag)**：推送符合 `v*` 格式的语义化标签（如 `v1.0.0`）时，自动构建并发布到 GitHub Releases。
- **手动触发 (Workflow Dispatch)**：在 GitHub 仓库的 `Actions` 页面中，可手动触发构建并自由选择打包 `Debug` 或 `Release` 版本。

### 2. 如何下载生成的 APK
1. 进入 GitHub 仓库页面，点击顶部的 **Actions** 标签页。
2. 点击最近一次成功的构建记录。
3. 滚动到页面底部的 **Artifacts** 区域，即可直接下载打包生成的 `app-debug.apk` 或 `app-release.apk`。
4. 如果是正式发布的 Tag，可直接在仓库右侧的 **Releases** 页面下载附带签名的 Release APK。

### 3. 配置 Release 自动签名（可选）
若需在 CI 中自动输出经过正式签名的 Release 包，请在 GitHub 仓库的 **Settings -> Secrets and variables -> Actions** 中添加以下密钥：

| Secret 变量名 | 说明 |
| :--- | :--- |
| `SIGNING_KEY` | 签名证书 JKS 文件的 Base64 编码字符串（`base64 -w 0 my-upload-key.jks`） |
| `KEY_ALIAS` | 密钥别名（例如 `upload`） |
| `KEY_PASSWORD` | 密钥密码 |
| `STORE_PASSWORD` | 密钥库密码 |

> **提示**：若未配置签名密钥，CI 工作流仍会正常产出可供测试安装的 Debug APK，构建过程不会中断。

---

## 🤝 参与贡献

欢迎任何形式的贡献！如果您有好的想法或发现了 Bug：
1. **Fork** 本仓库
2. 创建您的特性分支 (`git checkout -b feat/AmazingFeature`)
3. 提交您的修改 (`git commit -m 'feat: 添加了某项新功能'`)
4. 推送到远端分支 (`git push origin feat/AmazingFeature`)
5. 提交一个 **Pull Request**

---

## 📄 开源协议

本项目采用 [Apache License 2.0](LICENSE) 协议开源。
