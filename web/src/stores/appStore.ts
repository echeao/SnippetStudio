/**
 * ========================================
 * Zustand 全局状态管理
 * 管理认证状态、Git 仓库配置、本地物理落盘 (Local Vault)、UI 交互状态
 * ========================================
 */

import { create } from 'zustand';
import type { Snippet, RepoConfig, SnippetMetaIndex } from '@/types/snippet';
import {
  fetchAllSnippets, saveSnippet as apiSaveSnippet,
  deleteSnippet as apiDeleteSnippet, saveMetaIndex,
  validateToken, verifyRepo,
} from '@/api/github';
import { writeSnippetToLocalVault, deleteSnippetFromLocalVault } from '@/utils/localVault';
import { getExtensionFromLanguage } from '@/utils/language';

/** localStorage 存储键 */
const STORAGE_KEY_CONFIG = 'snippet-studio-repo-config';
const STORAGE_KEY_LAST_SYNC = 'snippet-studio-last-sync';
const STORAGE_KEY_VAULT_NAME = 'snippet-studio-vault-name';
const STORAGE_KEY_VAULT_AUTO = 'snippet-studio-vault-auto';

/** 从 localStorage 恢复已保存的仓库配置 */
function loadSavedConfig(): RepoConfig | null {
  try {
    const saved = localStorage.getItem(STORAGE_KEY_CONFIG);
    if (saved) return JSON.parse(saved);
  } catch { /* 静默忽略解析失败 */ }
  return null;
}

/** 将仓库配置持久化到 localStorage */
function persistConfig(config: RepoConfig | null) {
  if (config) {
    localStorage.setItem(STORAGE_KEY_CONFIG, JSON.stringify(config));
  } else {
    localStorage.removeItem(STORAGE_KEY_CONFIG);
  }
}

/** 全局应用状态接口 */
interface AppStore {
  // ── 认证与 Git 仓库配置 ──
  isAuthenticated: boolean;
  repoConfig: RepoConfig | null;
  username: string;
  avatarUrl: string;
  lastSyncTime: number | null;

  // ── 本地物理落盘 (Local Vault) 状态 ──
  localVaultHandle: FileSystemDirectoryHandle | null;
  localVaultFolderName: string | null;
  isAutoLocalVaultEnabled: boolean;

  // ── 数据 ──
  snippets: Snippet[];
  metaIndex: SnippetMetaIndex | null;

  // ── UI 状态 ──
  selectedSnippet: Snippet | null;
  isLoading: boolean;
  isSaving: boolean;
  searchQuery: string;
  selectedLanguage: string | null;
  selectedFolder: string | null;
  showStarredOnly: boolean;
  viewMode: 'list' | 'grid' | 'split';
  isEditorOpen: boolean;
  isCreating: boolean;
  isSettingsModalOpen: boolean;
  /** 当前待移动文件夹的目标代码片段 */
  snippetToMove: Snippet | null;
  error: string | null;

  // ── 动作 ──
  /** 使用 PAT 登录并校验 */
  login: (token: string, owner: string, repo: string, branch?: string) => Promise<void>;
  /** 退出登录，清除所有状态 */
  logout: () => void;
  /** 更新仓库配置（更换分支、修改 Token 等）并校验持久化 */
  updateRepoConfig: (config: RepoConfig) => Promise<void>;
  /** 从 GitHub 拉取全部代码片段并更新最后同步时间 */
  loadSnippets: () => Promise<void>;
  /** 保存（创建或更新）一个代码片段，支持同时传入旧路径 oldPath 进行重命名/跨目录清理迁移 */
  saveSnippet: (snippet: Snippet, oldPath?: string) => Promise<void>;
  /** 删除一个代码片段 */
  deleteSnippet: (snippet: Snippet) => Promise<void>;
  /** 切换收藏状态 */
  toggleStar: (snippet: Snippet) => Promise<void>;
  /** 打开/关闭文件夹归档移动模态框 */
  openMoveModal: (snippet: Snippet) => void;
  closeMoveModal: () => void;
  /** 将代码片段归档移动到指定文件夹（目标文件夹为 "" 表示移动至根目录） */
  moveSnippetToFolder: (snippet: Snippet, targetFolder: string) => Promise<void>;
  /** 选中一个片段打开编辑器（分屏模式下右侧即时加载，其他模式下全屏打开） */
  selectSnippet: (snippet: Snippet | null) => void;
  /** 进入创建新片段模式 */
  startCreating: () => void;
  /** 关闭编辑器 */
  closeEditor: () => void;
  /** 打开/关闭设置与同步中心弹窗 */
  openSettingsModal: () => void;
  closeSettingsModal: () => void;
  /** 挂载本地物理目录句柄 */
  setLocalVault: (handle: FileSystemDirectoryHandle | null, name: string | null) => void;
  /** 解绑本地物理目录 */
  unlinkLocalVault: () => void;
  /** 切换是否在保存代码时自动物理落盘到挂载目录 */
  toggleAutoLocalVault: () => void;
  /** 设置搜索关键词 */
  setSearchQuery: (query: string) => void;
  /** 设置语言过滤器 */
  setSelectedLanguage: (lang: string | null) => void;
  /** 设置文件夹过滤器 */
  setSelectedFolder: (folder: string | null) => void;
  /** 切换仅收藏筛选 */
  toggleStarredOnly: () => void;
  /** 切换视图模式（网格 / 列表 / 三栏工作台循环切换） */
  toggleViewMode: () => void;
  /** 指定设置视图模式 */
  setViewMode: (mode: 'list' | 'grid' | 'split') => void;
  /** 清除错误信息 */
  clearError: () => void;
  /** 初始化：尝试从本地存储恢复登录态与配置 */
  initialize: () => Promise<void>;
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

