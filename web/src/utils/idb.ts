/**
 * ============================================================================
 * 本地优先 (Local-First) IndexedDB 持久化引擎
 * 核心目标：
 * 1. 突破 localStorage 5MB 配额瓶颈，支持海量代码片段与高频离线读写
 * 2. 异步非阻塞 IO，彻底根除主线程大 JSON 序列化掉帧
 * 3. 支撑离线变更队列 (Mutation Queue) 与平滑数据迁移
 * 4. 保持依赖克制：纯原生 Web 标准 API，零外部重型依赖
 * ============================================================================
 */

import type { Snippet, SnippetMetaIndex } from '@/types/snippet';

const DB_NAME = 'SnippetStudioDB';
const DB_VERSION = 1;

/** 数据表 (ObjectStore) 键名枚举 */
export const STORE_SNIPPETS = 'snippets';
export const STORE_METADATA = 'metadata';
export const STORE_MUTATIONS = 'mutation_queue';

/** 离线变更任务结构定义 */
export interface MutationTask {
  /** 任务唯一 ID (UUID 或时间戳组合) */
  id: string;
  /** 操作类型：创建、更新或删除 */
  action: 'create' | 'update' | 'delete';
  /** 操作的目标文件相对路径 (如 "snippets/tools/formatter.ts") */
  path: string;
  /** 发生变更时的完整代码片段快照（删除操作可为空） */
  snippet?: Snippet;
  /** 产生变更的毫秒时间戳 */
  timestamp: number;
  /** 重试计数器 */
  retryCount: number;
  /** 任务状态 */
  status: 'pending' | 'syncing' | 'failed';
  /** 最近一次失败的错误原因 */
  lastError?: string;
  /** 用户在源码管理面板指定的自定义 Commit Message 说明 */
  commitMessage?: string;
}

let dbInstancePromise: Promise<IDBDatabase> | null = null;

/**
 * 获取或初始化 IndexedDB 单例连接
 */
export function getDB(): Promise<IDBDatabase> {
  if (dbInstancePromise) {
    return dbInstancePromise;
  }

  dbInstancePromise = new Promise((resolve, reject) => {
    // 检查运行环境是否支持 IndexedDB
    if (typeof window === 'undefined' || !window.indexedDB) {
      reject(new Error('当前浏览器环境不支持 IndexedDB'));
      return;
    }

    const request = window.indexedDB.open(DB_NAME, DB_VERSION);

    request.onupgradeneeded = (event) => {
      const db = (event.target as IDBOpenDBRequest).result;

      // 1. 创建代码片段表 (以相对路径 path 为主键)
      if (!db.objectStoreNames.contains(STORE_SNIPPETS)) {
        const snippetStore = db.createObjectStore(STORE_SNIPPETS, { keyPath: 'path' });
        snippetStore.createIndex('updatedAt', 'updatedAt', { unique: false });
        snippetStore.createIndex('language', 'language', { unique: false });
        snippetStore.createIndex('starred', 'starred', { unique: false });
      }

      // 2. 创建系统配置与元数据表 (以 key 为主键)
      if (!db.objectStoreNames.contains(STORE_METADATA)) {
        db.createObjectStore(STORE_METADATA, { keyPath: 'key' });
      }

      // 3. 创建离线同步变更队列表 (以 id 为主键)
      if (!db.objectStoreNames.contains(STORE_MUTATIONS)) {
        const mutationStore = db.createObjectStore(STORE_MUTATIONS, { keyPath: 'id' });
        mutationStore.createIndex('timestamp', 'timestamp', { unique: false });
        mutationStore.createIndex('status', 'status', { unique: false });
      }
    };

    request.onsuccess = (event) => {
      const db = (event.target as IDBOpenDBRequest).result;
      // 监听异常关闭，以便重置连接单例
      db.onclose = () => {
        dbInstancePromise = null;
      };
      resolve(db);
    };

    request.onerror = (event) => {
      dbInstancePromise = null;
      reject((event.target as IDBOpenDBRequest).error);
    };
  });

  return dbInstancePromise;
}

// ────────────────────────────────────────────────────────────
// 代码片段表 (snippets) 操作
// ────────────────────────────────────────────────────────────

/**
 * 从 IndexedDB 获取全量代码片段
 */
export async function getAllSnippetsFromDB(): Promise<Snippet[]> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_SNIPPETS, 'readonly');
    const store = tx.objectStore(STORE_SNIPPETS);
    const request = store.getAll();

    request.onsuccess = () => resolve(request.result || []);
    request.onerror = () => reject(request.error);
  });
}

/**
 * 🔒 原子双向同步批处理：在单个读写事务中，原子执行远端新增/更新与精准删除
 * 杜绝 store.clear() 的全盘覆写破坏性，同时杜绝分步操作的中间态撕裂
 */
