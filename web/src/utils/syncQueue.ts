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

export const STORAGE_KEY_SYNC_MODE = 'snippet-studio-sync-mode';
const STORAGE_KEY_META_DIRTY = 'snippet-studio-meta-index-dirty';

class SyncQueueEngine {
  private currentStatus: SyncEngineStatus = 'idle';
  private debounceTimer: number | null = null;
  private isProcessing = false;
  private metaIndexDirty: boolean = (() => {
    try {
      return typeof localStorage !== 'undefined' && localStorage.getItem(STORAGE_KEY_META_DIRTY) === '1';
    } catch {
      return false;
    }
  })();
  private statusListeners: Set<StatusListener> = new Set();
  private conflictListeners: Set<ConflictListener> = new Set();

  /** 
   * 是否开启自动后台提交同步（默认 false 遵循 VSCode 源码管理手动提交模式）
   * 开启时：保存后 2.5s 自动向 GitHub 提交推送；
   * 关闭时：本地保存仅安全暂存入队，由用户在源码管理面板查看 Diff 并手动提交。
   */
  private isAutoSyncEnabled: boolean = (() => {
    try {
      return localStorage.getItem(STORAGE_KEY_SYNC_MODE) === 'auto';
    } catch {
      return false;
    }
  })();

  /** 获取仓库配置与元数据引用的代理函数，由 store 挂载 */
  private getRepoConfig: (() => RepoConfig | null) | null = null;
  private getMetaIndex: (() => SnippetMetaIndex | null) | null = null;
  private onSnippetUpdatedLocally: ((snippet: Snippet) => void) | null = null;
  private onSnippetDeletedLocally: ((path: string) => void) | null = null;
  private onCommitPushed: ((sha: string) => void) | null = null;

