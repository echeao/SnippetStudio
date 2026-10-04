/**
 * ========================================
 * 深色/浅色模式切换组件
 * ========================================
 */

import { useEffect, useState } from 'react';
import { Button } from '@/components/ui';
import { Sun, Moon } from 'lucide-react';

/** 主题模式类型 */
type ThemeMode = 'light' | 'dark';

/**
 * 从 localStorage 或系统偏好获取初始主题
 */
function getInitialTheme(): ThemeMode {
  if (typeof window === 'undefined') return 'dark';
  const saved = localStorage.getItem('snippet-studio-theme') as ThemeMode;
  if (saved) return saved;
  return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
}

export default function ThemeToggle() {
  const [theme, setTheme] = useState<ThemeMode>(getInitialTheme);

  /** 应用主题到 DOM 并联动窗口系统标题栏 theme-color */
  useEffect(() => {
    const root = document.documentElement;
    const isDark = theme === 'dark';
    if (isDark) {
      root.classList.add('dark');
      root.classList.remove('light');
    } else {
      root.classList.add('light');
      root.classList.remove('dark');
    }
    localStorage.setItem('snippet-studio-theme', theme);

    // 联动更新 meta theme-color，驱动 Chromium App 窗口标题栏与 PWA 边框即时同步变色
    try {
      const themeColor = isDark ? '#0d1117' : '#ffffff';
      const meta = document.getElementById('app-theme-color') || document.querySelector('meta[name="theme-color"]');
      if (meta) {
        meta.setAttribute('content', themeColor);
      }
    } catch {
      // 容错处理
    }
  }, [theme]);

  const toggle = () => setTheme((t) => (t === 'dark' ? 'light' : 'dark'));

  return (
    <Button
      isIconOnly
      variant="light"
      size="sm"
      onPress={toggle}
      aria-label={theme === 'dark' ? '切换到浅色模式' : '切换到深色模式'}
    >
      {theme === 'dark' ? (
        <Sun className="h-4 w-4 text-warning" />
      ) : (
        <Moon className="h-4 w-4 text-primary" />
      )}
    </Button>
  );
}
