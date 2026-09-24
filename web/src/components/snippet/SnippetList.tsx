/**
 * ========================================
 * 片段列表组件
 * 支持黄金网格 / 超紧凑单行 / 分屏列表三种视图
 * ========================================
 */

import { useMemo } from 'react';
import { Spinner } from '@/components/ui';
import { Inbox } from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import SnippetCard from './SnippetCard';
import SnippetDenseRow from './SnippetDenseRow';

export default function SnippetList() {
  const snippets = useAppStore((s) => s.snippets);
  const selectedSnippet = useAppStore((s) => s.selectedSnippet);
  const isLoading = useAppStore((s) => s.isLoading);
  const searchQuery = useAppStore((s) => s.searchQuery);
  const selectedLanguage = useAppStore((s) => s.selectedLanguage);
  const selectedFolder = useAppStore((s) => s.selectedFolder);
  const showStarredOnly = useAppStore((s) => s.showStarredOnly);
  const viewMode = useAppStore((s) => s.viewMode);

  /** 根据当前过滤条件筛选片段列表 */
  const filteredSnippets = useMemo(() => {
    let result = [...snippets];

    // 搜索关键词过滤（标题、内容、标签）
    if (searchQuery.trim()) {
      const q = searchQuery.toLowerCase();
      result = result.filter(
        (s) =>
          s.title.toLowerCase().includes(q) ||
          s.content.toLowerCase().includes(q) ||
          (typeof s.tags === 'string' && s.tags.toLowerCase().includes(q)) ||
          (Array.isArray(s.tags) && (s.tags as string[]).some((t) => String(t).toLowerCase().includes(q)))
      );
    }

    // 语言过滤
    if (selectedLanguage) {
      result = result.filter((s) => s.language === selectedLanguage);
    }

    // 文件夹过滤
    if (selectedFolder !== null) {
      result = result.filter((s) => s.folderPath === selectedFolder);
    }

    // 仅收藏过滤
    if (showStarredOnly) {
      result = result.filter((s) => s.starred);
    }

    return result;
  }, [snippets, searchQuery, selectedLanguage, selectedFolder, showStarredOnly]);

  // 加载状态
  if (isLoading) {
    return (
      <div className="flex h-64 items-center justify-center">
        <Spinner size="lg" label="正在从 GitHub 拉取代码片段..." />
      </div>
    );
  }

  // 空状态
  if (filteredSnippets.length === 0) {
    return (
      <div className="flex h-64 flex-col items-center justify-center gap-3 text-default-400">
        <Inbox className="h-12 w-12" />
        <p className="text-sm">
          {snippets.length === 0
            ? '仓库中暂无代码片段'
            : '没有匹配的代码片段'}
        </p>
        <p className="text-xs">
          {snippets.length === 0
            ? '点击左上角 ＋ 创建你的第一个片段'
            : '尝试调整搜索条件或清除过滤器'}
        </p>
      </div>
    );
  }

  // 1. 网格视图：黄金自适应网格 auto-fill, minmax(21.5rem, 1fr)，随 4K 根字号等比扩展
  if (viewMode === 'grid') {
    return (
      <div className="grid grid-cols-[repeat(auto-fill,minmax(21.5rem,1fr))] gap-5 max-w-[2600px]">
        {filteredSnippets.map((snippet) => (
          <SnippetCard
            key={snippet.path || snippet.title}
            snippet={snippet}
            isSelected={selectedSnippet?.path === snippet.path}
          />
        ))}
      </div>
    );
  }

  // 2. 紧凑单行行视图 (List) 或 分屏工作台列表流 (Split)
  if (viewMode === 'list') {
    return (
      <div className="w-full max-w-5xl mx-auto flex flex-col gap-1.5 pb-8">
        {/* 轻量表头提示，建立严密视觉列对齐 */}
        <div className="flex items-center justify-between px-4 py-1.5 text-[0.7rem] font-medium text-slate-400 dark:text-slate-500 uppercase tracking-wider select-none border-b border-slate-200/50 dark:border-white/5 mb-1">
          <div className="flex items-center gap-6">
            <span className="w-4" />
            <span>代码片段 / 归属</span>
          </div>
          <div className="flex items-center gap-4">
            <span className="w-14 text-right">规模</span>
            <span className="w-20 text-right">更新时间</span>
            <span className="w-8" />
          </div>
        </div>

        {filteredSnippets.map((snippet) => (
          <SnippetDenseRow
            key={snippet.path || snippet.title}
            snippet={snippet}
            isSelected={selectedSnippet?.path === snippet.path}
            compact={false}
          />
        ))}
      </div>
    );
  }

  // 3. 分屏即时工作台列表流 (Split)
  return (
    <div className="flex flex-col gap-1.5">
      {filteredSnippets.map((snippet) => (
        <SnippetDenseRow
          key={snippet.path || snippet.title}
          snippet={snippet}
          isSelected={selectedSnippet?.path === snippet.path}
          compact={true}
        />
      ))}
    </div>
  );
}