  localVaultHandle: null,
  localVaultFolderName: (() => {
    try { return localStorage.getItem(STORAGE_KEY_VAULT_NAME); } catch { return null; }
  })(),
  isAutoLocalVaultEnabled: (() => {
    try { return localStorage.getItem(STORAGE_KEY_VAULT_AUTO) !== 'false'; } catch { return true; }
  })(),

  snippets: [],
  metaIndex: null,
  selectedSnippet: null,
  isLoading: false,
  isSaving: false,
  searchQuery: '',
  selectedLanguage: null,
  selectedFolder: null,
  showStarredOnly: false,
  viewMode: 'grid',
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
      set({
        isAuthenticated: true,
        repoConfig: config,
        username,
        avatarUrl,
        isLoading: false,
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
      // 校验新配置连通性
      const repoExists = await verifyRepo(config);
      if (!repoExists) {
        throw new Error(`仓库 ${config.owner}/${config.repo}（分支: ${config.branch}）无法访问`);
      }

      const { username, avatarUrl } = await validateToken(config.token);
      persistConfig(config);
      set({
        repoConfig: config,
        username,
        avatarUrl,
        isLoading: false,
      });

      // 重新拉取新分支片段
      await get().loadSnippets();
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '更新配置失败';
      set({ isLoading: false, error: message });
      throw error;
    }
  },

  logout: () => {
    persistConfig(null);
    set({
      isAuthenticated: false,
      repoConfig: null,
      username: '',
      avatarUrl: '',
      snippets: [],
      metaIndex: null,
      selectedSnippet: null,
      isEditorOpen: false,
      isCreating: false,
      isSettingsModalOpen: false,
      error: null,
    });
  },

  loadSnippets: async () => {
    const { repoConfig } = get();
    if (!repoConfig) return;

    set({ isLoading: true, error: null });
    try {
      const { snippets, metaIndex } = await fetchAllSnippets(repoConfig);
      snippets.sort((a, b) => b.updatedAt - a.updatedAt);
      const syncTime = Date.now();
      try { localStorage.setItem(STORAGE_KEY_LAST_SYNC, String(syncTime)); } catch {}

      set({
        snippets,
        metaIndex,
        lastSyncTime: syncTime,
        isLoading: false,
      });
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '拉取片段失败';
      set({ isLoading: false, error: message });
    }
  },

