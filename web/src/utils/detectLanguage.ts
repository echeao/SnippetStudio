/**
 * ============================================================================
 * 启发式编程语言自动检测与草稿智能标题提取
 * 核心目标：
 * 1. 用户粘贴/键入代码时毫秒级自动推断语言分类，无需人工繁琐下拉寻找
 * 2. 智能提取代码首行有效信息作为草稿标题，免去必须起名的阻断体验
 * 3. 严格对齐 LANGUAGE_MAP 规范，保证跨端数据模型一致
 * ============================================================================
 */

import { LANGUAGE_MAP } from './language';

export interface DetectedLanguageResult {
  /** 语言显示名称（如 "TypeScript"、"Python"、"JSON"） */
  displayName: string;
  /** 对应的文件扩展名（如 "ts"、"py"、"json"） */
  extension: string;
  /** Monaco Editor 对应的语法标识 */
  monacoId: string;
  /** 识别置信度 (0 ~ 1) */
  confidence: number;
}

/**
 * 启发式从代码正文中自动检测编程语言
 * 采用特征指纹与关键词打分权重算法，零外部依赖
 * @param code 代码正文字符串
 * @returns 判定结果，置信度不足时回退为纯文本
 */
export function detectLanguageFromCode(code: string): DetectedLanguageResult {
  // 对齐手机端 CodeSnippetSniffer.kt 的防御性保底：置信度不足或空白文本回退至 Markdown
  const fallback: DetectedLanguageResult = {
    displayName: LANGUAGE_MAP.markdown.displayName,
    extension: LANGUAGE_MAP.markdown.extension,
    monacoId: LANGUAGE_MAP.markdown.monacoId,
    confidence: 0,
  };

  const trimmed = code.trim();
  if (!trimmed || trimmed.length < 4) {
    return fallback;
  }

  // 1. JSON 强特征检测（首尾紧凑闭合且符合结构）
  if (
    (trimmed.startsWith('{') && trimmed.endsWith('}')) ||
    (trimmed.startsWith('[') && trimmed.endsWith(']'))
  ) {
    try {
      JSON.parse(trimmed);
      return {
        displayName: LANGUAGE_MAP.json.displayName,
        extension: LANGUAGE_MAP.json.extension,
        monacoId: LANGUAGE_MAP.json.monacoId,
        confidence: 0.98,
      };
    } catch {
      // 容忍部分未完全闭合的大 JSON 特征
      if (/"[\w-_]+"\s*:\s*("[^"]*"|\d+|true|false|null|{|\[)/.test(trimmed)) {
        return {
          displayName: LANGUAGE_MAP.json.displayName,
          extension: LANGUAGE_MAP.json.extension,
          monacoId: LANGUAGE_MAP.json.monacoId,
          confidence: 0.85,
        };
      }
    }
  }

  // 2. HTML 强特征
  if (
    /^<!DOCTYPE\s+html/i.test(trimmed) ||
    /^<html[\s>]/i.test(trimmed) ||
    (/<\/?[a-z0-9-]+(\s+[^>]+)?>/i.test(trimmed) && trimmed.includes('</'))
  ) {
    return {
      displayName: LANGUAGE_MAP.html.displayName,
      extension: LANGUAGE_MAP.html.extension,
      monacoId: LANGUAGE_MAP.html.monacoId,
      confidence: 0.95,
    };
  }

  // 3. Shell / Bash 强特征
  if (
    /^#!(\/usr)?\/bin\/(env\s+)?(bash|sh|zsh)/.test(trimmed) ||
    /^(npm\s+(run|install|i|test)|pnpm\s+|yarn\s+|curl\s+-|docker\s+run|git\s+(checkout|commit|push|clone))/m.test(trimmed)
  ) {
    return {
      displayName: LANGUAGE_MAP.shell.displayName,
      extension: LANGUAGE_MAP.shell.extension,
      monacoId: LANGUAGE_MAP.shell.monacoId,
      confidence: 0.9,
    };
  }

  // 4. SQL 强特征
  const sqlKeywords = /\b(SELECT\s+[\s\S]+\s+FROM|INSERT\s+INTO|CREATE\s+TABLE|ALTER\s+TABLE|DROP\s+TABLE|UPDATE\s+[\w`]+\s+SET|DELETE\s+FROM)\b/i;
  if (sqlKeywords.test(trimmed)) {
    return {
      displayName: LANGUAGE_MAP.sql.displayName,
      extension: LANGUAGE_MAP.sql.extension,
      monacoId: LANGUAGE_MAP.sql.monacoId,
      confidence: 0.9,
    };
  }

  // 5. Prompt 提示词特征探测（与手机端 CodeSnippetSniffer.kt:236 保持严格对齐）
  const promptPattern = /\b(Role:|Objective:|System Prompt:|You are a(n)?|你是一个|请作为|任务目标[：:])|^\s*<system_prompt>/i;
  if (promptPattern.test(trimmed)) {
    return {
      displayName: LANGUAGE_MAP.prompt.displayName,
      extension: LANGUAGE_MAP.prompt.extension,
      monacoId: LANGUAGE_MAP.prompt.monacoId,
      confidence: 0.92,
    };
  }

  // 6. 14 种标准受支持语言的特征打分表
  const scores: Record<string, number> = {
    typescript: 0,
    javascript: 0,
    python: 0,
    kotlin: 0,
    java: 0,
    rust: 0,
    go: 0,
    css: 0,
    markdown: 0,
  };

  // Python 规则
  if (/^def\s+[a-zA-Z_]\w*\s*\(.*\)\s*:/m.test(trimmed)) scores.python += 5;
  if (/^class\s+[a-zA-Z_]\w*(\(.*\))?\s*:/m.test(trimmed)) scores.python += 4;
  if (/if\s+__name__\s*==\s*['"]__main__['"]\s*:/m.test(trimmed)) scores.python += 6;
  if (/\b(print\(|elif\s+|None|True|False|import\s+sys|import\s+os)\b/.test(trimmed)) scores.python += 3;

  // TypeScript / JavaScript 规则
  if (/\b(interface\s+[A-Z]\w*|type\s+[A-Z]\w*\s*=|:\s*(string|number|boolean|any)\[\])/.test(trimmed)) scores.typescript += 6;
  if (/\b(import\s+.*\s+from\s+['"]|export\s+(default\s+)?(function|const|class)|const\s+\w+\s*:\s*[A-Z]\w*)/.test(trimmed)) scores.typescript += 4;
  if (/\b(const|let|var)\s+[a-zA-Z_$]\w*\s*=\s*/.test(trimmed)) scores.javascript += 3;
  if (/=>\s*[{([}]/.test(trimmed) || /console\.(log|error|warn)\(/.test(trimmed)) scores.javascript += 3;

  // Kotlin 规则
  if (/\bfun\s+[a-zA-Z_]\w*\s*\(/.test(trimmed)) scores.kotlin += 5;
  if (/\b(val|var)\s+[a-zA-Z_]\w*\s*:\s*[A-Z]\w*/.test(trimmed)) scores.kotlin += 4;
  if (/\b(package\s+com\.|override\s+fun|data\s+class|suspend\s+fun)\b/.test(trimmed)) scores.kotlin += 6;

  // Java 规则
  if (/\b(public\s+class|public\s+static\s+void\s+main|System\.out\.print|@Override)\b/.test(trimmed)) scores.java += 5;

  // Rust 规则
  if (/\bfn\s+[a-zA-Z_]\w*\s*\(/.test(trimmed)) scores.rust += 4;
  if (/\b(let\s+mut|pub\s+fn|impl\s+|match\s+|println!|Option<|Result<)\b/.test(trimmed)) scores.rust += 5;

  // Go 规则
  if (/\bfunc\s+([a-zA-Z_]\w*|\(.*\)\s+[a-zA-Z_]\w*)\(/.test(trimmed)) scores.go += 5;
  if (/\bpackage\s+(main|[a-zA-Z_]\w*)|fmt\.Print(ln|f)?|func\s+main\(\)/.test(trimmed)) scores.go += 5;

  // CSS 规则
  if (/[.#][a-zA-Z0-9_-]+\s*\{[^}]*(color|display|margin|padding|background|font-size)\s*:/m.test(trimmed)) scores.css += 5;

  // Markdown 规则
  if (/^#{1,6}\s+.+/m.test(trimmed) && (/```[\w-]*\n[\s\S]*?\n```/m.test(trimmed) || /^\s*[-*]\s+/m.test(trimmed))) {
    scores.markdown += 4;
  }

  // 寻找最高得分
  let bestLang = 'markdown';
  let maxScore = 0;

  for (const [lang, score] of Object.entries(scores)) {
    if (score > maxScore) {
      maxScore = score;
      bestLang = lang;
    }
  }

  if (maxScore >= 3 && LANGUAGE_MAP[bestLang]) {
    return {
      displayName: LANGUAGE_MAP[bestLang].displayName,
      extension: LANGUAGE_MAP[bestLang].extension,
      monacoId: LANGUAGE_MAP[bestLang].monacoId,
      confidence: Math.min(0.95, 0.5 + maxScore * 0.08),
    };
  }

  return fallback;
}

/**
 * 格式化时间为友好字符串 (如 "09-25 22:30")
 */
function formatShortTime(timestamp: number): string {
  const date = new Date(timestamp);
  const m = String(date.getMonth() + 1).padStart(2, '0');
  const d = String(date.getDate()).padStart(2, '0');
  const h = String(date.getHours()).padStart(2, '0');
  const min = String(date.getMinutes()).padStart(2, '0');
  return `${m}-${d} ${h}:${min}`;
}

/**
 * 从代码第一行有效文本中智能提取草稿标题
 * 自动剥离单行/多行注释标记，截取最具有特征的命名
 * @param content 代码文本
 * @param fallbackTimestamp 备用时间戳
 * @returns 优雅简明的第一标题
 */
export function extractSnippetTitle(content: string, fallbackTimestamp: number = Date.now()): string {
  if (!content || !content.trim()) {
    return `未命名草稿 (${formatShortTime(fallbackTimestamp)})`;
  }

  const lines = content.split('\n');
  for (const line of lines) {
    let clean = line.trim();
    if (!clean) continue;

    // 剥离常见的注释标记
    clean = clean
      .replace(/^(\/\/\s*|\/\*\s*|\*\s*|#\s*|<!--\s*|"""\s*|'''\s*|--\s*)/, '')
      .replace(/(\*\/|-->)\s*$/, '')
      .trim();

    if (clean.length > 0) {
      // 截取合理长度（不超过 32 个字）
      if (clean.length > 32) {
        return clean.slice(0, 32).trim() + '...';
      }
      return clean;
    }
  }

  return `草稿 (${formatShortTime(fallbackTimestamp)})`;
}
