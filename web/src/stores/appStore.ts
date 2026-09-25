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
const STORAGE_KEY_LOCAL_SNIPPETS = 'snippet-studio-local-snippets';
const STORAGE_KEY_LOCAL_META = 'snippet-studio-local-meta';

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

/** 从 localStorage 恢复已保存的本地代码片段 */
function loadLocalSnippets(): Snippet[] | null {
  try {
    const saved = localStorage.getItem(STORAGE_KEY_LOCAL_SNIPPETS);
    if (saved) return JSON.parse(saved);
  } catch { /* 静默忽略解析失败 */ }
  return null;
}

/** 将本地代码片段持久化到 localStorage */
function persistLocalSnippets(snippets: Snippet[]) {
  try {
    localStorage.setItem(STORAGE_KEY_LOCAL_SNIPPETS, JSON.stringify(snippets));
  } catch { /* 静默忽略 */ }
}

/** 从 localStorage 恢复已保存的本地元数据索引 */
function loadLocalMeta(): SnippetMetaIndex | null {
  try {
    const saved = localStorage.getItem(STORAGE_KEY_LOCAL_META);
    if (saved) return JSON.parse(saved);
  } catch { /* 静默忽略解析失败 */ }
  return null;
}

/** 将本地元数据持久化到 localStorage */
function persistLocalMeta(meta: SnippetMetaIndex | null) {
  try {
    if (meta) {
      localStorage.setItem(STORAGE_KEY_LOCAL_META, JSON.stringify(meta));
    } else {
      localStorage.removeItem(STORAGE_KEY_LOCAL_META);
    }
  } catch { /* 静默忽略 */ }
}

