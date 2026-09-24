/**
 * ========================================
 * 主应用布局
 * 侧边栏 + 内容区双栏结构
 * ========================================
 */

import { useMemo } from 'react';
import {
  Button, Input, Chip, Avatar, Tooltip,
  Dropdown, DropdownTrigger, DropdownMenu, DropdownItem,
} from '@/components/ui';
import {
  Plus, Search, Star, LayoutGrid, List, RefreshCw,
  LogOut, Settings, FolderOpen, Code2, Filter,
} from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import { getLanguageColor } from '@/utils/language';
import ThemeToggle from '@/components/common/ThemeToggle';
import SnippetList from '@/components/snippet/SnippetList';
import SnippetEditor from '@/components/snippet/SnippetEditor';

export default function AppLayout() {
  const isEditorOpen = useAppStore((s) => s.isEditorOpen);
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
  const toggleViewMode = useAppStore((s) => s.toggleViewMode);
  const startCreating = useAppStore((s) => s.startCreating);
  const loadSnippets = useAppStore((s) => s.loadSnippets);
  const logout = useAppStore((s) => s.logout);
  const clearError = useAppStore((s) => s.clearError);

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

  // 编辑器全屏展开时
  if (isEditorOpen) {
    return (
      <div className="flex h-screen flex-col bg-background">
        <SnippetEditor />
      </div>
    );
  }

  return (
    <div className="flex h-screen bg-background">
      {/* ── 左侧边栏 ── */}
      <aside className="flex w-64 shrink-0 flex-col border-r border-default-200 bg-content1 dark:border-default-100">
        {/* 品牌区域 */}
        <div className="flex items-center gap-3 border-b border-default-200 px-4 py-4 dark:border-default-100">
          <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-primary/10">
            <Code2 className="h-5 w-5 text-primary" />
          </div>
          <div>
            <h1 className="text-sm font-bold tracking-tight">Snippet Studio</h1>
            <p className="text-[10px] text-default-400">Web 伴侣端</p>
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
            className={`flex items-center gap-2 rounded-lg px-3 py-2 text-left text-sm transition-colors ${
              !selectedLanguage && !selectedFolder && !showStarredOnly
                ? 'bg-primary/10 text-primary font-medium'
                : 'text-default-600 hover:bg-default-100'
            }`}
            onClick={() => {
              setSelectedLanguage(null);
              setSelectedFolder(null);
              if (showStarredOnly) toggleStarredOnly();
            }}
          >
            <Code2 className="h-4 w-4" />
            全部片段
            <Chip size="sm" variant="flat" className="ml-auto text-[10px]">
              {totalCount}
            </Chip>
          </button>

          <button
            className={`flex items-center gap-2 rounded-lg px-3 py-2 text-left text-sm transition-colors ${
              showStarredOnly
                ? 'bg-warning/10 text-warning font-medium'
                : 'text-default-600 hover:bg-default-100'
            }`}
            onClick={toggleStarredOnly}
          >
            <Star className={`h-4 w-4 ${showStarredOnly ? 'fill-warning' : ''}`} />
            我的收藏
            <Chip size="sm" variant="flat" className="ml-auto text-[10px]">
              {starredCount}
            </Chip>
          </button>
        </nav>

        {/* 文件夹列表 */}
        {folders.length > 0 && (
          <div className="mt-4 px-2">
            <p className="mb-1.5 px-3 text-[10px] font-semibold uppercase tracking-wider text-default-400">
              文件夹
            </p>
            <div className="flex flex-col gap-0.5">
              {folders.map((folder) => (
                <button
                  key={folder}
                  className={`flex items-center gap-2 rounded-lg px-3 py-1.5 text-left text-xs transition-colors ${
                    selectedFolder === folder
                      ? 'bg-primary/10 text-primary font-medium'
                      : 'text-default-500 hover:bg-default-100'
                  }`}
                  onClick={() => setSelectedFolder(selectedFolder === folder ? null : folder)}
                >
                  <FolderOpen className="h-3.5 w-3.5" />
                  {folder}
                </button>
              ))}
            </div>
          </div>
        )}

        {/* 语言过滤 */}
        {languages.length > 0 && (
          <div className="mt-4 px-2">
            <p className="mb-1.5 px-3 text-[10px] font-semibold uppercase tracking-wider text-default-400">
              语言
            </p>
            <div className="flex flex-col gap-0.5">
              {languages.map((lang) => (
                <button
                  key={lang}
                  className={`flex items-center gap-2 rounded-lg px-3 py-1.5 text-left text-xs transition-colors ${
                    selectedLanguage === lang
                      ? 'bg-primary/10 text-primary font-medium'
                      : 'text-default-500 hover:bg-default-100'
                  }`}
                  onClick={() => setSelectedLanguage(selectedLanguage === lang ? null : lang)}
                >
                  <span
                    className="inline-block h-2.5 w-2.5 rounded-full"
                    style={{ backgroundColor: getLanguageColor(lang) }}
                  />
                  {lang}
                  <span className="ml-auto text-[10px] text-default-400">
                    {snippets.filter((s) => s.language === lang).length}
                  </span>
                </button>
              ))}
            </div>
          </div>
        )}

        {/* 底部用户区域 */}
        <div className="mt-auto border-t border-default-200 p-3 dark:border-default-100">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <Avatar src={avatarUrl} size="sm" name={username} />
              <div>
                <p className="text-xs font-medium">{username}</p>
                <p className="text-[10px] text-default-400">
                  {repoConfig?.owner}/{repoConfig?.repo}
                </p>
              </div>
            </div>
            <Dropdown>
              <DropdownTrigger>
                <Button isIconOnly variant="light" size="sm">
                  <Settings className="h-4 w-4 text-default-400" />
                </Button>
              </DropdownTrigger>
              <DropdownMenu aria-label="设置菜单">
                <DropdownItem
                  key="logout"
                  startContent={<LogOut className="h-4 w-4" />}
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

      {/* ── 右侧内容区 ── */}
      <main className="flex flex-1 flex-col overflow-hidden">
        {/* 顶部搜索与操作栏 */}
        <header className="flex items-center justify-between border-b border-default-200 px-6 py-3 dark:border-default-100">
          <div className="flex items-center gap-3">
            <Input
              id="search-input"
              size="sm"
              placeholder="搜索片段标题、内容或标签..."
              value={searchQuery}
              onValueChange={setSearchQuery}
              startContent={<Search className="h-4 w-4 text-default-400" />}
              className="w-72"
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

          <div className="flex items-center gap-1">
            <Tooltip content="刷新">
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
            <Tooltip content={viewMode === 'grid' ? '列表视图' : '网格视图'}>
              <Button isIconOnly variant="light" size="sm" onPress={toggleViewMode}>
                {viewMode === 'grid' ? <List className="h-4 w-4" /> : <LayoutGrid className="h-4 w-4" />}
              </Button>
            </Tooltip>
            <ThemeToggle />
          </div>
        </header>

        {/* 错误提示 */}
        {error && (
          <div className="mx-6 mt-3 flex items-center justify-between rounded-lg bg-danger-50 px-4 py-2 text-xs text-danger dark:bg-danger-50/10">
            <span>{error}</span>
            <Button size="sm" variant="light" color="danger" onPress={clearError}>
              关闭
            </Button>
          </div>
        )}

        {/* 片段列表区域 */}
        <div className="flex-1 overflow-y-auto p-6">
          <SnippetList />
        </div>
      </main>
    </div>
  );
}
