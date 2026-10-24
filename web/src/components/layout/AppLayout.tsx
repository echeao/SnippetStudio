/**
 * ========================================
 * 主应用布局 (AppLayout)
 * 侧边栏 + 内容区结构
 * 完整支持：黄金网格、超紧凑单行、三栏分屏即时工作台与 4K 高分屏流体缩放
 * ========================================
 */

import { useMemo, useState, useEffect, useRef, useCallback } from 'react';
import {
  Button, Input, Chip, Avatar, Tooltip,
  Dropdown, DropdownTrigger, DropdownMenu, DropdownItem,
} from '@/components/ui';
import {
  Plus, Search, Star, LayoutGrid, RefreshCw,
  LogOut, Settings, Code2, Columns2, Terminal, Cloud,
  Zap, AlertTriangle, CloudOff, Monitor, ChevronDown,
  GitBranch,
} from 'lucide-react';
import { isRealGitSha } from '@/api/github';
import { useAppStore } from '@/stores/appStore';
import { getLanguageColor } from '@/utils/language';
import ThemeToggle from '@/components/common/ThemeToggle';
import SnippetList from '@/components/snippet/SnippetList';
import SnippetEditor from '@/components/snippet/SnippetEditor';
import SettingsSyncModal from '@/components/settings/SettingsSyncModal';
import MoveToFolderModal from '@/components/snippet/MoveToFolderModal';
import SourceControlDrawer from '@/components/sourcecontrol/SourceControlDrawer';
import SnippetDiffModal from '@/components/sourcecontrol/SnippetDiffModal';
import { resizeWindowTo2K } from '@/utils/windowSize';
import FileTreeView from './FileTreeView';
import DeprecationBanner from './DeprecationBanner';

