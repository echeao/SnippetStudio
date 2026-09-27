/**
 * ============================================================================
 * 代码展示与编辑器字体体系定义 (CodeFont)
 * 对标手机端 CodeFontType，提供完全一致的字体选项、中文回退栈与预览代码
 * ============================================================================
 */

export interface CodeFontOption {
  /** 字体唯一标识（对标手机端 CodeFontType 枚举 ID） */
  id: string;
  /** 显示名称 */
  displayName: string;
  /** 说明副标题 */
  subtitle: string;
  /** 实时微晶字样预览代码（对标手机端 SettingsTab 预览） */
  previewCode: string;
  /** 供给 Monaco Editor 与 CSS 变量使用的完整物理字体栈字符串 */
  fontFamily: string;
}

/** 本地持久化储存键 */
export const STORAGE_KEY_FONT_FAMILY = 'snippet-studio-editor-font-family';
export const STORAGE_KEY_FONT_LIGATURES = 'snippet-studio-editor-font-ligatures';

/**
 * 现代中文字体平滑回退栈
 * 确保代码中的中文注释、变量名与说明在 Windows、macOS 及 Linux 上均采用清晰饱满的无衬线黑体渲染
 */
const CJK_FALLBACK = '"PingFang SC", "Hiragino Sans GB", "Microsoft YaHei", "Noto Sans SC", "Source Han Sans SC", sans-serif, monospace';

/**
 * 支持的代码字体配置列表
 */
export const CODE_FONTS: CodeFontOption[] = [
  {
    id: 'JETBRAINS_MONO',
    displayName: 'JetBrains Mono',
    subtitle: '官方 IDE 旗舰代码字体，高辨识度与大 x-height，极度护眼工整（默认推荐）',
    previewCode: 'val flow = list.filter { it.isReady }.map { it.compute() }',
    fontFamily: `'JetBrains Mono', 'Fira Code', 'Cascadia Code', Consolas, ${CJK_FALLBACK}`,
  },
  {
    id: 'MAPLE_MONO',
    displayName: 'Maple Mono (圆角等宽)',
    subtitle: '开源圆角连字等宽字体，中西文排版协调，极具现代美感与设计温度',
    previewCode: 'fn parse<T>(val: &T) -> Result<(), Error> => ok',
    fontFamily: `'Maple Mono', 'JetBrains Mono', 'Fira Code', 'Cascadia Code', Consolas, ${CJK_FALLBACK}`,
  },
  {
    id: 'CASCADIA_CODE',
    displayName: 'Cascadia Code',
    subtitle: '微软终端官方代码字体，符号锐利现代，原生支持连字',
    previewCode: 'const isMatch = (a !== b) && (count >= 10);',
    fontFamily: `'Cascadia Code', 'JetBrains Mono', Consolas, ${CJK_FALLBACK}`,
  },
  {
    id: 'FIRA_CODE',
    displayName: 'Fira Code',
    subtitle: '经典开源连字编程字体，符号设计精美，社区生态广泛',
    previewCode: 'type Callback = (err: Error | null) => Promise<void>;',
    fontFamily: `'Fira Code', 'JetBrains Mono', Consolas, ${CJK_FALLBACK}`,
  },
  {
    id: 'SYSTEM_MONOSPACE',
    displayName: '系统等宽 (System Monospace)',
    subtitle: '使用宿主系统原生等宽字体栈，严格标准对齐，零额外加载',
    previewCode: 'SELECT * FROM users WHERE status = 1;',
    fontFamily: `ui-monospace, SFMono-Regular, Menlo, Monaco, Consolas, "Liberation Mono", ${CJK_FALLBACK}`,
  },
];

/**
 * 根据字体 ID 获取对应的字体配置项（缺省默认回退到 JETBRAINS_MONO）
 */
export function getCodeFontById(id: string | null | undefined): CodeFontOption {
  if (!id) return CODE_FONTS[0];
  return CODE_FONTS.find((f) => f.id.toUpperCase() === id.toUpperCase()) || CODE_FONTS[0];
}

/**
 * 从 localStorage 读取当前生效的代码字体配置
 */
export function getActiveCodeFont(): CodeFontOption {
  try {
    const savedId = localStorage.getItem(STORAGE_KEY_FONT_FAMILY);
    return getCodeFontById(savedId);
  } catch {
    return CODE_FONTS[0];
  }
}

/**
 * 将当前代码字体同步注入至 document 根节点 CSS 变量 --font-mono
 * 使得全站卡片预览、Markdown 代码块与行内代码全部无缝生效
 */
export function applyCodeFontToDocument(fontId: string): void {
  try {
    const font = getCodeFontById(fontId);
    document.documentElement.style.setProperty('--font-mono', font.fontFamily);
  } catch {
    // 忽略 SSR 或环境限制异常
  }
}
