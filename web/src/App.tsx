/**
 * ========================================
 * 应用根组件
 * 根据认证状态切换 Token 配置向导 / 主应用界面
 * ========================================
 */

import { useEffect } from 'react';
import { useAppStore } from '@/stores/appStore';
import TokenSetup from '@/components/setup/TokenSetup';
import AppLayout from '@/components/layout/AppLayout';

export default function App() {
  const isAuthenticated = useAppStore((s) => s.isAuthenticated);
  const initialize = useAppStore((s) => s.initialize);

  /** 应用启动时尝试从 localStorage 恢复已保存的认证状态 */
  useEffect(() => {
    initialize();
  }, [initialize]);

  // 未登录时显示 Token 配置向导
  if (!isAuthenticated) {
    return <TokenSetup />;
  }

  // 已登录时显示主应用界面
  return <AppLayout />;
}
