/**
 * ========================================
 * 应用根组件
 * 启动时初始化状态并直接挂载主应用界面，支持纯本地离线使用与后续按需云端同步
 * ========================================
 */

import { useEffect } from 'react';
import { useAppStore } from '@/stores/appStore';
import { initDesktopWindowSize } from '@/utils/windowSize';
import AppLayout from '@/components/layout/AppLayout';

export default function App() {
  const initialize = useAppStore((s) => s.initialize);

  /** 应用启动时尝试恢复已保存的配置与本地代码片段，并校准桌面 2560*1440 黄金视窗 */
  useEffect(() => {
    initDesktopWindowSize();
    initialize();
  }, [initialize]);

  // 对标手机端：即使未配置 GitHub 令牌，也直接渲染主界面，允许本地离线使用，后续可在设置中自由配置
  return <AppLayout />;
}
