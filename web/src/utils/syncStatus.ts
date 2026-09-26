/**
 * ============================================================================
 * 代码片段云端同步状态判决器与徽标元数据解析器
 * 对齐手机端与 Web 端的 OCC 状态机，精确呈现每个片段的云端同频态
 * ============================================================================
 */

import { isRealGitSha } from '@/api/github';
import type { Snippet } from '@/types/snippet';
import type { MutationTask } from './idb';

/** 代码片段云端同步状态类型 */
export type SnippetSyncStatus = 'synced' | 'local_draft' | 'pending' | 'failed' | 'conflict';

export interface SyncStatusMeta {
  status: SnippetSyncStatus;
  label: string;
  tooltip: string;
  badgeClass: string;
  iconName: 'check' | 'cloud-off' | 'refresh' | 'alert' | 'git-fork';
}

/**
 * 根据代码片段的 SHA、标题特征及离线变更队列，综合裁决其实时同步状态
 *
 * @param snippet 目标代码片段
 * @param pendingTasks 当前内存或数据库中排队的变更任务清单
 */
export function getSnippetSyncStatus(
  snippet: Snippet,
  pendingTasks: MutationTask[] = []
): SnippetSyncStatus {
  // 1. 冲突分支判定
  if (snippet.title.includes('本地冲突备份') || snippet.tags?.includes('冲突备份')) {
    return 'conflict';
  }

  // 2. 队列中任务判定
  const matchedTask = pendingTasks.find((t) => t.path === snippet.path);
  if (matchedTask) {
    if (matchedTask.status === 'failed' || Boolean(matchedTask.lastError)) {
      return 'failed';
    }
    return 'pending';
  }

  // 3. 校验是否持有真实的 GitHub 40 位 Git Blob SHA
  if (!isRealGitSha(snippet.sha)) {
    return 'local_draft';
  }

  // 4. 正常已同频态
  return 'synced';
}

/**
 * 获取指定同步状态的视觉徽标配置元数据
 */
export function getSyncStatusMeta(status: SnippetSyncStatus): SyncStatusMeta {
  switch (status) {
    case 'local_draft':
      return {
        status: 'local_draft',
        label: '仅本地',
        tooltip: '此片段仅保存在当前浏览器本地，尚未推送到 GitHub 远端仓库',
        badgeClass: 'bg-amber-500/10 text-amber-600 dark:text-amber-400 border-amber-500/30',
        iconName: 'cloud-off',
      };
    case 'failed':
      return {
        status: 'failed',
        label: '同步失败',
        tooltip: '推送到远端时发生异常，请检查网络或点击手动重试',
        badgeClass: 'bg-rose-500/10 text-rose-600 dark:text-rose-400 border-rose-500/30 animate-pulse',
        iconName: 'alert',
      };
    case 'pending':
      return {
        status: 'pending',
        label: '同步中',
        tooltip: '正在后台队列排队静默同步至远端...',
        badgeClass: 'bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] border-blue-500/30',
        iconName: 'refresh',
      };
    case 'conflict':
      return {
        status: 'conflict',
        label: '冲突备份',
        tooltip: '多端并发修改冲突时自动生成的本地安全隔离副本',
        badgeClass: 'bg-purple-500/10 text-purple-600 dark:text-purple-400 border-purple-500/30',
        iconName: 'git-fork',
      };
    case 'synced':
    default:
      return {
        status: 'synced',
        label: '已同步',
        tooltip: '本地内容与 GitHub 云端版本 100% 同频',
        badgeClass: 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border-emerald-500/20',
        iconName: 'check',
      };
  }
}
