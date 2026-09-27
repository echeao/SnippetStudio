/**
 * ============================================================================
 * 代码片段标签预设体系与纯 SVG 矢量图标映射 (TagPresets)
 * 1. 严格禁止使用任何原生 Emoji，统一采用项目原生 Lucide SVG 矢量图标体系
 * 2. 提供研发范式、界面交互、工程运维等高频预设标签
 * 3. 支持从全局代码片段中提取去重并按频次排序的历史标签
 * ============================================================================
 */

import type { LucideIcon } from 'lucide-react';
import {
  Wrench,
  Cpu,
  Layers,
  Sparkles,
  Palette,
  Smartphone,
  Zap,
  Bug,
  Shield,
  Globe,
  Sliders,
  FileCode,
  Tag,
  Code2,
} from 'lucide-react';
import type { Snippet } from '@/types/snippet';

export interface PresetTagItem {
  name: string;
  icon: LucideIcon;
  colorClass: string;
  bgClass: string;
  borderClass: string;
}

export interface PresetCategory {
  id: string;
  categoryName: string;
  icon: LucideIcon;
  tags: PresetTagItem[];
}

/**
 * 结构化分类预设标签清单（严禁 Emoji，全量纯正 SVG 矢量微图标）
 */
export const PRESET_TAG_CATEGORIES: PresetCategory[] = [
  {
    id: 'dev',
    categoryName: '研发与算法',
    icon: Code2,
    tags: [
      {
        name: '工具函数',
        icon: Wrench,
        colorClass: 'text-blue-600 dark:text-blue-400',
        bgClass: 'bg-blue-500/10 hover:bg-blue-500/15',
        borderClass: 'border-blue-500/20',
      },
      {
        name: '核心算法',
        icon: Cpu,
        colorClass: 'text-indigo-600 dark:text-indigo-400',
        bgClass: 'bg-indigo-500/10 hover:bg-indigo-500/15',
        borderClass: 'border-indigo-500/20',
      },
      {
        name: '组件封装',
        icon: Layers,
        colorClass: 'text-sky-600 dark:text-sky-400',
        bgClass: 'bg-sky-500/10 hover:bg-sky-500/15',
        borderClass: 'border-sky-500/20',
      },
      {
        name: '通用模板',
        icon: FileCode,
        colorClass: 'text-cyan-600 dark:text-cyan-400',
        bgClass: 'bg-cyan-500/10 hover:bg-cyan-500/15',
        borderClass: 'border-cyan-500/20',
      },
    ],
  },
  {
    id: 'ui',
    categoryName: '界面与排版',
    icon: Palette,
    tags: [
      {
        name: 'UI动效',
        icon: Sparkles,
        colorClass: 'text-purple-600 dark:text-purple-400',
        bgClass: 'bg-purple-500/10 hover:bg-purple-500/15',
        borderClass: 'border-purple-500/20',
      },
      {
        name: '样式排版',
        icon: Palette,
        colorClass: 'text-pink-600 dark:text-pink-400',
        bgClass: 'bg-pink-500/10 hover:bg-pink-500/15',
        borderClass: 'border-pink-500/20',
      },
      {
        name: '响应式',
        icon: Smartphone,
        colorClass: 'text-violet-600 dark:text-violet-400',
        bgClass: 'bg-violet-500/10 hover:bg-violet-500/15',
        borderClass: 'border-violet-500/20',
      },
    ],
  },
  {
    id: 'ops',
    categoryName: '质量与运维',
    icon: Sliders,
    tags: [
      {
        name: '性能优化',
        icon: Zap,
        colorClass: 'text-amber-600 dark:text-amber-400',
        bgClass: 'bg-amber-500/10 hover:bg-amber-500/15',
        borderClass: 'border-amber-500/20',
      },
      {
        name: 'Bug修复',
        icon: Bug,
        colorClass: 'text-rose-600 dark:text-rose-400',
        bgClass: 'bg-rose-500/10 hover:bg-rose-500/15',
        borderClass: 'border-rose-500/20',
      },
      {
        name: '踩坑排查',
        icon: Shield,
        colorClass: 'text-orange-600 dark:text-orange-400',
        bgClass: 'bg-orange-500/10 hover:bg-orange-500/15',
        borderClass: 'border-orange-500/20',
      },
      {
        name: '网络请求',
        icon: Globe,
        colorClass: 'text-emerald-600 dark:text-emerald-400',
        bgClass: 'bg-emerald-500/10 hover:bg-emerald-500/15',
        borderClass: 'border-emerald-500/20',
      },
      {
        name: '配置工程',
        icon: Sliders,
        colorClass: 'text-slate-600 dark:text-slate-400',
        bgClass: 'bg-slate-500/10 hover:bg-slate-500/15',
        borderClass: 'border-slate-500/20',
      },
    ],
  },
];

