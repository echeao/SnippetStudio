/**
 * ========================================
 * Monaco Editor 代码编辑器组件
 * 支持创建新片段和编辑已有片段
 * ========================================
 */

import { useState, useEffect, useCallback } from 'react';
import Editor from '@monaco-editor/react';
import {
  Button, Input, Select, SelectItem, Chip, Spacer,
  Modal, ModalContent, ModalHeader, ModalBody, ModalFooter,
} from '@/components/ui';
import {
  Save, X, Trash2, ArrowLeft, Loader2, FolderOpen,
} from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import { getMonacoLanguage, getAllLanguages, getExtensionFromLanguage } from '@/utils/language';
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
      setTags(selectedSnippet.tags);
      setFolderPath(selectedSnippet.folderPath);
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

  return (
    <div className="flex h-full flex-col">
      {/* 顶部工具栏 */}
      <div className="flex items-center justify-between border-b border-default-200 px-4 py-3 dark:border-default-100">
        <div className="flex items-center gap-2">
          {!isInline ? (
            <Button
              isIconOnly
              variant="light"
              size="sm"
              onPress={closeEditor}
              aria-label="返回"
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
            >
              <X className="h-4 w-4 text-default-400 hover:text-default-700 dark:hover:text-default-200" />
            </Button>
          )}
          <h2 className="text-sm font-semibold">
            {isCreating ? '新建代码片段' : '编辑代码片段'}
          </h2>
          {isDirty && (
            <Chip size="sm" color="warning" variant="flat">
              未保存
            </Chip>
          )}
        </div>
        <div className="flex items-center gap-2">
          {/* 代码字号微调器 */}
          <div className="flex items-center rounded-lg bg-default-100 p-0.5 dark:bg-default-50/10 text-xs select-none">
            <button
              type="button"
              onClick={() => handleFontSizeChange(-1)}
              className="px-2 py-0.5 rounded hover:bg-background text-default-600 dark:text-default-400 font-medium transition-colors cursor-pointer"
              title="缩小代码字号"
            >
              A-
            </button>
            <span className="px-1.5 font-mono text-[0.72rem] text-default-500">
              {editorFontSize}px
            </span>
            <button
              type="button"
              onClick={() => handleFontSizeChange(1)}
              className="px-2 py-0.5 rounded hover:bg-background text-default-600 dark:text-default-400 font-medium transition-colors cursor-pointer"
              title="放大代码字号"
            >
              A+
            </button>
          </div>

          {selectedSnippet && !isCreating && (
            <Button
              size="sm"
              variant="flat"
              color="danger"
              startContent={<Trash2 className="h-3.5 w-3.5" />}
              onPress={() => setShowDeleteConfirm(true)}
            >
              删除
            </Button>
          )}
          <Button
            size="sm"
            color="primary"
            startContent={isSaving ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <Save className="h-3.5 w-3.5" />}
            onPress={handleSave}
            isLoading={isSaving}
            isDisabled={!title.trim() || isSaving}
          >
            {isSaving ? '保存中...' : '保存'}
          </Button>
        </div>
      </div>

      {/* 元数据表单区域 */}
      <div className="border-b border-default-200 px-4 py-3 dark:border-default-100">
        <div className="grid grid-cols-1 gap-3 md:grid-cols-4">
          <Input
            id="editor-title"
            size="sm"
            label="标题"
            placeholder="为你的代码片段命名"
            value={title}
            onValueChange={(v) => { setTitle(v); setIsDirty(true); }}
            className="md:col-span-2"
            isRequired
          />
          <Select
            id="editor-language"
            size="sm"
            label="语言"
            selectedKeys={new Set([language])}
            onSelectionChange={(keys) => {
              const val = Array.from(keys)[0] as string;
              if (val) { setLanguage(val); setIsDirty(true); }
            }}
          >
            {allLanguages.map((lang) => (
              <SelectItem key={lang}>{lang}</SelectItem>
            ))}
          </Select>
          <Input
            id="editor-folder"
            size="sm"
            label="文件夹"
            placeholder="可选，如 algorithms"
            value={folderPath}
            onValueChange={(v) => { setFolderPath(v); setIsDirty(true); }}
            startContent={<FolderOpen className="h-3.5 w-3.5 text-default-400" />}
          />
        </div>
        <Spacer y={2} />
        <Input
          id="editor-tags"
          size="sm"
          label="标签"
          placeholder="逗号分隔，如 algorithm,sorting,interview"
          value={tags}
          onValueChange={(v) => { setTags(v); setIsDirty(true); }}
          description="多个标签用逗号分隔"
        />
      </div>

      {/* Monaco 编辑器区域 */}
      <div className="flex-1">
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
            padding: { top: 12, bottom: 12 },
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
          <ModalHeader>确认删除</ModalHeader>
          <ModalBody>
            <p className="text-sm">
              确定要删除 <strong>{selectedSnippet?.title}</strong> 吗？
            </p>
            <p className="text-xs text-default-500">
              此操作将同时从 GitHub 仓库中删除对应文件，且不可撤销。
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
