/**
 * ========================================
 * 本地代码仓库总线与物理落盘服务 (Local Vault Service)
 *
 * 核心功能：
 * 1. 现代浏览器 W3C File System Access API 物理目录授权与持久化挂载
 * 2. 代码片段实时/批量物理落盘（保持 snippets/folder/file 真实目录层级）
 * 3. 零外部依赖的标准 PKZip 源码归档包生成与一键下载 (Export All to ZIP)
 * 4. 全量快照 JSON 离线备份与反向导入
 * ========================================
 */

import type { Snippet } from '@/types/snippet';
import { getExtensionFromLanguage } from './language';

// ── 1. CRC32 快速查找表（用于标准 PKZip 文件头校验） ──
const CRC_TABLE = (() => {
  const table = new Uint32Array(256);
  for (let n = 0; n < 256; n++) {
    let c = n;
    for (let k = 0; k < 8; k++) {
      c = (c & 1) ? (0xedb88320 ^ (c >>> 1)) : (c >>> 1);
    }
    table[n] = c >>> 0;
  }
  return table;
})();

/** 计算字节数组的标准 CRC32 校验码 */
function calcCrc32(bytes: Uint8Array): number {
  let crc = 0 ^ (-1);
  for (let i = 0; i < bytes.length; i++) {
    crc = (crc >>> 8) ^ CRC_TABLE[(crc ^ bytes[i]) & 0xff];
  }
  return (crc ^ (-1)) >>> 0;
}

