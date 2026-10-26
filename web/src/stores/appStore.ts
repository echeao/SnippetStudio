/**
 * ============================================================================
 * Zustand 全局状态管理引擎
 * 架构重构亮点：
 * 1. 存储底层全量跃迁至 IndexedDB，完全消除 5MB 限制与主线程卡顿
 * 2. 集成离线变更队列 (syncQueueEngine)，实现真正意义的 Local-First 毫秒级写入
 * 3. 增强极速草稿模式 (createDraftSnippet)，直达编辑器，无需前置输入标题
 * 4. 内置冲突保护监听 (Fork on Conflict) 与多端版本防覆写隔离
 * ============================================================================
 */

import { create } from 'zustand';
import type {
  Snippet,
  RepoConfig,
  SnippetMeta,
  SnippetMetaIndex,
  RemoteCheckStatus,
  RemoteCommitSummary,
} from '@/types/snippet';
import {
  fetchAllSnippets,
  validateToken, verifyRepo,
  isRealGitSha,
  saveSnippet,
  saveMetaIndex,
  checkRemoteHeadCommit,
} from '@/api/github';
import {
  writeSnippetToLocalVault,
  deleteSnippetFromLocalVault,
  checkNativeVaultStatus,
  writeSnippetNative,
  deleteSnippetNative,
  selectNativeVaultFolder,
  configureNativeVaultPath,
} from '@/utils/localVault';
import { getExtensionFromLanguage } from '@/utils/language';
import {
  getAllSnippetsFromDB,
  saveSnippetsToDB,
  putSnippetToDB,
  deleteSnippetFromDB,
  atomicSyncSnippetsToDB,
  getAllMutationsFromDB,
  getMetaFromDB,
  setMetaToDB,
  setVaultHandleToDB,
  getVaultHandleFromDB,
  migrateFromLocalStorage,
  deleteMutationsByPath,
} from '@/utils/idb';
import {
  syncQueueEngine,
  STORAGE_KEY_SYNC_MODE,
  type SyncEngineStatus,
  type ConflictEvent,
} from '@/utils/syncQueue';
import {
  computeSnippetChanges,
  type SnippetChange,
} from '@/utils/changeDetector';

/** localStorage 辅助配置键名 */
const STORAGE_KEY_CONFIG = 'snippet-studio-repo-config';
const STORAGE_KEY_LAST_SYNC = 'snippet-studio-last-sync';
const STORAGE_KEY_VAULT_NAME = 'snippet-studio-vault-name';
const STORAGE_KEY_VAULT_AUTO = 'snippet-studio-vault-auto';
const STORAGE_KEY_VIEW_MODE = 'snippet-studio-view-mode';
const STORAGE_KEY_LAST_COMMIT_SHA = 'snippet-studio-last-commit-sha';
const STORAGE_KEY_LAST_ETAG = 'snippet-studio-last-remote-etag';

/** 从本地存储恢复已保存的视图模式（网格 / 三栏分屏） */
function loadSavedViewMode(): 'grid' | 'split' {
  try {
    const saved = localStorage.getItem(STORAGE_KEY_VIEW_MODE);
    if (saved === 'grid' || saved === 'split') {
      return saved;
    }
    // 脏数据/旧版本兼容自愈：若历史存储为已废弃的 'list'，自动平滑迁移为 'split'
    if (saved === 'list') {
      localStorage.setItem(STORAGE_KEY_VIEW_MODE, 'split');
      return 'split';
    }
  } catch { /* 静默忽略 */ }
  return 'grid';
}

/** 持久化视图模式偏好设置 */
function persistViewMode(mode: 'grid' | 'split') {
  try {
    localStorage.setItem(STORAGE_KEY_VIEW_MODE, mode);
  } catch { /* 静默忽略 */ }
}

/** 从本地存储恢复已保存的仓库配置 */
function loadSavedConfig(): RepoConfig | null {
  try {
    const saved = localStorage.getItem(STORAGE_KEY_CONFIG);
    if (saved) return JSON.parse(saved);
  } catch { /* 静默忽略 */ }
  return null;
}

/** 持久化仓库配置 */
function persistConfig(config: RepoConfig | null) {
  if (config) {
    localStorage.setItem(STORAGE_KEY_CONFIG, JSON.stringify(config));
  } else {
    localStorage.removeItem(STORAGE_KEY_CONFIG);
  }
}

/** 内置默认演示片段（首次冷启动且无云端配置时呈现） */
const DEFAULT_DEMO_SNIPPETS: Snippet[] = [
  {
    path: 'snippets/快速开始/欢迎使用_SnippetStudio.md',
    title: '欢迎使用 Snippet Studio (离线工作台)',
    content: `# 🚀 欢迎使用 Snippet Studio Web 伴侣端

Snippet Studio 是一款专为极客开发者量身定制的高性能代码片段资产管理工具。

## 🌟 核心特性
- **免登录即开即用**：采用 IndexedDB 本地优先架构，无网络也能毫秒级保存与毫秒级启动。
- **随时云端互联**：点击左下角或右上角设置图标，录入 GitHub PAT 与目标仓库，即可一键双向漫游同步。
- **离线变更队列**：支持断网离线编辑，网络恢复后后台静默队列增量提交。
- **极速草稿**：按下 \`Alt + N\` 免起名秒级记录，支持智能启发式代码语言自动推断。

\`\`\`typescript
// 试试在右侧或下方直接编辑此代码！
interface DeveloperGreeting {
  welcome: string;
  status: 'Ready' | 'Synced';
}

console.log('Snippet Studio is ready for creation!');
\`\`\`
`,
    language: 'markdown',
    folderPath: '快速开始',
    updatedAt: Date.now(),
    createdAt: Date.now() - 3600000,
    starred: true,
    tags: '欢迎,指南,离线模式',
    sha: '',
  },
  {
    path: 'snippets/前端与动效/晶体微光按钮组件.html',
    title: '晶体微光按钮组件 (HTML/CSS)',
    content: `<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8" />
  <style>
    .shimmer-btn {
      position: relative;
      padding: 12px 28px;
      font-size: 14px;
      font-weight: 600;
      color: #fff;
      background: linear-gradient(135deg, #7c3aed, #4f46e5);
      border: none;
      border-radius: 9999px;
      cursor: pointer;
      overflow: hidden;
      box-shadow: 0 4px 15px rgba(124, 58, 237, 0.4);
    }
    .shimmer-btn::after {
      content: '';
      position: absolute;
      top: -50%;
      left: -50%;
      width: 200%;
      height: 200%;
      background: linear-gradient(60deg, transparent, rgba(255,255,255,0.3), transparent);
      transform: rotate(30deg);
      animation: shimmer 3s infinite;
    }
    @keyframes shimmer {
      0% { transform: translateX(-100%) rotate(30deg); }
      100% { transform: translateX(100%) rotate(30deg); }
    }
  </style>
</head>
<body style="background: #09090b; display: flex; justify-content: center; align-items: center; min-height: 100vh;">
  <button class="shimmer-btn">探 索 晶 体 微 光</button>
</body>
</html>`,
    language: 'html',
    folderPath: '前端与动效',
    updatedAt: Date.now() - 1800000,
    createdAt: Date.now() - 7200000,
    starred: true,
    tags: 'CSS动效,组件',
    sha: '',
  },
];

export interface AppStore {
  // ── 认证与远程配置 ──
  isAuthenticated: boolean;
  repoConfig: RepoConfig | null;
  username: string;
  avatarUrl: string;
  lastSyncTime: number | null;

  // ── 本地物理工作区 (Local Vault) 状态 ──
  isNativeVault: boolean;
  nativeVaultPath: string | null;
  localVaultHandle: FileSystemDirectoryHandle | null;
  localVaultFolderName: string | null;
  isAutoLocalVaultEnabled: boolean;
  vaultStatus: 'idle' | 'connected' | 'need_permission' | 'unsupported';

  // ── 核心数据 ──
  snippets: Snippet[];
  metaIndex: SnippetMetaIndex | null;

  // ── 同步队列与冲突防御状态 ──
  syncStatus: SyncEngineStatus;
  pendingMutationCount: number;
  activeConflict: ConflictEvent | null;

  // ── 远端轻量感知探针状态 ──
  remoteCheckStatus: RemoteCheckStatus;
  hasRemoteUpdate: boolean;
  latestRemoteCommit: RemoteCommitSummary | null;
  lastRemoteCheckTime: number;
  lastSyncedCommitSha: string;
  lastRemoteEtag: string;

