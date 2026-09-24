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
        group relative flex flex-col justify-between rounded-2xl cursor-pointer select-none
        crystal-card crystal-press
        ${
          isSelected
            ? 'crystal-card-selected ring-1 ring-blue-500/50'
            : ''
        }
      `}
    >
      <div className="p-4.5">
        {/* 顶部标题与快捷操作工具栏 */}
        <div className="mb-3 flex items-start justify-between gap-2">
          <div className="min-w-0 flex-1">
            <h3 className="truncate text-[0.92rem] font-bold text-slate-900 dark:text-slate-100 group-hover:text-blue-500 dark:group-hover:text-blue-400 transition-colors tracking-display">
              {snippet.title}
            </h3>
            {snippet.folderPath && (
              <span className="inline-flex items-center gap-1.5 text-[0.72rem] text-slate-600 dark:text-slate-400 mt-1 tracking-micro font-medium">
                <FolderOpen className="h-3 w-3 shrink-0 text-slate-500" />
                <span className="truncate">{snippet.folderPath}</span>
              </span>
            )}
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            {/* 一键快捷复制按钮（微透晶体药丸） */}
            <button
              type="button"
              onClick={handleCopy}
              className={`
                crystal-press p-1.5 rounded-lg border transition-all duration-200 cursor-pointer
                ${
                  copied
                    ? 'bg-emerald-500/20 border-emerald-500/60 text-emerald-600 dark:text-emerald-400 shadow-[0_0_12px_rgba(52,211,153,0.4)]'
                    : 'opacity-0 group-hover:opacity-100 bg-slate-200/80 dark:bg-white/[0.08] border-slate-300 dark:border-white/10 text-slate-600 hover:text-slate-900 dark:text-slate-300 dark:hover:text-white hover:bg-blue-500/10 hover:border-blue-500/30'
                }
              `}
              title="复制全部代码"
            >
              {copied ? <Check className="h-3.5 w-3.5 text-emerald-600 dark:text-emerald-400" /> : <Copy className="h-3.5 w-3.5" />}
            </button>

            {/* 收藏星标按钮（带微光流转） */}
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                toggleStar(snippet);
              }}
              className="crystal-press p-1.5 rounded-lg hover:bg-amber-500/10 text-slate-400 hover:text-amber-500 dark:text-slate-500 dark:hover:text-amber-400 cursor-pointer transition-colors"
              title={snippet.starred ? '取消收藏' : '收藏'}
            >
              <Star
                className={`h-4.5 w-4.5 transition-all duration-200 ${
                  snippet.starred
                    ? 'fill-amber-400 text-amber-500 scale-110 drop-shadow-[0_0_12px_rgba(251,191,36,0.65)]'
                    : 'hover:text-amber-500'
                }`}
              />
            </button>
          </div>
        </div>

        {/* 拟物终端微视窗代码框（OLED 纯黑内凹槽 + 顶栏宝石圆点） */}
        <div className="crystal-terminal mb-3.5 overflow-hidden">
          {/* macOS 风格视窗微顶栏 */}
          <div className="flex items-center justify-between border-b border-slate-200/60 dark:border-white/6 px-3.5 py-1.5 bg-slate-100/70 dark:bg-white/[0.02] select-none">
            {/* 三色晶莹微宝石圆点 */}
            <div className="flex items-center gap-1.5">
              <span className="mac-dot mac-dot-close" />
              <span className="mac-dot mac-dot-min" />
              <span className="mac-dot mac-dot-max" />
            </div>

            {/* 语言与行数微标（晶体发光胶囊） */}
            <div className="flex items-center gap-2 text-[0.72rem] text-slate-600 dark:text-slate-400 font-mono">
              <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full bg-slate-200/70 dark:bg-white/[0.06] border border-black/5 dark:border-white/10 font-medium">
                <span
                  className="gemstone-glow inline-block h-2 w-2 rounded-full"
                  style={{
                    backgroundColor: langColor,
                    color: langColor
                  }}
                />
                <span className="text-slate-800 dark:text-slate-200 font-bold">{snippet.language}</span>
              </span>
              <span className="font-tabular font-medium text-slate-600 dark:text-slate-400">{totalLineCount} 行</span>
            </div>
          </div>

          {/* 代码预览内容（带精美渐变虚化行号） */}
          <div className="p-3 font-mono text-[0.78rem] leading-relaxed text-slate-800 dark:text-slate-300 overflow-hidden">
            {lines.length > 0 ? (
              lines.map((line, idx) => (
                <div key={idx} className="flex gap-2.5">
                  <span className="w-5 shrink-0 select-none text-right text-[0.7rem] font-tabular text-slate-400 dark:text-slate-600">
                    {idx + 1}
                  </span>
                  <span className="truncate flex-1 text-slate-800 dark:text-slate-200 font-medium">
                    {line || ' '}
                  </span>
                </div>
              ))
            ) : (
              <span className="text-slate-400/80 dark:text-slate-500 italic">// 空代码片段</span>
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
                  className="inline-flex items-center rounded-md bg-slate-200/60 dark:bg-white/[0.04] px-2 py-0.5 text-[0.7rem] font-medium text-slate-700 dark:text-slate-300 border border-slate-300/60 dark:border-white/8 tracking-micro"
                >
                  #{tag}
                </span>
              ))}
            </div>
          ) : null;
        })()}
      </div>

      {/* 底部元信息栏（微晶体双层边框分隔） */}
      <div className="flex items-center justify-between border-t border-slate-200/60 dark:border-white/6 px-4.5 py-2.5 text-[0.75rem] text-slate-600 dark:text-slate-400">
        <span className="font-bold text-slate-700 dark:text-slate-300 tracking-micro uppercase text-[0.68rem]">
          {snippet.language}
        </span>
        <div className="flex items-center gap-1.5 font-tabular text-[0.72rem] font-medium text-slate-600 dark:text-slate-400">
          <Clock className="h-3.5 w-3.5 text-slate-500" />
          <span>{formatTime(snippet.updatedAt)}</span>
        </div>
      </div>
    </div>
  );
}
