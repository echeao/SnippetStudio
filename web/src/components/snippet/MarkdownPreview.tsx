/**
 * =========================================================================================
 * 组件名称：Markdown GFM 交互式渲染预览组件 (MarkdownPreview.tsx)
 * 业务职责：
 * 1. 采用工业级 marked 解析标准 GitHub Flavored Markdown (GFM)，支持表格、删除线、代码块与引用块；
 * 2. 🌟 对标 Android 移动端杀手级特性 —— 任务清单双向交互 (Interactive Task List)：
 *    在预览中点击待办复选框时，自动定位原始行号，就地反写更新源码并触发保存标记；
 * 3. 代码块增强：自动配备语言标识胶囊与一键复制功能；
 * 4. 任务清单完成度进度胶囊统计 (例如 "已完成 2/5 待办")；
 * 5. 全面适配 Pure OLED 纯黑与 Linear / Notion 极简微晶体视觉风格。
 * =========================================================================================
 */

import React, { useMemo, useState, useCallback, useRef } from 'react';
import { marked } from 'marked';
import {
  FileText,
  Copy,
  Check,
  CheckCircle2,
  ListTodo,
} from 'lucide-react';
import { getTaskLineIndices } from '@/utils/markdownTaskHelper';
import { highlightCode } from '@/utils/codeHighlighter';

interface MarkdownPreviewProps {
  /** 原始 Markdown 完整文本 */
  content: string;
  /** 可选类名 */
  className?: string;
  /** 是否处于暗黑模式 */
  isDark?: boolean;
  /** 任务清单勾选变动回调：告知目标行的 lineIndex 及新的勾选状态 */
  onTaskToggle?: (lineIndex: number, isChecked: boolean) => void;
}