/** 预设标签快速扁平索引池 */
const PRESET_TAGS_MAP: Record<string, PresetTagItem> = {};
PRESET_TAG_CATEGORIES.forEach((cat) => {
  cat.tags.forEach((item) => {
    PRESET_TAGS_MAP[item.name.toLowerCase()] = item;
  });
});

/**
 * 根据标签名称智能匹配最合适的 SVG 矢量图标和语义色彩
 * 若未收录则依据语义关键词探测，缺省回退至 Tag 矢量图标
 */
export function getTagVisualMeta(tagName: string): PresetTagItem {
  const clean = tagName.trim().toLowerCase();
  if (PRESET_TAGS_MAP[clean]) {
    return PRESET_TAGS_MAP[clean];
  }

  // 语义关键词嗅探
  if (clean.includes('算法') || clean.includes('algo') || clean.includes('tree') || clean.includes('graph')) {
    return { name: tagName, icon: Cpu, colorClass: 'text-indigo-600 dark:text-indigo-400', bgClass: 'bg-indigo-500/10', borderClass: 'border-indigo-500/20' };
  }
  if (clean.includes('动效') || clean.includes('anim') || clean.includes('motion')) {
    return { name: tagName, icon: Sparkles, colorClass: 'text-purple-600 dark:text-purple-400', bgClass: 'bg-purple-500/10', borderClass: 'border-purple-500/20' };
  }
  if (clean.includes('性能') || clean.includes('perf') || clean.includes('speed') || clean.includes('fast')) {
    return { name: tagName, icon: Zap, colorClass: 'text-amber-600 dark:text-amber-400', bgClass: 'bg-amber-500/10', borderClass: 'border-amber-500/20' };
  }
  if (clean.includes('bug') || clean.includes('fix') || clean.includes('修复') || clean.includes('error')) {
    return { name: tagName, icon: Bug, colorClass: 'text-rose-600 dark:text-rose-400', bgClass: 'bg-rose-500/10', borderClass: 'border-rose-500/20' };
  }
  if (clean.includes('网络') || clean.includes('api') || clean.includes('http') || clean.includes('fetch')) {
    return { name: tagName, icon: Globe, colorClass: 'text-emerald-600 dark:text-emerald-400', bgClass: 'bg-emerald-500/10', borderClass: 'border-emerald-500/20' };
  }
  if (clean.includes('样式') || clean.includes('css') || clean.includes('style') || clean.includes('theme')) {
    return { name: tagName, icon: Palette, colorClass: 'text-pink-600 dark:text-pink-400', bgClass: 'bg-pink-500/10', borderClass: 'border-pink-500/20' };
  }

  // 默认中性色标签
  return {
    name: tagName,
    icon: Tag,
    colorClass: 'text-slate-600 dark:text-slate-400',
    bgClass: 'bg-slate-200/60 dark:bg-white/10',
    borderClass: 'border-slate-300/60 dark:border-white/10',
  };
}

/**
 * 解析逗号分隔的标签字符串为数组（兼容全角中文逗号与半角英文逗号，自动去重与过滤空值）
 */
export function parseTagsString(tagsStr: string | null | undefined): string[] {
  if (!tagsStr) return [];
  const list = tagsStr
    .split(/[,，]/)
    .map((t) => t.trim())
    .filter(Boolean);
  return Array.from(new Set(list));
}

/**
 * 将标签数组序列化为逗号分隔的字符串（符合底层 Room 数据库与 GitHub 索引规范）
 */
export function serializeTagsArray(tags: string[]): string {
  return Array.from(new Set(tags.map((t) => t.trim()).filter(Boolean))).join(',');
}

/**
 * 从当前所有活跃代码片段中提取去重并按使用频率（次数）倒序排序的历史标签
 */
export function extractVaultHistoryTags(snippets: Snippet[]): { name: string; count: number }[] {
  const countMap: Record<string, number> = {};

  snippets.forEach((snippet) => {
    const tags = parseTagsString(snippet.tags);
    tags.forEach((t) => {
      countMap[t] = (countMap[t] || 0) + 1;
    });
  });

  return Object.entries(countMap)
    .map(([name, count]) => ({ name, count }))
    .sort((a, b) => b.count - a.count);
}
