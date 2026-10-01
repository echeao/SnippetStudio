/**
 * ============================================================================
 * 代码片段版本变更检测引擎 (Change Detector)
 * 专为 VSCode 风格源代码管理 (Source Control) 打造
 * 核心目标：
 * 1. 毫秒级比对本地当前片段 (Working Tree) 与云端基准快照 (Baseline)
 * 2. 准确推导三种变更状态：已修改 (Modified)、新增/未跟踪 (Added/Untracked)、已删除 (Deleted)
 * 3. 统计增删行级差异度 (Lines Added / Deleted)，为 UI 徽章与 Diff 视窗提供元数据
 * ============================================================================
 */

import type { Snippet } from '@/types/snippet';
import { isRealGitSha } from '@/api/github';

/** 单项变更类型：M=已修改，A=新增，D=已删除 */
export type ChangeType = 'modified' | 'added' | 'deleted';

/** 变更项详情 */
export interface SnippetChange {
  /** 文件在仓库中的相对路径 (如 "snippets/tools/formatter.ts") */
  path: string;
  /** 变更类型 */
  type: ChangeType;
  /** 本地工作区当前片段（删除时为空） */
  localSnippet?: Snippet;
  /** 云端基准快照片段（新增时为空） */
  baselineSnippet?: Snippet;
  /** 片段标题 */
  title: string;
  /** 编程语言 */
  language: string;
  /** 差异统计（新增行数与删除行数） */
  addedLines: number;
  deletedLines: number;
}

/**
 * 高性能多重集 (Multiset) 行频次比对算法
 * 彻底消除基于原生 Set 差集导致的连续空行、单大括号等高频重复行被去重吞噬的严重缺陷
 * 复杂度：时间 O(N + M)，空间 O(N)，纯原生零额外开销
 */
function calculateLineDiffStats(oldText: string, newText: string): { added: number; deleted: number } {
  if (oldText === newText) return { added: 0, deleted: 0 };
  const oldLines = oldText ? oldText.split('\n') : [];
  const newLines = newText ? newText.split('\n') : [];

  if (oldLines.length === 0) return { added: newLines.length, deleted: 0 };
  if (newLines.length === 0) return { added: 0, deleted: oldLines.length };

  // 1. 统计旧文本每行出现的绝对频次（保留重复行数量）
  const oldFreq = new Map<string, number>();
  for (const line of oldLines) {
    oldFreq.set(line, (oldFreq.get(line) || 0) + 1);
  }

  // 2. 遍历新文本行，逐行冲销匹配行
  let matchedLines = 0;
  for (const line of newLines) {
    const count = oldFreq.get(line) || 0;
    if (count > 0) {
      matchedLines++;
      oldFreq.set(line, count - 1);
    }
  }

  // 3. 计算实际差异行数
  let added = Math.max(0, newLines.length - matchedLines);
  let deleted = Math.max(0, oldLines.length - matchedLines);

  // 兜底：若内容不同但行数差额为 0，保底标记为各 1 行变更
  if (added === 0 && deleted === 0 && oldText !== newText) {
    added = 1;
    deleted = 1;
  }

  return { added, deleted };
}

/** 规范化换行符，彻底抹平 Windows CRLF (\r\n) 与 POSIX/Git LF (\n) 的系统环境差异 */
function normalizeNewlines(str?: string): string {
  return (str || '').replace(/\r\n/g, '\n').replace(/\r/g, '\n');
}

/**
 * 计算当前本地工作区相对于云端基准的全部变更清单
 * @param localSnippets 本地当前全部片段
 * @param baselinesMap 远端基准快照字典 (key: path, value: Snippet)
 * @param isConnected 是否已成功连接 GitHub 远端仓库
 * @returns 排序后的变更项列表
 */