  // ── VSCode 源码管理 (Source Control) 状态体系 ──
  syncMode: 'manual' | 'auto';
  remoteBaselines: Record<string, Snippet>;
  changes: SnippetChange[];
  isSourceControlOpen: boolean;
  activeDiffChange: SnippetChange | null;
  isCommitting: boolean;

  // ── UI 状态 ──
  selectedSnippet: Snippet | null;
  isLoading: boolean;
  isSaving: boolean;
  searchQuery: string;
  selectedLanguage: string | null;
  selectedFolder: string | null;
  showStarredOnly: boolean;
  viewMode: 'grid' | 'split';
  isEditorOpen: boolean;
  isCreating: boolean;
  isSettingsModalOpen: boolean;
  snippetToMove: Snippet | null;
  error: string | null;

  // ── 动作体系 ──
  login: (token: string, owner: string, repo: string, branch?: string) => Promise<void>;
  logout: () => void;
  updateRepoConfig: (config: RepoConfig) => Promise<void>;
  loadSnippets: (options?: { silent?: boolean }) => Promise<boolean>;
  saveSnippet: (snippet: Snippet, oldPath?: string) => Promise<void>;
  deleteSnippet: (snippet: Snippet) => Promise<void>;
  toggleStar: (snippet: Snippet) => Promise<void>;
  openMoveModal: (snippet: Snippet) => void;
  closeMoveModal: () => void;
  moveSnippetToFolder: (snippet: Snippet, targetFolder: string) => Promise<void>;
  selectSnippet: (snippet: Snippet | null) => void;
  startCreating: () => void;
  /** ⚡ 极速草稿动作：免起名、焦点直达，自动分配临时草稿实体 */
  createDraftSnippet: () => void;
  closeEditor: () => void;
  openSettingsModal: () => void;
  closeSettingsModal: () => void;

  // 源码管理与差异比对动作
  setSyncMode: (mode: 'manual' | 'auto') => void;
  openSourceControl: () => void;
  closeSourceControl: () => void;
  openDiffModal: (change: SnippetChange) => void;
  closeDiffModal: () => void;
  commitAndPushChanges: (commitMessage?: string) => Promise<void>;
  discardChange: (change: SnippetChange) => Promise<void>;
  discardAllChanges: () => Promise<void>;

  setLocalVault: (handle: FileSystemDirectoryHandle | null, name: string | null) => void;
  unlinkLocalVault: () => void;
  toggleAutoLocalVault: () => void;
  /** 用户主动点击激活/重新授权物理目录读写权限（符合浏览器安全沙箱手势要求） */
  requestVaultPermission: () => Promise<boolean>;
  /** 刷新并探测本地原生 Node.js 微核状态 */
  refreshNativeVaultStatus: () => Promise<void>;
  /** 调起系统原生文件选择对话框设置物理目录 (免浏览器弹窗) */
  pickNativeVaultFolder: () => Promise<boolean>;
  /** 手动指定原生代码库物理绝对路径 */
  setNativeVaultPath: (vaultPath: string) => Promise<boolean>;
  setSearchQuery: (query: string) => void;
  setSelectedLanguage: (lang: string | null) => void;
  setSelectedFolder: (folder: string | null) => void;
  toggleStarredOnly: () => void;
  toggleViewMode: () => void;
  setViewMode: (mode: 'grid' | 'split') => void;
  filterSyncStatus: 'all' | 'synced' | 'unsynced';
  setFilterSyncStatus: (filter: 'all' | 'synced' | 'unsynced') => void;
  /** 强制将本地草稿推送到 GitHub 远端获取真实 SHA */
  forcePushSnippet: (snippet: Snippet) => Promise<void>;
  /** 彻底清理/丢弃本地幽灵草稿（从 IndexedDB 移除） */
  discardLocalSnippet: (snippet: Snippet) => Promise<void>;
  clearError: () => void;
  dismissConflict: () => void;
  /** 手动立即触发双向网络同步 */
  triggerManualSync: () => Promise<void>;
  /** 触发轻量感知远端提交变更探针 (ETag 304 缓存机制) */
  checkRemoteUpdates: (silent?: boolean) => Promise<void>;
  /** 立即拉取并合并远端最新代码 */
  pullRemoteUpdates: () => Promise<void>;
  /** 记录本地已推送到远端的 Commit SHA，完成闭环，避免误报为远端新提交 */
  recordPushedCommitSha: (sha: string) => void;
  initialize: () => Promise<void>;
}

/**
 * 内部物理磁盘落盘调度器（双模态支持：原生微核优先，W3C 句柄兜底）
 */
function dispatchVaultWrite(get: () => AppStore, snippet: Snippet) {
  const { isNativeVault, localVaultHandle, isAutoLocalVaultEnabled } = get();
  if (!isAutoLocalVaultEnabled) return;
  if (isNativeVault) {
    writeSnippetNative(snippet).catch((err) => console.warn('[NativeVault 写入警告]:', err));
  } else if (localVaultHandle) {
    writeSnippetToLocalVault(localVaultHandle, snippet).catch((err) => console.warn('[W3C Vault 写入警告]:', err));
  }
}

/**
 * 内部物理磁盘删除调度器（双模态支持：原生微核优先，W3C 句柄兜底）
 */
function dispatchVaultDelete(get: () => AppStore, snippet: Snippet) {
  const { isNativeVault, localVaultHandle, isAutoLocalVaultEnabled } = get();
  if (!isAutoLocalVaultEnabled) return;
  if (isNativeVault) {
    deleteSnippetNative(snippet).catch((err) => console.warn('[NativeVault 删除警告]:', err));
  } else if (localVaultHandle) {
    deleteSnippetFromLocalVault(localVaultHandle, snippet).catch((err) => console.warn('[W3C Vault 删除警告]:', err));
  }
}

