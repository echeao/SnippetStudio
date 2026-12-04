# SnippetStudio 工程与设计规范入口

本项目是一套专为开发者打造的跨端代码资产管理生态。当前仓库以 **Android 移动端（Xiaomi 17 HyperOS 旗舰调校）** 为唯一活跃端；原 Web 端已由独立的 **SnippetStudio-WinUI** 桌面项目取代并整体废弃，不再做任何更新与改修。

各端详细的架构指南、设计规范与底层调优铁律请参阅：
- 📱 **移动端（Android & HyperOS）**：👉 [.agents/rules/xiaomi17_hyperos_guidelines.md](file:///.agents/rules/xiaomi17_hyperos_guidelines.md)
- 💻 **原 Web 端（已废弃归档）**：👉 [.agents/rules/web_desktop_guidelines.md](file:///.agents/rules/web_desktop_guidelines.md)

---

## 核心原则速查

### 📱 Android 移动端核心原则 (Xiaomi 17)
1. **屏幕与高刷**：严禁无节制常驻无限动画阻碍 LTPO 1Hz 降频；位移强制走 `Modifier.graphicsLayer`。
2. **色彩与暗黑**：暗夜背景强制贴合 `PureOledBlack` (`#000000`) 关断像素；高动态色彩优先采用 DCI-P3 广色域色调。
3. **触感原语**：严禁底层粗糙震动，统一使用 `AppHapticFeedback` 语义化原语（`tick`, `confirm`, `quickRise`, `spin`, `subtle`, `heavy`）。
4. **零 GC 垃圾**：严禁在每帧重绘循环与 DrawScope 中高频分配 `Brush` 与临时对象。
5. **宽高比与防误触**：基准 360~392dp 紧凑单手宽，左右边距强制保持 16~18dp 防窄边框误触；严禁写死文本高度。
6. **APK 归档与云盘同步规范**：移动端代码修改并构筑完毕后，Gradle 会通过 `archiveAndSync<Variant>Apk` 任务自动将生成的 APK 附加精确时间戳（如 `app-debug-YYYYMMDD-HHmmss.apk`）双轨归档至本地 `docs/` 目录与云盘 `J:\我的云端硬盘\shareCode\SnippetStudio\apks` 目录（云盘未挂载或 CI 环境下自动跳过）。

### 🚫 废弃目录红线（Web 端冻结）
1. **`web/` 目录整体废弃**：Web 端已被独立项目 `SnippetStudio-WinUI` 取代，后续不再做任何功能迭代、Bug 修复或联动适配。
2. **默认排除检索与修改**：日常代码搜索、影响面排查、功能评估与构建验证均默认排除 `web/` 目录（已写入根目录 `.ignore`），严禁无故修改 `web/` 下文件。

### 🌐 跨端数据协同底线
1. **Git 远程资产契约**：Android 端与 `SnippetStudio-WinUI` 桌面端在 GitHub/GitLab 远端仓库中的代码存储规范（`snippets/` 物理源码目录与 `snippets_meta.json` 索引文件）必须保持严格 schema 兼容。
2. **多端双向互通**：新增或修改同步元数据字段时必须考虑双端兼容性，确保 Android 端 Room 数据库与 `SnippetStudio-WinUI` 之间实现无损漫游。

