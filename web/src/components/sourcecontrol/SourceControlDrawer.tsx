/**
 * ============================================================================
 * VSCode 风格源代码管理抽屉面板 (SourceControlDrawer)
 * 核心目标：
 * 1. 深度对标 VSCode Source Control 核心交互，告别“每次保存强行自动同步”的粗暴模式
 * 2. 实时聚合工作区未提交变更 (Modified / Added / Deleted)，支持一键点击呼出行级 Diff 审查
 * 3. 支持自定义填写 Commit Message，支持“提交并推送至 GitHub”与“放弃修改”
 * 4. 晶体玻璃拟态极客设计，完美契合 120Hz 丝滑拖拽与暗黑沉浸质感
 * ============================================================================
 */

import { useState, useMemo } from 'react';
import {
  Button,
  Modal,
  ModalContent,
  ModalHeader,
  ModalBody,
  ModalFooter,
  Tooltip,
} from '@/components/ui';
import {
  GitBranch,
  GitCommit,
  CheckCircle2,
  RotateCcw,
  Eye,
  X,
  RefreshCw,
  Sparkles,
  ChevronRight,
  ChevronDown,
} from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import type { SnippetChange } from '@/utils/changeDetector';

export default function SourceControlDrawer() {
  const isSourceControlOpen = useAppStore((s) => s.isSourceControlOpen);
  const closeSourceControl = useAppStore((s) => s.closeSourceControl);
  const changes = useAppStore((s) => s.changes);
  const isCommitting = useAppStore((s) => s.isCommitting);
  const isLoading = useAppStore((s) => s.isLoading);
  const isAuthenticated = useAppStore((s) => s.isAuthenticated);
  const repoConfig = useAppStore((s) => s.repoConfig);
  const commitAndPushChanges = useAppStore((s) => s.commitAndPushChanges);
  const triggerManualSync = useAppStore((s) => s.triggerManualSync);
  const discardChange = useAppStore((s) => s.discardChange);
  const discardAllChanges = useAppStore((s) => s.discardAllChanges);
  const openDiffModal = useAppStore((s) => s.openDiffModal);
  const syncMode = useAppStore((s) => s.syncMode);
  const setSyncMode = useAppStore((s) => s.setSyncMode);

  // 提交信息状态
  const [commitMessage, setCommitMessage] = useState('');
  const [showDiscardAllConfirm, setShowDiscardAllConfirm] = useState(false);
  const [pendingDiscardChange, setPendingDiscardChange] = useState<SnippetChange | null>(null);

  // 折叠分组状态
  const [collapsedGroups, setCollapsedGroups] = useState<Record<string, boolean>>({});

  const toggleGroup = (groupKey: string) => {
    setCollapsedGroups((prev) => ({ ...prev, [groupKey]: !prev[groupKey] }));
  };

  // 按类型对变更进行分组
  const groupedChanges = useMemo(() => {
    const modified = changes.filter((c) => c.type === 'modified');
    const added = changes.filter((c) => c.type === 'added');
    const deleted = changes.filter((c) => c.type === 'deleted');
    return { modified, added, deleted };
  }, [changes]);

  // 智能建议默认提交信息
  const suggestedMessage = useMemo(() => {
    if (changes.length === 0) return '';
    if (changes.length === 1) {
      const c = changes[0];
      const prefix = c.type === 'added' ? 'feat' : c.type === 'deleted' ? 'chore' : 'fix';
      return `${prefix}(snippet): ${c.title}`;
    }
    return `chore(snippets): update ${changes.length} items`;
  }, [changes]);

  const handleApplySuggestion = () => {
    if (suggestedMessage) setCommitMessage(suggestedMessage);
  };

  // 执行提交并推送
  const handleCommitAndPush = async () => {
    const finalMsg = commitMessage.trim() || suggestedMessage || 'chore: sync snippets via SnippetStudio';
    try {
      await commitAndPushChanges(finalMsg);
      setCommitMessage('');
    } catch { /* 错误由 store 统一捕捉 */ }
  };

  if (!isSourceControlOpen) return null;

  return (
    <>
      {/* 遮罩层 */}
      <div
        className="fixed inset-0 z-40 bg-black/40 backdrop-blur-xs transition-opacity duration-200"
        onClick={closeSourceControl}
      />

      {/* 源码管理侧滑抽屉面板 (对标 VSCode 侧边工作台) */}
      <aside className="fixed inset-y-0 right-0 z-50 w-full sm:w-[440px] md:w-[480px] bg-white dark:bg-[#0d1117] border-l border-slate-200/80 dark:border-[#30363d] shadow-2xl flex flex-col overflow-hidden text-slate-900 dark:text-[#e6edf3] animate-in slide-in-from-right duration-200 select-none">
        {/* 头部标题与控制区 */}
        <div className="flex items-center justify-between px-5 py-4 border-b border-slate-200/80 dark:border-[#30363d] bg-slate-50/70 dark:bg-[#161b22] shrink-0">
          <div className="flex items-center gap-2.5">
            <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-blue-500/10 border border-blue-500/20 text-blue-500">
              <GitBranch className="h-4 w-4" />
            </div>
            <div>
              <div className="flex items-center gap-2">
                <h2 className="text-sm font-bold tracking-tight">源代码管理</h2>
                <span className="text-[0.68rem] px-2 py-0.5 rounded-full font-mono font-bold bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] border border-blue-500/20">
                  {changes.length} 项未提交
                </span>
              </div>
              <p className="text-[0.7rem] text-slate-400 dark:text-[#8b949e] font-mono mt-0.5">
                {repoConfig ? `${repoConfig.owner}/${repoConfig.repo} (${repoConfig.branch || 'main'})` : '本地离线模式'}
              </p>
            </div>
          </div>

          <div className="flex items-center gap-1">
            <Button
              isIconOnly
              size="sm"
              variant="light"
              className="rounded-xl text-slate-400 hover:text-slate-700 dark:hover:text-[#e6edf3]"
              onPress={() => triggerManualSync()}
              isLoading={isLoading}
              title="拉取并对账云端变更"
            >
              <RefreshCw className={`h-4 w-4 ${isLoading ? 'animate-spin' : ''}`} />
            </Button>
            <Button
              isIconOnly
              size="sm"
              variant="light"
              className="rounded-xl text-slate-400 hover:text-slate-700 dark:hover:text-[#e6edf3]"
              onPress={closeSourceControl}
              title="关闭 (Esc)"
            >
              <X className="h-4 w-4" />
            </Button>
          </div>
        </div>

        {/* 同步机制双态分段切换器 (Linear 风格，消灭工程师调试废话) */}
        <div className="px-5 py-2.5 bg-slate-50/90 dark:bg-[#161b22]/70 border-b border-slate-200/60 dark:border-[#21262d] flex items-center justify-between text-xs">
          <div className="flex items-center gap-2">
            <span className="h-2 w-2 rounded-full bg-emerald-500 shadow-xs" />
            <span className="text-slate-600 dark:text-[#8b949e] font-medium text-[0.72rem]">同步策略</span>
          </div>

          <div className="flex items-center rounded-lg bg-slate-200/60 dark:bg-[#21262d] p-0.5 border border-slate-300/40 dark:border-white/5 text-[0.72rem] select-none">
            <button
              type="button"
              onClick={() => setSyncMode('manual')}
              className={`px-2.5 py-1 rounded-md transition-all cursor-pointer font-medium ${
                syncMode === 'manual'
                  ? 'bg-white dark:bg-[#30363d] text-blue-600 dark:text-[#58a6ff] font-bold shadow-xs'
                  : 'text-slate-500 hover:text-slate-900 dark:text-[#8b949e] dark:hover:text-[#e6edf3]'
              }`}
            >
              手动提交 (Git)
            </button>
            <button
              type="button"
              onClick={() => setSyncMode('auto')}
              className={`px-2.5 py-1 rounded-md transition-all cursor-pointer font-medium ${
                syncMode === 'auto'
                  ? 'bg-white dark:bg-[#30363d] text-emerald-600 dark:text-emerald-400 font-bold shadow-xs'
                  : 'text-slate-500 hover:text-slate-900 dark:text-[#8b949e] dark:hover:text-[#e6edf3]'
              }`}
            >
              即时自动漫游
            </button>
          </div>
        </div>

        {/* 提交操作区 (Commit Input Box) */}
        <div className="p-4 border-b border-slate-200/80 dark:border-[#30363d] flex flex-col gap-3 bg-white dark:bg-[#0d1117] shrink-0">
          <div className="relative flex flex-col rounded-xl border border-slate-200/90 dark:border-[#30363d] bg-slate-50/50 dark:bg-[#161b22]/70 focus-within:border-blue-500/80 focus-within:ring-1 focus-within:ring-blue-500/30 transition-all overflow-hidden">
            <textarea
              value={commitMessage}
              onChange={(e) => setCommitMessage(e.target.value)}
              onKeyDown={(e) => {
                if ((e.ctrlKey || e.metaKey) && e.key === 'Enter') {
                  e.preventDefault();
                  if (isAuthenticated && changes.length > 0 && !isCommitting) {
                    handleCommitAndPush();
                  }
                }
              }}
              placeholder="填写提交说明 (Ctrl+Enter 快速提交，留空由 AI 智能生成)..."
              rows={2}
              className="w-full text-xs p-3 bg-transparent outline-none resize-none placeholder:text-slate-400 dark:placeholder:text-[#656d76] text-slate-800 dark:text-[#e6edf3]"
            />
            {/* 底部微操作辅助条 */}
            <div className="px-3 py-1.5 bg-slate-100/60 dark:bg-[#21262d]/50 border-t border-slate-200/50 dark:border-white/5 flex items-center justify-between text-[11px] text-slate-400 select-none">
              <span className="font-mono text-[0.68rem]">
                {commitMessage.length > 0 ? `${commitMessage.length} 字符` : '留空将智能生成标准 Commit'}
              </span>
              {suggestedMessage && !commitMessage && (
                <button
                  type="button"
                  onClick={handleApplySuggestion}
                  className="inline-flex items-center gap-1 text-[0.68rem] px-2 py-0.5 rounded-md bg-blue-500/10 hover:bg-blue-500/20 text-blue-600 dark:text-[#58a6ff] font-semibold cursor-pointer transition-colors"
                  title="采纳建议信息"
                >
                  <Sparkles className="h-3 w-3" />
                  <span>智能填入</span>
                </button>
              )}
            </div>
          </div>

          {/* 主提交按钮 (单行贯通，视觉力量集中，移除大杂烩符号) */}
          <Button
            color="primary"
            size="sm"
            className="w-full font-semibold rounded-xl h-8.5 bg-blue-600 hover:bg-blue-500 dark:bg-[#1f6feb] dark:hover:bg-[#388bfd] text-white shadow-xs transition-all duration-150 flex items-center justify-center gap-2"
            startContent={<GitCommit className="h-3.5 w-3.5" />}
            onPress={handleCommitAndPush}
            isDisabled={!isAuthenticated || changes.length === 0 || isCommitting}
            isLoading={isCommitting}
          >
            {isCommitting ? (
              <span>正在提交并推送...</span>
            ) : (
              <div className="flex items-center gap-2">
                <span>提交并推送到 GitHub</span>
                <span className="text-[10px] font-mono px-1.5 py-0.2 rounded bg-black/15 dark:bg-white/15 opacity-80">
                  Ctrl+Enter
                </span>
              </div>
            )}
          </Button>
        </div>

        {/* 变更清单区域 (Changes Tree List) */}
        <div className="flex-1 overflow-y-auto p-3 space-y-3">
          {!isAuthenticated ? (
            <div className="flex h-72 flex-col items-center justify-center gap-3 text-center px-6 text-slate-400 dark:text-[#8b949e]">
              <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-blue-500/10 text-blue-500">
                <GitBranch className="h-6 w-6 stroke-[2]" />
              </div>
              <div className="space-y-1">
                <p className="text-xs font-bold text-slate-800 dark:text-[#e6edf3]">本地离线优先模式</p>
                <p className="text-[0.72rem] text-slate-400 dark:text-[#8b949e] leading-relaxed max-w-xs">
                  当前工作区运行在本地 IndexedDB 事务库中，代码已安全持久化。连接 GitHub 仓库后即可体验完整的 VSCode 源码管理、行级 Diff 比对与双向漫游同步。
                </p>
              </div>
            </div>
          ) : changes.length === 0 ? (
            <div className="flex h-56 flex-col items-center justify-center gap-3 text-center px-4 text-slate-400 dark:text-[#8b949e]">
              <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-emerald-500/10 text-emerald-500">
                <CheckCircle2 className="h-6 w-6 stroke-[2]" />
              </div>
              <div>
                <p className="text-xs font-semibold text-slate-700 dark:text-[#e6edf3]">工作区已全部同步</p>
                <p className="text-[0.7rem] text-slate-400 dark:text-[#8b949e] mt-0.5">
                  所有代码片段均与 GitHub 远端基准保持一致，无任何待提交变更。
                </p>
              </div>
            </div>
          ) : (
            <>
              {/* 资产变更清单标头与安全隔离的全部放弃入口 */}
              <div className="flex items-center justify-between px-1 pt-0.5 pb-1 text-xs text-slate-500 dark:text-[#8b949e] select-none border-b border-slate-200/50 dark:border-white/5">
                <span className="text-[0.68rem] font-bold uppercase tracking-wider text-slate-500 dark:text-[#8b949e]">
                  变更代码资产 ({changes.length})
                </span>
                {changes.length > 0 && (
                  <Tooltip content="放弃当前所有未提交的本地修改 (不可逆，将弹出二次确认)">
                    <button
                      type="button"
                      onClick={() => setShowDiscardAllConfirm(true)}
                      className="inline-flex items-center gap-1 text-[0.68rem] px-2 py-0.5 rounded-md text-slate-400 hover:text-rose-600 dark:hover:text-rose-400 hover:bg-rose-500/10 transition-colors cursor-pointer"
                    >
                      <RotateCcw className="h-3 w-3" />
                      <span>全部放弃</span>
                    </button>
                  </Tooltip>
                )}
              </div>

              {/* 分组 1：已修改 (Modified) */}
              {groupedChanges.modified.length > 0 && (
                <div className="space-y-1">
                  <button
                    type="button"
                    onClick={() => toggleGroup('modified')}
                    className="w-full flex items-center justify-between px-2.5 py-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-[#161b22] text-xs font-bold text-slate-700 dark:text-[#8b949e] cursor-pointer"
                  >
                    <div className="flex items-center gap-1.5">
                      {collapsedGroups['modified'] ? <ChevronRight className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                      <span className="text-amber-500 font-mono font-bold">M</span>
                      <span>已修改的代码片段</span>
                    </div>
                    <span className="text-[0.68rem] font-mono px-1.5 py-0.2 rounded bg-amber-500/10 text-amber-600 dark:text-amber-400 font-semibold">
                      {groupedChanges.modified.length}
                    </span>
                  </button>

                  {!collapsedGroups['modified'] && (
                    <div className="space-y-1 pl-1">
                      {groupedChanges.modified.map((item) => (
                        <ChangeRowItem
                          key={item.path}
                          change={item}
                          onOpenDiff={() => openDiffModal(item)}
                          onDiscard={() => setPendingDiscardChange(item)}
                        />
                      ))}
                    </div>
                  )}
                </div>
              )}

              {/* 分组 2：新增草稿 (Added) */}
              {groupedChanges.added.length > 0 && (
                <div className="space-y-1">
                  <button
                    type="button"
                    onClick={() => toggleGroup('added')}
                    className="w-full flex items-center justify-between px-2.5 py-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-[#161b22] text-xs font-bold text-slate-700 dark:text-[#8b949e] cursor-pointer"
                  >
                    <div className="flex items-center gap-1.5">
                      {collapsedGroups['added'] ? <ChevronRight className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                      <span className="text-emerald-500 font-mono font-bold">A</span>
                      <span>新增/未跟踪片段</span>
                    </div>
                    <span className="text-[0.68rem] font-mono px-1.5 py-0.2 rounded bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 font-semibold">
                      {groupedChanges.added.length}
                    </span>
                  </button>

                  {!collapsedGroups['added'] && (
                    <div className="space-y-1 pl-1">
                      {groupedChanges.added.map((item) => (
                        <ChangeRowItem
                          key={item.path}
                          change={item}
                          onOpenDiff={() => openDiffModal(item)}
                          onDiscard={() => setPendingDiscardChange(item)}
                        />
                      ))}
                    </div>
                  )}
                </div>
              )}

              {/* 分组 3：已删除 (Deleted) */}
              {groupedChanges.deleted.length > 0 && (
                <div className="space-y-1">
                  <button
                    type="button"
                    onClick={() => toggleGroup('deleted')}
                    className="w-full flex items-center justify-between px-2.5 py-1.5 rounded-lg hover:bg-slate-100 dark:hover:bg-[#161b22] text-xs font-bold text-slate-700 dark:text-[#8b949e] cursor-pointer"
                  >
                    <div className="flex items-center gap-1.5">
                      {collapsedGroups['deleted'] ? <ChevronRight className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                      <span className="text-rose-500 font-mono font-bold">D</span>
                      <span>已删除的片段</span>
                    </div>
                    <span className="text-[0.68rem] font-mono px-1.5 py-0.2 rounded bg-rose-500/10 text-rose-600 dark:text-rose-400 font-semibold">
                      {groupedChanges.deleted.length}
                    </span>
                  </button>

                  {!collapsedGroups['deleted'] && (
                    <div className="space-y-1 pl-1">
                      {groupedChanges.deleted.map((item) => (
                        <ChangeRowItem
                          key={item.path}
                          change={item}
                          onOpenDiff={() => openDiffModal(item)}
                          onDiscard={() => setPendingDiscardChange(item)}
                        />
                      ))}
                    </div>
                  )}
                </div>
              )}
            </>
          )}
        </div>
      </aside>

      {/* 单项放弃变更二次确认弹窗 */}
      <Modal
        isOpen={Boolean(pendingDiscardChange)}
        onClose={() => setPendingDiscardChange(null)}
        size="sm"
      >
        <ModalContent>
          <ModalHeader className="text-sm font-bold text-slate-900 dark:text-[#e6edf3]">
            放弃此片段的本地变更？
          </ModalHeader>
          <ModalBody className="text-xs text-slate-600 dark:text-[#8b949e] py-2">
            确定放弃 <strong>{pendingDiscardChange?.title}</strong> 的本地修改吗？此操作将立即还原为远端基准版本，未提交代码将无法找回。
          </ModalBody>
          <ModalFooter className="gap-2">
            <Button size="sm" variant="light" onPress={() => setPendingDiscardChange(null)}>
              取消
            </Button>
            <Button
              size="sm"
              color="danger"
              isLoading={isLoading}
              onPress={async () => {
                if (pendingDiscardChange) {
                  await discardChange(pendingDiscardChange);
                  setPendingDiscardChange(null);
                }
              }}
            >
              确定放弃
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>

      {/* 全部放弃变更二次确认弹窗 */}
      <Modal
        isOpen={showDiscardAllConfirm}
        onClose={() => setShowDiscardAllConfirm(false)}
        size="sm"
      >
        <ModalContent>
          <ModalHeader className="text-sm font-bold text-slate-900 dark:text-[#e6edf3]">
            全部放弃当前所有本地变更？
          </ModalHeader>
          <ModalBody className="text-xs text-slate-600 dark:text-[#8b949e] py-2">
            当前共有 <strong>{changes.length}</strong> 项未提交修改。全部放弃后，所有修改将被冲刷还原至云端基准状态。确定继续吗？
          </ModalBody>
          <ModalFooter className="gap-2">
            <Button size="sm" variant="light" onPress={() => setShowDiscardAllConfirm(false)}>
              取消
            </Button>
            <Button
              size="sm"
              color="danger"
              isLoading={isLoading}
              onPress={async () => {
                await discardAllChanges();
                setShowDiscardAllConfirm(false);
              }}
            >
              全部放弃
            </Button>
          </ModalFooter>
        </ModalContent>
      </Modal>
    </>
  );
}

/** 单行变更条目组件 (带快捷 Diff 与 Discard 按钮) */
function ChangeRowItem({
  change,
  onOpenDiff,
  onDiscard,
}: {
  change: SnippetChange;
  onOpenDiff: () => void;
  onDiscard: () => void;
}) {
  const badgeColor = {
    modified: 'text-amber-500 bg-amber-500/10 border-amber-500/30',
    added: 'text-emerald-500 bg-emerald-500/10 border-emerald-500/30',
    deleted: 'text-rose-500 bg-rose-500/10 border-rose-500/30',
  }[change.type];

  const badgeLetter = {
    modified: 'M',
    added: 'A',
    deleted: 'D',
  }[change.type];

  return (
    <div
      onClick={onOpenDiff}
      className="group flex items-center justify-between p-2 rounded-xl hover:bg-slate-100/90 dark:hover:bg-[#161b22] border border-transparent hover:border-slate-200/80 dark:hover:border-[#30363d] cursor-pointer transition-all duration-150 select-none"
    >
      <div className="flex items-center gap-2.5 min-w-0 flex-1">
        <span className={`h-5 w-5 rounded-md flex items-center justify-center font-mono text-[0.68rem] font-bold border shrink-0 ${badgeColor}`}>
          {badgeLetter}
        </span>
        <div className="min-w-0 flex-1">
          <p className="text-xs font-semibold text-slate-800 dark:text-[#e6edf3] truncate group-hover:text-blue-500 dark:group-hover:text-[#58a6ff] transition-colors">
            {change.title}
          </p>
          <p className="text-[0.68rem] font-mono text-slate-400 dark:text-[#8b949e] truncate">
            {change.path}
          </p>
        </div>
      </div>

      <div className="flex items-center gap-1.5 shrink-0 ml-2">
        {/* 行级变动增减数 */}
        <span className="text-[0.68rem] font-mono font-medium text-slate-400 dark:text-[#8b949e]">
          {change.addedLines > 0 && <span className="text-emerald-600 dark:text-emerald-400">+{change.addedLines} </span>}
          {change.deletedLines > 0 && <span className="text-rose-600 dark:text-rose-400">-{change.deletedLines}</span>}
        </span>

        {/* 悬浮快捷操作 */}
        <div className="opacity-0 group-hover:opacity-100 flex items-center gap-1 transition-opacity">
          <Tooltip content="审查 Diff 差异 (行级比对)">
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                onOpenDiff();
              }}
              className="p-1 rounded-lg hover:bg-slate-200/80 dark:hover:bg-[#21262d] text-slate-400 hover:text-blue-500 dark:hover:text-[#58a6ff] cursor-pointer"
            >
              <Eye className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
          <Tooltip content="放弃此代码片段修改">
            <button
              type="button"
              onClick={(e) => {
                e.stopPropagation();
                onDiscard();
              }}
              className="p-1 rounded-lg hover:bg-slate-200/80 dark:hover:bg-[#21262d] text-slate-400 hover:text-rose-500 cursor-pointer"
            >
              <RotateCcw className="h-3.5 w-3.5" />
            </button>
          </Tooltip>
        </div>
      </div>
    </div>
  );
}