export const useAppStore = create<AppStore>((set, get) => ({
  // ── 初始状态 ──
  isAuthenticated: false,
  repoConfig: null,
  username: '',
  avatarUrl: '',
  lastSyncTime: (() => {
    try {
      const v = localStorage.getItem(STORAGE_KEY_LAST_SYNC);
      return v ? Number(v) : null;
    } catch { return null; }
  })(),

  isNativeVault: false,
  nativeVaultPath: null,
  localVaultHandle: null,
  localVaultFolderName: (() => {
    try { return localStorage.getItem(STORAGE_KEY_VAULT_NAME); } catch { return null; }
  })(),
  isAutoLocalVaultEnabled: (() => {
    try { return localStorage.getItem(STORAGE_KEY_VAULT_AUTO) !== 'false'; } catch { return true; }
  })(),
  vaultStatus: 'idle',

  snippets: [],
  metaIndex: null,

  syncStatus: 'idle',
  pendingMutationCount: 0,
  activeConflict: null,

  // ── 远端轻量感知探针初始状态 ──
  remoteCheckStatus: 'IDLE',
  hasRemoteUpdate: false,
  latestRemoteCommit: null,
  lastRemoteCheckTime: 0,
  lastSyncedCommitSha: (() => {
    try { return localStorage.getItem(STORAGE_KEY_LAST_COMMIT_SHA) || ''; } catch { return ''; }
  })(),
  lastRemoteEtag: (() => {
    try { return localStorage.getItem(STORAGE_KEY_LAST_ETAG) || ''; } catch { return ''; }
  })(),

  // ── VSCode 源码管理初始状态 ──
  syncMode: (() => {
    try {
      return (localStorage.getItem(STORAGE_KEY_SYNC_MODE) as 'manual' | 'auto') || 'manual';
    } catch {
      return 'manual';
    }
  })(),
  remoteBaselines: {},
  changes: [],
  isSourceControlOpen: false,
  activeDiffChange: null,
  isCommitting: false,

  selectedSnippet: null,
  isLoading: false,
  isSaving: false,
  searchQuery: '',
  selectedLanguage: null,
  selectedFolder: null,
  showStarredOnly: false,
  filterSyncStatus: 'all',
  viewMode: loadSavedViewMode(),
  isEditorOpen: false,
  isCreating: false,
  isSettingsModalOpen: false,
  snippetToMove: null,
  error: null,

  // ── 动作实现 ──

  login: async (token, owner, repo, branch = 'main') => {
    set({ isLoading: true, error: null });
    try {
      const { username, avatarUrl } = await validateToken(token);
      const config: RepoConfig = { token, owner, repo, branch };

      const repoExists = await verifyRepo(config);
      if (!repoExists) {
        throw new Error(`仓库 ${owner}/${repo} 不存在或无访问权限`);
      }

      persistConfig(config);
      try {
        localStorage.removeItem(STORAGE_KEY_LAST_COMMIT_SHA);
        localStorage.removeItem(STORAGE_KEY_LAST_ETAG);
      } catch {}
      set({
        isAuthenticated: true,
        repoConfig: config,
        username,
        avatarUrl,
        isLoading: false,
        lastSyncedCommitSha: '',
        lastRemoteEtag: '',
        remoteCheckStatus: 'IDLE',
        hasRemoteUpdate: false,
        latestRemoteCommit: null,
        lastRemoteCheckTime: 0,
      });

      await get().loadSnippets();
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '认证失败';
      set({ isLoading: false, error: message });
      throw error;
    }
  },

  updateRepoConfig: async (config) => {
    set({ isLoading: true, error: null });
    try {
      const prevConfig = get().repoConfig;
      const isTargetChanged =
        !prevConfig ||
        prevConfig.owner !== config.owner ||
        prevConfig.repo !== config.repo ||
        prevConfig.branch !== config.branch;

      const repoExists = await verifyRepo(config);
      if (!repoExists) {
        throw new Error(`仓库 ${config.owner}/${config.repo}（分支: ${config.branch}）无法访问`);
      }

      const { username, avatarUrl } = await validateToken(config.token);
      persistConfig(config);

      // 目标仓库或分支发生切换，原子清除旧仓库的 Commit SHA 与 ETag 缓存
      if (isTargetChanged) {
        try {
          localStorage.removeItem(STORAGE_KEY_LAST_COMMIT_SHA);
          localStorage.removeItem(STORAGE_KEY_LAST_ETAG);
        } catch {}
      }

      set({
        repoConfig: config,
        username,
        avatarUrl,
        isLoading: false,
        ...(isTargetChanged
          ? {
              lastSyncedCommitSha: '',
              lastRemoteEtag: '',
              remoteCheckStatus: 'IDLE',
              hasRemoteUpdate: false,
              latestRemoteCommit: null,
              lastRemoteCheckTime: 0,
            }
          : {}),
      });

      await get().loadSnippets();
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '更新配置失败';
      set({ isLoading: false, error: message });
      throw error;
    }
  },

  logout: () => {
    persistConfig(null);
    try {
      localStorage.removeItem(STORAGE_KEY_LAST_COMMIT_SHA);
      localStorage.removeItem(STORAGE_KEY_LAST_ETAG);
    } catch {}
    set({
      isAuthenticated: false,
      repoConfig: null,
      username: '',
      avatarUrl: '',
      selectedSnippet: null,
      isEditorOpen: false,
      isCreating: false,
      isSettingsModalOpen: false,
      error: null,
      changes: [],
      remoteBaselines: {},
      isSourceControlOpen: false,
      activeDiffChange: null,
      remoteCheckStatus: 'IDLE',
      hasRemoteUpdate: false,
      latestRemoteCommit: null,
      lastRemoteCheckTime: 0,
      lastSyncedCommitSha: '',
      lastRemoteEtag: '',
    });
  },

  loadSnippets: async (options) => {
    const { repoConfig } = get();
    if (!repoConfig) return false;

    const silent = options?.silent ?? false;
    if (!silent) {
      set({ isLoading: true, error: null });
    }

    try {
      const { snippets: remoteSnippets, metaIndex, metaStatus } = await fetchAllSnippets(repoConfig);

      // 1. 读取本地当前全部存量代码片段与待处理任务队列
      const localSnippets = await getAllSnippetsFromDB();
      const localMap = new Map(localSnippets.map((s) => [s.path, s]));
      const pendingMutations = await getAllMutationsFromDB();
      const pendingMap = new Map(pendingMutations.map((m) => [m.path, m]));

      // 2. 建立远端基准快照与元数据可用性索引
      // 增量继承本地已确认同步的权威基准，杜绝 GitHub 分布式副本延迟清空基准。
      const baselineMap: Record<string, Snippet> = { ...(get().remoteBaselines || {}) };
      const prevMetaIndex = get().metaIndex || (await getMetaFromDB<SnippetMetaIndex>('metaIndex'));
      const remoteMap = new Map(remoteSnippets.map((rs) => [rs.path, rs]));
      const effectiveRemoteMap = new Map<string, Snippet>();
      const finalMap = new Map<string, Snippet>();
      const pathsToDeleteLocally: string[] = [];

      // ── 步骤 A：以远端拉取的片段为基础进行增量融合 ──
      for (const rs of remoteSnippets) {
        const local = localMap.get(rs.path);
        const pending = pendingMap.get(rs.path);
        // 只有远端确实存在该条目的 tags 字段时才承认远端元数据；
        // 条目缺失代表「未知」，必须沿用本地标签，不能被空值或伪造时间戳抹掉。
        const hasMetaEntry =
          metaStatus === 'ok' &&
          typeof metaIndex.snippets[rs.path]?.tags === 'string';

        const effectiveRemote: Snippet = local
          ? {
              ...rs,
              tags: hasMetaEntry ? rs.tags : local.tags,
              starred: hasMetaEntry ? rs.starred : local.starred,
              createdAt:
                hasMetaEntry && rs.createdAt > 0 ? rs.createdAt : local.createdAt,
              updatedAt:
                hasMetaEntry && rs.updatedAt > 0
                  ? rs.updatedAt
                  : Math.max(local.updatedAt, rs.updatedAt),
            }
          : {
              ...rs,
              createdAt: rs.createdAt > 0 ? rs.createdAt : Date.now(),
              updatedAt: rs.updatedAt > 0 ? rs.updatedAt : Date.now(),
            };
        effectiveRemoteMap.set(rs.path, effectiveRemote);

        // 基准始终代表「远端已知状态」：元数据缺失时按空值处理，让本地标签体现为待提交变更。
        baselineMap[rs.path] = {
          ...rs,
          tags: hasMetaEntry ? rs.tags : '',
          starred: hasMetaEntry ? rs.starred : false,
          createdAt: local?.createdAt ?? (rs.createdAt > 0 ? rs.createdAt : Date.now()),
          updatedAt: local?.updatedAt ?? (rs.updatedAt > 0 ? rs.updatedAt : Date.now()),
        };

        if (!local) {
          // 本地无此文件，采纳远端新文件
          finalMap.set(rs.path, effectiveRemote);
        } else if (pending) {
          // 本地有未提交的待处理任务，坚决以本地版本为准
          finalMap.set(rs.path, pending.snippet || local);
        } else if (rs.sha && rs.sha === local.sha) {
          // 正文完全一致：保留本地元数据以外的远端正文
          finalMap.set(rs.path, effectiveRemote);
        } else if (!hasMetaEntry) {
          // 远端没有元数据可依据：采用远端正文，但保留本地标签/星标/时间戳
          finalMap.set(rs.path, effectiveRemote);
        } else if (rs.updatedAt >= local.updatedAt) {
          finalMap.set(rs.path, effectiveRemote);
        } else {
          // 本地修改时间晚于远端，保留本地
          finalMap.set(rs.path, local);
        }
      }
      await setMetaToDB('remoteBaselines', baselineMap);

      // ── 步骤 B：处理本地有但远端本次缺失的文件（三态严格判定） ──
      for (const [path, local] of localMap.entries()) {
        if (!remoteMap.has(path)) {
          const pending = pendingMap.get(path);
          const hasRealSha = isRealGitSha(local.sha);
          const wasTrackedInRemote = Boolean(prevMetaIndex?.snippets && prevMetaIndex.snippets[path]);

          if (!hasRealSha) {
            // ① 纯本地新建草稿（未曾同步上云）：100% 坚决保留！
            finalMap.set(path, local);
          } else if (pending && pending.action !== 'delete') {
            // ② 虽有旧 SHA，但本地队列中有待提交修改：保护用户创作，保留！
            finalMap.set(path, local);
          } else {
            // 🛡️ 防御 GitHub API 写入后的副本延迟：若该文件更新时间在 60 秒内，代表为近期本地同步或保存产物，坚决不能误删！
            const isRecentlySyncedOrCreated = Date.now() - (local.updatedAt || 0) < 60_000;
            if (isRecentlySyncedOrCreated) {
              finalMap.set(path, local);
            } else if (wasTrackedInRemote) {
              // 确认为远端已删除：曾明确记录于远端元数据索引中，且近期本地无修改，顺应远端意图安全清除
              pathsToDeleteLocally.push(path);
            } else {
              // 其他未知场景，保险起见一律保留为本地草稿
              finalMap.set(path, local);
            }
          }
        }
      }

      // ── 步骤 C：两阶段 CAS 防倒退仲裁（针对异步等待期间用户正在打字的输入） ──
      const liveSnippets = get().snippets;
      const liveMap = new Map(liveSnippets.map((s) => [s.path, s]));
      const activeSelected = get().selectedSnippet;

      // 若在网络拉取期间用户正在实时编辑某片段，以内存最新态覆盖，严禁时间戳倒退
      if (activeSelected && liveMap.has(activeSelected.path)) {
        const liveActive = liveMap.get(activeSelected.path)!;
        const mapped = finalMap.get(activeSelected.path);
        if (!mapped || liveActive.updatedAt >= mapped.updatedAt) {
          finalMap.set(activeSelected.path, liveActive);
        }
      }

      // ── 步骤 D：单事务原子写入 IndexedDB ──
      const finalSnippets = Array.from(finalMap.values());
      finalSnippets.sort((a, b) => b.updatedAt - a.updatedAt);
      const syncTime = Date.now();
      try { localStorage.setItem(STORAGE_KEY_LAST_SYNC, String(syncTime)); } catch {}

      // ── 步骤 D-2：元数据索引按合并终态重建 ──
      // 原样落盘远端文档会把本轮已被本地纠正的标签留在缓存里，下一次队列推送
      // 随即把旧值刷回云端；因此以远端条目为基底，用最终片段逐条覆盖，
      // 并剔除本次确认删除的路径与远端并不存在的本地草稿条目。
      const resolvedMetaSnippets: Record<string, SnippetMeta> = { ...metaIndex.snippets };
      const trackedPaths = new Set<string>();
      for (const remotePath of remoteMap.keys()) {
        trackedPaths.add(remotePath);
        trackedPaths.add(remotePath.replace(/^snippets\//, ''));
      }
      const deletedPaths = new Set(pathsToDeleteLocally);
      for (const key of Object.keys(resolvedMetaSnippets)) {
        const normalizedKey = key.startsWith('snippets/') ? key : `snippets/${key}`;
        if (deletedPaths.has(normalizedKey) || !trackedPaths.has(key)) {
          delete resolvedMetaSnippets[key];
        }
      }
      for (const merged of finalSnippets) {
        if (trackedPaths.has(merged.path)) {
          resolvedMetaSnippets[merged.path] = {
            starred: merged.starred,
            tags: merged.tags,
            createdAt: merged.createdAt,
            updatedAt: merged.updatedAt,
          };
        }
      }
      const resolvedMetaIndex: SnippetMetaIndex = { version: 1, snippets: resolvedMetaSnippets };

      await atomicSyncSnippetsToDB(finalSnippets, pathsToDeleteLocally);
      await setMetaToDB('metaIndex', resolvedMetaIndex);

      // ── 步骤 E：物理目录联动清理远端已删除的文件 ──
      if (pathsToDeleteLocally.length > 0) {
        for (const delPath of pathsToDeleteLocally) {
          const delSnippet = localMap.get(delPath);
          if (delSnippet) {
            dispatchVaultDelete(get, delSnippet);
          }
        }
      }

      // ── 步骤 E-2：核心闭环：远端基准对齐与幽灵清理 (Prune Stale Baselines) ──
      // 1. 顺应云端意图删除的文件，必须同步从基准快照中移除，消除“已删除待提交”假象与幽灵复活隐患
      if (pathsToDeleteLocally.length > 0) {
        for (const delPath of pathsToDeleteLocally) {
          delete baselineMap[delPath];
        }
      }
      // 2. 彻底清理在远端已不存在且本地工作区亦不存在的历史残留基准条目
      const finalLocalPaths = new Set(finalSnippets.map((s) => s.path));
      for (const baselinePath of Object.keys(baselineMap)) {
        if (!remoteMap.has(baselinePath) && !finalLocalPaths.has(baselinePath)) {
          delete baselineMap[baselinePath];
        }
      }
      await setMetaToDB('remoteBaselines', baselineMap);

      const isSelectedDeleted = activeSelected && pathsToDeleteLocally.includes(activeSelected.path);

      // 重新推导当前工作区相对于最新远端基准的变更列表
      const latestChanges = computeSnippetChanges(finalSnippets, baselineMap);

      set({
        snippets: finalSnippets,
        selectedSnippet: isSelectedDeleted ? null : get().selectedSnippet,
        isEditorOpen: isSelectedDeleted && get().viewMode !== 'split' ? false : get().isEditorOpen,
        metaIndex: resolvedMetaIndex,
        lastSyncTime: syncTime,
        isLoading: false,
        remoteBaselines: baselineMap,
        changes: latestChanges,
        remoteCheckStatus: 'UP_TO_DATE',
        hasRemoteUpdate: false,
      });
      return true;
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '拉取远程片段失败';
      if (!silent) {
        set({ isLoading: false, error: message });
      } else {
        console.warn('[Sync] 后台静默拉取远端暂缓，继续使用本地 IndexedDB 缓存数据:', message);
      }
      return false;
    }
  },

  saveSnippet: async (snippet, oldPath) => {
    const { repoConfig } = get();

    set({ isSaving: true, error: null });
    try {
      const isPathChanged = Boolean(oldPath && oldPath !== snippet.path);
      const updatedSnippet: Snippet = {
        ...snippet,
        // 严禁生成 local- 伪 SHA，仅保留合法 40 位 Git SHA，避免 GitHub 422 报错
        sha: isRealGitSha(snippet.sha) ? snippet.sha : '',
        updatedAt: Date.now(),
      };

      // 1. 本地优先 (Local-First)：毫秒级持久化写入 IndexedDB
      await putSnippetToDB(updatedSnippet);
      if (isPathChanged && oldPath) {
        await deleteSnippetFromDB(oldPath);
      }

      // 2. 本地物理工作区联动 (双模态原生优先)
      dispatchVaultWrite(get, updatedSnippet);
      if (isPathChanged && oldPath) {
        dispatchVaultDelete(get, { ...snippet, path: oldPath });
      }

      // 3. 压入后台静默同步队列 (即使断网或弱网也不会阻断用户心流)
      if (repoConfig) {
        if (isPathChanged && oldPath) {
          await syncQueueEngine.enqueue('delete', oldPath, { ...snippet, path: oldPath });
        }
        await syncQueueEngine.enqueue('update', updatedSnippet.path, updatedSnippet);
      }

      // 4. 更新内存列表与元数据索引
      set((state) => {
        const targetSearchPath = isPathChanged ? oldPath : snippet.path;
        const idx = state.snippets.findIndex((s) => s.path === targetSearchPath);
        const newSnippets = [...state.snippets];
        if (idx >= 0) {
          newSnippets[idx] = updatedSnippet;
        } else {
          newSnippets.unshift(updatedSnippet);
        }

        const newMetaSnippets = { ...(state.metaIndex?.snippets || {}) };
        if (isPathChanged && oldPath) {
          delete newMetaSnippets[oldPath];
        }
        newMetaSnippets[snippet.path] = {
          starred: updatedSnippet.starred,
          tags: updatedSnippet.tags,
          createdAt: updatedSnippet.createdAt,
          updatedAt: updatedSnippet.updatedAt,
        };

        const newMeta: SnippetMetaIndex = {
          version: 1,
          snippets: newMetaSnippets,
        };

        // 异步更新 IndexedDB 索引
        setMetaToDB('metaIndex', newMeta).catch(console.error);

        // 重新推导未提交变更（受仓库连接状态守卫）
        const newChanges = computeSnippetChanges(newSnippets, state.remoteBaselines, Boolean(state.repoConfig));

        return {
          snippets: newSnippets,
          metaIndex: newMeta,
          selectedSnippet: updatedSnippet,
          isSaving: false,
          isCreating: false,
          changes: newChanges,
        };
      });
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '保存失败';
      set({ isSaving: false, error: message });
      throw error;
    }
  },

  deleteSnippet: async (snippet) => {
    const { repoConfig } = get();

    set({ isLoading: true, error: null });
    try {
      // 1. 本地优先从 IndexedDB 中删除
      await deleteSnippetFromDB(snippet.path);

      // 2. 本地物理文件移除 (双模态调度)
      dispatchVaultDelete(get, snippet);

      // 3. 压入离线变更队列静默推送远端
      if (repoConfig) {
        await syncQueueEngine.enqueue('delete', snippet.path, snippet);
      }

      // 4. 更新内存状态
      set((state) => {
        const newSnippets = state.snippets.filter((s) => s.path !== snippet.path);
        const newMetaSnippets = { ...(state.metaIndex?.snippets || {}) };
        delete newMetaSnippets[snippet.path];
        const newMeta: SnippetMetaIndex = { version: 1, snippets: newMetaSnippets };

        setMetaToDB('metaIndex', newMeta).catch(console.error);

        const newChanges = computeSnippetChanges(newSnippets, state.remoteBaselines, Boolean(state.repoConfig));

        return {
          snippets: newSnippets,
          metaIndex: newMeta,
          selectedSnippet: null,
          isEditorOpen: false,
          isLoading: false,
          changes: newChanges,
        };
      });
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '删除失败';
      set({ isLoading: false, error: message });
    }
  },

  toggleStar: async (snippet) => {
    const updatedSnippet = { ...snippet, starred: !snippet.starred };
    // 写入 IndexedDB
    await putSnippetToDB(updatedSnippet);

    set((state) => {
      const idx = state.snippets.findIndex((s) => s.path === snippet.path);
      if (idx < 0) return state;
      const newSnippets = [...state.snippets];
      newSnippets[idx] = updatedSnippet;

      const newMeta: SnippetMetaIndex = {
        version: 1,
        snippets: {
          ...(state.metaIndex?.snippets || {}),
          [snippet.path]: {
            ...(state.metaIndex?.snippets[snippet.path] || { tags: snippet.tags || '', createdAt: snippet.createdAt, updatedAt: snippet.updatedAt }),
            starred: !snippet.starred,
          },
        },
      };

      setMetaToDB('metaIndex', newMeta).catch(console.error);

      // 压入后台同步
      const { repoConfig } = get();
      if (repoConfig) {
        syncQueueEngine.enqueue('update', updatedSnippet.path, updatedSnippet);
      }

      return {
        snippets: newSnippets,
        metaIndex: newMeta,
        selectedSnippet: state.selectedSnippet?.path === snippet.path ? updatedSnippet : state.selectedSnippet,
      };
    });
  },

  openMoveModal: (snippet) => set({ snippetToMove: snippet }),
  closeMoveModal: () => set({ snippetToMove: null }),

  moveSnippetToFolder: async (snippet, targetFolder) => {
    const cleanFolder = targetFolder.trim().replace(/^[/\\]+|[/\\]+$/g, '');
    const currentFolder = (snippet.folderPath || '').trim().replace(/^[/\\]+|[/\\]+$/g, '');

    if (cleanFolder === currentFolder) {
      set({ snippetToMove: null });
      return;
    }

    set({ isSaving: true, error: null });
    try {
      const ext = getExtensionFromLanguage(snippet.language);
      // eslint-disable-next-line no-control-regex
      const safeTitle = snippet.title.trim().replace(/[\\/:*?"<>|\x00-\x1F]/g, '_').replace(/_+/g, '_');
      const fileName = safeTitle.endsWith(`.${ext}`) ? safeTitle : `${safeTitle}.${ext}`;
      const newPath = cleanFolder ? `snippets/${cleanFolder}/${fileName}` : `snippets/${fileName}`;
      const oldPath = snippet.path;

      const movedSnippet: Snippet = {
        ...snippet,
        path: newPath,
        folderPath: cleanFolder,
        updatedAt: Date.now(),
      };

      await get().saveSnippet(movedSnippet, oldPath);
      set({ snippetToMove: null, isSaving: false });
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '移动文件夹失败';
      set({ isSaving: false, error: message });
      throw error;
    }
  },

  selectSnippet: (snippet) => {
    const { viewMode } = get();
    set({
      selectedSnippet: snippet,
      isEditorOpen: viewMode === 'split' ? false : !!snippet,
      isCreating: false,
    });
  },

  startCreating: () => {
    const { viewMode } = get();
    set({
      selectedSnippet: null,
      isEditorOpen: viewMode === 'split' ? false : true,
      isCreating: true,
    });
  },

  /**
   * ⚡ 极速草稿动作：
   * 零摩擦即开即写，自动分配未命名草稿，光标直达编辑器，无需前置输入标题与分类。
   * 默认对齐手机端 SnippetViewModel 规范：采用 Markdown 富文本格式与 .md 后缀。
   */
  createDraftSnippet: () => {
    const now = Date.now();
    const timeStr = new Date(now).toTimeString().slice(0, 5).replace(':', '');
    const draftTitle = `草稿 ${timeStr}`;
    const draftPath = `snippets/草稿/${draftTitle}.md`;

    const draftSnippet: Snippet = {
      path: draftPath,
      title: draftTitle,
      language: 'Markdown',
      content: '',
      starred: false,
      tags: '草稿',
      folderPath: '草稿',
      createdAt: now,
      updatedAt: now,
      sha: '',
    };

    const { viewMode } = get();
    set((state) => ({
      snippets: [draftSnippet, ...state.snippets],
      selectedSnippet: draftSnippet,
      isEditorOpen: viewMode === 'split' ? false : true,
      isCreating: false,
    }));

    // 1. 本地快速入库
    putSnippetToDB(draftSnippet).catch(console.error);

    // 2. 物理工作区自动联动落盘 (双模态调度)
    dispatchVaultWrite(get, draftSnippet);
  },

  closeEditor: () => {
    set({
      selectedSnippet: null,
      isEditorOpen: false,
      isCreating: false,
    });
  },

  openSettingsModal: () => set({ isSettingsModalOpen: true }),
  closeSettingsModal: () => set({ isSettingsModalOpen: false }),

  setLocalVault: (handle, name) => {
    try {
      if (name) localStorage.setItem(STORAGE_KEY_VAULT_NAME, name);
      else localStorage.removeItem(STORAGE_KEY_VAULT_NAME);
    } catch {}
    // 持久化存储 Handle 至 IndexedDB，实现跨刷新与重启自动挂载
    setVaultHandleToDB(handle).catch(console.warn);
    set({
      localVaultHandle: handle,
      localVaultFolderName: name,
      vaultStatus: handle ? 'connected' : 'idle',
    });
  },

  unlinkLocalVault: () => {
    try { localStorage.removeItem(STORAGE_KEY_VAULT_NAME); } catch {}
    setVaultHandleToDB(null).catch(console.warn);
    set({
      localVaultHandle: null,
      localVaultFolderName: null,
      vaultStatus: 'idle',
    });
  },

  requestVaultPermission: async () => {
    const { localVaultHandle } = get();
    if (!localVaultHandle) return false;
    try {
      // eslint-disable-next-line @typescript-eslint/no-explicit-any
      const status = await (localVaultHandle as any).requestPermission({ mode: 'readwrite' });
      if (status === 'granted') {
        set({ vaultStatus: 'connected' });
        return true;
      }
      return false;
    } catch (err) {
      console.error('激活物理目录读写权限失败:', err);
      return false;
    }
  },

  toggleAutoLocalVault: () => {
    set((state) => {
      const next = !state.isAutoLocalVaultEnabled;
      try { localStorage.setItem(STORAGE_KEY_VAULT_AUTO, String(next)); } catch {}
      return { isAutoLocalVaultEnabled: next };
    });
  },

  refreshNativeVaultStatus: async () => {
    try {
      const status = await checkNativeVaultStatus();
      if (status && status.isNative) {
        set({
          isNativeVault: true,
          nativeVaultPath: status.vaultPath,
          localVaultFolderName: status.folderName || '本地物理知识库',
          isAutoLocalVaultEnabled: status.autoSync,
          vaultStatus: 'connected',
        });
      }
    } catch (err) {
      console.warn('刷新原生微核状态异常:', err);
    }
  },

  pickNativeVaultFolder: async () => {
    try {
      const res = await selectNativeVaultFolder();
      if (res && res.ok && res.vaultPath) {
        set({
          isNativeVault: true,
          nativeVaultPath: res.vaultPath,
          localVaultFolderName: res.folderName || '本地物理知识库',
          vaultStatus: 'connected',
        });
        return true;
      }
      return false;
    } catch (err) {
      console.error('原生选择文件夹失败:', err);
      return false;
    }
  },

  setNativeVaultPath: async (vaultPath: string) => {
    try {
      const ok = await configureNativeVaultPath(vaultPath);
      if (ok) {
        await get().refreshNativeVaultStatus();
        return true;
      }
      return false;
    } catch (err) {
      console.error('设置原生代码库物理路径失败:', err);
      return false;
    }
  },

  setSearchQuery: (query) => set({ searchQuery: query }),
  setSelectedLanguage: (lang) => set({ selectedLanguage: lang }),
  setSelectedFolder: (folder) => set({ selectedFolder: folder }),
  toggleStarredOnly: () => set((state) => ({ showStarredOnly: !state.showStarredOnly })),

  toggleViewMode: () => {
    set((state) => {
      const next: 'grid' | 'split' = state.viewMode === 'grid' ? 'split' : 'grid';
      // 持久化当前视图模式偏好
      persistViewMode(next);
      return {
        viewMode: next,
        isEditorOpen: next === 'split' ? false : state.isEditorOpen,
      };
    });
  },

  setViewMode: (mode) => {
    // 持久化当前视图模式偏好
    persistViewMode(mode);
    set((state) => ({
      viewMode: mode,
      isEditorOpen: mode === 'split' ? false : state.isEditorOpen,
    }));
  },

  clearError: () => set({ error: null }),
  dismissConflict: () => set({ activeConflict: null }),

  setFilterSyncStatus: (filter) => set({ filterSyncStatus: filter }),

  forcePushSnippet: async (snippet) => {
    const { repoConfig } = get();
    if (!repoConfig) {
      throw new Error('未配置 GitHub 仓库，无法推送');
    }
    set({ isSaving: true, error: null });
    try {
      const newSha = await saveSnippet(repoConfig, snippet);
      const updated: Snippet = {
        ...snippet,
        sha: newSha,
        updatedAt: Date.now(),
      };
      await putSnippetToDB(updated);

      const currentMeta = get().metaIndex || { version: 1, snippets: {} };
      const newMeta: SnippetMetaIndex = {
        ...currentMeta,
        snippets: {
          ...currentMeta.snippets,
          [updated.path]: {
            starred: updated.starred,
            tags: updated.tags,
            createdAt: updated.createdAt,
            updatedAt: updated.updatedAt,
          },
        },
      };
      await setMetaToDB('metaIndex', newMeta);
      saveMetaIndex(repoConfig, newMeta)
        .then((pushedSha) => {
          if (pushedSha) get().recordPushedCommitSha(pushedSha);
        })
        .catch(console.warn);

      set((state) => ({
        snippets: state.snippets.map((s) => (s.path === snippet.path ? updated : s)),
        selectedSnippet: state.selectedSnippet?.path === snippet.path ? updated : state.selectedSnippet,
        metaIndex: newMeta,
        isSaving: false,
      }));
    } catch (err) {
      const msg = err instanceof Error ? err.message : '推送至 GitHub 失败';
      set({ isSaving: false, error: msg });
      throw err;
    }
  },

  discardLocalSnippet: async (snippet) => {
    set({ isLoading: true, error: null });
    try {
      const { localVaultHandle, isAutoLocalVaultEnabled } = get();
      await deleteSnippetFromDB(snippet.path);
      await deleteMutationsByPath(snippet.path);

      if (localVaultHandle && isAutoLocalVaultEnabled) {
        deleteSnippetFromLocalVault(localVaultHandle, snippet).catch(console.warn);
      }

      set((state) => {
        const newSnippets = state.snippets.filter((s) => s.path !== snippet.path);
        const newMetaSnippets = { ...(state.metaIndex?.snippets || {}) };
        delete newMetaSnippets[snippet.path];
        const newMeta: SnippetMetaIndex = {
          version: 1,
          snippets: newMetaSnippets,
        };
        setMetaToDB('metaIndex', newMeta).catch(console.warn);

        const newChanges = computeSnippetChanges(newSnippets, state.remoteBaselines, Boolean(state.repoConfig));

        return {
          snippets: newSnippets,
          metaIndex: newMeta,
          changes: newChanges,
          selectedSnippet: state.selectedSnippet?.path === snippet.path ? null : state.selectedSnippet,
          isEditorOpen: state.selectedSnippet?.path === snippet.path ? false : state.isEditorOpen,
          activeDiffChange: state.activeDiffChange?.path === snippet.path ? null : state.activeDiffChange,
          isLoading: false,
        };
      });
    } catch (err) {
      const msg = err instanceof Error ? err.message : '清理本地草稿失败';
      set({ isLoading: false, error: msg });
      throw err;
    }
  },

  // ── VSCode 源码管理与差异比对动作实现 ──
  setSyncMode: (mode: 'manual' | 'auto') => {
    syncQueueEngine.setAutoSync(mode === 'auto');
    set({ syncMode: mode });
  },

  openSourceControl: () => set({ isSourceControlOpen: true }),
  closeSourceControl: () => set({ isSourceControlOpen: false }),

  openDiffModal: (change: SnippetChange) => set({ activeDiffChange: change }),
  closeDiffModal: () => set({ activeDiffChange: null }),

  commitAndPushChanges: async (commitMessage?: string) => {
    const { repoConfig } = get();
    if (!repoConfig) return;
    set({ isCommitting: true, error: null });
    try {
      // 1. 检查是否有未进入队列的本地新建草稿，安全压入离线变更队列并附带自定义提交说明
      const currentChanges = get().changes;
      for (const ch of currentChanges) {
        if (ch.type === 'added' && ch.localSnippet) {
          await syncQueueEngine.enqueue('update', ch.path, ch.localSnippet, commitMessage);
        }
      }

      // 2. 将之前可能失败的任务恢复为 pending 状态，并单一触发即时同步，确保提交说明直达 GitHub API
      await syncQueueEngine.resetFailedTasks();
      await syncQueueEngine.triggerImmediateSync(commitMessage);

      // 3. 本地状态已由同步回调精准就绪，立即关闭比对弹窗与重置提交态，即时呈现 0 项干净工作区
      set({ isCommitting: false, activeDiffChange: null, changes: [] });

      // 4. 延迟 3 秒调度一次静默平滑对账，避开 GitHub API 分布式副本与 CDN 缓存同步延迟
      setTimeout(() => {
        get().loadSnippets({ silent: true }).catch((e) => console.warn('[Commit] 延迟静默对账提示:', e));
      }, 3000);
    } catch (err) {
      const msg = err instanceof Error ? err.message : '提交并同步至 GitHub 失败';
      set({ isCommitting: false, error: msg });
      throw err;
    }
  },

  discardChange: async (change: SnippetChange) => {
    set({ isLoading: true, error: null });
    try {
      if (change.type === 'added') {
        // 新增草稿：直接本地删除并清理队列
        await deleteSnippetFromDB(change.path);
        await deleteMutationsByPath(change.path);
        if (change.localSnippet) {
          dispatchVaultDelete(get, change.localSnippet);
        }
        set((state) => {
          const newSnippets = state.snippets.filter((s) => s.path !== change.path);
          const newMetaSnippets = { ...(state.metaIndex?.snippets || {}) };
          delete newMetaSnippets[change.path];
          const newMeta: SnippetMetaIndex = {
            version: 1,
            snippets: newMetaSnippets,
          };
          setMetaToDB('metaIndex', newMeta).catch(console.warn);

          const newChanges = computeSnippetChanges(newSnippets, state.remoteBaselines, Boolean(state.repoConfig));
          return {
            snippets: newSnippets,
            metaIndex: newMeta,
            changes: newChanges,
            selectedSnippet: state.selectedSnippet?.path === change.path ? null : state.selectedSnippet,
            isEditorOpen: state.selectedSnippet?.path === change.path ? false : state.isEditorOpen,
            activeDiffChange: state.activeDiffChange?.path === change.path ? null : state.activeDiffChange,
            isLoading: false,
          };
        });
      } else if (change.type === 'modified' && change.baselineSnippet) {
        // 修改的文件：使用基准快照版本回滚覆盖本地，并同步还原元数据索引
        await putSnippetToDB(change.baselineSnippet);
        await deleteMutationsByPath(change.path);
        dispatchVaultWrite(get, change.baselineSnippet);
        set((state) => {
          const newSnippets = state.snippets.map((s) => (s.path === change.path ? change.baselineSnippet! : s));
          const newMetaSnippets = {
            ...(state.metaIndex?.snippets || {}),
            [change.path]: {
              starred: Boolean(change.baselineSnippet?.starred),
              tags: change.baselineSnippet?.tags || '',
              createdAt: change.baselineSnippet?.createdAt || Date.now(),
              updatedAt: change.baselineSnippet?.updatedAt || Date.now(),
            },
          };
          const newMeta: SnippetMetaIndex = { version: 1, snippets: newMetaSnippets };
          setMetaToDB('metaIndex', newMeta).catch(console.warn);

          const newChanges = computeSnippetChanges(newSnippets, state.remoteBaselines, Boolean(state.repoConfig));
          return {
            snippets: newSnippets,
            metaIndex: newMeta,
            changes: newChanges,
            selectedSnippet: state.selectedSnippet?.path === change.path ? change.baselineSnippet : state.selectedSnippet,
            activeDiffChange: state.activeDiffChange?.path === change.path ? null : state.activeDiffChange,
            isLoading: false,
          };
        });
      } else if (change.type === 'deleted' && change.baselineSnippet) {
        // 删除的文件：重新恢复放回本地，并核心恢复元数据索引（星标、标签），保障跨端数据不丢失
        await putSnippetToDB(change.baselineSnippet);
        await deleteMutationsByPath(change.path);
        dispatchVaultWrite(get, change.baselineSnippet);
        set((state) => {
          const newSnippets = [change.baselineSnippet!, ...state.snippets];
          const newMetaSnippets = {
            ...(state.metaIndex?.snippets || {}),
            [change.path]: {
              starred: Boolean(change.baselineSnippet?.starred),
              tags: change.baselineSnippet?.tags || '',
              createdAt: change.baselineSnippet?.createdAt || Date.now(),
              updatedAt: change.baselineSnippet?.updatedAt || Date.now(),
            },
          };
          const newMeta: SnippetMetaIndex = { version: 1, snippets: newMetaSnippets };
          setMetaToDB('metaIndex', newMeta).catch(console.warn);

          const newChanges = computeSnippetChanges(newSnippets, state.remoteBaselines, Boolean(state.repoConfig));
          return {
            snippets: newSnippets,
            metaIndex: newMeta,
            changes: newChanges,
            activeDiffChange: state.activeDiffChange?.path === change.path ? null : state.activeDiffChange,
            isLoading: false,
          };
        });
      }
    } catch (err) {
      const msg = err instanceof Error ? err.message : '放弃变更失败';
      set({ isLoading: false, error: msg });
      throw err;
    }
  },

  discardAllChanges: async () => {
    const currentChanges = [...get().changes];
    if (currentChanges.length === 0) return;

    set({ isLoading: true, error: null });
    try {
      const currentSnippets = [...get().snippets];
      const snippetMap = new Map(currentSnippets.map((s) => [s.path, s]));
      const currentMeta = get().metaIndex || { version: 1, snippets: {} };
      const newMetaSnippets = { ...currentMeta.snippets };

      // 1. 批量安全回滚/删除底层 IndexedDB 与任务队列记录
      for (const ch of currentChanges) {
        if (ch.type === 'added') {
          await deleteSnippetFromDB(ch.path);
          await deleteMutationsByPath(ch.path);
          snippetMap.delete(ch.path);
          delete newMetaSnippets[ch.path];
          if (ch.localSnippet) {
            dispatchVaultDelete(get, ch.localSnippet);
          }
        } else if (ch.type === 'modified' && ch.baselineSnippet) {
          await putSnippetToDB(ch.baselineSnippet);
          await deleteMutationsByPath(ch.path);
          snippetMap.set(ch.path, ch.baselineSnippet);
          newMetaSnippets[ch.path] = {
            starred: Boolean(ch.baselineSnippet.starred),
            tags: ch.baselineSnippet.tags || '',
            createdAt: ch.baselineSnippet.createdAt || Date.now(),
            updatedAt: ch.baselineSnippet.updatedAt || Date.now(),
          };
          dispatchVaultWrite(get, ch.baselineSnippet);
        } else if (ch.type === 'deleted' && ch.baselineSnippet) {
          await putSnippetToDB(ch.baselineSnippet);
          await deleteMutationsByPath(ch.path);
          snippetMap.set(ch.path, ch.baselineSnippet);
          newMetaSnippets[ch.path] = {
            starred: Boolean(ch.baselineSnippet.starred),
            tags: ch.baselineSnippet.tags || '',
            createdAt: ch.baselineSnippet.createdAt || Date.now(),
            updatedAt: ch.baselineSnippet.updatedAt || Date.now(),
          };
          dispatchVaultWrite(get, ch.baselineSnippet);
        }
      }

      // 2. 批量构建最终片段与元数据索引并落盘
      const finalSnippets = Array.from(snippetMap.values());
      finalSnippets.sort((a, b) => b.updatedAt - a.updatedAt);
      const newMeta: SnippetMetaIndex = { version: 1, snippets: newMetaSnippets };
      await setMetaToDB('metaIndex', newMeta);

      // 3. 一次性重算变更清单并单次更新全局状态，彻底消除界面连续闪烁
      const isConnected = Boolean(get().repoConfig);
      const newChanges = computeSnippetChanges(finalSnippets, get().remoteBaselines, isConnected);

      // 4. 针对当前激活片段执行联动对账，确保全部放弃后编辑器视窗同步刷新且不残留已删除草稿
      let newSelectedSnippet = get().selectedSnippet;
      let newIsEditorOpen = get().isEditorOpen;
      if (newSelectedSnippet) {
        const found = snippetMap.get(newSelectedSnippet.path);
        if (found) {
          // 若片段仍在（已回滚覆盖为基准版本），更新引用为最新对象
          newSelectedSnippet = found;
        } else {
          // 若片段已被丢弃删除（如 added 草稿），安全置空并关闭编辑器视窗
          newSelectedSnippet = null;
          newIsEditorOpen = false;
        }
      }

      set({
        snippets: finalSnippets,
        metaIndex: newMeta,
        changes: newChanges,
        selectedSnippet: newSelectedSnippet,
        isEditorOpen: newIsEditorOpen,
        activeDiffChange: null,
        isLoading: false,
      });
    } catch (err) {
      const msg = err instanceof Error ? err.message : '全部放弃变更失败';
      set({ isLoading: false, error: msg });
      throw err;
    }
  },

  triggerManualSync: async () => {
    const { repoConfig } = get();
    if (!repoConfig) return;
    // 优先激活积压的挂起或重试失败任务，确保本地修改尽最大努力上报 GitHub 远端
    try {
      await syncQueueEngine.retryFailedMutations();
    } catch (err) {
      console.warn('[Sync] 重试失败任务异常，继续执行即时同步:', err);
      await syncQueueEngine.triggerImmediateSync();
    }
    await get().loadSnippets({ silent: false });
  },

  checkRemoteUpdates: async (silent = false) => {
    const { repoConfig, lastRemoteEtag, lastSyncedCommitSha, lastRemoteCheckTime, remoteCheckStatus } = get();
    if (!repoConfig || !repoConfig.token) return;

    // 冷却防抖：30 秒内不重复发起（除非当前正处于 CHECKING 互斥保护）
    if (remoteCheckStatus === 'CHECKING') return;
    const now = Date.now();
    if (now - lastRemoteCheckTime < 30_000 && silent) {
      return;
    }

    set({ remoteCheckStatus: 'CHECKING' });

    try {
      const result = await checkRemoteHeadCommit(repoConfig, lastRemoteEtag, lastSyncedCommitSha);
      if (result.type === 'UP_TO_DATE') {
        set({
          remoteCheckStatus: 'UP_TO_DATE',
          hasRemoteUpdate: false,
          lastRemoteCheckTime: Date.now(),
        });
      } else if (result.type === 'HAS_UPDATE') {
        if (result.etag) {
          try { localStorage.setItem(STORAGE_KEY_LAST_ETAG, result.etag); } catch {}
        }
        set({
          remoteCheckStatus: 'BEHIND',
          hasRemoteUpdate: true,
          latestRemoteCommit: result.commitSummary,
          lastRemoteEtag: result.etag || lastRemoteEtag,
          lastRemoteCheckTime: Date.now(),
        });
      } else if (result.type === 'EMPTY_REPO') {
        set({
          remoteCheckStatus: 'EMPTY_REPO',
          hasRemoteUpdate: false,
          lastRemoteCheckTime: Date.now(),
        });
      } else {
        set({
          remoteCheckStatus: 'ERROR',
          lastRemoteCheckTime: Date.now(),
        });
      }
    } catch {
      set({
        remoteCheckStatus: 'ERROR',
        lastRemoteCheckTime: Date.now(),
      });
    }
  },

  pullRemoteUpdates: async () => {
    const { latestRemoteCommit, loadSnippets } = get();
    const success = await loadSnippets({ silent: false });
    if (!success) {
      console.warn('[Sync] 远端拉取执行失败，保持未同步提示以便用户重试');
      return;
    }

    // 仅在真实拉取落盘成功后，才闭环更新 Commit SHA 与复位小蓝点
    if (latestRemoteCommit) {
      try {
        localStorage.setItem(STORAGE_KEY_LAST_COMMIT_SHA, latestRemoteCommit.fullSha);
      } catch {}
      set({
        lastSyncedCommitSha: latestRemoteCommit.fullSha,
        hasRemoteUpdate: false,
        remoteCheckStatus: 'UP_TO_DATE',
      });
    } else {
      set({
        hasRemoteUpdate: false,
        remoteCheckStatus: 'UP_TO_DATE',
      });
    }
  },

  recordPushedCommitSha: (sha: string) => {
    if (!sha || !sha.trim()) return;
    const cleanSha = sha.trim();
    try {
      localStorage.setItem(STORAGE_KEY_LAST_COMMIT_SHA, cleanSha);
    } catch {}
    set({
      lastSyncedCommitSha: cleanSha,
      remoteCheckStatus: 'UP_TO_DATE',
      hasRemoteUpdate: false,
      latestRemoteCommit: null,
    });
  },

  initialize: async () => {
    // 1. 平滑迁移旧版 localStorage 数据到 IndexedDB
    await migrateFromLocalStorage();

    // 2. 从本地 IndexedDB 瞬时读取全量代码片段、元数据与远端基准
    let localSnippets = await getAllSnippetsFromDB();
    const localMeta = await getMetaFromDB<SnippetMetaIndex>('metaIndex');
    const savedBaselines = (await getMetaFromDB<Record<string, Snippet>>('remoteBaselines')) || {};
    const savedConfig = loadSavedConfig();

    // 首次冷启动且无任何片段时，植入精选演示片段
    if (localSnippets.length === 0 && !savedConfig) {
      localSnippets = DEFAULT_DEMO_SNIPPETS;
      await saveSnippetsToDB(localSnippets);
    }

    // 仅在已配置远端仓库时推导变更，未配置时为安全本地离线模式
    const initialChanges = computeSnippetChanges(localSnippets, savedBaselines, Boolean(savedConfig));

    set({
      snippets: localSnippets,
      metaIndex: localMeta,
      remoteBaselines: savedBaselines,
      changes: initialChanges,
      isLoading: false,
    });

    // 2.1 优先探测桌面原生本地微核通道 (0 授权/零弹窗/极速 I/O)
    let nativeConnected = false;
    try {
      const nativeStatus = await checkNativeVaultStatus();
      if (nativeStatus && nativeStatus.isNative) {
        nativeConnected = true;
        set({
          isNativeVault: true,
          nativeVaultPath: nativeStatus.vaultPath,
          localVaultFolderName: nativeStatus.folderName || '本地物理知识库',
          isAutoLocalVaultEnabled: nativeStatus.autoSync,
          vaultStatus: 'connected',
        });
      }
    } catch (e) {
      console.warn('探测本地原生微核通道提示:', e);
    }

    // 2.2 若非原生桌面微核环境，平滑降级执行 W3C File System 恢复逻辑
    if (!nativeConnected) {
      try {
        const savedVaultHandle = await getVaultHandleFromDB();
        const savedVaultName = (() => {
          try { return localStorage.getItem(STORAGE_KEY_VAULT_NAME); } catch { return null; }
        })();

        if (savedVaultHandle && savedVaultName) {
          try {
            // queryPermission 是只读查询，在启动时调用完全符合规范，无需用户手势
            // eslint-disable-next-line @typescript-eslint/no-explicit-any
            const perm = await (savedVaultHandle as any).queryPermission({ mode: 'readwrite' });
            if (perm === 'granted') {
              set({
                localVaultHandle: savedVaultHandle,
                localVaultFolderName: savedVaultName,
                vaultStatus: 'connected',
              });
            } else {
              // 浏览器安全策略要求用户手势激活
              set({
                localVaultHandle: savedVaultHandle,
                localVaultFolderName: savedVaultName,
                vaultStatus: 'need_permission',
              });
            }
          } catch {
            set({
              localVaultHandle: savedVaultHandle,
              localVaultFolderName: savedVaultName,
              vaultStatus: 'need_permission',
            });
          }
        }
      } catch (vaultErr) {
        console.warn('从 IndexedDB 恢复物理目录 Handle 提示:', vaultErr);
      }
    }

    // 3. 初始化并挂载离线同步队列引擎上下文
    syncQueueEngine.bindContext(
      () => get().repoConfig,
      () => get().metaIndex,
      (updatedSnippet) => {
        set((state) => {
          const idx = state.snippets.findIndex((s) => s.path === updatedSnippet.path);
          const newSnippets = [...state.snippets];
          if (idx >= 0) newSnippets[idx] = updatedSnippet;
          else newSnippets.unshift(updatedSnippet);

          // 核心闭环：同步上云后立刻将最新版本推入基准快照，毫秒级消除待提交变更项
          const newBaselines = { ...state.remoteBaselines, [updatedSnippet.path]: updatedSnippet };
          setMetaToDB('remoteBaselines', newBaselines).catch(console.warn);

          const newChanges = computeSnippetChanges(newSnippets, newBaselines, Boolean(state.repoConfig));
          return {
            snippets: newSnippets,
            remoteBaselines: newBaselines,
            changes: newChanges,
            selectedSnippet: state.selectedSnippet?.path === updatedSnippet.path ? updatedSnippet : state.selectedSnippet,
          };
        });
      },
      (deletedPath) => {
        set((state) => {
          // 核心闭环：远端删除成功后从基准快照中移除，消除已删除待提交假象
          const newBaselines = { ...state.remoteBaselines };
          delete newBaselines[deletedPath];
          setMetaToDB('remoteBaselines', newBaselines).catch(console.warn);

          const newChanges = computeSnippetChanges(state.snippets, newBaselines, Boolean(state.repoConfig));
          return {
            remoteBaselines: newBaselines,
            changes: newChanges,
          };
        });
      },
      (pushedCommitSha) => {
        get().recordPushedCommitSha(pushedCommitSha);
      }
    );

    // 订阅同步引擎状态与冲突事件
    syncQueueEngine.subscribeStatus((syncStatus, pendingMutationCount) => {
      set({ syncStatus, pendingMutationCount });
    });

    syncQueueEngine.onConflict((conflict) => {
      set({ activeConflict: conflict });
    });

    // 4. 处理 PWA Shortcuts 快捷方式呼出参数 (?action=quick_draft 等)
    if (typeof window !== 'undefined') {
      const params = new URLSearchParams(window.location.search);
      const action = params.get('action');
      if (action === 'quick_draft') {
        get().createDraftSnippet();
        window.history.replaceState({}, '', window.location.pathname);
      } else if (action === 'sync') {
        get().triggerManualSync().catch(console.error);
        window.history.replaceState({}, '', window.location.pathname);
      }
    }

    // 5. 若未配置云端仓库，保持离线模式
    if (!savedConfig) {
      set({ isAuthenticated: false, repoConfig: null });
      return;
    }

    // 6. 若存在云端配置，在后台静默验证 Token（绝对不设置全局 isLoading: true 阻断主页面渲染）
    try {
      const { username, avatarUrl } = await validateToken(savedConfig.token);
      set({
        isAuthenticated: true,
        repoConfig: savedConfig,
        username,
        avatarUrl,
      });

      // 鉴权成功后，延迟 1.2s 静默调度轻量远端提交感知探针，0 消耗知晓是否有新提交
      setTimeout(() => {
        get().checkRemoteUpdates(true).catch((checkErr) => {
          console.warn('启动轻量感知远端提交暂缓:', checkErr);
        });
      }, 1200);
    } catch (tokenErr) {
      console.warn('云端连通性校验提示: Token 鉴权失败或已失效，平滑降级为本地离线模式', tokenErr);
      set({ isAuthenticated: false });
    }
  },
}));

// 开发环境下挂载全局调试对象
if (typeof window !== 'undefined') {
  (window as unknown as { __APP_STORE__: typeof useAppStore }).__APP_STORE__ = useAppStore;
}
