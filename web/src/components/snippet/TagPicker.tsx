/**
 * ============================================================================
 * 智能点选标签中心组件 (TagPicker)
 * 采用 Notion / Linear 风格多态微晶胶囊容器 + Hero UI 风格浮层
 * 1. 严格禁止使用任何 Emoji，全量采用 Lucide 专业 SVG 矢量图标系统
 * 2. 支持已选标签独立 Chip 胶囊展示与一键剔除
 * 3. 浮层内提供：关键词即时搜索、快速新建、常用预设分类点选、仓库历史使用频次点选
 * ============================================================================
 */

import React, { useState, useRef, useEffect, useMemo } from 'react';
import {
  Tag,
  Plus,
  X,
  Search,
  Check,
  ChevronDown,
  Sparkles,
  History,
  Layers,
} from 'lucide-react';
import type { Snippet } from '@/types/snippet';
import {
  PRESET_TAG_CATEGORIES,
  getTagVisualMeta,
  parseTagsString,
  serializeTagsArray,
  extractVaultHistoryTags,
} from '@/utils/tagPresets';

export interface TagPickerProps {
  /** 逗号分隔的原始标签字符串（对齐底层模型与 Git 同步） */
  tags: string;
  /** 变更回调 */
  onChange: (nextTags: string) => void;
  /** 全量代码片段库（用于提取去重后的历史标签） */
  allSnippets?: Snippet[];
  /** 当前代码片段的语言名称（用于检测与规避同名标签过度呈现） */
  currentLanguage?: string;
  /** 自定义外部类名 */
  className?: string;
}

