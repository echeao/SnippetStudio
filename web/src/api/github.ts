/**
 * ========================================
 * GitHub API 协议与通信封装层
 * 基于 Octokit 官方 SDK 构建
 * 实现仓库模式 Contents API、Git Trees API 与 Git Blobs API 协同交互
 * 内置 OCC 乐观并发控制、大文件容灾、TOCTOU 竞态拦截与路径安全边界
 * ========================================
 */

import { Octokit } from 'octokit';
import type {
  RepoConfig,
  Snippet,
  SnippetMeta,
  SnippetMetaIndex,
  RemoteCommitCheckResult,
  RemoteCommitSummary,
} from '@/types/snippet';
import { getLanguageFromFilename } from '@/utils/language';

/** 元数据索引文件在仓库中的固定路径 */
const META_INDEX_PATH = '.snippet-studio.json';
/** 代码片段在仓库中的根目录 */
const SNIPPETS_DIR = 'snippets';

/**
 * 校验是否为合法的 GitHub 40 位十六进制 Git Blob SHA-1 指纹
 * @param sha 待校验的字符串
 */
export function isRealGitSha(sha?: string | null): sha is string {
  return typeof sha === 'string' && /^[0-9a-f]{40}$/i.test(sha.trim());
}

/**
 * 校验并净化仓库内代码片段路径
 * 严格防范真正的相对路径逃逸攻击，同时兼容文件名中含有省略号（如 '....txt'）的合法场景
 * @param path 目标路径
 */
export function sanitizeSnippetPath(path: string): string {
  // 1. 规范化路径分隔符为正斜杠，并消除连续多斜杠
  const normalized = path.replace(/\\/g, '/').replace(/\/+/g, '/').trim();

  // 2. 严禁以绝对根路径开头
  if (normalized.startsWith('/')) {
    throw new Error(`非法路径参数: '${path}'，严禁以根目录斜杠开头`);
  }

  // 3. 严格按路径分段 (Path Segments) 独立校验：只有独立段落为 '..' 或 '.' 时才判定为逃逸
  const segments = normalized.split('/');
  for (const segment of segments) {
    const trimmed = segment.trim();
    if (trimmed === '..' || trimmed === '.') {
      throw new Error(`非法路径参数: '${path}'，严禁包含相对路径跳跃段落 ('..' 或 '.')`);
    }
  }

  // 4. 强制限定在 snippets/ 根命名空间下
  if (!normalized.startsWith(`${SNIPPETS_DIR}/`)) {
    return `${SNIPPETS_DIR}/${normalized.replace(/^snippets\/?/, '')}`;
  }
  return normalized;
}

/**
 * 高性能 UTF-8 转 Base64 编码
 * 采用 32KB 分块转换，彻底消除大文件逐字符拼接产生的大量垃圾对象与 V8 GC 尖峰停顿
 * 原生支持中文、复杂符号与多字节 Emoji
 * @param str 原始字符串
 */
export function utf8ToBase64(str: string): string {
  const bytes = new TextEncoder().encode(str);
  const CHUNK_SIZE = 0x8000; // 32KB 分块步长
  let binary = '';
  for (let i = 0; i < bytes.length; i += CHUNK_SIZE) {
    const chunk = bytes.subarray(i, i + CHUNK_SIZE);
    binary += String.fromCharCode.apply(null, chunk as unknown as number[]);
  }
  return btoa(binary);
}

/**
 * 安全的 Base64 转 UTF-8 解码
 * 针对异常格式进行严谨捕获，杜绝因解码失败静默返回空字符串导致云端代码被清空的风险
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
  } catch (error) {
    console.error('[GitHub API] Base64 解码异常:', error);
    throw new Error('代码片段 Base64 解码失败，为防止数据被静默冲洗已阻断本次解析');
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
 * 校验目标仓库是否存在且可访问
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
 * 健壮获取单个文件的完整文本内容
 * 深度兼容 GitHub 官方 1MB 阈值特性：
 * - 小于等于 1MB 时：直接从 Contents API 的 content 字段解码
 * - 大于 1MB 时：自动降级调用 Git Blobs API 获取完整 Base64 内容，彻底避免大文件被静默变空！
 * @param octokit Octokit 实例
 * @param config 仓库配置
 * @param path 文件在仓库中的相对路径
 * @param knownSha 可选的已知 Git Blob SHA
 */
