# Xiaomi 17 & HyperOS 专属 UI 设计与硬件性能优化规范

本项目（SnippetStudio）深度针对 Xiaomi 17 旗舰平台（高通骁龙旗舰芯片、小米澎湃OS HyperOS、全等深 120Hz LTPO 超级原色屏、CyberEngine X 轴线性马达）进行了软硬件协同调校。后续所有 UI 编写、动效开发与重构必须严格遵守以下规范。

---

## 1. 屏幕显示与 LTPO 变频铁律 (Display & Refresh Rate)
- **禁止无节制的常驻无限动画**：
  严禁在主界面或常驻组件中滥用无条件的 `rememberInfiniteTransition(infiniteRepeatable)`（如无休止呼吸光环），避免阻碍小米 LTPO 屏幕降频至 1Hz~10Hz 节能。动态光效必须具备空闲静止或受控机制。
- **广色域 (DCI-P3) 色彩规范**：
  高动态强调色与氛围光晕必须优先使用已定义的 P3 色彩常量（如 `P3NeonCyan`、`P3ElectricBlue`），禁止直接硬编码普通低动态色彩。
- **全景微孔屏穿透**：
  任何全屏、弹窗或自由小窗必须保持 WindowInsets 全通透（配合 `LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS`），禁止出现非预期的系统黑边或状态栏截断。

---

## 2. 120Hz 满帧渲染与 GPU 图层隔离 (Compose Performance)
- **位移动画强制走 `graphicsLayer`**：
  对所有 Tab 游标、卡片位移、弹窗滑动等位置变化，必须使用 `Modifier.graphicsLayer { translationX = ... }`，严禁使用会触发 Compose Measure/Layout 重布局阶段的 `Modifier.offset`。
- **Draw 阶段零内存分配 (GC Zero Allocation)**：
  严禁在动画每一帧、重组循环或 `Canvas/DrawScope` 内部高频创建 `Brush`、`Paint`、`Color` 等对象，画刷必须通过 `remember` 缓存或通过 `graphicsLayer` 控制透明度与形变。
- **列表滚动优化**：
  `LazyColumn` / `LazyRow` 项必须显式指定唯一的 `key` 与 `contentType`，并确保数据类（Data Class）保持稳定性（Stable）。

---

## 3. 仿生触觉系统规范 (CyberEngine Haptics)
- **严禁直接调用低级粗糙震动**：
  禁止使用传统的长延时粗糙振动。所有交互触感必须通过 `rememberAppHaptics()` 或 `Modifier.bouncyClickable(hapticStyle = ...)` 调用。
- **语义化物理原语对照表**：
  - `tick()`：轻度微刻度步进（导航 Dock 切换、标签切换、滑动卡扣）
  - `confirm()`：清晰机械卡扣（点亮收藏、开关切换、点击代码卡片）
  - `subtle()`：超轻触微震（光标在代码行间移动、划过更多操作）
  - `quickRise()`：上升段落阻尼（新建 FAB 面板升起、底部弹窗拉出、全屏沉浸展开）
  - `spin()`：机械滚轮连续微感（轮播吸附、模板切换）
  - `heavy()` / `error()`：重度冲击/告警（删除代码、格式校验失败）

---

## 4. OLED 纯黑与对比度规范 (True Black & Aesthetics)
- **纯黑关断节能准则**：
  暗夜模式的全局背景与底部 Scrim 遮罩基色必须与 `PureOledBlack` (`#000000`) 或深邃黑阶 (`#060910`) 保持浑然一体，确保 OLED 像素完全关断节电。
- **空气感边缘羽化**：
  长列表滚动时顶部与底部必须配合垂直梯度羽化渐变，杜绝内容穿透系统状态栏图标或与悬浮 Dock 发生视觉叠印。

---

## 5. 澎湃OS多任务与窗口自适应 (HyperOS Multitasking)
- **自由小窗与折叠自适应**：
  界面布局必须具备良好的弹性尺寸适配能力，在从小屏、悬浮小窗突变至全屏时，不丢失编辑器光标与滚动位置，Dock 栏保持自适应折叠。

---

## 6. 屏幕几何、宽高比与响应式布局规范 (Screen Geometry & Layout)
- **紧凑单手宽度与 5 槽位弹性计算**：
  基准视口宽度按 360dp ~ 392dp 紧凑型设计。底部 Dock、工具栏等多元素排布必须通过动态分配（如 `maxWidth / N`）自适应，严禁写死元素绝对宽度导致在窄屏或大字号下溢出截断。
- **超窄边框防误触安全余量 (Edge Margin)**：
  Xiaomi 17 具备极窄等边工业设计（边框 1.18~1.38mm），全屏列表与可交互卡片的左右外边距强制保持在 `16dp ~ 18dp` 以上，禁止将可点击热区紧贴物理屏幕最外侧边缘。
- **物理大 R 角 (Corner Radius) 与 40dp 禁布区法则**：
  Xiaomi 17 四角物理 R 角半径达 `36dp ~ 42dp`（物理像素 100~130px）。屏幕左右下角属于强裁切危险区。严禁使用直角贴底且按钮横向拉伸至死角的传统抽屉（Attached Sheet）。
- **弹窗与归档卡片强制采用「悬浮微晶浮岛 (Floating Detached Island)」**：
  所有底部快捷弹窗（如 `QuickCreateSheet`）、操作面板必须采用四周完全闭合的高阶连续圆角（`RoundedCornerShape(28.dp ~ 32.dp)`），左右外边距保持 `16dp`，底部悬浮于手势横条上方 `12dp ~ 16dp`，360° 微晶高光切边闭合。从几何源头上 100% 杜绝角落裁切与手势条叠印。
- **自由小窗弹性约束与容器最大宽度**：
  浮动组件与卡片（如 `FloatingDockBar`、弹窗）必须采用 `Modifier.widthIn(max = 420.dp).fillMaxWidth()`，确保从小屏自由浮窗（260dp~320dp）到平板展开全屏均能平滑居中展示，杜绝布局截断。
- **大字号与动态文本安全 (Font Scale Resilience)**：
  严禁给包含可变文本的按钮或卡片写死不可扩展的固定高度（如 `height(40.dp)`），统一采用 `heightIn(min = ...)` 或自动内边距，保障在 1.5K/2K 高 PPI 屏及系统文字放大下不发生文字垂直裁剪。

---

## 7. APK 构建与版本归档规范 (Build & Artifacts Archiving)
- **自动归档至 docs 目录**：
  每次代码修改并触发 APK 构建完毕后，生成的产物必须放置于 `docs/` 文件夹下。
- **强制带精确时间戳命名**：
  文件命名格式必须为 `app-debug-YYYYMMDD-HHmmss.apk`（例如 `app-debug-20260904-114820.apk`），以便用户清晰辨析每次修改的版本演进并方便按需取用或回退。

