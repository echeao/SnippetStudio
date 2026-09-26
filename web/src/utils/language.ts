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
 * 与手机端 CodeLanguage.kt 枚举严格 1:1 对齐（共 14 种标准编程语言与内容格式）
 * 按照手机端枚举声明顺序定义，确保跨平台枚举与展示顺序高度一致
 */
export const LANGUAGE_MAP: Record<string, LanguageConfig> = {
  markdown: { displayName: 'Markdown', extension: 'md', monacoId: 'markdown', color: '#083FA1' },
  javascript: { displayName: 'JavaScript', extension: 'js', monacoId: 'javascript', color: '#F7DF1E' },
  typescript: { displayName: 'TypeScript', extension: 'ts', monacoId: 'typescript', color: '#3178C6' },
  kotlin: { displayName: 'Kotlin', extension: 'kt', monacoId: 'kotlin', color: '#7F52FF' },
  java: { displayName: 'Java', extension: 'java', monacoId: 'java', color: '#ED8B00' },
  html: { displayName: 'HTML', extension: 'html', monacoId: 'html', color: '#E34F26' },
  python: { displayName: 'Python', extension: 'py', monacoId: 'python', color: '#3776AB' },
  prompt: { displayName: 'Prompt', extension: 'txt', monacoId: 'plaintext', color: '#D946EF' },
  sql: { displayName: 'SQL', extension: 'sql', monacoId: 'sql', color: '#4479A1' },
  json: { displayName: 'JSON', extension: 'json', monacoId: 'json', color: '#F59E0B' },
  css: { displayName: 'CSS', extension: 'css', monacoId: 'css', color: '#1572B6' },
  rust: { displayName: 'Rust', extension: 'rs', monacoId: 'rust', color: '#CE422B' },
  go: { displayName: 'Go', extension: 'go', monacoId: 'go', color: '#00ADD8' },
  shell: { displayName: 'Shell', extension: 'sh', monacoId: 'shell', color: '#89E051' },
};

/**
 * 根据文件扩展名推断编程语言
 * 对齐手机端 CodeLanguage.fromExtension 逻辑，未识别则防御性降级为 "Markdown"
 * @param filename 文件名（含扩展名，如 "quicksort.py"）
 * @returns 语言显示名称，未识别则返回 "Markdown"
 */
export function getLanguageFromFilename(filename: string): string {
  const clean = filename.trim();
  const ext = clean.split('.').pop()?.toLowerCase() || '';

  // 1. 规范与历史别名兼容：.txt 物理文件对齐手机端专有 Prompt
  if (ext === 'txt') {
    return 'Prompt';
  }

  // 2. 查表匹配 14 种标准扩展名
  for (const config of Object.values(LANGUAGE_MAP)) {
    if (config.extension === ext) {
      return config.displayName;
    }
  }

  // 3. 常见脚本扩展名兼容归拢
  if (ext === 'bash' || ext === 'zsh') return 'Shell';
  if (ext === 'htm') return 'HTML';

  // 4. 对齐手机端 CodeLanguage.fromDisplayName 的防御性兜底回退：Markdown
  return 'Markdown';
}

/**
 * 根据语言显示名称获取 Monaco Editor 语言标识
 * @param displayName 语言显示名称（如 "Kotlin"、"Prompt"）
 * @returns Monaco 语言 ID，未识别则返回 "markdown"
 */
export function getMonacoLanguage(displayName: string): string {
  const normalized = (displayName || '').trim().toLowerCase();

  // 纯文本与 Prompt 语法高亮映射至 Monaco 基础 plaintext 模式
  if (normalized === 'prompt' || normalized === '纯文本' || normalized === 'plaintext') {
    return 'plaintext';
  }

  // 先精确匹配标准 key
  if (LANGUAGE_MAP[normalized]) {
    return LANGUAGE_MAP[normalized].monacoId;
  }

  // 再按 displayName 不区分大小写匹配
  for (const config of Object.values(LANGUAGE_MAP)) {
    if (config.displayName.toLowerCase() === normalized) {
      return config.monacoId;
    }
  }

  return 'markdown';
}

/**
 * 根据语言显示名称获取文件扩展名
 * 对齐手机端 CodeLanguage.extension 属性
 * @param displayName 语言显示名称
 * @returns 文件扩展名（不含点号），未识别则默认返回 "md"
 */
export function getExtensionFromLanguage(displayName: string): string {
  const normalized = (displayName || '').trim().toLowerCase();

  // 兼容别名
  if (normalized === 'prompt' || normalized === '纯文本' || normalized === 'plaintext') {
    return 'txt';
  }

  if (LANGUAGE_MAP[normalized]) {
    return LANGUAGE_MAP[normalized].extension;
  }

  for (const config of Object.values(LANGUAGE_MAP)) {
    if (config.displayName.toLowerCase() === normalized) {
      return config.extension;
    }
  }

  return 'md';
}

/**
 * 获取语言对应的标识色
 * @param displayName 语言显示名称
 * @returns 十六进制颜色值
 */
export function getLanguageColor(displayName: string): string {
  const normalized = (displayName || '').trim().toLowerCase();

  if (normalized === 'prompt' || normalized === '纯文本' || normalized === 'plaintext') {
    return LANGUAGE_MAP.prompt.color;
  }

  if (LANGUAGE_MAP[normalized]) {
    return LANGUAGE_MAP[normalized].color;
  }

  for (const config of Object.values(LANGUAGE_MAP)) {
    if (config.displayName.toLowerCase() === normalized) {
      return config.color;
    }
  }

  return '#083FA1'; // 默认 Markdown 经典蓝色
}

/**
 * 获取所有支持的标准语言显示名称列表
 * 保持与手机端 CodeLanguage 枚举完全一致的声明顺序（Markdown 居首），消除拼音字母乱序
 */
export function getAllLanguages(): string[] {
  return Object.values(LANGUAGE_MAP).map((c) => c.displayName);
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

