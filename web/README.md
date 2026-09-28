# Snippet Studio Web & Desktop 伴侣端 💻

<div align="center">

![Snippet Studio Banner](https://img.shields.io/badge/Snippet%20Studio-Web%20%26%20Desktop%20Companion-6366f1?style=for-the-badge&logo=react&logoColor=white)

**基于 React 19 + TypeScript + Vite 8 构建的现代化代码片段资产管理工作台**  
**Local-First 毫秒级离线写入 • GitHub 云端双向漫游 • 0黑框原生桌面 App • Local Vault 本地文件直通**

[![React](https://img.shields.io/badge/React-19.2.8-61DAFB?style=flat-square&logo=react&logoColor=black)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-6.0.2-3178C6?style=flat-square&logo=typescript&logoColor=white)](https://www.typescriptlang.org/)
[![Vite](https://img.shields.io/badge/Vite-8.3.0-646CFF?style=flat-square&logo=vite&logoColor=white)](https://vite.dev/)
[![HeroUI](https://img.shields.io/badge/HeroUI-3.2.6-000000?style=flat-square&logo=nextui&logoColor=white)](https://heroui.com/)
[![TailwindCSS](https://img.shields.io/badge/TailwindCSS-v4.3.3-38B2AC?style=flat-square&logo=tailwindcss&logoColor=white)](https://tailwindcss.com/)
[![Monaco Editor](https://img.shields.io/badge/Monaco%20Editor-0.47.0-007ACC?style=flat-square&logo=visualstudiocode&logoColor=white)](https://microsoft.github.io/monaco-editor/)
[![Architecture](https://img.shields.io/badge/Storage-IndexedDB%20Local--First-brightgreen?style=flat-square)](https://developer.mozilla.org/en-US/docs/Web/API/IndexedDB_API)
[![License](https://img.shields.io/badge/License-Apache%202.0-orange?style=flat-square)](../LICENSE)

[📖 项目简介](#-项目简介) • [✨ 核心功能亮点](#-核心功能亮点) • [🏗️ 技术架构与底层原理](#-技术架构与底层原理) • [🚀 快速开始与使用指引](#-快速开始与使用指引) • [⌨️ 效率快捷键速查](#️-效率快捷键速查) • [🌐 静态构建与多平台部署](#-静态构建与多平台部署) • [🤝 参与贡献与开发规范](#-参与贡献与开发规范)

</div>

---

## 📖 项目简介

**Snippet Studio Web** 是 Snippet Studio 资产管理生态中的核心桌面与网页伴侣端。与 Android 移动端（针对 Xiaomi 17 HyperOS 全链路调优）形成完美的多端协同矩阵，它为开发者在大屏桌面环境下提供极速、专注、无缝的代码片段收集、编辑、检索与组织能力。

### 🌟 核心设计理念
1. **Local-First（本地优先）**：免登录即开即用！代码片段直接持久化于浏览器 IndexedDB 高性能事务型存储中，彻底终结传统 Web 应用因网络断连导致的不可用，提供毫秒级冷启动与零延迟保存。
2. **轻量无黑框桌面原生化**：内置基于 Windows Script Host + Chromium `--app` 模式的独立客户端启动器，无需依赖庞大笨重的 Electron 运行时（0 额外内存包袱，启动仅需 10MB 内存微核），随时双击秒开。
3. **零中转安全漫游**：无需任何第三方中间件服务器。通过 GitHub 官方 REST API (Octokit) 直接实现 Web 端与移动端的代码片段双向增量同步，API Token 仅保存在本地沙盒，隐私绝对安全。
4. **双向文件镜像（Local Vault）**：基于现代浏览器 File System Access API，可直接挂载本地物理代码目录，片段变动实时镜像落盘，无缝契合 VS Code、JetBrains 等主流 IDE 本地开发工作流。

---

## ✨ 核心功能亮点

### 🖥️ 1. Windows 原生桌面极速体验
- **0 黑框静默调起**：提供原生 `SnippetStudio.vbs` 启动脚本，完全隐藏任何命令行黑框闪烁，双击即启动。
- **独立 Chromium `--app` 模式**：自动识别系统中安装的 Microsoft Edge 或 Google Chrome，以无地址栏、无多余标签页的原生沉浸窗口形态呈现。
- **黄金比例 2K 浮窗**：内置 `prepare_desktop_window.cjs` 视窗预处理，自适应定位 1720×980 物理 2K 黄金比例居中浮窗，支持最大化与全屏自由切换。
- **独立配置隔离**：自动挂载独立沙盒数据目录（`.desktop_profile`），绝不干扰或污染用户的日常浏览器浏览进程与历史记录。

### ⚡ 2. IndexedDB 驱动的 Local-First 架构
- **跨越 5MB 枷锁**：彻底摆脱传统 `localStorage` 的 5MB 容量上限与主线程同步序列化卡顿，支持存储数万条复杂代码片段。
- **离线秒级读写**：所有增删改查优先落盘本地 IndexedDB 事务数据库，界面响应完全解耦网络状态。
- **极速冷启动**：应用启动时直接从本地库并行拉取元数据索引，瞬时呈现场景化视图。

### 🔄 3. 离线变更队列与 GitHub 双向云端漫游
- **SyncQueueEngine 事务调度器**：内置离线变更任务队列（`Mutation Queue`）。断网或弱网环境下，代码修改、删除、创建操作自动在本地安全排队；网络恢复时自动触发静默增量消费。
- **冲突分叉防御机制（Fork on Conflict）**：遭遇远端并发冲突（Git 409 状态）时，绝不暴力覆写或丢失代码，自动派生 `[本地冲突备份] 标题` 安全副本，确保多端协作资产零风险。
- **SHA 版本完整性校验**：通过 `snippets_meta.json` 索引文件精确记录每个片段的 Git Blob SHA，实现按需增量拉取与推送。

### 📂 4. Local Vault 本地文件保险箱直通
- **文件系统直连**：调用标准 W3C `FileSystemAccess API`，经用户一次授权即可直接挂载本地硬盘任意文件夹。
- **物理源码实时镜像**：支持自动将云端和数据库中的代码片段导出为真实的本地代码文件（如 `.kt`、`.ts`、`.py`、`.md` 等），方便与本地 Git 仓库或文本工具交互。

### 💻 5. Monaco Editor 专业级代码编辑核心
- **VS Code 同款内核**：集成 `@monaco-editor/react`，具备工业级语法着色、智能缩进、代码折叠、括号匹配与快捷查找替换体验。
- **全语言矩阵**：内置支持 TypeScript、JavaScript、Python、Java、Kotlin、Rust、Go、C++、HTML、CSS、SQL、JSON、Markdown 等数十种开发语言。
- **实时双模态渲染**：
  - **GFM Markdown 引擎**：基于 `marked` 解析 GitHub 规范 Markdown，支持任务待办清单（`- [x]`）、表格与高亮代码块。
  - **HTML 沙箱实时预览**：内置 `HtmlPreview` 组件，支持前端页面片段的即时沙箱渲染。
- **`Alt + N` 极速草稿**：免前置起名即刻打开编辑器，支持基于内容前几行启发式推断代码语言，最大化保留瞬间灵感。

### 🗂️ 6. 三态自由布局与结构化资产管理
- **三重视图随心切换**：
  - **网格模式（Grid View）**：卡片式流式排版，直观预览代码片段缩略内容与状态徽章。
  - **列表模式（Dense List）**：紧凑高密度表格，适合大批量代码片段的极速检索与巡检。
  - **三栏分屏模式（Split View）**：专业 IDE 级三栏同屏（目录树 + 片段列表 + Monaco 详情编辑），大屏视野尽收眼底。
- **多级树形目录（FileTreeView）**：支持无限层级目录折叠、创建、重命名与拖拽式迁移分类（`MoveToFolderModal`）。
- **智能标签检索体系（TagPicker）**：支持为片段标记多维度彩色标签，支持全文多字段模糊搜索与快速语言筛选。

---

## 🏗️ 技术架构与底层原理

### 系统整体分层架构

```mermaid
flowchart TB
    subgraph UI_Layer["表现层 (Presentation Layer)"]
        AppLayout["AppLayout 核心骨架"]
        SplitLayout["三栏分屏 / 列表 / 网格视图"]
        MonacoCore["Monaco Editor 代码编辑器"]
        FileTree["FileTreeView 目录树"]
        SettingsModal["SettingsSyncModal 设置与同步"]
    end

    subgraph State_Layer["状态与领域层 (Domain & State)"]
        ZustandStore["Zustand appStore (全局单例状态机)"]
        SyncQueueEngine["SyncQueueEngine (离线变更调度引擎)"]
    end

    subgraph Storage_Layer["本地存储层 (Local-First Storage)"]
        IndexedDB[("IndexedDB (snippets_db / 离线队列 / 元数据)")]
        LocalVault["Local Vault (File System Access API 本地保险箱)"]
    end

    subgraph Remote_Layer["云端协同层 (Remote Layer)"]
        OctokitClient["Octokit / GitHub REST API"]
        GitRepo[("GitHub 远端仓库 (snippets/ + snippets_meta.json)")]
    end

    UI_Layer --> ZustandStore
    ZustandStore --> SyncQueueEngine
    ZustandStore --> IndexedDB
    ZustandStore --> LocalVault
    SyncQueueEngine --> IndexedDB
    SyncQueueEngine --> OctokitClient
    OctokitClient <--> GitRepo
```

### 离线变更与后台静默同步时序

```mermaid
sequenceDiagram
    autonumber
    actor Dev as 开发者
    participant UI as Monaco 编辑器 / UI
    participant Store as Zustand appStore
    participant IDB as 本地 IndexedDB
    participant Queue as SyncQueueEngine
    participant GitHub as GitHub 远端仓库

    Dev->>UI: 编辑代码并按下 Ctrl+S (或自动保存)
    UI->>Store: saveCurrentSnippet()
    Store->>IDB: putSnippetToDB() 毫秒级写入本地
    Store-->>UI: 立即更新界面状态 (Local-First)
    
    Store->>Queue: pushTask(mutation) 压入离线变更队列
    Queue->>IDB: putMutationToDB() 队列持久化
    
    alt 网络正常 (Online)
        Queue->>Queue: 防抖延迟触发 processQueue()
        Queue->>GitHub: PUT /repos/{owner}/{repo}/contents/{path} (携带最新 SHA)
        alt 提交成功
            GitHub-->>Queue: 200 OK (返回新 Commit SHA)
            Queue->>IDB: deleteMutationFromDB() 移除队列任务
            Queue->>IDB: 更新本地 Git SHA 映射
        else 遇到 409 冲突 (Conflict)
            GitHub-->>Queue: 409 Conflict
            Queue->>Store: 触发 Fork on Conflict 保护
            Store->>IDB: 生成 "[本地冲突备份] 标题" 独立落盘
            Store-->>UI: 弹出冲突提醒通知并高亮备份
        end
    else 离线或弱网 (Offline)
        Queue-->>Queue: 挂起队列，监听 window.online 事件
        Note over Queue,IDB: 等待网络恢复后自动唤醒重放
    end
```

### 工程目录组织结构

```
web/
├── .desktop_profile/        # 桌面独立应用 Chromium 用户隔离配置目录
├── dist/                    # 生产构建静态输出目录
├── public/                  # 静态公共资源与 WebManifest
├── scripts/                 # 桌面化微核服务与窗口预处理脚本
│   ├── desktop_server.cjs   # 纯原生 Node.js 极速静态微核托管服务 (端口 9527)
│   ├── prepare_desktop_window.cjs # 视窗重置与 2K 分辨率自适应配置
│   ├── generate_ico.cjs     # 桌面应用图标生成器
│   └── generate_pwa_icons.cjs # PWA 图标生成脚本
├── src/
│   ├── api/                 # 外部网络接口通信
│   │   └── github.ts        # GitHub REST API 封装 (Octokit、SHA计算、并发校验)
│   ├── components/          # 视图组件库
│   │   ├── common/          # 通用卡片、骨架屏、状态反馈
│   │   ├── layout/          # 主体三栏框架 (AppLayout) 与目录树 (FileTreeView)
│   │   ├── settings/        # 设置面板与云端同步配置 (SettingsSyncModal)
│   │   ├── snippet/         # Monaco编辑器、Markdown渲染、HTML沙箱、标签选择器
│   │   └── ui/              # HeroUI 定制组件封装
│   ├── stores/              # 状态管理
│   │   └── appStore.ts      # 核心状态机 (IndexedDB、草稿流、同步入口)
│   ├── types/               # TypeScript 类型定义
│   │   └── snippet.ts       # Snippet、RepoConfig、MetaIndex 接口定义
│   ├── utils/               # 工具函数库
│   │   ├── idb.ts           # IndexedDB 底层封装 (原子事务、降级迁移)
│   │   ├── syncQueue.ts     # 离线变更队列调度器与冲突防护状态机
│   │   ├── localVault.ts    # File System Access API 本地物理文件夹直通
│   │   ├── language.ts      # 编程语言判定与后缀名映射
│   │   └── windowSize.ts    # 桌面独立窗口尺寸与屏幕适配
│   ├── App.tsx              # 应用顶层根组件
│   ├── main.tsx             # React 渲染入口
│   └── index.css            # TailwindCSS v4 与 HeroUI 基础样式体系
├── SnippetStudio.vbs        # Windows 0 黑框独立桌面原生一键启动器
├── index.html               # SPA 入口 HTML 模板
├── package.json             # 依赖声明与运行脚本定义
├── tsconfig.json            # TypeScript 编译器配置
└── vite.config.ts           # Vite 8 配置文件 (Tailwind v4 插件与别名解析)
```

### 核心技术栈清单

| 技术 / 库 | 版本 | 用途与定位 |
| :--- | :---: | :--- |
| **React** | 19.2.8 | 核心前端框架，享受现代 React 19 渲染与并发特性 |
| **TypeScript** | 6.0.2 | 端到端全类型静态检查与类型安全保障 |
| **Vite** | 8.3.0 | 下一代前端构建与开发工具，极速 HMR 热更新 |
| **HeroUI** | 3.2.6 | 现代化精致 UI 组件体系（深浅双态、微光材质、无缝流体动画） |
| **TailwindCSS** | 4.3.3 | 现代原子化 CSS 引擎，轻量优雅的样式编排 |
| **Monaco Editor** | 0.47.0 | VS Code 核心代码编辑器，提供专业级语法着色与快捷键 |
| **Zustand** | 5.0.15 | 极轻量高性能状态管理，零心智负担的状态流转 |
| **IndexedDB** | W3C 原生 | 本地优先数据持久化核心，消除体积上限与阻塞 |
| **File System Access**| W3C 原生 | 本地保险箱（Local Vault）物理文件目录直读直写 |
| **Marked** | 18.0.14 | 高性能 GitHub Flavored Markdown 实时解析与渲染引擎 |
| **Octokit** | 5.0.5 | 官方 GitHub REST API 客户端，处理云端双向同步 |
| **Oxlint** | 1.81.0 | 基于 Rust 的超高速代码规范静态检查器 |

---

## 🚀 快速开始与使用指引

### 1. 环境准备
确保本机已安装以下基础环境：
- **Node.js**：`v18.0.0` 或更高版本（推荐使用 LTS 版本）
- **包管理工具**：`npm`（随 Node.js 内置）或 `pnpm`
- **浏览器**：Microsoft Edge、Google Chrome 或其他支持现代 Web 标准的 Chromium 内核浏览器

### 2. 安装依赖
进入 `web` 项目根目录并执行：
```bash
cd web
npm install
```

### 3. 开发模式启动
启动本地 Vite 开发服务器（固定端口为 `9527`）：
```bash
npm run dev
```
启动成功后，浏览器访问：[http://localhost:9527](http://localhost:9527)

---

### 🖥️ 4. Windows 桌面客户端运行方式

Snippet Studio 提供了专为 Windows 开发者打造的原生极速桌面体验：

#### 方式 A：双击桌面启动脚本（推荐，免命令行）
1. 在项目目录中执行一次项目构建：
   ```bash
   npm run build
   ```
2. 直接**双击**运行项目根目录下的 [`SnippetStudio.vbs`](file:///d:/code/SnippetStudio/web/SnippetStudio.vbs)。
3. **效果**：系统将静默在后台启动 `desktop_server.cjs` 轻量微核，并直接调起 1720×980 居中的无边框独立桌面视窗，**全程 0 黑框闪烁，无地址栏干扰**！

#### 方式 B：通过 npm 命令启动
```bash
npm run desktop
```

> **提示**：若想在电脑桌面拥有独立快捷方式，可右键 `SnippetStudio.vbs` → 发送到桌面快捷方式，并为其更换一个精致的应用图标（可用 `scripts/generate_ico.cjs` 生成的 `.ico` 图标）。

---

### 🔄 5. 配置 GitHub 云端双向漫游同步

Snippet Studio Web 端与 Android 手机端完全共享相同的数据格式与目录规范：

#### 第一步：申请 GitHub Personal Access Token (PAT)
1. 登录 GitHub，访问：[GitHub Personal Access Tokens 设置](https://github.com/settings/tokens)。
2. 点击 **Generate new token (classic)**。
3. 勾选权限范围：
   - 必选 **`repo`** 完整权限（用于读写私有/公开代码仓库并提交变更）。
4. 生成并复制以 `ghp_` 开头的 Token 字符串。

#### 第二步：在 Web 端设置中绑定
1. 点击 Web 界面左下角或右上角的 **⚙️ 设置与同步** 按钮。
2. 切换到 **“云端同步”** 选项卡。
3. 填入配置信息：
   - **GitHub Personal Access Token**：粘贴刚才申请的 Token。
   - **目标仓库（Repository）**：填写格式如 `your-username/my-snippets`。
   - **同步分支（Branch）**：默认为 `main`。
4. 点击 **“验证连接并测试”**，系统将调用 Octokit 校验仓库连通性。
5. 验证成功后点击 **“保存并立即拉取”**，系统将自动将云端片段无损拉取至本地 IndexedDB。

> **云端目录规范说明**：
> - 所有代码片段均存放于仓库的 `snippets/` 路径下，保持分类子文件夹层级。
> - 根目录下自动维护 `snippets_meta.json` 索引清单，记录标签、描述、时间戳及 Git Blob SHA，保证移动端与桌面端双向一致。

---

### 📂 6. 配置 Local Vault 本地文件保险箱

想要在本地代码编辑器（如 VS Code）中也能直接查看和修改这些片段？
1. 在 Web 端点击 **“设置 → 本地保险箱 (Local Vault)”**。
2. 点击 **“选择本地文件夹”**，选择您电脑硬盘中的任意代码目录（例如 `D:\MySnippetsVault`）。
3. 浏览器将弹出目录访问安全授权提示，点击 **“允许查看和保存更改”**。
4. 开启 **“自动落盘镜像”** 开关。
5. 今后无论是云端拉取还是界面新建的代码片段，都将自动在您的本地磁盘以对应的文件格式（`.md`、`.js`、`.py` 等）真实保存。

---

## ⌨️ 效率快捷键速查

为了极致的极客输入效率，Web 端支持丰富的全局与编辑器级快捷键：

| 快捷键 | 作用范围 | 功能说明 |
| :--- | :---: | :--- |
| **`Alt + N`** | 全局 | **极速草稿**：免前置起名直接开启 Monaco 编辑器，随想随写 |
| **`Ctrl + S` / `Cmd + S`** | 编辑器 | **保存片段**：立即落盘至 IndexedDB 并触发离线变更入队 |
| **`Ctrl + Shift + S`** | 全局 | **即刻同步**：立即唤醒 SyncQueueEngine 强制执行一次云端排队同步 |
| **`Ctrl + F` / `Cmd + F`** | 编辑器 | 在当前代码片段内激活 Monaco 高级查找与替换 |
| **`Esc`** | 全局 / 弹窗 | 退出全屏、关闭设置面板或取消当前编辑对话框 |
| **`Tab` / `Shift + Tab`** | 编辑器 | 增加 / 减少代码缩进（支持软制表符 2 空格/4 空格） |

---

## 🌐 静态构建与多平台部署

由于本项目采用了纯客户端 Local-First 架构，构建产物均为纯静态网页文件，可以轻松部署在任何静态托管服务或自建 Web 服务器上。

### 1. 本地生产打包
```bash
npm run build
```
打包输出目录为 `dist/`，包含压缩混淆后的 JS、CSS 与 HTML 静态资源。

### 2. 预览生产构建
```bash
npm run preview
```

### 3. 部署到 Vercel / Netlify
由于是单页应用（SPA），需要配置重写规则以支持子路由刷新：
- **Vercel (`vercel.json`)**：
  ```json
  {
    "rewrites": [{ "source": "/(.*)", "destination": "/index.html" }]
  }
  ```
- **Netlify (`public/_redirects`)**：
  ```text
  /*    /index.html   200
  ```

### 4. 部署到 Nginx 服务器
在 Nginx 配置文件中添加如下 `location` 块，确保客户端路由正常回退至 `index.html`：
```nginx
server {
    listen 80;
    server_name snippet.yourdomain.com;
    root /var/www/snippet-studio-web/dist;
    index index.html;

    # 启用 gzip 静态压缩提升加载性能
    gzip on;
    gzip_types text/plain text/css application/javascript application/json image/svg+xml;

    location / {
        try_files $uri $uri/ /index.html;
    }

    # 静态资源长期缓存
    location ~* \.(js|css|png|jpg|jpeg|gif|ico|svg|woff2)$ {
        expires 1y;
        add_header Cache-Control "public, no-transform";
    }
}
```

---

## 🤝 参与贡献与开发规范

欢迎任何技术同行参与 Snippet Studio Web 端的共建！

### 1. 代码风格与质量自检
本项目采用 [Oxlint](https://oxc.rs/) 作为极速代码规范检查器。在提交代码前，请务必执行：
```bash
npm run lint
```
确保无任何 TypeScript 类型断言错误或 React Hooks 使用违规。

### 2. 安全开发红线 🚨
- **严禁硬编码敏感凭据**：任何 API Key、Token、私钥等严禁以常量或默认值形式写在代码或提交历史中。
- **本地凭证沙盒化**：所有用户 Token 均只保存在用户本地浏览器安全存储区，严禁以任何形式上传至第三方服务器。

### 3. 提交规范
Git Commit Message 必须采用标准的前缀命名规范：
- `feat:` 引入新功能特性
- `fix:` 修复 Bug 缺陷
- `refactor:` 代码重构（不改变功能逻辑的结构改进）
- `style:` 格式与美化微调
- `perf:` 性能与加载速度调优
- `docs:` 文档增删与调整

---

## 📄 开源协议

本项目遵循 [Apache License 2.0](../LICENSE) 开放源代码协议。
