/**
 * ============================================================================
 * Monaco 原生代码片段版本差异对比弹窗 (SnippetDiffModal)
 * 对标 VSCode 源代码管理 (Source Control) Diff 视窗体验
 * 核心特性：
 * 1. 左侧呈现云端基准快照 (Original / Remote)，右侧呈现本地当前修改 (Modified / Local)
 * 2. 毫秒级行级红绿差异着色，支持 Side-by-Side (并排) 与 Inline (内联) 双模自由切换
 * 3. 实时透出增删行数统计 (+N -M)，支持一键“放弃此项修改 (Discard)”极速回滚
 * ============================================================================
 */

import { useState, useEffect } from 'react';
import { DiffEditor } from '@monaco-editor/react';
import {
  Button,
  Modal,
  ModalContent,
  ModalHeader,
  ModalBody,
  ModalFooter,
} from '@/components/ui';
import {
  GitCompare,
  Columns,
  Rows,
  RotateCcw,
  X,
  FileCode,
  FilePlus,
  FileX,
} from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import { getMonacoLanguage } from '@/utils/language';
import { registerSnippetStudioTheme } from '@/utils/monacoTheme';
import type { SnippetChange } from '@/utils/changeDetector';

export default function SnippetDiffModal() {
  const activeChange = useAppStore((s) => s.activeDiffChange);
  const closeDiffModal = useAppStore((s) => s.closeDiffModal);
  const discardChange = useAppStore((s) => s.discardChange);
  const isLoading = useAppStore((s) => s.isLoading);

  // 对比视图模式：并排 (true) 或 内联 (false)
  const [isSideBySide, setIsSideBySide] = useState<boolean>(true);
  const [showDiscardConfirm, setShowDiscardConfirm] = useState(false);

  // 🛡️ 动画与生命周期优化：依据 React 官方标准范式在渲染阶段暂存上一次非空变更项
  // 确保 Modal 退出时完整执行 200ms 的淡出与缩放动画，坚决避免过早 return null 导致的界面突兀闪灭
  const [cachedChange, setCachedChange] = useState<SnippetChange | null>(null);
  const [prevActiveChange, setPrevActiveChange] = useState<SnippetChange | null>(null);

  if (activeChange !== prevActiveChange) {
    setPrevActiveChange(activeChange);
    if (activeChange) {
      setCachedChange(activeChange);
    }
  }
  const currentChange = activeChange || cachedChange;

  // 检测暗黑模式
  const [isDarkMode, setIsDarkMode] = useState(() => {
    if (typeof document !== 'undefined') {
      return document.documentElement.classList.contains('dark');
    }
    return true;
  });

  useEffect(() => {
    if (typeof document === 'undefined') return;
    const observer = new MutationObserver(() => {
      setIsDarkMode(document.documentElement.classList.contains('dark'));
    });
    observer.observe(document.documentElement, { attributes: true, attributeFilter: ['class'] });
    return () => observer.disconnect();
  }, []);

  if (!currentChange) return null;

  const originalContent = currentChange.baselineSnippet?.content || '';
  const modifiedContent = currentChange.localSnippet?.content || '';
  const monacoLang = getMonacoLanguage(currentChange.language);

  const typeConfig = {
    modified: {
      label: '已修改 (Modified)',
      icon: <FileCode className="h-4 w-4 text-amber-500" />,
      badgeClass: 'bg-amber-500/10 text-amber-600 dark:text-amber-400 border-amber-500/30',
    },
    added: {
      label: '新增草稿 (Added)',
      icon: <FilePlus className="h-4 w-4 text-emerald-500" />,
      badgeClass: 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border-emerald-500/30',
    },
    deleted: {
      label: '已删除 (Deleted)',
      icon: <FileX className="h-4 w-4 text-rose-500" />,
      badgeClass: 'bg-rose-500/10 text-rose-600 dark:text-rose-400 border-rose-500/30',
    },
  }[currentChange.type];

  const handleDiscard = async () => {
    try {
      await discardChange(currentChange);
      setShowDiscardConfirm(false);
      closeDiffModal();
    } catch { /* 由 store 处理错误 */ }
  };

  return (
    <>
      <Modal
        isOpen={Boolean(activeChange)}
        onClose={closeDiffModal}
        size="5xl"
        className="max-w-[95vw] w-[1400px] h-[88vh] bg-white dark:bg-[#0d1117] border border-slate-200/80 dark:border-[#30363d] shadow-2xl rounded-2xl flex flex-col overflow-hidden"
      >
        <ModalContent className="flex flex-col h-full overflow-hidden p-0 gap-0">
          {/* 模态框顶部工具栏 */}
          <ModalHeader className="px-5 py-3.5 border-b border-slate-200/80 dark:border-[#30363d] bg-slate-50/70 dark:bg-[#161b22] flex items-center justify-between shrink-0">
            <div className="flex items-center gap-3 min-w-0">
              <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-blue-500/10 border border-blue-500/20 text-blue-500">
                <GitCompare className="h-4 w-4" />
              </div>
              <div className="min-w-0">
                <div className="flex items-center gap-2">
                  <h3 className="text-sm font-bold text-slate-800 dark:text-[#e6edf3] truncate">
                    {currentChange.title}
                  </h3>
                  <span className={`px-2 py-0.5 rounded-full text-[0.68rem] font-bold border ${typeConfig.badgeClass} flex items-center gap-1`}>
                    {typeConfig.icon}
                    <span>{typeConfig.label}</span>
                  </span>
                </div>
                <p className="text-[0.7rem] font-mono text-slate-400 dark:text-[#8b949e] truncate mt-0.5">
                  {currentChange.path}
                </p>
              </div>
            </div>

            {/* 右侧视图切换与行数统计 */}
            <div className="flex items-center gap-2.5 shrink-0">
              {/* 行数增减徽章 */}
              <div className="flex items-center gap-1.5 text-xs font-mono font-semibold px-2.5 py-1 rounded-lg bg-slate-200/60 dark:bg-[#21262d] border border-slate-300/50 dark:border-[#30363d]">
                <span className="text-emerald-600 dark:text-emerald-400">+{currentChange.addedLines}</span>
                <span className="text-slate-300 dark:text-[#484f58]">/</span>
                <span className="text-rose-600 dark:text-rose-400">-{currentChange.deletedLines}</span>
              </div>

              {/* 并排 / 内联切换分段按钮 */}
              <div className="flex items-center rounded-xl bg-slate-200/70 dark:bg-[#21262d] p-0.5 border border-slate-300/50 dark:border-[#30363d]">
                <button
                  type="button"
                  onClick={() => setIsSideBySide(true)}
                  className={`flex items-center gap-1 px-2.5 py-1 rounded-lg text-xs font-medium cursor-pointer transition-all ${
                    isSideBySide
                      ? 'bg-white dark:bg-[#30363d] text-blue-600 dark:text-[#58a6ff] shadow-xs'
                      : 'text-slate-500 dark:text-[#8b949e] hover:text-slate-900 dark:hover:text-[#e6edf3]'
                  }`}
                  title="并排左右比对模式"
                >
                  <Columns className="h-3.5 w-3.5" />
                  <span className="hidden sm:inline">并排对比</span>
                </button>
                <button
                  type="button"
                  onClick={() => setIsSideBySide(false)}
                  className={`flex items-center gap-1 px-2.5 py-1 rounded-lg text-xs font-medium cursor-pointer transition-all ${
                    !isSideBySide
                      ? 'bg-white dark:bg-[#30363d] text-blue-600 dark:text-[#58a6ff] shadow-xs'
                      : 'text-slate-500 dark:text-[#8b949e] hover:text-slate-900 dark:hover:text-[#e6edf3]'
                  }`}
                  title="内联行级比对模式"
                >
                  <Rows className="h-3.5 w-3.5" />
                  <span className="hidden sm:inline">内联模式</span>
                </button>
              </div>

              {/* 放弃此项修改按钮 */}
              <Button
                size="sm"
                variant="flat"
                color="danger"
                className="h-7 text-xs font-semibold bg-rose-500/10 hover:bg-rose-500/20 text-rose-600 dark:text-rose-400 border border-rose-500/30 rounded-xl"
                startContent={<RotateCcw className="h-3 w-3" />}
                onPress={() => setShowDiscardConfirm(true)}
              >
                放弃修改
              </Button>

              <button
                type="button"
                onClick={closeDiffModal}
                className="h-8 w-8 rounded-xl flex items-center justify-center hover:bg-slate-200/70 dark:hover:bg-[#21262d] text-slate-400 hover:text-slate-700 dark:hover:text-[#e6edf3] transition-colors cursor-pointer"
                title="关闭对比 (Esc)"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          </ModalHeader>

          {/* Monaco Diff 编辑器核心视窗 */}
          <ModalBody className="flex-1 p-0 overflow-hidden relative bg-white dark:bg-[#0d1117]">
            {/* 顶栏分支标尺 */}
            <div className="text-[0.7rem] font-mono font-semibold py-1.5 px-6 bg-slate-100/90 dark:bg-[#161b22] border-b border-slate-200/80 dark:border-[#30363d] text-slate-500 dark:text-[#8b949e] select-none">
              {isSideBySide ? (
                <div className="grid grid-cols-2">
                  <div className="flex items-center gap-1.5">
                    <span className="inline-block h-2 w-2 rounded-full bg-rose-500/80" />
                    <span>云端基准快照 (GitHub Remote Baseline)</span>
                  </div>
                  <div className="flex items-center gap-1.5 pl-3 border-l border-slate-200 dark:border-[#30363d]">
                    <span className="inline-block h-2 w-2 rounded-full bg-emerald-500" />
                    <span>本地当前修改 (Local Working Tree)</span>
                  </div>
                </div>
              ) : (
                <div className="flex items-center gap-4">
                  <span className="text-slate-400 dark:text-[#8b949e]">内联行级差异对比：</span>
                  <div className="flex items-center gap-1.5">
                    <span className="inline-block h-2 w-2 rounded-full bg-rose-500/80" />
                    <span>红底：云端基准历史行 (已修改/删除)</span>
                  </div>
                  <div className="flex items-center gap-1.5">
                    <span className="inline-block h-2 w-2 rounded-full bg-emerald-500" />
                    <span>绿底：本地最新修改行 (新增/保留)</span>
                  </div>
                </div>
              )}
            </div>

            <div className="absolute inset-x-0 bottom-0 top-[31px]">
              <DiffEditor
                original={originalContent}
                modified={modifiedContent}
                language={monacoLang}
                theme={isDarkMode ? 'snippet-studio-dark' : 'light'}
                beforeMount={(monaco) => registerSnippetStudioTheme(monaco)}
                options={{
                  readOnly: true,
                  originalEditable: false,
                  renderSideBySide: isSideBySide,
                  ignoreTrimWhitespace: false,
                  minimap: { enabled: false },
                  automaticLayout: true,
                  fontSize: 13.5,
                  lineNumbers: 'on',
                  scrollBeyondLastLine: false,
                  wordWrap: 'on',
                  renderOverviewRuler: false,
                  padding: { top: 12, bottom: 12 },
                }}
              />
            </div>
          </ModalBody>
        </ModalContent>
      </Modal>

      {/* 放弃变更二次确认弹窗 */}
      <Modal
        isOpen={showDiscardConfirm}
        onClose={() => setShowDiscardConfirm(false)}
        size="sm"
      >
        <ModalContent>
          <ModalHeader className="text-sm font-bold text-slate-900 dark:text-[#e6edf3]">
            确认放弃本地修改？
          </ModalHeader>
          <ModalBody className="text-xs text-slate-600 dark:text-[#8b949e] py-2">
            放弃后，本地代码将彻底还原至云端基准版本，未提交的改动将无法找回。确定继续吗？
          </ModalBody>
          <ModalFooter className="gap-2">
            <Button size="sm" variant="light" onPress={() => setShowDiscardConfirm(false)}>
              取消
            </Button>
            <Button
              size="sm"
              color="danger"
              isLoading={isLoading}
              onPress={handleDiscard}
            >
              确定放弃
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    </>
  );
}
