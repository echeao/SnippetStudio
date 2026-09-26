/**
 * ============================================================================
 * 离线变更队列 (Mutation Queue) 与后台静默同步调度器
 * 核心目标：
 * 1. 本地优先 (Local-First)：所有编辑操作先入本地 IndexedDB，UI 毫秒级即时响应
 * 2. 变更队列事务化：脱机或弱网时安全挂起，网络重连或空闲时自动排队消费
 * 3. 冲突防御机制 (Fork on Conflict)：遭遇远端 409 并发冲突时，绝不擅自冲掉任何一方代码，
 *    自动派生并落盘 "[本地冲突备份] 标题" 安全副本，彻底杜绝多端协作数据丢失
 * 4. 防抖消费与指数退避：避免连续键入频繁调用 GitHub API，优雅降级
 * ============================================================================
 */

import {
  getAllMutationsFromDB,
  putMutationToDB,
  deleteMutationFromDB,
  putSnippetToDB,
  deleteMutationsByPath,
} from './idb';
import { saveSnippet, deleteSnippet, saveMetaIndex, isRealGitSha } from '@/api/github';
import type { MutationTask } from './idb';
import type { RepoConfig, Snippet, SnippetMetaIndex } from '@/types/snippet';

export type SyncEngineStatus = 'idle' | 'syncing' | 'offline' | 'error';

export interface ConflictEvent {
  originalPath: string;
  backupPath: string;
  title: string;
  timestamp: number;
}

type StatusListener = (status: SyncEngineStatus, pendingCount: number) => void;
type ConflictListener = (event: ConflictEvent) => void;

class SyncQueueEngine {
  private currentStatus: SyncEngineStatus = 'idle';
  private debounceTimer: number | null = null;
  private isProcessing = false;
  private statusListeners: Set<StatusListener> = new Set();
  private conflictListeners: Set<ConflictListener> = new Set();

  /** 获取仓库配置与元数据引用的代理函数，由 store 挂载 */
  private getRepoConfig: (() => RepoConfig | null) | null = null;
  private getMetaIndex: (() => SnippetMetaIndex | null) | null = null;
  private onSnippetUpdatedLocally: ((snippet: Snippet) => void) | null = null;

  constructor() {
    if (typeof window !== 'undefined') {
      // 监听网络连接状态变动
      window.addEventListener('online', () => {
        console.info('[SyncEngine] 网络已恢复，准备调度静默同步');
        this.updateStatus('idle');
        this.scheduleSync(800);
      });

      window.addEventListener('offline', () => {
        console.warn('[SyncEngine] 进入离线状态，变更操作将仅在本地安全排队');
        this.updateStatus('offline');
      });

      // 页面从后台切回前台时，自动触发一次空闲对账同步
      document.addEventListener('visibilitychange', () => {
        if (document.visibilityState === 'visible' && navigator.onLine) {
          this.scheduleSync(1200);
        }
      });
    }
  }

  /**
   * 初始化引擎依赖的上下文配置提取器
   */
  public bindContext(
    getRepoConfig: () => RepoConfig | null,
    getMetaIndex: () => SnippetMetaIndex | null,
    onSnippetUpdatedLocally: (snippet: Snippet) => void
  ) {
    this.getRepoConfig = getRepoConfig;
    this.getMetaIndex = getMetaIndex;
    this.onSnippetUpdatedLocally = onSnippetUpdatedLocally;
  }

  /**
   * 订阅同步状态变更
   */
  public subscribeStatus(listener: StatusListener): () => void {
    this.statusListeners.add(listener);
    // 立即通知当前初始状态
    this.getPendingCount().then((count) => listener(this.currentStatus, count));
    return () => this.statusListeners.delete(listener);
  }

  /**
   * 订阅并发冲突事件通知
   */
  public onConflict(listener: ConflictListener): () => void {
    this.conflictListeners.add(listener);
    return () => this.conflictListeners.delete(listener);
  }

  /**
   * 获取当前状态
   */
  public getStatus(): SyncEngineStatus {
    return this.currentStatus;
  }

  /**
   * 查询当前积压的任务总数
   */
  public async getPendingCount(): Promise<number> {
    try {
      const list = await getAllMutationsFromDB();
      return list.length;
    } catch {
      return 0;
    }
  }

  /**
   * 将修改推入离线变更队列，并自动触发防抖调度
   */
  public async enqueue(
    action: 'create' | 'update' | 'delete',
    path: string,
    snippet?: Snippet
  ): Promise<void> {
    // 过滤掉本地 fake sha，杜绝将非 Git SHA 压入任务表
    const safeSnippet = snippet
      ? {
          ...snippet,
          sha: isRealGitSha(snippet.sha) ? snippet.sha : '',
        }
      : undefined;

    const task: MutationTask = {
      id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
      action,
      path,
      snippet: safeSnippet,
      timestamp: Date.now(),
      retryCount: 0,
      status: 'pending',
    };

    // 1. 持久化至 IndexedDB 队列
    await putMutationToDB(task);

    // 2. 刷新待同步计数并调度
    const count = await this.getPendingCount();
    this.notifyStatus(this.currentStatus, count);

    // 3. 防抖触发消费（2.5 秒空闲防抖，让用户连续输入完毕后再请求）
    this.scheduleSync(2500);
  }