export default function AppLayout() {
  const isAuthenticated = useAppStore((s) => s.isAuthenticated);
  const isEditorOpen = useAppStore((s) => s.isEditorOpen);
  const selectedSnippet = useAppStore((s) => s.selectedSnippet);
  const isCreating = useAppStore((s) => s.isCreating);
  const snippets = useAppStore((s) => s.snippets);
  const isLoading = useAppStore((s) => s.isLoading);
  const filterSyncStatus = useAppStore((s) => s.filterSyncStatus);
  const setFilterSyncStatus = useAppStore((s) => s.setFilterSyncStatus);
  const username = useAppStore((s) => s.username);
  const avatarUrl = useAppStore((s) => s.avatarUrl);
  const repoConfig = useAppStore((s) => s.repoConfig);
  const searchQuery = useAppStore((s) => s.searchQuery);
  const selectedLanguage = useAppStore((s) => s.selectedLanguage);
  const selectedFolder = useAppStore((s) => s.selectedFolder);
  const showStarredOnly = useAppStore((s) => s.showStarredOnly);
  const viewMode = useAppStore((s) => s.viewMode);
  const error = useAppStore((s) => s.error);

  const syncStatus = useAppStore((s) => s.syncStatus);
  const pendingMutationCount = useAppStore((s) => s.pendingMutationCount);
  const activeConflict = useAppStore((s) => s.activeConflict);
  const dismissConflict = useAppStore((s) => s.dismissConflict);
  const triggerManualSync = useAppStore((s) => s.triggerManualSync);
  const createDraftSnippet = useAppStore((s) => s.createDraftSnippet);

  const setSearchQuery = useAppStore((s) => s.setSearchQuery);
  const setSelectedLanguage = useAppStore((s) => s.setSelectedLanguage);
  const setSelectedFolder = useAppStore((s) => s.setSelectedFolder);
  const toggleStarredOnly = useAppStore((s) => s.toggleStarredOnly);
  const setViewMode = useAppStore((s) => s.setViewMode);
  const startCreating = useAppStore((s) => s.startCreating);
  const logout = useAppStore((s) => s.logout);
  const clearError = useAppStore((s) => s.clearError);
  const openSettingsModal = useAppStore((s) => s.openSettingsModal);
  const localVaultFolderName = useAppStore((s) => s.localVaultFolderName);
  const changes = useAppStore((s) => s.changes);
  const openSourceControl = useAppStore((s) => s.openSourceControl);
  const hasRemoteUpdate = useAppStore((s) => s.hasRemoteUpdate);

  // 统计当前未同步上远端的本地草稿数量
  const unsyncedCount = useMemo(() => {
    return snippets.filter((s) => !isRealGitSha(s.sha)).length;
  }, [snippets]);

  // ── 界面缩放与 4K 高分屏偏好管理 ──
  const [uiScale, setUiScale] = useState<string>(() => {
    try {
      return localStorage.getItem('snippet-studio-ui-scale') || 'auto';
    } catch {
      return 'auto';
    }
  });

  const handleScaleChange = (scale: string) => {
    setUiScale(scale);
    try {
      localStorage.setItem('snippet-studio-ui-scale', scale);
    } catch { /* 忽略 */ }
    if (scale === 'auto') {
      delete document.documentElement.dataset.uiScale;
    } else {
      document.documentElement.dataset.uiScale = scale;
    }
  };

  useEffect(() => {
    if (uiScale && uiScale !== 'auto') {
      document.documentElement.dataset.uiScale = uiScale;
    } else {
      delete document.documentElement.dataset.uiScale;
    }
  }, [uiScale]);

  // ── 全局快捷键监听：Alt + N 唤起草稿 / Ctrl + K 聚焦搜索 / Ctrl + Shift + G 唤起源码管理 ──
  useEffect(() => {
    const handleGlobalKeyDown = (e: KeyboardEvent) => {
      // 唤起极速草稿 (Alt + N 或 Ctrl + Shift + N)
      if ((e.altKey && (e.key === 'n' || e.key === 'N')) ||
          ((e.ctrlKey || e.metaKey) && e.shiftKey && (e.key === 'n' || e.key === 'N'))) {
        e.preventDefault();
        createDraftSnippet();
        return;
      }

      // 聚焦全局搜索框 (Ctrl + K / Cmd + K)
      if ((e.ctrlKey || e.metaKey) && (e.key === 'k' || e.key === 'K')) {
        e.preventDefault();
        const searchInput = document.getElementById('search-input') as HTMLInputElement | null;
        if (searchInput) {
          searchInput.focus();
          searchInput.select();
        }
        return;
      }

      // 唤起 VSCode 风格源码管理面板 (Ctrl + Shift + G / Cmd + Shift + G)
      if ((e.ctrlKey || e.metaKey) && e.shiftKey && (e.key === 'g' || e.key === 'G')) {
        e.preventDefault();
        openSourceControl();
        return;
      }
    };
    window.addEventListener('keydown', handleGlobalKeyDown);
    return () => window.removeEventListener('keydown', handleGlobalKeyDown);
  }, [createDraftSnippet, openSourceControl]);

  // ── 左侧边栏宽度与跨界平滑拖拽管理 ──
  /** 针对 2560*1440 核心优化视口与 4K 高分屏自适应推断黄金边栏宽度 */
  const getDefaultSidebarWidth = useCallback(() => {
    if (typeof window !== 'undefined') {
      if (window.innerWidth >= 3840) return 300;
      if (window.innerWidth >= 2560) return 280;
    }
    return 256;
  }, []);

  const MIN_SIDEBAR_WIDTH = 180; // 最小宽度 180px，防止导航与操作严重拥挤
  const MAX_SIDEBAR_WIDTH = 560; // 最大宽度上限 560px

  const [sidebarWidth, setSidebarWidth] = useState<number>(() => {
    try {
      const saved = localStorage.getItem('snippet-studio-sidebar-width');
      if (saved) {
        const num = Number(saved);
        if (!isNaN(num) && num >= MIN_SIDEBAR_WIDTH && num <= MAX_SIDEBAR_WIDTH) {
          return num;
        }
      }
    } catch { /* 忽略本地存储访问异常 */ }
    return getDefaultSidebarWidth();
  });

  const [isDraggingSidebar, setIsDraggingSidebar] = useState(false);
  const isDraggingSidebarRef = useRef(false);
  const currentSidebarWidthRef = useRef(sidebarWidth);
  useEffect(() => {
    currentSidebarWidthRef.current = sidebarWidth;
  }, [sidebarWidth]);

  /** 双击手柄快速平滑复位为黄金默认边栏宽度 */
  const handleResetSidebarWidth = useCallback(() => {
    const defaultW = getDefaultSidebarWidth();
    setSidebarWidth(defaultW);
    currentSidebarWidthRef.current = defaultW;
    try {
      localStorage.setItem('snippet-studio-sidebar-width', String(defaultW));
    } catch { /* 忽略本地存储异常 */ }
  }, [getDefaultSidebarWidth]);

  /** 开始拖拽边栏手柄：捕获全局指针，防穿透与文本选区 */
  const handleSidebarPointerDown = useCallback((e: React.PointerEvent<HTMLDivElement>) => {
    e.preventDefault();
    setIsDraggingSidebar(true);
    isDraggingSidebarRef.current = true;
    try {
      e.currentTarget.setPointerCapture(e.pointerId);
    } catch { /* 忽略指针捕获异常 */ }
  }, []);

  /** 移动拖拽边栏手柄：实时动态夹逼计算并更新边栏宽度 (120Hz 零丢帧) */
  const handleSidebarPointerMove = useCallback((e: React.PointerEvent<HTMLDivElement>) => {
    if (!isDraggingSidebarRef.current) return;
    const rawWidth = e.clientX;
    // 约束最大宽度：保证右侧主工作区保留至少 480px 宽度，且侧边栏不超过窗口宽度的 40% 或 MAX_SIDEBAR_WIDTH
    const dynamicMaxWidth = Math.max(
      MIN_SIDEBAR_WIDTH,
      Math.min(window.innerWidth - 480, window.innerWidth * 0.4, MAX_SIDEBAR_WIDTH)
    );
    const clampedWidth = Math.max(MIN_SIDEBAR_WIDTH, Math.min(rawWidth, dynamicMaxWidth));
    setSidebarWidth(clampedWidth);
    currentSidebarWidthRef.current = clampedWidth;
  }, []);

  /** 松开拖拽边栏手柄：释放全局指针并持久化至 LocalStorage */
  const handleSidebarPointerUp = useCallback((e: React.PointerEvent<HTMLDivElement>) => {
    if (!isDraggingSidebarRef.current) return;
    setIsDraggingSidebar(false);
    isDraggingSidebarRef.current = false;
    try {
      e.currentTarget.releasePointerCapture(e.pointerId);
    } catch { /* 忽略指针释放异常 */ }
    try {
      localStorage.setItem('snippet-studio-sidebar-width', String(Math.round(currentSidebarWidthRef.current)));
    } catch { /* 忽略本地存储异常 */ }
  }, []);

  // ── 分屏模式代码片段流宽度与跨界拖拽管理 ──
  const splitContainerRef = useRef<HTMLDivElement>(null);
  /** 针对 2560*1440 核心优化视口与 4K 宽屏自适应推断片段流黄金默认宽度 */
  const getDefaultStreamWidth = useCallback(() => {
    if (typeof window !== 'undefined') {
      if (window.innerWidth >= 3840) return 460;
      if (window.innerWidth >= 2560) return 430;
    }
    return 384;
  }, []);

  const MIN_STREAM_WIDTH = 260; // 最小宽度 260px，防止内容严重拥挤

  const [streamWidth, setStreamWidth] = useState<number>(() => {
    try {
      const saved = localStorage.getItem('snippet-studio-split-stream-width');
      if (saved) {
        const num = Number(saved);
        if (!isNaN(num) && num >= MIN_STREAM_WIDTH && num <= 1400) {
          return num;
        }
      }
    } catch { /* 忽略本地存储访问异常 */ }
    return getDefaultStreamWidth();
  });

  const [isDraggingSplit, setIsDraggingSplit] = useState(false);
  const isDraggingSplitRef = useRef(false);
  const currentStreamWidthRef = useRef(streamWidth);
  useEffect(() => {
    currentStreamWidthRef.current = streamWidth;
  }, [streamWidth]);

  /** 双击手柄快速平滑复位为黄金默认宽度 */
  const handleResetStreamWidth = useCallback(() => {
    const defaultW = getDefaultStreamWidth();
    setStreamWidth(defaultW);
    currentStreamWidthRef.current = defaultW;
    try {
      localStorage.setItem('snippet-studio-split-stream-width', String(defaultW));
    } catch { /* 忽略 */ }
  }, [getDefaultStreamWidth]);

  /** 开始拖拽手柄：捕获全局指针，防穿透与文本选区 */
  const handleSplitPointerDown = useCallback((e: React.PointerEvent<HTMLDivElement>) => {
    e.preventDefault();
    setIsDraggingSplit(true);
    isDraggingSplitRef.current = true;
    try {
      e.currentTarget.setPointerCapture(e.pointerId);
    } catch { /* 忽略 */ }
  }, []);

  /** 移动拖拽手柄：实时动态夹逼计算并更新宽度 */
  const handleSplitPointerMove = useCallback((e: React.PointerEvent<HTMLDivElement>) => {
    if (!isDraggingSplitRef.current || !splitContainerRef.current) return;
    const containerRect = splitContainerRef.current.getBoundingClientRect();
    const rawWidth = e.clientX - containerRect.left;
    // 约束最大宽度：保证右侧工作台 Monaco 编辑器保留至少 380px 宽度，且中栏不超过容器的 70% 或 860px
    const dynamicMaxWidth = Math.max(
      MIN_STREAM_WIDTH,
      Math.min(containerRect.width - 380, containerRect.width * 0.7, 860)
    );
    const clampedWidth = Math.max(MIN_STREAM_WIDTH, Math.min(rawWidth, dynamicMaxWidth));
    setStreamWidth(clampedWidth);
    currentStreamWidthRef.current = clampedWidth;
  }, []);

  /** 松开拖拽手柄：释放全局指针并持久化至 LocalStorage */
  const handleSplitPointerUp = useCallback((e: React.PointerEvent<HTMLDivElement>) => {
    if (!isDraggingSplitRef.current) return;
    setIsDraggingSplit(false);
    isDraggingSplitRef.current = false;
    try {
      e.currentTarget.releasePointerCapture(e.pointerId);
    } catch { /* 忽略 */ }
    try {
      localStorage.setItem('snippet-studio-split-stream-width', String(Math.round(currentStreamWidthRef.current)));
    } catch { /* 忽略 */ }
  }, []);

  /** 从片段列表中提取所有唯一语言 */
  const languages = useMemo(() => {
    const set = new Set(snippets.map((s) => s.language));
    return Array.from(set).sort();
  }, [snippets]);

  /** 统计数据 */
  const totalCount = snippets.length;
  const starredCount = snippets.filter((s) => s.starred).length;

  // 编辑器全屏展开模式（网格/列表模式下点击或新建）
  if (isEditorOpen) {
    return (
      <div className="flex h-screen flex-col oled-canvas">
        <SnippetEditor />
      </div>
    );
  }

  return (
    <div className={`flex h-screen oled-canvas crystal-aurora-bg overflow-hidden text-slate-900 dark:text-[#e6edf3] ${
      isDraggingSidebar ? 'select-none cursor-col-resize' : ''
    }`}>
      {/* ── 左侧边栏：纯粹极简晶体亚克力面板（支持拖拽动态调整宽度） ── */}
      <aside
        style={{ width: `${sidebarWidth}px` }}
        className="flex shrink-0 flex-col crystal-panel border-r border-slate-200/80 dark:border-[#30363d] select-none z-10"
      >
        {/* 品牌区域 (桌面独立视窗支持拖拽移动窗口) */}
        <div className="window-drag-region flex items-center gap-3 border-b border-slate-200/60 dark:border-[#30363d]/60 px-4 py-4">
          <div className="window-no-drag flex h-9 w-9 3xl:h-10 3xl:w-10 items-center justify-center rounded-2xl bg-blue-500/10 ring-1 ring-blue-500/25 shadow-xs">
            <Code2 className="h-5 w-5 3xl:h-6 3xl:w-6 text-blue-500 dark:text-[#58a6ff]" />
          </div>
          <div className="window-no-drag">
            <h1 className="text-sm 3xl:text-base font-bold tracking-display">Snippet Studio</h1>
            <p className="text-[0.7rem] text-slate-400 dark:text-[#8b949e] font-medium tracking-micro">Web Companion · 极速工作台</p>
          </div>
        </div>

        {/* 新建与极速草稿一体式组合按钮 (Split Button) */}
        <div className="p-3">
          <div className="flex items-center rounded-xl bg-blue-600 hover:bg-blue-500 shadow-xs hover:shadow-md hover:shadow-blue-500/20 text-white transition-all duration-150 h-9 p-0.5 select-none">
            <button
              id="btn-new-snippet"
              type="button"
              onClick={startCreating}
              className="crystal-press flex-1 h-full flex items-center justify-center gap-1.5 px-3 rounded-lg text-xs font-semibold hover:bg-white/10 active:bg-white/20 transition-colors cursor-pointer"
            >
              <Plus className="h-3.5 w-3.5 stroke-[2.5]" />
              <span>新建片段</span>
            </button>
            <div className="h-4 w-px bg-white/25 shrink-0" />
            <Tooltip content="极速草稿 (Alt+N)：免起名、光标直达编辑器" placement="bottom">
              <button
                id="btn-quick-draft"
                type="button"
                onClick={createDraftSnippet}
                className="crystal-press h-full w-8 flex items-center justify-center rounded-lg hover:bg-white/10 active:bg-white/20 transition-colors cursor-pointer shrink-0 text-white/90 hover:text-amber-200"
                title="极速草稿 (Alt+N)"
                aria-label="极速草稿"
              >
                <Zap className="h-3.5 w-3.5 fill-current opacity-90" />
              </button>
            </Tooltip>
          </div>
        </div>

        {/* 快捷筛选区：带触感反馈 */}
        <nav className="flex flex-col gap-1 px-2.5">
          <button
            type="button"
            className={`crystal-press flex items-center gap-2 rounded-xl px-3 py-2 text-left text-sm transition-all cursor-pointer ${
              !selectedLanguage && !selectedFolder && !showStarredOnly
                ? 'bg-blue-50 dark:bg-blue-950/40 text-blue-700 dark:text-blue-300 font-bold border border-blue-200/80 dark:border-blue-800/40 shadow-xs'
                : 'text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-white/[0.06] font-medium'
            }`}
            onClick={() => {
              setSelectedLanguage(null);
              setSelectedFolder(null);
              if (showStarredOnly) toggleStarredOnly();
            }}
          >
            <Code2 className="h-4 w-4 shrink-0 text-blue-600 dark:text-blue-400" />
            全部片段
            <Chip size="sm" variant="flat" className="ml-auto text-[0.7rem] font-tabular bg-slate-200/70 dark:bg-white/[0.08] text-slate-700 dark:text-slate-300 font-semibold">
              {totalCount}
            </Chip>
          </button>

          <button
            type="button"
            className={`crystal-press flex items-center gap-2 rounded-xl px-3 py-2 text-left text-sm transition-all cursor-pointer ${
              showStarredOnly
                ? 'bg-amber-50 dark:bg-amber-950/40 text-amber-700 dark:text-amber-300 font-bold border border-amber-200/80 dark:border-amber-800/40 shadow-xs'
                : 'text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-white/[0.06] font-medium'
            }`}
            onClick={toggleStarredOnly}
          >
            <Star className={`h-4 w-4 shrink-0 ${showStarredOnly ? 'fill-amber-400 text-amber-500' : 'text-amber-500/70'}`} />
            我的收藏
            {starredCount > 0 && (
              <Chip size="sm" variant="flat" className="ml-auto text-[0.7rem] font-tabular bg-slate-200/70 dark:bg-white/[0.08] text-slate-700 dark:text-slate-300 font-semibold">
                {starredCount}
              </Chip>
            )}
          </button>

          {/* VSCode 源代码管理 (Source Control) 专属入口 */}
          <button
            type="button"
            className="crystal-press flex items-center gap-2 rounded-xl px-3 py-2 text-left text-sm transition-all cursor-pointer text-slate-700 dark:text-slate-300 hover:bg-slate-100 dark:hover:bg-white/[0.06] font-medium"
            onClick={openSourceControl}
            title="打开源代码管理面板：查看变更差异与手动提交推送"
          >
            <GitBranch className="h-4 w-4 shrink-0 text-blue-500 dark:text-[#58a6ff]" />
            <span>源代码管理</span>
            {changes.length > 0 && (
              <Chip size="sm" variant="flat" className="ml-auto text-[0.7rem] font-tabular bg-blue-500/15 text-blue-600 dark:text-[#58a6ff] font-bold border border-blue-500/30">
                {changes.length}
              </Chip>
            )}
          </button>
        </nav>

        {/* ── 极客文件树与语言分类（独立丝滑滚动容器） ── */}
        <div className="flex-1 overflow-y-auto mt-3 px-1 space-y-4">
          {/* 多级嵌套树形资源管理器 */}
          <FileTreeView />

          {/* 语言过滤标签列表 */}
          {languages.length > 0 && (
            <div className="px-2 pt-2 border-t border-slate-200/60 dark:border-[#30363d]/60">
              <div className="flex items-center justify-between mb-2 px-1">
                <span className="text-[0.72rem] font-bold uppercase tracking-wider text-slate-500 dark:text-[#8b949e]">
                  编程语言
                </span>
                {selectedLanguage && (
                  <button
                    type="button"
                    onClick={() => setSelectedLanguage(null)}
                    className="text-[0.68rem] text-blue-500 hover:text-blue-600 dark:hover:text-[#58a6ff] cursor-pointer"
                  >
                    清除筛选
                  </button>
                )}
              </div>
              <div className="flex flex-col gap-0.5">
                {languages.map((lang) => {
                  const langColor = getLanguageColor(lang);
                  const isSelected = selectedLanguage === lang;
                  return (
                    <button
                      key={lang}
                      type="button"
                      className={`crystal-press flex items-center gap-2 rounded-xl px-2.5 py-1.5 text-left text-xs transition-colors cursor-pointer ${
                        isSelected
                          ? 'bg-blue-500/15 text-blue-600 dark:text-[#58a6ff] font-bold ring-1 ring-blue-500/30 dark:ring-[#58a6ff]/40'
                          : 'text-slate-700 dark:text-[#8b949e] hover:bg-slate-200/70 dark:hover:bg-[#21262d] dark:hover:text-[#e6edf3] font-medium'
                      }`}
                      onClick={() => setSelectedLanguage(isSelected ? null : lang)}
                    >
                      <span
                        className="gemstone-glow inline-block h-2 w-2 rounded-full shrink-0"
                        style={{
                          backgroundColor: langColor,
                          color: langColor,
                        }}
                      />
                      <span className="truncate">{lang}</span>
                      <span className="ml-auto text-[0.7rem] text-slate-400 dark:text-[#656d76] font-tabular font-medium">
                        {snippets.filter((s) => s.language === lang).length}
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          )}
        </div>

        {/* 底部用户区域与双轨状态指示（晶体卡片与脉冲指示灯） */}
        <div className="mt-auto border-t border-slate-200/60 dark:border-[#30363d]/60 p-3">
          <div className="flex items-center justify-between">
            <button
              type="button"
              onClick={openSettingsModal}
              className="flex items-center gap-2.5 min-w-0 flex-1 p-1.5 rounded-xl hover:bg-slate-200/60 dark:hover:bg-[#21262d] text-left transition-colors cursor-pointer group"
              title="打开设置与同步中心"
            >
              <div className="relative shrink-0">
                {isAuthenticated && avatarUrl ? (
                  <Avatar src={avatarUrl} size="sm" name={username} className="ring-1 ring-white/20" />
                ) : (
                  <div className="flex h-8 w-8 items-center justify-center rounded-full bg-slate-200/70 dark:bg-[#21262d] text-slate-500 dark:text-[#8b949e] ring-1 ring-white/10 dark:ring-[#30363d]">
                    <Cloud className="h-4 w-4 text-[#58a6ff]" />
                  </div>
                )}
                <span
                  className={`absolute -bottom-0.5 -right-0.5 h-2.5 w-2.5 rounded-full ring-2 ring-white dark:ring-[#161b22] ${
                    isAuthenticated
                      ? 'bg-emerald-500 shadow-[0_0_8px_rgba(16,185,129,0.8)]'
                      : 'bg-amber-500 shadow-[0_0_8px_rgba(245,158,11,0.8)]'
                  }`}
                  title={isAuthenticated ? '云端 Git 仓库在线' : '本地离线模式 (点击配置 GitHub 令牌)'}
                />
                {hasRemoteUpdate && (
                  <span
                    className="absolute -top-0.5 -right-0.5 flex h-2.5 w-2.5"
                    title="云端有新提交变更，点击进入同步中心拉取"
                  >
                    <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-blue-400 opacity-75" />
                    <span className="relative inline-flex rounded-full h-2.5 w-2.5 bg-blue-500 ring-2 ring-white dark:ring-[#161b22]" />
                  </span>
                )}
              </div>
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-1.5">
                  <p className="text-xs font-semibold truncate group-hover:text-blue-500 dark:group-hover:text-[#58a6ff] transition-colors">
                    {isAuthenticated ? username : '本地离线工作区'}
                  </p>
                  {hasRemoteUpdate && (
                    <span className="px-1.5 py-0.2 rounded-full bg-blue-500/15 text-blue-500 text-[0.6rem] font-bold border border-blue-500/30 shrink-0">
                      有新提交
                    </span>
                  )}
                </div>
                <div className="flex items-center gap-1 text-[0.68rem] text-slate-400 dark:text-[#656d76] truncate">
                  <span className="truncate">
                    {isAuthenticated && repoConfig ? `${repoConfig.owner}/${repoConfig.repo}` : '未连接 · 点击配置令牌'}
                  </span>
                  {localVaultFolderName && (
                    <span className="shrink-0 px-1 py-0.2 rounded bg-blue-500/15 text-blue-400 font-mono text-[0.6rem] border border-blue-500/30" title={`已挂载本地目录: ${localVaultFolderName}`}>
                      📁 {localVaultFolderName}
                    </span>
                  )}
                </div>
              </div>
            </button>
            <Dropdown>
              <DropdownTrigger>
                <Button isIconOnly variant="light" size="sm" aria-label="设置菜单" className="crystal-press rounded-xl">
                  <Settings className="h-4 w-4 text-slate-400 hover:text-slate-700 dark:hover:text-slate-200" />
                </Button>
              </DropdownTrigger>
              <DropdownMenu placement="top-end" aria-label="设置菜单">
                <DropdownItem
                  key="settings"
                  startContent={<Settings className="h-4 w-4 text-blue-500" />}
                  onPress={openSettingsModal}
                >
                  设置与同步中心
                </DropdownItem>
                {isAuthenticated ? (
                  <DropdownItem
                    key="logout"
                    startContent={<LogOut className="h-4 w-4 text-rose-500" />}
                    color="danger"
                    onPress={logout}
                  >
                    断开 GitHub
                  </DropdownItem>
                ) : (
                  <DropdownItem
                    key="login"
                    startContent={<Cloud className="h-4 w-4 text-blue-500" />}
                    onPress={openSettingsModal}
                  >
                    连接 GitHub 仓库
                  </DropdownItem>
                )}
              </DropdownMenu>
            </Dropdown>
          </div>
        </div>
      </aside>

      {/* 边栏跨界平滑拖拽手柄 (Sidebar Resizer Bar) */}
      <div
        role="separator"
        aria-orientation="vertical"
        aria-valuenow={sidebarWidth}
        aria-valuemin={MIN_SIDEBAR_WIDTH}
        aria-valuemax={MAX_SIDEBAR_WIDTH}
        title="双击恢复默认宽度，按住左右拖动调整边栏尺寸"
        onPointerDown={handleSidebarPointerDown}
        onPointerMove={handleSidebarPointerMove}
        onPointerUp={handleSidebarPointerUp}
        onDoubleClick={handleResetSidebarWidth}
        className={`group relative z-20 flex w-2 -ml-1 cursor-col-resize select-none items-center justify-center transition-colors touch-none ${
          isDraggingSidebar ? 'bg-[#58a6ff]/25' : 'hover:bg-[#58a6ff]/15'
        }`}
      >
        {/* 纵向中心贯穿高亮线：深色模式采用舒适柔和的青蓝低晕光 */}
        <div
          className={`h-full w-px transition-colors duration-150 ${
            isDraggingSidebar
              ? 'bg-[#58a6ff] shadow-[0_0_8px_rgba(88,166,255,0.5)]'
              : 'bg-transparent group-hover:bg-[#58a6ff]/70'
          }`}
        />

        {/* 居中晶体触感手柄（胶囊药丸微纹理） */}
        <div
          className={`absolute flex h-8 w-3.5 items-center justify-center rounded-full border shadow-xs transition-all duration-150 ${
            isDraggingSidebar
              ? 'scale-110 border-[#58a6ff] bg-[#1f6feb] text-white shadow-md shadow-[#1f6feb]/40 opacity-100'
              : 'border-slate-300/80 bg-white/90 text-slate-400 opacity-0 group-hover:opacity-100 dark:border-[#30363d] dark:bg-[#161b22] dark:text-[#8b949e]'
          }`}
        >
          <div className="flex flex-col gap-0.5">
            <span className="h-0.5 w-0.5 rounded-full bg-current" />
            <span className="h-0.5 w-0.5 rounded-full bg-current" />
            <span className="h-0.5 w-0.5 rounded-full bg-current" />
          </div>
        </div>
      </div>

      {/* ── 右侧主工作区 ── */}
      <main className={`flex flex-1 flex-col overflow-hidden ${isDraggingSidebar ? 'pointer-events-none' : ''}`}>
        {/* Web 冻结横幅（M10）：只提示不改行为，关掉后写入 localStorage 不再出现 */}
        <DeprecationBanner />

        {/* 顶部搜索与多态操作栏：采用深冷防眩光面板体系，严格保证单行不折行，支持桌面 WCO 视窗拖拽与按钮避让 */}
        <header className="crystal-panel sticky top-0 z-20 flex items-center justify-between border-b border-slate-200/80 px-6 py-2.5 dark:border-[#30363d] shrink-0 gap-4 window-drag-region wco-header-safe-padding">
          <div className="flex items-center gap-3 min-w-0 flex-1">
            <Input
              id="search-input"
              size="sm"
              placeholder="搜索片段标题、代码内容或标签..."
              value={searchQuery}
              onValueChange={setSearchQuery}
              startContent={<Search className="h-4 w-4 text-slate-400 dark:text-[#8b949e]" />}
              endContent={
                <div className="hidden sm:inline-flex items-center gap-1 shrink-0 select-none pointer-events-none">
                  <kbd className="px-1.5 py-0.5 text-[0.62rem] font-mono text-slate-400 dark:text-[#8b949e] bg-slate-100 dark:bg-white/[0.08] border border-slate-200/90 dark:border-white/10 rounded shadow-2xs font-semibold whitespace-nowrap leading-none">
                    Ctrl
                  </kbd>
                  <kbd className="px-1.5 py-0.5 text-[0.62rem] font-mono text-slate-400 dark:text-[#8b949e] bg-slate-100 dark:bg-white/[0.08] border border-slate-200/90 dark:border-white/10 rounded shadow-2xs font-semibold whitespace-nowrap leading-none">
                    K
                  </kbd>
                </div>
              }
              className="w-72 xl:w-80 2xl:w-96 3xl:w-[26rem] shrink-0"
              isClearable
              onClear={() => setSearchQuery('')}
            />

            {/* 当前活跃过滤器独立区域（与搜索输入明确隔离，文字溢出平滑截断，杜绝折行） */}
            {(selectedLanguage || selectedFolder) && (
              <div className="flex items-center gap-1.5 pl-2 border-l border-slate-200/80 dark:border-[#30363d] shrink min-w-0 overflow-hidden">
                {selectedLanguage && (
                  <Chip
                    size="sm"
                    variant="flat"
                    color="primary"
                    className="font-medium bg-blue-50 text-blue-700 dark:bg-[#161b22] dark:text-[#58a6ff] border border-blue-200 dark:border-[#30363d] shrink-0 max-w-[140px] truncate"
                    onClose={() => setSelectedLanguage(null)}
                  >
                    <span className="truncate">{selectedLanguage}</span>
                  </Chip>
                )}
                {selectedFolder && (
                  <Chip
                    size="sm"
                    variant="flat"
                    color="secondary"
                    className="font-medium bg-indigo-50 text-indigo-700 dark:bg-[#161b22] dark:text-[#bc8cff] border border-indigo-200 dark:border-[#30363d] shrink-0 max-w-[160px] truncate"
                    onClose={() => setSelectedFolder(null)}
                  >
                    <span className="truncate">
                      📁 {selectedFolder === '__uncategorized__' ? '未归类片段' : selectedFolder}
                    </span>
                  </Chip>
                )}
              </div>
            )}

            {/* 未同步草稿显式状态标签（高优先级透出，单行防折行） */}
            {unsyncedCount > 0 && (
              <button
                type="button"
                onClick={() => setFilterSyncStatus(filterSyncStatus === 'unsynced' ? 'all' : 'unsynced')}
                className={`
                  inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold border transition-all cursor-pointer select-none shrink-0 whitespace-nowrap
                  ${
                    filterSyncStatus === 'unsynced'
                      ? 'bg-amber-500 text-white border-amber-600 shadow-xs'
                      : 'bg-amber-500/10 hover:bg-amber-500/20 text-amber-600 dark:text-amber-400 border-amber-500/30'
                  }
                `}
                title="点击仅查看当前未同步至 GitHub 的本地草稿"
              >
                <CloudOff className="h-3.5 w-3.5 stroke-[2.5]" />
                <span>未同步 ({unsyncedCount})</span>
              </button>
            )}
          </div>

          {/* 搜索过滤区与全局视窗/同步工具组之间的物理分割线 */}
          <div className="h-4 w-px bg-slate-200/80 dark:border-white/10 shrink-0 hidden sm:block" />

          <div className="flex items-center gap-2.5 shrink-0">
            {/* 桌面端三态视图切换控制器 (Linear/Raycast 精致分段控件：彻底纠正暗色刺眼纯蓝块) */}
            <div className="flex items-center rounded-xl bg-slate-100/90 dark:bg-[#161b22] p-0.5 border border-slate-200/80 dark:border-[#30363d] select-none">
              <button
                type="button"
                onClick={() => setViewMode('grid')}
                className={`crystal-press flex items-center gap-1.5 rounded-lg px-2.5 py-1 text-xs transition-all cursor-pointer ${
                  viewMode === 'grid'
                    ? 'bg-white text-blue-600 dark:bg-[#21262d] dark:text-[#58a6ff] dark:border dark:border-[#30363d] shadow-xs font-semibold'
                    : 'text-slate-500 hover:text-slate-900 dark:text-[#8b949e] dark:hover:text-[#e6edf3] font-medium'
                }`}
                title="网格卡片视图"
              >
                <LayoutGrid className="h-3.5 w-3.5" />
                <span className="hidden md:inline">网格</span>
              </button>
              <button
                type="button"
                onClick={() => setViewMode('split')}
                className={`crystal-press flex items-center gap-1.5 rounded-lg px-2.5 py-1 text-xs transition-all cursor-pointer ${
                  viewMode === 'split'
                    ? 'bg-white text-blue-600 dark:bg-[#21262d] dark:text-[#58a6ff] dark:border dark:border-[#30363d] shadow-xs font-semibold'
                    : 'text-slate-500 hover:text-slate-900 dark:text-[#8b949e] dark:hover:text-[#e6edf3] font-medium'
                }`}
                title="三栏分屏工作台"
              >
                <Columns2 className="h-3.5 w-3.5" />
                <span className="hidden md:inline">分屏</span>
              </button>
            </div>

            <div className="h-4 w-px bg-slate-300/60 dark:bg-[#30363d] mx-0.5" />

            {/* 界面缩放与 2K/4K 视窗调控器 */}
            <Dropdown>
              <DropdownTrigger>
                <button
                  type="button"
                  className="crystal-press flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-xs font-medium bg-slate-100 dark:bg-[#161b22] hover:bg-slate-200/70 dark:hover:bg-[#21262d] border border-slate-200/80 dark:border-[#30363d] text-slate-600 dark:text-[#8b949e] hover:text-slate-900 dark:hover:text-[#e6edf3] transition-colors cursor-pointer shrink-0"
                  title="界面缩放比例与 2560*1440 视窗校准"
                >
                  <Monitor className="h-3.5 w-3.5 text-blue-500 dark:text-[#58a6ff]" />
                  <span className="font-semibold text-slate-700 dark:text-[#c9d1d9]">
                    {uiScale === 'auto' ? '自适应' : uiScale === 'compact' ? '90%' : uiScale === 'standard' ? '100%' : uiScale === 'comfortable' ? '115%' : uiScale === 'large' ? '130%' : '145%'}
                  </span>
                  <ChevronDown className="h-3 w-3 opacity-60" />
                </button>
              </DropdownTrigger>
              <DropdownMenu placement="bottom-end" aria-label="界面缩放比例与视窗校准" className="w-64">
                <DropdownItem key="auto" onPress={() => handleScaleChange('auto')}>
                  自动适配 (4K/高分自适应) {uiScale === 'auto' ? '✓' : ''}
                </DropdownItem>
                <DropdownItem key="compact" onPress={() => handleScaleChange('compact')}>
                  精巧模式 (90%) {uiScale === 'compact' ? '✓' : ''}
                </DropdownItem>
                <DropdownItem key="standard" onPress={() => handleScaleChange('standard')}>
                  标准比例 (100%) {uiScale === 'standard' ? '✓' : ''}
                </DropdownItem>
                <DropdownItem key="comfortable" onPress={() => handleScaleChange('comfortable')}>
                  舒适放大 (115%) {uiScale === 'comfortable' ? '✓' : ''}
                </DropdownItem>
                <DropdownItem key="large" onPress={() => handleScaleChange('large')}>
                  大号 / 4K (130%) {uiScale === 'large' ? '✓' : ''}
                </DropdownItem>
                <DropdownItem key="xlarge" onPress={() => handleScaleChange('xlarge')}>
                  超大 / 远距 (145%) {uiScale === 'xlarge' ? '✓' : ''}
                </DropdownItem>
                <DropdownItem key="reset-2k" onPress={() => resizeWindowTo2K(true)} className="border-t border-slate-200/80 dark:border-[#30363d] mt-1 pt-1.5 font-bold text-blue-600 dark:text-[#58a6ff] hover:bg-blue-500/10">
                  📐 还原为物理 2K 浮窗 (居中)
                </DropdownItem>
              </DropdownMenu>
            </Dropdown>

            {/* 源代码管理与同步状态微胶囊 (VSCode Source Control 触发器) */}
            <Tooltip
              placement="bottom"
              content={
                changes.length > 0 ? `工作区有 ${changes.length} 项未提交变更，点击查看 Diff 并提交` :
                syncStatus === 'syncing' ? `正在后台对账同步中...` :
                syncStatus === 'offline' ? '离线模式 · 变更已暂存本地 IndexedDB' :
                syncStatus === 'error' ? `网络同步重试中 (${pendingMutationCount} 项)` :
                isAuthenticated ? '工作区与云端已同步 · 点击打开源码管理' : '本地优先模式 · 数据已持久化'
              }
            >
              <button
                type="button"
                onClick={openSourceControl}
                className="crystal-press flex items-center gap-1.5 px-2.5 py-1 rounded-lg text-xs font-medium bg-slate-100 dark:bg-[#161b22] hover:bg-slate-200/70 dark:hover:bg-[#21262d] border border-slate-200/80 dark:border-[#30363d] transition-colors cursor-pointer"
              >
                {syncStatus === 'syncing' ? (
                  <>
                    <span className="relative flex h-2 w-2">
                      <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-amber-400 opacity-75"></span>
                      <span className="relative inline-flex rounded-full h-2 w-2 bg-amber-500"></span>
                    </span>
                    <span className="text-[0.7rem] text-amber-600 dark:text-amber-400 font-semibold">同步中</span>
                  </>
                ) : changes.length > 0 ? (
                  <>
                    <GitBranch className="h-3.5 w-3.5 text-blue-500 dark:text-[#58a6ff]" />
                    <span className="text-[0.7rem] text-blue-600 dark:text-[#58a6ff] font-bold">待提交 ({changes.length})</span>
                  </>
                ) : syncStatus === 'offline' ? (
                  <>
                    <span className="h-2 w-2 rounded-full bg-slate-400 dark:bg-slate-500" />
                    <span className="text-[0.7rem] text-slate-500 dark:text-[#8b949e]">离线可用</span>
                  </>
                ) : syncStatus === 'error' ? (
                  <>
                    <span className="h-2 w-2 rounded-full bg-rose-500 animate-pulse" />
                    <span className="text-[0.7rem] text-rose-600 dark:text-rose-400 font-medium">重试同步 ({pendingMutationCount})</span>
                  </>
                ) : (
                  <>
                    <span className="h-2 w-2 rounded-full bg-emerald-500" />
                    <span className="text-[0.7rem] text-emerald-600 dark:text-emerald-400 font-medium hidden sm:inline">{isAuthenticated ? '已同步' : '已就绪'}</span>
                  </>
                )}
              </button>
            </Tooltip>

            <Tooltip placement="bottom" content={isAuthenticated ? '从 GitHub 云端手动同步刷新' : '本地离线模式 (点击配置 GitHub 令牌)'}>
              <Button
                isIconOnly
                variant="light"
                size="sm"
                className="crystal-press rounded-xl"
                onPress={() => {
                  if (isAuthenticated) {
                    triggerManualSync();
                  } else {
                    openSettingsModal();
                  }
                }}
                isLoading={isLoading}
              >
                <RefreshCw className={`h-4 w-4 text-slate-400 hover:text-slate-700 dark:hover:text-[#e6edf3] ${isLoading ? 'animate-spin' : ''}`} />
              </Button>
            </Tooltip>

            <Tooltip placement="bottom-end" content={hasRemoteUpdate ? '设置与同步中心 (云端有新提交待拉取)' : '设置与同步中心 (Git & 本地总线)'}>
              <Button
                id="btn-top-settings"
                isIconOnly
                variant="light"
                size="sm"
                className="crystal-press rounded-xl relative"
                onPress={openSettingsModal}
              >
                <Settings className="h-4 w-4 text-slate-400 hover:text-slate-700 dark:hover:text-[#e6edf3]" />
                {hasRemoteUpdate && (
                  <span className="absolute top-1 right-1 flex h-2 w-2">
                    <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-blue-400 opacity-75" />
                    <span className="relative inline-flex rounded-full h-2 w-2 bg-blue-500 ring-1 ring-white dark:ring-[#161b22]" />
                  </span>
                )}
              </Button>
            </Tooltip>

            <ThemeToggle />
          </div>
        </header>

        {/* ── 多端并发冲突隔离横幅 (Fork on Conflict) ── */}
        {activeConflict && (
          <div className="bg-amber-500/10 border-b border-amber-500/25 px-6 py-2.5 flex items-center justify-between text-xs text-amber-700 dark:text-amber-300">
            <div className="flex items-center gap-2">
              <AlertTriangle className="h-4 w-4 text-amber-500 shrink-0" />
              <span>
                <strong>多端版本冲突保护已激活：</strong>已自动为本地修改安全派生独立副本
                <code className="mx-1 px-1.5 py-0.5 rounded bg-amber-500/15 font-mono font-bold">
                  {activeConflict.title}
                </code>
                ，100% 杜绝多端并发修改覆盖丢失。
              </span>
            </div>
            <Button size="sm" variant="light" className="h-6 text-xs text-amber-700 dark:text-amber-300 hover:bg-amber-500/20" onPress={dismissConflict}>
              知道了
            </Button>
          </div>
        )}

        {/* 错误提示横幅 */}
        {error && (
          <div className="mx-6 mt-3 flex items-center justify-between rounded-xl bg-rose-500/10 border border-rose-500/30 px-4 py-2.5 text-xs text-rose-500">
            <span>{error}</span>
            <Button size="sm" variant="light" color="danger" onPress={clearError}>
              关闭
            </Button>
          </div>
        )}

        {/* ── 视图模式分发 ── */}
        {viewMode === 'split' ? (
          /* 阶段 2 核心：三栏分屏即时工作台模式（支持跨界拖拽调整分栏宽度） */
          <div
            ref={splitContainerRef}
            className={`flex flex-1 overflow-hidden relative ${isDraggingSplit ? 'select-none cursor-col-resize' : ''}`}
          >
            {/* 中栏：片段紧凑流（浅色阶梯 bg-slate-100/70，暗色护眼底色 #0b0f15） */}
            <section
              style={{ width: `${streamWidth}px` }}
              className="shrink-0 border-r border-slate-200/80 dark:border-[#30363d] flex flex-col h-full overflow-hidden bg-slate-100/70 dark:bg-[#0b0f15]"
            >
              <div className="flex items-center justify-between px-4 py-2.5 border-b border-slate-200/60 dark:border-[#21262d] text-xs text-slate-600 dark:text-[#8b949e] select-none bg-slate-100/90 dark:bg-[#0d1117]">
                <span className="font-bold text-slate-800 dark:text-[#e6edf3]">代码片段流</span>
                <span className="font-tabular font-medium">{snippets.length} 个项目</span>
              </div>
              <div className="flex-1 overflow-y-auto p-3">
                <SnippetList />
              </div>
            </section>

            {/* 跨界拖拽手柄 (Split Resizer Bar) */}
            <div
              role="separator"
              aria-orientation="vertical"
              aria-valuenow={streamWidth}
              aria-valuemin={MIN_STREAM_WIDTH}
              title="双击重置默认宽度，按住左右拖动调整分栏比例"
              onPointerDown={handleSplitPointerDown}
              onPointerMove={handleSplitPointerMove}
              onPointerUp={handleSplitPointerUp}
              onDoubleClick={handleResetStreamWidth}
              className={`group relative z-20 flex w-2 -ml-1 cursor-col-resize select-none items-center justify-center transition-colors touch-none ${
                isDraggingSplit ? 'bg-[#58a6ff]/25' : 'hover:bg-[#58a6ff]/15'
              }`}
            >
              {/* 纵向中心贯穿高亮线 */}
              <div
                className={`h-full w-px transition-colors duration-150 ${
                  isDraggingSplit
                    ? 'bg-[#58a6ff] shadow-[0_0_8px_rgba(88,166,255,0.5)]'
                    : 'bg-transparent group-hover:bg-[#58a6ff]/70'
                }`}
              />

              {/* 居中晶体触感手柄（胶囊药丸微纹理） */}
              <div
                className={`absolute flex h-8 w-3.5 items-center justify-center rounded-full border shadow-xs transition-all duration-150 ${
                  isDraggingSplit
                    ? 'scale-110 border-[#58a6ff] bg-[#1f6feb] text-white shadow-md shadow-[#1f6feb]/40 opacity-100'
                    : 'border-slate-300/80 bg-white/90 text-slate-400 opacity-0 group-hover:opacity-100 dark:border-[#30363d] dark:bg-[#161b22] dark:text-[#8b949e]'
                }`}
              >
                <div className="flex flex-col gap-0.5">
                  <span className="h-0.5 w-0.5 rounded-full bg-current" />
                  <span className="h-0.5 w-0.5 rounded-full bg-current" />
                  <span className="h-0.5 w-0.5 rounded-full bg-current" />
                </div>
              </div>
            </div>

            {/* 右栏：即时 Monaco Editor 或极致工匠空态引导 */}
            <section className={`flex-1 h-full overflow-hidden flex flex-col oled-canvas ${isDraggingSplit ? 'pointer-events-none' : ''}`}>
              {selectedSnippet || isCreating ? (
                <SnippetEditor isInline={true} />
              ) : (
                /* 纯粹极简极客生产力看板 (Command Deck Empty State) */
                <div className="relative flex h-full flex-col items-center justify-center p-8 text-center select-none crystal-grid-dots overflow-y-auto">
                  {/* 弥散极光微晕圆环 */}
                  <div className="pointer-events-none absolute h-96 w-96 rounded-full bg-blue-500/5 blur-3xl" />

                  {/* 居中晶体图标 */}
                  <div className="relative mb-5 flex h-16 w-16 items-center justify-center rounded-2xl bg-blue-500/10 dark:bg-[#161b22] border border-blue-500/20 dark:border-[#30363d] shadow-lg shadow-blue-500/10">
                    <Terminal className="h-8 w-8 text-blue-500 dark:text-[#58a6ff]" />
                    <span className="absolute -top-1 -right-1 flex h-3.5 w-3.5">
                      <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-[#58a6ff]/40 opacity-75" />
                      <span className="relative inline-flex rounded-full h-3.5 w-3.5 bg-[#58a6ff] shadow-xs" />
                    </span>
                  </div>

                  <h3 className="text-base 2xl:text-lg font-bold text-slate-800 dark:text-[#e6edf3] tracking-display">
                    即时分屏工作台
                  </h3>
                  <p className="mt-2.5 max-w-lg text-[0.8rem] text-slate-500 dark:text-[#8b949e] leading-[1.75] tracking-normal select-text">
                    在左侧选择代码片段即可即时预览编辑；支持千万行 Monaco 流畅渲染，更改将自动进入离线队列并同步至远程 GitHub 资产仓库。
                  </p>

                  {/* 极速行动卡片矩阵：充分激活右侧 50% 视窗 */}
                  <div className="mt-7 grid grid-cols-3 gap-3 w-full max-w-lg text-left">
                    <button
                      type="button"
                      onClick={() => createDraftSnippet()}
                      className="group p-3 rounded-xl bg-slate-50/80 dark:bg-[#161b22]/90 border border-slate-200/80 dark:border-[#30363d] hover:border-blue-500/50 dark:hover:border-[#58a6ff]/50 hover:bg-blue-50/30 dark:hover:bg-[#1f293d]/30 transition-all duration-150 cursor-pointer shadow-xs hover:-translate-y-0.5"
                    >
                      <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-white dark:bg-[#21262d] text-blue-600 dark:text-[#58a6ff] border border-slate-200/60 dark:border-[#30363d] mb-2.5 shadow-2xs group-hover:scale-105 transition-transform">
                        <Zap className="h-3.5 w-3.5" />
                      </div>
                      <div className="font-semibold text-xs text-slate-800 dark:text-[#e6edf3] group-hover:text-blue-600 dark:group-hover:text-[#58a6ff] transition-colors">
                        极速草稿
                      </div>
                      <div className="text-[0.68rem] text-slate-400 dark:text-[#8b949e] mt-0.5 truncate">
                        Alt+N 免起名秒记
                      </div>
                    </button>

                    <button
                      type="button"
                      onClick={startCreating}
                      className="group p-3 rounded-xl bg-slate-50/80 dark:bg-[#161b22]/90 border border-slate-200/80 dark:border-[#30363d] hover:border-blue-500/50 dark:hover:border-[#58a6ff]/50 hover:bg-blue-50/30 dark:hover:bg-[#1f293d]/30 transition-all duration-150 cursor-pointer shadow-xs hover:-translate-y-0.5"
                    >
                      <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-white dark:bg-[#21262d] text-indigo-600 dark:text-[#bc8cff] border border-slate-200/60 dark:border-[#30363d] mb-2.5 shadow-2xs group-hover:scale-105 transition-transform">
                        <Plus className="h-3.5 w-3.5 stroke-[2.5]" />
                      </div>
                      <div className="font-semibold text-xs text-slate-800 dark:text-[#e6edf3] group-hover:text-blue-600 dark:group-hover:text-[#58a6ff] transition-colors">
                        新建代码片段
                      </div>
                      <div className="text-[0.68rem] text-slate-400 dark:text-[#8b949e] mt-0.5 truncate">
                        支持 60+ 语言与高亮
                      </div>
                    </button>

                    <button
                      type="button"
                      onClick={openSourceControl}
                      className="group p-3 rounded-xl bg-slate-50/80 dark:bg-[#161b22]/90 border border-slate-200/80 dark:border-[#30363d] hover:border-blue-500/50 dark:hover:border-[#58a6ff]/50 hover:bg-blue-50/30 dark:hover:bg-[#1f293d]/30 transition-all duration-150 cursor-pointer shadow-xs hover:-translate-y-0.5"
                    >
                      <div className="flex h-7 w-7 items-center justify-center rounded-lg bg-white dark:bg-[#21262d] text-emerald-600 dark:text-emerald-400 border border-slate-200/60 dark:border-[#30363d] mb-2.5 shadow-2xs group-hover:scale-105 transition-transform">
                        <GitBranch className="h-3.5 w-3.5" />
                      </div>
                      <div className="font-semibold text-xs text-slate-800 dark:text-[#e6edf3] group-hover:text-blue-600 dark:group-hover:text-[#58a6ff] transition-colors">
                        源代码管理
                      </div>
                      <div className="text-[0.68rem] text-slate-400 dark:text-[#8b949e] mt-0.5 truncate">
                        版本比对与云端推送
                      </div>
                    </button>
                  </div>

                  {/* 现代键盘流指南 */}
                  <div className="mt-8 flex items-center gap-4 text-xs text-slate-400 dark:text-[#8b949e] select-none bg-slate-100/70 dark:bg-[#161b22]/60 px-4 py-1.5 rounded-full border border-slate-200/60 dark:border-[#30363d]">
                    <span className="flex items-center gap-1.5">
                      <span className="apple-keycap font-mono text-[0.65rem]">Ctrl</span>
                      <span>+</span>
                      <span className="apple-keycap font-mono text-[0.65rem]">K</span>
                      <span className="ml-1 text-[0.7rem]">全局搜索</span>
                    </span>
                    <span>·</span>
                    <span className="flex items-center gap-1.5">
                      <span className="apple-keycap font-mono text-[0.65rem]">Alt</span>
                      <span>+</span>
                      <span className="apple-keycap font-mono text-[0.65rem]">N</span>
                      <span className="ml-1 text-[0.7rem]">极速草稿</span>
                    </span>
                    <span>·</span>
                    <span className="flex items-center gap-1.5">
                      <span className="apple-keycap font-mono text-[0.65rem]">Ctrl</span>
                      <span>+</span>
                      <span className="apple-keycap font-mono text-[0.65rem]">S</span>
                      <span className="ml-1 text-[0.7rem]">保存更新</span>
                    </span>
                  </div>
                </div>
              )}
            </section>
          </div>
        ) : (
          /* 经典网格 / 列表全宽模式 */
          <div className="flex-1 overflow-y-auto p-6">
            <SnippetList />
          </div>
        )}
      </main>

      {/* ── 设置与同步中心双轨模态框 ── */}
      <SettingsSyncModal />

      {/* ── 文件夹归档与移动模态框 ── */}
      <MoveToFolderModal />

      {/* ── VSCode 风格源代码管理侧滑抽屉 ── */}
      <SourceControlDrawer />

      {/* ── Monaco 原生代码片段 Diff 对比弹窗 ── */}
      <SnippetDiffModal />
    </div>
  );
}
