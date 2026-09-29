# Snippet Studio Web & Desktop 伴侣端设计与工程规范

本项目 Web & Desktop 伴侣端基于 **React 19 + TypeScript + Vite 8 + HeroUI + TailwindCSS v4 + Monaco Editor** 构建，深度贯彻 **Local-First（本地优先）** 架构，并配套基于 Windows Script Host 与 Chromium `--app` 模式的 **0 黑框原生桌面运行时**。后续所有前端组件开发、状态管理与桌面端重构必须严格遵守以下规范。

---

## 1. Local-First 离线优先与数据持久化规范 (Storage & Offline)
- **IndexedDB 事务铁律**：
  所有代码片段、分类标签、版本元数据的 CRUD 操作必须优先落盘至本地 IndexedDB 事务数据库（参见 [idb.ts](file:///web/src/utils/idb.ts)），严禁绕过 IndexedDB 直接依赖内存或单纯依赖网络响应。
- **离线变更队列机制 (SyncQueueEngine)**：
  对片段的新增、更新、删除操作必须原子化写入变更队列表（`syncQueue`，参见 [syncQueue.ts](file:///web/src/utils/syncQueue.ts)）。网络恢复时由调度器静默消费推送，UI 渲染层必须与网络连接状态完全解耦，确保断网下 100% 可用。
- **并发冲突派生安全防线 (Fork on Conflict)**：
  在与 Git 远端仓库发生并发更新冲突（如 HTTP 409 或 SHA 不匹配）时，严禁暴力覆写丢失用户本地编辑，必须自动派生带有 `[本地冲突备份]` 标记的副本记录，保障资产绝对零丢失。

---

## 2. Monaco Editor 工业级编辑体验与渲染 (Editor & Preview)
- **Monaco 核心交互体验**：
  核心代码编辑区统一集成 `@monaco-editor/react`。必须保持 VS Code 同款快捷键与缩进习惯（如 `Tab` 软缩进、`Ctrl+F` 查找替换、`Ctrl+S` 即刻保存）。
- **双模态实时预览**：
  - **GFM Markdown**：基于 `marked` 引擎渲染，必须支持任务复选框（`- [x]`）原地点击即时反写源文档（参见 [markdownTaskHelper.ts](file:///web/src/utils/markdownTaskHelper.ts)）。
  - **HTML 沙箱安全预览**：HTML 片段预览组件必须置于受控沙箱内，防范 XSS 脚本跨域攻击与主线程阻塞。
- **语言智能推断**：
  极速草稿（`Alt + N`）模式下，必须配合语言启发式推断器（参见 [detectLanguage.ts](file:///web/src/utils/detectLanguage.ts)），根据前三行语法特征智能匹配高亮着色，免除用户前置选择负担。

---

## 3. HeroUI 与 TailwindCSS v4 视觉与布局规范 (Design System & Layout)
- **三态视图自由流转**：
  必须保障 **网格模式（Grid View）**、**密集列表（Dense List）** 与 **三栏分屏（Split View）** 之间的平滑切换，窗口尺寸自适应必须通过 [windowSize.ts](file:///web/src/utils/windowSize.ts) 智能计算。
- **暗黑沉浸质感与主题规范**：
  界面默认采用科技感深邃暗色体系，与 Android 端 `PureOledBlack` 调性相呼应；统一使用 TailwindCSS v4 与 HeroUI 组件库提供的语义化 tokens（如 `bg-content1`, `border-divider`, `text-default-500`），禁止硬编码孤立的 RGB 色值。
- **目录树与结构化资产**：
  多层级分类树（`FileTreeView`）与拖拽迁移操作必须保持轻量高效，在节点展开/折叠时禁止引起全局无意义重渲染。

---

## 4. Windows 原生桌面极速体验规范 (Desktop & Sandbox)
- **0 黑框静默拉起铁律**：
  桌面启动器必须基于 `SnippetStudio.vbs` 隐式启动，严格通过 WScript 对象隐藏所有命令行窗口闪烁（参见 [SnippetStudio.vbs](file:///web/SnippetStudio.vbs)）。
- **独立沙盒数据隔离 (`.desktop_profile`)**：
  调用 Chromium `--app` 模式时，必须强制指定独立沙盒用户目录 `--user-data-dir=.desktop_profile`，杜绝与宿主系统中日常使用的 Edge/Chrome 浏览器发生会话污染、插件干扰或进程抢占。
- **2K 黄金比例视窗居中**：
  启动视窗必须经过视窗预处理，保证首次开启即处于屏幕居中的 1720×980 黄金比例（宽屏分栏最佳视野），并支持一键最大化。

---

## 5. 本地文件系统直通规范 (Local Vault)
- **W3C File System Access API 规范**：
  本地物理目录挂载与文件镜像逻辑统一收敛于 [localVault.ts](file:///web/src/utils/localVault.ts)。
- **物理源码实时无损落盘**：
  当用户启用 Local Vault 时，代码片段的新增或修改应同步落盘为规范的物理源文件（根据语言自动派生 `.ts`, `.kt`, `.py`, `.md` 等标准扩展名），且目录名与文件名必须严格清洗非法字符。

---

## 6. 质量基线与安全开发红线 (Quality & Security)
- **敏感安全红线**：
  严禁在代码、注释、提交历史或默认配置中硬编码任何 GitHub Personal Access Token (PAT) 或 API 密钥。所有凭证仅允许保存在本地浏览器受保护的存储中。
- **Oxlint 快速静态检查**：
  提交或重构前端代码前，必须执行：
  ```bash
  cd web && npm run lint
  ```
  确保零 TypeScript 类型断言错误与零 React Hooks 依赖告警。
- **生产构建稳定性预检**：
  代码修改完成后，必须确保：
  ```bash
  cd web && npm run build
  ```
  能够平稳编译并输出静态文件至 `web/dist/` 目录。