async function fetchFileContent(
  octokit: Octokit,
  config: RepoConfig,
  path: string,
  knownSha?: string
): Promise<string> {
  const { data } = await octokit.rest.repos.getContent({
    owner: config.owner,
    repo: config.repo,
    path,
    ref: config.branch,
  });

  if (!Array.isArray(data) && data.type === 'file') {
    // 场景 1：文件尺寸在 1MB 内，直接包含 Base64 content
    if (data.content) {
      return base64ToUtf8(data.content);
    }

    // 场景 2：文件尺寸 > 1MB，GitHub Contents API 不返回 content，需通过 Git Blobs API 补全
    const blobSha = data.sha || knownSha;
    if (blobSha) {
      const blob = await octokit.rest.git.getBlob({
        owner: config.owner,
        repo: config.repo,
        file_sha: blobSha,
      });
      if (blob.data.content) {
        return base64ToUtf8(blob.data.content);
      }
    }
  }

  return '';
}

/**
 * 高性能获取仓库 snippets/ 目录下的所有文件列表
 * 策略优化：
 * 1. 优先使用 Git Trees API 递归单次抓取完整目录树（仅消耗 1 次 API 配额，根治 N 轮递归请求）
 * 2. 若 Git Trees 遭遇空树或特殊异常，平滑降级至递归 Contents API
 * @param octokit Octokit 实例
 * @param config 仓库配置
 */
async function fetchSnippetFiles(
  octokit: Octokit,
  config: RepoConfig
): Promise<Array<{ path: string; sha: string; name: string }>> {
  try {
    // 方案 A：单次调用 Git Trees API 获取全量文件树
    const { data: treeData } = await octokit.rest.git.getTree({
      owner: config.owner,
      repo: config.repo,
      tree_sha: config.branch,
      recursive: '1',
    });

    if (treeData && Array.isArray(treeData.tree)) {
      // 截断的文件树会把「未列出」误判成「已删除」，必须降级走完整递归列表。
      if (treeData.truncated) {
        return fetchFilesRecursiveFallback(octokit, config, SNIPPETS_DIR);
      }
      const result: Array<{ path: string; sha: string; name: string }> = [];
      const prefix = `${SNIPPETS_DIR}/`;

      for (const item of treeData.tree) {
        if (item.type === 'blob' && item.path && item.path.startsWith(prefix) && item.sha) {
          const parts = item.path.split('/');
          const name = parts[parts.length - 1] || item.path;
          result.push({
            path: item.path,
            sha: item.sha,
            name,
          });
        }
      }
      return result;
    }
  } catch (treeErr) {
    console.warn('[GitHub API] Git Trees 快速枚举不可用，降级为递归 Contents API:', treeErr);
  }

  // 方案 B：降级递归 Contents API 兜底
  return fetchFilesRecursiveFallback(octokit, config, SNIPPETS_DIR);
}

/**
 * 递归 Contents API 降级实现（仅在 Git Trees API 失败时作为兜底使用）
 */
async function fetchFilesRecursiveFallback(
  octokit: Octokit,
  config: RepoConfig,
  dirPath: string
): Promise<Array<{ path: string; sha: string; name: string }>> {
  try {
    const { data } = await octokit.rest.repos.getContent({
      owner: config.owner,
      repo: config.repo,
      path: dirPath,
      ref: config.branch,
    });

    if (!Array.isArray(data)) return [];

    const files: Array<{ path: string; sha: string; name: string }> = [];
    for (const item of data) {
      if (item.type === 'file') {
        files.push({
          path: item.path,
          sha: item.sha,
          name: item.name,
        });
      } else if (item.type === 'dir') {
        const subFiles = await fetchFilesRecursiveFallback(octokit, config, item.path);
        files.push(...subFiles);
      }
    }
    return files;
  } catch (error: unknown) {
    if (isNotFoundError(error)) {
      return [];
    }
    throw error;
  }
}