/** 预置内置演示片段（首次冷启动且无云端配置时呈现） */
const DEFAULT_DEMO_SNIPPETS: Snippet[] = [
  {
    path: 'snippets/快速开始/欢迎使用_SnippetStudio.md',
    title: '欢迎使用 Snippet Studio (离线工作台)',
    content: `# 🚀 欢迎使用 Snippet Studio Web 伴侣端

Snippet Studio 是一款专为极客开发者量身定制的高性能代码片段资产管理工具。

## 🌟 核心特性
- **免登录即开即用**：即使没有配置 GitHub 令牌，您也可以在纯本地模式下完整创建、修改、归档和管理全部代码片段。
- **随时云端互联**：点击左下角或右上角设置图标，随时录入 GitHub PAT 与目标仓库，即可一键双向漫游同步。
- **本地物理落盘 (Local Vault)**：支持通过现代浏览器 File System Access API 直接将代码片段同步至本地物理文件夹，零格式锁定。
- **三栏分屏工作台**：支持流体网格、紧凑列表与三栏实时编辑对照。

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
    sha: 'local-demo-1',
  },
  {
    path: 'snippets/前端与动效/晶体微光按钮组件.html',
    title: '晶体微光按钮组件 (HTML/CSS)',
    content: `<!DOCTYPE html>
<html lang="zh-CN">
<head>
  <meta charset="UTF-8" />
  <style>
    body {
      margin: 0;
      min-height: 100vh;
      display: flex;
      align-items: center;
      justify-content: center;
      background: #0f172a;
      font-family: system-ui, -apple-system, sans-serif;
    }
    .crystal-btn {
      position: relative;
      padding: 14px 28px;
      font-size: 15px;
      font-weight: 600;
      color: #fff;
      background: rgba(255, 255, 255, 0.05);
      backdrop-filter: blur(16px);
      border: 1px solid rgba(255, 255, 255, 0.15);
      border-radius: 14px;
      box-shadow: 0 8px 32px rgba(0, 0, 0, 0.3);
      cursor: pointer;
      transition: all 0.2s cubic-bezier(0.16, 1, 0.3, 1);
      overflow: hidden;
    }
    .crystal-btn:hover {
      background: rgba(255, 255, 255, 0.1);
      border-color: rgba(59, 130, 246, 0.5);
      box-shadow: 0 12px 40px rgba(59, 130, 246, 0.25);
      transform: translateY(-2px);
    }
  </style>
</head>
<body>
  <button class="crystal-btn">✨ 极光微晶交互</button>
</body>
</html>`,
    language: 'html',
    folderPath: '前端与动效',
    updatedAt: Date.now() - 1800000,
    createdAt: Date.now() - 7200000,
    starred: false,
    tags: 'CSS,动效,HTML',
    sha: 'local-demo-2',
  },
  {
    path: 'snippets/实用算法/高刷调度防抖器.ts',
    title: '高刷调度防抖器 (TypeScript)',
    content: `/**
 * 针对 120Hz/60Hz 动态屏幕调度的现代防抖封装
 * 优先采用 requestAnimationFrame 避免掉帧与布局抖动
 */
export function rafDebounce<T extends (...args: any[]) => void>(fn: T): (...args: Parameters<T>) => void {
  let frameId: number | null = null;
  return function (...args: Parameters<T>) {
    if (frameId !== null) {
      cancelAnimationFrame(frameId);
    }
    frameId = requestAnimationFrame(() => {
      fn(...args);
      frameId = null;
    });
  };
}
`,
    language: 'typescript',
    folderPath: '实用算法',
    updatedAt: Date.now() - 900000,
    createdAt: Date.now() - 10800000,
    starred: true,
    tags: 'TS,防抖,性能',
    sha: 'local-demo-3',
  },
];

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

  snippets: loadLocalSnippets() || [],
  metaIndex: loadLocalMeta(),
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
      // 保留当前本地片段，避免退出云端后页面空白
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

      // 同步到本地缓存备份，便于离线无网时平滑浏览
      persistLocalSnippets(snippets);
      persistLocalMeta(metaIndex);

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

    set({ isSaving: true, error: null });
    try {
      let finalSha = snippet.sha || `local-${Date.now()}`;
      const isPathChanged = Boolean(oldPath && oldPath !== snippet.path);

      // 1. 若已配置 GitHub 目标仓库，同步提交至云端新路径
      if (repoConfig) {
        finalSha = await apiSaveSnippet(repoConfig, snippet);

        // 1.1 若发生跨目录重命名/迁移，清理 GitHub 上的旧文件
        if (isPathChanged && oldPath) {
          try {
            const oldSnippetPlaceholder = { path: oldPath, sha: snippet.sha, title: snippet.title } as Snippet;
            await apiDeleteSnippet(repoConfig, oldSnippetPlaceholder);
          } catch (delErr) {
            console.warn('保存新路径时清理 GitHub 旧文件异常 (非致命):', delErr);
          }
        }
      }

      const updatedSnippet: Snippet = {
        ...snippet,
        sha: finalSha,
        updatedAt: Date.now(),
      };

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

      // 3. 更新内存列表与元数据索引，并持久化到本地 localStorage 保证离线不丢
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

        if (repoConfig) {
          saveMetaIndex(repoConfig, newMeta).catch(console.error);
        }

        // 本地离线持久化落地
        persistLocalSnippets(newSnippets);
        persistLocalMeta(newMeta);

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

      let finalSha = snippet.sha || `local-${Date.now()}`;

      // 1. 若已连接云端，则提交新路径并删除旧路径
      if (repoConfig) {
        const movedSnippet: Snippet = {
          ...snippet,
          path: newPath,
          folderPath: cleanFolder,
          updatedAt: Date.now(),
        };
        finalSha = await apiSaveSnippet(repoConfig, movedSnippet);
        if (oldPath && oldPath !== newPath && snippet.sha) {
          try {
            await apiDeleteSnippet(repoConfig, snippet);
          } catch (delErr) {
            console.warn('从旧目录移除旧文件提示:', delErr);
          }
        }
      }

      const updatedSnippet: Snippet = {
        ...snippet,
        path: newPath,
        folderPath: cleanFolder,
        sha: finalSha,
        updatedAt: Date.now(),
      };

      // 2. 本地物理工作区同步
      if (localVaultHandle && isAutoLocalVaultEnabled) {
        writeSnippetToLocalVault(localVaultHandle, updatedSnippet).catch((err) => {
          console.warn('本地新文件落盘失败:', err);
        });
        deleteSnippetFromLocalVault(localVaultHandle, snippet).catch((err) => {
          console.warn('本地旧文件清理失败:', err);
        });
      }

      // 3. 迁移元数据索引并更新内存与本地持久化
      set((state) => {
        const newSnippets = state.snippets.map((s) => (s.path === oldPath ? updatedSnippet : s));
        const newMetaSnippets = { ...(state.metaIndex?.snippets || {}) };
        delete newMetaSnippets[oldPath];
        newMetaSnippets[newPath] = {
          starred: updatedSnippet.starred,
          tags: updatedSnippet.tags,
          createdAt: updatedSnippet.createdAt,
          updatedAt: updatedSnippet.updatedAt,
        };
        const newMeta: SnippetMetaIndex = { version: 1, snippets: newMetaSnippets };
        if (repoConfig) {
          saveMetaIndex(repoConfig, newMeta).catch(console.error);
        }
        persistLocalSnippets(newSnippets);
        persistLocalMeta(newMeta);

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
    const { repoConfig, localVaultHandle, isAutoLocalVaultEnabled } = get();

    set({ isLoading: true, error: null });
    try {
      if (repoConfig) {
        await apiDeleteSnippet(repoConfig, snippet);
      }

      if (localVaultHandle && isAutoLocalVaultEnabled) {
        deleteSnippetFromLocalVault(localVaultHandle, snippet).catch((err) => {
          console.warn('本地文件删除失败:', err);
        });
      }

      set((state) => {
        const newSnippets = state.snippets.filter((s) => s.path !== snippet.path);
        const newMetaSnippets = { ...(state.metaIndex?.snippets || {}) };
        delete newMetaSnippets[snippet.path];
        const newMeta: SnippetMetaIndex = { version: 1, snippets: newMetaSnippets };

        if (repoConfig) {
          saveMetaIndex(repoConfig, newMeta).catch(console.error);
        }
        persistLocalSnippets(newSnippets);
        persistLocalMeta(newMeta);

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

      persistLocalSnippets(newSnippets);
      persistLocalMeta(newMeta);

      const { repoConfig } = get();
      if (repoConfig) {
        saveMetaIndex(repoConfig, newMeta).catch(console.error);
      }

      return {
        snippets: newSnippets,
        metaIndex: newMeta,
        selectedSnippet: state.selectedSnippet?.path === snippet.path ? updatedSnippet : state.selectedSnippet,
      };
    });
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
    // 1. 优先从本地离线缓存加载代码片段与元数据索引
    let localSnippets = loadLocalSnippets();
    const localMeta = loadLocalMeta();

    const savedConfig = loadSavedConfig();

    // 首次冷启动且无云端配置时，自动植入高质感初始内置示例片段
    if ((!localSnippets || localSnippets.length === 0) && !savedConfig) {
      localSnippets = DEFAULT_DEMO_SNIPPETS;
      persistLocalSnippets(localSnippets);
    }

    if (localSnippets && localSnippets.length > 0) {
      set({ snippets: localSnippets, metaIndex: localMeta });
    }

    // 2. 若未配置云端仓库，保持免登录本地模式，流程顺畅结束
    if (!savedConfig) {
      set({ isAuthenticated: false, repoConfig: null });
      return;
    }

    // 3. 若存在云端配置，尝试静默校验并拉取远程仓库最新代码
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
    } catch (err) {
      console.warn('云端鉴权探针提示: 暂无法连接至远程仓库，降级使用本地离线资产', err);
      // 保留本地片段不抹除，仅将鉴权状态置为未认证，避免白板
      set({
        isAuthenticated: false,
        isLoading: false,
      });
    }
  },
}));

// 挂载到全局 window 对象便于开发环境实机调试走查
if (typeof window !== 'undefined') {
  (window as unknown as { __APP_STORE__: typeof useAppStore }).__APP_STORE__ = useAppStore;
}

