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

/**
 * 针对主流编程语言进行轻量语法着色
 * 采用单趟词法分词扫描架构 (Single-pass Lexer Tokenizer)，从左至右线性消费文本
 * 彻底杜绝多轮正则替换导致的 HTML 属性二次破坏与级联污染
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

  // 1. 判断语言单行注释风格
  const isHashCommentLang = [
    'python', 'py', 'bash', 'sh', 'shell', 'yaml', 'yml', 'ruby', 'rb', 'perl', 'pl', 'dockerfile',
  ].includes(cleanLang);

  // 2. 构造单趟语法着色统一词法正则
  // 按照严谨词法优先级：注释 -> 字符串 -> 布尔与空值常量 -> 核心关键字 -> 数字常量 -> 函数调用 -> 类型名
  const commentPattern = isHashCommentLang
    ? '(?:\\/\\*[\\s\\S]*?\\*\\/|(?:^|[^\\\\])#.*$)'
    : cleanLang === 'sql'
    ? '(?:\\/\\*[\\s\\S]*?\\*\\/|--.*$)'
    : '(?:\\/\\*[\\s\\S]*?\\*\\/|\\/\\/.*$)';

  const strPattern = '(?:"(?:\\\\.|[^"\\\\])*"|\'(?:\\\\.|[^\'\\\\])*\'|`(?:\\\\.|[^`\\\\])*`)';
  const boolPattern = '\\b(?:true|false|null|nil|undefined|None|True|False)\\b';
  const kwPattern =
    '\\b(?:fun|val|var|class|object|interface|package|import|return|if|else|when|for|while|do|try|catch|finally|throw|this|super|override|private|public|protected|internal|const|final|static|async|await|new|def|in|is|as|typeof|function|let|yield|struct|enum|fn|mut|pub|type|void|suspend|data|sealed|inline|lambda|match|case|switch|break|continue|default|select|from|where|insert|into|update|delete|create|table|drop|alter|join|left|right|inner|outer|on|group|by|order|having|limit|view|union|all|distinct|not|and|or|between|like|desc|asc|export|extends|implements|namespace|module|declare|readonly|abstract|debugger|goto|instanceof|throws|transient|volatile|synchronized|native|strictfp)\\b';
  const numPattern = '\\b(?:0x[0-9a-fA-F]+|\\d+(?:\\.\\d+)?(?:[fFlL]|px|rem|em|vh|vw|%)?)\\b';
  const fnPattern = '\\b[a-zA-Z_]\\w*(?=\\s*\\()';
  const typePattern = '\\b[A-Z][a-zA-Z0-9_]*\\b';

  // 组合成具备单次消费能力的全局词法分析正则
  const combinedRegex = new RegExp(
    `(${commentPattern})|(${strPattern})|(${boolPattern})|(${kwPattern})|(${numPattern})|(${fnPattern})|(${typePattern})`,
    'gm'
  );

  let result = '';
  let lastIndex = 0;
  let match: RegExpExecArray | null;

  while ((match = combinedRegex.exec(rawCode)) !== null) {
    // 拼接匹配项之前未经着色的普通文本（安全转义）
    if (match.index > lastIndex) {
      result += escapeHtml(rawCode.slice(lastIndex, match.index));
    }

    const [
      fullMatch,
      commMatch,
      strMatch,
      boolMatch,
      kwMatch,
      numMatch,
      fnMatch,
      typeMatch,
    ] = match;

    if (commMatch) {
      result += `<span class="token-comm">${escapeHtml(commMatch)}</span>`;
    } else if (strMatch) {
      result += `<span class="token-str">${escapeHtml(strMatch)}</span>`;
    } else if (boolMatch) {
      result += `<span class="token-bool">${escapeHtml(boolMatch)}</span>`;
    } else if (kwMatch) {
      result += `<span class="token-kw">${escapeHtml(kwMatch)}</span>`;
    } else if (numMatch) {
      result += `<span class="token-num">${escapeHtml(numMatch)}</span>`;
    } else if (fnMatch) {
      result += `<span class="token-fn">${escapeHtml(fnMatch)}</span>`;
    } else if (typeMatch) {
      result += `<span class="token-type">${escapeHtml(typeMatch)}</span>`;
    } else {
      result += escapeHtml(fullMatch);
    }

    lastIndex = match.index + fullMatch.length;
  }

  // 拼接尾部剩余的普通文本
  if (lastIndex < rawCode.length) {
    result += escapeHtml(rawCode.slice(lastIndex));
  }

  return result;
}
