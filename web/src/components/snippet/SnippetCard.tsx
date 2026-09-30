/**
 * ========================================
 * 精致现代化代码片段卡片组件 (SnippetCard)
 * 采用 Linear / Raycast 级极简微晶体设计规范
 * 移除冗余装饰，收敛信息信噪比，优化超高分屏代码预览体验
 * ========================================
 */

import React, { useState, useMemo } from 'react';
import { Star, Clock, Copy, Check, FolderOpen, FolderInput } from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import { getLanguageColor } from '@/utils/language';
import { highlightCode } from '@/utils/codeHighlighter';
import SyncStatusBadge from './SyncStatusBadge';
import type { Snippet } from '@/types/snippet';

interface SnippetCardProps {
  snippet: Snippet;
  isSelected?: boolean;
}

export default function SnippetCard({ snippet, isSelected = false }: SnippetCardProps) {
  const selectSnippet = useAppStore((s) => s.selectSnippet);
  const toggleStar = useAppStore((s) => s.toggleStar);
  const openMoveModal = useAppStore((s) => s.openMoveModal);
  const [copied, setCopied] = useState(false);

  /** 格式化时间为友好相对时间（使用 useMemo 固化依赖，规避渲染期纯度告警） */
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

  /** 处理一键复制代码到剪贴板 */
  const handleCopy = (e: React.MouseEvent) => {
    e.stopPropagation();
    navigator.clipboard.writeText(snippet.content);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  // 截取前 4 行代码用于精致微视窗展示
  const lines = useMemo(() => {
    if (!snippet.content) return [];
    return snippet.content.split('\n').slice(0, 4);
  }, [snippet.content]);

  const totalLineCount = snippet.content ? snippet.content.split('\n').length : 0;
  const langColor = getLanguageColor(snippet.language);

  // 解析标签列表，严格过滤与当前语言或所属文件夹同名（不区分大小写）的冗余标签
  const tagList: string[] = useMemo(() => {
    const rawTags = Array.isArray(snippet.tags)
      ? (snippet.tags as string[])
      : typeof snippet.tags === 'string'
      ? (snippet.tags as string).split(',').map((t) => t.trim()).filter(Boolean)
      : [];

    const langLower = (snippet.language || '').toLowerCase().trim();
    const folderLower = (snippet.folderPath || '').toLowerCase().trim();

    return rawTags.filter((tag) => {
      const lower = tag.toLowerCase().trim();
      return lower !== langLower && lower !== folderLower && lower !== `#${langLower}`;
    });
  }, [snippet.tags, snippet.language, snippet.folderPath]);

  return (
    <div
      onClick={() => selectSnippet(snippet)}
      className={`
        group relative flex flex-col justify-between rounded-2xl cursor-pointer select-none
        border transition-all duration-200
        bg-white/90 dark:bg-[#161b22]/90 backdrop-blur-md
        border-slate-200/90 dark:border-[#30363d]/80
        hover:border-blue-500/50 dark:hover:border-[#58a6ff]/50
        hover:shadow-lg hover:shadow-blue-500/5 dark:hover:shadow-[#010409]/40
        hover:-translate-y-0.5
        ${
          isSelected
            ? 'ring-2 ring-[#58a6ff]/60 border-transparent bg-blue-50/20 dark:bg-[#1f293d]/50'
            : ''
        }
      `}
    >
      <div className="p-4 flex flex-col gap-3">
        {/* 顶部标题与轻量操作区 */}
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0 flex-1">
            <div className="flex items-center gap-1.5 min-w-0">
              <h3
                className={`text-[0.92rem] font-bold group-hover:text-blue-600 dark:group-hover:text-[#58a6ff] transition-colors tracking-display truncate whitespace-nowrap min-w-0 flex-1 leading-snug ${
                  snippet.title?.trim()
                    ? 'text-slate-900 dark:text-[#e6edf3]'
                    : 'text-slate-400 dark:text-[#8b949e] italic font-normal'
                }`}
                title={snippet.title?.trim() || '未命名片段'}
              >
                {snippet.title?.trim() || '未命名片段'}
              </h3>
              <SyncStatusBadge snippet={snippet} className="shrink-0" />
            </div>
            {snippet.folderPath ? (
              <button
                type="button"
                onClick={(e) => {
                  e.stopPropagation();
                  openMoveModal(snippet);
                }}
                className="group/folder inline-flex items-center gap-1 text-[0.72rem] text-slate-500 hover:text-blue-600 dark:text-[#8b949e] dark:hover:text-[#58a6ff] mt-1 font-medium transition-colors cursor-pointer text-left whitespace-nowrap min-w-0"
                title="点击修改所属文件夹"
              >
                <FolderOpen className="h-3 w-3 shrink-0 text-slate-400 group-hover/folder:text-[#58a6ff] transition-colors" />
                <span className="truncate max-w-[180px]">{snippet.folderPath}</span>
              </button>
            ) : null}
          </div>

          <div className="flex items-center gap-1 shrink-0">
            {/* 移动到文件夹按钮 */}
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                openMoveModal(snippet);
              }}
              className="p-1.5 rounded-lg border opacity-0 group-hover:opacity-100 bg-slate-100 dark:bg-[#21262d] border-slate-200 dark:border-[#30363d] text-slate-600 hover:text-blue-600 dark:text-[#8b949e] dark:hover:text-[#58a6ff] hover:bg-blue-50/70 dark:hover:bg-[#30363d] transition-all duration-150 cursor-pointer"
              title="移动至文件夹 / 归档"
            >
              <FolderInput className="h-3.5 w-3.5" />
            </button>

            {/* 一键快捷复制按钮 */}
            <button
              type="button"
              onClick={handleCopy}
              className={`
                p-1.5 rounded-lg border transition-all duration-150 cursor-pointer
                ${
                  copied
                    ? 'bg-emerald-500/20 border-emerald-500/50 text-emerald-600 dark:text-emerald-400 shadow-xs'
                    : 'opacity-0 group-hover:opacity-100 bg-slate-100 dark:bg-[#21262d] border-slate-200 dark:border-[#30363d] text-slate-600 hover:text-slate-900 dark:text-[#8b949e] dark:hover:text-[#e6edf3] hover:bg-slate-200/70'
                }
              `}
              title="复制全部代码"
            >
              {copied ? <Check className="h-3.5 w-3.5 text-emerald-600 dark:text-emerald-400" /> : <Copy className="h-3.5 w-3.5" />}
            </button>

            {/* 收藏星标按钮 */}
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                toggleStar(snippet);
              }}
              className="p-1.5 rounded-lg hover:bg-amber-500/10 text-slate-300 hover:text-amber-500 dark:text-[#656d76] dark:hover:text-amber-400 cursor-pointer transition-colors"
              title={snippet.starred ? '取消收藏' : '收藏'}
            >
              <Star
                className={`h-4 w-4 transition-transform duration-200 ${
                  snippet.starred
                    ? 'fill-amber-400 text-amber-500 scale-105'
                    : ''
                }`}
              />
            </button>
          </div>
        </div>

        {/* 现代极简代码微视窗（去除冗余行号，释放水平宽度，集成专业语法着色） */}
        <div className="relative rounded-xl border border-slate-200/80 dark:border-[#30363d]/60 bg-slate-100/70 dark:bg-[#0d1117]/85 overflow-hidden transition-colors">
          <div className="p-3 font-mono text-[0.76rem] leading-relaxed text-slate-800 dark:text-[#c9d1d9] select-text overflow-hidden min-h-[68px] flex flex-col justify-center">
            {lines.length > 0 && lines.some((l) => l.trim()) ? (
              <div className="flex flex-col gap-1 w-full overflow-hidden">
                {lines.map((line, idx) => {
                  const highlighted = highlightCode(line, snippet.language);
                  return (
                    <div
                      key={idx}
                      className="truncate w-full font-mono text-[0.75rem] leading-relaxed syntax-highlight-code"
                      dangerouslySetInnerHTML={{
                        __html: highlighted || '&nbsp;',
                      }}
                    />
                  );
                })}
              </div>
            ) : (
              <span className="text-slate-400/80 dark:text-[#656d76] italic text-[0.74rem]">// 空代码片段</span>
            )}
          </div>

          {/* 底部平滑渐变虚化，赋予代码纵深感 */}
          {lines.length >= 3 && (
            <div className="pointer-events-none absolute bottom-0 left-0 right-0 h-6 bg-gradient-to-t from-slate-100/90 dark:from-[#0d1117] to-transparent" />
          )}
        </div>

        {/* 标签栏（若存在标签则优雅展示） */}
        {tagList.length > 0 && (
          <div className="flex flex-wrap gap-1.5 pt-0.5">
            {tagList.slice(0, 3).map((tag: string) => (
              <span
                key={tag}
                className="inline-flex items-center rounded-md bg-slate-100 dark:bg-white/[0.04] px-2 py-0.5 text-[0.68rem] font-medium text-slate-600 dark:text-slate-400 border border-slate-200/60 dark:border-white/6"
              >
                #{tag}
              </span>
            ))}
          </div>
        )}
      </div>

      {/* 底部统一 Meta Bar：单行集中展示语言、行数与更新时间，消灭重复词汇 */}
      <div className="flex items-center justify-between border-t border-slate-200/70 dark:border-white/6 px-4 py-2.5 text-[0.72rem] text-slate-500 dark:text-slate-400 font-medium whitespace-nowrap select-none gap-2">
        <div className="flex items-center gap-1.5 min-w-0 shrink">
          <span
            className="inline-block h-2 w-2 rounded-full shrink-0"
            style={{ backgroundColor: langColor }}
          />
          <span className="font-semibold text-slate-700 dark:text-slate-300 tracking-tight truncate max-w-[120px]">
            {snippet.language}
          </span>
          <span className="text-slate-300 dark:text-slate-700 shrink-0">·</span>
          <span className="font-tabular shrink-0">{totalLineCount} 行</span>
        </div>

        <div className="flex items-center gap-1 font-tabular text-[0.7rem] text-slate-400 dark:text-slate-500 shrink-0">
          <Clock className="h-3 w-3 shrink-0" />
          <span>{relativeTime}</span>
        </div>
      </div>
    </div>
  );
}
