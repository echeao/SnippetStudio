/**
 * ========================================
 * 极客资源管理器文件树组件 (FileTreeView)
 * 对标 Android 原生 ExplorerTreeView 架构设计：
 * 1. 递归虚拟树与多级嵌套树构建算法 (Multi-depth Tree Builder)
 * 2. 文件夹多级展开/折叠状态持久化与垂直对齐导轨虚线 (Indentation Guidelines)
 * 3. 代码片段叶子节点即时联动（点击高亮、语言色彩标签、双轨分屏直达）
 * 4. 一键全部展开 / 全部折叠极客快捷调度
 * ========================================
 */

import React, { useMemo, useState } from 'react';
import {
  ChevronRight, ChevronDown, Folder, FolderOpen,
  ChevronsDownUp, ChevronsUpDown,
  Star, Code2,
} from 'lucide-react';
import { Tooltip } from '@/components/ui';
import type { Snippet } from '@/types/snippet';
import { useAppStore } from '@/stores/appStore';
import { getLanguageColor } from '@/utils/language';

/** 树节点接口定义 */
export interface FileTreeFolderNode {
  type: 'folder';
  id: string;
  name: string;
  fullPath: string;
  depth: number;
  children: (FileTreeFolderNode | FileTreeLeafNode)[];
  totalSnippetCount: number;
}

export interface FileTreeLeafNode {
  type: 'file';
  id: string;
  name: string;
  fullPath: string;
  depth: number;
  snippet: Snippet;
}

export type FileTreeNode = FileTreeFolderNode | FileTreeLeafNode;

/** localStorage 存储树展开状态的键名 */
const STORAGE_KEY_EXPANDED_FOLDERS = 'snippet-studio-tree-expanded-folders';

/**
 * 将平铺的代码片段集合构建为多叉嵌套文件树
 */
function buildFileTree(snippets: Snippet[]): FileTreeNode[] {
  const rootFolders: Map<string, FileTreeFolderNode> = new Map();
  const rootFiles: FileTreeLeafNode[] = [];

  // 1. 遍历所有代码片段，构建或归入多层级目录
  for (const snippet of snippets) {
    const rawFolder = (snippet.folderPath || '').trim().replace(/^[/\\]+|[/\\]+$/g, '');

    // 未分类/根目录片段直接挂在根层级
    if (!rawFolder) {
      rootFiles.push({
        type: 'file',
        id: `file_${snippet.path}`,
        name: snippet.title || snippet.path.split('/').pop() || '未命名片段',
        fullPath: snippet.path,
        depth: 0,
        snippet,
      });
      continue;
    }

    // 多级目录按斜杠拆分（如 "Java/service/impl"）
    const parts = rawFolder.split(/[/\\]+/);
    let currentLevelMap = rootFolders;
    let accumulatedPath = '';
    let currentFolderNode: FileTreeFolderNode | null = null;

    for (let depth = 0; depth < parts.length; depth++) {
      const partName = parts[depth];
      accumulatedPath = accumulatedPath ? `${accumulatedPath}/${partName}` : partName;

      let folderNode = currentLevelMap.get(partName);
      if (!folderNode) {
        folderNode = {
          type: 'folder',
          id: `folder_${accumulatedPath}`,
          name: partName,
          fullPath: accumulatedPath,
          depth,
          children: [],
          totalSnippetCount: 0,
        };
        currentLevelMap.set(partName, folderNode);
      }

      currentFolderNode = folderNode;

      // 若非叶子目录，继续向下构建子 Map
      if (depth < parts.length - 1) {
        let nextMap = (folderNode as unknown as { _subMap?: Map<string, FileTreeFolderNode> })._subMap;
        if (!nextMap) {
          nextMap = new Map();
          (folderNode as unknown as { _subMap: Map<string, FileTreeFolderNode> })._subMap = nextMap;
        }
        currentLevelMap = nextMap;
      }
    }

    // 将代码片段实体挂载到当前深度的文件夹 children 下
    if (currentFolderNode) {
      currentFolderNode.children.push({
        type: 'file',
        id: `file_${snippet.path}`,
        name: snippet.title || snippet.path.split('/').pop() || '未命名片段',
        fullPath: snippet.path,
        depth: currentFolderNode.depth + 1,
        snippet,
      });
    }
  }

  /** 递归整理子目录与计算片段计数 */
  function finalizeFolderNode(node: FileTreeFolderNode): FileTreeFolderNode {
    const subMap = (node as unknown as { _subMap?: Map<string, FileTreeFolderNode> })._subMap;
    const subFolders: FileTreeFolderNode[] = subMap ? Array.from(subMap.values()).map(finalizeFolderNode) : [];

    // 分离当前文件夹直接包含的代码文件
    const directFiles = node.children.filter((c): c is FileTreeLeafNode => c.type === 'file');

    // 目录优先排序：文件夹按字母 A-Z，文件按更新时间降序或标题 A-Z
    subFolders.sort((a, b) => a.name.localeCompare(b.name, 'zh-CN'));
    directFiles.sort((a, b) => b.snippet.updatedAt - a.snippet.updatedAt);

    node.children = [...subFolders, ...directFiles];

    // 计算总数（直接文件 + 所有子文件夹的文件数）
    node.totalSnippetCount = directFiles.length + subFolders.reduce((sum, f) => sum + f.totalSnippetCount, 0);
    return node;
  }

  const finalizedRootFolders = Array.from(rootFolders.values()).map(finalizeFolderNode);
  finalizedRootFolders.sort((a, b) => a.name.localeCompare(b.name, 'zh-CN'));
  rootFiles.sort((a, b) => b.snippet.updatedAt - a.snippet.updatedAt);

  // 💡 人机工效学重构：若存在未指定所属目录的散落根片段，收拢至专属虚拟目录节点，根除侧边栏被海量文件冲散的问题
  if (rootFiles.length > 0) {
    const uncategorizedFolder: FileTreeFolderNode = {
      type: 'folder',
      id: 'folder___uncategorized__',
      name: '未归类片段',
      fullPath: '__uncategorized__',
      depth: 0,
      children: rootFiles.map((f) => ({ ...f, depth: 1 })),
      totalSnippetCount: rootFiles.length,
    };
    return [...finalizedRootFolders, uncategorizedFolder];
  }

  return finalizedRootFolders;
}