export const TagPicker: React.FC<TagPickerProps> = ({
  tags,
  onChange,
  allSnippets = [],
  currentLanguage,
  className = '',
}) => {
  const [isOpen, setIsOpen] = useState(false);
  const [searchQuery, setSearchQuery] = useState('');
  const [activeTab, setActiveTab] = useState<'presets' | 'history'>('presets');

  const containerRef = useRef<HTMLDivElement>(null);
  const searchInputRef = useRef<HTMLInputElement>(null);

  // 解析当前已选标签列表
  const selectedTags = useMemo(() => parseTagsString(tags), [tags]);

  // 从当前仓库片段中聚合历史标签与统计使用频次
  const historyTags = useMemo(() => extractVaultHistoryTags(allSnippets), [allSnippets]);

  // 监听外部点击与 Esc 键自动收起浮层
  useEffect(() => {
    if (!isOpen) return;

    const handleClickOutside = (e: MouseEvent) => {
      if (containerRef.current && !containerRef.current.contains(e.target as Node)) {
        setIsOpen(false);
        setSearchQuery('');
      }
    };

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setIsOpen(false);
        setSearchQuery('');
      }
    };

    document.addEventListener('mousedown', handleClickOutside);
    window.addEventListener('keydown', handleKeyDown);

    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen]);

  // 展开浮层时自动聚焦搜索输入框
  useEffect(() => {
    if (isOpen) {
      setTimeout(() => {
        searchInputRef.current?.focus();
      }, 50);
    }
  }, [isOpen]);

  /** 切换某个标签的点选状态（Toggle） */
  const handleToggleTag = (tagName: string) => {
    const clean = tagName.trim();
    if (!clean) return;

    if (selectedTags.includes(clean)) {
      const next = selectedTags.filter((t) => t !== clean);
      onChange(serializeTagsArray(next));
    } else {
      const next = [...selectedTags, clean];
      onChange(serializeTagsArray(next));
    }
  };

  /** 剔除单个标签 */
  const handleRemoveTag = (e: React.MouseEvent, tagName: string) => {
    e.stopPropagation();
    const next = selectedTags.filter((t) => t !== tagName);
    onChange(serializeTagsArray(next));
  };

  /** 提交搜索框中的自定义新标签 */
  const handleCreateCustomTag = () => {
    const clean = searchQuery.trim().replace(/[,，]/g, '');
    if (!clean) return;

    if (!selectedTags.includes(clean)) {
      onChange(serializeTagsArray([...selectedTags, clean]));
    }
    setSearchQuery('');
  };

  // 过滤后的搜索结果
  const cleanQuery = searchQuery.trim().toLowerCase();
  const isExactMatched = selectedTags.some((t) => t.toLowerCase() === cleanQuery);

  return (
    <div className={`relative inline-flex items-center ${className}`} ref={containerRef}>
      {/* ── 外露常驻区：Hero UI 风格流式微晶胶囊容器 ── */}
      <div className="flex flex-wrap items-center gap-1.5 min-h-[28px]">
        {/* 已选标签列表：自动过滤与当前语言完全同名的标签，消除属性栏冗余呈现 */}
        {selectedTags.map((tagName) => {
          const isSameAsLang = Boolean(currentLanguage && tagName.toLowerCase().trim() === currentLanguage.toLowerCase().trim());
          if (isSameAsLang) return null;
          const meta = getTagVisualMeta(tagName);
          const Icon = meta.icon;
          return (
            <div
              key={tagName}
              className={`inline-flex items-center gap-1 h-6 pl-2 pr-1 rounded-lg text-xs font-medium border select-none transition-all shadow-2xs ${meta.bgClass} ${meta.borderClass} ${meta.colorClass} ${
                isSameAsLang ? 'opacity-80 ring-1 ring-amber-500/25' : ''
              }`}
              title={isSameAsLang ? `标签 “${tagName}” 与当前语言重合` : undefined}
            >
              <Icon className="h-3 w-3 shrink-0 opacity-80" />
              <span className="truncate max-w-[120px]">{tagName}</span>
              <button
                type="button"
                onClick={(e) => handleRemoveTag(e, tagName)}
                title={`移除标签: ${tagName}`}
                className="ml-0.5 p-0.5 rounded hover:bg-black/10 dark:hover:bg-white/10 transition-colors cursor-pointer text-slate-400 hover:text-slate-600 dark:hover:text-slate-200"
              >
                <X className="h-2.5 w-2.5" />
              </button>
            </div>
          );
        })}

        {/* 触发点选浮层按钮 */}
        <button
          type="button"
          onClick={() => setIsOpen(!isOpen)}
          className={`h-6 px-2 rounded-lg text-xs font-medium border transition-all inline-flex items-center gap-1 cursor-pointer select-none active:scale-[0.98] ${
            selectedTags.length > 0
              ? 'bg-slate-100 hover:bg-slate-200/80 dark:bg-[#161b22] dark:hover:bg-[#21262d] text-slate-600 dark:text-[#8b949e] border-slate-200/80 dark:border-[#30363d]'
              : 'bg-slate-100/80 hover:bg-slate-200/70 dark:bg-[#161b22]/80 dark:hover:bg-[#21262d] text-slate-500 dark:text-[#8b949e] border-dashed border-slate-300 dark:border-[#30363d]'
          }`}
        >
          {selectedTags.length === 0 ? (
            <>
              <Tag className="h-3 w-3 text-slate-400" />
              <span>+ 点选标签...</span>
              <ChevronDown
                className={`h-3 w-3 text-slate-400 transition-transform duration-200 ${
                  isOpen ? 'rotate-180 text-blue-500' : ''
                }`}
              />
            </>
          ) : (
            <>
              <Plus className="h-3 w-3" />
              <span>标签</span>
              <ChevronDown
                className={`h-3 w-3 text-slate-400 transition-transform duration-200 ${
                  isOpen ? 'rotate-180 text-blue-500' : ''
                }`}
              />
            </>
          )}
        </button>
      </div>

      {/* ── 展开浮层：Hero UI 质感 Popover 面板 ── */}
      {isOpen && (
        <div className="absolute top-full left-0 mt-2 z-50 w-72 md:w-80 rounded-2xl border border-slate-200/90 dark:border-[#30363d] bg-white/98 dark:bg-[#161b22]/98 backdrop-blur-xl shadow-2xl p-2.5 animate-in fade-in zoom-in-95 duration-150 flex flex-col gap-2">
          {/* 1. 顶部即时搜索与回车创建输入框 */}
          <div className="flex items-center gap-1.5 px-2.5 py-1.5 rounded-xl bg-slate-100 dark:bg-white/5 border border-slate-200/80 dark:border-white/10 text-xs">
            <Search className="h-3.5 w-3.5 text-slate-400 shrink-0" />
            <input
              ref={searchInputRef}
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter') {
                  e.preventDefault();
                  handleCreateCustomTag();
                }
              }}
              placeholder="搜索或输入自定义标签..."
              className="w-full bg-transparent outline-none text-slate-800 dark:text-slate-200 placeholder:text-slate-400 text-xs"
            />
            {searchQuery && (
              <button
                type="button"
                onClick={() => setSearchQuery('')}
                className="text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 p-0.5 rounded cursor-pointer"
              >
                <X className="h-3 w-3" />
              </button>
            )}
          </div>

          {/* 当搜索内容非空且未完全匹配已有标签时，透出“回车创建”快捷项 */}
          {cleanQuery && !isExactMatched && (
            <button
              type="button"
              onClick={handleCreateCustomTag}
              className="w-full flex items-center justify-between px-2.5 py-1.5 rounded-xl bg-blue-500/10 hover:bg-blue-500/15 border border-blue-500/20 text-blue-600 dark:text-[#58a6ff] text-xs font-semibold cursor-pointer transition-colors text-left"
            >
              <div className="flex items-center gap-1.5 min-w-0">
                <Plus className="h-3.5 w-3.5 shrink-0" />
                <span className="truncate">创建新标签 “{searchQuery.trim()}”</span>
              </div>
              <span className="text-[10px] font-mono opacity-70 border border-blue-500/30 px-1 rounded">
                Enter ↵
              </span>
            </button>
          )}

          {/* 2. 双 Tab 分段切换微控件 (Hero UI 风格) */}
          <div className="flex items-center rounded-xl bg-slate-100 dark:bg-white/5 p-0.5 border border-slate-200/70 dark:border-white/5 text-xs select-none">
            <button
              type="button"
              onClick={() => setActiveTab('presets')}
              className={`flex-1 flex items-center justify-center gap-1 py-1 rounded-lg font-medium transition-all cursor-pointer ${
                activeTab === 'presets'
                  ? 'bg-white dark:bg-[#21262d] text-blue-600 dark:text-[#58a6ff] shadow-xs font-bold'
                  : 'text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
              }`}
            >
              <Sparkles className="h-3 w-3" />
              <span>常用预设</span>
            </button>
            <button
              type="button"
              onClick={() => setActiveTab('history')}
              className={`flex-1 flex items-center justify-center gap-1 py-1 rounded-lg font-medium transition-all cursor-pointer ${
                activeTab === 'history'
                  ? 'bg-white dark:bg-[#21262d] text-blue-600 dark:text-[#58a6ff] shadow-xs font-bold'
                  : 'text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
              }`}
            >
              <History className="h-3 w-3" />
              <span>仓库已有 ({historyTags.length})</span>
            </button>
          </div>

          {/* 3. 标签列表滚动区 */}
          <div className="max-h-60 overflow-y-auto space-y-3 pr-1 py-0.5">
            {activeTab === 'presets' ? (
              /* Tab A: 常用预设分类列表 */
              PRESET_TAG_CATEGORIES.map((category) => {
                const CatIcon = category.icon;
                // 支持根据搜索关键字过滤预设项
                const matchedTags = category.tags.filter((item) =>
                  !cleanQuery ? true : item.name.toLowerCase().includes(cleanQuery),
                );

                if (matchedTags.length === 0) return null;

                return (
                  <div key={category.id} className="space-y-1.5">
                    <div className="flex items-center gap-1.5 text-[10px] font-bold text-slate-400 dark:text-[#8b949e] uppercase tracking-wider px-1">
                      <CatIcon className="h-3 w-3" />
                      <span>{category.categoryName}</span>
                    </div>

                    <div className="flex flex-wrap gap-1.5">
                      {matchedTags.map((item) => {
                        const isSelected = selectedTags.includes(item.name);
                        const ItemIcon = item.icon;
                        return (
                          <button
                            key={item.name}
                            type="button"
                            onClick={() => handleToggleTag(item.name)}
                            className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-xl text-xs font-medium border transition-all cursor-pointer select-none active:scale-[0.97] ${
                              isSelected
                                ? 'bg-blue-600 text-white border-blue-600 shadow-xs font-bold'
                                : `${item.bgClass} ${item.borderClass} ${item.colorClass}`
                            }`}
                          >
                            <ItemIcon className="h-3 w-3 shrink-0" />
                            <span>{item.name}</span>
                            {isSelected && <Check className="h-3 w-3 shrink-0 stroke-[3]" />}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                );
              })
            ) : (
              /* Tab B: 仓库历史使用频次列表 */
              <div className="space-y-1.5">
                <div className="flex items-center justify-between text-[10px] font-bold text-slate-400 dark:text-[#8b949e] uppercase tracking-wider px-1">
                  <div className="flex items-center gap-1.5">
                    <Layers className="h-3 w-3" />
                    <span>按使用频率排序</span>
                  </div>
                  <span className="text-[9px] font-normal lowercase">共 {historyTags.length} 个标签</span>
                </div>

                {historyTags.length === 0 ? (
                  <div className="py-6 text-center text-xs text-slate-400">
                    暂无历史标签，可通过上方搜索框或预设添加
                  </div>
                ) : (
                  <div className="flex flex-wrap gap-1.5">
                    {historyTags
                      .filter((item) => (!cleanQuery ? true : item.name.toLowerCase().includes(cleanQuery)))
                      .map((item) => {
                        const isSelected = selectedTags.includes(item.name);
                        const meta = getTagVisualMeta(item.name);
                        const ItemIcon = meta.icon;
                        return (
                          <button
                            key={item.name}
                            type="button"
                            onClick={() => handleToggleTag(item.name)}
                            className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-xl text-xs font-medium border transition-all cursor-pointer select-none active:scale-[0.97] ${
                              isSelected
                                ? 'bg-blue-600 text-white border-blue-600 shadow-xs font-bold'
                                : 'bg-slate-100 hover:bg-slate-200/80 dark:bg-white/5 dark:hover:bg-white/10 text-slate-700 dark:text-slate-300 border-slate-200/80 dark:border-white/5'
                            }`}
                          >
                            <ItemIcon className="h-3 w-3 shrink-0 opacity-70" />
                            <span>{item.name}</span>
                            <span
                              className={`text-[10px] px-1 py-0.2 rounded-full font-mono ${
                                isSelected ? 'bg-white/20 text-white' : 'bg-slate-200/80 dark:bg-white/10 text-slate-500 dark:text-slate-400'
                              }`}
                            >
                              {item.count}
                            </span>
                            {isSelected && <Check className="h-3 w-3 shrink-0 stroke-[3]" />}
                          </button>
                        );
                      })}
                  </div>
                )}
              </div>
            )}
          </div>

          {/* 底部轻量提示 */}
          <div className="flex items-center justify-between pt-1 border-t border-slate-200/60 dark:border-white/5 text-[10px] text-slate-400 px-1">
            <span>点击点选，再次点击取消</span>
            <span>按 <kbd className="font-mono bg-slate-200/60 dark:bg-white/10 px-1 rounded">Esc</kbd> 退出</span>
          </div>
        </div>
      )}
    </div>
  );
};
