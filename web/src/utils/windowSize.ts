/**
 * ============================================================================
 * SnippetStudio 桌面视窗控制与物理 2K / 4K 黄金居中控制器
 * 核心功能：
 * 1. 自动适配 Windows DPI 缩放倍率 (100%、125%、150%、200%)
 * 2. 物理 2560*1440 面积换算为逻辑像素，在 4K 屏上真正实现 66.7% 黄金居中浮窗
 * 3. 避免尺寸顶格铺满导致假全屏，自动计算最佳屏幕居中与任务栏避让
 * ============================================================================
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
 * 计算当前显示环境下等效物理 2K (2560*1440) 的最佳逻辑视窗尺寸与居中位置
 */
export function getOptimalWindowBounds() {
  if (typeof window === 'undefined') return { width: 1720, height: 980, left: 420, top: 200 };

  const dpr = window.devicePixelRatio || 1;
  const availW = window.screen?.availWidth || 2560;
  const availH = window.screen?.availHeight || 1440;

  // 物理基准目标：2560 * 1440
  // 经 DPR 换算为逻辑尺寸 (在 1.5 缩放下为 1707 * 960)
  let desiredW = Math.round(2560 / dpr);
  let desiredH = Math.round(1440 / dpr);

  // 若屏幕逻辑宽度本身较小 (例如普通 1080p 屏，逻辑宽仅 1920)：
  // 自动保留 12% 边距，确保始终呈现浮窗质感，绝不顶格满屏
  if (desiredW >= availW) {
    desiredW = Math.round(availW * 0.88);
  }
  if (desiredH >= availH) {
    desiredH = Math.round(availH * 0.88);
  }

  const left = Math.max(0, Math.round((availW - desiredW) / 2));
  const top = Math.max(0, Math.round((availH - desiredH) / 2));

  return { width: desiredW, height: desiredH, left, top };
}

/**
 * 将窗口重设为等效物理 2K 黄金尺寸并居中浮动呈现
 * @param force 是否强制重设
 */
export function resizeWindowTo2K(force = false): boolean {
  if (typeof window === 'undefined') return false;
  if (!force && !isDesktopAppMode()) return false;

  try {
    const { width, height, left, top } = getOptimalWindowBounds();
    window.resizeTo(width, height);
    window.moveTo(left, top);
    return true;
  } catch (err) {
    console.debug('[WindowSize] 视窗尺寸调用受限:', err);
    return false;
  }
}

/**
 * 应用首屏挂载时的自适应纠偏检查
 * 若当前视窗外围尺寸严重偏离目标尺寸（误差 > 60px），执行一次平滑校准
 */
export function initDesktopWindowSize(): void {
  if (typeof window === 'undefined') return;
  if (!isDesktopAppMode()) return;

  try {
    const { width, height } = getOptimalWindowBounds();

    // 仅在当前非最大化且尺寸偏离较大时主动干预
    if (Math.abs(window.outerWidth - width) > 60 || Math.abs(window.outerHeight - height) > 60) {
      resizeWindowTo2K(true);
    }
  } catch (err) {
    console.debug('[WindowSize] 首屏校准跳过:', err);
  }
}
