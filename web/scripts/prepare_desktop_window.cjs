/**
 * ============================================================================
 * SnippetStudio 桌面视窗预处理与最大化拦截脚本 (prepare_desktop_window.cjs)
 * 核心目标：
 * 1. 物理级清除 Chromium (Edge) .desktop_profile 中的 "maximized": true 锁定
 * 2. 预设 2560*1440 黄金初始分辨率，杜绝启动时擅自全屏最大化
 * 3. 毫秒级执行 (20ms)，随启动器静默无感调起
 * ============================================================================
 */

const fs = require('fs');
const path = require('path');

const profileDir = path.resolve(__dirname, '../.desktop_profile');
const defaultDir = path.join(profileDir, 'Default');
const prefPath = path.join(defaultDir, 'Preferences');

/**
 * 递归修正所有窗口记录中的 maximized 状态与目标尺寸
 */
function sanitizeWindowPlacement(obj) {
  if (!obj || typeof obj !== 'object') return false;
  let modified = false;

  for (const key of Object.keys(obj)) {
    const val = obj[key];
    if (val && typeof val === 'object') {
      if ('maximized' in val) {
        val.maximized = false;
        val.top = 200;
        val.left = 420;
        val.right = 2140;
        val.bottom = 1180;
        modified = true;
      }
      if (sanitizeWindowPlacement(val)) {
        modified = true;
      }
    }
  }
  return modified;
}

try {
  if (!fs.existsSync(profileDir)) {
    fs.mkdirSync(profileDir, { recursive: true });
  }
  if (!fs.existsSync(defaultDir)) {
    fs.mkdirSync(defaultDir, { recursive: true });
  }

  let prefData = {};
  if (fs.existsSync(prefPath)) {
    try {
      prefData = JSON.parse(fs.readFileSync(prefPath, 'utf8'));
    } catch {
      prefData = {};
    }
  }

  if (!prefData.browser) prefData.browser = {};

  // 递归清理所有 app_window_placement
  const modified = sanitizeWindowPlacement(prefData.browser.app_window_placement);

  // 如果尚未初始化过视窗记录，注入初始的等效物理 2K 浮动视窗 (1720*980 居中)
  if (!prefData.browser.app_window_placement || !modified) {
    if (!prefData.browser.app_window_placement) {
      prefData.browser.app_window_placement = {};
    }
    // 写入通用的缺省视窗尺寸
    prefData.browser.window_placement = {
      bottom: 1180,
      left: 420,
      maximized: false,
      right: 2140,
      top: 200
    };
  }

  fs.writeFileSync(prefPath, JSON.stringify(prefData, null, 2), 'utf8');
} catch {
  // 静默容错，不阻断主启动流程
}