export default function MarkdownPreview({
  content,
  className = '',
  isDark: _isDark = false,
  onTaskToggle,
}: MarkdownPreviewProps) {
  // 复制全文反馈
  const [copiedAll, setCopiedAll] = useState(false);
  const containerRef = useRef<HTMLDivElement>(null);

  /** 提取所有任务列表所在的行索引 (0-based) */
  const taskLineIndices = useMemo(() => {
    return getTaskLineIndices(content);
  }, [content]);

  /** 统计已完成与总任务数 */
  const taskStats = useMemo(() => {
    if (!content) return { total: 0, completed: 0 };
    const matches = content.match(/^(\s*[-*+]\s+)\[([ xX])\]/gm) || [];
    const total = matches.length;
    const completed = matches.filter((m) => /\[[xX]\]/.test(m)).length;
    return { total, completed };
  }, [content]);

  /** 自定义 marked 解析，增强代码块与任务复选框 */
  const renderedHtml = useMemo(() => {
    if (!content.trim()) {
      return `<div class="empty-markdown text-center py-16 text-slate-400 select-none">
        <p class="text-sm font-semibold text-slate-500 mb-1">(暂无 Markdown 正文)</p>
        <p class="text-xs">在左侧编辑器中编写 Markdown 文本，此处将实时展示优雅排版与交互式待办项</p>
      </div>`;
    }

    // 创建定制的 Renderer
    const renderer = new marked.Renderer();

    // 1. 拦截代码块渲染：注入顶部状态栏、语言标签、一键复制按钮与轻量语法高亮着色
    renderer.code = function ({ text, lang }) {
      const language = lang ? lang.split(/\s+/)[0] : 'text';
      // 转义正文中的双引号，安全嵌入 data 属性供复制使用
      const safeText = encodeURIComponent(text);
      // 执行语法词法着色（对标 Android MarkdownTemplate 引擎）
      const highlightedHtml = highlightCode(text, language);

      return `
        <div class="code-block-wrapper my-3.5 rounded-xl overflow-hidden border border-slate-200/80 dark:border-[#30363d] bg-slate-900 dark:bg-[#161b22] text-slate-100 shadow-xs">
          <div class="flex items-center justify-between px-3.5 py-1.5 bg-slate-950/80 dark:bg-[#0d1117] border-b border-white/5 dark:border-[#30363d] select-none">
            <span class="font-mono text-[0.7rem] text-slate-400 dark:text-[#8b949e] font-medium lowercase tracking-wide flex items-center gap-1.5">
              <span class="h-2 w-2 rounded-full bg-[#58a6ff]/80"></span>
              ${language}
            </span>
            <button
              type="button"
              class="copy-code-btn flex items-center gap-1 text-[0.68rem] text-slate-400 dark:text-[#8b949e] hover:text-slate-100 dark:hover:text-[#e6edf3] px-2 py-0.5 rounded hover:bg-white/10 dark:hover:bg-[#21262d] transition-colors cursor-pointer"
              data-code="${safeText}"
            >
              <span>复制代码</span>
            </button>
          </div>
          <pre class="p-3.5 overflow-x-auto text-[0.8rem] leading-relaxed font-mono"><code class="language-${language}">${highlightedHtml}</code></pre>
        </div>
      `;
    };

    // 配置 marked 解析选项
    marked.setOptions({
      gfm: true,
      breaks: true,
      renderer,
    });

    let rawHtml = marked.parse(content) as string;

    // 2. 增强任务列表复选框：移除 disabled 限制，并为每个 checkbox 绑定对应物理行号索引
    let checkboxCounter = 0;
    rawHtml = rawHtml.replace(/<input\s+([^>]*?)type=["']checkbox["']([^>]*?)>/gi, (match) => {
      const isChecked = /checked/i.test(match);
      const currentTaskIndex = checkboxCounter++;
      return `<input
        type="checkbox"
        ${isChecked ? 'checked' : ''}
        data-task-index="${currentTaskIndex}"
        class="task-list-checkbox mr-2 h-4 w-4 rounded border-slate-300 dark:border-slate-600 text-blue-600 focus:ring-blue-500 cursor-pointer align-middle transition-transform hover:scale-110 active:scale-95"
      />`;
    });

    return rawHtml;
  }, [content]);

  /** 统一事件委托：拦截任务复选框点击与代码块复制 */
  const handleContainerClick = useCallback(
    (e: React.MouseEvent<HTMLDivElement>) => {
      const target = e.target as HTMLElement;

      // A. 拦截代码块复制按钮点击
      const copyBtn = target.closest('.copy-code-btn') as HTMLElement | null;
      if (copyBtn) {
        e.preventDefault();
        e.stopPropagation();
        const encoded = copyBtn.getAttribute('data-code');
        if (encoded) {
          const rawCode = decodeURIComponent(encoded);
          navigator.clipboard.writeText(rawCode);
          const originalText = copyBtn.innerHTML;
          copyBtn.innerHTML = '<span>已复制 ✓</span>';
          copyBtn.classList.add('text-emerald-400');
          setTimeout(() => {
            copyBtn.innerHTML = originalText;
            copyBtn.classList.remove('text-emerald-400');
          }, 1500);
        }
        return;
      }

      // B. 拦截外部链接点击：安全打开新标签页
      const link = target.closest('a') as HTMLAnchorElement | null;
      if (link && link.href && !link.href.startsWith('#')) {
        link.target = '_blank';
        link.rel = 'noopener noreferrer';
      }
    },
    []
  );

  /** 处理复选框 Change 事件 (双向数据同步) */
  const handleContainerChange = useCallback(
    (e: React.ChangeEvent<HTMLDivElement>) => {
      const target = e.target as HTMLInputElement;
      if (target.classList.contains('task-list-checkbox')) {
        const taskIdxStr = target.getAttribute('data-task-index');
        if (taskIdxStr !== null) {
          const taskIdx = Number(taskIdxStr);
          if (taskIdx >= 0 && taskIdx < taskLineIndices.length) {
            const lineIndex = taskLineIndices[taskIdx];
            const isChecked = target.checked;
            onTaskToggle?.(lineIndex, isChecked);
          }
        }
      }
    },
    [taskLineIndices, onTaskToggle]
  );

  /** 复制全文 Markdown */
  const handleCopyAll = () => {
    navigator.clipboard.writeText(content);
    setCopiedAll(true);
    setTimeout(() => setCopiedAll(false), 1500);
  };

  return (
    <div className={`flex flex-col h-full overflow-hidden bg-white/50 dark:bg-[#0d1117] ${className}`}>
      {/* 顶部现代化预览工具条 */}
      <div className="flex items-center justify-between px-3.5 py-2 border-b border-slate-200/80 dark:border-[#30363d] bg-white/70 dark:bg-[#161b22]/90 backdrop-blur-md shrink-0 select-none z-10">
        <div className="flex items-center gap-2">
          <div className="flex items-center gap-1.5 text-xs font-semibold text-slate-700 dark:text-[#e6edf3]">
            <FileText className="h-4 w-4 text-[#58a6ff]" />
            <span>Markdown 实时排版</span>
          </div>

          {/* 待办任务统计徽章 */}
          {taskStats.total > 0 && (
            <div className="inline-flex items-center gap-1.5 px-2 py-0.5 rounded-full text-[0.68rem] font-medium bg-blue-50 dark:bg-[#1f293d]/50 text-blue-600 dark:text-[#58a6ff] border border-blue-200/60 dark:border-[#58a6ff]/30">
              <ListTodo className="h-3 w-3 text-[#58a6ff]" />
              <span>
                待办 {taskStats.completed}/{taskStats.total}
              </span>
              {taskStats.completed === taskStats.total && (
                <CheckCircle2 className="h-3 w-3 text-emerald-500 ml-0.5" />
              )}
            </div>
          )}
        </div>

        <div className="flex items-center gap-2">
          {/* 一键复制全文 */}
          <button
            type="button"
            onClick={handleCopyAll}
            className="flex items-center gap-1 px-2 py-1 rounded-md text-[0.7rem] text-slate-600 dark:text-[#8b949e] hover:bg-slate-200/50 dark:hover:bg-[#21262d] dark:hover:text-[#e6edf3] transition-colors cursor-pointer"
            title="复制完整 Markdown 原文"
          >
            {copiedAll ? <Check className="h-3 w-3 text-emerald-500" /> : <Copy className="h-3 w-3" />}
            <span>{copiedAll ? '已复制' : '复制正文'}</span>
          </button>
        </div>
      </div>

      {/* 渲染正文区域 */}
      <div
        ref={containerRef}
        onClick={handleContainerClick}
        onChange={handleContainerChange}
        className="flex-1 overflow-y-auto px-6 py-6 max-w-4xl w-full mx-auto"
      >
        <article
          className="markdown-body prose dark:prose-invert max-w-none text-slate-800 dark:text-[#e6edf3] text-[0.9rem] leading-relaxed"
          dangerouslySetInnerHTML={{ __html: renderedHtml }}
        />
      </div>
    </div>
  );
}
