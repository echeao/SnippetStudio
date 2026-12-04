# SnippetStudio 云盘共享副本与智能体交接说明

> **给新对话 / 外部智能体的第一条提示**：  
> 你当前看到的如果是 Google Drive 中的 `SnippetStudio` 目录，它是一份**Android 端干净源码镜像副本**，专门用于跨工具、跨会话阅读、分析与协作编辑。它**不是**可直接在云盘内运行 Gradle 构建或 Git 操作的完整工程环境。

---

## 1. 新会话 / 智能体交接阅读顺序

为避免遗漏项目红线或重复踩坑，请严格按以下顺序阅读：

1. **[`AGENTS.md`](AGENTS.md)**：项目最高优先级工程与设计规范入口（明确 `web/` 废弃冻结红线、Xiaomi 17 HyperOS 调校铁律与 `SnippetStudio-WinUI` 跨端数据契约）。
2. **[`.agents/rules/xiaomi17_hyperos_guidelines.md`](.agents/rules/xiaomi17_hyperos_guidelines.md)**：Android 移动端（Xiaomi 17 HyperOS）详细视觉、动效、LTPO 120Hz 与零 GC 调校指南。
3. **本文件（`CLOUD-SYNC-HANDOVER.md`）**：了解云盘副本边界与协作回传规范。
4. **根目录 `.sync-meta.json`**（仅存在于云盘副本根目录）：查看本副本的同步时间、对应的本地 Git 分支与 Commit 哈希，确认上下文是否最新。
5. **[`README.md`](README.md)**：了解整体架构、核心功能模块与构建方式（注意其中旧 Web 端描述已被独立桌面项目 `SnippetStudio-WinUI` 取代）。

---

## 2. 本副本的目录边界（刻意排除的内容）

为避免上百 MB 的 Gradle 构建缓存、已废弃的旧 Web 端依赖与 APK 二进制污染云盘、损坏 Git 索引或泄露本地密钥，以下目录/文件**故意未同步**到云盘副本中：

| 被排除项 | 说明 |
| :--- | :--- |
| `.git\` | 防止 Google Drive 文件级异步同步破坏 Git 索引；版本控制仅在本地主仓库进行。 |
| `web\`、`node_modules\` | 旧 Web 端已由独立的 `SnippetStudio-WinUI` 桌面项目取代并整体冻结，不再维护。 |
| `docs\`、`apks\`、`release\`、`realease\`、`*.apk`、`*.aab` | 本地归档 APK（单个 ~29 MB）、云盘 `apks\` 手机安装同步专用目录与设计演示稿目录（`apks\` 由源码镜像同步刻意排除，避免 `Push /MIR` 清空手机安装包）。 |
| `build\`、`app\build\`、`.gradle\`、`.kotlin\`、`.cxx\` | Android / Gradle 构建产物与中间缓存，体积大且可在本地随时重建。 |
| `local.properties`、`debug.keystore`、`*.keystore`、`*.jks`、`*.key`、`.env*` | 本地签名密钥与本机 SDK/环境配置（`.env.example`、`metadata.json`、`version.properties` 已保留）。 |
| `*.sqlite`、`*.bin`、`dump_*.py`、`preload.js` | 本地调试转储数据与临时脚本。 |
| `.idea\`、`.vscode\`、`.tmp.driveupload\`、`.tmp.drivedownload\`、`__pycache__\` | IDE 私有缓存与 Google Drive 临时传输目录。 |

---

## 3. 外部智能体协作编辑规范

如果你需要在云盘副本中直接修改代码或文档，请严格遵守以下约定：

1. **可直接编辑**：`app/src/` 下的 Kotlin 源码与资源文件、`baselineprofile/`、`scripts/` 工具脚本、`AGENTS.md` 与 `CLOUD-SYNC-HANDOVER.md` 等文档。
2. **严禁触碰的项目红线（摘自 `AGENTS.md`）**：
   - **唯一活跃端原则**：仅围绕 Android 移动端开发，严禁新建或恢复 `web/` 目录。
   - **Xiaomi 17 HyperOS 调校底线**：严禁常驻无限动画阻碍 LTPO 1Hz 降频；位移动画强制走 `Modifier.graphicsLayer`；暗黑背景贴合 `PureOledBlack` (`#000000`)；触感统一使用 `AppHapticFeedback` 语义化原语；严禁在每帧重绘循环 / `DrawScope` 中高频分配临时对象。
   - **跨端数据契约**：Android 端与 `SnippetStudio-WinUI` 桌面端共用 Git 远端仓库存储契约（`snippets/` 与 `snippets_meta.json`），修改同步 Schema 必须保证双端向后兼容。
   - **安全红线**：严禁创建/编辑 `local.properties`，严禁在代码中硬编码任何 API Key、PAT Token 或密钥。
3. **严禁在云盘内执行的操作**：
   - 不要运行 `git init` 或手动创建 `.git\` 目录。
   - 不要在云盘目录内运行 `gradle` / `.\gradlew` 构建任务，以免把上百 MB 构建产物写入云盘。
   - 不要覆盖或伪造 `.sync-meta.json`。
4. **交接输出模板**：每次在云盘编辑完成后，请在回复末尾给出：
   - **修改文件清单**（相对路径 + 改动摘要）
   - **跨端契约影响说明**（若涉及同步字段/数据结构变更，说明与 `SnippetStudio-WinUI` 的兼容性）
   - **建议本地执行的验证命令**（如 `.\gradlew :app:testDebugUnitTest` 或 `.\gradlew :app:assembleDebug` 并归档 APK 至 `docs/`）

---

## 4. 本地主仓库同步命令速查

所有同步操作均在本地主仓库 `d:\code\SnippetStudio` 通过 [`scripts/sync-drive.ps1`](scripts/sync-drive.ps1) 执行，默认云盘目标路径为 `J:\我的云端硬盘\shareCode\SnippetStudio`。

```powershell
# 1. 预览将要推送到云盘的文件（不改动磁盘）
powershell -NoProfile -File scripts/sync-drive.ps1 -Mode Push -DryRun

# 2. 本地 -> 云盘：刷新干净源码镜像（同时更新云盘 .sync-meta.json）
powershell -NoProfile -File scripts/sync-drive.ps1 -Mode Push

# 3. 只读查看本地与云盘之间的双向差异
powershell -NoProfile -File scripts/sync-drive.ps1 -Mode Status

# 4. 云盘 -> 本地：拉回其他智能体的修改（默认不删除本地文件，且会检测本地未提交改动）
powershell -NoProfile -File scripts/sync-drive.ps1 -Mode Pull -DryRun
powershell -NoProfile -File scripts/sync-drive.ps1 -Mode Pull
```

### 推荐协作闭环

1. 本地发给智能体前：运行 `scripts/sync-drive.ps1 -Mode Push`。
2. 外部智能体在云盘阅读 / 编辑并给出改动清单。
3. 本地接收修改：运行 `scripts/sync-drive.ps1 -Mode Pull`（若本地已有未提交改动，先提交/暂存或确认后加 `-Force`）。
4. 本地审查与验证：`git diff` 核对每一处修改 → 本地运行 `.\gradlew :app:testDebugUnitTest` / `.\gradlew :app:assembleDebug` 验证 → 确认无误后按需提交。
