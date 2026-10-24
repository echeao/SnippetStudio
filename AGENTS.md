# SnippetStudio 工程与设计规范入口

本项目是一套专为开发者打造的跨端代码资产管理生态，包含 **Android 移动端（Xiaomi 17 HyperOS 旗舰调校）** 与 **Web 端（React 19 + Monaco 极速工作台）** 两大核心形态。

各端详细的架构指南、设计规范与底层调优铁律请参阅：
- 📱 **移动端（Android & HyperOS）**：👉 [.agents/rules/xiaomi17_hyperos_guidelines.md](file:///.agents/rules/xiaomi17_hyperos_guidelines.md)
- 💻 **Web 端**：👉 [.agents/rules/web_desktop_guidelines.md](file:///.agents/rules/web_desktop_guidelines.md)

---

## 核心原则速查

### 📱 Android 移动端核心原则 (Xiaomi 17)
1. **屏幕与高刷**：严禁无节制常驻无限动画阻碍 LTPO 1Hz 降频；位移强制走 `Modifier.graphicsLayer`。
2. **色彩与暗黑**：暗夜背景强制贴合 `PureOledBlack` (`#000000`) 关断像素；高动态色彩优先采用 DCI-P3 广色域色调。
3. **触感原语**：严禁底层粗糙震动，统一使用 `AppHapticFeedback` 语义化原语（`tick`, `confirm`, `quickRise`, `spin`, `subtle`, `heavy`）。
4. **零 GC 垃圾**：严禁在每帧重绘循环与 DrawScope 中高频分配 `Brush` 与临时对象。
5. **宽高比与防误触**：基准 360~392dp 紧凑单手宽，左右边距强制保持 16~18dp 防窄边框误触；严禁写死文本高度。
6. **APK 归档规范**：移动端代码修改并构筑完毕后，生成的 APK 必须自动拷贝归档至 `docs/` 文件夹下并附加精确时间戳（如 `app-debug-YYYYMMDD-HHmmss.apk`）。

### 💻 Web 端核心原则 (React 19 & Monaco)
1. **Local-First 离线优先**：所有增删改查必须优先落盘 IndexedDB 事务库，通过离线变更队列（`SyncQueueEngine`）解耦网络。
2. **Monaco 专业交互**：核心代码编辑区统一集成 Monaco Editor，保障千万级代码平滑滚动，并支持 GFM Markdown 与 HTML 双模态沙箱实时渲染。
3. **现代设计系统**：基于 React 19 + TailwindCSS v4 + HeroUI 构建三态视图（网格/密集列表/三栏分屏），保持暗色沉浸主题质感。
4. **纯浏览器运行，不造桌面壳**：唯一入口是 `cd web && npm run dev`（端口 9527）。禁止新增 VBS/BAT 启动器、常驻微核、窗口预处理、`.desktop_profile` 之类的独立浏览器沙盒，也不要生成桌面/任务栏快捷方式；需要独立窗口一律用浏览器 PWA 安装。
5. **凭证沙盒与冲突防御**：严禁在代码中硬编码任何 GitHub PAT 或私钥；云端发生并发冲突（409）时强制执行 `Fork on Conflict` 分叉保护。
6. **构建与质检基线**：前端修改后必须执行 `npm run lint` (Oxlint) 与 `npm run build`，生产构建产物归档于 `web/dist/`。

### 🌐 跨端数据协同底线
1. **Git 远程资产契约**：双端在 GitHub/GitLab 远端仓库中的代码存储规范（`snippets/` 物理源码目录与 `snippets_meta.json` 索引文件）必须保持严格 schema 兼容。
2. **多端双向互通**：新增或修改字段时必须考虑双端兼容性，确保 Android 端 Room 数据库与 Web 端 IndexedDB 之间实现无损漫游。