export async function atomicSyncSnippetsToDB(
  toUpsert: Snippet[],
  toDeletePaths: string[] = []
): Promise<void> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_SNIPPETS, 'readwrite');
    const store = tx.objectStore(STORE_SNIPPETS);

    // 1. 精准删除已被远端移除且本地确认无修改的文件
    for (const path of toDeletePaths) {
      if (path) {
        store.delete(path);
      }
    }

    // 2. 增量写入或更新片段（保留本地主键 path）
    for (const snippet of toUpsert) {
      store.put(snippet);
    }

    tx.oncomplete = () => resolve();
    tx.onerror = () => reject(tx.error);
    tx.onabort = () => reject(tx.error);
  });
}

/**
 * 批量保存代码片段（坚守 Local-First：采用增量合并，严禁整表 clear）
 */
export async function saveSnippetsToDB(snippets: Snippet[]): Promise<void> {
  return atomicSyncSnippetsToDB(snippets, []);
}

/**
 * 精准批量删除代码片段
 */
export async function deleteSnippetsFromDB(paths: string[]): Promise<void> {
  return atomicSyncSnippetsToDB([], paths);
}

/**
 * 插入或更新单条代码片段（毫秒级本地落盘）
 */
export async function putSnippetToDB(snippet: Snippet): Promise<void> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_SNIPPETS, 'readwrite');
    const store = tx.objectStore(STORE_SNIPPETS);
    const request = store.put(snippet);

    request.onsuccess = () => resolve();
    request.onerror = () => reject(request.error);
  });
}

/**
 * 根据路径删除单条代码片段
 */
export async function deleteSnippetFromDB(path: string): Promise<void> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_SNIPPETS, 'readwrite');
    const store = tx.objectStore(STORE_SNIPPETS);
    const request = store.delete(path);

    request.onsuccess = () => resolve();
    request.onerror = () => reject(request.error);
  });
}

// ────────────────────────────────────────────────────────────
// 元数据表 (metadata) 操作
// ────────────────────────────────────────────────────────────

interface MetaRecord {
  key: string;
  value: unknown;
}

/**
 * 读取通用元数据键值
 */
export async function getMetaFromDB<T>(key: string, defaultValue?: T): Promise<T | null> {
  try {
    const db = await getDB();
    return await new Promise((resolve, reject) => {
      const tx = db.transaction(STORE_METADATA, 'readonly');
      const store = tx.objectStore(STORE_METADATA);
      const request = store.get(key);

      request.onsuccess = () => {
        const record = request.result as MetaRecord | undefined;
        if (record && record.value !== undefined) {
          resolve(record.value as T);
        } else {
          resolve(defaultValue !== undefined ? defaultValue : null);
        }
      };
      request.onerror = () => reject(request.error);
    });
  } catch {
    return defaultValue !== undefined ? defaultValue : null;
  }
}

/**
 * 写入通用元数据键值
 */
export async function setMetaToDB(key: string, value: unknown): Promise<void> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_METADATA, 'readwrite');
    const store = tx.objectStore(STORE_METADATA);
    const record: MetaRecord = { key, value };
    const request = store.put(record);

    request.onsuccess = () => resolve();
    request.onerror = () => reject(request.error);
  });
}

/**
 * 移除通用元数据键值
 */
export async function removeMetaFromDB(key: string): Promise<void> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_METADATA, 'readwrite');
    const store = tx.objectStore(STORE_METADATA);
    const request = store.delete(key);

    request.onsuccess = () => resolve();
    request.onerror = () => reject(request.error);
  });
}

const KEY_VAULT_HANDLE = 'vaultDirectoryHandle';

/**
 * 将 W3C 原生物理目录 Handle 持久化保存至 IndexedDB
 * 利用现代浏览器对 FileSystemHandle 的 Structured Clone 特性跨会话持久化
 */
export async function setVaultHandleToDB(handle: FileSystemDirectoryHandle | null): Promise<void> {
  if (!handle) {
    await removeMetaFromDB(KEY_VAULT_HANDLE);
    return;
  }
  try {
    await setMetaToDB(KEY_VAULT_HANDLE, handle);
  } catch (err) {
    console.warn('[IDB] 当前环境不支持结构化克隆存储 FileSystemHandle:', err);
  }
}

/**
 * 从 IndexedDB 恢复 W3C 原生物理目录 Handle
 */
export async function getVaultHandleFromDB(): Promise<FileSystemDirectoryHandle | null> {
  try {
    return await getMetaFromDB<FileSystemDirectoryHandle>(KEY_VAULT_HANDLE);
  } catch (err) {
    console.warn('[IDB] 读取本地物理目录 Handle 失败:', err);
    return null;
  }
}

// ────────────────────────────────────────────────────────────
// 变更队列表 (mutation_queue) 操作
// ────────────────────────────────────────────────────────────

/**
 * 获取待同步的全部任务，按时间戳升序排序
 */
