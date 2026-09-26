/**
 * ============================================================================
 * SnippetStudio 桌面视窗控制与 2560*1440 黄金尺寸控制器
 * 核心功能：
 * 1. 精准检测当前是否处于 Chromium --app 独立视窗或桌面原生模式
 * 2. 主动调用 window.resizeTo / moveTo 实现 2560*1440 黄金分辨率校准与屏幕居中
 * 3. 兼容双屏/多屏显示器工作区边界计算，防止底部任务栏溢出
 * ============================================================================
 */

/**
 * 判断当前是否处于独立桌面 App 运行模式
 */
export function isDesktopAppMode(): boolean {
  if (typeof window === 'undefined') return false;
  return (
    window.location.search.includes('desktop=true') ||
    window.matchMedia('(display-mode: standalone)').matches ||
    !window.menubar?.visible
  );
}

/**
 * 将窗口重设为 2560*1440 黄金尺寸并自适应居中呈现
 * @param force 是否强制重设（即使检测非 standalone）
 */
export function resizeWindowTo2K(force = false): boolean {
  if (typeof window === 'undefined') return false;
  if (!force && !isDesktopAppMode()) return false;

  try {
    const targetW = 2560;
    const targetH = 1440;

    // 优先采用 screen.availWidth/availHeight 排除任务栏高度
    const availW = window.screen?.availWidth || targetW;
    const availH = window.screen?.availHeight || targetH;

    const desiredW = Math.min(targetW, availW);
    const desiredH = Math.min(targetH, availH);

    const left = Math.max(0, Math.round((availW - desiredW) / 2));
    const top = Math.max(0, Math.round((availH - desiredH) / 2));

    window.resizeTo(desiredW, desiredH);
    window.moveTo(left, top);
    return true;
  } catch (err) {
    console.debug('[WindowSize] 视窗尺寸调用受限:', err);
    return false;
  }
}

/**
 * 应用首屏挂载时的自适应纠偏检查
 * 若当前视窗外围尺寸严重偏离目标尺寸（误差 > 40px），执行一次平滑校准
 */
export function initDesktopWindowSize(): void {
  if (typeof window === 'undefined') return;
  if (!isDesktopAppMode()) return;

  try {
    const targetW = 2560;
    const targetH = 1440;
    const availW = window.screen?.availWidth || targetW;
    const availH = window.screen?.availHeight || targetH;
    const desiredW = Math.min(targetW, availW);
    const desiredH = Math.min(targetH, availH);

    // 仅在当前非最大化且尺寸偏离较大时主动干预
    if (Math.abs(window.outerWidth - desiredW) > 40 || Math.abs(window.outerHeight - desiredH) > 40) {
      resizeWindowTo2K(true);
    }
  } catch (err) {
    console.debug('[WindowSize] 首屏校准跳过:', err);
  }
}