export function computeSnippetChanges(
  localSnippets: Snippet[],
  baselinesMap: Record<string, Snippet> = {},
  isConnected: boolean = true
): SnippetChange[] {
  // 🛡️ 核心防卫：未连接 GitHub 时，本地所有文件均为本地资产，不触发 Git 未提交变更推导，坚决杜绝“全部放弃”清空本地数据
  if (!isConnected) {
    return [];
  }

  const changes: SnippetChange[] = [];
  const localMap = new Map<string, Snippet>();

  for (const snippet of localSnippets) {
    localMap.set(snippet.path, snippet);
    const baseline = baselinesMap[snippet.path];

    if (!baseline || !isRealGitSha(snippet.sha)) {
      // 场景 1：远端无基准，或 SHA 属于未同步草稿 -> 视为新增 (Added)
      const lines = snippet.content ? snippet.content.split('\n').length : 0;
      changes.push({
        path: snippet.path,
        type: 'added',
        localSnippet: snippet,
        title: snippet.title,
        language: snippet.language,
        addedLines: lines,
        deletedLines: 0,
      });
    } else {
      // 场景 2：远端有基准，比对内容、标题或关键属性是否发生真实变化

      // 🛡️ 核心加固 1：Git Blob SHA 权威快速短路放行
      // 若双方均持有合法 40 位 Git SHA 且两者完全一致，代表底层 Git 资产内容绝对一致，直接认定无修改
      const hasBothRealSha = isRealGitSha(snippet.sha) && isRealGitSha(baseline.sha);
      const isShaIdentical = hasBothRealSha && snippet.sha === baseline.sha;

      // 仅在 SHA 不一致时，比对内容（强制标准化换行符，抹平跨端 CRLF 与 LF 差异）
      const isContentDiff = !isShaIdentical && normalizeNewlines(snippet.content) !== normalizeNewlines(baseline.content);

      // 目录与标签属性标准化比对
      const cleanLocalFolder = (snippet.folderPath || '').trim().replace(/^[/\\]+|[/\\]+$/g, '');
      const cleanBaselineFolder = (baseline.folderPath || '').trim().replace(/^[/\\]+|[/\\]+$/g, '');
      const isFolderDiff = cleanLocalFolder !== cleanBaselineFolder;
      const isTagsDiff = (snippet.tags || '').trim() !== (baseline.tags || '').trim();

      // 标题与语言比对（当 SHA 不一致时才比对；SHA 一致时远端标题由文件名反解，不能作为实质内容修改）
      const isTitleDiff = !isShaIdentical && (snippet.title || '').trim() !== (baseline.title || '').trim();
      const isLangDiff = !isShaIdentical && (snippet.language || '').trim().toLowerCase() !== (baseline.language || '').trim().toLowerCase();

      if (isContentDiff || isFolderDiff || isTagsDiff || isTitleDiff || isLangDiff) {
        const { added, deleted } = calculateLineDiffStats(
          normalizeNewlines(baseline.content),
          normalizeNewlines(snippet.content)
        );
        changes.push({
          path: snippet.path,
          type: 'modified',
          localSnippet: snippet,
          baselineSnippet: baseline,
          title: snippet.title,
          language: snippet.language,
          addedLines: added,
          deletedLines: deleted,
        });
      }
    }
  }

  // 场景 3：远端基准中存在，但本地已不存在 -> 视为已删除 (Deleted)
  for (const [path, baseline] of Object.entries(baselinesMap)) {
    if (!localMap.has(path)) {
      const lines = baseline.content ? baseline.content.split('\n').length : 0;
      changes.push({
        path,
        type: 'deleted',
        baselineSnippet: baseline,
        title: baseline.title,
        language: baseline.language,
        addedLines: 0,
        deletedLines: lines,
      });
    }
  }

  // 排序规则：修改在前，新增次之，删除最后；同类按标题排序
  const orderWeight: Record<ChangeType, number> = { modified: 0, added: 1, deleted: 2 };
  changes.sort((a, b) => {
    if (orderWeight[a.type] !== orderWeight[b.type]) {
      return orderWeight[a.type] - orderWeight[b.type];
    }
    return a.title.localeCompare(b.title, 'zh-CN');
  });

  return changes;
}
