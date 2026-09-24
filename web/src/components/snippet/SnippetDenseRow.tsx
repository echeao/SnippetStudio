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
          group flex flex-col gap-1.5 p-3 rounded-xl border cursor-pointer select-none
          transition-all duration-150
          ${
            isSelected
              ? 'bg-blue-500/10 border-blue-500 shadow-sm ring-1 ring-blue-500/30'
              : 'bg-white/80 dark:bg-slate-900/60 border-slate-200 dark:border-slate-800/80 hover:bg-slate-50 dark:hover:bg-slate-800/80 hover:border-slate-300 dark:hover:border-slate-700'
          }
        `}
      >
        {/* 第一行：星标 + 语言圆点 + 标题 + 时间/复制 */}
        <div className="flex items-center justify-between gap-2 min-w-0">
          <div className="flex items-center gap-2 min-w-0 flex-1">
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                toggleStar(snippet);
              }}
              className="shrink-0 text-slate-300 hover:text-amber-400 dark:text-slate-600 dark:hover:text-amber-400 transition-colors"
              title={snippet.starred ? '取消收藏' : '收藏'}
            >
              <Star
                className={`h-4 w-4 transition-all ${
                  snippet.starred ? 'fill-amber-400 text-amber-400 scale-110' : ''
                }`}
              />
            </button>

            <span
              className="inline-block h-2.5 w-2.5 rounded-full shrink-0"
              style={{ backgroundColor: langColor }}
              title={snippet.language}
            />

            <span className="text-[0.82rem] font-semibold text-slate-900 dark:text-slate-100 truncate group-hover:text-blue-500 transition-colors">
              {snippet.title}
            </span>
          </div>

          <div className="flex items-center gap-1.5 shrink-0">
            <button
              type="button"
              onClick={handleCopy}
              className={`
                p-1.5 rounded-md border transition-all duration-150 cursor-pointer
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
            <span className="text-[0.72rem] text-slate-400 dark:text-slate-500 font-mono">
              {formatTime(snippet.updatedAt)}
            </span>
          </div>
        </div>

        {/* 第二行：语言胶囊 + 文件夹 + 标签 + 行数 */}
        <div className="flex items-center gap-2 text-[0.72rem] text-slate-400 dark:text-slate-500 pl-6 min-w-0">
          <span className="font-mono font-medium text-slate-500 dark:text-slate-400 shrink-0">
            {snippet.language}
          </span>

          <span className="shrink-0">·</span>

          <span className="font-mono shrink-0">{lineCount} 行</span>

          {snippet.folderPath && (
            <>
              <span className="shrink-0">·</span>
              <span className="inline-flex items-center gap-1 truncate text-slate-400">
                <FolderOpen className="h-3 w-3 shrink-0" />
                <span className="truncate">{snippet.folderPath}</span>
              </span>
            </>
          )}

          {(() => {
            const tagList = Array.isArray(snippet.tags)
              ? snippet.tags
              : typeof snippet.tags === 'string'
              ? snippet.tags.split(',').map((t) => t.trim()).filter(Boolean)
              : [];
            return tagList.length > 0 ? (
              <span className="hidden xl:inline-block truncate text-slate-500 dark:text-slate-600">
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
        group flex items-center justify-between gap-3 px-4 py-3 rounded-xl border cursor-pointer select-none
        transition-all duration-150
        ${
          isSelected
            ? 'bg-blue-500/10 border-blue-500/50 shadow-xs'
            : 'bg-white/80 dark:bg-slate-900/60 border-slate-200 dark:border-slate-800/80 hover:bg-slate-50 dark:hover:bg-slate-800/60 hover:border-slate-300 dark:hover:border-slate-700'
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
          className="shrink-0 p-1 rounded-md text-slate-300 hover:text-amber-400 dark:text-slate-600 dark:hover:text-amber-400 transition-colors"
          title={snippet.starred ? '取消收藏' : '收藏'}
        >
          <Star
            className={`h-4.5 w-4.5 transition-all ${
              snippet.starred ? 'fill-amber-400 text-amber-400 scale-110' : ''
            }`}
          />
        </button>

        <span
          className="inline-block h-2.5 w-2.5 rounded-full shrink-0"
          style={{ backgroundColor: langColor }}
          title={snippet.language}
        />

        <span className="text-[0.85rem] font-semibold text-slate-900 dark:text-slate-100 truncate group-hover:text-blue-500 transition-colors shrink-0 max-w-[420px]">
          {snippet.title}
        </span>

        {snippet.folderPath && (
          <span className="inline-flex items-center gap-1 text-[0.75rem] text-slate-400 dark:text-slate-500 bg-slate-100 dark:bg-slate-800 px-2 py-0.5 rounded shrink-0">
            <FolderOpen className="h-3.5 w-3.5" />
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
      <div className="flex items-center gap-3.5 shrink-0 ml-2">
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
            p-1.5 rounded-lg border transition-all duration-150 cursor-pointer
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