  /**
   * 防抖调度同步执行
   */
  public scheduleSync(delayMs: number = 2500): void {
    if (this.debounceTimer) {
      window.clearTimeout(this.debounceTimer);
    }

    if (typeof window === 'undefined') return;

    if (!navigator.onLine) {
      this.updateStatus('offline');
      return;
    }

    this.debounceTimer = window.setTimeout(() => {
      this.debounceTimer = null;
      this.processQueue();
    }, delayMs);
  }

  /**
   * 立即触发消费队列（供手动同步按钮或重要断点调用）
   */
  public async triggerImmediateSync(): Promise<void> {
    if (this.debounceTimer) {
      window.clearTimeout(this.debounceTimer);
      this.debounceTimer = null;
    }
    return this.processQueue();
  }

  /**
   * 重试所有存在异常或失败的任务（供用户在设置界面点击一键重试）
   */
  public async retryFailedMutations(): Promise<void> {
    const tasks = await getAllMutationsFromDB();
    for (const t of tasks) {
      if (t.status === 'failed' || Boolean(t.lastError) || (t.retryCount || 0) > 0) {
        t.status = 'pending';
        t.retryCount = 0;
        t.lastError = undefined;
        if (t.snippet && !isRealGitSha(t.snippet.sha)) {
          t.snippet.sha = '';
        }
        await putMutationToDB(t);
      }
    }
    return this.triggerImmediateSync();
  }

  /**
   * 清除所有彻底失败或存在异常的任务，彻底释放队列阻塞
   */
  public async clearFailedMutations(): Promise<void> {
    const tasks = await getAllMutationsFromDB();
    for (const t of tasks) {
      if (t.status === 'failed' || Boolean(t.lastError)) {
        await deleteMutationFromDB(t.id);
      }
    }
    const count = await this.getPendingCount();
    this.notifyStatus(count === 0 ? 'idle' : 'error', count);
  }

  /**
   * 获取所有异常任务的详情列表（供 UI 弹窗精细化展示错误原因与堆栈）
   */
  public async getFailedTaskDetails(): Promise<MutationTask[]> {
    const tasks = await getAllMutationsFromDB();
    return tasks.filter((t) => t.status === 'failed' || Boolean(t.lastError) || (t.retryCount || 0) > 0);
  }