  saveSnippet: async (snippet, oldPath) => {
    const { repoConfig, localVaultHandle, isAutoLocalVaultEnabled } = get();
    if (!repoConfig) return;

    set({ isSaving: true, error: null });
    try {
      // 1. 同步保存至云端 GitHub 仓库新路径
      const newSha = await apiSaveSnippet(repoConfig, snippet);
      const updatedSnippet = { ...snippet, sha: newSha, updatedAt: Date.now() };

      // 1.1 若存在旧路径且发生跨目录重命名/迁移，清理 GitHub 上的旧文件
      const isPathChanged = Boolean(oldPath && oldPath !== snippet.path);
      if (isPathChanged && oldPath) {
        try {
          const oldSnippetPlaceholder = { path: oldPath, sha: snippet.sha, title: snippet.title } as Snippet;
          await apiDeleteSnippet(repoConfig, oldSnippetPlaceholder);
        } catch (delErr) {
          console.warn('保存新路径时清理 GitHub 旧文件异常 (非致命):', delErr);
        }
      }

      // 2. 本地物理落盘双轨联动（若已授权本地目录且开启自动落盘）
      if (localVaultHandle && isAutoLocalVaultEnabled) {
        writeSnippetToLocalVault(localVaultHandle, updatedSnippet).catch((err) => {
          console.warn('本地物理落盘失败:', err);
        });
        if (isPathChanged && oldPath) {
          deleteSnippetFromLocalVault(localVaultHandle, { ...snippet, path: oldPath }).catch((err) => {
            console.warn('清理本地旧物理文件失败:', err);
          });
        }
      }

      // 3. 更新内存列表与元数据索引
      set((state) => {
        // 查找待更新的条目索引（若路径改变则匹配 oldPath，否则匹配 snippet.path）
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

        saveMetaIndex(repoConfig, newMeta).catch(console.error);

        return {
          snippets: newSnippets,
          metaIndex: newMeta,
          selectedSnippet: updatedSnippet,
          isSaving: false,
          isCreating: false,
        };
      });
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '保存失败';
      set({ isSaving: false, error: message });
      throw error;
    }
  },

  openMoveModal: (snippet) => {
    set({ snippetToMove: snippet });
  },

  closeMoveModal: () => {
    set({ snippetToMove: null });
  },

