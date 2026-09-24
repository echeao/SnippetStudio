/**
 * ========================================
 * 片段卡片组件
 * 以卡片形式展示单个代码片段的概要信息
 * ========================================
 */

import { Card, Chip } from '@/components/ui';
import { Star, Clock, Code2 } from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import { getLanguageColor } from '@/utils/language';

interface SnippetCardProps {
  snippet: import('@/types/snippet').Snippet;
}

export default function SnippetCard({ snippet }: SnippetCardProps) {
  const selectSnippet = useAppStore((s) => s.selectSnippet);
  const toggleStar = useAppStore((s) => s.toggleStar);

  /** 格式化时间为相对时间 */
  const formatTime = (ts: number) => {
    const diff = Date.now() - ts;
    const minutes = Math.floor(diff / 60000);
    if (minutes < 1) return '刚刚';
    if (minutes < 60) return `${minutes} 分钟前`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `${hours} 小时前`;
    const days = Math.floor(hours / 24);
    if (days < 30) return `${days} 天前`;
    return new Date(ts).toLocaleDateString('zh-CN');
  };

  /** 截取代码预览（前 4 行） */
  const codePreview = snippet.content
    .split('\n')
    .slice(0, 4)
    .join('\n');

  const langColor = getLanguageColor(snippet.language);

  return (
    <Card
      isPressable
      className="snippet-card-glow group relative overflow-hidden border border-default-200 transition-all duration-200 hover:border-primary/30 hover:shadow-md dark:border-default-100"
      onPress={() => selectSnippet(snippet)}
    >
      <div className="p-4">
        {/* 标题行 */}
        <div className="mb-2 flex items-start justify-between gap-2">
          <h3 className="line-clamp-1 text-sm font-semibold text-foreground group-hover:text-primary transition-colors">
            {snippet.title}
          </h3>
          <button
            className="shrink-0 rounded-full p-1 transition-colors hover:bg-warning-100 dark:hover:bg-warning-100/10"
            onClick={(e) => {
              e.stopPropagation();
              toggleStar(snippet);
            }}
            aria-label={snippet.starred ? '取消收藏' : '收藏'}
          >
            <Star
              className={`h-4 w-4 transition-all ${
                snippet.starred
                  ? 'fill-warning text-warning scale-110'
                  : 'text-default-300 hover:text-warning'
              }`}
            />
          </button>
        </div>

        {/* 代码预览 */}
        <div className="mb-3 overflow-hidden rounded-lg bg-default-100 p-2.5 dark:bg-default-50">
          <pre className="line-clamp-4 text-[11px] leading-relaxed text-default-600 dark:text-default-400" style={{ fontFamily: 'var(--font-mono)' }}>
            {codePreview || '// 空内容'}
          </pre>
        </div>

        {/* 底部元信息 */}
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Chip
              size="sm"
              variant="flat"
              startContent={
                <span
                  className="ml-1 inline-block h-2 w-2 rounded-full"
                  style={{ backgroundColor: langColor }}
                />
              }
              className="text-[10px]"
            >
              {snippet.language}
            </Chip>
            {snippet.folderPath && (
              <Chip size="sm" variant="flat" className="text-[10px] text-default-500">
                📁 {snippet.folderPath}
              </Chip>
            )}
          </div>
          <div className="flex items-center gap-1 text-[10px] text-default-400">
            <Clock className="h-3 w-3" />
            <span>{formatTime(snippet.updatedAt)}</span>
          </div>
        </div>

        {/* 标签 */}
        {snippet.tags && (
          <div className="mt-2 flex flex-wrap gap-1">
            {snippet.tags.split(',').filter(Boolean).slice(0, 3).map((tag) => (
              <Chip key={tag} size="sm" variant="dot" className="text-[10px]">
                {tag.trim()}
              </Chip>
            ))}
          </div>
        )}
      </div>
    </Card>
  );
}