/**
 * 获取元数据索引文件内容
 * @param octokit Octokit 实例
 * @param config 仓库配置
 * @returns 解析后的元数据索引，不存在则返回默认空索引
 */
async function fetchMetaIndex(
  octokit: Octokit,
  config: RepoConfig
): Promise<
  | { status: 'ok'; meta: SnippetMetaIndex; sha: string }
  | { status: 'missing' }
  | { status: 'error'; error: unknown }
> {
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
      if (!meta || typeof meta !== 'object' || typeof meta.snippets !== 'object' || meta.snippets === null) {
        return { status: 'error', error: new Error('元数据索引格式不合法') };
      }
      return { status: 'ok', meta, sha: data.sha };
    }
    return { status: 'missing' };
  } catch (error: unknown) {
    if (isNotFoundError(error)) {
      return { status: 'missing' };
    }
    // 网络或解析失败绝不能伪装成「文件不存在」，否则后续会用空索引覆盖其他设备的元数据。
    return { status: 'error', error };
  }
}

/**
 * 从 GitHub 仓库拉取全部代码片段
 * 针对 GitHub API 速率限制进行了架构重构：
 * 1. 采用 Git Trees 优先单次获取目录指纹；
 * 2. 结合并发池调优 (Concurrency Pool: 5) 并结合 allSettled 做到单项容错；
 * 3. 集成 >1MB 大文件 Blob 自动适配，杜绝内容截断丢失。
 * @param config 仓库配置
 * @returns 完整的代码片段列表与元数据索引
 */
