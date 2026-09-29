/**
 * ============================================================================
 * Monaco Editor 深度定制主题注册中心
 * 专为 Snippet Studio 深冷高对比工效学环境打造
 * 彻底消除 vs-dark 默认的 #1e1e1e 灰斑断层，使编辑视窗、行号槽与全站 #0d1117 完美融合
 * ============================================================================
 */

import type { Monaco } from '@monaco-editor/react';

/**
 * 幂等注册 Snippet Studio 专属暗黑主题
 * @param monaco Monaco 实例
 */
export function registerSnippetStudioTheme(monaco: Monaco): void {
  try {
    monaco.editor.defineTheme('snippet-studio-dark', {
      base: 'vs-dark',
      inherit: true,
      rules: [
        { token: 'comment', foreground: '8b949e', fontStyle: 'italic' },
        { token: 'keyword', foreground: 'ff7b72' },
        { token: 'string', foreground: 'a5d6ff' },
        { token: 'number', foreground: '79c0ff' },
        { token: 'type', foreground: 'ffa657' },
        { token: 'delimiter', foreground: '8b949e' },
      ],
      colors: {
        'editor.background': '#0d1117',
        'editor.foreground': '#e6edf3',
        'editorGutter.background': '#0d1117',
        'editorLineNumber.foreground': '#484f58',
        'editorLineNumber.activeForeground': '#e6edf3',
        'editor.lineHighlightBackground': '#161b2255',
        'editor.lineHighlightBorder': '#00000000',
        'editor.selectionBackground': '#264f7860',
        'editor.inactiveSelectionBackground': '#264f7825',
        'editorCursor.foreground': '#58a6ff',
        'editorWhitespace.foreground': '#30363d',
        'editorIndentGuide.background1': '#21262d',
        'editorIndentGuide.activeBackground1': '#30363d',
        'editorWidget.background': '#161b22',
        'editorWidget.border': '#30363d',
        'editorSuggestWidget.background': '#161b22',
        'editorSuggestWidget.border': '#30363d',
        'editorSuggestWidget.selectedBackground': '#21262d',
        'editorHoverWidget.background': '#161b22',
        'editorHoverWidget.border': '#30363d',
        'diffEditor.insertedTextBackground': '#23863625',
        'diffEditor.removedTextBackground': '#da363325',
        'diffEditor.insertedLineBackground': '#23863618',
        'diffEditor.removedLineBackground': '#da363318',
      },
    });
  } catch (err) {
    console.warn('[MonacoTheme] 注册 snippet-studio-dark 主题暂缓:', err);
  }
}
