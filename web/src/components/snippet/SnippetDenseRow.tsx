/**
 * ========================================
 * 紧凑代码片段行组件 (SnippetDenseRow)
 * 专为高密度查阅、超宽屏桌面与三栏分屏工作台打造
 * 支持单行全宽模式与分屏流式紧凑双行模式 (compact)
 * 全面支持 2K/4K 超高清视口流体缩放
 * ========================================
 */

import React, { useState } from 'react';
import { Star, Copy, Check, Clock, FolderOpen } from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import { getLanguageColor } from '@/utils/language';
import type { Snippet } from '@/types/snippet';

interface SnippetDenseRowProps {
  snippet: Snippet;
  isSelected?: boolean;
  /** 是否启用分屏侧栏紧凑模式 */
  compact?: boolean;
}

export default function SnippetDenseRow({
  snippet,
  isSelected = false,
  compact = false,
}: SnippetDenseRowProps) {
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

  /** 处理一键复制 */
  const handleCopy = (e: React.MouseEvent) => {
    e.stopPropagation();
    navigator.clipboard.writeText(snippet.content);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  const lineCount = snippet.content ? snippet.content.split('\n').length : 0;
  const langColor = getLanguageColor(snippet.language);

  // ── 模式 1：分屏中栏紧凑双行卡片模式 (Compact) ──
  if (compact) {
    return (
      <div
        onClick={() => selectSnippet(snippet)}
        className={`
          group relative flex flex-col gap-1.5 p-3 rounded-2xl border cursor-pointer select-none
          apple-press apple-specular-edge
          ${
            isSelected
              ? 'bg-blue-500/12 dark:bg-blue-950/30 border-blue-500/80 shadow-[0_4px_20px_-4px_rgba(59,130,246,0.32)] ring-1 ring-blue-500/40'
              : 'bg-white/85 dark:bg-slate-900/60 border-slate-200/90 dark:border-slate-800/80 hover:bg-slate-50 dark:hover:bg-slate-800/70 hover:border-slate-300 dark:hover:border-slate-700'
          }
        `}
      >
        {/* 左侧垂直状态指示线（仅在选中时显现） */}
        {isSelected && (
          <span className="absolute left-1 top-2.5 bottom-2.5 w-1 rounded-full bg-blue-500 shadow-[0_0_8px_rgba(59,130,246,0.8)]" />
        )}

        {/* 第一行：星标 + 语言发光点 + 标题 + 时间/复制 */}
        <div className="flex items-center justify-between gap-2 min-w-0 pl-1">
          <div className="flex items-center gap-2 min-w-0 flex-1">
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                toggleStar(snippet);
              }}
              className="apple-press-sm shrink-0 text-slate-300 hover:text-amber-400 dark:text-slate-600 dark:hover:text-amber-400 transition-colors"
              title={snippet.starred ? '取消收藏' : '收藏'}
            >
              <Star
                className={`h-4 w-4 transition-all ${
                  snippet.starred ? 'fill-amber-400 text-amber-400 scale-110 drop-shadow-[0_0_6px_rgba(251,191,36,0.6)]' : ''
                }`}
              />
            </button>

            <span
              className="inline-block h-2 w-2 rounded-full shrink-0 shadow-xs"
              style={{
                backgroundColor: langColor,
                boxShadow: `0 0 6px ${langColor}`
              }}
              title={snippet.language}
            />

            <span className="text-[0.82rem] font-bold text-slate-900 dark:text-slate-100 truncate group-hover:text-blue-500 transition-colors tracking-display">
              {snippet.title}
            </span>
          </div>

          <div className="flex items-center gap-1.5 shrink-0 font-tabular text-[0.7rem] text-slate-400 dark:text-slate-500">
            <button
              type="button"
              onClick={handleCopy}
              className={`
                apple-press-sm p-1.5 rounded-lg border cursor-pointer
                ${
                  copied
                    ? 'bg-emerald-500/20 border-emerald-500 text-emerald-400'
                    : 'opacity-0 group-hover:opacity-100 bg-slate-100 dark:bg-slate-800 border-slate-200 dark:border-slate-700 text-slate-400 hover:text-slate-100'
                }
              `}
              title="复制全部代码"
            >
              {copied ? <Check className="h-3.5 w-3.5" /> : <Copy className="h-3.5 w-3.5" />}
            </button>
            <span>{formatTime(snippet.updatedAt)}</span>
          </div>
        </div>

        {/* 第二行：语言胶囊 + 文件夹 + 标签 + 行数 */}
        <div className="flex items-center gap-2 text-[0.7rem] text-slate-400 dark:text-slate-500 pl-7 min-w-0 font-tabular">
          <span className="font-semibold uppercase tracking-micro text-slate-500 dark:text-slate-400 shrink-0 text-[0.66rem]">
            {snippet.language}
          </span>

          <span className="shrink-0 text-slate-300 dark:text-slate-600">·</span>

          <span className="shrink-0 text-slate-400 dark:text-slate-500">
            {lineCount} 行
          </span>

          {snippet.folderPath && (
            <>
              <span className="shrink-0 text-slate-300 dark:text-slate-600">·</span>
              <span className="inline-flex items-center gap-1 truncate text-slate-400 tracking-micro">
                <FolderOpen className="h-3 w-3 shrink-0" />
                <span className="truncate">{snippet.folderPath}</span>
              </span>
            </>
          )}

          {(() => {
            const tagList: string[] = Array.isArray(snippet.tags)
              ? (snippet.tags as string[])
              : typeof snippet.tags === 'string'
              ? (snippet.tags as string).split(',').map((t) => t.trim()).filter(Boolean)
              : [];
            return tagList.length > 0 ? (
              <span className="hidden xl:inline-block truncate text-slate-500 dark:text-slate-500 tracking-micro">
                #{tagList[0]}
              </span>
            ) : null;
          })()}
        </div>
      </div>
    );
  }

  // ── 模式 2：全宽单行高密度模式 (List) ──
  return (
    <div
      onClick={() => selectSnippet(snippet)}
      className={`
        group flex items-center justify-between gap-3 px-4 py-2.5 rounded-2xl border cursor-pointer select-none
        apple-press apple-specular-edge
        ${
          isSelected
            ? 'bg-blue-500/10 border-blue-500/60 shadow-xs ring-1 ring-blue-500/30'
            : 'bg-white/85 dark:bg-slate-900/60 border-slate-200/90 dark:border-slate-800/80 hover:bg-slate-50 dark:hover:bg-slate-800/70 hover:border-slate-300 dark:hover:border-slate-700'
        }
      `}
    >
      {/* 左侧：收藏星标 + 语言色彩点 + 标题 + 文件夹与标签 */}
      <div className="flex items-center gap-3 min-w-0 flex-1 overflow-hidden">
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            toggleStar(snippet);
          }}
          className="apple-press-sm shrink-0 p-1 rounded-lg text-slate-300 hover:text-amber-400 dark:text-slate-600 dark:hover:text-amber-400 transition-colors"
          title={snippet.starred ? '取消收藏' : '收藏'}
        >
          <Star
            className={`h-4.5 w-4.5 transition-all ${
              snippet.starred ? 'fill-amber-400 text-amber-400 scale-110 drop-shadow-[0_0_6px_rgba(251,191,36,0.6)]' : ''
            }`}
          />
        </button>

        <span
          className="inline-block h-2 w-2 rounded-full shrink-0 shadow-xs"
          style={{
            backgroundColor: langColor,
            boxShadow: `0 0 6px ${langColor}`
          }}
          title={snippet.language}
        />

        <span className="text-[0.84rem] font-bold text-slate-900 dark:text-slate-100 truncate group-hover:text-blue-500 transition-colors shrink-0 max-w-[420px] tracking-display">
          {snippet.title}
        </span>

        {snippet.folderPath && (
          <span className="inline-flex items-center gap-1 text-[0.72rem] text-slate-400 dark:text-slate-400 bg-slate-100 dark:bg-slate-800/80 px-2 py-0.5 rounded-lg shrink-0 tracking-micro">
            <FolderOpen className="h-3 w-3" />
            {snippet.folderPath}
          </span>
        )}

        {(() => {
          const tagList: string[] = Array.isArray(snippet.tags)
            ? (snippet.tags as string[])
            : typeof snippet.tags === 'string'
            ? (snippet.tags as string).split(',').map((t) => t.trim()).filter(Boolean)
            : [];
          return tagList.length > 0 ? (
            <div className="flex items-center gap-1.5 overflow-hidden shrink min-w-0">
              {tagList.slice(0, 3).map((tag: string) => (
                <span
                  key={tag}
                  className="text-[0.72rem] text-slate-500 dark:text-slate-400 bg-slate-100 dark:bg-slate-800/80 px-2 py-0.5 rounded truncate"
                >
                  #{tag}
                </span>
              ))}
            </div>
          ) : null;
        })()}
      </div>

      {/* 右侧：行数 + 更新时间 + 复制快捷操作 */}
      <div className="flex items-center gap-3.5 shrink-0 ml-2 font-tabular text-[0.75rem] text-slate-400 dark:text-slate-500">
        <span className="text-[0.78rem] text-slate-400 dark:text-slate-500 font-mono">
          {lineCount} 行
        </span>

        <span className="inline-flex items-center gap-1 text-[0.78rem] text-slate-400 dark:text-slate-500 font-mono">
          <Clock className="h-3.5 w-3.5" />
          {formatTime(snippet.updatedAt)}
        </span>

        <button
          type="button"
          onClick={handleCopy}
          className={`
            apple-press-sm p-1.5 rounded-lg border cursor-pointer
            ${
              copied
                ? 'bg-emerald-500/20 border-emerald-500 text-emerald-400'
                : 'opacity-0 group-hover:opacity-100 bg-slate-100 dark:bg-slate-800 border-slate-200 dark:border-slate-700 text-slate-500 hover:text-slate-900 dark:text-slate-400 dark:hover:text-slate-100'
            }
          `}
          title="复制全部代码"
        >
          {copied ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}
        </button>
      </div>
    </div>
  );
}