  moveSnippetToFolder: async (snippet, targetFolder) => {
    const { repoConfig, localVaultHandle, isAutoLocalVaultEnabled } = get();
    if (!repoConfig) return;

    // 规整化文件夹：移除首尾斜杠与空白字符
    const cleanFolder = targetFolder.trim().replace(/^[/\\]+|[/\\]+$/g, '');
    const currentFolder = (snippet.folderPath || '').trim().replace(/^[/\\]+|[/\\]+$/g, '');

    // 若归属无变动，直接退出关闭弹窗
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

      // 1. 构造新路径实体
      const movedSnippet: Snippet = {
        ...snippet,
        path: newPath,
        folderPath: cleanFolder,
        updatedAt: Date.now(),
      };

      // 2. 在 GitHub 目标新路径提交文件
      const newSha = await apiSaveSnippet(repoConfig, movedSnippet);
      const updatedSnippet = { ...movedSnippet, sha: newSha };

      // 3. 从 GitHub 旧路径删除文件
      if (oldPath && oldPath !== newPath && snippet.sha) {
        try {
          await apiDeleteSnippet(repoConfig, snippet);
        } catch (delErr) {
          console.warn('从旧目录移除旧文件提示:', delErr);
        }
      }

      // 4. 本地物理工作区同步：写入新子目录并清理旧物理文件
      if (localVaultHandle && isAutoLocalVaultEnabled) {
        writeSnippetToLocalVault(localVaultHandle, updatedSnippet).catch((err) => {
          console.warn('本地新文件落盘失败:', err);
        });
        deleteSnippetFromLocalVault(localVaultHandle, snippet).catch((err) => {
          console.warn('本地旧文件清理失败:', err);
        });
      }

      // 5. 迁移元数据索引
      const newMetaSnippets = { ...(get().metaIndex?.snippets || {}) };
      delete newMetaSnippets[oldPath];
      newMetaSnippets[newPath] = {
        starred: updatedSnippet.starred,
        tags: updatedSnippet.tags,
        createdAt: updatedSnippet.createdAt,
        updatedAt: updatedSnippet.updatedAt,
      };
      const newMeta: SnippetMetaIndex = { version: 1, snippets: newMetaSnippets };
      saveMetaIndex(repoConfig, newMeta).catch(console.error);

      // 6. 更新内存状态
      set((state) => {
        const newSnippets = state.snippets.map((s) => (s.path === oldPath ? updatedSnippet : s));
        return {
          snippets: newSnippets,
          metaIndex: newMeta,
          selectedSnippet: state.selectedSnippet?.path === oldPath ? updatedSnippet : state.selectedSnippet,
          snippetToMove: null,
          isSaving: false,
        };
      });
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '移动文件夹失败';
      set({ isSaving: false, error: message });
      throw error;
    }
  },

  deleteSnippet: async (snippet) => {
    const { repoConfig } = get();
    if (!repoConfig) return;

    set({ isLoading: true, error: null });
    try {
      await apiDeleteSnippet(repoConfig, snippet);

      set((state) => {
        const newSnippets = state.snippets.filter((s) => s.path !== snippet.path);
        const newMetaSnippets = { ...(state.metaIndex?.snippets || {}) };
        delete newMetaSnippets[snippet.path];
        const newMeta: SnippetMetaIndex = { version: 1, snippets: newMetaSnippets };

        saveMetaIndex(repoConfig, newMeta).catch(console.error);

        return {
          snippets: newSnippets,
          metaIndex: newMeta,
          selectedSnippet: null,
          isEditorOpen: false,
          isLoading: false,
        };
      });
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '删除失败';
      set({ isLoading: false, error: message });
    }
  },

  toggleStar: async (snippet) => {
    const updatedSnippet = { ...snippet, starred: !snippet.starred };
    set((state) => {
      const idx = state.snippets.findIndex((s) => s.path === snippet.path);
      if (idx < 0) return state;
      const newSnippets = [...state.snippets];
      newSnippets[idx] = updatedSnippet;
      return {
        snippets: newSnippets,
        selectedSnippet: state.selectedSnippet?.path === snippet.path ? updatedSnippet : state.selectedSnippet,
      };
    });

    const { repoConfig, metaIndex } = get();
    if (repoConfig && metaIndex) {
      const newMeta: SnippetMetaIndex = {
        ...metaIndex,
        snippets: {
          ...metaIndex.snippets,
          [snippet.path]: {
            ...(metaIndex.snippets[snippet.path] || { tags: '', createdAt: snippet.createdAt, updatedAt: snippet.updatedAt }),
            starred: !snippet.starred,
          },
        },
      };
      set({ metaIndex: newMeta });
      saveMetaIndex(repoConfig, newMeta).catch(console.error);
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
    set({ localVaultHandle: handle, localVaultFolderName: name });
  },

  unlinkLocalVault: () => {
    try { localStorage.removeItem(STORAGE_KEY_VAULT_NAME); } catch {}
    set({ localVaultHandle: null, localVaultFolderName: null });
  },

  toggleAutoLocalVault: () => {
    set((state) => {
      const next = !state.isAutoLocalVaultEnabled;
      try { localStorage.setItem(STORAGE_KEY_VAULT_AUTO, String(next)); } catch {}
      return { isAutoLocalVaultEnabled: next };
    });
  },

  setSearchQuery: (query) => set({ searchQuery: query }),
  setSelectedLanguage: (lang) => set({ selectedLanguage: lang }),
  setSelectedFolder: (folder) => set({ selectedFolder: folder }),
  toggleStarredOnly: () => set((state) => ({ showStarredOnly: !state.showStarredOnly })),

  toggleViewMode: () => {
    set((state) => {
      let next: 'grid' | 'list' | 'split' = 'grid';
      if (state.viewMode === 'grid') next = 'list';
      else if (state.viewMode === 'list') next = 'split';
      else next = 'grid';
      return {
        viewMode: next,
        isEditorOpen: next === 'split' ? false : state.isEditorOpen,
      };
    });
  },

  setViewMode: (mode) => {
    set((state) => ({
      viewMode: mode,
      isEditorOpen: mode === 'split' ? false : state.isEditorOpen,
    }));
  },

  clearError: () => set({ error: null }),

  initialize: async () => {
    const savedConfig = loadSavedConfig();
    if (!savedConfig) return;

    set({ isLoading: true });
    try {
      const { username, avatarUrl } = await validateToken(savedConfig.token);
      set({
        isAuthenticated: true,
        repoConfig: savedConfig,
        username,
        avatarUrl,
        isLoading: false,
      });
      await get().loadSnippets();
    } catch {
      persistConfig(null);
      set({
        isAuthenticated: false,
        repoConfig: null,
        isLoading: false,
      });
    }
  },
}));

// 挂载到全局 window 对象便于开发环境实机调试走查
if (typeof window !== 'undefined') {
  (window as unknown as { __APP_STORE__: typeof useAppStore }).__APP_STORE__ = useAppStore;
}

