/**
 * ========================================
 * 应用入口文件
 * 挂载 React 根组件
 * ========================================
 */

import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { useAppStore } from './stores/appStore';
import App from './App';
import './index.css';

// 开发环境下便于全局调试与自动化巡检
if (import.meta.env.DEV) {
  (window as unknown as { __store: typeof useAppStore }).__store = useAppStore;
}

// 注册 PWA 离线 Service Worker 守护
if (typeof window !== 'undefined' && 'serviceWorker' in navigator) {
  window.addEventListener('load', () => {
    navigator.serviceWorker.register('/sw.js').catch((err) => {
      console.warn('[PWA] Service Worker 注册失败:', err);
    });
  });
}

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
