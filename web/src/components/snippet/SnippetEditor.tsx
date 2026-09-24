/**
 * ========================================
 * Monaco Editor 代码编辑器组件
 * 采用 Notion / Linear 风格沉浸式工作台设计
 * 彻底消除中后台臃肿表单框，无边框大标题 + 轻量内联属性胶囊
 * ========================================
 */

import { useState, useEffect, useCallback } from 'react';
import Editor from '@monaco-editor/react';
import {
  Button,
  Modal, ModalContent, ModalHeader, ModalBody, ModalFooter,
} from '@/components/ui';
import {
  Save, X, Trash2, ArrowLeft, Loader2, FolderOpen, ChevronDown, Check,
} from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import { getMonacoLanguage, getAllLanguages, getExtensionFromLanguage, getLanguageColor } from '@/utils/language';
import type { Snippet } from '@/types/snippet';

interface SnippetEditorProps {
  /** 是否作为三栏工作台的分屏内嵌模式使用 */
  isInline?: boolean;
}

export default function SnippetEditor({ isInline = false }: SnippetEditorProps) {
  const selectedSnippet = useAppStore((s) => s.selectedSnippet);
  const isCreating = useAppStore((s) => s.isCreating);
  const isSaving = useAppStore((s) => s.isSaving);
  const repoConfig = useAppStore((s) => s.repoConfig);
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

  // 实时监听深浅模式变动，自动无缝同步 Monaco 编辑器主题
  const [isDarkMode, setIsDarkMode] = useState(() =>
    typeof document !== 'undefined' && document.documentElement.classList.contains('dark')
  );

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

  /** 处理保存 */
  const handleSave = useCallback(async () => {
    if (!title.trim() || !repoConfig) return;

    const ext = getExtensionFromLanguage(language);
    // 构建文件安全名称（移除非法字符）
    const safeTitle = title.trim().replace(/[\\/:*?"<>|\x00-\x1F]/g, '_').replace(/_+/g, '_');
    const fileName = safeTitle.endsWith(`.${ext}`) ? safeTitle : `${safeTitle}.${ext}`;
    const path = folderPath.trim()
      ? `snippets/${folderPath.trim()}/${fileName}`
      : `snippets/${fileName}`;

    const snippet: Snippet = {
      path: selectedSnippet?.path || path,
      title: title.trim(),
      language,
      content,
      starred: selectedSnippet?.starred || false,
      tags: tags.trim(),
      folderPath: folderPath.trim(),
      createdAt: selectedSnippet?.createdAt || Date.now(),
      updatedAt: Date.now(),
      sha: selectedSnippet?.sha || '',
    };

    await saveSnippet(snippet);
    setIsDirty(false);
  }, [title, language, content, tags, folderPath, selectedSnippet, repoConfig, saveSnippet]);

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
            isDisabled={!title.trim() || isSaving}
            title="保存更新 (Ctrl+S)"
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
            setTitle(e.target.value);
            setIsDirty(true);
          }}
          placeholder="给代码片段起个清晰的标题..."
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

      {/* Monaco 编辑器全高沉浸区域 */}
      <div className="flex-1 overflow-hidden">
        <Editor
          height="100%"
          language={getMonacoLanguage(language)}
          theme={editorTheme}
          value={content}
          onChange={(value) => {
            setContent(value || '');
            setIsDirty(true);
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