export async function getAllMutationsFromDB(): Promise<MutationTask[]> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_MUTATIONS, 'readonly');
    const store = tx.objectStore(STORE_MUTATIONS);
    const index = store.index('timestamp');
    const request = index.getAll();

    request.onsuccess = () => resolve(request.result || []);
    request.onerror = () => reject(request.error);
  });
}

/**
 * 压入或更新离线变更任务
 */
export async function putMutationToDB(task: MutationTask): Promise<void> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_MUTATIONS, 'readwrite');
    const store = tx.objectStore(STORE_MUTATIONS);
    const request = store.put(task);

    request.onsuccess = () => resolve();
    request.onerror = () => reject(request.error);
  });
}

/**
 * 同步成功后移出离线任务
 */
export async function deleteMutationFromDB(id: string): Promise<void> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_MUTATIONS, 'readwrite');
    const store = tx.objectStore(STORE_MUTATIONS);
    const request = store.delete(id);

    request.onsuccess = () => resolve();
    request.onerror = () => reject(request.error);
  });
}

/**
 * 清空所有离线任务
 */
export async function clearMutationsFromDB(): Promise<void> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_MUTATIONS, 'readwrite');
    const store = tx.objectStore(STORE_MUTATIONS);
    const request = store.clear();

    request.onsuccess = () => resolve();
    request.onerror = () => reject(request.error);
  });
}

// ────────────────────────────────────────────────────────────
// 平滑迁移：从 localStorage 零损耗迁移到 IndexedDB
// ────────────────────────────────────────────────────────────

const STORAGE_KEY_LOCAL_SNIPPETS = 'snippet_studio_local_snippets';
const STORAGE_KEY_LOCAL_META = 'snippet_studio_local_meta';
const STORAGE_KEY_MIGRATED = 'snippet_studio_idb_migrated';

/**
 * 执行平滑迁移：
 * 若初次运行且 localStorage 中存有旧版数据，则迁移至 IndexedDB 并安全释放 localStorage
 */
export async function migrateFromLocalStorage(): Promise<boolean> {
  if (typeof window === 'undefined') return false;

  try {
    const alreadyMigrated = localStorage.getItem(STORAGE_KEY_MIGRATED);
    if (alreadyMigrated === 'true') {
      return false; // 已迁移过，直接跳过
    }

    const rawSnippets = localStorage.getItem(STORAGE_KEY_LOCAL_SNIPPETS);
    const rawMeta = localStorage.getItem(STORAGE_KEY_LOCAL_META);

    if (!rawSnippets && !rawMeta) {
      // 没有任何旧数据，标记已就绪
      localStorage.setItem(STORAGE_KEY_MIGRATED, 'true');
      return false;
    }

    let parsedSnippets: Snippet[] = [];
    if (rawSnippets) {
      try {
        parsedSnippets = JSON.parse(rawSnippets) as Snippet[];
      } catch {
        parsedSnippets = [];
      }
    }

    let parsedMeta: SnippetMetaIndex | null = null;
    if (rawMeta) {
      try {
        parsedMeta = JSON.parse(rawMeta) as SnippetMetaIndex;
      } catch {
        parsedMeta = null;
      }
    }

    // 写入 IndexedDB
    if (parsedSnippets.length > 0) {
      await saveSnippetsToDB(parsedSnippets);
    }
    if (parsedMeta) {
      await setMetaToDB('metaIndex', parsedMeta);
    }

    // 迁移成功后，清理 localStorage 中最占空间的片段数组，避免 5MB 报警
    localStorage.removeItem(STORAGE_KEY_LOCAL_SNIPPETS);
    localStorage.setItem(STORAGE_KEY_MIGRATED, 'true');
    console.info(`[SnippetStudio] 成功平滑迁移 ${parsedSnippets.length} 条代码片段至 IndexedDB`);
    return true;
  } catch (error) {
    console.error('[SnippetStudio] 从 localStorage 迁移至 IndexedDB 异常:', error);
    return false;
  }
}

/**
 * 获取所有因异常而阻滞或标记为失败的任务（用于设置面板直观诊断）
 */
export async function getFailedMutationsFromDB(): Promise<MutationTask[]> {
  try {
    const list = await getAllMutationsFromDB();
    return list.filter((t) => t.status === 'failed' || Boolean(t.lastError) || (t.retryCount || 0) > 0);
  } catch {
    return [];
  }
}

/**
 * 根据文件路径清除对应的待提交/失败任务（用于文件保存成功后自愈清理）
 */
export async function deleteMutationsByPath(path: string): Promise<void> {
  const db = await getDB();
  return new Promise((resolve, reject) => {
    const tx = db.transaction(STORE_MUTATIONS, 'readwrite');
    const store = tx.objectStore(STORE_MUTATIONS);
    const request = store.openCursor();

    request.onsuccess = () => {
      const cursor = request.result;
      if (cursor) {
        const task = cursor.value as MutationTask;
        if (task.path === path) {
          cursor.delete();
        }
        cursor.continue();
      } else {
        resolve();
      }
    };
    request.onerror = () => reject(request.error);
  });
}