/** 规范化代码片段在物理磁盘中的保存路径 */
export function getSnippetPhysicalRelativePath(snippet: Snippet): string {
  const ext = getExtensionFromLanguage(snippet.language);
  // eslint-disable-next-line no-control-regex
  const safeTitle = snippet.title.trim().replace(/[\\/:*?"<>|\x00-\x1F]/g, '_').replace(/_+/g, '_');
  const fileName = safeTitle.endsWith(`.${ext}`) ? safeTitle : `${safeTitle}.${ext}`;
  const folder = snippet.folderPath?.trim() || '';
  return folder ? `${folder}/${fileName}` : fileName;
}

// ── 2. 原生 PKZip 生成器（Store 模式，免任何第三方依赖） ──
export function generateZipArchive(files: Array<{ relativePath: string; content: string }>): Uint8Array {
  const encoder = new TextEncoder();
  const fileEntries: Array<{ nameBytes: Uint8Array; crc: number; size: number; offset: number }> = [];
  const bodyParts: Uint8Array[] = [];
  let currentOffset = 0;

  // 写入各文件 Local File Header 与数据
  for (const file of files) {
    const nameBytes = encoder.encode(file.relativePath.replace(/\\/g, '/'));
    const dataBytes = encoder.encode(file.content);
    const crc = calcCrc32(dataBytes);

    const localHeader = new Uint8Array(30 + nameBytes.length);
    const dv = new DataView(localHeader.buffer);
    dv.setUint32(0, 0x04034b50, true); // Local file header signature
    dv.setUint16(4, 20, true);         // Version needed to extract (2.0)
    dv.setUint16(6, 0, true);          // General purpose bit flag
    dv.setUint16(8, 0, true);          // Compression method (0 = store)
    dv.setUint16(10, 0, true);         // File last modification time
    dv.setUint16(12, 0, true);         // File last modification date
    dv.setUint32(14, crc, true);        // CRC-32
    dv.setUint32(18, dataBytes.length, true); // Compressed size
    dv.setUint32(22, dataBytes.length, true); // Uncompressed size
    dv.setUint16(26, nameBytes.length, true); // File name length
    dv.setUint16(28, 0, true);         // Extra field length
    localHeader.set(nameBytes, 30);

    bodyParts.push(localHeader, dataBytes);
    fileEntries.push({ nameBytes, crc, size: dataBytes.length, offset: currentOffset });
    currentOffset += localHeader.length + dataBytes.length;
  }

  // 写入 Central Directory Records
  const centralOffset = currentOffset;
  let centralSize = 0;
  for (const entry of fileEntries) {
    const centralHeader = new Uint8Array(46 + entry.nameBytes.length);
    const dv = new DataView(centralHeader.buffer);
    dv.setUint32(0, 0x02014b50, true); // Central file header signature
    dv.setUint16(4, 20, true);         // Version made by
    dv.setUint16(6, 20, true);         // Version needed to extract
    dv.setUint16(8, 0, true);          // General purpose bit flag
    dv.setUint16(10, 0, true);         // Compression method
    dv.setUint16(12, 0, true);         // File last modification time
    dv.setUint16(14, 0, true);         // File last modification date
    dv.setUint32(16, entry.crc, true); // CRC-32
    dv.setUint32(20, entry.size, true);// Compressed size
    dv.setUint32(24, entry.size, true);// Uncompressed size
    dv.setUint16(28, entry.nameBytes.length, true); // File name length
    dv.setUint16(30, 0, true);         // Extra field length
    dv.setUint16(32, 0, true);         // File comment length
    dv.setUint16(34, 0, true);         // Disk number start
    dv.setUint16(36, 0, true);         // Internal file attributes
    dv.setUint32(38, 0, true);         // External file attributes
    dv.setUint32(42, entry.offset, true); // Relative offset of local header
    centralHeader.set(entry.nameBytes, 46);

    bodyParts.push(centralHeader);
    centralSize += centralHeader.length;
  }

  // 写入 End of Central Directory Record (EOCD)
  const eocd = new Uint8Array(22);
  const eDv = new DataView(eocd.buffer);
  eDv.setUint32(0, 0x06054b50, true); // EOCD signature
  eDv.setUint16(4, 0, true);          // Number of this disk
  eDv.setUint16(6, 0, true);          // Disk where central directory starts
  eDv.setUint16(8, fileEntries.length, true);  // Number of central directory records on this disk
  eDv.setUint16(10, fileEntries.length, true); // Total number of central directory records
  eDv.setUint32(12, centralSize, true);        // Size of central directory
  eDv.setUint32(16, centralOffset, true);      // Offset of start of central directory
  eDv.setUint16(20, 0, true);                  // Comment length
  bodyParts.push(eocd);

  // 拼装完整文件字节流
  const totalLength = bodyParts.reduce((acc, part) => acc + part.length, 0);
  const result = new Uint8Array(totalLength);
  let writePos = 0;
  for (const part of bodyParts) {
    result.set(part, writePos);
    writePos += part.length;
  }
  return result;
}

/** 触发浏览器下载 Blob 文件 */
function triggerBrowserDownload(blob: Blob, filename: string) {
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

/** 一键将全部代码片段打包为 ZIP 源码压缩包并触发下载 */
export function downloadSnippetsAsZip(snippets: Snippet[], filename?: string) {
  const files = snippets.map((s) => ({
    relativePath: `snippets/${getSnippetPhysicalRelativePath(s)}`,
    content: s.content,
  }));

  const zipBytes = generateZipArchive(files);
  const blob = new Blob([zipBytes as unknown as BlobPart], { type: 'application/zip' });
  const defaultName = `SnippetStudio_Backup_${new Date().toISOString().slice(0, 10)}.zip`;
  triggerBrowserDownload(blob, filename || defaultName);
}

/** 一键导出全量 JSON 快照备份 */
export function downloadSnippetsBackupJson(snippets: Snippet[]) {
  const exportPayload = {
    app: 'SnippetStudio',
    version: 1,
    exportedAt: Date.now(),
    snippets,
  };
  const jsonStr = JSON.stringify(exportPayload, null, 2);
  const blob = new Blob([jsonStr], { type: 'application/json' });
  const filename = `SnippetStudio_Snapshot_${new Date().toISOString().slice(0, 10)}.json`;
  triggerBrowserDownload(blob, filename);
}

// ── 3. 现代 W3C File System Access API 物理目录集成 ──

/** 检查当前浏览器是否支持原生物理文件夹授权挂载 */
export function isFileSystemAccessSupported(): boolean {
  return typeof window !== 'undefined' && 'showDirectoryPicker' in window;
}

/** 唤起系统原生文件夹选择器，挂载本地物理代码目录 */
export async function pickLocalDirectory(): Promise<FileSystemDirectoryHandle> {
  if (!isFileSystemAccessSupported()) {
    throw new Error('当前浏览器不支持文件系统访问 API，请使用 Chrome、Edge 等现代浏览器。');
  }
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  return await (window as any).showDirectoryPicker({
    mode: 'readwrite',
  });
}

/** 递归在本地物理目录中创建子文件夹并写入单一源码文件 */
export async function writeSnippetToLocalVault(
  dirHandle: FileSystemDirectoryHandle,
  snippet: Snippet
): Promise<void> {
  const relativePath = getSnippetPhysicalRelativePath(snippet);
  const parts = relativePath.split('/');
  const fileName = parts.pop()!;

  // 逐级获取或创建子文件夹
  let currentDir = dirHandle;
  for (const folderName of parts) {
    if (folderName.trim()) {
      currentDir = await currentDir.getDirectoryHandle(folderName.trim(), { create: true });
    }
  }

  // 写入文件
  const fileHandle = await currentDir.getFileHandle(fileName, { create: true });
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  const writable = await (fileHandle as any).createWritable();
  await writable.write(snippet.content);
  await writable.close();
}

/** 一键将当前全部代码片段批量物理落盘导出到已挂载目录 */
export async function exportAllToLocalVault(
  dirHandle: FileSystemDirectoryHandle,
  snippets: Snippet[]
): Promise<number> {
  let count = 0;
  for (const snippet of snippets) {
    try {
      await writeSnippetToLocalVault(dirHandle, snippet);
      count++;
    } catch (e) {
      console.error(`写入文件 ${snippet.title} 失败:`, e);
    }
  }
  return count;
}

/** 从已挂载的本地物理目录中移除指定代码片段文件 */
export async function deleteSnippetFromLocalVault(
  dirHandle: FileSystemDirectoryHandle,
  snippet: Snippet
): Promise<void> {
  try {
    const relativePath = getSnippetPhysicalRelativePath(snippet);
    const parts = relativePath.split('/');
    const fileName = parts.pop()!;

    let currentDir = dirHandle;
    for (const folderName of parts) {
      if (folderName.trim()) {
        currentDir = await currentDir.getDirectoryHandle(folderName.trim());
      }
    }

    // 移除对应的旧物理文件
    await currentDir.removeEntry(fileName);
  } catch (err) {
    // 若文件原本不存在或已移除，静默捕获
    console.warn(`从本地挂载目录删除文件 [${snippet.title}] 提示:`, err);
  }
}

