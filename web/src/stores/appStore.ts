/**
 * ========================================
 * Zustand 全局状态管理
 * 管理认证状态、片段列表、UI 交互状态
 * ========================================
 */

import { create } from 'zustand';
import type { Snippet, RepoConfig, SnippetMetaIndex } from '@/types/snippet';
import { fetchAllSnippets, saveSnippet, deleteSnippet as apiDeleteSnippet, saveMetaIndex, validateToken, verifyRepo } from '@/api/github';

/** localStorage 中仓库配置的存储键 */
const STORAGE_KEY_CONFIG = 'snippet-studio-repo-config';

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
  // ── 认证与配置 ──
  isAuthenticated: boolean;
  repoConfig: RepoConfig | null;
  username: string;
  avatarUrl: string;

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
  error: string | null;

  // ── 动作 ──
  /** 使用 PAT 登录并校验 */
  login: (token: string, owner: string, repo: string, branch?: string) => Promise<void>;
  /** 退出登录，清除所有状态 */
  logout: () => void;
  /** 从 GitHub 拉取全部代码片段 */
  loadSnippets: () => Promise<void>;
  /** 保存（创建或更新）一个代码片段 */
  saveSnippet: (snippet: Snippet) => Promise<void>;
  /** 删除一个代码片段 */
  deleteSnippet: (snippet: Snippet) => Promise<void>;
  /** 切换收藏状态 */
  toggleStar: (snippet: Snippet) => Promise<void>;
  /** 选中一个片段打开编辑器（分屏模式下右侧即时加载，其他模式下全屏打开） */
  selectSnippet: (snippet: Snippet | null) => void;
  /** 进入创建新片段模式 */
  startCreating: () => void;
  /** 关闭编辑器 */
  closeEditor: () => void;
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
  /** 初始化：尝试从本地存储恢复登录态 */
  initialize: () => Promise<void>;
}

export const useAppStore = create<AppStore>((set, get) => ({
  // ── 初始状态 ──
  isAuthenticated: false,
  repoConfig: null,
  username: '',
  avatarUrl: '',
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
  error: null,

  // ── 动作实现 ──
  login: async (token, owner, repo, branch = 'main') => {
    set({ isLoading: true, error: null });
    try {
      // 步骤 1：校验 PAT
      const { username, avatarUrl } = await validateToken(token);
      const config: RepoConfig = { token, owner, repo, branch };

      // 步骤 2：校验仓库
      const repoExists = await verifyRepo(config);
      if (!repoExists) {
        throw new Error(`仓库 ${owner}/${repo} 不存在或无访问权限`);
      }

      // 步骤 3：持久化配置并更新状态
      persistConfig(config);
      set({
        isAuthenticated: true,
        repoConfig: config,
        username,
        avatarUrl,
        isLoading: false,
      });

      // 步骤 4：自动拉取片段
      await get().loadSnippets();
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '认证失败';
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
      error: null,
    });
  },

  loadSnippets: async () => {
    const { repoConfig } = get();
    if (!repoConfig) return;

    set({ isLoading: true, error: null });
    try {
      const { snippets, metaIndex } = await fetchAllSnippets(repoConfig);
      // 按更新时间降序排列
      snippets.sort((a, b) => b.updatedAt - a.updatedAt);
      set({ snippets, metaIndex, isLoading: false });
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '拉取片段失败';
      set({ isLoading: false, error: message });
    }
  },

  saveSnippet: async (snippet) => {
    const { repoConfig, metaIndex } = get();
    if (!repoConfig) return;

    set({ isSaving: true, error: null });
    try {
      const newSha = await saveSnippet(repoConfig, snippet);
      const updatedSnippet = { ...snippet, sha: newSha, updatedAt: Date.now() };

      // 更新本地片段列表
      set((state) => {
        const idx = state.snippets.findIndex((s) => s.path === snippet.path);
        const newSnippets = [...state.snippets];
        if (idx >= 0) {
          newSnippets[idx] = updatedSnippet;
        } else {
          newSnippets.unshift(updatedSnippet);
        }

        // 同步更新元数据索引
        const newMeta: SnippetMetaIndex = {
          version: 1,
          snippets: {
            ...(state.metaIndex?.snippets || {}),
            [snippet.path]: {
              starred: updatedSnippet.starred,
              tags: updatedSnippet.tags,
              createdAt: updatedSnippet.createdAt,
              updatedAt: updatedSnippet.updatedAt,
            },
          },
        };

        // 异步保存元数据索引（不阻塞 UI）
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
    }
  },

  deleteSnippet: async (snippet) => {
    const { repoConfig, metaIndex } = get();
    if (!repoConfig) return;

    set({ isLoading: true, error: null });
    try {
      await apiDeleteSnippet(repoConfig, snippet);

      set((state) => {
        const newSnippets = state.snippets.filter((s) => s.path !== snippet.path);

        // 从元数据索引中移除
        const newMetaSnippets = { ...(state.metaIndex?.snippets || {}) };
        delete newMetaSnippets[snippet.path];
        const newMeta: SnippetMetaIndex = { version: 1, snippets: newMetaSnippets };

        // 异步同步元数据索引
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
    // 乐观更新 UI
    set((state) => {
      const idx = state.snippets.findIndex((s) => s.path === snippet.path);
      if (idx < 0) return state;
      const newSnippets = [...state.snippets];
      newSnippets[idx] = updatedSnippet;
      return { snippets: newSnippets, selectedSnippet: state.selectedSnippet?.path === snippet.path ? updatedSnippet : state.selectedSnippet };
    });

    // 异步更新元数据索引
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
    // 分屏模式下右侧面板内嵌展示与编辑，无需全屏弹开；网格/列表模式下点击卡片全屏弹开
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

  setSearchQuery: (query) => set({ searchQuery: query }),
  setSelectedLanguage: (lang) => set({ selectedLanguage: lang }),
  setSelectedFolder: (folder) => set({ selectedFolder: folder }),
  toggleStarredOnly: () => set((s) => ({ showStarredOnly: !s.showStarredOnly })),
  toggleViewMode: () =>
    set((s) => {
      const nextMode: Record<'grid' | 'list' | 'split', 'grid' | 'list' | 'split'> = {
        grid: 'list',
        list: 'split',
        split: 'grid',
      };
      return { viewMode: nextMode[s.viewMode] };
    }),
  setViewMode: (mode) => set({ viewMode: mode }),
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
      });
      await get().loadSnippets();
    } catch {
      // Token 失效，清除本地缓存
      persistConfig(null);
      set({ isLoading: false, error: '保存的认证信息已失效，请重新登录' });
    }
  },
}));
