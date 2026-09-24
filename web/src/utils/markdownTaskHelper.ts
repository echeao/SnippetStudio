/**
 * =========================================================================================
 * 模块名称：Markdown 交互式任务清单行定位与状态修改辅助器 (markdownTaskHelper.ts)
 * 业务职责：
 * 1. 负责精确匹配与定位 GFM 任务列表行（- [ ] 或 - [x]）；
 * 2. 对标移动端 MarkdownTaskHelper.kt，支持基于行索引 (LineIndex) 原子修改目标行，
 *    避免全局模糊文本正则替换导致多条相同内容任务被同时误翻转的问题；
 * 3. 自动识别并保留 CRLF / LF 原生换行风格，实现文档无破坏性就地更新。
 * =========================================================================================
 */

/** 匹配 GFM 任务行正则：组1为前缀（含缩进与列表符号），组2为勾选标记，组3为后续正文 */
const TASK_LINE_REGEX = /^(\s*[-*+]\s+)\[([ xX])\](\s*.*)$/;

/**
 * 判断指定单行文本是否为 GFM 任务清单行
 * @param line 单行字符串
 */
export function isTaskLine(line: string): boolean {
  return TASK_LINE_REGEX.test(line);
}

/**
 * 获取指定单行任务的勾选状态
 * @param line 单行字符串
 * @returns true 表示已勾选 [x]，false 表示未勾选 [ ]，null 表示非任务清单行
 */
export function isLineChecked(line: string): boolean | null {
  const match = line.match(TASK_LINE_REGEX);
  if (!match) return null;
  return match[2].toLowerCase() === 'x';
}

/**
 * 扫描完整 Markdown 文本，返回所有任务列表行在其文本中的行索引数组 (0-based)
 * @param content 原始 Markdown 完整文本
 */
export function getTaskLineIndices(content: string): number[] {
  if (!content) return [];
  const isCrlf = content.includes('\r\n');
  const delimiter = isCrlf ? '\r\n' : '\n';
  const lines = content.split(delimiter);
  const indices: number[] = [];

  for (let i = 0; i < lines.length; i++) {
    if (TASK_LINE_REGEX.test(lines[i])) {
      indices.push(i);
    }
  }

  return indices;
}

/**
 * 将指定行号处的任务列表复选框状态切换为选中 (x) 或未选中 ( )
 *
 * @param content 原始 Markdown 完整文本
 * @param targetLineIndex 目标任务在文本中的行索引（从 0 开始）
 * @param isChecked 期望的勾选状态（true 为勾选 [x]，false 为取消勾选 [ ]）
 * @returns 切换状态后的完整 Markdown 文本。若行号越界或该行非任务列表，则安全返回原文本
 */
export function toggleTaskAtLine(content: string, targetLineIndex: number, isChecked: boolean): string {
  if (!content || targetLineIndex < 0) return content;

  // 识别文本原有的换行风格
  const isCrlf = content.includes('\r\n');
  const delimiter = isCrlf ? '\r\n' : '\n';
  const lines = content.split(delimiter);

  if (targetLineIndex >= lines.length) return content;

  const targetLine = lines[targetLineIndex];
  const match = targetLine.match(TASK_LINE_REGEX);

  if (match) {
    const prefix = match[1];
    const rest = match[3];
    const newCheckMark = isChecked ? 'x' : ' ';
    lines[targetLineIndex] = `${prefix}[${newCheckMark}]${rest}`;
    return lines.join(delimiter);
  }

  return content;
}