export default function FileTreeView() {
  const snippets = useAppStore((s) => s.snippets);
  const selectedSnippet = useAppStore((s) => s.selectedSnippet);
  const selectSnippet = useAppStore((s) => s.selectSnippet);
  const selectedFolder = useAppStore((s) => s.selectedFolder);
  const setSelectedFolder = useAppStore((s) => s.setSelectedFolder);

  // 1. 构建全量虚拟文件树
  const treeData = useMemo(() => buildFileTree(snippets), [snippets]);

  // 2. 文件夹展开状态管理（默认展开所有一级目录）
  const [expandedFolders, setExpandedFolders] = useState<Set<string>>(() => {
    try {
      const saved = localStorage.getItem(STORAGE_KEY_EXPANDED_FOLDERS);
      if (saved) {
        return new Set(JSON.parse(saved));
      }
    } catch { /* 忽略读取异常 */ }

    // 默认全展开一级目录
    const initial = new Set<string>();
    for (const item of treeData) {
      if (item.type === 'folder') {
        initial.add(item.fullPath);
      }
    }
    return initial;
  });

  // 持久化展开折叠状态
  const updateExpanded = (newSet: Set<string>) => {
    setExpandedFolders(newSet);
    try {
      localStorage.setItem(STORAGE_KEY_EXPANDED_FOLDERS, JSON.stringify(Array.from(newSet)));
    } catch { /* 忽略 */ }
  };

  /** 切换单个文件夹的展开/折叠 */
  const toggleFolder = (fullPath: string, e: React.MouseEvent) => {
    e.stopPropagation();
    const next = new Set(expandedFolders);
    if (next.has(fullPath)) {
      next.delete(fullPath);
    } else {
      next.add(fullPath);
    }
    updateExpanded(next);
  };

  /** 全部展开 */
  const expandAll = () => {
    const all = new Set<string>();
    function collect(nodes: FileTreeNode[]) {
      for (const n of nodes) {
        if (n.type === 'folder') {
          all.add(n.fullPath);
          collect(n.children);
        }
      }
    }
    collect(treeData);
    updateExpanded(all);
  };

  /** 全部折叠 */
  const collapseAll = () => {
    updateExpanded(new Set());
  };

  /**
   * 递归渲染树节点
   */
  const renderTreeNode = (node: FileTreeNode) => {
    if (node.type === 'folder') {
      const isExpanded = expandedFolders.has(node.fullPath);
      const isFolderFilterActive = selectedFolder === node.fullPath;

      return (
        <div key={node.id} className="flex flex-col select-none">
          {/* 文件夹主控条 */}
          <div
            onClick={() => {
              // 单击展开/折叠，并同步过滤主工作区
              setSelectedFolder(isFolderFilterActive ? null : node.fullPath);
              const next = new Set(expandedFolders);
              if (isExpanded && isFolderFilterActive) {
                next.delete(node.fullPath);
              } else {
                next.add(node.fullPath);
              }
              updateExpanded(next);
            }}
            style={{ paddingLeft: `${node.depth * 12 + 6}px` }}
            className={`group flex items-center gap-1.5 py-1.5 pr-2 rounded-xl text-xs transition-all cursor-pointer ${
              isFolderFilterActive
                ? 'bg-blue-500/15 text-blue-600 dark:text-blue-400 font-bold ring-1 ring-blue-500/30'
                : 'text-slate-700 dark:text-slate-300 hover:bg-slate-200/50 dark:hover:bg-white/[0.04] font-medium'
            }`}
          >
            {/* 折叠小箭头 */}
            <button
              type="button"
              onClick={(e) => toggleFolder(node.fullPath, e)}
              className="p-0.5 rounded-md hover:bg-slate-300/50 dark:hover:bg-white/10 text-slate-400 hover:text-slate-700 dark:hover:text-slate-200 transition-colors"
            >
              {isExpanded ? (
                <ChevronDown className="h-3.5 w-3.5" />
              ) : (
                <ChevronRight className="h-3.5 w-3.5" />
              )}
            </button>

            {/* 文件夹图标 */}
            {isExpanded ? (
              <FolderOpen className="h-4 w-4 shrink-0 text-amber-500" />
            ) : (
              <Folder className="h-4 w-4 shrink-0 text-amber-500/80" />
            )}

            {/* 文件夹名称 */}
            <span className="truncate flex-1 font-sans min-w-0 whitespace-nowrap">{node.name}</span>

            {/* 数量角标 */}
            <span className="text-[0.68rem] text-slate-400 dark:text-slate-500 font-tabular font-semibold px-1 rounded shrink-0 whitespace-nowrap">
              {node.totalSnippetCount}
            </span>
          </div>

          {/* 子节点递归树（带垂直导向线） */}
          {isExpanded && node.children.length > 0 && (
            <div
              style={{ marginLeft: `${node.depth * 12 + 12}px` }}
              className="flex flex-col border-l border-slate-200/80 dark:border-white/8 pl-1 my-0.5"
            >
              {node.children.map(renderTreeNode)}
            </div>
          )}
        </div>
      );
    }

    // ── 代码片段文件叶子节点 ──
    const isSelected = selectedSnippet?.path === node.snippet.path;
    const langColor = getLanguageColor(node.snippet.language);

    return (
      <div
        key={node.id}
        onClick={() => selectSnippet(node.snippet)}
        style={{ paddingLeft: `${node.depth === 0 ? 10 : 8}px` }}
        className={`group relative flex items-center gap-2 py-1.5 pr-2 rounded-xl text-xs transition-all cursor-pointer whitespace-nowrap overflow-hidden ${
          isSelected
            ? 'bg-blue-500/15 text-blue-600 dark:text-[#58a6ff] font-semibold ring-1 ring-blue-500/30'
            : 'text-slate-600 dark:text-slate-400 hover:bg-slate-200/50 dark:hover:bg-white/[0.04] hover:text-slate-900 dark:hover:text-slate-200 font-medium'
        }`}
        title={`${node.name} (${node.snippet.language})`}
      >
        {/* 左侧微指示亮条，与中栏分屏卡片视觉共振 */}
        {isSelected && (
          <span className="absolute left-0 top-1.5 bottom-1.5 w-0.5 rounded-r-full bg-blue-600 dark:bg-[#58a6ff]" />
        )}

        {/* 语言识别微晶色彩指示微点：柔化侵略性，消除虚警误判 */}
        <span
          className="h-1.5 w-1.5 shrink-0 rounded-full opacity-75 group-hover:opacity-100 ring-1 ring-black/10 dark:ring-white/20 transition-all duration-150"
          style={{ backgroundColor: langColor }}
        />

        {/* 文件标题 */}
        <span className="truncate flex-1 font-sans min-w-0 whitespace-nowrap">{node.name}</span>

        {/* 收藏星标 */}
        {node.snippet.starred && (
          <Star className="h-3 w-3 shrink-0 fill-amber-400 text-amber-500" />
        )}
      </div>
    );
  };

  return (
    <div className="flex flex-col select-none">
      {/* ── 文件树顶栏工具条 ── */}
      <div className="flex items-center justify-between px-3 py-1.5 text-slate-500 dark:text-slate-400">
        <div className="flex items-center gap-1.5">
          <Code2 className="h-3.5 w-3.5 text-blue-500" />
          <span className="text-[0.72rem] font-bold uppercase tracking-wider text-slate-500 dark:text-slate-400">
            极客文件树
          </span>
        </div>

        {/* 全部展开 / 全部收起快捷按钮 */}
        <div className="flex items-center gap-0.5">
          <Tooltip content="全部展开">
            <button
              type="button"
              onClick={expandAll}
              className="p-1 rounded-md text-slate-400 hover:text-slate-700 hover:bg-slate-200/60 dark:hover:text-slate-200 dark:hover:bg-white/10 transition-colors cursor-pointer"
            >
              <ChevronsUpDown className="h-3.5 w-3.5" />
            </button>
          </Tooltip>

          <Tooltip content="全部折叠">
            <button
              type="button"
              onClick={collapseAll}
              className="p-1 rounded-md text-slate-400 hover:text-slate-700 hover:bg-slate-200/60 dark:hover:text-slate-200 dark:hover:bg-white/10 transition-colors cursor-pointer"
            >
              <ChevronsDownUp className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
        </div>
      </div>

      {/* ── 树形视窗滚动流 ── */}
      <div className="flex flex-col gap-0.5 px-2 mt-1">
        {treeData.length > 0 ? (
          treeData.map(renderTreeNode)
        ) : (
          <div className="px-3 py-4 text-center text-xs text-slate-400">
            暂无代码片段
          </div>
        )}
      </div>
    </div>
  );
}
