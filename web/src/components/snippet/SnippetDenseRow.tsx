/**
 * ========================================
 * 紧凑代码片段行组件 (SnippetDenseRow)
 * 专为高密度查阅、超宽屏桌面与三栏分屏工作台打造
 * 支持单行全宽模式与分屏流式紧凑双行模式 (compact)
 * 全面支持 2K/4K 超高清视口流体缩放
 * ========================================
 */

import React, { useState, useMemo } from 'react';
import { Star, Copy, Check, Clock, FolderOpen, FolderInput } from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import { getLanguageColor } from '@/utils/language';
import SyncStatusBadge from './SyncStatusBadge';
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
  const openMoveModal = useAppStore((s) => s.openMoveModal);
  const [copied, setCopied] = useState(false);

  /** 格式化时间为友好相对时间 (使用 useMemo 消除 impure 函数告警) */
  const relativeTime = useMemo(() => {
    const ts = snippet.updatedAt;
    const diff = Date.now() - ts;
    const minutes = Math.floor(diff / 60000);
    if (minutes < 1) return '刚刚';
    if (minutes < 60) return `${minutes}m 前`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `${hours}h 前`;
    const days = Math.floor(hours / 24);
    if (days < 30) return `${days}d 前`;
    return new Date(ts).toLocaleDateString('zh-CN');
  }, [snippet.updatedAt]);

  /** 处理一键复制 */
  const handleCopy = (e: React.MouseEvent) => {
    e.stopPropagation();
    navigator.clipboard.writeText(snippet.content);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  const lineCount = snippet.content ? snippet.content.split('\n').length : 0;
  const langColor = getLanguageColor(snippet.language);

  /** 提取首行或有效代码微摘要，让代码流卡片具备即时辨识度 */
  const previewSnippet = useMemo(() => {
    if (!snippet.content) return '';
    const rawLines = snippet.content.split('\n').map((l) => l.trim()).filter(Boolean);
    if (rawLines.length === 0) return '';
    const first = rawLines[0];
    const cleanFirst = first.replace(/^([#/*\-\s]|<!--)+/, '').trim();
    if (cleanFirst.toLowerCase() === (snippet.title || '').trim().toLowerCase() && rawLines.length > 1) {
      return rawLines[1];
    }
    return first;
  }, [snippet.content, snippet.title]);

  // 解析标签，智能过滤与当前语言或所属文件夹完全同名的冗余标签，消灭“元数据过度呈现”
  const tagList: string[] = (
    Array.isArray(snippet.tags)
      ? (snippet.tags as string[])
      : typeof snippet.tags === 'string'
      ? (snippet.tags as string).split(',').map((t) => t.trim()).filter(Boolean)
      : []
  ).filter((tag) => {
    const lower = tag.toLowerCase();
    const langLower = (snippet.language || '').toLowerCase();
    const folderLower = (snippet.folderPath || '').toLowerCase();
    return lower !== langLower && lower !== folderLower;
  });

  // ── 模式 1：分屏中栏紧凑双行卡片模式 (Compact) ──
  if (compact) {
    return (
      <div
        onClick={() => selectSnippet(snippet)}
        className={`
          group relative flex flex-col gap-1.5 p-3 rounded-xl cursor-pointer select-none
          border transition-all duration-150
          ${
            isSelected
              ? 'bg-blue-50/90 dark:bg-[#1f293d]/80 border-blue-500/60 dark:border-[#58a6ff]/60 shadow-xs ring-1 ring-blue-500/30 dark:ring-[#58a6ff]/30'
              : 'bg-white dark:bg-[#161b22] border-slate-200/80 dark:border-[#30363d]/70 hover:bg-slate-50/90 dark:hover:bg-[#1c2128] hover:border-slate-300 dark:hover:border-[#30363d] shadow-[0_1px_2px_rgba(0,0,0,0.03)]'
          }
        `}
      >
        {/* 左侧垂直状态指示线 (Accent Bar) */}
        {isSelected && (
          <span className="absolute left-0 top-1.5 bottom-1.5 w-1 rounded-r-full bg-blue-600 dark:bg-[#58a6ff] shadow-xs" />
        )}

        {/* 第一行：星标 + 标题 + 快捷复制/时间 */}
        <div className="flex items-center justify-between gap-2 min-w-0 pl-1.5">
          <div className="flex items-center gap-2 min-w-0 flex-1">
            {/* 星标：已收藏常驻高亮金黄，未收藏常态隐形、Hover 渐显，净化左侧扫描线 */}
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                toggleStar(snippet);
              }}
              className={`shrink-0 p-0.5 rounded transition-all cursor-pointer ${
                snippet.starred
                  ? 'opacity-100 text-amber-500'
                  : 'opacity-0 group-hover:opacity-100 text-slate-300 hover:text-amber-500 dark:text-[#656d76] dark:hover:text-amber-400'
              }`}
              title={snippet.starred ? '取消收藏' : '收藏'}
            >
              <Star
                className={`h-3.5 w-3.5 transition-transform duration-150 ${
                  snippet.starred ? 'fill-amber-400 text-amber-500 scale-105' : ''
                }`}
              />
            </button>

            {/* 标题：带空标题防御性兜底，杜绝无头幽灵卡片破绽 */}
            <span
              className={`text-[0.84rem] font-bold truncate whitespace-nowrap min-w-0 flex-1 group-hover:text-blue-600 dark:group-hover:text-[#58a6ff] transition-colors tracking-display ${
                snippet.title?.trim()
                  ? 'text-slate-900 dark:text-[#e6edf3]'
                  : 'text-slate-400 dark:text-[#8b949e] italic font-normal'
              }`}
            >
              {snippet.title?.trim() || '未命名片段'}
            </span>
            <SyncStatusBadge snippet={snippet} className="shrink-0" />
          </div>

          <div className="flex items-center gap-1 shrink-0 font-tabular text-[0.7rem] text-slate-400 dark:text-[#8b949e] whitespace-nowrap select-none">
            {/* 移动至文件夹按钮 */}
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                openMoveModal(snippet);
              }}
              className="p-1 rounded-md border opacity-0 group-hover:opacity-100 bg-slate-100 dark:bg-white/[0.08] border-slate-200 dark:border-white/10 text-slate-500 hover:text-blue-600 dark:hover:text-blue-400 hover:bg-blue-50/70 dark:hover:bg-blue-950/40 transition-all cursor-pointer"
              title="移动至文件夹 / 归档"
            >
              <FolderInput className="h-3 w-3" />
            </button>

            {/* 复制代码按钮 */}
            <button
              type="button"
              onClick={handleCopy}
              className={`
                p-1 rounded-md border transition-all duration-150 cursor-pointer
                ${
                  copied
                    ? 'bg-emerald-500/20 border-emerald-500/50 text-emerald-600 dark:text-emerald-400 shadow-xs'
                    : 'opacity-0 group-hover:opacity-100 bg-slate-100 dark:bg-white/[0.08] border-slate-200 dark:border-white/10 text-slate-500 hover:text-slate-800 dark:hover:text-white'
                }
              `}
              title="复制全部代码"
            >
              {copied ? <Check className="h-3 w-3 text-emerald-600 dark:text-emerald-400" /> : <Copy className="h-3 w-3" />}
            </button>
            <span className="font-medium shrink-0">{relativeTime}</span>
          </div>
        </div>

        {/* 代码正文微缩预览（打造沉浸式代码画廊，提升检索信息密度） */}
        {previewSnippet && (
          <p className="text-[0.72rem] text-slate-500/90 dark:text-[#8b949e] font-mono truncate pl-7 leading-tight select-none opacity-85">
            {previewSnippet}
          </p>
        )}

        {/* 第二行：语言色标 + 语言 + 行数 + 文件夹/标签（严格单行不换行） */}
        <div className="flex items-center gap-2 text-[0.7rem] text-slate-500 dark:text-slate-400 pl-7 min-w-0 font-tabular font-medium whitespace-nowrap overflow-hidden">
          <span className="inline-flex items-center gap-1 shrink-0 font-semibold text-slate-700 dark:text-slate-300">
            <span
              className="inline-block h-1.5 w-1.5 rounded-full"
              style={{ backgroundColor: langColor }}
            />
            {snippet.language}
          </span>

          <span className="shrink-0 text-slate-300 dark:text-slate-700">·</span>

          <span className="shrink-0 font-mono text-[0.68rem] text-slate-400 dark:text-[#8b949e]">
            {lineCount <= 1 ? '单行' : `${lineCount} 行`}
          </span>

          {snippet.folderPath && (
            <>
              <span className="shrink-0 text-slate-300 dark:text-slate-700">·</span>
              <button
                type="button"
                onClick={(e) => {
                  e.stopPropagation();
                  openMoveModal(snippet);
                }}
                className="group/folder inline-flex items-center gap-1 truncate text-slate-500 hover:text-blue-600 dark:text-slate-400 dark:hover:text-[#58a6ff] transition-colors cursor-pointer"
                title="点击修改所属文件夹"
              >
                <FolderOpen className="h-3 w-3 shrink-0 text-slate-400 group-hover/folder:text-[#58a6ff]" />
                <span className="truncate max-w-[120px]">{snippet.folderPath}</span>
              </button>
            </>
          )}

          {tagList.length > 0 && (
            <span className="inline-block truncate text-[0.66rem] font-medium px-1.5 py-0.2 rounded bg-slate-100 dark:bg-white/[0.04] text-slate-500 dark:text-[#8b949e] border border-slate-200/50 dark:border-white/5">
              #{tagList[0]}
            </span>
          )}
        </div>
      </div>
    );
  }

  // ── 模式 2：全宽单行高密度现代化列表模式 (List) ──
  return (
    <div
      onClick={() => selectSnippet(snippet)}
      className={`
        group flex items-center justify-between gap-4 px-4 py-2.5 rounded-xl cursor-pointer select-none
        border transition-all duration-150
        ${
          isSelected
            ? 'bg-blue-50/70 dark:bg-[#1f293d]/50 border-blue-500/50 dark:border-[#58a6ff]/50 shadow-xs ring-1 ring-blue-500/40 dark:ring-[#58a6ff]/40'
            : 'bg-white/80 dark:bg-[#161b22]/60 border-slate-200/80 dark:border-[#30363d]/60 hover:bg-slate-50 dark:hover:bg-[#1c2128] hover:border-slate-300 dark:hover:border-[#30363d]'
        }
      `}
    >
      {/* 左侧：收藏星标 + 标题 + 文件夹 + 标签 */}
      <div className="flex items-center gap-3 min-w-0 flex-1 overflow-hidden">
        {/* 收藏星标：未收藏常态隐形、Hover 渐显，净化左对齐扫描线 */}
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            toggleStar(snippet);
          }}
          className={`shrink-0 p-0.5 rounded transition-all cursor-pointer ${
            snippet.starred
              ? 'opacity-100 text-amber-500'
              : 'opacity-0 group-hover:opacity-100 text-slate-300 hover:text-amber-500 dark:text-[#656d76] dark:hover:text-amber-400'
          }`}
          title={snippet.starred ? '取消收藏' : '收藏'}
        >
          <Star
            className={`h-4 w-4 transition-transform duration-150 ${
              snippet.starred ? 'fill-amber-400 text-amber-500 scale-105' : ''
            }`}
          />
        </button>

        {/* 语言小药丸胶囊 */}
        <span className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-md bg-slate-100 dark:bg-[#21262d] border border-slate-200/70 dark:border-[#30363d] text-[0.72rem] font-medium text-slate-700 dark:text-[#8b949e] shrink-0 font-tabular">
          <span
            className="inline-block h-2 w-2 rounded-full shrink-0"
            style={{ backgroundColor: langColor }}
          />
          {snippet.language}
        </span>

        {/* 标题（弹性收缩，带空值兜底） */}
        <span
          className={`text-[0.88rem] font-bold truncate whitespace-nowrap group-hover:text-blue-600 dark:group-hover:text-[#58a6ff] transition-colors tracking-display min-w-0 shrink max-w-[460px] 2xl:max-w-[680px] ${
            snippet.title?.trim()
              ? 'text-slate-900 dark:text-[#e6edf3]'
              : 'text-slate-400 dark:text-[#8b949e] italic font-normal'
          }`}
        >
          {snippet.title?.trim() || '未命名片段'}
        </span>

        <SyncStatusBadge snippet={snippet} className="shrink-0" />

        {/* 文件夹徽章 */}
        {snippet.folderPath && (
          <button
            type="button"
            onClick={(e) => {
              e.stopPropagation();
              openMoveModal(snippet);
            }}
            className="group/folder inline-flex items-center gap-1 text-[0.7rem] text-slate-500 hover:text-blue-600 dark:text-[#8b949e] dark:hover:text-[#58a6ff] bg-slate-100/80 dark:bg-[#21262d] border border-slate-200/60 dark:border-[#30363d] hover:border-blue-400/40 px-2 py-0.5 rounded-md shrink-0 font-medium transition-colors cursor-pointer max-w-[200px] truncate whitespace-nowrap"
            title="点击修改所属文件夹"
          >
            <FolderOpen className="h-3 w-3 text-slate-400 group-hover/folder:text-[#58a6ff] transition-colors shrink-0" />
            <span className="truncate">{snippet.folderPath}</span>
          </button>
        )}

        {/* 标签预览 */}
        {tagList.length > 0 && (
          <div className="hidden lg:flex items-center gap-1.5 overflow-hidden shrink min-w-0">
            {tagList.slice(0, 2).map((tag: string) => (
              <span
                key={tag}
                className="text-[0.68rem] text-slate-500 dark:text-slate-400 bg-slate-100/60 dark:bg-white/[0.03] border border-slate-200/40 dark:border-white/6 px-1.5 py-0.5 rounded font-medium truncate whitespace-nowrap"
              >
                #{tag}
              </span>
            ))}
          </div>
        )}
      </div>

      {/* 右侧：行数 + 更新时间 + 移动 + 复制快捷操作（具备紧凑对齐度与单行保护） */}
      <div className="flex items-center gap-3 shrink-0 font-tabular text-[0.72rem] text-slate-400 dark:text-slate-500 font-medium whitespace-nowrap select-none">
        <span className="w-14 text-right shrink-0">
          {lineCount} 行
        </span>

        <span className="inline-flex items-center gap-1 w-20 justify-end shrink-0">
          <Clock className="h-3 w-3" />
          <span>{relativeTime}</span>
        </span>

        {/* 移动至文件夹按钮 */}
        <button
          type="button"
          onClick={(e) => {
            e.stopPropagation();
            openMoveModal(snippet);
          }}
          className="p-1.5 rounded-lg border opacity-0 group-hover:opacity-100 bg-slate-100 dark:bg-white/[0.08] border-slate-200 dark:border-white/10 text-slate-500 hover:text-blue-600 dark:hover:text-blue-400 hover:bg-blue-50/70 dark:hover:bg-blue-950/40 transition-all cursor-pointer"
          title="移动至文件夹 / 归档"
        >
          <FolderInput className="h-3.5 w-3.5" />
        </button>

        {/* 复制代码按钮 */}
        <button
          type="button"
          onClick={handleCopy}
          className={`
            p-1.5 rounded-lg border transition-all duration-150 cursor-pointer
            ${
              copied
                ? 'bg-emerald-500/20 border-emerald-500/50 text-emerald-600 dark:text-emerald-400 shadow-xs'
                : 'opacity-0 group-hover:opacity-100 bg-slate-100 dark:bg-white/[0.08] border-slate-200 dark:border-white/10 text-slate-500 hover:text-slate-800 dark:hover:text-white'
            }
          `}
          title="复制全部代码"
        >
          {copied ? <Check className="h-3.5 w-3.5 text-emerald-600 dark:text-emerald-400" /> : <Copy className="h-3.5 w-3.5" />}
        </button>
      </div>
    </div>
  );
}
