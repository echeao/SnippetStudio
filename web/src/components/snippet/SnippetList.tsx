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
  return (
    <div className={`flex flex-col gap-2 ${viewMode === 'list' ? 'max-w-[1400px]' : ''}`}>
      {filteredSnippets.map((snippet) => (
        <SnippetDenseRow
          key={snippet.path || snippet.title}
          snippet={snippet}
          isSelected={selectedSnippet?.path === snippet.path}
          compact={viewMode === 'split'}
        />
      ))}
    </div>
  );
}