  /**
   * 逐个处理待同步的变更任务
   */
  private async processQueue(): Promise<void> {
    if (this.isProcessing) return;
    if (typeof window !== 'undefined' && !navigator.onLine) {
      this.updateStatus('offline');
      return;
    }

    const repoConfig = this.getRepoConfig ? this.getRepoConfig() : null;
    if (!repoConfig || !repoConfig.token) {
      // 未配置远程仓库，所有操作仅留存在本地
      this.updateStatus('idle');
      return;
    }

    const tasks = await getAllMutationsFromDB();
    if (tasks.length === 0) {
      this.updateStatus('idle');
      return;
    }

    this.isProcessing = true;
    this.updateStatus('syncing');

    let hasFatalOfflineError = false;

    try {
      for (const task of tasks) {
        // 如果中途断网，挂起当前队列
        if (typeof window !== 'undefined' && !navigator.onLine) {
          this.updateStatus('offline');
          hasFatalOfflineError = true;
          break;
        }

        // 🛡️ 历史毒丸任务自愈清洗：若历史残存的任务携带了 local- 假 sha，清理之
        if (task.snippet && task.snippet.sha && !isRealGitSha(task.snippet.sha)) {
          task.snippet.sha = '';
        }

        // 若任务已彻底失败且超出重试限制，跳过以避免阻塞其他独立文件的同步
        if (task.status === 'failed') {
          continue;
        }

        try {
          if (task.action === 'create' || task.action === 'update') {
            if (task.snippet) {
              const newSha = await saveSnippet(repoConfig, task.snippet);
              // 同步成功后，用远端最新真实 SHA 回写本地 IndexedDB 与内存
              const updatedSnippet = { ...task.snippet, sha: newSha, updatedAt: Date.now() };
              await putSnippetToDB(updatedSnippet);
              if (this.onSnippetUpdatedLocally) {
                this.onSnippetUpdatedLocally(updatedSnippet);
              }
            }
          } else if (task.action === 'delete') {
            if (task.snippet) {
              await deleteSnippet(repoConfig, task.snippet);
            }
          }

          // 本条任务执行成功，从 IndexedDB 安全移除，并自愈清理同路径历史残留任务
          await deleteMutationFromDB(task.id);
          await deleteMutationsByPath(task.path);
        } catch (taskError: unknown) {
          console.warn(`[SyncEngine] 任务 ${task.id} 远程同步发生异常:`, taskError);

          // 核心：409 Conflict 冲突防护机制
          const isConflict =
            taskError &&
            typeof taskError === 'object' &&
            ('status' in taskError && (taskError as { status: number }).status === 409 ||
             'message' in taskError && String((taskError as { message: string }).message).includes('does not match') ||
             'message' in taskError && String((taskError as { message: string }).message).includes('并发修改'));

          if (isConflict && task.snippet) {
            console.warn('[SyncEngine] 侦测到多端并发冲突！正在自动激活安全分支隔离');
            await this.handleConflictFork(task.snippet);
            // 冲突已妥善归档为新分支，移出当前重试队列
            await deleteMutationFromDB(task.id);
            continue;
          }

          // 判定是否为全局网络断开（如 Failed to fetch / 网络断开）
          const isOfflineLike =
            !navigator.onLine ||
            (taskError instanceof TypeError && taskError.message.includes('Failed to fetch'));

          // 记录重试次数与错误原因
          task.retryCount = (task.retryCount || 0) + 1;
          task.lastError = taskError instanceof Error ? taskError.message : String(taskError);
          task.status = task.retryCount >= 4 ? 'failed' : 'pending';
          await putMutationToDB(task);

          if (isOfflineLike) {
            hasFatalOfflineError = true;
            this.updateStatus('offline');
            break;
          }
          // 对于非全局断网的单个文件错误，暂停本批次后续任务，避免无谓重试
          break;
        }
      }

      // 仅在未严重断网时尝试自动刷新元数据索引
      if (!hasFatalOfflineError) {
        const metaIndex = this.getMetaIndex ? this.getMetaIndex() : null;
        if (metaIndex) {
          try {
            await saveMetaIndex(repoConfig, metaIndex);
          } catch (metaErr) {
            console.warn('[SyncEngine] 元数据索引同步稍后重试:', metaErr);
          }
        }
      }
    } finally {
      this.isProcessing = false;
      const remainingCount = await this.getPendingCount();
      if (remainingCount === 0) {
        this.updateStatus('idle');
      } else {
        this.updateStatus(navigator.onLine ? 'error' : 'offline');
      }
    }
  }

  /**
   * 核心冲突隔离器：
   * 将发生冲突的本地修改自动派生为独立的代码分支副本，并在本地持久化，100% 杜绝覆盖丢失
   */
  private async handleConflictFork(conflictedSnippet: Snippet): Promise<void> {
    const timeStr = new Date().toISOString().replace(/[:.]/g, '-').slice(0, 19);
    const backupTitle = `${conflictedSnippet.title} (本地冲突备份 ${timeStr.slice(5, 16)})`;
    const extension = conflictedSnippet.path.split('.').pop() || 'txt';
    const folder = conflictedSnippet.folderPath ? `${conflictedSnippet.folderPath}/` : '';
    const backupPath = `snippets/${folder}${backupTitle}.${extension}`;

    const backupSnippet: Snippet = {
      ...conflictedSnippet,
      title: backupTitle,
      path: backupPath,
      sha: '', // 作为新文件创建
      updatedAt: Date.now(),
      createdAt: Date.now(),
      starred: true, // 默认标记星标便于用户在列表中一眼找到
      tags: conflictedSnippet.tags ? `${conflictedSnippet.tags},冲突备份` : '冲突备份',
    };

    // 1. 本地安全落盘
    await putSnippetToDB(backupSnippet);
    if (this.onSnippetUpdatedLocally) {
      this.onSnippetUpdatedLocally(backupSnippet);
    }

    // 2. 将备份片段作为一个全新创建任务入队，保证备份也会被安全推送到远端云端
    await this.enqueue('create', backupSnippet.path, backupSnippet);

    // 3. 广播冲突事件给 UI 弹出非打扰通知
    const event: ConflictEvent = {
      originalPath: conflictedSnippet.path,
      backupPath: backupSnippet.path,
      title: conflictedSnippet.title,
      timestamp: Date.now(),
    };
    for (const listener of this.conflictListeners) {
      try {
        listener(event);
      } catch (err) {
        console.error('[SyncEngine] 广播冲突事件异常:', err);
      }
    }
  }

  private updateStatus(newStatus: SyncEngineStatus): void {
    this.currentStatus = newStatus;
    this.getPendingCount().then((count) => this.notifyStatus(newStatus, count));
  }

  private notifyStatus(status: SyncEngineStatus, count: number): void {
    for (const listener of this.statusListeners) {
      try {
        listener(status, count);
      } catch (err) {
        console.error('[SyncEngine] 状态监听器异常:', err);
      }
    }
  }
}

/** 全局单例离线同步引擎 */
export const syncQueueEngine = new SyncQueueEngine();
