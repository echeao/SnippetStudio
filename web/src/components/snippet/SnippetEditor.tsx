/**
 * ========================================
 * Monaco Editor 代码编辑器组件
 * 采用 Notion / Linear 风格沉浸式工作台设计
 * 彻底消除中后台臃肿表单框，无边框大标题 + 轻量内联属性胶囊
 * ========================================
 */

import { useState, useEffect, useCallback, useRef } from 'react';
import Editor from '@monaco-editor/react';
import {
  Button,
  Modal, ModalContent, ModalHeader, ModalBody, ModalFooter,
} from '@/components/ui';
import {
  Save, X, Trash2, ArrowLeft, Loader2, FolderOpen, ChevronDown, Check,
  Code2, Columns2, Eye,
} from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import {
  getMonacoLanguage,
  getAllLanguages,
  getExtensionFromLanguage,
  getLanguageColor,
  isHtmlSnippet,
  isMarkdownSnippet,
} from '@/utils/language';
import { toggleTaskAtLine } from '@/utils/markdownTaskHelper';
import { detectLanguageFromCode, extractSnippetTitle } from '@/utils/detectLanguage';
import HtmlPreview from './HtmlPreview';
import MarkdownPreview from './MarkdownPreview';
import type { Snippet } from '@/types/snippet';

interface SnippetEditorProps {
  /** 是否作为三栏工作台的分屏内嵌模式使用 */
  isInline?: boolean;
}

