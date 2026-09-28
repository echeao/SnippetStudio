# Snippet Studio 📱💻

<div align="center">

![Snippet Studio Banner](https://img.shields.io/badge/Snippet%20Studio-Multiplatform%20Code%20Ecosystem-blue?style=for-the-badge&logo=android&logoColor=white)

**专为开发者打造的现代化跨端代码片段资产管理生态**  
**Xiaomi 17 HyperOS 旗舰移动端 × React 19 + Monaco 极速桌面伴侣端**

<!-- 移动端矩阵 -->
[![Android](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Target SDK](https://img.shields.io/badge/Target%20SDK-36-success?style=flat-square)](https://developer.android.com/)
[![HyperOS 120Hz](https://img.shields.io/badge/HyperOS-120Hz%20LTPO-orange?style=flat-square)](.agents/rules/xiaomi17_hyperos_guidelines.md)

<!-- 桌面端矩阵 -->
[![React](https://img.shields.io/badge/React-19.2.8-61DAFB?style=flat-square&logo=react&logoColor=black)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-6.0.2-3178C6?style=flat-square&logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![Vite](https://img.shields.io/badge/Vite-8.3.0-646CFF?style=flat-square&logo=vite&logoColor=white)](https://vite.dev/)
[![Monaco Editor](https://img.shields.io/badge/Monaco%20Editor-0.47.0-007ACC?style=flat-square&logo=visualstudiocode&logoColor=white)](https://microsoft.github.io/monaco-editor/)
[![Architecture](https://img.shields.io/badge/Storage-IndexedDB%20Local--First-brightgreen?style=flat-square)](https://developer.mozilla.org/en-US/docs/Web/API/IndexedDB_API)

<!-- 生态通用矩阵 -->
[![Version](https://img.shields.io/badge/Version-1.0.0%20(Build%20542)-success?style=flat-square)](version.properties)
[![Build Status](https://img.shields.io/badge/CI%2FCD-GitHub%20Actions-2088FF?style=flat-square&logo=githubactions&logoColor=white)](.github/workflows/build-apk.yml)
[![License](https://img.shields.io/badge/License-Apache%202.0-orange?style=flat-square)](LICENSE)

[📖 项目简介](#-项目简介) • [🌐 跨端协同架构](#-跨端双子星协同体系) • [📱 移动端特性](#-移动端核心亮点-xiaomi-17-hyperos) • [💻 桌面伴侣端特性](#-桌面伴侣端核心亮点-web--desktop) • [🏗️ 技术架构一览](#-技术架构与项目目录) • [🚀 快速开始](#-快速开始双通道指引) • [📦 自动构建 CI/CD](#-自动构建与-cicd) • [🤝 参与贡献](#-参与贡献)

</div>

---

## 📖 项目简介

**Snippet Studio** 是一套专为极客开发者量身定制的现代化、跨平台代码片段与技术资产管理生态。项目由 **Android 原生移动端** 与 **Web & Desktop 桌面伴侣端** 组成跨端双子星矩阵：

- **📱 移动端（Pocket Hub）**：基于 **Jetpack Compose + Material 3** 构建，针对 **Xiaomi 17（高通骁龙旗舰芯片、小米澎湃 OS HyperOS、全等深 120Hz LTPO 屏幕、CyberEngine 线性马达）** 进行软硬件协同调优。随时随地极速捕捉代码灵感、查阅算法配置，并享受 AI Copilot 掌心伴写。
- **💻 桌面伴侣端（Powerhouse Desktop）**：基于 **React 19 + TypeScript + Vite 8 + Monaco Editor** 构建，深度贯彻 **Local-First（本地优先）** 架构。免去 Electron 庞大体积包袱，提供 0 黑框 Windows 原生独立浮窗，支持物理代码直通（Local Vault）与离线事务同步。
- **☁️ 零中转安全漫游**：双端均采用标准 **Git 远程仓库（GitHub / GitLab / Gitee 等）** 作为资产云桥，全程由用户自主掌管 Personal Access Token (PAT)，绝无任何第三方中转服务器，隐私资产绝对安全。

---

## 🌐 跨端双子星协同体系

Snippet Studio 双端围绕 Git 远程仓库与开放标准文件体系，实现了从“移动端灵感捕获”到“大屏桌面工程化落盘”的完整闭环：

### 1. 协同架构拓扑图

```mermaid
graph LR
    subgraph Mobile["📱 Android 移动端 (Xiaomi 17 HyperOS)"]
        M_UI["Compose 声明式 UI + Sora Editor"]
        M_DB[("Room 本地事务数据库\n(Snippet & Snapshot)")]
        M_AI["AI Copilot 智能伴写 (BYOK)"]
        M_Sync["GitSyncRepository (双向增量同步)"]
        M_UI --> M_DB
        M_DB <--> M_Sync
        M_UI -.-> M_AI
    end

    subgraph Cloud["☁️ Git 远程私有资产库 (GitHub / GitLab / Gitee)"]
        G_Repo[("snippets/ 纯文本与元数据\nsnippets_meta.json")]
    end

    subgraph Desktop["💻 Web & Desktop 伴侣端 (React 19 + Vite 8)"]
        D_Launcher["Windows 原生 0 黑框浮窗 (SnippetStudio.vbs)"]
        D_UI["HeroUI + Monaco Editor 工业级编辑器"]
        D_IDB[("IndexedDB Local-First 存储\n(事务型离线数据库)")]
        D_Queue["SyncQueueEngine (离线变更调度器)"]
        D_Vault["Local Vault (物理硬盘源码直通)"]
        D_Launcher --> D_UI
        D_UI <--> D_IDB
        D_IDB <--> D_Queue
        D_IDB <--> D_Vault
    end

    M_Sync <=== "REST API 增量拉取 / 可视化冲突裁决" ===> G_Repo
    D_Queue <=== "Octokit 增量推送 / 冲突分叉安全保护" ===> G_Repo
```

### 2. 双端全景能力矩阵

| 核心维度 | 📱 Android 移动端 | 💻 Web & Desktop 桌面伴侣端 |
| :--- | :--- | :--- |
| **首要定位** | 掌心便携查阅、会议灵感记录、移动代码审查 | 大屏高密度管理、批量整理、工程源码直连落盘 |
| **系统调优** | Xiaomi 17 HyperOS（120Hz LTPO、CyberEngine 触感） | Windows 原生 0 黑框浮窗（自适应物理 2K 居中、独立配置隔离） |
| **编辑核心** | **Sora Editor** + TextMate 移动语法定义 | **Monaco Editor**（VS Code 同款工业级引擎） |
| **存储体系** | **Room (SQLite)** 嵌入式数据库 + Flow 响应管道 | **IndexedDB** 事务存储（Local-First，突破 5MB 容量上限） |
| **Git 云端同步** | 标准 REST API 增量拉取/推送，支持可视化冲突裁决 | Octokit 驱动，内置 SyncQueueEngine 离线队列与冲突分叉保护 |
| **AI 智能伴写** | **AI Copilot**（DeepSeek/OpenAI/Kimi/通义千问，流式对话与 Diff） | 代码标签中心（TagPicker）、Prompt 一键复用与智能分类 |
| **本地源码直通** | 外部分享接收（`ShareIntentParser`） | **Local Vault**（W3C File System Access API 物理硬盘实时镜像） |
| **启动运行消耗** | 深度优化 GC 内存与帧率，支持 Android 7.0+ (Min SDK 24) | 无 Electron 庞大包袱，冷启动仅需 ~10MB 内存微核 |

---

## ✨ 移动端核心亮点 (Xiaomi 17 HyperOS)

### 🎨 1. HyperOS 沉浸式美学与流体触感
- **氛围流光主题**：内置 5 款精心调校的环境氛围主题——**晨曦薄暮**（紫粉晨光）、**赛博深潜**（极客科技蓝）、**纯粹极客**（100% OLED 像素关断省电）、**落日暖杏**（珊瑚金橙护眼）、**林泉碧翠**（清新薄荷舒缓）。
- **深浅双态适配**：原生支持沉浸式深色模式（OLED 纯黑贴合 `#000000` 关断像素）与浅色模式。
- **120Hz 流体交互**：位移动画强制采用 `Modifier.graphicsLayer` 合成层，`drawWithCache` 消灭每帧临时对象，充分释放 LTPO 1Hz 降频节能能力。
- **CyberEngine 触感原语**：统一封装语义化 `AppHapticFeedback`（`tick`、`confirm`、`quickRise`、`spin`、`subtle`、`heavy`），告别底层粗糙震动。

### 📝 2. 专业级代码编辑与 Markdown 渲染
- **Sora Editor 深度集成**：基于高性能 `sora-editor` 与 `TextMate` 语法定义引擎，带来流畅的代码高亮体验。
- **20+ 编程语言覆盖**：涵盖 Kotlin、Java、Python、JavaScript、TypeScript、C++、Rust、Go、HTML、CSS、SQL、JSON、Markdown 等。
- **全屏编辑与实时渲染**：`FullscreenCodeEditorDialog` 提供沉浸式专注模式；内置完整 Markdown 引擎，支持多级标题、代码块与任务清单（`- [ ]`）。

### 🤖 3. AI Copilot 智能伴写（BYOK 模式）
- **主流大模型接入**：支持 **DeepSeek**（深度求索）、**OpenAI**、**Kimi**（月之暗面）、**通义千问**（阿里云）及兼容端点。
- **流式对话与代码审查**：基于 SSE 实时流式逐字输出；内置 `AiDiffReviewDialog` 支持对代码变更进行逐行释义。
- **悬浮胶囊交互**：`AiCopilotMinimizedPill` 可在主界面随时收起或唤出 AI 面板。
- **本地沙盒安全**：所有 API Key 仅保存在移动设备本地私有沙盒中，杜绝凭据外泄。

### 🗂️ 4. Room 数据库与时光机快照
- **毫秒级持久化**：`SnippetEntity` 保证完全离线状态下的零延迟读写。
- **时光机快照回溯**：`SnapshotHistoryDialog` 完整保留历史编辑快照，支持版本对比与一键还原。
- **树形文件夹与外部分享**：支持多级嵌套树形目录；通过 `ShareIntentParser` 可无缝接收浏览器与第三方应用分享的代码内容。

---

## 💻 桌面伴侣端核心亮点 (Web & Desktop)

> 💡 伴侣端源码位于 [`web/`](web/) 目录。详细的技术架构、运行机制与快捷键速查请参阅：👉 [web/README.md](file:///d:/code/SnippetStudio/web/README.md)

### 🖥️ 1. Windows 原生 0 黑框桌面浮窗
- **无黑框秒开**：提供原生 `SnippetStudio.vbs` 脚本，彻底消除命令行黑框闪烁，双击即启动。
- **独立 Chromium `--app` 模式**：调用 Microsoft Edge 或 Google Chrome 核心，以无地址栏、无多余标签页的原生独立窗体呈现。
- **物理 2K 居中浮窗**：结合 4K 150% DPI 换算逻辑，自适应呈现 1720×980 黄金比例居中浮窗，支持最大化与全屏自由切换。
- **环境安全隔离**：独立沙盒数据目录（`.desktop_profile`），绝不污染用户主浏览器的历史与配置。

### ⚡ 2. IndexedDB Local-First 本地优先架构
- **彻底摆脱 5MB 瓶颈**：跨越传统 `localStorage` 容量上限与主线程阻塞，轻松承载数万条大型代码片段。
- **离线秒级响应**：所有操作优先落盘本地事务数据库，无论网络状况如何，交互始终丝滑流畅。

### 🔄 3. 离线变更队列与 GitHub 双向漫游
- **SyncQueueEngine 调度器**：网络断开时自动进入离线变更队列，网络恢复后平滑静默消费。
- **冲突分叉保护 (Fork on Conflict)**：遇到远端并发修改（Git 409）时，自动派生 `[本地冲突备份]` 安全副本，保障数据零丢失。
- **同步状态透明透出**：具备完整的未同步草稿标识、状态徽标与一键自愈同步功能。

### 📂 4. Local Vault 物理硬盘代码直通
- **W3C FileSystemAccess API**：授权挂载本地物理目录，代码片段变更自动实时镜像落盘为真实文件（`.kt`、`.ts`、`.py` 等），与 VS Code、JetBrains 等桌面 IDE 浑然一体。

### 💻 5. Monaco Editor 工业级编辑器与标签中心
- **VS Code 同款核心**：具备语法着色、智能缩进、代码折叠与快捷查找替换。
- **智能点选标签中心**：`TagPicker` 提供语义化标签管理，让技术资产检索井井有条。

---

## 🏗️ 技术架构与项目目录

本项目遵循现代软件工程分层架构与单一数据源规范，核心目录组织如下：

```
SnippetStudio/
├── app/                                 # 📱 Android 移动端源码 (Kotlin + Compose)
│   ├── src/main/java/com/example/
│   │   ├── data/                        # 数据层：Room 数据库、DAO、实体模型、Git 仓库通信
│   │   │   ├── local/                   # Room 数据库定义与 DAO
│   │   │   ├── model/                   # 核心领域模型（AiConfig、AtmosphereTheme、SnippetEntity 等）
│   │   │   └── repository/              # 单一数据源仓库 (GitSyncRepository 等)
│   │   ├── ui/                          # 表现层 (Jetpack Compose + Material 3)
│   │   │   ├── components/              # 30+ 细粒度可复用组件 (AI 面板、Diff 审查、树形目录等)
│   │   │   ├── screens/                 # 核心屏 (DashboardTab、FilesTab、GitSyncTab、SettingsTab)
│   │   │   ├── syntax/                  # Sora Editor 语法高亮扩展
│   │   │   ├── theme/                   # Material 3 主题、100% OLED 纯黑色彩与排版
│   │   │   └── util/                    # HapticFeedbackHelper (触感)、HyperOsTransitions (过渡动效)
│   │   └── MainActivity.kt              # 单 Activity 挂载入口
│   └── build.gradle.kts                 # 移动端构建配置
│
├── web/                                 # 💻 Web & Desktop 桌面伴侣端 (React 19 + TypeScript + Vite 8)
│   ├── src/                             # 前端核心源码 (components, hooks, services, types)
│   ├── SnippetStudio.vbs                # Windows 0 黑框独立桌面启动脚本
│   ├── run_desktop.bat                  # 桌面环境启动批处理
│   ├── prepare_desktop_window.cjs       # 2K 物理居中浮窗视窗校准预处理脚本
│   ├── package.json                     # 前端工程依赖与命令配置
│   └── README.md                        # 👉 桌面伴侣端专属架构文档 (详见 web/README.md)
│
├── docs/                                # 📦 APK 编译自动归档目录 (带精确时间戳，用于历史版本追溯)
├── .github/workflows/                   # ⚙️ CI/CD 自动化流水线
│   └── build-apk.yml                    # 自动化编译、测试、签名与 Release 归档
└── version.properties                   # 全局构建与版本配置
```

### 核心技术栈清单

#### 📱 Android 移动端技术栈
| 组件 / 依赖 | 版本 / 规范 | 职责说明 |
| :--- | :---: | :--- |
| **Kotlin** | 2.2.10 | 核心开发语言，现代协程与异步数据流 |
| **Jetpack Compose** | Material 3 | 声明式响应式 UI，无 XML 时代体验 |
| **AndroidX Room + KSP** | 最新稳定版 | 嵌入式 SQLite ORM 数据库，结合 Flow 实现毫秒级响应 |
| **Sora Editor** | — | 移动端专业代码高亮引擎，TextMate 语法着色 |
| **Coroutines & Flow** | — | 异步并发处理与响应式数据管道 |
| **Retrofit 2 & OkHttp 3** | — | RESTful 网络客户端，支持 SSE 流式 AI 对话与 Git 通信 |
| **Secrets Gradle Plugin** | — | 安全注入环境变量，防止 API 凭据泄露 |

#### 💻 Web & Desktop 伴侣端技术栈
| 组件 / 依赖 | 版本 / 规范 | 职责说明 |
| :--- | :---: | :--- |
| **React** | 19.2.8 | 现代组件化 UI 渲染框架 |
| **TypeScript** | 6.0.2 | 全链路端到端强类型约束 |
| **Vite** | 8.3.0 | 极速前端构建与开发服务器 |
| **Monaco Editor** | 0.47.0 | VS Code 同款工业级代码编辑核心 |
| **HeroUI & TailwindCSS** | HeroUI 3.2.6 / Tailwind v4 | 现代化极客设计系统与晶体质感组件库 |
| **IndexedDB (idb)** | 8.0.3 | 浏览器端高性能 Local-First 事务型数据库 |
| **Octokit REST** | 22.0.1 | 官方 GitHub REST API 客户端 |

---

## 🚀 快速开始双通道指引

根据您的使用场景，选择最适合的体验通道：

### 💻 通道一：Web & 桌面伴侣端（零门槛极速体验）

无需配置庞大的 Android SDK 或 Java 开发环境，仅需几秒即可体验！

#### 1. Windows 原生桌面独立客户端（推荐）
直接进入项目 `web/` 目录，双击执行：
```
web/SnippetStudio.vbs
```
- **特性**：无命令行黑框闪烁，自动呼出 1720×980 物理 2K 黄金比例居中浮窗，独立沙盒进程。

#### 2. 浏览器本地开发运行
确保您的设备已安装 [Node.js](https://nodejs.org/) (建议 Node 20+)：
```bash
# 1. 进入 Web 伴侣端目录
cd web

# 2. 安装依赖
npm install

# 3. 启动开发服务器
npm run dev
```
启动后在浏览器中访问控制台输出的地址（如 `http://localhost:5173/`）。

#### 3. 静态生产构建与部署
```bash
cd web
npm run build
```
打包输出目录为 `web/dist/`，可一键部署至 GitHub Pages、Vercel、Cloudflare Pages 或任意静态托管服务器。

---

### 📱 通道二：Android 移动端（编译与安装）

#### 1. 直接下载预编译安装包（最快）
- **本地归档库**：直接进入项目 [`docs/`](docs/) 目录，获取最新打包好的带时间戳 APK（如 `app-debug-20260921-210122.apk`）。
- **云端 Release**：访问 GitHub 仓库的 **Releases** 页面下载最新正式发布包。

#### 2. 本地源码编译与运行
- **环境要求**：
  - **JDK**：OpenJDK 17 或 Temurin 17
  - **Android Studio**：Ladybug (2024.2.1) 或更高版本
  - **Android SDK**：Compile SDK 36 (Android 15+), Min SDK 24 (Android 7.0+)
- **克隆并编译**：
  ```bash
  git clone https://github.com/your-username/SnippetStudio.git
  cd SnippetStudio

  # Linux / macOS 编译
  ./gradlew assembleDebug

  # Windows PowerShell 编译
  .\gradlew.bat assembleDebug
  ```
- **APK 产物与归档**：
  - 构建产物路径：`app/build/outputs/apk/debug/app-debug.apk`
  - 构建完成后，脚本会自动将其归档至 `docs/` 目录并追加精确时间戳，便于追溯。

---

## 📦 自动构建与 CI/CD

项目配备完整的 **GitHub Actions** 自动化流水线（[`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml)）：

1. **自动触发机制**：
   - 推送代码至 `main` 分支时触发全量编译与代码静态检查；
   - 提交 Pull Request 时自动执行自动化构建测试；
   - 打上语义化标签（如 `v1.0.0`）时，自动编译带正式签名的 Release APK 并发布 GitHub Release；
   - 支持在 Actions 页面手动触发（`workflow_dispatch`），可自由选择打包 `Debug` 或 `Release` 版本。
2. **下载构建产物 (Artifacts)**：
   - 进入 GitHub 仓库 **Actions** 标签页，点击最新成功构建的任务，在页面底部 **Artifacts** 区域即可一键下载构建包。
3. **配置 Release 自动签名（可选）**：
   - 在 GitHub 仓库 **Settings → Secrets and variables → Actions** 中配置 `SIGNING_KEY` (Base64)、`KEY_ALIAS`、`KEY_PASSWORD`、`STORE_PASSWORD` 即可激活正式包自动签名。

---

## 🤝 参与贡献

我们非常欢迎社区开发者的贡献！如果您有新的功能建议或发现任何 Bug：
1. **Fork** 本代码仓库
2. 创建您的独立特性分支 (`git checkout -b feat/AmazingFeature`)
3. 提交您的修改 (`git commit -m 'feat: 实现了某项令人赞叹的特性'`)
4. 推送至您的远端分支 (`git push origin feat/AmazingFeature`)
5. 发起一个 **Pull Request**

---

## 📄 开源协议

本项目采用 [Apache License 2.0](LICENSE) 开源协议，欢迎自由使用、学习与二次创作。
