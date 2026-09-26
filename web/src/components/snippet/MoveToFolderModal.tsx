/**
 * =========================================================================================
 * 组件名称：代码片段文件夹归类与移动模态框 (MoveToFolderModal.tsx)
 * 业务职责：
 * 1. 严格对标 Android 移动端 MoveToFolderDialog 设计，为 Web 端提供沉浸式代码资产归档与整理；
 * 2. 列出当前仓库内已存在的全部文件夹目录（含根目录），并展示各目录下的片段数量统计；
 * 3. 明确标记当前代码片段的归属目录（高亮微徽章），避免无效重复移动；
 * 4. 提供免跳出、原地新建文件夹输入面板，支持一步完成“新建目录 + 迁移归档”；
 * 5. 全面融合 Linear / HyperOS 磨砂微晶体美学，支持键盘 Esc 退出与回车快速提交。
 * =========================================================================================
 */

import React, { useState, useMemo } from 'react';
import {
  Modal,
  ModalContent,
  Button,
} from '@/components/ui';
import {
  FolderOpen,
  FolderPlus,
  Folder,
  Check,
  Loader2,
  ChevronRight,
  FileCode,
  X,
} from 'lucide-react';
import { useAppStore } from '@/stores/appStore';

export default function MoveToFolderModal() {
  const snippetToMove = useAppStore((s) => s.snippetToMove);
  const closeMoveModal = useAppStore((s) => s.closeMoveModal);
  const moveSnippetToFolder = useAppStore((s) => s.moveSnippetToFolder);
  const snippets = useAppStore((s) => s.snippets);

  // 原地新建文件夹折叠面板状态与输入
  const [isCreatingNew, setIsCreatingNew] = useState(false);
  const [newFolderName, setNewFolderName] = useState('');
  // 操作执行状态
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [targetLoadingFolder, setTargetLoadingFolder] = useState<string | null>(null);

  /** 提取当前仓库内全部已存在的非空文件夹列表（去重并按字典序排列） */
  const existingFolders = useMemo(() => {
    const set = new Set<string>();
    snippets.forEach((s) => {
      const f = s.folderPath?.trim();
      if (f) set.add(f);
    });
    return Array.from(set).sort((a, b) => a.localeCompare(b, 'zh-CN'));
  }, [snippets]);

  /** 统计各文件夹下的片段数量（空字符串代表根目录） */
  const folderCounts = useMemo(() => {
    const counts: Record<string, number> = { '': 0 };
    snippets.forEach((s) => {
      const f = s.folderPath?.trim() || '';
      counts[f] = (counts[f] || 0) + 1;
    });
    return counts;
  }, [snippets]);

  if (!snippetToMove) return null;

  const currentFolder = snippetToMove.folderPath?.trim() || '';

  /** 确认移动到指定目标文件夹 */
  const handleSelectFolder = async (targetFolder: string) => {
    if (targetFolder === currentFolder || isSubmitting) return;

    try {
      setIsSubmitting(true);
      setTargetLoadingFolder(targetFolder);
      await moveSnippetToFolder(snippetToMove, targetFolder);
      closeMoveModal();
    } catch {
      // 错误由 appStore 全局横幅捕获
    } finally {
      setIsSubmitting(false);
      setTargetLoadingFolder(null);
    }
  };

  /** 原地新建文件夹并移动 */
  const handleCreateAndMove = async (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = newFolderName.trim().replace(/^[/\\]+|[/\\]+$/g, '');
    if (!trimmed || isSubmitting) return;

    await handleSelectFolder(trimmed);
  };

  return (
    <Modal
      isOpen={Boolean(snippetToMove)}
      onOpenChange={(open) => {
        if (!open && !isSubmitting) {
          closeMoveModal();
          setIsCreatingNew(false);
          setNewFolderName('');
        }
      }}
      size="md"
    >
      <ModalContent>
        <div className="-m-6 flex flex-col overflow-hidden rounded-2xl border border-slate-200/90 dark:border-[#30363d] bg-white/95 dark:bg-[#161b22]/95 backdrop-blur-xl shadow-2xl">
          {/* 顶部现代化标题栏 */}
          <div className="flex items-center justify-between border-b border-slate-200/70 dark:border-[#30363d] px-6 py-4 select-none bg-gradient-to-r from-slate-50/70 via-white to-slate-50/70 dark:from-[#21262d]/50 dark:via-transparent dark:to-[#21262d]/50">
            <div className="flex items-center gap-3 min-w-0 flex-1">
              <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-blue-500/10 border border-blue-500/25 shadow-xs">
                <FolderOpen className="h-5 w-5 text-blue-600 dark:text-[#58a6ff]" />
              </div>
              <div className="flex flex-col min-w-0 flex-1">
                <h3 className="text-base font-bold text-slate-900 dark:text-[#e6edf3] tracking-tight">
                  移动代码片段至文件夹
                </h3>
                <p className="text-xs text-slate-500 dark:text-[#8b949e] truncate mt-0.5">
                  目标：<span className="font-semibold text-slate-700 dark:text-[#c9d1d9]">{snippetToMove.title}</span>
                </p>
              </div>
            </div>

            <button
              type="button"
              disabled={isSubmitting}
              onClick={closeMoveModal}
              className="p-1.5 rounded-xl text-slate-400 hover:text-slate-700 dark:hover:text-[#e6edf3] hover:bg-slate-100 dark:hover:bg-[#21262d] transition-colors cursor-pointer"
            >
              <X className="h-4 w-4" />
            </button>
          </div>

          <div className="px-6 py-4 flex flex-col gap-3.5 max-h-[60vh] overflow-y-auto">
            {/* 原地新建文件夹快捷胶囊 */}
            <div className="rounded-xl border border-dashed border-slate-300/90 dark:border-[#30363d] bg-slate-50/50 dark:bg-[#0d1117]/60 p-2.5 transition-colors">
              {!isCreatingNew ? (
                <button
                  type="button"
                  onClick={() => setIsCreatingNew(true)}
                  className="w-full flex items-center justify-center gap-1.5 py-1.5 text-xs font-semibold text-blue-600 dark:text-[#58a6ff] hover:text-blue-700 dark:hover:text-[#79c0ff] transition-colors cursor-pointer"
                >
                  <FolderPlus className="h-4 w-4" />
                  <span>新建文件夹并移入</span>
                </button>
              ) : (
                <form onSubmit={handleCreateAndMove} className="flex flex-col gap-2">
                  <div className="flex items-center gap-2">
                    <div className="relative flex-1">
                      <Folder className="absolute left-2.5 top-2.5 h-3.5 w-3.5 text-slate-400" />
                      <input
                        type="text"
                        autoFocus
                        value={newFolderName}
                        onChange={(e) => setNewFolderName(e.target.value)}
                        placeholder="输入新文件夹名称 (如 utils/network)..."
                        className="w-full h-8 pl-8 pr-3 rounded-lg text-xs bg-white dark:bg-[#0d1117] border border-slate-200 dark:border-[#30363d] text-slate-800 dark:text-[#e6edf3] placeholder:text-slate-400 dark:placeholder:text-[#8b949e] outline-none focus:border-blue-500 dark:focus:border-[#58a6ff] focus:ring-1 focus:ring-blue-500/25 transition-all"
                      />
                    </div>
                    <Button
                      size="sm"
                      color="primary"
                      type="submit"
                      isLoading={isSubmitting && targetLoadingFolder === newFolderName.trim()}
                      isDisabled={!newFolderName.trim() || isSubmitting}
                      className="h-8 px-3 text-xs font-semibold rounded-lg bg-blue-600 dark:bg-[#1f6feb] hover:dark:bg-[#388bfd] text-white shadow-xs"
                    >
                      创建并移入
                    </Button>
                    <Button
                      size="sm"
                      variant="light"
                      type="button"
                      onPress={() => {
                        setIsCreatingNew(false);
                        setNewFolderName('');
                      }}
                      className="h-8 px-2 text-xs rounded-lg text-slate-500 dark:text-[#8b949e]"
                    >
                      取消
                    </Button>
                  </div>
                </form>
              )}
            </div>

            {/* 目录列表区域引导 */}
            <div className="flex items-center justify-between text-[0.7rem] font-semibold text-slate-400 dark:text-[#8b949e] uppercase tracking-wider px-1">
              <span>选择目标归属目录</span>
              <span>{existingFolders.length + 1} 个位置</span>
            </div>

            <div className="flex flex-col gap-1.5">
              {/* 1. 根目录（未分类）项 */}
              {(() => {
                const isCurrent = currentFolder === '';
                const isLoadingThis = isSubmitting && targetLoadingFolder === '';
                return (
                  <button
                    type="button"
                    key="__root__"
                    disabled={isCurrent || isSubmitting}
                    onClick={() => handleSelectFolder('')}
                    className={`
                      w-full flex items-center justify-between px-3.5 py-2.5 rounded-xl border text-left transition-all select-none
                      ${
                        isCurrent
                          ? 'bg-blue-50/70 dark:bg-[#1f6feb]/15 border-blue-500/40 dark:border-[#58a6ff]/40 text-blue-700 dark:text-[#58a6ff] font-semibold cursor-default'
                          : 'bg-white dark:bg-[#0d1117]/50 border-slate-200/80 dark:border-[#30363d] hover:border-slate-300 dark:hover:border-[#58a6ff]/40 hover:bg-slate-50 dark:hover:bg-[#21262d] text-slate-700 dark:text-[#e6edf3] cursor-pointer'
                      }
                    `}
                  >
                    <div className="flex items-center gap-2.5 min-w-0 flex-1">
                      <FileCode className={`h-4 w-4 shrink-0 ${isCurrent ? 'text-blue-500 dark:text-[#58a6ff]' : 'text-slate-400'}`} />
                      <div className="flex flex-col min-w-0">
                        <span className="text-xs font-semibold truncate">
                          根目录 <span className="text-slate-400 dark:text-[#8b949e] font-normal font-mono">(未分类)</span>
                        </span>
                      </div>
                    </div>

                    <div className="flex items-center gap-2 shrink-0">
                      <span className="text-[0.68rem] text-slate-400 dark:text-[#8b949e] font-tabular">
                        {folderCounts[''] || 0} 个片段
                      </span>

                      {isLoadingThis ? (
                        <Loader2 className="h-4 w-4 animate-spin text-blue-500" />
                      ) : isCurrent ? (
                        <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[0.65rem] font-semibold bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] border border-blue-500/20">
                          <Check className="h-3 w-3" />
                          当前归属
                        </span>
                      ) : (
                        <ChevronRight className="h-3.5 w-3.5 text-slate-300 dark:text-slate-600" />
                      )}
                    </div>
                  </button>
                );
              })()}

              {/* 2. 现有各子文件夹列表 */}
              {existingFolders.map((folder) => {
                const isCurrent = currentFolder === folder;
                const isLoadingThis = isSubmitting && targetLoadingFolder === folder;
                const count = folderCounts[folder] || 0;

                return (
                  <button
                    type="button"
                    key={folder}
                    disabled={isCurrent || isSubmitting}
                    onClick={() => handleSelectFolder(folder)}
                    className={`
                      w-full flex items-center justify-between px-3.5 py-2.5 rounded-xl border text-left transition-all select-none
                      ${
                        isCurrent
                          ? 'bg-blue-50/70 dark:bg-[#1f6feb]/15 border-blue-500/40 dark:border-[#58a6ff]/40 text-blue-700 dark:text-[#58a6ff] font-semibold cursor-default'
                          : 'bg-white dark:bg-[#0d1117]/50 border-slate-200/80 dark:border-[#30363d] hover:border-slate-300 dark:hover:border-[#58a6ff]/40 hover:bg-slate-50 dark:hover:bg-[#21262d] text-slate-700 dark:text-[#e6edf3] cursor-pointer'
                      }
                    `}
                  >
                    <div className="flex items-center gap-2.5 min-w-0 flex-1">
                      <Folder className={`h-4 w-4 shrink-0 ${isCurrent ? 'text-blue-500 dark:text-[#58a6ff]' : 'text-slate-400'}`} />
                      <div className="flex flex-col min-w-0">
                        <span className="text-xs font-semibold truncate tracking-display">
                          {folder}
                        </span>
                      </div>
                    </div>

                    <div className="flex items-center gap-2 shrink-0">
                      <span className="text-[0.68rem] text-slate-400 dark:text-[#8b949e] font-tabular">
                        {count} 个片段
                      </span>

                      {isLoadingThis ? (
                        <Loader2 className="h-4 w-4 animate-spin text-blue-500" />
                      ) : isCurrent ? (
                        <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded-full text-[0.65rem] font-semibold bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] border border-blue-500/20">
                          <Check className="h-3 w-3" />
                          当前归属
                        </span>
                      ) : (
                        <ChevronRight className="h-3.5 w-3.5 text-slate-300 dark:text-slate-600" />
                      )}
                    </div>
                  </button>
                );
              })}
            </div>
          </div>

          <div className="flex items-center justify-end border-t border-slate-200/70 dark:border-[#30363d] px-6 py-3 bg-slate-50/50 dark:bg-[#0d1117]/80">
            <Button
              size="sm"
              variant="flat"
              isDisabled={isSubmitting}
              onPress={closeMoveModal}
              className="rounded-lg text-xs"
            >
              关闭 (Esc)
            </Button>
          </div>
        </div>
      </ModalContent>
    </Modal>
  );
}

