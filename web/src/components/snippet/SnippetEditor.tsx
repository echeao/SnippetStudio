/**
 * ========================================
 * Monaco Editor 代码编辑器组件
 * 采用 Notion / Linear 风格沉浸式工作台设计
 * 彻底消除中后台臃肿表单框，无边框大标题 + 轻量内联属性胶囊
 * ========================================
 */

import { useState, useEffect, useCallback, useRef, useMemo } from 'react';
import Editor from '@monaco-editor/react';
import {
  Button,
  Modal, ModalContent, ModalHeader, ModalBody, ModalFooter,
  Dropdown, DropdownTrigger, DropdownMenu, DropdownItem,
  Tooltip,
} from '@/components/ui';
import {
  Save, X, Trash2, ArrowLeft, Loader2, ChevronDown, ChevronUp, Check, Copy,
  Code2, Columns2, Eye, Folder, FolderPlus, FolderTree, CloudOff, UploadCloud,
  MoreHorizontal, GitCompare,
} from 'lucide-react';
import { isRealGitSha } from '@/api/github';
import { useAppStore } from '@/stores/appStore';
import {
  getMonacoLanguage,
  getAllLanguages,
  getExtensionFromLanguage,
  getLanguageColor,
  isHtmlSnippet,
  isMarkdownSnippet,
} from '@/utils/language';
import {
  getCodeFontById,
  STORAGE_KEY_FONT_FAMILY,
  STORAGE_KEY_FONT_LIGATURES,
} from '@/types/font';
import { toggleTaskAtLine } from '@/utils/markdownTaskHelper';
import { detectLanguageFromCode, extractSnippetTitle } from '@/utils/detectLanguage';
import HtmlPreview from './HtmlPreview';
import MarkdownPreview from './MarkdownPreview';
import { TagPicker } from './TagPicker';
import { registerSnippetStudioTheme } from '@/utils/monacoTheme';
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
  const snippets = useAppStore((s) => s.snippets);
  const selectedFolder = useAppStore((s) => s.selectedFolder);
  const forcePushSnippet = useAppStore((s) => s.forcePushSnippet);
  const discardLocalSnippet = useAppStore((s) => s.discardLocalSnippet);
  const changes = useAppStore((s) => s.changes);
  const openDiffModal = useAppStore((s) => s.openDiffModal);

  const currentChange = useMemo(() => {
    if (!selectedSnippet) return null;
    return changes.find((c) => c.path === selectedSnippet.path) || null;
  }, [changes, selectedSnippet]);

  const isUnsyncedDraft = Boolean(!isCreating && selectedSnippet && !isRealGitSha(selectedSnippet.sha));

  // 初始代码字号：支持根据 2K/4K 视口智能推断并从本地恢复
  const getInitialFontSize = () => {
    try {
      const saved = localStorage.getItem('snippet-studio-editor-font-size');
      if (saved) return Number(saved);
    } catch { /* 静默忽略 */ }
    if (typeof window !== 'undefined') {
      if (window.innerWidth >= 3440) return 18;
      if (window.innerWidth >= 2560) return 15.5;
      if (window.innerWidth >= 1920) return 14.5;
    }
    return 13.5;
  };

  // 编辑器表单状态（默认对齐手机端 CodeLanguage.MARKDOWN 初始规范）
  const [title, setTitle] = useState('');
  const [language, setLanguage] = useState('Markdown');
  const [content, setContent] = useState('');
  const [tags, setTags] = useState('');
  const [folderPath, setFolderPath] = useState('');
  const [isDirty, setIsDirty] = useState(false);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);
  const [editorFontSize, setEditorFontSize] = useState<number>(getInitialFontSize);
  // 原地新建文件夹输入模式控制
  const [isCustomFolderInput, setIsCustomFolderInput] = useState(false);
  const [customFolderName, setCustomFolderName] = useState('');
  // Hero UI 风格微晶下拉浮层展开状态与 DOM 容器引用
  const [isLangMenuOpen, setIsLangMenuOpen] = useState(false);
  const [isFolderMenuOpen, setIsFolderMenuOpen] = useState(false);
  const langMenuRef = useRef<HTMLDivElement>(null);
  const folderMenuRef = useRef<HTMLDivElement>(null);

  // 智能推断语言提示微胶囊
  const [autoDetectBadge, setAutoDetectBadge] = useState<string | null>(null);
  const isTitleManuallyEditedRef = useRef(false);

  // 编辑器实时光标位置（行列号跟踪）
  const [cursorPos, setCursorPos] = useState({ line: 1, col: 1 });

  /** 字符与 Token 统计（为 AI 提示词与代码提供精准工效学指示） */
  const charCount = content.length;
  const lineCount = content ? content.split('\n').length : 0;
  const estimatedTokens = useMemo(() => {
    if (!content) return 0;
    const cjkMatches = content.match(/[\u4e00-\u9fa5\u3040-\u30ff\uac00-\ud7af]/g);
    const cjkCount = cjkMatches ? cjkMatches.length : 0;
    const otherCount = content.length - cjkCount;
    return Math.ceil(cjkCount * 1.2 + otherCount * 0.25);
  }, [content]);

  /** 提取当前仓库内所有已存在的唯一文件夹列表（去重并按拼音/字典序排序） */
  const existingFolders = useMemo(() => {
    const set = new Set<string>();
    snippets.forEach((s) => {
      const f = s.folderPath?.trim();
      if (f) set.add(f);
    });
    return Array.from(set).sort((a, b) => a.localeCompare(b, 'zh-CN'));
  }, [snippets]);

  // ── 统一监听外部点击与 Esc 关闭自定义 Hero UI 下拉浮层 ──
  useEffect(() => {
    const handleClickOutside = (e: MouseEvent) => {
      const target = e.target as Node;
      if (langMenuRef.current && !langMenuRef.current.contains(target)) {
        setIsLangMenuOpen(false);
      }
      if (folderMenuRef.current && !folderMenuRef.current.contains(target)) {
        setIsFolderMenuOpen(false);
      }
    };
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setIsLangMenuOpen(false);
        setIsFolderMenuOpen(false);
      }
    };
    document.addEventListener('mousedown', handleClickOutside);
    window.addEventListener('keydown', handleKeyDown);
    return () => {
      document.removeEventListener('mousedown', handleClickOutside);
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, []);

  // ── 实时读取与同步设置中心偏好配置 (Minimap, TabSize, WordWrap, FontFamily, FontLigatures) ──
  const [editorPrefs, setEditorPrefs] = useState(() => {
    try {
      return {
        minimap: localStorage.getItem('snippet-studio-editor-minimap') === 'true',
        tabSize: Number(localStorage.getItem('snippet-studio-editor-tabsize')) || 2,
        wordWrap: (localStorage.getItem('snippet-studio-editor-wordwrap') as 'on' | 'off') || 'on',
        fontFamily: localStorage.getItem(STORAGE_KEY_FONT_FAMILY) || 'JETBRAINS_MONO',
        fontLigatures: localStorage.getItem(STORAGE_KEY_FONT_LIGATURES) !== 'false',
      };
    } catch {
      return {
        minimap: false,
        tabSize: 2,
        wordWrap: 'on' as const,
        fontFamily: 'JETBRAINS_MONO',
        fontLigatures: true,
      };
    }
  });

  const monacoRef = useRef<any>(null);
  const editorRef = useRef<any>(null);

  const activeFontOption = useMemo(() => {
    return getCodeFontById(editorPrefs.fontFamily);
  }, [editorPrefs.fontFamily]);

  useEffect(() => {
    const handlePrefsChange = () => {
      try {
        setEditorPrefs({
          minimap: localStorage.getItem('snippet-studio-editor-minimap') === 'true',
          tabSize: Number(localStorage.getItem('snippet-studio-editor-tabsize')) || 2,
          wordWrap: (localStorage.getItem('snippet-studio-editor-wordwrap') as 'on' | 'off') || 'on',
          fontFamily: localStorage.getItem(STORAGE_KEY_FONT_FAMILY) || 'JETBRAINS_MONO',
          fontLigatures: localStorage.getItem(STORAGE_KEY_FONT_LIGATURES) !== 'false',
        });
      } catch { /* 忽略 */ }
    };
    window.addEventListener('snippet-studio-editor-prefs-changed', handlePrefsChange);
    return () => window.removeEventListener('snippet-studio-editor-prefs-changed', handlePrefsChange);
  }, []);

  // 字体配置变动时通知 Monaco 重新测量字形边界
  useEffect(() => {
    if (monacoRef.current) {
      try {
        monacoRef.current.editor.remeasureFonts();
      } catch { /* 忽略度量异常 */ }
    }
  }, [editorPrefs.fontFamily]);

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

  // ── 一键复制状态管理（支持 Prompt 提示词与通用代码正文提取） ──
  const [copied, setCopied] = useState(false);
  const copyTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  // 组件卸载时安全清理定时器，杜绝内存泄漏
  useEffect(() => {
    return () => {
      if (copyTimerRef.current) clearTimeout(copyTimerRef.current);
    };
  }, []);

  /** 一键复制当前代码或提示词全文至剪贴板 */
  const handleCopyContent = useCallback(() => {
    if (!content) return;
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(content);
    } else {
      // 容错降级：适配无安全上下文或非 HTTPS 场景
      try {
        const textarea = document.createElement('textarea');
        textarea.value = content;
        textarea.style.position = 'fixed';
        textarea.style.opacity = '0';
        document.body.appendChild(textarea);
        textarea.select();
        document.execCommand('copy');
        document.body.removeChild(textarea);
      } catch (err) {
        console.warn('[SnippetEditor] 复制失败:', err);
      }
    }
    setCopied(true);
    if (copyTimerRef.current) clearTimeout(copyTimerRef.current);
    copyTimerRef.current = setTimeout(() => setCopied(false), 1500);
  }, [content]);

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

  // 标头与属性栏手动折叠控制（进入极客纯净视野）
  const [isHeaderCollapsed, setIsHeaderCollapsed] = useState(false);

  // 综合判定是否应该收起大标题与属性栏（在全屏预览模式下默认自动沉浸收起，或由用户手动折叠）
  const shouldCollapseHeader = (isPreviewable && editorViewMode === 'preview') || isHeaderCollapsed;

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

  /**
   * Monaco 编辑器初始化挂载前注册定制的“深冷工效学主题 (snippet-studio-dark)”
   * 彻底告别 vs-dark 默认的 #1e1e1e 灰斑断层，使编辑视窗、行号槽与全站 #0d1117 完美融合
   */
  const handleEditorWillMount = useCallback((monaco: Parameters<NonNullable<React.ComponentProps<typeof Editor>['beforeMount']>>[0]) => {
    registerSnippetStudioTheme(monaco);
  }, []);

  const editorTheme = isDarkMode ? 'snippet-studio-dark' : 'light';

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
      setLanguage('Markdown'); // 🌟 对齐手机端新建片段默认语言 Markdown
      setContent('');
      setTags('');
      // 若侧边栏当前正聚焦在某个具体文件夹下，新建时默认预选该文件夹；
      // 注意：虚拟目录 '__uncategorized__' 代表未归类根目录，必须脱敏还原为空字符串 ''，防止污染物理路径
      const effectiveFolder = selectedFolder === '__uncategorized__' ? '' : (selectedFolder || '');
      setFolderPath(effectiveFolder);
      setIsDirty(false);
      setIsCustomFolderInput(false);
      setCustomFolderName('');
    }
  }, [selectedSnippet, isCreating, selectedFolder]);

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
    const rawFolder = folderPath === '__uncategorized__' ? '' : folderPath;
    const cleanFolder = rawFolder.trim().replace(/^[/\\]+|[/\\]+$/g, '');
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
      beforeMount={handleEditorWillMount}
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

        // 2. 若当前处于新建模式或草稿初始态（Markdown/Prompt/纯文本），内容呈现强代码特征时自动推断语言
        const isEligibleForAutoDetect = isCreating ||
          language === 'Markdown' ||
          language === 'Prompt' ||
          language === '纯文本' ||
          (selectedSnippet?.folderPath === '草稿');

        if (isEligibleForAutoDetect) {
          const res = detectLanguageFromCode(val);
          if (res.confidence >= 0.75 && res.displayName !== language) {
            setLanguage(res.displayName);
            setAutoDetectBadge(`⚡ 智能识别为 ${res.displayName}`);
            setTimeout(() => setAutoDetectBadge(null), 3500);
          }
        }
      }}
      onMount={(editor, monaco) => {
        editorRef.current = editor;
        monacoRef.current = monaco;
        // 监听字体加载状态：一旦 Web 字体就绪立即重新测量，消除字符跳动与光标错位
        if (typeof document !== 'undefined' && 'fonts' in document) {
          document.fonts.ready.then(() => {
            try {
              monaco.editor.remeasureFonts();
            } catch { /* 忽略度量异常 */ }
          });
        }
        // 实时捕获光标行列位置以驱动底部状态栏
        editor.onDidChangeCursorPosition((e) => {
          setCursorPos({ line: e.position.lineNumber, col: e.position.column });
        });
      }}
      options={{
        minimap: { enabled: editorPrefs.minimap },
        fontSize: editorFontSize,
        lineHeight: Math.round(editorFontSize * 1.65),
        fontFamily: activeFontOption.fontFamily,
        fontLigatures: editorPrefs.fontLigatures,
        lineNumbers: 'on',
        roundedSelection: true,
        scrollBeyondLastLine: false,
        automaticLayout: true,
        padding: { top: 16, bottom: 20 },
        tabSize: editorPrefs.tabSize,
        wordWrap: editorPrefs.wordWrap,
        bracketPairColorization: { enabled: true },
        renderLineHighlight: 'all',
        smoothScrolling: true,
        cursorBlinking: 'smooth',
        cursorSmoothCaretAnimation: 'on',
        unicodeHighlight: {
          invisibleCharacters: false,
          ambiguousCharacters: false,
        },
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
      {/* 顶部现代化精简工具栏：强化左右弹性分工，彻底根除竖向挤压折行 Bug */}
      <div className="flex items-center justify-between border-b border-slate-200/80 px-4 py-2 dark:border-[#30363d] shrink-0 gap-3">
        {/* 左侧：返回/关闭 + 路径归属 + 状态指示微胶囊（严格保持单行，防止宽度挤压） */}
        <div className="flex items-center gap-2.5 min-w-0 shrink-0">
          {!isInline ? (
            <Button
              isIconOnly
              variant="light"
              size="sm"
              onPress={closeEditor}
              aria-label="返回"
              className="rounded-lg shrink-0"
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
              className="rounded-lg shrink-0"
            >
              <X className="h-4 w-4 text-slate-400 hover:text-slate-700 dark:hover:text-slate-200" />
            </Button>
          )}

          {/* 路径与实时状态指示器 (收起大标头时联动呈现片段标题与折叠切换微按钮) */}
          <div className="flex items-center gap-2 min-w-0">
            <div className="flex items-center gap-1.5 text-xs text-slate-500 dark:text-[#8b949e] min-w-0 select-none">
              <span className="flex items-center gap-1 text-slate-600 dark:text-[#8b949e] font-medium truncate max-w-[120px]">
                <Folder className="h-3.5 w-3.5 text-amber-500/80 shrink-0" />
                <span className="truncate">{folderPath ? folderPath : '根目录'}</span>
              </span>
              {shouldCollapseHeader && (
                <>
                  <span className="text-slate-300 dark:text-[#30363d] select-none">/</span>
                  <span className="font-semibold text-slate-800 dark:text-[#f0f6fc] truncate max-w-[160px] sm:max-w-[220px]" title={title}>
                    {title || '未命名代码片段'}
                  </span>
                </>
              )}
            </div>

            {/* 标头折叠/展开微交互按键 */}
            <button
              type="button"
              onClick={() => setIsHeaderCollapsed(!shouldCollapseHeader)}
              className="p-1 rounded-md text-slate-400 hover:text-slate-700 dark:hover:text-slate-200 hover:bg-slate-100 dark:hover:bg-[#21262d] transition-colors cursor-pointer shrink-0"
              title={shouldCollapseHeader ? '展开代码片段标题与标签属性栏' : '收起标题与属性栏，进入沉浸纯净视野'}
              aria-label={shouldCollapseHeader ? '展开标头' : '收起标头'}
            >
              {shouldCollapseHeader ? <ChevronDown className="h-3.5 w-3.5 text-blue-500" /> : <ChevronUp className="h-3.5 w-3.5" />}
            </button>

            <div className="h-3 w-px bg-slate-200 dark:bg-[#30363d] shrink-0" />

            {isDirty ? (
              <span className="inline-flex items-center gap-1.5 text-[0.7rem] text-amber-600 dark:text-amber-400 font-medium bg-amber-500/10 px-2 py-0.5 rounded-full border border-amber-500/20 whitespace-nowrap shrink-0">
                <span className="h-1.5 w-1.5 rounded-full bg-amber-500 animate-pulse" />
                未保存
              </span>
            ) : isSaving ? (
              <span className="inline-flex items-center gap-1.5 text-[0.7rem] text-blue-500 font-medium whitespace-nowrap shrink-0">
                <Loader2 className="h-3 w-3 animate-spin" />
                同步中...
              </span>
            ) : isUnsyncedDraft ? (
              <span className="inline-flex items-center gap-1 text-[0.7rem] text-amber-600 dark:text-amber-400 font-medium bg-amber-500/10 px-2 py-0.5 rounded-full border border-amber-500/30 whitespace-nowrap shrink-0" title="当前内容仅保存在本地 IndexedDB，尚未推送到 GitHub 远端">
                <CloudOff className="h-3 w-3 stroke-[2.5]" />
                <span className="hidden sm:inline">本地草稿</span>
                <span className="sm:hidden">草稿</span>
              </span>
            ) : (
              <span className="hidden sm:inline-flex items-center gap-1 text-[0.68rem] text-slate-400 dark:text-[#656d76] font-mono whitespace-nowrap shrink-0">
                <Check className="h-3 w-3 text-emerald-500/80" />
                已同步
              </span>
            )}
          </div>
        </div>

        {/* 右侧：高频核心操作直接透出，低频辅助与破坏性操作收纳进精致二级下拉菜单 */}
        <div className="flex items-center gap-2 shrink-0 whitespace-nowrap">
          {/* 草稿一键推送上云（重要操作，醒目克制，自适应小屏文本） */}
          {isUnsyncedDraft && (
            <Button
              size="sm"
              color="warning"
              variant="flat"
              className="text-xs h-7 px-2.5 font-semibold bg-amber-500/15 text-amber-700 dark:text-amber-400 border border-amber-500/30 hover:bg-amber-500/25 shrink-0"
              onPress={async () => {
                if (selectedSnippet) {
                  try {
                    await forcePushSnippet(selectedSnippet);
                  } catch (e) {
                    console.error('强制推送草稿失败:', e);
                  }
                }
              }}
              startContent={<UploadCloud className="h-3.5 w-3.5" />}
            >
              <span className="hidden sm:inline">推送到 GitHub</span>
              <span className="sm:hidden">推送</span>
            </Button>
          )}

          {/* 可预览语言专属三态视图切换胶囊 (Linear 风格分段微控件) */}
          {isPreviewable && (
            <div className="flex items-center rounded-lg bg-slate-100 dark:bg-[#161b22] p-0.5 border border-slate-200/80 dark:border-[#30363d] text-xs select-none shrink-0">
              <button
                type="button"
                onClick={() => handleViewModeChange('code')}
                className={`flex items-center gap-1 px-2 py-0.5 rounded font-medium transition-colors cursor-pointer ${
                  editorViewMode === 'code'
                    ? 'bg-white dark:bg-[#21262d] text-blue-600 dark:text-[#58a6ff] dark:border dark:border-[#30363d]/80 shadow-xs font-semibold'
                    : 'text-slate-500 hover:text-slate-800 dark:text-[#8b949e] dark:hover:text-[#e6edf3]'
                }`}
                title="纯代码编辑模式"
              >
                <Code2 className="h-3.5 w-3.5" />
                <span className="text-[0.7rem] hidden md:inline">代码</span>
              </button>
              <button
                type="button"
                onClick={() => handleViewModeChange('split')}
                className={`flex items-center gap-1 px-2 py-0.5 rounded font-medium transition-colors cursor-pointer ${
                  editorViewMode === 'split'
                    ? 'bg-white dark:bg-[#21262d] text-blue-600 dark:text-[#58a6ff] dark:border dark:border-[#30363d]/80 shadow-xs font-semibold'
                    : 'text-slate-500 hover:text-slate-800 dark:text-[#8b949e] dark:hover:text-[#e6edf3]'
                }`}
                title="双栏分屏实时对照"
              >
                <Columns2 className="h-3.5 w-3.5" />
                <span className="text-[0.7rem] hidden md:inline">对照</span>
              </button>
              <button
                type="button"
                onClick={() => handleViewModeChange('preview')}
                className={`flex items-center gap-1 px-2 py-0.5 rounded font-medium transition-colors cursor-pointer ${
                  editorViewMode === 'preview'
                    ? 'bg-white dark:bg-[#21262d] text-blue-600 dark:text-[#58a6ff] dark:border dark:border-[#30363d]/80 shadow-xs font-semibold'
                    : 'text-slate-500 hover:text-slate-800 dark:text-[#8b949e] dark:hover:text-[#e6edf3]'
                }`}
                title="沉浸式全屏渲染预览"
              >
                <Eye className="h-3.5 w-3.5" />
                <span className="text-[0.7rem] hidden md:inline">预览</span>
              </button>
            </div>
          )}

          {/* 一键复制代码图标按钮 (带 Tooltip 智能反馈，与右侧 ... 更多菜单统一步调) */}
          <Tooltip content={copied ? '已复制到剪贴板！' : language === 'Prompt' ? '一键复制 Prompt 提示词' : '一键复制代码'}>
            <button
              type="button"
              onClick={handleCopyContent}
              className={`h-7 w-7 flex items-center justify-center rounded-lg border transition-all cursor-pointer shrink-0 select-none active:scale-[0.96] ${
                copied
                  ? 'bg-emerald-500/15 text-emerald-600 dark:text-emerald-400 border-emerald-500/30 shadow-xs'
                  : 'bg-slate-100 dark:bg-[#161b22] text-slate-600 dark:text-[#8b949e] hover:bg-slate-200/70 dark:hover:bg-[#21262d] hover:text-slate-900 dark:hover:text-[#e6edf3] border-slate-200/80 dark:border-[#30363d]'
              }`}
              aria-label={language === 'Prompt' ? '复制 Prompt 提示词' : '复制代码'}
            >
              {copied ? (
                <Check className="h-3.5 w-3.5 text-emerald-500 animate-in zoom-in-75 duration-150" />
              ) : (
                <Copy className="h-3.5 w-3.5" />
              )}
            </button>
          </Tooltip>

          {/* 更多辅助与管理操作下拉收纳（字号调节、草稿丢弃、片段删除） */}
          <Dropdown>
            <DropdownTrigger>
              <button
                type="button"
                className="h-7 w-7 flex items-center justify-center rounded-lg border border-slate-200/80 dark:border-[#30363d] bg-slate-100 dark:bg-[#161b22] text-slate-600 dark:text-[#8b949e] hover:bg-slate-200/70 dark:hover:bg-[#21262d] hover:text-slate-900 dark:hover:text-[#e6edf3] transition-colors cursor-pointer shrink-0"
                title="更多设置与管理操作 (字号微调 / 丢弃草稿 / 删除片段)"
              >
                <MoreHorizontal className="h-3.5 w-3.5" />
              </button>
            </DropdownTrigger>
            <DropdownMenu placement="bottom-end" className="w-56 p-1.5 shadow-xl">
              {/* 字号调节行 */}
              <div className="flex items-center justify-between px-2.5 py-1.5 rounded-lg bg-slate-100/70 dark:bg-[#161b22] mb-1">
                <span className="text-xs text-slate-600 dark:text-[#8b949e] font-medium">代码字号</span>
                <div className="flex items-center gap-1.5">
                  <button
                    type="button"
                    onClick={(e) => { e.stopPropagation(); handleFontSizeChange(-1); }}
                    className="p-1 rounded hover:bg-white dark:hover:bg-[#21262d] text-slate-700 dark:text-[#e6edf3] text-xs font-bold transition-colors cursor-pointer"
                    title="缩小字号"
                  >
                    A-
                  </button>
                  <span className="text-xs font-mono font-semibold text-blue-600 dark:text-[#58a6ff]">
                    {editorFontSize}px
                  </span>
                  <button
                    type="button"
                    onClick={(e) => { e.stopPropagation(); handleFontSizeChange(1); }}
                    className="p-1 rounded hover:bg-white dark:hover:bg-[#21262d] text-slate-700 dark:text-[#e6edf3] text-xs font-bold transition-colors cursor-pointer"
                    title="放大字号"
                  >
                    A+
                  </button>
                </div>
              </div>

              {/* 如果是本地草稿，支持安全丢弃草稿 */}
              {isUnsyncedDraft && (
                <DropdownItem
                  key="discard-draft"
                  startContent={<Trash2 className="h-3.5 w-3.5 text-rose-500" />}
                  className="text-rose-600 dark:text-rose-400 hover:bg-rose-500/10 text-xs"
                  onPress={async () => {
                    if (selectedSnippet && window.confirm(`确定要彻底丢弃本地草稿「${selectedSnippet.title}」吗？\n（此操作将从本地 IndexedDB 抹除该条目）`)) {
                      await discardLocalSnippet(selectedSnippet);
                    }
                  }}
                >
                  丢弃此本地草稿
                </DropdownItem>
              )}

              {/* 删除已保存片段 */}
              {selectedSnippet && !isCreating && (
                <DropdownItem
                  key="delete-snippet"
                  startContent={<Trash2 className="h-3.5 w-3.5 text-rose-500" />}
                  className="text-rose-600 dark:text-rose-400 hover:bg-rose-500/10 text-xs"
                  onPress={() => setShowDeleteConfirm(true)}
                >
                  删除代码片段
                </DropdownItem>
              )}
            </DropdownMenu>
          </Dropdown>

          {/* 查看变更 Diff 对比 (对标 VSCode 查看单文件 Diff) */}
          {currentChange && (
            <Button
              size="sm"
              variant="flat"
              className="text-xs h-7 px-2.5 font-semibold bg-blue-500/10 hover:bg-blue-500/20 text-blue-600 dark:text-[#58a6ff] border border-blue-500/25 shrink-0 rounded-lg"
              onPress={() => openDiffModal(currentChange)}
              startContent={<GitCompare className="h-3.5 w-3.5" />}
              title="比对当前本地修改与云端基准版本的差异 (Diff)"
            >
              <span className="hidden sm:inline">查看 Diff</span>
              <span className="sm:hidden">Diff</span>
            </Button>
          )}

          {/* 保存主按钮 (Ctrl+S) - 动态状态感知 */}
          <Button
            size="sm"
            className={`font-medium rounded-lg px-3 h-7 shadow-xs transition-all duration-150 shrink-0 ${
              isDirty
                ? 'bg-blue-600 hover:bg-blue-500 dark:bg-[#1f6feb] dark:hover:bg-[#388bfd] text-white shadow-blue-500/20'
                : 'bg-slate-100 dark:bg-[#161b22] text-slate-600 dark:text-[#8b949e] hover:bg-slate-200/70 dark:hover:bg-[#21262d] border border-slate-200/80 dark:border-[#30363d]'
            }`}
            startContent={isSaving ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Save className="h-3.5 w-3.5" />}
            onPress={handleSave}
            isLoading={isSaving}
            isDisabled={isSaving}
            title="保存更新至本地与云端 (Ctrl+S)"
          >
            {isSaving ? '保存中' : isDirty ? '保存更改' : '已保存'}
          </Button>
        </div>
      </div>

      {/* Notion 式大标题与单行极简内联属性栏（在收起或全屏纯预览状态下隐藏以释放巨大纵向视野） */}
      {!shouldCollapseHeader && (
        <div className="px-6 pt-3.5 pb-2.5 flex flex-col gap-2 border-b border-slate-200/60 dark:border-[#30363d]/60 bg-white/40 dark:bg-transparent">
        {/* 1. 大标题输入：带精致的 Hover 微底色与 Focus 专注引导 */}
        <div className="group/title relative -mx-2 px-2 py-1 rounded-xl transition-all duration-200 hover:bg-slate-100/60 dark:hover:bg-[#161b22]/50 focus-within:bg-slate-100/80 dark:focus-within:bg-[#161b22]/80 focus-within:ring-1 focus-within:ring-blue-500/30">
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
            className="w-full bg-transparent text-xl md:text-2xl 2xl:text-3xl font-extrabold text-slate-900 dark:text-[#f0f6fc] placeholder:text-slate-300 dark:placeholder:text-[#484f58] placeholder:font-normal outline-none border-none tracking-tight selection:bg-blue-500/20 leading-tight"
          />
        </div>

        {/* 2. 单行轻量元数据标头栏 (Inline Metadata Header) - 告别塑料积木胶囊 */}
        <div className="flex flex-wrap items-center gap-2 text-xs">
          {/* 语言选择：幽灵微交互标尺 */}
          <div className="relative inline-flex items-center" ref={langMenuRef}>
            <button
              id="editor-language-trigger"
              type="button"
              onClick={() => {
                setIsLangMenuOpen(!isLangMenuOpen);
                setIsFolderMenuOpen(false);
              }}
              className="h-6.5 px-2 rounded-lg font-semibold text-slate-700 dark:text-[#c9d1d9] hover:bg-slate-100 dark:hover:bg-[#21262d] outline-none cursor-pointer transition-colors inline-flex items-center gap-1.5 select-none active:scale-[0.98]"
            >
              <span
                className="h-2 w-2 rounded-full shrink-0 shadow-2xs"
                style={{ backgroundColor: langColor }}
              />
              <span>{language}</span>
              <ChevronDown
                className={`h-3 w-3 text-slate-400 transition-transform duration-200 ${
                  isLangMenuOpen ? 'rotate-180 text-blue-500' : ''
                }`}
              />
            </button>

            {/* Hero UI 风格浮层 Popover */}
            {isLangMenuOpen && (
              <div className="absolute top-full left-0 mt-1.5 z-50 w-52 max-h-72 overflow-y-auto rounded-2xl border border-slate-200/90 dark:border-[#30363d] bg-white/95 dark:bg-[#161b22]/98 backdrop-blur-xl shadow-2xl p-1.5 animate-in fade-in zoom-in-95 duration-100 flex flex-col gap-0.5">
                <div className="px-2 py-1 text-[10px] font-bold text-slate-400 uppercase tracking-wider select-none">
                  编程语言 ({allLanguages.length})
                </div>
                {allLanguages.map((lang) => {
                  const isSelected = lang === language;
                  const color = getLanguageColor(lang);
                  const ext = getExtensionFromLanguage(lang);
                  return (
                    <button
                      key={lang}
                      type="button"
                      onClick={() => {
                        setLanguage(lang);
                        setIsDirty(true);
                        setIsLangMenuOpen(false);
                      }}
                      className={`w-full flex items-center justify-between px-2.5 py-1.5 rounded-xl text-xs font-medium transition-colors text-left cursor-pointer ${
                        isSelected
                          ? 'bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] font-bold'
                          : 'text-slate-700 dark:text-[#8b949e] hover:bg-slate-100 dark:hover:bg-[#21262d] dark:hover:text-[#e6edf3]'
                      }`}
                    >
                      <div className="flex items-center gap-2 min-w-0">
                        <span
                          className="h-2 w-2 rounded-full shrink-0"
                          style={{ backgroundColor: color }}
                        />
                        <span className="truncate">{lang}</span>
                      </div>
                      <div className="flex items-center gap-1.5 shrink-0">
                        <span className="text-[10px] font-mono text-slate-400 uppercase">.{ext}</span>
                        {isSelected && <Check className="h-3.5 w-3.5 text-blue-500 shrink-0" />}
                      </div>
                    </button>
                  );
                })}
              </div>
            )}
          </div>

          {/* 智能语言推断灵动微徽标 */}
          {autoDetectBadge && (
            <span className="inline-flex items-center text-[0.7rem] px-2 py-0.5 rounded-full bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] border border-blue-500/20 font-medium animate-pulse shadow-xs">
              {autoDetectBadge}
            </span>
          )}

          {/* 文件夹下拉选择 / 原地新建微胶囊 (Hero UI 风格浮层) */}
          {!isCustomFolderInput ? (
            <div className="relative inline-flex items-center" ref={folderMenuRef}>
              <button
                id="editor-folder-trigger"
                type="button"
                onClick={() => {
                  setIsFolderMenuOpen(!isFolderMenuOpen);
                  setIsLangMenuOpen(false);
                }}
                className="h-6.5 px-2 rounded-lg font-medium text-slate-600 dark:text-[#8b949e] hover:bg-slate-100 dark:hover:bg-[#21262d] outline-none cursor-pointer transition-colors inline-flex items-center gap-1.5 max-w-[180px] select-none active:scale-[0.98]"
              >
                <Folder className="h-3.5 w-3.5 text-amber-500/80 shrink-0" />
                <span className="truncate">
                  {folderPath ? folderPath : '根目录'}
                </span>
                <ChevronDown
                  className={`h-3 w-3 text-slate-400 transition-transform duration-200 ${
                    isFolderMenuOpen ? 'rotate-180 text-blue-500' : ''
                  }`}
                />
              </button>

              {/* Hero UI 风格浮层 Popover */}
              {isFolderMenuOpen && (
                <div className="absolute top-full left-0 mt-1.5 z-50 w-60 max-h-72 overflow-y-auto rounded-2xl border border-slate-200/90 dark:border-[#30363d] bg-white/95 dark:bg-[#161b22]/98 backdrop-blur-xl shadow-2xl p-1.5 animate-in fade-in zoom-in-95 duration-100 flex flex-col gap-0.5">
                  <div className="px-2 py-1 text-[10px] font-bold text-slate-400 uppercase tracking-wider select-none">
                    归属文件夹
                  </div>

                  {/* 根目录选项 */}
                  <button
                    type="button"
                    onClick={() => {
                      setFolderPath('');
                      setIsDirty(true);
                      setIsFolderMenuOpen(false);
                    }}
                    className={`w-full flex items-center justify-between px-2.5 py-1.5 rounded-xl text-xs font-medium transition-colors text-left cursor-pointer ${
                      !folderPath
                        ? 'bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] font-bold'
                        : 'text-slate-700 dark:text-[#8b949e] hover:bg-slate-100 dark:hover:bg-[#21262d] dark:hover:text-[#e6edf3]'
                    }`}
                  >
                    <div className="flex items-center gap-2 min-w-0">
                      <FolderTree className="h-3.5 w-3.5 text-slate-400 shrink-0" />
                      <span className="truncate">根目录 (无文件夹)</span>
                    </div>
                    {!folderPath && <Check className="h-3.5 w-3.5 text-blue-500 shrink-0" />}
                  </button>

                  {/* 已有文件夹列表 */}
                  {existingFolders.map((f) => {
                    const isSelected = folderPath === f;
                    return (
                      <button
                        key={f}
                        type="button"
                        onClick={() => {
                          setFolderPath(f);
                          setIsDirty(true);
                          setIsFolderMenuOpen(false);
                        }}
                        className={`w-full flex items-center justify-between px-2.5 py-1.5 rounded-xl text-xs font-medium transition-colors text-left cursor-pointer ${
                          isSelected
                            ? 'bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] font-bold'
                            : 'text-slate-700 dark:text-[#8b949e] hover:bg-slate-100 dark:hover:bg-[#21262d] dark:hover:text-[#e6edf3]'
                        }`}
                      >
                        <div className="flex items-center gap-2 min-w-0">
                          <Folder className="h-3.5 w-3.5 text-amber-500/80 dark:text-amber-400/80 shrink-0" />
                          <span className="truncate">{f}</span>
                        </div>
                        {isSelected && <Check className="h-3.5 w-3.5 text-blue-500 shrink-0" />}
                      </button>
                    );
                  })}

                  {/* 若当前编辑的文件夹不在列表中且非空，作为额外项补全 */}
                  {folderPath && !existingFolders.includes(folderPath) && (
                    <button
                      type="button"
                      onClick={() => setIsFolderMenuOpen(false)}
                      className="w-full flex items-center justify-between px-2.5 py-1.5 rounded-xl text-xs font-bold bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] text-left cursor-pointer"
                    >
                      <div className="flex items-center gap-2 min-w-0">
                        <Folder className="h-3.5 w-3.5 text-amber-500 shrink-0" />
                        <span className="truncate">{folderPath}</span>
                      </div>
                      <Check className="h-3.5 w-3.5 text-blue-500 shrink-0" />
                    </button>
                  )}

                  <div className="border-t border-slate-200/80 dark:border-[#30363d] my-1" />

                  {/* 新建文件夹操作项 */}
                  <button
                    type="button"
                    onClick={() => {
                      setIsFolderMenuOpen(false);
                      setIsCustomFolderInput(true);
                      setCustomFolderName('');
                    }}
                    className="w-full flex items-center gap-2 px-2.5 py-1.5 rounded-xl text-xs font-semibold text-blue-600 dark:text-[#58a6ff] hover:bg-blue-500/10 transition-colors text-left cursor-pointer"
                  >
                    <FolderPlus className="h-3.5 w-3.5 shrink-0" />
                    <span>+ 新建文件夹...</span>
                  </button>
                </div>
              )}
            </div>
          ) : (
            /* 原地新建文件夹输入微胶囊 */
            <div className="inline-flex items-center h-7 px-2 rounded-lg text-xs bg-slate-100 dark:bg-[#161b22] border border-blue-500/80 ring-1 ring-blue-500/25 text-slate-700 dark:text-[#e6edf3] gap-1.5 transition-all">
              <FolderPlus className="h-3.5 w-3.5 text-blue-500 shrink-0" />
              <input
                id="editor-custom-folder"
                type="text"
                autoFocus
                value={customFolderName}
                onChange={(e) => setCustomFolderName(e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter') {
                    e.preventDefault();
                    const clean = customFolderName.trim().replace(/^[/\\]+|[/\\]+$/g, '');
                    if (clean) {
                      setFolderPath(clean);
                      setIsDirty(true);
                    }
                    setIsCustomFolderInput(false);
                  } else if (e.key === 'Escape') {
                    setIsCustomFolderInput(false);
                  }
                }}
                placeholder="输入新目录名..."
                className="w-24 md:w-32 bg-transparent text-xs text-slate-800 dark:text-[#e6edf3] placeholder:text-slate-400 dark:placeholder:text-[#656d76] outline-none"
              />
              <button
                type="button"
                title="确认"
                onClick={() => {
                  const clean = customFolderName.trim().replace(/^[/\\]+|[/\\]+$/g, '');
                  if (clean) {
                    setFolderPath(clean);
                    setIsDirty(true);
                  }
                  setIsCustomFolderInput(false);
                }}
                className="p-0.5 hover:bg-blue-500/20 rounded text-blue-600 dark:text-[#58a6ff] transition-colors cursor-pointer"
              >
                <Check className="h-3.5 w-3.5" />
              </button>
              <button
                type="button"
                title="取消"
                onClick={() => setIsCustomFolderInput(false)}
                className="p-0.5 hover:bg-slate-200 dark:hover:bg-[#21262d] rounded text-slate-400 transition-colors cursor-pointer"
              >
                <X className="h-3.5 w-3.5" />
              </button>
            </div>
          )}

          {/* 属性与标签明确隔离细分割线 */}
          <div className="h-3.5 w-px bg-slate-200 dark:bg-[#30363d] mx-1 shrink-0" />

          {/* 智能点选标签中心（无 Emoji，纯 SVG 矢量微图标与常用预设） */}
          <TagPicker
            tags={tags}
            currentLanguage={language}
            onChange={(nextTags) => {
              setTags(nextTags);
              setIsDirty(true);
            }}
            allSnippets={snippets}
            className="flex-1 min-w-[180px]"
          />
        </div>
      </div>
      )}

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
                    ? 'bg-[#58a6ff] shadow-[0_0_8px_rgba(88,166,255,0.6)]'
                    : 'bg-slate-200 dark:bg-[#30363d] group-hover:bg-[#58a6ff]/80'
                }`}
              />
              {/* 微晶胶囊药丸指示器 */}
              <div
                className={`absolute flex h-7 w-3 items-center justify-center rounded-full border shadow-xs transition-all duration-150 ${
                  isDraggingSplit
                    ? 'scale-110 border-[#58a6ff] bg-[#1f6feb] text-white shadow-blue-500/40 opacity-100'
                    : 'border-slate-300/80 bg-white/90 text-slate-400 opacity-0 group-hover:opacity-100 dark:border-[#30363d] dark:bg-[#161b22] dark:text-[#8b949e]'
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
              className={`h-full overflow-hidden flex-1 border-l border-slate-200/80 dark:border-[#30363d] ${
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

      {/* ── 底部专业工效学状态栏 (Status Bar，沉浸收起或全屏纯预览时自动隐藏以释放宝贵高度) ── */}
      {!shouldCollapseHeader && (
        <div className="h-7 border-t border-slate-200/80 dark:border-[#30363d] bg-slate-50/90 dark:bg-[#161b22] px-4 flex items-center justify-between text-[11px] font-mono text-slate-500 dark:text-[#8b949e] select-none shrink-0">
          {/* 左侧：语言 + 编码 + 规模统计 + Prompt 专属 Token 指示 */}
          <div className="flex items-center gap-2.5">
            <span className="flex items-center gap-1.5 font-medium text-slate-700 dark:text-slate-300">
              <span className="h-1.5 w-1.5 rounded-full" style={{ backgroundColor: langColor }} />
              <span>{language}</span>
            </span>
            <span className="text-slate-300 dark:text-[#30363d]">·</span>
            <span>UTF-8</span>
            <span className="text-slate-300 dark:text-[#30363d]">·</span>
            <span>{lineCount} 行 · {charCount} 字符</span>
            {language === 'Prompt' && (
              <>
                <span className="text-slate-300 dark:text-[#30363d]">·</span>
                <span className="text-blue-600 dark:text-[#58a6ff] font-semibold" title="预估大模型消耗 Token 数量">
                  ~{estimatedTokens} Tokens
                </span>
              </>
            )}
          </div>

          {/* 右侧：实时光标位置与缩进 */}
          <div className="flex items-center gap-3">
            <span>第 {cursorPos.line} 行, 第 {cursorPos.col} 列</span>
            <span className="text-slate-300 dark:text-[#30363d]">·</span>
            <span>Spaces: {editorPrefs.tabSize}</span>
          </div>
        </div>
      )}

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
