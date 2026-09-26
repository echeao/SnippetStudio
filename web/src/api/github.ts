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
 * 校验是否为合法的 GitHub 40 位十六进制 Git Blob SHA-1
 * @param sha 待校验的字符串
 */
export function isRealGitSha(sha?: string | null): sha is string {
  return typeof sha === 'string' && /^[0-9a-f]{40}$/i.test(sha.trim());
}

/**
 * 安全的 UTF-8 转 Base64 编码（原生支持中文、特殊符号与多字节 Emoji）
 * @param str 原始字符串
 */
export function utf8ToBase64(str: string): string {
  const bytes = new TextEncoder().encode(str);
  let binary = '';
  const len = bytes.byteLength;
  for (let i = 0; i < len; i++) {
    binary += String.fromCharCode(bytes[i]);
  }
  return btoa(binary);
}

/**
 * 安全的 Base64 转 UTF-8 解码（原生容错解码，不因异常字节序列抛出 URIError）
 * @param base64 Base64 字符串
 */
export function base64ToUtf8(base64: string): string {
  try {
    const clean = base64.replace(/\s/g, '');
    const binary = atob(clean);
    const bytes = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i++) {
      bytes[i] = binary.charCodeAt(i);
    }
    return new TextDecoder('utf-8', { fatal: false }).decode(bytes);
  } catch {
    return '';
  }
}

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
      const content = base64ToUtf8(data.content);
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
 * 针对 GitHub API 速率限制进行了并发池调优 (Concurrency Pool: 5)，并结合 allSettled 做到单项容错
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

  // 并发池控制（限制最大并发数为 5，防止突发流量触发 GitHub 403 Secondary Rate Limit）
  const CONCURRENCY_LIMIT = 5;
  const snippets: Snippet[] = [];

  for (let i = 0; i < files.length; i += CONCURRENCY_LIMIT) {
    const chunk = files.slice(i, i + CONCURRENCY_LIMIT);
    const chunkResults = await Promise.allSettled(
      chunk.map(async (file) => {
        const { data } = await octokit.rest.repos.getContent({
          owner: config.owner,
          repo: config.repo,
          path: file.path,
          ref: config.branch,
        });

        let content = '';
        if (!Array.isArray(data) && data.type === 'file' && data.content) {
          content = base64ToUtf8(data.content);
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

    for (const res of chunkResults) {
      if (res.status === 'fulfilled') {
        snippets.push(res.value);
      } else {
        console.warn('[GitHub API] 单个片段内容拉取跳过:', res.reason);
      }
    }
  }

  return { snippets, metaIndex: meta };
}

/**
 * 创建或更新一个代码片段文件到 GitHub 仓库
 * 自动预探测远端文件是否存在：
 * 1. 远端不存在：严禁携带 sha 参数，防止 GitHub 报 422 错误
 * 2. 远端已存在：强制携带远端真实 SHA；若发现本地与远端产生并发修改，抛出 409 激活分支隔离
 * @param config 仓库配置
 * @param snippet 代码片段数据
 * @returns 更新后的文件 SHA
 */
export async function saveSnippet(
  config: RepoConfig,
  snippet: Snippet
): Promise<string> {
  const octokit = createOctokit(config.token);

  // 步骤 1：远端探针 —— 获取远端当前文件的真实存在性与 SHA-1 指纹
  let remoteSha: string | undefined;
  let remoteContent: string | undefined;
  try {
    const { data } = await octokit.rest.repos.getContent({
      owner: config.owner,
      repo: config.repo,
      path: snippet.path,
      ref: config.branch,
    });
    if (!Array.isArray(data) && data.type === 'file') {
      remoteSha = data.sha;
      if (data.content) {
        remoteContent = base64ToUtf8(data.content);
      }
    }
  } catch (error: unknown) {
    // 404 / Not Found 说明远端当前无此文件，可以安全作为全新文件创建
    if (!isNotFoundError(error)) {
      throw error;
    }
  }

  // 步骤 2：OCC 乐观并发控制检查
  // 判定冲突条件：
  // 条件 A：本地先前已同步真实基准 Git SHA，但远端当前 SHA 与本地基准不一致（远端已被其他设备修改）
  // 条件 B：本地无基准 SHA（本地新建草稿），但远端已存在该文件且内容不同（防止静默冲掉远端存量代码）
  const isShaMismatched = isRealGitSha(snippet.sha) && snippet.sha !== remoteSha;
  const isUnsyncedOverwrite =
    !isRealGitSha(snippet.sha) &&
    Boolean(remoteContent && remoteContent.trim() !== snippet.content.trim());

  if (remoteSha && (isShaMismatched || isUnsyncedOverwrite)) {
    const conflictReason = isShaMismatched
      ? `远端代码已被修改（远端 SHA: ${remoteSha.slice(0, 7)}, 本地基准 SHA: ${snippet.sha.slice(0, 7)}）`
      : `远端已存在同名且内容不同的文件（远端 SHA: ${remoteSha.slice(0, 7)}），为防覆盖已激活冲突隔离`;
    const conflictErr = new Error(conflictReason);
    (conflictErr as unknown as { status: number; remoteContent?: string }).status = 409;
    (conflictErr as unknown as { remoteContent?: string }).remoteContent = remoteContent;
    throw conflictErr;
  }

  // 步骤 3：提交更新或新建
  // 必须只传递远端探查到的 remoteSha，严禁传递本地的假 SHA（如 local-xxx）
  const base64Content = utf8ToBase64(snippet.content);
  try {
    const { data } = await octokit.rest.repos.createOrUpdateFileContents({
      owner: config.owner,
      repo: config.repo,
      path: snippet.path,
      message: remoteSha
        ? `更新: ${snippet.title}`
        : `新建: ${snippet.title}`,
      content: base64Content,
      branch: config.branch,
      ...(remoteSha ? { sha: remoteSha } : {}),
    });

    return data.content?.sha || '';
  } catch (putErr: unknown) {
    const status = putErr && typeof putErr === 'object' && 'status' in putErr ? (putErr as { status: number }).status : 0;
    if (status === 404) {
      throw new Error(`分支 '${config.branch}' 不存在或仓库为空，请在设置高级配置中确认目标分支（如 main 或 master）`);
    }
    if (status === 403 || status === 401) {
      throw new Error(`访问凭据权限不足 (${status})，请确保 GitHub PAT 勾选了 'repo' 或 'contents:write' 权限`);
    }
    throw putErr;
  }
}

/**
 * 健壮判断异常是否为 404 Not Found
 * 兼容数字 status、statusCode、嵌套 response.status 以及 message 包含 Not Found 文本
 */
export function isNotFoundError(error: unknown): boolean {
  if (!error || typeof error !== 'object') return false;
  const anyErr = error as Record<string, unknown>;
  if (anyErr.status === 404 || anyErr.statusCode === 404) return true;
  if (anyErr.response && typeof anyErr.response === 'object') {
    const resp = anyErr.response as Record<string, unknown>;
    if (resp.status === 404) return true;
  }
  const msg = typeof anyErr.message === 'string' ? anyErr.message : '';
  return msg.includes('Not Found') || msg.includes('404');
}

/**
 * 从 GitHub 仓库删除一个代码片段
 * 先探查远端是否存在及真实 SHA，若远端已不存在（404/Not Found）则幂等放行，绝不阻断队列
 * @param config 仓库配置
 * @param snippet 要删除的代码片段
 */
export async function deleteSnippet(
  config: RepoConfig,
  snippet: Snippet
): Promise<void> {
  const octokit = createOctokit(config.token);

  // 步骤 1：远端真实存在性探查
  let remoteSha: string | undefined;
  try {
    const { data } = await octokit.rest.repos.getContent({
      owner: config.owner,
      repo: config.repo,
      path: snippet.path,
      ref: config.branch,
    });
    if (!Array.isArray(data) && data.type === 'file') {
      remoteSha = data.sha;
    }
  } catch (error: unknown) {
    // 关键：若远端已不存在该文件（404 / Not Found），删除目的已天然达成，幂等放行视为成功！
    if (isNotFoundError(error)) {
      return;
    }
    throw error;
  }

  // 若远端无对应文件，无需向 GitHub 发起删除请求，幂等视为成功
  if (!remoteSha) {
    return;
  }

  // 步骤 2：向 GitHub 发起真实删除请求
  try {
    await octokit.rest.repos.deleteFile({
      owner: config.owner,
      repo: config.repo,
      path: snippet.path,
      message: `删除: ${snippet.title}`,
      sha: remoteSha,
      branch: config.branch,
    });
  } catch (error: unknown) {
    // 若远端文件在此期间已被删除或返回 404 Not Found，幂等放行视为成功，彻底杜绝死锁与无谓重试
    if (isNotFoundError(error)) {
      return;
    }
    throw error;
  }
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
    content: utf8ToBase64(content),
    branch: config.branch,
    ...(existingSha ? { sha: existingSha } : {}),
  });
}
