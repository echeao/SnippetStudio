/**
 * ========================================
 * GitHub API 封装层
 * 仅实现 Repo 模式的 Contents API 调用
 * 使用 Octokit 官方 SDK
 * ========================================
 */

import { Octokit } from 'octokit';
import type { GitHubFile, RepoConfig, Snippet, SnippetMeta, SnippetMetaIndex } from '@/types/snippet';
import { getLanguageFromFilename } from '@/utils/language';

/** 元数据索引文件在仓库中的固定路径 */
const META_INDEX_PATH = '.snippet-studio.json';
/** 代码片段在仓库中的根目录 */
const SNIPPETS_DIR = 'snippets';

/**
 * 创建已鉴权的 Octokit 实例
 * @param token GitHub Personal Access Token
 */
function createOctokit(token: string): Octokit {
  return new Octokit({ auth: token });
}

/**
 * 校验 GitHub PAT 并获取用户信息
 * @param token GitHub PAT
 * @returns 用户名与头像 URL，校验失败则抛出异常
 */
export async function validateToken(token: string): Promise<{ username: string; avatarUrl: string }> {
  const octokit = createOctokit(token);
  const { data } = await octokit.rest.users.getAuthenticated();
  return {
    username: data.login,
    avatarUrl: data.avatar_url,
  };
}

/**
 * 校验目标仓库是否存在且可写
 * @param config 仓库配置
 * @returns 仓库存在返回 true
 */
export async function verifyRepo(config: RepoConfig): Promise<boolean> {
  const octokit = createOctokit(config.token);
  try {
    await octokit.rest.repos.get({
      owner: config.owner,
      repo: config.repo,
    });
    return true;
  } catch {
    return false;
  }
}

/**
 * 递归获取仓库 snippets/ 目录下的所有文件
 * @param config 仓库配置
 * @param dirPath 目录路径，默认为 snippets/
 * @returns 扁平化的文件列表
 */
async function fetchFilesRecursive(
  octokit: Octokit,
  config: RepoConfig,
  dirPath: string = SNIPPETS_DIR
): Promise<GitHubFile[]> {
  try {
    const { data } = await octokit.rest.repos.getContent({
      owner: config.owner,
      repo: config.repo,
      path: dirPath,
      ref: config.branch,
    });

    if (!Array.isArray(data)) return [];

    const files: GitHubFile[] = [];
    for (const item of data) {
      if (item.type === 'file') {
        files.push(item as unknown as GitHubFile);
      } else if (item.type === 'dir') {
        // 递归获取子目录
        const subFiles = await fetchFilesRecursive(octokit, config, item.path);
        files.push(...subFiles);
      }
    }
    return files;
  } catch (error: unknown) {
    // 目录不存在时返回空列表
    if (error && typeof error === 'object' && 'status' in error && (error as { status: number }).status === 404) {
      return [];
    }
    throw error;
  }
}

/**
 * 获取元数据索引文件内容
 * @param config 仓库配置
 * @returns 解析后的元数据索引，不存在则返回默认空索引
 */
async function fetchMetaIndex(
  octokit: Octokit,
  config: RepoConfig
): Promise<{ meta: SnippetMetaIndex; sha: string | null }> {
  try {
    const { data } = await octokit.rest.repos.getContent({
      owner: config.owner,
      repo: config.repo,
      path: META_INDEX_PATH,
      ref: config.branch,
    });

    if (!Array.isArray(data) && data.type === 'file' && data.content) {
      const content = atob(data.content.replace(/\n/g, ''));
      const meta = JSON.parse(content) as SnippetMetaIndex;
      return { meta, sha: data.sha };
    }
  } catch {
    // 文件不存在，返回默认
  }
  return {
    meta: { version: 1, snippets: {} },
    sha: null,
  };
}

/**
 * 从 GitHub 仓库拉取全部代码片段
 * @param config 仓库配置
 * @returns 完整的代码片段列表与元数据索引
 */