  constructor() {
    if (typeof window !== 'undefined') {
      // 监听网络连接状态变动
      window.addEventListener('online', () => {
        console.info('[SyncEngine] 网络已恢复');
        this.updateStatus('idle');
        if (this.isAutoSyncEnabled) {
          this.scheduleSync(800);
        }
      });

      window.addEventListener('offline', () => {
        console.warn('[SyncEngine] 进入离线状态，变更操作将仅在本地安全排队');
        this.updateStatus('offline');
      });

      // 页面从后台切回前台时，仅在自动模式下触发空闲对账
      document.addEventListener('visibilitychange', () => {
        if (document.visibilityState === 'visible' && navigator.onLine && this.isAutoSyncEnabled) {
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
    onSnippetUpdatedLocally: (snippet: Snippet) => void,
    onSnippetDeletedLocally?: (path: string) => void,
    onCommitPushed?: (sha: string) => void
  ) {
    this.getRepoConfig = getRepoConfig;
    this.getMetaIndex = getMetaIndex;
    this.onSnippetUpdatedLocally = onSnippetUpdatedLocally;
    this.onSnippetDeletedLocally = onSnippetDeletedLocally || null;
    this.onCommitPushed = onCommitPushed || null;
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
   * 将修改推入离线变更队列，自动执行同路径任务幂等合并并根据模式调度
   * @param action 操作类型
   * @param path 目标片段相对路径
   * @param snippet 代码片段实体
   * @param commitMessage 可选的自定义提交说明
   */
  public async enqueue(
    action: 'create' | 'update' | 'delete',
    path: string,
    snippet?: Snippet,
    commitMessage?: string
  ): Promise<void> {
    // 过滤掉本地 fake sha，杜绝将非 Git SHA 压入任务表
    const safeSnippet = snippet
      ? {
          ...snippet,
          sha: isRealGitSha(snippet.sha) ? snippet.sha : '',
        }
      : undefined;

    // 🛡️ 核心加固：任务路径级幂等折叠合并 (Task Upsert by Path)
    // 彻底解决用户连续按保存堆积多条任务、提交时因旧 SHA 导致自伤性 409 冲突的致命缺陷
    const existingTasks = await getAllMutationsFromDB();
    const existing = existingTasks.find((t) => t.path === path && t.status === 'pending');

    if (existing) {
      if (action === 'delete') {
        if (existing.action === 'create') {
          // 本地新建且从未同步上云的代码：本地删除后直接移除队列任务，无需再向云端发送冗余 delete 请求
          await deleteMutationFromDB(existing.id);
          const count = await this.getPendingCount();
          this.notifyStatus(this.currentStatus, count);
          return;
        }
        existing.action = 'delete';
        existing.snippet = safeSnippet;
        existing.timestamp = Date.now();
        if (commitMessage) existing.commitMessage = commitMessage;
        await putMutationToDB(existing);
      } else {
        // update 或 create：原地合并更新内容与时间戳
        existing.snippet = safeSnippet;
        existing.timestamp = Date.now();
        if (commitMessage) existing.commitMessage = commitMessage;
        await putMutationToDB(existing);
      }
    } else {
      const task: MutationTask = {
        id: `${Date.now()}-${Math.random().toString(36).slice(2, 7)}`,
        action,
        path,
        snippet: safeSnippet,
        timestamp: Date.now(),
        retryCount: 0,
        status: 'pending',
        commitMessage,
      };
      await putMutationToDB(task);
    }

    // 2. 刷新待同步计数并调度
    const count = await this.getPendingCount();
    this.notifyStatus(this.currentStatus, count);

    // 3. 仅在自动同步模式下触发消费（2.5 秒空闲防抖）；手动模式下仅排队记录，等待用户在源码管理面板提交
    if (this.isAutoSyncEnabled) {
      this.scheduleSync(2500);
    }
  }

  /**
   * 查询当前是否处于自动后台同步模式
   */
  public isAutoSync(): boolean {
    return this.isAutoSyncEnabled;
  }

  /**
   * 动态切换自动同步模式 / 手动 VSCode 提交模式
   * @param enabled 是否开启自动提交
   */
  public setAutoSync(enabled: boolean): void {
    this.isAutoSyncEnabled = enabled;
    try {
      localStorage.setItem(STORAGE_KEY_SYNC_MODE, enabled ? 'auto' : 'manual');
    } catch { /* 忽略 */ }

    if (enabled) {
      this.scheduleSync(1000);
    } else if (this.debounceTimer) {
      window.clearTimeout(this.debounceTimer);
      this.debounceTimer = null;
    }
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
   * 立即触发消费队列（供手动同步按钮、源码管理提交或重要断点调用）
   * @param defaultCommitMessage 可选的全局默认提交说明
   */
  public async triggerImmediateSync(defaultCommitMessage?: string): Promise<void> {
    if (this.debounceTimer) {
      window.clearTimeout(this.debounceTimer);
      this.debounceTimer = null;
    }
    return this.processQueue(defaultCommitMessage);
  }

  /**
   * 将所有失败或存在异常的任务重置为 pending 状态（纯状态重置，不抢占触发同步）
   */
  public async resetFailedTasks(): Promise<void> {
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
  }

  /**
   * 重试所有存在异常或失败的任务（供用户在设置界面点击一键重试）
   * @param defaultCommitMessage 可选的全局默认提交说明
   */
  public async retryFailedMutations(defaultCommitMessage?: string): Promise<void> {
    await this.resetFailedTasks();
    return this.triggerImmediateSync(defaultCommitMessage);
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
  private async processQueue(defaultCommitMessage?: string): Promise<void> {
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
    let pushedAnyTask = false;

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
              const commitMsg = task.commitMessage || defaultCommitMessage;
              const newSha = await saveSnippet(repoConfig, task.snippet, commitMsg);
              // 同步成功后，用远端最新真实 SHA 回写本地 IndexedDB 与内存
              const updatedSnippet = { ...task.snippet, sha: newSha, updatedAt: Date.now() };
              await putSnippetToDB(updatedSnippet);
              if (this.onSnippetUpdatedLocally) {
                this.onSnippetUpdatedLocally(updatedSnippet);
              }
            }
          } else if (task.action === 'delete') {
            if (task.snippet) {
              const commitMsg = task.commitMessage || defaultCommitMessage;
              await deleteSnippet(repoConfig, task.snippet, commitMsg);
              if (this.onSnippetDeletedLocally) {
                this.onSnippetDeletedLocally(task.path);
              }
            }
          }

          // 本条任务执行成功，从 IndexedDB 安全移除，并自愈清理同路径历史残留任务
          pushedAnyTask = true;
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

      // 元数据索引仅在未严重断网时刷新；本轮有实际推送或上一轮遗留脏标记才写入，
      // 写失败必须保留脏标记，交由下次 drain 重试，否则标签/星标变更会被静默丢弃。
      if (!hasFatalOfflineError && (pushedAnyTask || this.metaIndexDirty)) {
        const metaIndex = this.getMetaIndex ? this.getMetaIndex() : null;
        if (metaIndex) {
          try {
            const newCommitSha = await saveMetaIndex(repoConfig, metaIndex);
            if (newCommitSha && this.onCommitPushed) {
              this.onCommitPushed(newCommitSha);
            }
            this.setMetaIndexDirty(false);
          } catch (metaErr) {
            this.setMetaIndexDirty(true);
            console.warn('[SyncEngine] 元数据索引写入失败，已标记待重试:', metaErr);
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

  private setMetaIndexDirty(dirty: boolean): void {
    this.metaIndexDirty = dirty;
    try {
      if (typeof localStorage === 'undefined') return;
      if (dirty) localStorage.setItem(STORAGE_KEY_META_DIRTY, '1');
      else localStorage.removeItem(STORAGE_KEY_META_DIRTY);
    } catch {}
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
