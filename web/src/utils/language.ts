/**
 * ========================================
 * 编程语言映射工具
 * 与手机端 CodeLanguage.kt 枚举严格对齐
 * 提供文件扩展名 ↔ 语言名称的双向映射
 * ========================================
 */

/** 语言配置项：显示名称、文件扩展名、Monaco Editor 语言标识 */
interface LanguageConfig {
  displayName: string;
  extension: string;
  monacoId: string;
  /** 语言标识色（用于 UI 标签着色） */
  color: string;
}

/**
 * 全量语言注册表
 * key 为标准化小写标识，与手机端 CodeLanguage 枚举一一对应
 */
export const LANGUAGE_MAP: Record<string, LanguageConfig> = {
  kotlin: { displayName: 'Kotlin', extension: 'kt', monacoId: 'kotlin', color: '#7F52FF' },
  java: { displayName: 'Java', extension: 'java', monacoId: 'java', color: '#ED8B00' },
  python: { displayName: 'Python', extension: 'py', monacoId: 'python', color: '#3776AB' },
  javascript: { displayName: 'JavaScript', extension: 'js', monacoId: 'javascript', color: '#F7DF1E' },
  typescript: { displayName: 'TypeScript', extension: 'ts', monacoId: 'typescript', color: '#3178C6' },
  cpp: { displayName: 'C++', extension: 'cpp', monacoId: 'cpp', color: '#00599C' },
  c: { displayName: 'C', extension: 'c', monacoId: 'c', color: '#A8B9CC' },
  csharp: { displayName: 'C#', extension: 'cs', monacoId: 'csharp', color: '#239120' },
  rust: { displayName: 'Rust', extension: 'rs', monacoId: 'rust', color: '#CE422B' },
  go: { displayName: 'Go', extension: 'go', monacoId: 'go', color: '#00ADD8' },
  swift: { displayName: 'Swift', extension: 'swift', monacoId: 'swift', color: '#F05138' },
  dart: { displayName: 'Dart', extension: 'dart', monacoId: 'dart', color: '#0175C2' },
  ruby: { displayName: 'Ruby', extension: 'rb', monacoId: 'ruby', color: '#CC342D' },
  php: { displayName: 'PHP', extension: 'php', monacoId: 'php', color: '#777BB4' },
  html: { displayName: 'HTML', extension: 'html', monacoId: 'html', color: '#E34F26' },
  css: { displayName: 'CSS', extension: 'css', monacoId: 'css', color: '#1572B6' },
  sql: { displayName: 'SQL', extension: 'sql', monacoId: 'sql', color: '#4479A1' },
  json: { displayName: 'JSON', extension: 'json', monacoId: 'json', color: '#292929' },
  yaml: { displayName: 'YAML', extension: 'yaml', monacoId: 'yaml', color: '#CB171E' },
  xml: { displayName: 'XML', extension: 'xml', monacoId: 'xml', color: '#0060AC' },
  markdown: { displayName: 'Markdown', extension: 'md', monacoId: 'markdown', color: '#083FA1' },
  shell: { displayName: 'Shell', extension: 'sh', monacoId: 'shell', color: '#89E051' },
  powershell: { displayName: 'PowerShell', extension: 'ps1', monacoId: 'powershell', color: '#012456' },
  dockerfile: { displayName: 'Dockerfile', extension: 'dockerfile', monacoId: 'dockerfile', color: '#2496ED' },
  plaintext: { displayName: '纯文本', extension: 'txt', monacoId: 'plaintext', color: '#6B7280' },
};

/**
 * 根据文件扩展名推断编程语言
 * @param filename 文件名（含扩展名，如 "quicksort.py"）
 * @returns 语言显示名称，未识别则返回 "纯文本"
 */
export function getLanguageFromFilename(filename: string): string {
  const ext = filename.split('.').pop()?.toLowerCase() || '';
  for (const config of Object.values(LANGUAGE_MAP)) {
    if (config.extension === ext) {
      return config.displayName;
    }
  }
  return '纯文本';
}

/**
 * 根据语言显示名称获取 Monaco Editor 语言标识
 * @param displayName 语言显示名称（如 "Kotlin"、"Python"）
 * @returns Monaco 语言 ID，未识别则返回 "plaintext"
 */
export function getMonacoLanguage(displayName: string): string {
  const normalized = displayName.toLowerCase();
  // 先精确匹配 key
  if (LANGUAGE_MAP[normalized]) {
    return LANGUAGE_MAP[normalized].monacoId;
  }
  // 再按 displayName 模糊匹配
  for (const config of Object.values(LANGUAGE_MAP)) {
    if (config.displayName.toLowerCase() === normalized) {
      return config.monacoId;
    }
  }
  return 'plaintext';
}

/**
 * 根据语言显示名称获取文件扩展名
 * @param displayName 语言显示名称
 * @returns 文件扩展名（不含点号），未识别则返回 "txt"
 */
export function getExtensionFromLanguage(displayName: string): string {
  const normalized = displayName.toLowerCase();
  if (LANGUAGE_MAP[normalized]) {
    return LANGUAGE_MAP[normalized].extension;
  }
  for (const config of Object.values(LANGUAGE_MAP)) {
    if (config.displayName.toLowerCase() === normalized) {
      return config.extension;
    }
  }
  return 'txt';
}

/**
 * 获取语言对应的标识色
 * @param displayName 语言显示名称
 * @returns 十六进制颜色值
 */
export function getLanguageColor(displayName: string): string {
  const normalized = displayName.toLowerCase();
  if (LANGUAGE_MAP[normalized]) {
    return LANGUAGE_MAP[normalized].color;
  }
  for (const config of Object.values(LANGUAGE_MAP)) {
    if (config.displayName.toLowerCase() === normalized) {
      return config.color;
    }
  }
  return '#6B7280';
}

/** 获取所有支持的语言显示名称列表（已排序） */
export function getAllLanguages(): string[] {
  return Object.values(LANGUAGE_MAP)
    .map((c) => c.displayName)
    .sort();
}

/**
 * 判断指定语言或文件名是否为 HTML 内容
 * @param language 语言显示名或标识
 * @param filename 可选的文件名或路径
 */
export function isHtmlSnippet(language: string, filename?: string): boolean {
  const normalized = language.trim().toLowerCase();
  if (normalized === 'html' || normalized === 'htm') return true;
  if (filename) {
    const ext = filename.split('.').pop()?.toLowerCase();
    return ext === 'html' || ext === 'htm';
  }
  return false;
}

/**
 * 判断指定语言或文件名是否为 Markdown 内容
 * @param language 语言显示名或标识
 * @param filename 可选的文件名或路径
 */
export function isMarkdownSnippet(language: string, filename?: string): boolean {
  const normalized = language.trim().toLowerCase();
  if (normalized === 'markdown' || normalized === 'md') return true;
  if (filename) {
    const ext = filename.split('.').pop()?.toLowerCase();
    return ext === 'md' || ext === 'markdown';
  }
  return false;
}

/**
 * 判断指定语言是否支持在工作台中进行实时富媒体/渲染预览
 * @param language 语言显示名或标识
 * @param filename 可选的文件名或路径
 */
export function isPreviewableSnippet(language: string, filename?: string): boolean {
  return isHtmlSnippet(language, filename) || isMarkdownSnippet(language, filename);
}

