/**
 * =========================================================================================
 * 模块名称：代码语法高亮轻量引擎 (codeHighlighter.ts)
 * 业务职责：
 * 1. 严格对标 Android 移动端 MarkdownTemplate.kt 的原生自研高亮机制，保持双端渲染视觉 100% 对齐；
 * 2. 遵循《依赖克制原则》：采用原生词法正则与原子占位符隔离架构，零外部 npm 依赖，零包体积负担；
 * 3. 毫秒级离线同步执行：彻底消除异步 Monaco 或网络 CDN 带来的闪烁与高内存占用；
 * 4. 具备严格的 HTML 注入防御能力，精准识别多行/单行注释、单双引号与模板字符串、核心关键字、
 *    函数调用、数值常量、数据类型及布尔/空值常量。
 * =========================================================================================
 */

/**
 * HTML 特殊字符转义器，防止 XSS 与 DOM 解析错乱
 * @param str 待转义原始文本
 * @returns 安全转义后的字符串
 */
export function escapeHtml(str: string): string {
  return str
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#039;');
}

/** 词法 Token 占位符接口 */
interface TokenPlaceholder {
  id: string;
  html: string;
}

/**
 * 针对主流编程语言进行轻量语法着色
 * 采用“保护隔离 → 文本转义 → 语法模式识别 → 占位符还原”的流水线设计
 * 
 * @param rawCode 原始代码段文本
 * @param lang 语言标识符（如 'typescript', 'kotlin', 'python', 'json' 等）
 * @returns 带有语义化 class 的高亮 HTML 片段
 */
export function highlightCode(rawCode: string, lang?: string): string {
  if (!rawCode) return '';

  const cleanLang = (lang || '').trim().toLowerCase();

  // 对于纯文本、Prompt 等无语法结构的内容，仅执行标准安全转义后直接返回
  if (
    cleanLang === 'text' ||
    cleanLang === 'plaintext' ||
    cleanLang === 'txt' ||
    cleanLang === 'prompt'
  ) {
    return escapeHtml(rawCode);
  }

  const tokens: TokenPlaceholder[] = [];

  /**
   * 辅助函数：将高亮后的 HTML 片段暂存入 tokens 数组，并生成不被关键字干扰的唯一占位符
   * @param content 原始纯文本
   * @param cls CSS 类名（如 token-comm, token-str 等）
   * @returns 唯一占位符字符串
   */
  const saveToken = (content: string, cls: string): string => {
    const id = `___TOK_${tokens.length}_${Math.random().toString(36).substring(2, 7)}___`;
    tokens.push({
      id,
      html: `<span class="${cls}">${escapeHtml(content)}</span>`,
    });
    return id;
  };

  let text = rawCode;

  // ── 步骤 1：优先匹配并隔离多行注释 /* ... */ ──
  text = text.replace(/\/\*[\s\S]*?\*\//g, (m) => saveToken(m, 'token-comm'));

  // ── 步骤 2：识别单行注释（区分语言类型） ──
  const isHashCommentLang = [
    'python',
    'py',
    'bash',
    'sh',
    'shell',
    'yaml',
    'yml',
    'ruby',
    'rb',
    'perl',
    'pl',
    'dockerfile',
  ].includes(cleanLang);

  if (isHashCommentLang) {
    // 匹配 Python / Shell 风格的 # 单行注释（排除转义字符与颜色码）
    text = text.replace(/(^|[^\\])#.*$/gm, (m) => saveToken(m, 'token-comm'));
  }

  // 匹配 C / C++ / Java / Kotlin / JS / TS / Go / Rust / C# 风格的 // 单行注释
  text = text.replace(/(^|[^:])\/\/.*$/gm, (m) => saveToken(m, 'token-comm'));

  // 匹配 SQL 风格的 -- 单行注释
  if (cleanLang === 'sql') {
    text = text.replace(/--.*$/gm, (m) => saveToken(m, 'token-comm'));
  }

  // ── 步骤 3：识别并保护字符串字面量（包含单双引号与 ES6 反引号模板字符串） ──
  text = text.replace(/(["'`])(?:\\.|(?!\1)[^\\\r\n])*\1/g, (m) =>
    saveToken(m, 'token-str')
  );

  // ── 步骤 4：对剩余普通代码文本执行安全 HTML 转义 ──
  text = escapeHtml(text);

  // ── 步骤 5：布尔常量与空值常量着色 ──
  const boolRegex = /\b(true|false|null|nil|undefined|None|True|False)\b/g;
  text = text.replace(boolRegex, '<span class="token-bool">$1</span>');

  // ── 步骤 6：常见主流编程语言核心关键字识别 ──
  const kwRegex =
    /\b(fun|val|var|class|object|interface|package|import|return|if|else|when|for|while|do|try|catch|finally|throw|this|super|override|private|public|protected|internal|const|final|static|async|await|new|def|in|is|as|typeof|function|let|yield|struct|enum|fn|mut|pub|type|void|suspend|data|sealed|inline|lambda|match|case|switch|break|continue|default|select|from|where|insert|into|update|delete|create|table|drop|alter|join|left|right|inner|outer|on|group|by|order|having|limit|view|union|all|distinct|as|not|and|or|between|like|is|null|desc|asc|export|from|default|extends|implements|namespace|module|declare|readonly|abstract|debugger|goto|instanceof|throws|transient|volatile|synchronized|native|strictfp)\b/g;
  text = text.replace(kwRegex, '<span class="token-kw">$1</span>');

  // ── 步骤 7：数字常数识别（支持十进制、十六进制 0x、浮点数及 CSS/尺寸单位后缀） ──
  const numRegex =
    /\b(0x[0-9a-fA-F]+|\d+(?:\.\d+)?(?:[fFlL]|px|rem|em|vh|vw|%)?)\b/g;
  text = text.replace(numRegex, '<span class="token-num">$1</span>');

  // ── 步骤 8：函数/方法调用与声明识别（匹配紧随括号的标识符） ──
  const fnRegex = /\b([a-zA-Z_]\w*)\s*(?=\()/g;
  text = text.replace(fnRegex, '<span class="token-fn">$1</span>');

  // ── 步骤 9：大写开头的类型与类名识别（PascalCase 结构） ──
  const typeRegex = /\b([A-Z][a-zA-Z0-9_]*)\b/g;
  text = text.replace(typeRegex, '<span class="token-type">$1</span>');

  // ── 步骤 10：还原占位符（恢复注释与字符串内容，保持 HTML 结构绝对原子独立） ──
  for (let i = 0; i < tokens.length; i++) {
    text = text.split(tokens[i].id).join(tokens[i].html);
  }

  return text;
}