export async function fetchAllSnippets(
  config: RepoConfig
): Promise<{ snippets: Snippet[]; metaIndex: SnippetMetaIndex }> {
  const octokit = createOctokit(config.token);

  // 并行拉取文件列表和元数据索引
  const [files, { meta }] = await Promise.all([
    fetchFilesRecursive(octokit, config),
    fetchMetaIndex(octokit, config),
  ]);

  // 逐个获取文件内容并映射为 Snippet 对象
  const snippets: Snippet[] = await Promise.all(
    files.map(async (file) => {
      // 获取文件内容
      const { data } = await octokit.rest.repos.getContent({
        owner: config.owner,
        repo: config.repo,
        path: file.path,
        ref: config.branch,
      });

      let content = '';
      if (!Array.isArray(data) && data.type === 'file' && data.content) {
        content = decodeURIComponent(escape(atob(data.content.replace(/\n/g, ''))));
      }

      // 从路径解析文件夹和标题
      const relativePath = file.path.startsWith(`${SNIPPETS_DIR}/`)
        ? file.path.slice(SNIPPETS_DIR.length + 1)
        : file.path;
      const parts = relativePath.split('/');
      const filename = parts.pop() || file.name;
      const folderPath = parts.join('/');
      const title = filename.replace(/\.[^/.]+$/, ''); // 去除扩展名

      // 从元数据索引中获取补充信息
      const fileMeta: SnippetMeta = meta.snippets[file.path] || {
        starred: false,
        tags: '',
        createdAt: Date.now(),
        updatedAt: Date.now(),
      };

      return {
        path: file.path,
        title,
        language: getLanguageFromFilename(filename),
        content,
        starred: fileMeta.starred,
        tags: fileMeta.tags,
        folderPath,
        createdAt: fileMeta.createdAt,
        updatedAt: fileMeta.updatedAt,
        sha: file.sha,
      } satisfies Snippet;
    })
  );

  return { snippets, metaIndex: meta };
}

/**
 * 创建或更新一个代码片段文件到 GitHub 仓库
 * @param config 仓库配置
 * @param snippet 代码片段数据
 * @returns 更新后的文件 SHA
 */
export async function saveSnippet(
  config: RepoConfig,
  snippet: Snippet
): Promise<string> {
  const octokit = createOctokit(config.token);

  const { data } = await octokit.rest.repos.createOrUpdateFileContents({
    owner: config.owner,
    repo: config.repo,
    path: snippet.path,
    message: snippet.sha
      ? `更新: ${snippet.title}`
      : `新建: ${snippet.title}`,
    content: btoa(unescape(encodeURIComponent(snippet.content))),
    branch: config.branch,
    ...(snippet.sha ? { sha: snippet.sha } : {}),
  });

  return data.content?.sha || '';
}

/**
 * 从 GitHub 仓库删除一个代码片段
 * @param config 仓库配置
 * @param snippet 要删除的代码片段
 */
export async function deleteSnippet(
  config: RepoConfig,
  snippet: Snippet
): Promise<void> {
  const octokit = createOctokit(config.token);

  await octokit.rest.repos.deleteFile({
    owner: config.owner,
    repo: config.repo,
    path: snippet.path,
    message: `删除: ${snippet.title}`,
    sha: snippet.sha,
    branch: config.branch,
  });
}

/**
 * 保存元数据索引文件到 GitHub 仓库
 * @param config 仓库配置
 * @param metaIndex 元数据索引
 */
export async function saveMetaIndex(
  config: RepoConfig,
  metaIndex: SnippetMetaIndex
): Promise<void> {
  const octokit = createOctokit(config.token);

  // 先尝试获取现有文件的 SHA
  let existingSha: string | undefined;
  try {
    const { data } = await octokit.rest.repos.getContent({
      owner: config.owner,
      repo: config.repo,
      path: META_INDEX_PATH,
      ref: config.branch,
    });
    if (!Array.isArray(data) && data.type === 'file') {
      existingSha = data.sha;
    }
  } catch {
    // 文件不存在，将创建新文件
  }

  const content = JSON.stringify(metaIndex, null, 2);
  await octokit.rest.repos.createOrUpdateFileContents({
    owner: config.owner,
    repo: config.repo,
    path: META_INDEX_PATH,
    message: '同步: 更新元数据索引',
    content: btoa(unescape(encodeURIComponent(content))),
    branch: config.branch,
    ...(existingSha ? { sha: existingSha } : {}),
  });
}
