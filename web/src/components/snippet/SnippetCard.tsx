/**
 * ========================================
 * 精致微拟态代码片段卡片组件 (SnippetCard)
 * 具备 macOS 终端视窗顶栏、行号指示、顶光晶体双层边框与悬浮一键复制
 * 全面支持 2K/4K 超高清视口相对字号流式缩放
 * ========================================
 */

import React, { useState } from 'react';
import { Star, Clock, Copy, Check, FolderOpen } from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import { getLanguageColor } from '@/utils/language';
import type { Snippet } from '@/types/snippet';

interface SnippetCardProps {
  snippet: Snippet;
  isSelected?: boolean;
}

export default function SnippetCard({ snippet, isSelected = false }: SnippetCardProps) {
  const selectSnippet = useAppStore((s) => s.selectSnippet);
  const toggleStar = useAppStore((s) => s.toggleStar);
  const [copied, setCopied] = useState(false);

  /** 格式化时间为相对时间 */
  const formatTime = (ts: number) => {
    const diff = Date.now() - ts;
    const minutes = Math.floor(diff / 60000);
    if (minutes < 1) return '刚刚';
    if (minutes < 60) return `${minutes}m 前`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `${hours}h 前`;
    const days = Math.floor(hours / 24);
    if (days < 30) return `${days}d 前`;
    return new Date(ts).toLocaleDateString('zh-CN');
  };

  /** 处理一键复制代码 */
  const handleCopy = (e: React.MouseEvent) => {
    e.stopPropagation();
    navigator.clipboard.writeText(snippet.content);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  // 截取前 4 行代码用于精致微视窗展示
  const lines = snippet.content.split('\n').slice(0, 4);
  const totalLineCount = snippet.content.split('\n').length;
  const langColor = getLanguageColor(snippet.language);

  return (
    <div
      onClick={() => selectSnippet(snippet)}
      className={`
        group relative flex flex-col justify-between rounded-2xl border cursor-pointer select-none
        apple-card apple-press apple-specular-edge
        ${
          isSelected
            ? 'bg-blue-500/8 dark:bg-blue-950/30 border-blue-500/80 shadow-md ring-1 ring-blue-500/40 shadow-[0_8px_28px_-6px_rgba(59,130,246,0.28)]'
            : 'bg-white/95 dark:bg-slate-900/75 border-slate-200/90 dark:border-white/10 shadow-xs hover:border-blue-500/50'
        }
      `}
    >
      <div className="p-4.5">
        {/* 顶部标题与快捷操作 */}
        <div className="mb-3 flex items-start justify-between gap-2">
          <div className="min-w-0 flex-1">
            <h3 className="truncate text-[0.92rem] font-bold text-slate-900 dark:text-slate-100 group-hover:text-blue-500 dark:group-hover:text-blue-400 transition-colors tracking-display">
              {snippet.title}
            </h3>
            {snippet.folderPath && (
              <span className="inline-flex items-center gap-1 text-[0.72rem] text-slate-400 dark:text-slate-500 mt-0.5 tracking-micro">
                <FolderOpen className="h-3 w-3 shrink-0" />
                <span className="truncate">{snippet.folderPath}</span>
              </span>
            )}
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            {/* 一键快捷复制按钮 */}
            <button
              type="button"
              onClick={handleCopy}
              className={`
                apple-press-sm p-1.5 rounded-lg border cursor-pointer
                ${
                  copied
                    ? 'bg-emerald-500/20 border-emerald-500 text-emerald-500 dark:text-emerald-400'
                    : 'opacity-0 group-hover:opacity-100 bg-slate-100 dark:bg-slate-800/80 border-slate-200 dark:border-slate-700/80 text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-100'
                }
              `}
              title="复制全部代码"
            >
              {copied ? <Check className="h-3.5 w-3.5" /> : <Copy className="h-3.5 w-3.5" />}
            </button>

            {/* 收藏星标按钮 */}
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                toggleStar(snippet);
              }}
              className="apple-press-sm p-1 rounded-lg hover:bg-amber-50 dark:hover:bg-amber-950/30 text-slate-300 dark:text-slate-600 cursor-pointer"
              title={snippet.starred ? '取消收藏' : '收藏'}
            >
              <Star
                className={`h-4.5 w-4.5 transition-all duration-200 ${
                  snippet.starred
                    ? 'fill-amber-400 text-amber-400 scale-110 drop-shadow-[0_0_10px_rgba(251,191,36,0.6)]'
                    : 'hover:text-amber-400'
                }`}
              />
            </button>
          </div>
        </div>

        {/* 拟物终端微视窗代码框 */}
        <div className="mb-3.5 overflow-hidden rounded-xl border border-slate-200/80 dark:border-slate-800/80 bg-slate-50/90 dark:bg-black/60 shadow-inner">
          {/* macOS 风格视窗微顶栏 */}
          <div className="flex items-center justify-between border-b border-slate-200/60 dark:border-slate-800/60 px-3.5 py-1.5 bg-slate-100/70 dark:bg-slate-900/60 select-none">
            {/* 三色晶体微点 */}
            <div className="flex items-center gap-1.5">
              <span className="h-2 w-2 rounded-full bg-rose-500/80" />
              <span className="h-2 w-2 rounded-full bg-amber-500/80" />
              <span className="h-2 w-2 rounded-full bg-emerald-500/80" />
            </div>

            {/* 语言与行数微标（双层发光胶囊） */}
            <div className="flex items-center gap-2 text-[0.7rem] text-slate-400 dark:text-slate-400 font-mono">
              <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-slate-200/60 dark:bg-slate-800/80 ring-1 ring-black/5 dark:ring-white/10 font-medium">
                <span
                  className="inline-block h-2 w-2 rounded-full"
                  style={{
                    backgroundColor: langColor,
                    boxShadow: `0 0 6px ${langColor}`
                  }}
                />
                <span>{snippet.language}</span>
              </span>
              <span className="font-tabular">{totalLineCount} 行</span>
            </div>
          </div>

          {/* 代码预览内容（带精美行号） */}
          <div className="p-3 font-mono text-[0.78rem] leading-relaxed text-slate-700 dark:text-slate-300 overflow-hidden">
            {lines.length > 0 ? (
              lines.map((line, idx) => (
                <div key={idx} className="flex gap-2.5">
                  <span className="w-5 shrink-0 select-none text-right text-[0.7rem] font-tabular text-slate-400/60 dark:text-slate-600">
                    {idx + 1}
                  </span>
                  <span className="truncate flex-1 text-slate-800 dark:text-slate-300">
                    {line || ' '}
                  </span>
                </div>
              ))
            ) : (
              <span className="text-slate-400 italic">// 空代码片段</span>
            )}
          </div>
        </div>

        {/* 标签栏（若存在） */}
        {(() => {
          const tagList: string[] = Array.isArray(snippet.tags)
            ? (snippet.tags as string[])
            : typeof snippet.tags === 'string'
            ? (snippet.tags as string).split(',').map((t) => t.trim()).filter(Boolean)
            : [];
          return tagList.length > 0 ? (
            <div className="mb-3 flex flex-wrap gap-1.5">
              {tagList.slice(0, 3).map((tag: string) => (
                <span
                  key={tag}
                  className="inline-flex items-center rounded-lg bg-slate-100 dark:bg-slate-800/80 px-2 py-0.5 text-[0.7rem] font-medium text-slate-600 dark:text-slate-400 border border-slate-200/50 dark:border-slate-700/50 tracking-micro"
                >
                  #{tag}
                </span>
              ))}
            </div>
          ) : null;
        })()}
      </div>

      {/* 底部元信息栏 */}
      <div className="flex items-center justify-between border-t border-slate-100 dark:border-slate-800/60 px-4.5 py-2.5 text-[0.75rem] text-slate-400 dark:text-slate-500">
        <span className="font-semibold text-slate-500 dark:text-slate-400 tracking-micro uppercase text-[0.68rem]">
          {snippet.language}
        </span>
        <div className="flex items-center gap-1.5 font-tabular text-[0.72rem]">
          <Clock className="h-3.5 w-3.5" />
          <span>{formatTime(snippet.updatedAt)}</span>
        </div>
      </div>
    </div>
  );
}
