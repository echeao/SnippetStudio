/**
 * ========================================
 * Snippet Studio Web 伴侣端 — 核心类型定义
 * 与手机端 SnippetEntity.kt 数据模型对齐
 * ========================================
 */

/** 代码片段核心数据结构（与手机端 Room Entity 字段一一映射） */
export interface Snippet {
  /** Git 仓库中的相对路径（如 "snippets/algorithms/quicksort.py"） */
  path: string;
  /** 代码片段标题（从文件名解析而来，去除扩展名） */
  title: string;
  /** 编程语言分类名（如 "Kotlin", "Python", "JavaScript"） */
  language: string;
  /** 代码正文内容 */
  content: string;
  /** 是否收藏 */
  starred: boolean;
  /** 逗号分隔的标签字符串 */
  tags: string;
  /** 所属文件夹路径（相对于 snippets/ 根目录） */
  folderPath: string;
  /** 创建时间戳（毫秒） */
  createdAt: number;
  /** 最后更新时间戳（毫秒） */
  updatedAt: number;
  /** GitHub 文件 SHA 值（用于更新时的版本校验） */
  sha: string;
}

/** .snippet-studio.json 元数据索引文件结构 */
export interface SnippetMetaIndex {
  /** 索引文件版本号 */
  version: number;
  /** 以文件相对路径为 key 的元数据映射 */
  snippets: Record<string, SnippetMeta>;
}

/** 单个片段的元数据（存储在索引文件中） */
export interface SnippetMeta {
  starred: boolean;
  tags: string;
  createdAt: number;
  updatedAt: number;
}

/** GitHub 仓库配置 */
export interface RepoConfig {
  /** GitHub PAT 令牌 */
  token: string;
  /** 仓库所有者（用户名或组织名） */
  owner: string;
  /** 仓库名称 */
  repo: string;
  /** 目标分支，默认 "main" */
  branch: string;
}

/** GitHub Contents API 返回的文件对象 */
export interface GitHubFile {
  name: string;
  path: string;
  sha: string;
  size: number;
  type: 'file' | 'dir';
  content?: string;
  encoding?: string;
  download_url: string | null;
}

/** 应用全局状态 */
export interface AppState {
  /** 是否已配置并通过认证 */
  isAuthenticated: boolean;
  /** 仓库配置信息 */
  repoConfig: RepoConfig | null;
  /** 代码片段列表 */
  snippets: Snippet[];
  /** 元数据索引 */
  metaIndex: SnippetMetaIndex | null;
  /** 当前选中的代码片段 */
  selectedSnippet: Snippet | null;
  /** 全局加载状态 */
  isLoading: boolean;
  /** 搜索关键词 */
  searchQuery: string;
  /** 当前选中的语言过滤器 */
  selectedLanguage: string | null;
  /** 当前选中的文件夹 */
  selectedFolder: string | null;
  /** 是否仅显示收藏 */
  showStarredOnly: boolean;
  /** 当前视图模式：grid 网格卡片 / split 三栏工作台（已移除冗余列表模式） */
  viewMode: 'grid' | 'split';
  /** 是否显示编辑器 */
  isEditorOpen: boolean;
  /** 是否为创建新片段模式 */
  isCreating: boolean;
}

/** 远端提交摘要实体（与 Android 端 RemoteCommitSummary 对齐） */
export interface RemoteCommitSummary {
  /** 7 位短 SHA */
  shaShort: string;
  /** 40 位完整 SHA */
  fullSha: string;
  /** 提交说明日志（第一行标题） */
  message: string;
  /** 提交者姓名 */
  authorName: string;
  /** 原始 ISO 时间戳 */
  dateRaw: string;
  /** 友好的相对时间（如 "10分钟前", "刚刚"） */
  relativeTime: string;
}

/** 远端状态感知枚举（与 Android 端 RemoteCheckStatus 对齐） */
export type RemoteCheckStatus =
  | 'IDLE'
  | 'CHECKING'
  | 'UP_TO_DATE'
  | 'BEHIND'
  | 'EMPTY_REPO'
  | 'ERROR';

/** 远端探针检查结果载荷（与 Android 端 RemoteCommitCheckResult 对齐） */
export type RemoteCommitCheckResult =
  | { type: 'UP_TO_DATE' }
  | { type: 'HAS_UPDATE'; commitSummary: RemoteCommitSummary; etag?: string }
  | { type: 'EMPTY_REPO' }
  | { type: 'FAILURE'; message: string };