export async function fetchAllSnippets(
  config: RepoConfig
): Promise<{ snippets: Snippet[]; metaIndex: SnippetMetaIndex; metaStatus: 'ok' | 'missing' }> {
  const octokit = createOctokit(config.token);

  // 并行拉取全量文件树与元数据索引文件
  const [files, metaFetch] = await Promise.all([
    fetchSnippetFiles(octokit, config),
    fetchMetaIndex(octokit, config),
  ]);

  if (metaFetch.status === 'error') {
    // 宁可本次拉取失败并保留本地数据，也不能把「读取失败」当成「所有片段都没有标签」。
    throw new Error('元数据索引读取失败，已中止拉取以保护本地标签');
  }
  const metaIndex: SnippetMetaIndex =
    metaFetch.status === 'ok' ? metaFetch.meta : { version: 1, snippets: {} };

  // 并发池控制（限制最大并发数为 5，平滑请求节奏，杜绝 Secondary Rate Limit 403 触发）
  const CONCURRENCY_LIMIT = 5;
  const snippets: Snippet[] = [];

  for (let i = 0; i < files.length; i += CONCURRENCY_LIMIT) {
    const chunk = files.slice(i, i + CONCURRENCY_LIMIT);
    const chunkResults = await Promise.allSettled(
      chunk.map(async (file) => {
        // 借助健壮的内容获取器拉取正文（兼容普通文件与 >1MB 大文件）
        const content = await fetchFileContent(octokit, config, file.path, file.sha);

        // 从相对路径解析出父文件夹与标题
        const relativePath = file.path.startsWith(`${SNIPPETS_DIR}/`)
          ? file.path.slice(SNIPPETS_DIR.length + 1)
          : file.path;
        const parts = relativePath.split('/');
        const filename = parts.pop() || file.name;
        const folderPath = parts.join('/');
        const title = filename.replace(/\.[^/.]+$/, ''); // 去除扩展名

        // 融合元数据索引中的补充信息（星标、标签、时间戳）
        // 条目缺失或 tags 字段非法时保持「未知」，由上层沿用本地元数据；
        // 绝不能在这里用 Date.now() 伪造远端时间，否则会无条件压过本地时间戳。
        const rawMeta = metaIndex.snippets[file.path];
        const fileMeta: SnippetMeta | undefined =
          rawMeta && typeof rawMeta.tags === 'string' ? rawMeta : undefined;

        return {
          path: file.path,
          title,
          language: getLanguageFromFilename(filename),
          content,
          starred: fileMeta?.starred ?? false,
          tags: fileMeta?.tags ?? '',
          folderPath,
          createdAt: fileMeta?.createdAt ?? 0,
          updatedAt: fileMeta?.updatedAt ?? 0,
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

  return { snippets, metaIndex, metaStatus: metaFetch.status };
}

/**
 * 创建或更新一个代码片段文件到 GitHub 仓库
 * 关键特性：
 * 1. 路径白名单与跨级逃逸严格拦截；
 * 2. 远端探针探测真实 SHA 与内容，严格落实 OCC 乐观并发冲突检测；
 * 3. 拦截 TOCTOU 网络时序竞态引起的二次 409，即时抓取远端冲突内容向上透传。
 * @param config 仓库配置
 * @param snippet 代码片段数据
 * @returns 更新后的文件 SHA
 */
export async function saveSnippet(
  config: RepoConfig,
  snippet: Snippet,
  customMessage?: string
): Promise<string> {
  const octokit = createOctokit(config.token);
  // 安全加固：强制进行路径白名单消毒
  const cleanPath = sanitizeSnippetPath(snippet.path);

  // 步骤 1：远端探针 —— 获取远端当前文件的真实存在性与 SHA-1 指纹
  let remoteSha: string | undefined;
  let remoteContent: string | undefined;
  try {
    const { data } = await octokit.rest.repos.getContent({
      owner: config.owner,
      repo: config.repo,
      path: cleanPath,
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
  // 高性能 Base64 转换
  const base64Content = utf8ToBase64(snippet.content);
  try {
    const { data } = await octokit.rest.repos.createOrUpdateFileContents({
      owner: config.owner,
      repo: config.repo,
      path: cleanPath,
      message: customMessage || (remoteSha
        ? `更新: ${snippet.title}`
        : `新建: ${snippet.title}`),
      content: base64Content,
      branch: config.branch,
      ...(remoteSha ? { sha: remoteSha } : {}),
    });

    return data.content?.sha || '';
  } catch (putErr: unknown) {
    const status = putErr && typeof putErr === 'object' && 'status' in putErr ? (putErr as { status: number }).status : 0;

    // 针对 TOCTOU 竞态漏洞特别拦截：若遭遇 409 Conflict，实时拉取远端冲突快照向上透传
    if (status === 409) {
      let latestRemoteContent: string | undefined;
      try {
        const latest = await octokit.rest.repos.getContent({
          owner: config.owner,
          repo: config.repo,
          path: cleanPath,
          ref: config.branch,
        });
        if (!Array.isArray(latest.data) && latest.data.type === 'file' && latest.data.content) {
          latestRemoteContent = base64ToUtf8(latest.data.content);
        }
      } catch {
        // 抓取失败降级处理
      }

      const concurrentErr = new Error(`并发写入冲突：文件在提交瞬间被第三方修改（409 Conflict）`);
      (concurrentErr as unknown as { status: number; remoteContent?: string }).status = 409;
      (concurrentErr as unknown as { remoteContent?: string }).remoteContent = latestRemoteContent;
      throw concurrentErr;
    }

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
 * 从 GitHub 仓库删除一个代码片段
 * 先探查远端是否存在及真实 SHA，若远端已不存在（404/Not Found）则幂等放行，绝不阻断队列
 * @param config 仓库配置
 * @param snippet 要删除的代码片段
 */
export async function deleteSnippet(
  config: RepoConfig,
  snippet: Snippet,
  customMessage?: string
): Promise<void> {
  const octokit = createOctokit(config.token);
  // 安全加固：强制进行路径白名单消毒
  const cleanPath = sanitizeSnippetPath(snippet.path);

  // 步骤 1：远端真实存在性探查
  let remoteSha: string | undefined;
  try {
    const { data } = await octokit.rest.repos.getContent({
      owner: config.owner,
      repo: config.repo,
      path: cleanPath,
      ref: config.branch,
    });
    if (!Array.isArray(data) && data.type === 'file') {
      remoteSha = data.sha;
    }
  } catch (error: unknown) {
    // 关键：若远端已不存在该文件（404 / Not Found），删除目的已天然达成，幂等放行视为成功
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
      path: cleanPath,
      message: customMessage || `删除: ${snippet.title}`,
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
  metaIndex: SnippetMetaIndex,
  deletedPaths: Set<string> = new Set()
): Promise<string | undefined> {
  const octokit = createOctokit(config.token);

  let lastError: unknown;
  for (let attempt = 0; attempt < 3; attempt++) {
    const fetched = await fetchMetaIndex(octokit, config);
    if (fetched.status === 'error') {
      throw new Error('元数据索引读取失败，已中止写入以保护其他设备的数据');
    }

    // 以远端最新文档为基底合并，避免整文件覆盖抹掉 Android 等端并发写入的条目。
    const merged: Record<string, SnippetMeta> =
      fetched.status === 'ok' ? { ...fetched.meta.snippets } : {};
    for (const [path, item] of Object.entries(metaIndex.snippets)) {
      const existing = merged[path];
      // 时间戳较新者胜；相等时以本次写入为准，确保「清空标签」能够生效。
      if (!existing || item.updatedAt >= existing.updatedAt) {
        merged[path] = item;
      }
    }
    for (const deletedPath of deletedPaths) {
      const relative = deletedPath.replace(/^snippets\//, '');
      delete merged[deletedPath];
      delete merged[relative];
      delete merged[`snippets/${relative}`];
    }

    const content = JSON.stringify({ version: 1, snippets: merged }, null, 2);
    try {
      const resp = await octokit.rest.repos.createOrUpdateFileContents({
        owner: config.owner,
        repo: config.repo,
        path: META_INDEX_PATH,
        message: '同步: 更新元数据索引',
        content: utf8ToBase64(content),
        branch: config.branch,
        ...(fetched.status === 'ok' ? { sha: fetched.sha } : {}),
      });
      return resp.data.commit?.sha;
    } catch (error: unknown) {
      lastError = error;
      const status = (error as { status?: number } | null)?.status;
      if (attempt < 2 && (status === 409 || status === 422)) {
        await new Promise((resolve) => setTimeout(resolve, 150 * (attempt + 1)));
        continue;
      }
      throw error;
    }
  }
  throw lastError instanceof Error ? lastError : new Error('元数据索引写入失败');
}

/**
 * 格式化 ISO 8601 时间戳为人类友好的相对时间
 * @param dateStr ISO 时间字符串
 */
export function formatRelativeTime(dateStr: string): string {
  if (!dateStr) return '刚刚';
  try {
    const time = new Date(dateStr).getTime();
    if (isNaN(time)) return '刚刚';
    const diff = Math.max(0, Date.now() - time);
    const seconds = Math.floor(diff / 1000);
    if (seconds < 60) return '刚刚';
    const minutes = Math.floor(seconds / 60);
    if (minutes < 60) return `${minutes} 分钟前`;
    const hours = Math.floor(minutes / 60);
    if (hours < 24) return `${hours} 小时前`;
    const days = Math.floor(hours / 24);
    if (days < 30) return `${days} 天前`;
    const months = Math.floor(days / 30);
    if (months < 12) return `${months} 个月前`;
    return `${Math.floor(months / 12)} 年前`;
  } catch {
    return '刚刚';
  }
}

/**
 * 轻量探查 GitHub 远端 HEAD 提交状态 (Remote Commit Probe)
 *
 * 【设计哲学与工程指标】：
 * 1. 0 流量消耗：基于 HTTP 304 ETag (If-None-Match) 机制，未发生变更时 GitHub API 返回 304，不消耗速率限制；
 * 2. 状态平滑降级：拦截 409（空仓库）与 404，平滑判定为 EMPTY_REPO，不抛出异常；
 * 3. 极速响应：轻量获取单个 Commit 摘要（包含 sha、message、author、date），避免直接全量拉取 contents 树。
 *
 * @param config 仓库配置
 * @param lastEtag 上次请求返回的 ETag
 * @param lastCommitSha 本地已记录的最新已同步 Commit SHA
 */
export async function checkRemoteHeadCommit(
  config: RepoConfig,
  lastEtag?: string,
  lastCommitSha?: string
): Promise<RemoteCommitCheckResult> {
  const rawBranch = (config.branch || 'main').trim();
  const branchPath = rawBranch.split('/').map(encodeURIComponent).join('/');
  const url = `https://api.github.com/repos/${encodeURIComponent(config.owner)}/${encodeURIComponent(config.repo)}/commits/${branchPath}`;

  const headers: Record<string, string> = {
    Accept: 'application/vnd.github.v3+json',
    'User-Agent': 'SnippetStudio-Web',
  };

  if (config.token) {
    headers['Authorization'] = `token ${config.token.trim()}`;
  }

  if (lastEtag && lastEtag.trim()) {
    headers['If-None-Match'] = lastEtag.trim();
  }

  try {
    const controller = new AbortController();
    const timeoutId = setTimeout(() => controller.abort(), 10000);

    const response = await fetch(url, {
      method: 'GET',
      headers,
      signal: controller.signal,
    }).finally(() => clearTimeout(timeoutId));

    // 1. 命中 304 缓存：远端未变动，本地完全最新
    if (response.status === 304) {
      return { type: 'UP_TO_DATE' };
    }

    // 2. 409 或 404：空仓库或分支尚未生成
    if (response.status === 409 || response.status === 404) {
      return { type: 'EMPTY_REPO' };
    }

    // 3. 状态码异常
    if (!response.ok) {
      const errText = await response.text().catch(() => '');
      return {
        type: 'FAILURE',
        message: `HTTP ${response.status}: ${response.statusText || errText || '请求远端提交异常'}`,
      };
    }

    // 4. 解析 Commit 响应实体
    const data = await response.json();
    const commitSha = (data.sha as string) || '';
    const newEtag = response.headers.get('etag') || undefined;

    // 若本地记录的 SHA 与远端一致，也是最新
    if (lastCommitSha && commitSha && lastCommitSha.trim() === commitSha.trim()) {
      return { type: 'UP_TO_DATE' };
    }

    const message = (data.commit?.message || '更新代码资产').split('\n')[0];
    const authorName = data.commit?.author?.name || data.author?.login || 'GitHub 用户';
    const dateRaw = data.commit?.author?.date || '';
    const relativeTime = formatRelativeTime(dateRaw);

    const summary: RemoteCommitSummary = {
      shaShort: commitSha.slice(0, 7),
      fullSha: commitSha,
      message,
      authorName,
      dateRaw,
      relativeTime,
    };

    return {
      type: 'HAS_UPDATE',
      commitSummary: summary,
      etag: newEtag,
    };
  } catch (error: unknown) {
    const errObj = error as Record<string, unknown> | null;
    const msg =
      errObj?.name === 'AbortError'
        ? '网络连接超时（10秒）'
        : (errObj?.message as string) || '网络连接异常';
    return {
      type: 'FAILURE',
      message: msg,
    };
  }
}

