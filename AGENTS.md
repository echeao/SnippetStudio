# SnippetStudio 工程与设计规范入口

本项目针对 **Xiaomi 17**（高通骁龙旗舰芯片、小米澎湃OS HyperOS、全等深 120Hz LTPO 超级原色屏、CyberEngine X 轴线性马达）进行了全链路软硬件协同与性能调校。

详细的 UI 设计规范、120Hz 渲染铁律与触感原语请参阅：
👉 [.agents/rules/xiaomi17_hyperos_guidelines.md](file:///.agents/rules/xiaomi17_hyperos_guidelines.md)

---

## 核心原则速查
1. **屏幕与高刷**：严禁无节制常驻无限动画阻碍 LTPO 1Hz 降频；位移强制走 `Modifier.graphicsLayer`。
2. **色彩与暗黑**：暗夜背景强制贴合 `PureOledBlack` (`#000000`) 关断像素；高动态色彩优先采用 DCI-P3 广色域色调。
3. **触感原语**：严禁底层粗糙震动，统一使用 `AppHapticFeedback` 语义化原语（`tick`, `confirm`, `quickRise`, `spin`, `subtle`, `heavy`）。
4. **零 GC 垃圾**：严禁在每帧重绘循环中高频分配 `Brush` 与临时对象。
5. **宽高比与防误触**：基准 360~392dp 紧凑单手宽，组件宽度自适应弹性计算；左右边距强制保持 16~18dp 防窄边框误触；严禁写死文本固定高度防止大字号裁切。
6. **APK 归档规范**：每次代码修改并构筑完毕后，生成的 APK 文件必须自动拷贝归档至 `docs/` 文件夹下，且文件名必须附加精确时间戳（如 `app-debug-YYYYMMDD-HHmmss.apk`）以便于版本追溯与区分。