export default function SnippetEditor({ isInline = false }: SnippetEditorProps) {
  const selectedSnippet = useAppStore((s) => s.selectedSnippet);
  const isCreating = useAppStore((s) => s.isCreating);
  const isSaving = useAppStore((s) => s.isSaving);
  const saveSnippet = useAppStore((s) => s.saveSnippet);
  const deleteSnippet = useAppStore((s) => s.deleteSnippet);
  const closeEditor = useAppStore((s) => s.closeEditor);

  // 初始代码字号：支持根据 2K/4K 视口智能推断并从本地恢复
  const getInitialFontSize = () => {
    try {
      const saved = localStorage.getItem('snippet-studio-editor-font-size');
      if (saved) return Number(saved);
    } catch { /* 静默忽略 */ }
    if (typeof window !== 'undefined') {
      if (window.innerWidth >= 3440) return 18;
      if (window.innerWidth >= 2560) return 16;
      if (window.innerWidth >= 1920) return 14.5;
    }
    return 13.5;
  };

  // 编辑器表单状态
  const [title, setTitle] = useState('');
  const [language, setLanguage] = useState('Kotlin');
  const [content, setContent] = useState('');
  const [tags, setTags] = useState('');
  const [folderPath, setFolderPath] = useState('');
  const [isDirty, setIsDirty] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);
  const [editorFontSize, setEditorFontSize] = useState<number>(getInitialFontSize);
  // 智能推断语言提示微胶囊
  const [autoDetectBadge, setAutoDetectBadge] = useState<string | null>(null);
  const isTitleManuallyEditedRef = useRef(false);

  // ── 实时读取与同步设置中心偏好配置 (Minimap, TabSize, WordWrap) ──
  const [editorPrefs, setEditorPrefs] = useState(() => {
    try {
      return {
        minimap: localStorage.getItem('snippet-studio-editor-minimap') === 'true',
        tabSize: Number(localStorage.getItem('snippet-studio-editor-tabsize')) || 2,
        wordWrap: (localStorage.getItem('snippet-studio-editor-wordwrap') as 'on' | 'off') || 'on',
      };
    } catch {
      return { minimap: false, tabSize: 2, wordWrap: 'on' as const };
    }
  });

  useEffect(() => {
    const handlePrefsChange = () => {
      try {
        setEditorPrefs({
          minimap: localStorage.getItem('snippet-studio-editor-minimap') === 'true',
          tabSize: Number(localStorage.getItem('snippet-studio-editor-tabsize')) || 2,
          wordWrap: (localStorage.getItem('snippet-studio-editor-wordwrap') as 'on' | 'off') || 'on',
        });
      } catch { /* 忽略 */ }
    };
    window.addEventListener('snippet-studio-editor-prefs-changed', handlePrefsChange);
    return () => window.removeEventListener('snippet-studio-editor-prefs-changed', handlePrefsChange);
  }, []);

  /** 调节代码字号并持久化保存 */
  const handleFontSizeChange = (delta: number) => {
    setEditorFontSize((prev) => {
      const next = Math.max(11, Math.min(26, prev + delta));
      try { localStorage.setItem('snippet-studio-editor-font-size', String(next)); } catch { /* 忽略 */ }
      return next;
    });
  };

  // 实时监听深浅模式变动，自动无缝同步 Monaco 编辑器主题与预览主题
  const [isDarkMode, setIsDarkMode] = useState(() =>
    typeof document !== 'undefined' && document.documentElement.classList.contains('dark')
  );

  // ── 富文本与网页实时渲染预览状态 (HTML / Markdown) ──
  const isHtml = isHtmlSnippet(language, title);
  const isMd = isMarkdownSnippet(language, title);
  const isPreviewable = isHtml || isMd;

  // 视图模式：'code'（仅代码编辑）、'split'（双栏对照）、'preview'（沉浸预览）
  const [editorViewMode, setEditorViewMode] = useState<'code' | 'split' | 'preview'>(() => {
    try {
      const saved = localStorage.getItem('snippet-studio-editor-view-mode') as 'code' | 'split' | 'preview';
      if (saved === 'code' || saved === 'split' || saved === 'preview') return saved;
    } catch { /* 忽略 */ }
    return 'split';
  });

  const handleViewModeChange = (mode: 'code' | 'split' | 'preview') => {
    setEditorViewMode(mode);
    try {
      localStorage.setItem('snippet-studio-editor-view-mode', mode);
    } catch { /* 忽略 */ }
  };

  // 双栏分屏比例 (默认 50%，支持在 20% ~ 80% 之间拖拽微调)
  const [splitRatio, setSplitRatio] = useState<number>(() => {
    try {
      const saved = Number(localStorage.getItem('snippet-studio-editor-split-ratio'));
      if (!isNaN(saved) && saved >= 20 && saved <= 80) return saved;
    } catch { /* 忽略 */ }
    return 50;
  });
  const [isDraggingSplit, setIsDraggingSplit] = useState(false);
  const splitContainerRef = useRef<HTMLDivElement>(null);

  /** 开始分栏手柄拖拽 */
  const handleSplitPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.preventDefault();
    setIsDraggingSplit(true);
    try {
      e.currentTarget.setPointerCapture(e.pointerId);
    } catch { /* 忽略 */ }
  };

  /** 拖拽中计算百分比比例 */
  const handleSplitPointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!isDraggingSplit || !splitContainerRef.current) return;
    const rect = splitContainerRef.current.getBoundingClientRect();
    const rawPercent = ((e.clientX - rect.left) / rect.width) * 100;
    const clamped = Math.max(20, Math.min(80, rawPercent));
    setSplitRatio(clamped);
  };

  /** 释放拖拽手柄并持久化保存 */
  const handleSplitPointerUp = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!isDraggingSplit) return;
    setIsDraggingSplit(false);
    try {
      e.currentTarget.releasePointerCapture(e.pointerId);
    } catch { /* 忽略 */ }
    try {
      localStorage.setItem('snippet-studio-editor-split-ratio', String(Math.round(splitRatio)));
    } catch { /* 忽略 */ }
  };

  /** Markdown 交互式待办清单双向勾选回调：就地反写更新源码并置未保存脏标记 */
  const handleTaskToggle = useCallback((lineIndex: number, isChecked: boolean) => {
    setContent((prev) => {
      const updated = toggleTaskAtLine(prev, lineIndex, isChecked);
      if (updated !== prev) {
        setIsDirty(true);
      }
      return updated;
    });
  }, []);

  useEffect(() => {
    if (typeof document === 'undefined') return;
    const observer = new MutationObserver(() => {
      setIsDarkMode(document.documentElement.classList.contains('dark'));
    });
    observer.observe(document.documentElement, { attributes: true, attributeFilter: ['class'] });
    return () => observer.disconnect();
  }, []);

  const editorTheme = isDarkMode ? 'vs-dark' : 'light';

  /** 初始化表单数据 */
  useEffect(() => {
    if (selectedSnippet) {
      setTitle(selectedSnippet.title);
      setLanguage(selectedSnippet.language);
      setContent(selectedSnippet.content);
      setTags(selectedSnippet.tags || '');
      setFolderPath(selectedSnippet.folderPath || '');
      setIsDirty(false);
    } else if (isCreating) {
      setTitle('');
      setLanguage('Kotlin');
      setContent('');
      setTags('');
      setFolderPath('');
      setIsDirty(false);
    }
  }, [selectedSnippet, isCreating]);

  /** 处理保存（支持离线直接持久化与草稿自动首行起名） */
  const handleSave = useCallback(async () => {
    let finalTitle = title.trim();
    if (!finalTitle) {
      finalTitle = extractSnippetTitle(content);
      setTitle(finalTitle);
    }
    if (!finalTitle) return;

    const ext = getExtensionFromLanguage(language);
    // 构建文件安全名称（移除非法字符）
    // eslint-disable-next-line no-control-regex
    const safeTitle = finalTitle.replace(/[\\/:*?"<>|\x00-\x1F]/g, '_').replace(/_+/g, '_');
    const fileName = safeTitle.endsWith(`.${ext}`) ? safeTitle : `${safeTitle}.${ext}`;
    const cleanFolder = folderPath.trim().replace(/^[/\\]+|[/\\]+$/g, '');
    const newPath = cleanFolder
      ? `snippets/${cleanFolder}/${fileName}`
      : `snippets/${fileName}`;
    const oldPath = selectedSnippet?.path;

    const snippet: Snippet = {
      path: newPath,
      title: finalTitle,
      language,
      content,
      starred: selectedSnippet?.starred || false,
      tags: tags.trim(),
      folderPath: cleanFolder,
      createdAt: selectedSnippet?.createdAt || Date.now(),
      updatedAt: Date.now(),
      sha: selectedSnippet?.sha || '',
    };

    // 传入 oldPath 以便在修改文件夹或重命名标题时执行跨路径原子迁移
    await saveSnippet(snippet, oldPath);
    setIsDirty(false);
  }, [title, language, content, tags, folderPath, selectedSnippet, saveSnippet]);

  /** Ctrl+S 快捷键保存 */
  useEffect(() => {
    const handler = (e: KeyboardEvent) => {
      if ((e.ctrlKey || e.metaKey) && e.key === 's') {
        e.preventDefault();
        handleSave();
      }
    };
    window.addEventListener('keydown', handler);
    return () => window.removeEventListener('keydown', handler);
  }, [handleSave]);

  /** 处理删除 */
  const handleDelete = async () => {
    if (!selectedSnippet) return;
    await deleteSnippet(selectedSnippet);
    setShowDeleteConfirm(false);
  };

  const allLanguages = getAllLanguages();
  const langColor = getLanguageColor(language);

  /** 渲染 Monaco 代码编辑器核心视窗 */
  const renderEditorInstance = () => (
    <Editor
      height="100%"
      language={getMonacoLanguage(language)}
      theme={editorTheme}
      value={content}
      onChange={(value) => {
        const val = value || '';
        setContent(val);
        setIsDirty(true);

        // 1. 若当前标题为草稿且用户未手动编辑过标题，实时提炼第一行作为动态标题
        if (!isTitleManuallyEditedRef.current && (!title || title.startsWith('草稿') || title.startsWith('未命名草稿'))) {
          const autoTitle = extractSnippetTitle(val);
          if (autoTitle) {
            setTitle(autoTitle);
          }
        }

        // 2. 若语言处于未指定或草稿初始纯文本态，键入/粘贴时启发式自动推断语言
        if (language === '纯文本' || isCreating || (selectedSnippet?.folderPath === '草稿' && language === '纯文本')) {
          const res = detectLanguageFromCode(val);
          if (res.confidence >= 0.7 && res.displayName !== '纯文本' && res.displayName !== language) {
            setLanguage(res.displayName);
            setAutoDetectBadge(`⚡ 智能识别为 ${res.displayName}`);
            setTimeout(() => setAutoDetectBadge(null), 3500);
          }
        }
      }}
      options={{
        minimap: { enabled: editorPrefs.minimap },
        fontSize: editorFontSize,
        lineHeight: Math.round(editorFontSize * 1.55),
        fontFamily: 'var(--font-mono)',
        lineNumbers: 'on',
        roundedSelection: true,
        scrollBeyondLastLine: false,
        automaticLayout: true,
        padding: { top: 14, bottom: 14 },
        tabSize: editorPrefs.tabSize,
        wordWrap: editorPrefs.wordWrap,
        bracketPairColorization: { enabled: true },
        renderLineHighlight: 'all',
        smoothScrolling: true,
        cursorBlinking: 'smooth',
        cursorSmoothCaretAnimation: 'on',
      }}
    />
  );

  /** 渲染对应的预览组件 (HTML 沙箱或 Markdown 排版) */
  const renderPreviewInstance = () => {
    if (isHtml) {
      return <HtmlPreview content={content} isDark={isDarkMode} />;
    }
    if (isMd) {
      return (
        <MarkdownPreview
          content={content}
          isDark={isDarkMode}
          onTaskToggle={handleTaskToggle}
        />
      );
    }
    return null;
  };

  return (
    <div className="flex h-full flex-col bg-white dark:bg-[#0d1117] transition-colors">
      {/* 顶部现代化精简工具栏 */}
      <div className="flex items-center justify-between border-b border-slate-200/80 px-4 py-2.5 dark:border-white/8 shrink-0">
        <div className="flex items-center gap-3">
          {!isInline ? (
            <Button
              isIconOnly
              variant="light"
              size="sm"
              onPress={closeEditor}
              aria-label="返回"
              className="rounded-lg"
            >
              <ArrowLeft className="h-4 w-4" />
            </Button>
          ) : (
            <Button
              isIconOnly
              variant="light"
              size="sm"
              onPress={closeEditor}
              title="关闭工作台 (Esc)"
              aria-label="关闭工作台"
              className="rounded-lg"
            >
              <X className="h-4 w-4 text-slate-400 hover:text-slate-700 dark:hover:text-slate-200" />
            </Button>
          )}

          {/* 实时状态提示器 */}
          <div className="flex items-center gap-2">
            <span className="text-xs font-semibold text-slate-600 dark:text-slate-400">
              {isCreating ? '新建代码片段' : '代码工作台'}
            </span>
            {isDirty ? (
              <span className="inline-flex items-center gap-1.5 text-[0.7rem] text-amber-600 dark:text-amber-400 font-medium bg-amber-500/10 px-2 py-0.5 rounded-full border border-amber-500/20">
                <span className="h-1.5 w-1.5 rounded-full bg-amber-500 animate-pulse" />
                未保存变更
              </span>
            ) : isSaving ? (
              <span className="inline-flex items-center gap-1.5 text-[0.7rem] text-blue-500 font-medium">
                <Loader2 className="h-3 w-3 animate-spin" />
                正在同步云端...
              </span>
            ) : (
              <span className="hidden sm:inline-flex items-center gap-1 text-[0.68rem] text-slate-400 dark:text-slate-500 font-mono">
                <Check className="h-3 w-3 text-emerald-500/80" />
                已同步
              </span>
            )}
          </div>
        </div>

        <div className="flex items-center gap-2">
          {/* 可预览语言专属三态视图切换胶囊 (Linear 风格分段微控件) */}
          {isPreviewable && (
            <div className="flex items-center rounded-lg bg-slate-100 dark:bg-white/[0.06] p-0.5 border border-slate-200/80 dark:border-white/10 text-xs select-none">
              <button
                type="button"
                onClick={() => handleViewModeChange('code')}
                className={`flex items-center gap-1 px-2 py-0.5 rounded font-medium transition-colors cursor-pointer ${
                  editorViewMode === 'code'
                    ? 'bg-white dark:bg-blue-600 text-blue-600 dark:text-white shadow-xs font-semibold'
                    : 'text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
                }`}
                title="纯代码编辑模式"
              >
                <Code2 className="h-3.5 w-3.5" />
                <span className="text-[0.7rem] hidden sm:inline">代码</span>
              </button>
              <button
                type="button"
                onClick={() => handleViewModeChange('split')}
                className={`flex items-center gap-1 px-2 py-0.5 rounded font-medium transition-colors cursor-pointer ${
                  editorViewMode === 'split'
                    ? 'bg-white dark:bg-blue-600 text-blue-600 dark:text-white shadow-xs font-semibold'
                    : 'text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
                }`}
                title="双栏分屏实时对照"
              >
                <Columns2 className="h-3.5 w-3.5" />
                <span className="text-[0.7rem] hidden sm:inline">对照</span>
              </button>
              <button
                type="button"
                onClick={() => handleViewModeChange('preview')}
                className={`flex items-center gap-1 px-2 py-0.5 rounded font-medium transition-colors cursor-pointer ${
                  editorViewMode === 'preview'
                    ? 'bg-white dark:bg-blue-600 text-blue-600 dark:text-white shadow-xs font-semibold'
                    : 'text-slate-500 hover:text-slate-800 dark:text-slate-400 dark:hover:text-slate-200'
                }`}
                title="沉浸式全屏渲染预览"
              >
                <Eye className="h-3.5 w-3.5" />
                <span className="text-[0.7rem] hidden sm:inline">预览</span>
              </button>
            </div>
          )}

          {/* 代码字号微调微药丸 */}
          <div className="flex items-center rounded-lg bg-slate-100 dark:bg-white/[0.06] p-0.5 border border-slate-200/80 dark:border-white/10 text-xs select-none">
            <button
              type="button"
              onClick={() => handleFontSizeChange(-1)}
              className="px-2 py-0.5 rounded hover:bg-white dark:hover:bg-white/10 text-slate-600 dark:text-slate-300 font-medium transition-colors cursor-pointer"
              title="缩小字号"
            >
              A-
            </button>
            <span className="px-1.5 font-mono text-[0.7rem] text-slate-500 dark:text-slate-400">
              {editorFontSize}px
            </span>
            <button
              type="button"
              onClick={() => handleFontSizeChange(1)}
              className="px-2 py-0.5 rounded hover:bg-white dark:hover:bg-white/10 text-slate-600 dark:text-slate-300 font-medium transition-colors cursor-pointer"
              title="放大字号"
            >
              A+
            </button>
          </div>

          {selectedSnippet && !isCreating && (
            <Button
              isIconOnly
              size="sm"
              variant="light"
              color="danger"
              onPress={() => setShowDeleteConfirm(true)}
              title="删除片段"
              className="rounded-lg"
            >
              <Trash2 className="h-4 w-4" />
            </Button>
          )}

          <Button
            size="sm"
            color="primary"
            className="font-medium rounded-lg px-3 shadow-xs bg-blue-600 hover:bg-blue-500 dark:bg-blue-500 text-white"
            startContent={isSaving ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Save className="h-3.5 w-3.5" />}
            onPress={handleSave}
            isLoading={isSaving}
            isDisabled={isSaving}
            title="保存更新至本地与云端 (Ctrl+S)"
          >
            {isSaving ? '保存中' : '保存'}
          </Button>
        </div>
      </div>

      {/* Notion 式大标题与单行极简内联属性栏 */}
      <div className="px-6 pt-4 pb-3 flex flex-col gap-2.5 border-b border-slate-200/60 dark:border-white/6 bg-white/50 dark:bg-transparent">
        {/* 1. 大标题输入 */}
        <input
          id="editor-title"
          type="text"
          value={title}
          onChange={(e) => {
            isTitleManuallyEditedRef.current = true;
            setTitle(e.target.value);
            setIsDirty(true);
          }}
          placeholder="代码片段标题 (草稿可留空，将自动提取首行有效注释/内容)..."
          className="w-full bg-transparent text-lg md:text-xl font-bold text-slate-900 dark:text-slate-100 placeholder:text-slate-400/80 dark:placeholder:text-slate-600 outline-none border-none tracking-tight"
        />

        {/* 2. 单行轻量属性胶囊条 (Inline Property Bar) */}
        <div className="flex flex-wrap items-center gap-2">
          {/* 语言选择微胶囊 */}
          <div className="relative inline-flex items-center">
            <select
              id="editor-language"
              value={language}
              onChange={(e) => {
                setLanguage(e.target.value);
                setIsDirty(true);
              }}
              className="appearance-none h-7 pl-6 pr-6 rounded-lg text-xs font-semibold bg-slate-100 dark:bg-white/[0.06] hover:bg-slate-200/70 dark:hover:bg-white/[0.1] text-slate-700 dark:text-slate-300 border border-slate-200/80 dark:border-white/10 outline-none cursor-pointer transition-colors"
            >
              {allLanguages.map((lang) => (
                <option key={lang} value={lang} className="bg-white dark:bg-slate-900">
                  {lang}
                </option>
              ))}
            </select>
            <span
              className="pointer-events-none absolute left-2 h-2 w-2 rounded-full"
              style={{ backgroundColor: langColor }}
            />
            <ChevronDown className="pointer-events-none absolute right-1.5 h-3.5 w-3.5 text-slate-400" />
          </div>

          {/* 智能语言推断灵动微徽标 */}
          {autoDetectBadge && (
            <span className="inline-flex items-center text-[0.7rem] px-2 py-0.5 rounded-full bg-blue-500/10 text-blue-600 dark:text-blue-400 border border-blue-500/20 font-medium animate-pulse shadow-xs">
              {autoDetectBadge}
            </span>
          )}

          {/* 文件夹输入微胶囊 */}
          <div className="inline-flex items-center h-7 px-2 rounded-lg text-xs bg-slate-100 dark:bg-white/[0.06] hover:bg-slate-200/70 dark:hover:bg-white/[0.1] border border-slate-200/80 dark:border-white/10 text-slate-700 dark:text-slate-300 gap-1.5 transition-colors focus-within:border-blue-500 focus-within:ring-1 focus-within:ring-blue-500/25">
            <FolderOpen className="h-3.5 w-3.5 text-slate-400 shrink-0" />
            <input
              id="editor-folder"
              type="text"
              value={folderPath}
              onChange={(e) => {
                setFolderPath(e.target.value);
                setIsDirty(true);
              }}
              placeholder="文件夹 (可选)"
              className="w-24 md:w-32 bg-transparent text-xs text-slate-800 dark:text-slate-200 placeholder:text-slate-400 outline-none"
            />
          </div>

          {/* 标签输入微胶囊 */}
          <div className="inline-flex items-center h-7 px-2 rounded-lg text-xs bg-slate-100 dark:bg-white/[0.06] hover:bg-slate-200/70 dark:hover:bg-white/[0.1] border border-slate-200/80 dark:border-white/10 text-slate-700 dark:text-slate-300 gap-1 transition-colors focus-within:border-blue-500 focus-within:ring-1 focus-within:ring-blue-500/25 flex-1 min-w-[160px] max-w-sm">
            <span className="text-slate-400 font-mono text-[0.7rem]">#</span>
            <input
              id="editor-tags"
              type="text"
              value={tags}
              onChange={(e) => {
                setTags(e.target.value);
                setIsDirty(true);
              }}
              placeholder="标签（逗号分隔）"
              className="w-full bg-transparent text-xs text-slate-800 dark:text-slate-200 placeholder:text-slate-400 outline-none"
            />
          </div>
        </div>
      </div>

      {/* 核心工作区：根据模式自适应调度代码编辑、双栏对照与全屏预览 */}
      <div className="flex-1 overflow-hidden relative">
        {isPreviewable && editorViewMode === 'preview' ? (
          /* 模式 A：沉浸式全屏渲染预览 */
          <div className="w-full h-full overflow-hidden">
            {renderPreviewInstance()}
          </div>
        ) : isPreviewable && editorViewMode === 'split' ? (
          /* 模式 B：双栏分屏实时对照 (左侧代码 + 右侧渲染，支持手柄拖拽) */
          <div
            ref={splitContainerRef}
            onPointerMove={handleSplitPointerMove}
            className={`flex w-full h-full overflow-hidden relative ${
              isDraggingSplit ? 'select-none cursor-col-resize' : ''
            }`}
          >
            {/* 左侧：Monaco Editor */}
            <div
              style={{ width: `${splitRatio}%` }}
              className={`h-full overflow-hidden shrink-0 ${isDraggingSplit ? 'pointer-events-none' : ''}`}
            >
              {renderEditorInstance()}
            </div>

            {/* 跨界平滑拖拽手柄 (Split Resizer Bar) */}
            <div
              role="separator"
              aria-orientation="vertical"
              aria-valuenow={splitRatio}
              aria-valuemin={20}
              aria-valuemax={80}
              title="双击恢复 50% 等宽分屏，按住左右拖动调整对照比例"
              onPointerDown={handleSplitPointerDown}
              onPointerUp={handleSplitPointerUp}
              onDoubleClick={() => setSplitRatio(50)}
              className={`group relative z-20 flex w-2 -ml-1 cursor-col-resize select-none items-center justify-center transition-colors touch-none ${
                isDraggingSplit ? 'bg-blue-500/30' : 'hover:bg-blue-500/20'
              }`}
            >
              {/* 纵向中心线 */}
              <div
                className={`h-full w-px transition-colors duration-150 ${
                  isDraggingSplit
                    ? 'bg-blue-500 shadow-[0_0_8px_rgba(59,130,246,0.9)]'
                    : 'bg-slate-200 dark:bg-white/10 group-hover:bg-blue-400/80'
                }`}
              />
              {/* 微晶胶囊药丸指示器 */}
              <div
                className={`absolute flex h-7 w-3 items-center justify-center rounded-full border shadow-xs transition-all duration-150 ${
                  isDraggingSplit
                    ? 'scale-110 border-blue-400 bg-blue-600 text-white shadow-blue-500/50 opacity-100'
                    : 'border-slate-300/80 bg-white/90 text-slate-400 opacity-0 group-hover:opacity-100 dark:border-white/20 dark:bg-slate-800/90 dark:text-slate-300'
                }`}
              >
                <div className="flex flex-col gap-0.5">
                  <span className="h-0.5 w-0.5 rounded-full bg-current" />
                  <span className="h-0.5 w-0.5 rounded-full bg-current" />
                </div>
              </div>
            </div>

            {/* 右侧：实时渲染沙箱 */}
            <div
              style={{ width: `${100 - splitRatio}%` }}
              className={`h-full overflow-hidden flex-1 border-l border-slate-200/80 dark:border-white/8 ${
                isDraggingSplit ? 'pointer-events-none' : ''
              }`}
            >
              {renderPreviewInstance()}
            </div>
          </div>
        ) : (
          /* 模式 C：100% 满屏代码编辑 */
          renderEditorInstance()
        )}
      </div>

      {/* 删除确认弹窗 */}
      <Modal isOpen={showDeleteConfirm} onOpenChange={setShowDeleteConfirm} size="sm">
        <ModalContent>
          <ModalHeader>确认删除片段</ModalHeader>
          <ModalBody>
            <p className="text-sm">
              确定要删除 <strong>{selectedSnippet?.title}</strong> 吗？
            </p>
            <p className="text-xs text-slate-500">
              此操作将同时从 GitHub 仓库或本地目录中移除对应文件，且不可撤销。
            </p>
          </ModalBody>
          <ModalFooter>
            <Button variant="flat" onPress={() => setShowDeleteConfirm(false)}>
              取消
            </Button>
            <Button color="danger" onPress={handleDelete}>
              确认删除
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    </div>
  );
}
