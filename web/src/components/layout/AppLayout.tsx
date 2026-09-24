/**
 * ========================================
 * 主应用布局 (AppLayout)
 * 侧边栏 + 内容区结构
 * 完整支持：黄金网格、超紧凑单行、三栏分屏即时工作台与 4K 高分屏流体缩放
 * ========================================
 */

import { useMemo, useState, useEffect } from 'react';
import {
  Button, Input, Chip, Avatar, Tooltip,
  Dropdown, DropdownTrigger, DropdownMenu, DropdownItem,
} from '@/components/ui';
import {
  Plus, Search, Star, LayoutGrid, List, RefreshCw,
  LogOut, Settings, FolderOpen, Code2, Columns2, Terminal, ZoomIn,
} from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import { getLanguageColor } from '@/utils/language';
import ThemeToggle from '@/components/common/ThemeToggle';
import SnippetList from '@/components/snippet/SnippetList';
import SnippetEditor from '@/components/snippet/SnippetEditor';
import SettingsSyncModal from '@/components/settings/SettingsSyncModal';

export default function AppLayout() {
  const isEditorOpen = useAppStore((s) => s.isEditorOpen);
  const selectedSnippet = useAppStore((s) => s.selectedSnippet);
  const isCreating = useAppStore((s) => s.isCreating);
  const snippets = useAppStore((s) => s.snippets);
  const isLoading = useAppStore((s) => s.isLoading);
  const username = useAppStore((s) => s.username);
  const avatarUrl = useAppStore((s) => s.avatarUrl);
  const repoConfig = useAppStore((s) => s.repoConfig);
  const searchQuery = useAppStore((s) => s.searchQuery);
  const selectedLanguage = useAppStore((s) => s.selectedLanguage);
  const selectedFolder = useAppStore((s) => s.selectedFolder);
  const showStarredOnly = useAppStore((s) => s.showStarredOnly);
  const viewMode = useAppStore((s) => s.viewMode);
  const error = useAppStore((s) => s.error);

  const setSearchQuery = useAppStore((s) => s.setSearchQuery);
  const setSelectedLanguage = useAppStore((s) => s.setSelectedLanguage);
  const setSelectedFolder = useAppStore((s) => s.setSelectedFolder);
  const toggleStarredOnly = useAppStore((s) => s.toggleStarredOnly);
  const setViewMode = useAppStore((s) => s.setViewMode);
  const startCreating = useAppStore((s) => s.startCreating);
  const loadSnippets = useAppStore((s) => s.loadSnippets);
  const logout = useAppStore((s) => s.logout);
  const clearError = useAppStore((s) => s.clearError);
  const openSettingsModal = useAppStore((s) => s.openSettingsModal);
  const localVaultFolderName = useAppStore((s) => s.localVaultFolderName);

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

  /** 从片段列表中提取所有唯一语言 */
  const languages = useMemo(() => {
    const set = new Set(snippets.map((s) => s.language));
    return Array.from(set).sort();
  }, [snippets]);

  /** 从片段列表中提取所有唯一文件夹 */
  const folders = useMemo(() => {
    const set = new Set(snippets.map((s) => s.folderPath).filter(Boolean));
    return Array.from(set).sort();
  }, [snippets]);

  /** 统计数据 */
  const totalCount = snippets.length;
  const starredCount = snippets.filter((s) => s.starred).length;

  // 编辑器全屏展开模式（网格/列表模式下点击或新建）
  if (isEditorOpen) {
    return (
      <div className="flex h-screen flex-col bg-background">
        <SnippetEditor />
      </div>
    );
  }

  return (
    <div className="flex h-screen bg-background overflow-hidden">
      {/* ── 左侧边栏 ── */}
      <aside className="flex w-64 3xl:w-72 shrink-0 flex-col border-r border-default-200 bg-content1 dark:border-default-100 select-none">
        {/* 品牌区域 */}
        <div className="flex items-center gap-3 border-b border-default-200 px-4 py-4 dark:border-default-100">
          <div className="flex h-9 w-9 3xl:h-10 3xl:w-10 items-center justify-center rounded-xl bg-primary/10">
            <Code2 className="h-5 w-5 3xl:h-6 3xl:w-6 text-primary" />
          </div>
          <div>
            <h1 className="text-sm 3xl:text-base font-bold tracking-tight">Snippet Studio</h1>
            <p className="text-[0.72rem] text-default-400">Web 伴侣端</p>
          </div>
        </div>

        {/* 新建按钮 */}
        <div className="p-3">
          <Button
            id="btn-new-snippet"
            color="primary"
            fullWidth
            startContent={<Plus className="h-4 w-4" />}
            onPress={startCreating}
          >
            新建片段
          </Button>
        </div>

        {/* 快捷筛选区 */}
        <nav className="flex flex-col gap-0.5 px-2">
          <button
            type="button"
            className={`flex items-center gap-2 rounded-lg px-3 py-2 text-left text-sm transition-colors cursor-pointer ${
              !selectedLanguage && !selectedFolder && !showStarredOnly
                ? 'bg-primary/10 text-primary font-medium'
                : 'text-default-600 hover:bg-default-100 dark:hover:bg-default-50/10'
            }`}
            onClick={() => {
              setSelectedLanguage(null);
              setSelectedFolder(null);
              if (showStarredOnly) toggleStarredOnly();
            }}
          >
            <Code2 className="h-4 w-4" />
            全部片段
            <Chip size="sm" variant="flat" className="ml-auto text-[0.72rem]">
              {totalCount}
            </Chip>
          </button>

          <button
            type="button"
            className={`flex items-center gap-2 rounded-lg px-3 py-2 text-left text-sm transition-colors cursor-pointer ${
              showStarredOnly
                ? 'bg-warning/10 text-warning font-medium'
                : 'text-default-600 hover:bg-default-100 dark:hover:bg-default-50/10'
            }`}
            onClick={toggleStarredOnly}
          >
            <Star className={`h-4 w-4 ${showStarredOnly ? 'fill-warning' : ''}`} />
            我的收藏
            <Chip size="sm" variant="flat" className="ml-auto text-[0.72rem]">
              {starredCount}
            </Chip>
          </button>
        </nav>

        {/* 文件夹列表 */}
        {folders.length > 0 && (
          <div className="mt-4 px-2">
            <p className="mb-1.5 px-3 text-[0.72rem] font-semibold uppercase tracking-wider text-default-400">
              文件夹
            </p>
            <div className="flex flex-col gap-0.5">
              {folders.map((folder) => (
                <button
                  key={folder}
                  type="button"
                  className={`flex items-center gap-2 rounded-lg px-3 py-1.5 text-left text-xs transition-colors cursor-pointer ${
                    selectedFolder === folder
                      ? 'bg-primary/10 text-primary font-medium'
                      : 'text-default-500 hover:bg-default-100 dark:hover:bg-default-50/10'
                  }`}
                  onClick={() => setSelectedFolder(selectedFolder === folder ? null : folder)}
                >
                  <FolderOpen className="h-3.5 w-3.5" />
                  <span className="truncate">{folder}</span>
                </button>
              ))}
            </div>
          </div>
        )}

        {/* 语言过滤 */}
        {languages.length > 0 && (
          <div className="mt-4 px-2 overflow-y-auto max-h-56">
            <p className="mb-1.5 px-3 text-[0.72rem] font-semibold uppercase tracking-wider text-default-400">
              语言
            </p>
            <div className="flex flex-col gap-0.5">
              {languages.map((lang) => (
                <button
                  key={lang}
                  type="button"
                  className={`flex items-center gap-2 rounded-lg px-3 py-1.5 text-left text-xs transition-colors cursor-pointer ${
                    selectedLanguage === lang
                      ? 'bg-primary/10 text-primary font-medium'
                      : 'text-default-500 hover:bg-default-100 dark:hover:bg-default-50/10'
                  }`}
                  onClick={() => setSelectedLanguage(selectedLanguage === lang ? null : lang)}
                >
                  <span
                    className="inline-block h-2.5 w-2.5 rounded-full shrink-0"
                    style={{ backgroundColor: getLanguageColor(lang) }}
                  />
                  <span className="truncate">{lang}</span>
                  <span className="ml-auto text-[0.72rem] text-default-400">
                    {snippets.filter((s) => s.language === lang).length}
                  </span>
                </button>
              ))}
            </div>
          </div>
        )}

        {/* 底部用户区域与双轨状态指示 */}
        <div className="mt-auto border-t border-default-200 p-3 dark:border-default-100">
          <div className="flex items-center justify-between">
            <button
              type="button"
              onClick={openSettingsModal}
              className="flex items-center gap-2 min-w-0 flex-1 p-1 rounded-xl hover:bg-default-100 dark:hover:bg-default-50/10 text-left transition-colors cursor-pointer group"
              title="打开设置与同步中心"
            >
              <div className="relative shrink-0">
                <Avatar src={avatarUrl} size="sm" name={username} />
                <span
                  className="absolute -bottom-0.5 -right-0.5 h-2.5 w-2.5 rounded-full bg-success ring-2 ring-content1"
                  title="云端 Git 仓库在线"
                />
              </div>
              <div className="min-w-0 flex-1">
                <div className="flex items-center gap-1.5">
                  <p className="text-xs font-semibold truncate group-hover:text-primary transition-colors">{username}</p>
                </div>
                <div className="flex items-center gap-1 text-[0.68rem] text-default-400 truncate">
                  <span className="truncate">{repoConfig?.owner}/{repoConfig?.repo}</span>
                  {localVaultFolderName && (
                    <span className="shrink-0 px-1 py-0.2 rounded bg-primary/10 text-primary font-mono text-[0.6rem]" title={`已挂载本地目录: ${localVaultFolderName}`}>
                      📁 {localVaultFolderName}
                    </span>
                  )}
                </div>
              </div>
            </button>
            <Dropdown>
              <DropdownTrigger>
                <Button isIconOnly variant="light" size="sm" aria-label="设置菜单">
                  <Settings className="h-4 w-4 text-default-400" />
                </Button>
              </DropdownTrigger>
              <DropdownMenu placement="top-end" aria-label="设置菜单">
                <DropdownItem
                  key="settings"
                  startContent={<Settings className="h-4 w-4 text-primary" />}
                  onPress={openSettingsModal}
                >
                  设置与同步中心
                </DropdownItem>
                <DropdownItem
                  key="logout"
                  startContent={<LogOut className="h-4 w-4 text-danger" />}
                  color="danger"
                  onPress={logout}
                >
                  退出登录
                </DropdownItem>
              </DropdownMenu>
            </Dropdown>
          </div>
        </div>
      </aside>

      {/* ── 右侧主工作区 ── */}
      <main className="flex flex-1 flex-col overflow-hidden">
        {/* 顶部搜索与多态操作栏 */}
        <header className="flex items-center justify-between border-b border-default-200 px-6 py-3 dark:border-default-100 shrink-0">
          <div className="flex items-center gap-3">
            <Input
              id="search-input"
              size="sm"
              placeholder="搜索片段标题、代码内容或标签..."
              value={searchQuery}
              onValueChange={setSearchQuery}
              startContent={<Search className="h-4 w-4 text-default-400" />}
              className="w-72 xl:w-84 2xl:w-96"
              isClearable
              onClear={() => setSearchQuery('')}
            />
            {/* 当前活跃过滤器标签 */}
            {selectedLanguage && (
              <Chip
                size="sm"
                variant="flat"
                color="primary"
                onClose={() => setSelectedLanguage(null)}
              >
                {selectedLanguage}
              </Chip>
            )}
            {selectedFolder && (
              <Chip
                size="sm"
                variant="flat"
                color="secondary"
                onClose={() => setSelectedFolder(null)}
              >
                📁 {selectedFolder}
              </Chip>
            )}
          </div>

          <div className="flex items-center gap-3">
            {/* 桌面端三态视图切换控制器 (Segmented Control) */}
            <div className="flex items-center rounded-xl bg-default-100 p-0.5 dark:bg-default-50/10">
              <button
                type="button"
                onClick={() => setViewMode('grid')}
                className={`flex items-center gap-1.5 rounded-lg px-2.5 py-1 text-xs font-medium transition-all cursor-pointer ${
                  viewMode === 'grid'
                    ? 'bg-background text-primary shadow-xs'
                    : 'text-default-500 hover:text-default-900 dark:hover:text-default-200'
                }`}
                title="网格卡片视图 (自适应黄金比例)"
              >
                <LayoutGrid className="h-3.5 w-3.5" />
                <span className="hidden md:inline">网格</span>
              </button>
              <button
                type="button"
                onClick={() => setViewMode('list')}
                className={`flex items-center gap-1.5 rounded-lg px-2.5 py-1 text-xs font-medium transition-all cursor-pointer ${
                  viewMode === 'list'
                    ? 'bg-background text-primary shadow-xs'
                    : 'text-default-500 hover:text-default-900 dark:hover:text-default-200'
                }`}
                title="超紧凑列表视图 (单行高密浏览)"
              >
                <List className="h-3.5 w-3.5" />
                <span className="hidden md:inline">列表</span>
              </button>
              <button
                type="button"
                onClick={() => setViewMode('split')}
                className={`flex items-center gap-1.5 rounded-lg px-2.5 py-1 text-xs font-medium transition-all cursor-pointer ${
                  viewMode === 'split'
                    ? 'bg-background text-primary shadow-xs'
                    : 'text-default-500 hover:text-default-900 dark:hover:text-default-200'
                }`}
                title="三栏分屏工作台 (左流 + 右侧即时编辑器)"
              >
                <Columns2 className="h-3.5 w-3.5" />
                <span className="hidden md:inline">分屏</span>
              </button>
            </div>

            <div className="h-4 w-px bg-default-200 dark:bg-default-100" />

            {/* 界面缩放与 4K 高分屏档位切换器 */}
            <Dropdown>
              <DropdownTrigger>
                <Button isIconOnly variant="light" size="sm" title="界面缩放与 4K 适配">
                  <ZoomIn className="h-4 w-4 text-default-400 hover:text-default-700 dark:hover:text-default-200" />
                </Button>
              </DropdownTrigger>
              <DropdownMenu placement="bottom-end" aria-label="界面缩放比例">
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
              </DropdownMenu>
            </Dropdown>

            <Tooltip content="从 GitHub 同步刷新">
              <Button
                isIconOnly
                variant="light"
                size="sm"
                onPress={loadSnippets}
                isLoading={isLoading}
              >
                <RefreshCw className={`h-4 w-4 ${isLoading ? 'animate-spin' : ''}`} />
              </Button>
            </Tooltip>

            <Tooltip content="设置与同步中心 (Git & 本地总线)">
              <Button
                id="btn-top-settings"
                isIconOnly
                variant="light"
                size="sm"
                onPress={openSettingsModal}
              >
                <Settings className="h-4 w-4 text-default-400 hover:text-default-700 dark:hover:text-default-200" />
              </Button>
            </Tooltip>

            <ThemeToggle />
          </div>
        </header>

        {/* 错误提示横幅 */}
        {error && (
          <div className="mx-6 mt-3 flex items-center justify-between rounded-lg bg-danger-50 px-4 py-2 text-xs text-danger dark:bg-danger-50/10">
            <span>{error}</span>
            <Button size="sm" variant="light" color="danger" onPress={clearError}>
              关闭
            </Button>
          </div>
        )}

        {/* ── 视图模式分发 ── */}
        {viewMode === 'split' ? (
          /* 阶段 2 核心：三栏分屏即时工作台模式 */
          <div className="flex flex-1 overflow-hidden">
            {/* 中栏：片段紧凑流 */}
            <section className="w-80 xl:w-96 2xl:w-[26rem] 3xl:w-[29rem] shrink-0 border-r border-default-200 dark:border-default-100 flex flex-col h-full overflow-hidden bg-content1/30">
              <div className="flex items-center justify-between px-4 py-2.5 border-b border-default-200/60 dark:border-default-100/60 text-xs text-default-400 select-none">
                <span className="font-semibold text-default-600 dark:text-default-300">代码片段流</span>
                <span>{snippets.length} 个项目</span>
              </div>
              <div className="flex-1 overflow-y-auto p-3">
                <SnippetList />
              </div>
            </section>

            {/* 右栏：即时 Monaco Editor 或空态引导 */}
            <section className="flex-1 h-full overflow-hidden flex flex-col bg-background">
              {selectedSnippet || isCreating ? (
                <SnippetEditor isInline={true} />
              ) : (
                /* 优雅的空选中引导界面 */
                <div className="flex h-full flex-col items-center justify-center p-8 text-center select-none">
                  <div className="relative mb-6 flex h-20 w-20 items-center justify-center rounded-3xl bg-primary/10 ring-1 ring-primary/20 shadow-xl">
                    <Terminal className="h-10 w-10 text-primary" />
                    <span className="absolute -top-1 -right-1 flex h-4 w-4">
                      <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-primary/40 opacity-75" />
                      <span className="relative inline-flex rounded-full h-4 w-4 bg-primary/80" />
                    </span>
                  </div>

                  <h3 className="text-base font-bold text-slate-800 dark:text-slate-100">
                    即时分屏工作台
                  </h3>
                  <p className="mt-2 max-w-sm text-xs leading-relaxed text-default-400">
                    在左侧列表中点击任意代码片段，即可在此无缝查阅、修改并同步至 GitHub 仓库；或立即开启一段新代码。
                  </p>

                  <div className="mt-6 flex items-center gap-3">
                    <Button
                      color="primary"
                      size="sm"
                      startContent={<Plus className="h-4 w-4" />}
                      onPress={startCreating}
                    >
                      新建片段
                    </Button>
                  </div>

                  <div className="mt-10 flex items-center gap-4 text-[0.72rem] text-default-400 font-mono">
                    <span className="flex items-center gap-1.5">
                      <kbd className="rounded border border-default-200 bg-default-100 px-1.5 py-0.5 text-[0.68rem] dark:border-default-100 dark:bg-default-50/10">Ctrl + S</kbd>
                      保存更新
                    </span>
                    <span>·</span>
                    <span className="flex items-center gap-1.5">
                      <kbd className="rounded border border-default-200 bg-default-100 px-1.5 py-0.5 text-[0.68rem] dark:border-default-100 dark:bg-default-50/10">Esc</kbd>
                      关闭工作台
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
    </div>
  );
}
