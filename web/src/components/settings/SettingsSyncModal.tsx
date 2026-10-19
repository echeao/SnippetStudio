/**
 * ========================================
 * 设置与数据同步中心 (SettingsSyncModal)
 * 现代桌面级 UI/UX 重构版：
 * 1. 视觉层级修正：高对比度主 CTA 按钮，消灭淡蓝幽灵态与层级倒置
 * 2. 文案去黑话：通俗易懂的产品化语言替代底层架构大词
 * 3. 布局与微排版：完全消灭文本截断，Bento 卡片高度与按钮水平严格对齐
 * 4. 编辑器偏好扩展：支持 Minimap、Tab 缩进、自动折行与字号联动调节
 * 5. 产品级关于模块：保留端到端安全理念，补充快捷键与开源仓库链接
 * ========================================
 */

import React, { useState } from 'react';
import {
  Modal, ModalContent,
  Button, Input,
} from '@/components/ui';
import {
  Cloud, HardDrive, Sliders, RefreshCw, CheckCircle2,
  FolderOpen, Download, LogOut, Eye, EyeOff,
  AlertCircle, ShieldCheck, X, Check, GitBranch,
  ChevronDown, ChevronUp, Lock, Terminal,
  ExternalLink, Keyboard, Key, Trash2, Zap, Pencil,
  Copy,
} from 'lucide-react';
import {
  CODE_FONTS,
  STORAGE_KEY_FONT_FAMILY,
  STORAGE_KEY_FONT_LIGATURES,
  applyCodeFontToDocument,
} from '@/types/font';

/** 规范 GitHub 官方品牌矢量图标 */
function GithubIcon({ className = 'h-3.5 w-3.5' }: { className?: string }) {
  return (
    <svg className={className} viewBox="0 0 24 24" fill="currentColor">
      <path
        fillRule="evenodd"
        clipRule="evenodd"
        d="M12 2C6.477 2 2 6.484 2 12.017c0 4.425 2.865 8.18 6.839 9.504.5.092.682-.217.682-.483 0-.237-.008-.868-.013-1.703-2.782.605-3.369-1.343-3.369-1.343-.454-1.158-1.11-1.466-1.11-1.466-.908-.62.069-.608.069-.608 1.003.07 1.53 1.032 1.53 1.032.892 1.53 2.341 1.088 2.91.832.092-.647.35-1.088.636-1.338-2.22-.253-4.555-1.113-4.555-4.951 0-1.093.39-1.988 1.029-2.688-.103-.253-.446-1.272.098-2.65 0 0 .84-.27 2.75 1.026A9.564 9.564 0 0112 6.844c.85.004 1.705.115 2.504.337 1.909-1.296 2.747-1.027 2.747-1.027.546 1.379.202 2.398.1 2.651.64.7 1.028 1.595 1.028 2.688 0 3.848-2.339 4.695-4.566 4.943.359.309.678.92.678 1.855 0 1.338-.012 2.419-.012 2.747 0 .268.18.58.688.482A10.019 10.019 0 0022 12.017C22 6.484 17.522 2 12 2z"
      />
    </svg>
  );
}
import { useAppStore } from '@/stores/appStore';
import {
  isFileSystemAccessSupported, pickLocalDirectory,
  exportAllToLocalVault, exportAllNative, downloadSnippetsAsZip,
  downloadSnippetsBackupJson,
} from '@/utils/localVault';
import { syncQueueEngine } from '@/utils/syncQueue';
import type { MutationTask } from '@/utils/idb';
import type { RepoConfig } from '@/types/snippet';

type TabKey = 'git' | 'vault' | 'preferences';

export default function SettingsSyncModal() {
  const isSettingsModalOpen = useAppStore((s) => s.isSettingsModalOpen);
  const closeSettingsModal = useAppStore((s) => s.closeSettingsModal);
  const repoConfig = useAppStore((s) => s.repoConfig);
  const username = useAppStore((s) => s.username);
  const avatarUrl = useAppStore((s) => s.avatarUrl);
  const snippets = useAppStore((s) => s.snippets);
  const lastSyncTime = useAppStore((s) => s.lastSyncTime);
  const isNativeVault = useAppStore((s) => s.isNativeVault);
  const nativeVaultPath = useAppStore((s) => s.nativeVaultPath);
  const pickNativeVaultFolder = useAppStore((s) => s.pickNativeVaultFolder);
  const setNativeVaultPath = useAppStore((s) => s.setNativeVaultPath);
  const localVaultFolderName = useAppStore((s) => s.localVaultFolderName);
  const localVaultHandle = useAppStore((s) => s.localVaultHandle);
  const isAutoLocalVaultEnabled = useAppStore((s) => s.isAutoLocalVaultEnabled);
  const vaultStatus = useAppStore((s) => s.vaultStatus);
  const requestVaultPermission = useAppStore((s) => s.requestVaultPermission);

  const isAuthenticated = useAppStore((s) => s.isAuthenticated);
  const login = useAppStore((s) => s.login);
  const triggerManualSync = useAppStore((s) => s.triggerManualSync);
  const syncStatus = useAppStore((s) => s.syncStatus);
  const pendingMutationCount = useAppStore((s) => s.pendingMutationCount);
  const updateRepoConfig = useAppStore((s) => s.updateRepoConfig);
  const setLocalVault = useAppStore((s) => s.setLocalVault);
  const unlinkLocalVault = useAppStore((s) => s.unlinkLocalVault);
  const toggleAutoLocalVault = useAppStore((s) => s.toggleAutoLocalVault);
  const logout = useAppStore((s) => s.logout);
  const syncMode = useAppStore((s) => s.syncMode);
  const setSyncMode = useAppStore((s) => s.setSyncMode);
  const changes = useAppStore((s) => s.changes);
  const openSourceControl = useAppStore((s) => s.openSourceControl);

  // ── 远端感知状态与动作 ──
  const remoteCheckStatus = useAppStore((s) => s.remoteCheckStatus);
  const hasRemoteUpdate = useAppStore((s) => s.hasRemoteUpdate);
  const latestRemoteCommit = useAppStore((s) => s.latestRemoteCommit);
  const checkRemoteUpdates = useAppStore((s) => s.checkRemoteUpdates);
  const pullRemoteUpdates = useAppStore((s) => s.pullRemoteUpdates);
  const [isPullingRemote, setIsPullingRemote] = useState(false);

  // ── Tab 导航与同步状态 ──
  const [activeTab, setActiveTab] = useState<TabKey>('git');
  const [isSyncing, setIsSyncing] = useState(false);
  const [syncSuccessMsg, setSyncSuccessMsg] = useState<string | null>(null);
  const [isExportingVault, setIsExportingVault] = useState(false);
  const [vaultNotice, setVaultNotice] = useState<string | null>(null);

  // ── 本地原生微核路径手动编辑状态 ──
  const [isEditingNativePath, setIsEditingNativePath] = useState(false);
  const [customNativePathInput, setCustomNativePathInput] = useState('');
  const [isSavingCustomPath, setIsSavingCustomPath] = useState(false);

  // ── 失败任务精细化诊断列表 ──
  const [failedTasks, setFailedTasks] = useState<MutationTask[]>([]);
  const [isFailedTasksExpanded, setIsFailedTasksExpanded] = useState(false);

  React.useEffect(() => {
    if (isSettingsModalOpen) {
      syncQueueEngine.getFailedTaskDetails().then(setFailedTasks).catch(() => setFailedTasks([]));
    }
  }, [isSettingsModalOpen, syncStatus, pendingMutationCount]);

  const handleRetryFailedTasks = async () => {
    try {
      await syncQueueEngine.retryFailedMutations();
      const list = await syncQueueEngine.getFailedTaskDetails();
      setFailedTasks(list);
    } catch (e) {
      console.error('重试异常:', e);
    }
  };

  const handleClearFailedTasks = async () => {
    try {
      await syncQueueEngine.clearFailedMutations();
      setFailedTasks([]);
    } catch (e) {
      console.error('清理异常任务失败:', e);
    }
  };

  // ── 初次绑定 GitHub 仓库表单状态（未连接模式） ──
  const [connectToken, setConnectToken] = useState('');
  const [connectOwner, setConnectOwner] = useState('');
  const [connectRepo, setConnectRepo] = useState('snippet-studio-vault');
  const [connectBranch, setConnectBranch] = useState('main');
  const [isConnecting, setIsConnecting] = useState(false);
  const [connectError, setConnectError] = useState<string | null>(null);
  const [showTokenHelp, setShowTokenHelp] = useState(false);

  // ── Git 配置表单与高级修改抽屉状态（已连接模式） ──
  const [isCredentialsOpen, setIsCredentialsOpen] = useState(false);
  const [branchInput, setBranchInput] = useState(repoConfig?.branch || 'main');
  const [tokenInput, setTokenInput] = useState(repoConfig?.token || '');
  const [isTokenVisible, setIsTokenVisible] = useState(false);
  const [isUpdatingConfig, setIsUpdatingConfig] = useState(false);
  const [configError, setConfigError] = useState<string | null>(null);
  const [configSuccess, setConfigSuccess] = useState(false);
  const [isConfirmingLogout, setIsConfirmingLogout] = useState(false);

  // ── 已配置凭据看板查看与复制状态（本地运行专属直观查验） ──
  const [isConfigTokenRevealed, setIsConfigTokenRevealed] = useState(true);
  const [copiedField, setCopiedField] = useState<'token' | 'repoUrl' | null>(null);

  /** 复制指定文本到剪贴板并附带防抖反馈 */
  const handleCopyText = async (text: string, field: 'token' | 'repoUrl') => {
    if (!text) return;
    try {
      if (navigator.clipboard && navigator.clipboard.writeText) {
        await navigator.clipboard.writeText(text);
      } else {
        const textArea = document.createElement('textarea');
        textArea.value = text;
        textArea.style.position = 'fixed';
        textArea.style.left = '-9999px';
        document.body.appendChild(textArea);
        textArea.focus();
        textArea.select();
        document.execCommand('copy');
        document.body.removeChild(textArea);
      }
      setCopiedField(field);
      setTimeout(() => setCopiedField(null), 2000);
    } catch (err) {
      console.error('复制失败:', err);
    }
  };

  // ── 监听 store 中的 repoConfig 变化，确保弹窗打开或异步鉴权完成时表单与展示实时同步 ──
  React.useEffect(() => {
    if (repoConfig) {
      const targetBranch = repoConfig.branch || 'main';
      const targetToken = repoConfig.token || '';
      setBranchInput((prev) => (prev !== targetBranch ? targetBranch : prev));
      setTokenInput((prev) => (prev !== targetToken ? targetToken : prev));
    }
  }, [repoConfig, isSettingsModalOpen]);

  // ── 真实编辑器偏好设置（持久化至 localStorage） ──
  const [editorMinimap, setEditorMinimap] = useState<boolean>(() => {
    try {
      return localStorage.getItem('snippet-studio-editor-minimap') === 'true';
    } catch {
      return false;
    }
  });

  const [editorTabSize, setEditorTabSize] = useState<number>(() => {
    try {
      const val = localStorage.getItem('snippet-studio-editor-tabsize');
      return val ? Number(val) : 2;
    } catch {
      return 2;
    }
  });

  const [editorWordWrap, setEditorWordWrap] = useState<'on' | 'off'>(() => {
    try {
      return (localStorage.getItem('snippet-studio-editor-wordwrap') as 'on' | 'off') || 'on';
    } catch {
      return 'on';
    }
  });

  const [editorFontSize, setEditorFontSize] = useState<number>(() => {
    try {
      const val = localStorage.getItem('snippet-studio-editor-font-size');
      return val ? Number(val) : 14;
    } catch {
      return 14;
    }
  });

  const handleMinimapToggle = () => {
    const next = !editorMinimap;
    setEditorMinimap(next);
    try {
      localStorage.setItem('snippet-studio-editor-minimap', String(next));
      window.dispatchEvent(new Event('snippet-studio-editor-prefs-changed'));
    } catch { /* 忽略异常 */ }
  };

  const handleTabSizeChange = (size: number) => {
    setEditorTabSize(size);
    try {
      localStorage.setItem('snippet-studio-editor-tabsize', String(size));
      window.dispatchEvent(new Event('snippet-studio-editor-prefs-changed'));
    } catch { /* 忽略异常 */ }
  };

  const handleWordWrapToggle = () => {
    const next = editorWordWrap === 'on' ? 'off' : 'on';
    setEditorWordWrap(next);
    try {
      localStorage.setItem('snippet-studio-editor-wordwrap', next);
      window.dispatchEvent(new Event('snippet-studio-editor-prefs-changed'));
    } catch { /* 忽略异常 */ }
  };

  const handleFontSizeChange = (size: number) => {
    setEditorFontSize(size);
    try {
      localStorage.setItem('snippet-studio-editor-font-size', String(size));
      window.dispatchEvent(new Event('snippet-studio-editor-prefs-changed'));
    } catch { /* 忽略异常 */ }
  };

  // ── 代码字体家族与连字偏好（对标手机端 CodeFontType） ──
  const [editorFontFamily, setEditorFontFamily] = useState<string>(() => {
    try {
      return localStorage.getItem(STORAGE_KEY_FONT_FAMILY) || 'JETBRAINS_MONO';
    } catch {
      return 'JETBRAINS_MONO';
    }
  });

  const [editorFontLigatures, setEditorFontLigatures] = useState<boolean>(() => {
    try {
      return localStorage.getItem(STORAGE_KEY_FONT_LIGATURES) !== 'false';
    } catch {
      return true;
    }
  });

  const handleFontFamilyChange = (id: string) => {
    setEditorFontFamily(id);
    try {
      localStorage.setItem(STORAGE_KEY_FONT_FAMILY, id);
      applyCodeFontToDocument(id);
      window.dispatchEvent(new Event('snippet-studio-editor-prefs-changed'));
    } catch { /* 忽略异常 */ }
  };

  const handleFontLigaturesToggle = () => {
    const next = !editorFontLigatures;
    setEditorFontLigatures(next);
    try {
      localStorage.setItem(STORAGE_KEY_FONT_LIGATURES, String(next));
      window.dispatchEvent(new Event('snippet-studio-editor-prefs-changed'));
    } catch { /* 忽略异常 */ }
  };

  /** 格式化最后同步时间 */
  const formatLastSync = (ts: number | null) => {
    if (!ts) return '尚未同步';
    const diff = Date.now() - ts;
    const minutes = Math.floor(diff / 60000);
    if (minutes < 1) return '刚刚';
    if (minutes < 60) return `${minutes} 分钟前`;
    const hours = Math.floor(minutes / 3600000);
    if (hours < 24) return `${hours} 小时前`;
    return new Date(ts).toLocaleString('zh-CN', {
      month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit',
    });
  };

  /** 处理立即与云端双向同步（先推送本地积压队列，再拉取远端最新） */
  const handleSyncCloud = async () => {
    setIsSyncing(true);
    setSyncSuccessMsg(null);
    try {
      await triggerManualSync();
      setSyncSuccessMsg('双向同步完成，已更新至最新状态');
      setTimeout(() => setSyncSuccessMsg(null), 3000);
    } catch {
      // 错误由 store 统一捕获展示
    } finally {
      setIsSyncing(false);
    }
  };

  /** 处理连接并验证 GitHub 仓库 */
  const handleConnectRepo = async () => {
    if (!connectToken.trim()) {
      setConnectError('请输入 GitHub Personal Access Token (PAT)');
      return;
    }
    if (!connectOwner.trim()) {
      setConnectError('请输入 GitHub 仓库所有者（用户名或组织名）');
      return;
    }
    if (!connectRepo.trim()) {
      setConnectError('请输入目标存储仓库名称');
      return;
    }

    setIsConnecting(true);
    setConnectError(null);
    try {
      await login(
        connectToken.trim(),
        connectOwner.trim(),
        connectRepo.trim(),
        connectBranch.trim() || 'main'
      );
      setBranchInput(connectBranch.trim() || 'main');
      setTokenInput(connectToken.trim());
      setSyncSuccessMsg('GitHub 仓库连接成功，已开启双向云端同步！');
      setTimeout(() => setSyncSuccessMsg(null), 3000);
    } catch (e: unknown) {
      setConnectError(e instanceof Error ? e.message : '连接 GitHub 失败，请检查 Token 权限与仓库名称');
    } finally {
      setIsConnecting(false);
    }
  };

  /** 处理更新 Git 配置（如切换分支或更新 Token） */
  const handleSaveGitConfig = async () => {
    if (!repoConfig) return;
    setIsUpdatingConfig(true);
    setConfigError(null);
    setConfigSuccess(false);

    try {
      const updated: RepoConfig = {
        ...repoConfig,
        branch: branchInput.trim() || 'main',
        token: tokenInput.trim() || repoConfig.token,
      };
      await updateRepoConfig(updated);
      setConfigSuccess(true);
      setTimeout(() => {
        setConfigSuccess(false);
        setIsCredentialsOpen(false); // 保存成功后平滑收起抽屉
      }, 1500);
    } catch (e: unknown) {
      setConfigError(e instanceof Error ? e.message : '更新配置失败');
    } finally {
      setIsUpdatingConfig(false);
    }
  };

  /** 挂载或切换本地物理代码文件夹 */
  const handleMountDirectory = async () => {
    if (isNativeVault) {
      try {
        const ok = await pickNativeVaultFolder();
        if (ok) {
          setVaultNotice('🎉 已成功关联至新的本地原生代码文件夹');
          setTimeout(() => setVaultNotice(null), 3500);
        }
      } catch (e: unknown) {
        setVaultNotice(`选择文件夹失败: ${e instanceof Error ? e.message : '未知错误'}`);
      }
      return;
    }

    try {
      const handle = await pickLocalDirectory();
      setLocalVault(handle, handle.name);
      setVaultNotice(`成功关联本地文件夹：${handle.name}`);
      setTimeout(() => setVaultNotice(null), 3500);
    } catch (e: unknown) {
      if (e instanceof Error && e.name !== 'AbortError') {
        setVaultNotice(`关联失败: ${e.message}`);
      }
    }
  };

  /** 开启手动输入原生微核物理路径模式 */
  const handleStartEditNativePath = () => {
    setCustomNativePathInput(nativeVaultPath || '');
    setIsEditingNativePath(true);
  };

  /** 保存手动输入的本地物理路径 */
  const handleSaveCustomNativePath = async () => {
    const trimmed = customNativePathInput.trim();
    if (!trimmed) {
      setVaultNotice('⚠️ 路径不能为空');
      return;
    }
    setIsSavingCustomPath(true);
    try {
      const ok = await setNativeVaultPath(trimmed);
      if (ok) {
        setIsEditingNativePath(false);
        setVaultNotice('🎉 已成功配置本地代码库落盘路径');
        setTimeout(() => setVaultNotice(null), 3500);
      } else {
        setVaultNotice('⚠️ 配置路径失败，请检查路径格式');
      }
    } catch (e: unknown) {
      setVaultNotice(`保存路径异常: ${e instanceof Error ? e.message : '未知错误'}`);
    } finally {
      setIsSavingCustomPath(false);
    }
  };

  /** 一键将全部代码落盘至物理文件夹（支持原生微核免授权极速落盘与 W3C 智能自愈） */
  const handleExportToVault = async () => {
    setIsExportingVault(true);
    setVaultNotice(null);

    // ⚡ 1. 若处于原生桌面微核直连模式：无需任何权限弹窗，直接毫秒级极速落盘
    if (isNativeVault) {
      try {
        const res = await exportAllNative(snippets);
        const targetName = localVaultFolderName || nativeVaultPath || 'snippets';
        if (res.failedCount === 0) {
          setVaultNotice(`⚡ 原生极速落盘成功：全部 ${res.successCount} 个代码片段已瞬时保存到「${targetName}」`);
        } else {
          setVaultNotice(`⚠️ 写入完成：成功 ${res.successCount} 个，${res.failedCount} 个失败（${res.firstError || '请检查权限'}）`);
        }
        setTimeout(() => setVaultNotice(null), 5000);
      } catch (e: unknown) {
        setVaultNotice(`原生极速写入异常: ${e instanceof Error ? e.message : '未知错误'}`);
      } finally {
        setIsExportingVault(false);
      }
      return;
    }

    // 🛡️ 2. 纯 Web 环境：走原有的 W3C File System Access 句柄
    let handle = localVaultHandle;

    // 智能自愈：若当前句柄为空，自动唤起文件夹授权
    if (!handle) {
      try {
        handle = await pickLocalDirectory();
        setLocalVault(handle, handle.name);
      } catch (e: unknown) {
        setIsExportingVault(false);
        if (e instanceof Error && e.name === 'AbortError') return;
        setVaultNotice(`授权访问文件夹失败: ${e instanceof Error ? e.message : '未知错误'}`);
        return;
      }
    } else if (vaultStatus === 'need_permission') {
      const granted = await requestVaultPermission();
      if (!granted) {
        setIsExportingVault(false);
        setVaultNotice('未激活文件夹读写授权，已取消写入');
        return;
      }
    }

    if (!handle) {
      setIsExportingVault(false);
      return;
    }

    try {
      const res = await exportAllToLocalVault(handle, snippets);
      const targetName = localVaultFolderName || handle.name;
      if (res.failedCount === 0) {
        setVaultNotice(`🎉 成功将全部 ${res.successCount} 个代码片段同步写入本地目录「${targetName}」`);
      } else {
        setVaultNotice(`⚠️ 写入完成：成功 ${res.successCount} 个，${res.failedCount} 个失败（${res.firstError || '请检查权限'}）`);
      }
      setTimeout(() => setVaultNotice(null), 5000);
    } catch (e: unknown) {
      setVaultNotice(`同步写入异常: ${e instanceof Error ? e.message : '未知错误'}`);
    } finally {
      setIsExportingVault(false);
    }
  };

  const fsSupported = isFileSystemAccessSupported();

  return (
    <Modal
      isOpen={isSettingsModalOpen}
      onOpenChange={closeSettingsModal}
      size="2xl"
      className="p-0 overflow-hidden border border-slate-200/80 dark:border-[#30363d] bg-white dark:bg-[#161b22] shadow-2xl"
    >
      <ModalContent className="flex flex-col w-full">
        {/* ── 顶部标题栏 ── */}
        <div className="flex items-center justify-between border-b border-slate-200/70 dark:border-[#30363d] px-6 py-4 select-none bg-gradient-to-r from-slate-50/80 via-white to-slate-50/80 dark:from-[#21262d]/50 dark:via-transparent dark:to-[#21262d]/50">
          <div className="flex items-center gap-3">
            <div className="flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] ring-1 ring-blue-500/20">
              <Sliders className="h-4.5 w-4.5" />
            </div>
            <div>
              <h2 className="text-sm font-bold text-slate-900 dark:text-[#e6edf3] tracking-tight">
                设置与数据同步
              </h2>
              <p className="text-xs text-slate-500 dark:text-[#8b949e] mt-0.5 leading-normal">
                管理 GitHub 远端同步、本地文件关联与代码编辑器偏好
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={closeSettingsModal}
            className="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100 dark:hover:text-slate-200 dark:hover:bg-white/10 transition-colors cursor-pointer"
            aria-label="关闭"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        {/* ── 顶栏 Tab 切换器：满宽三等分 Segmented Control ── */}
        <div className="px-6 py-2.5 border-b border-slate-200/60 dark:border-white/8 bg-slate-50/50 dark:bg-white/[0.015] select-none">
          <div className="grid grid-cols-3 w-full p-1 rounded-xl bg-slate-200/60 dark:bg-white/[0.06] gap-1">
            <button
              type="button"
              onClick={() => setActiveTab('git')}
              className={`flex items-center justify-center gap-2 px-3 py-1.5 text-xs font-semibold rounded-lg transition-all cursor-pointer ${
                activeTab === 'git'
                  ? 'bg-white text-blue-600 shadow-xs dark:bg-blue-600 dark:text-white'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              <Cloud className="h-3.5 w-3.5 shrink-0" />
              <span>GitHub 同步</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveTab('vault')}
              className={`flex items-center justify-center gap-2 px-3 py-1.5 text-xs font-semibold rounded-lg transition-all cursor-pointer ${
                activeTab === 'vault'
                  ? 'bg-white text-blue-600 shadow-xs dark:bg-blue-600 dark:text-white'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              <HardDrive className="h-3.5 w-3.5 shrink-0" />
              <span>本地工作区</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveTab('preferences')}
              className={`flex items-center justify-center gap-2 px-3 py-1.5 text-xs font-semibold rounded-lg transition-all cursor-pointer ${
                activeTab === 'preferences'
                  ? 'bg-white text-blue-600 shadow-xs dark:bg-blue-600 dark:text-white'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white'
              }`}
            >
              <Terminal className="h-3.5 w-3.5 shrink-0" />
              <span>编辑器与关于</span>
            </button>
          </div>
        </div>

        {/* ── 主体面板恒定黄金高度视窗（稳定外壳，0 跳跃，完全填满宽度） ── */}
        <div className="p-6 h-[500px] overflow-y-auto space-y-4">
            {/* ════════ Tab 1: GitHub 同步 ════════ */}
            {activeTab === 'git' && (
              <div className="space-y-4">
                {!isAuthenticated || !repoConfig ? (
                  /* ── 未连接状态：引导录入与绑定 GitHub 仓库 ── */
                  <div className="space-y-4">
                    {/* 轻量状态提示条 */}
                    <div className="flex items-center gap-3 rounded-xl border border-slate-200/80 dark:border-white/8 bg-slate-50/80 dark:bg-white/[0.02] px-4 py-3">
                      <div className="h-2 w-2 rounded-full bg-amber-500 shrink-0" />
                      <p className="setting-desc text-slate-600 dark:text-slate-300">
                        当前处于<strong className="text-slate-900 dark:text-white font-medium">本地离线模式</strong>，代码片段仅保存在当前浏览器中。绑定 GitHub 仓库后即可与手机端保持双向自动同步与版本备份。
                      </p>
                    </div>

                    {/* 凭据与仓库配置卡片 */}
                    <div className="rounded-2xl border border-slate-200/80 dark:border-[#30363d] bg-white dark:bg-[#0d1117]/60 p-5 space-y-4">
                      <div className="flex items-center justify-between border-b border-slate-100 dark:border-[#21262d] pb-3">
                        <div className="flex items-center gap-2">
                          <Lock className="h-4 w-4 text-blue-500" />
                          <h4 className="text-xs font-bold text-slate-800 dark:text-slate-200">
                            GitHub 鉴权与目标仓库配置
                          </h4>
                        </div>
                        <button
                          type="button"
                          onClick={() => setShowTokenHelp(!showTokenHelp)}
                          className="text-xs text-blue-500 hover:text-blue-600 dark:hover:text-blue-400 font-medium cursor-pointer"
                        >
                          {showTokenHelp ? '收起帮助' : '如何获取 Token？'}
                        </button>
                      </div>

                      {showTokenHelp && (
                        <div className="rounded-xl bg-slate-50 dark:bg-white/[0.03] p-3.5 text-xs text-slate-600 dark:text-slate-300 space-y-1.5 border border-slate-200/60 dark:border-white/6 animate-fade-in">
                          <p className="font-semibold text-slate-900 dark:text-white">获取个人访问令牌 (PAT) 指南：</p>
                          <ol className="list-decimal pl-4 space-y-1.5 setting-desc text-slate-500 dark:text-slate-400">
                            <li>登录 GitHub 网页 → 点击右上角头像 → Settings</li>
                            <li>左下侧进入 Developer Settings → Personal access tokens → Tokens (classic)</li>
                            <li>点击 Generate new token，务必勾选核心的 <code className="bg-slate-200/80 dark:bg-white/10 px-1 rounded text-blue-500 font-mono">repo</code> 权限范围（或 Fine-grained PAT 中的 Contents 读写权限）</li>
                            <li>生成后复制以 <code className="font-mono text-emerald-500">ghp_</code> 开头的 Token 粘贴至下方输入框</li>
                            <li><strong>双端互通须知</strong>：若同时使用 Android 手机端，请在手机端「Git 同步」界面将目标类型切换为「GitHub 仓库」，并使用相同的仓库名与分支。</li>
                          </ol>
                        </div>
                      )}

                      <div className="space-y-3.5">
                        <Input
                          size="sm"
                          label="Personal Access Token (PAT)"
                          placeholder="ghp_xxxxxxxxxxxxxxxx"
                          type={isTokenVisible ? 'text' : 'password'}
                          value={connectToken}
                          onValueChange={(v) => { setConnectToken(v); setConnectError(null); }}
                          description="凭证仅保存在浏览器本地沙箱，绝不上报任何第三方服务器"
                          isRequired
                          endContent={
                            <button
                              type="button"
                              onClick={() => setIsTokenVisible(!isTokenVisible)}
                              className="p-1 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 cursor-pointer"
                              aria-label={isTokenVisible ? '隐藏密码' : '显示密码'}
                            >
                              {isTokenVisible ? <EyeOff className="h-3.5 w-3.5" /> : <Eye className="h-3.5 w-3.5" />}
                            </button>
                          }
                        />

                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                          <Input
                            size="sm"
                            label="用户名 / 组织 (Owner)"
                            placeholder="你的 GitHub 用户名"
                            value={connectOwner}
                            onValueChange={(v) => { setConnectOwner(v); setConnectError(null); }}
                            startContent={<span className="text-[0.72rem] text-slate-400">github.com/</span>}
                            isRequired
                          />

                          <Input
                            size="sm"
                            label="仓库名称 (Repository)"
                            placeholder="如 snippet-studio-vault"
                            value={connectRepo}
                            onValueChange={(v) => { setConnectRepo(v); setConnectError(null); }}
                            isRequired
                          />
                        </div>

                        <Input
                          size="sm"
                          label="同步分支 (Branch)"
                          placeholder="main"
                          value={connectBranch}
                          onValueChange={setConnectBranch}
                          startContent={<GitBranch className="h-3.5 w-3.5 text-slate-400" />}
                        />
                      </div>

                      {connectError && (
                        <div className="flex items-center gap-2 text-xs text-rose-500 bg-rose-500/10 p-3 rounded-xl border border-rose-500/20">
                          <AlertCircle className="h-4 w-4 shrink-0" />
                          <span>{connectError}</span>
                        </div>
                      )}

                      <div className="flex justify-end pt-2">
                        {/* 强化后的主 CTA 按钮，层级分明 */}
                        <Button
                          size="md"
                          variant="primary"
                          color="primary"
                          onPress={handleConnectRepo}
                          isLoading={isConnecting}
                          isDisabled={isConnecting || !connectToken.trim() || !connectOwner.trim() || !connectRepo.trim()}
                          className="rounded-xl font-bold bg-blue-600 hover:bg-blue-700 text-white shadow-md shadow-blue-500/25 px-6 cursor-pointer"
                          startContent={!isConnecting && <Cloud className="h-4 w-4" />}
                        >
                          {isConnecting ? '正在校验并连接 GitHub...' : '立即验证并连接仓库'}
                        </Button>
                      </div>
                    </div>
                  </div>
                ) : (
                  /* ── 已连接状态：仓库卡片 + 快捷同步 + 配置抽屉 + 退出 ── */
                  <>
                    <div className="relative overflow-hidden rounded-2xl border border-slate-200/80 bg-gradient-to-b from-slate-50/80 to-white dark:from-white/[0.04] dark:to-transparent dark:border-white/8 p-5 shadow-xs">
                      <div className="flex items-start justify-between gap-4">
                        <div className="flex items-center gap-3.5">
                          <div className="relative">
                            {avatarUrl ? (
                              <img
                                src={avatarUrl}
                                alt={username}
                                className="h-11 w-11 rounded-2xl object-cover ring-2 ring-blue-500/30"
                              />
                            ) : (
                              <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-blue-500/10 text-blue-600 dark:text-blue-400">
                                <Cloud className="h-5 w-5" />
                              </div>
                            )}
                            <span className="absolute -bottom-0.5 -right-0.5 flex h-3 w-3">
                              <span className="relative inline-flex rounded-full h-3 w-3 bg-emerald-500 border-2 border-white dark:border-slate-900" />
                            </span>
                          </div>

                          <div>
                            <div className="flex items-center gap-2">
                              <span className="font-mono text-sm font-bold text-slate-900 dark:text-slate-100 tracking-tight">
                                {repoConfig?.owner} / {repoConfig?.repo}
                              </span>
                              <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/10 px-2 py-0.5 text-[0.65rem] font-bold text-emerald-600 dark:text-emerald-400 border border-emerald-500/20">
                                已连接
                              </span>
                              {repoConfig && (
                                <a
                                  href={`https://github.com/${repoConfig.owner}/${repoConfig.repo}`}
                                  target="_blank"
                                  rel="noopener noreferrer"
                                  className="text-slate-400 hover:text-blue-500 dark:hover:text-blue-400 transition-colors p-0.5"
                                  title="在 GitHub 中打开目标仓库页面"
                                >
                                  <ExternalLink className="h-3.5 w-3.5" />
                                </a>
                              )}
                            </div>
                            <div className="mt-1 flex items-center gap-2 text-xs text-slate-400">
                              <span className="flex items-center gap-1 font-mono text-[0.72rem] bg-slate-100 dark:bg-white/5 px-2 py-0.5 rounded-md text-slate-600 dark:text-slate-300">
                                <GitBranch className="h-3 w-3 text-blue-500" />
                                {repoConfig?.branch}
                              </span>
                              <span>·</span>
                              <span className="text-[0.72rem]">上次同步：{formatLastSync(lastSyncTime)}</span>
                            </div>
                          </div>
                        </div>

                        {/* 同步动作主按钮 */}
                        <Button
                          size="sm"
                          variant="primary"
                          color="primary"
                          className="font-semibold shadow-md shadow-blue-500/15 rounded-xl cursor-pointer"
                          startContent={<RefreshCw className={`h-3.5 w-3.5 ${isSyncing ? 'animate-spin' : ''}`} />}
                          onPress={handleSyncCloud}
                          isLoading={isSyncing}
                        >
                          立即全量同步
                        </Button>
                      </div>

                      {/* ── 远端最新提交轻量感知看板 (Remote Commit Probe Card) ── */}
                      <div className="mt-3.5">
                        {remoteCheckStatus === 'CHECKING' ? (
                          <div className="flex items-center gap-2.5 p-3 rounded-xl bg-blue-500/5 border border-blue-500/20 text-xs text-blue-600 dark:text-blue-400">
                            <RefreshCw className="h-3.5 w-3.5 animate-spin shrink-0 text-blue-500" />
                            <span className="font-medium">正在探查云端仓库最新提交（If-None-Match 0 流量低耗校验）...</span>
                          </div>
                        ) : (hasRemoteUpdate || remoteCheckStatus === 'BEHIND') && latestRemoteCommit ? (
                          <div className="p-3.5 rounded-2xl bg-gradient-to-r from-blue-500/10 via-cyan-500/5 to-transparent border border-blue-500/30 text-xs shadow-sm">
                            <div className="flex items-center justify-between">
                              <div className="flex items-center gap-2">
                                <span className="relative flex h-2.5 w-2.5">
                                  <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-blue-400 opacity-75" />
                                  <span className="relative inline-flex rounded-full h-2.5 w-2.5 bg-blue-500" />
                                </span>
                                <span className="font-bold text-blue-600 dark:text-blue-400 text-xs tracking-tight">
                                  云端发现新提交 · 待拉取
                                </span>
                              </div>
                              <button
                                type="button"
                                onClick={() => checkRemoteUpdates(false)}
                                disabled={isSyncing || isPullingRemote}
                                className="flex items-center gap-1 text-[0.7rem] text-slate-400 hover:text-blue-500 dark:hover:text-blue-400 transition-colors cursor-pointer disabled:opacity-50"
                                title="重新检测"
                              >
                                <RefreshCw className="h-3 w-3" />
                                <span>重新感知</span>
                              </button>
                            </div>

                            <div className="mt-2 text-slate-800 dark:text-slate-200 font-semibold line-clamp-2">
                              {latestRemoteCommit.message}
                            </div>

                            <div className="mt-1.5 flex items-center justify-between text-[0.72rem] text-slate-400 dark:text-slate-500">
                              <div className="flex items-center gap-1.5">
                                <span className="text-slate-600 dark:text-slate-300 font-medium">{latestRemoteCommit.authorName}</span>
                                <span>·</span>
                                <span>{latestRemoteCommit.relativeTime}</span>
                              </div>
                              <span className="px-1.5 py-0.5 rounded font-mono font-bold bg-slate-200 dark:bg-white/10 text-slate-600 dark:text-slate-300 text-[0.68rem]">
                                {latestRemoteCommit.shaShort}
                              </span>
                            </div>

                            <div className="mt-3">
                              <Button
                                size="sm"
                                variant="primary"
                                className="w-full font-bold shadow-sm rounded-xl cursor-pointer py-2 text-xs"
                                startContent={<Download className={`h-3.5 w-3.5 shrink-0 ${isPullingRemote ? 'animate-bounce' : ''}`} />}
                                isLoading={isPullingRemote}
                                onPress={async () => {
                                  setIsPullingRemote(true);
                                  try {
                                    await pullRemoteUpdates();
                                    setSyncSuccessMsg('已成功拉取云端最新提交并完成合并');
                                    setTimeout(() => setSyncSuccessMsg(null), 3000);
                                  } catch (e) {
                                    console.error('拉取失败:', e);
                                  } finally {
                                    setIsPullingRemote(false);
                                  }
                                }}
                              >
                                立即拉取云端最新提交
                              </Button>
                            </div>
                          </div>
                        ) : remoteCheckStatus === 'UP_TO_DATE' ? (
                          <div className="flex items-center justify-between p-2.5 rounded-xl bg-emerald-500/5 border border-emerald-500/20 text-xs text-emerald-600 dark:text-emerald-400">
                            <div className="flex items-center gap-2">
                              <span className="h-2 w-2 rounded-full bg-emerald-500" />
                              <span>已与云端最新提交保持一致</span>
                              {latestRemoteCommit && (
                                <span className="font-mono text-[0.68rem] px-1 py-0.2 rounded bg-emerald-500/10 text-emerald-500">
                                  {latestRemoteCommit.shaShort}
                                </span>
                              )}
                            </div>
                            <button
                              type="button"
                              onClick={() => checkRemoteUpdates(false)}
                              disabled={isSyncing}
                              className="text-[0.7rem] text-slate-400 hover:text-emerald-600 dark:hover:text-emerald-400 transition-colors p-1 cursor-pointer"
                              title="重新检查云端最新提交"
                            >
                              <RefreshCw className="h-3 w-3" />
                            </button>
                          </div>
                        ) : remoteCheckStatus === 'EMPTY_REPO' ? (
                          <div className="flex items-center justify-between p-2.5 rounded-xl bg-amber-500/5 border border-amber-500/20 text-xs text-amber-600 dark:text-amber-400">
                            <div className="flex items-center gap-2">
                              <span className="h-2 w-2 rounded-full bg-amber-500" />
                              <span>云端为空仓库（尚未初始化提交）</span>
                            </div>
                            <button
                              type="button"
                              onClick={() => checkRemoteUpdates(false)}
                              className="text-[0.7rem] text-slate-400 hover:text-amber-600 transition-colors p-1 cursor-pointer"
                            >
                              <RefreshCw className="h-3 w-3" />
                            </button>
                          </div>
                        ) : (
                          <div className="flex items-center justify-between p-2.5 rounded-xl bg-slate-100 dark:bg-white/5 border border-slate-200/60 dark:border-white/10 text-xs text-slate-500 dark:text-slate-400">
                            <span>轻量感知探针就绪，点击刷新快速检测云端是否有新代码</span>
                            <button
                              type="button"
                              onClick={() => checkRemoteUpdates(false)}
                              disabled={isSyncing}
                              className="flex items-center gap-1 text-[0.72rem] text-blue-500 hover:underline cursor-pointer"
                            >
                              <RefreshCw className="h-3 w-3" />
                              <span>检测更新</span>
                            </button>
                          </div>
                        )}
                      </div>

                      {syncSuccessMsg && (
                        <div className="mt-3.5 flex items-center gap-2 text-xs text-emerald-600 dark:text-emerald-400 bg-emerald-500/10 p-2.5 rounded-xl border border-emerald-500/20 animate-fade-in">
                          <CheckCircle2 className="h-4 w-4 shrink-0" />
                          <span>{syncSuccessMsg}</span>
                        </div>
                      )}

                      {/* 仅在真正存在同步任务失败时展示错误提示，杜绝无害的本地未提交变更引发恐慌 */}
                      {(syncStatus === 'error' || failedTasks.length > 0) && (
                        <div className="mt-3.5 flex flex-col gap-2 rounded-xl bg-rose-500/10 p-3 border border-rose-500/20 text-xs">
                          <div className="flex items-center justify-between text-rose-600 dark:text-rose-400">
                            <div className="flex items-center gap-2">
                              <AlertCircle className="h-4 w-4 shrink-0" />
                              <span className="font-semibold">
                                {failedTasks.length > 0
                                  ? `云端同步队列中有 ${failedTasks.length} 个任务遇到异常`
                                  : '云端同步请求遇到异常'}
                              </span>
                            </div>
                            <div className="flex items-center gap-1.5">
                              {failedTasks.length > 0 && (
                                <button
                                  type="button"
                                  onClick={() => setIsFailedTasksExpanded(!isFailedTasksExpanded)}
                                  className="px-2 py-0.5 rounded-lg bg-rose-500/15 hover:bg-rose-500/25 font-medium text-[0.68rem] transition-colors cursor-pointer"
                                >
                                  {isFailedTasksExpanded ? '收起详情' : '查看详情'}
                                </button>
                              )}
                              <button
                                type="button"
                                onClick={handleRetryFailedTasks}
                                className="px-2.5 py-0.5 rounded-lg bg-rose-500/20 hover:bg-rose-500/30 font-medium text-[0.68rem] transition-colors cursor-pointer"
                              >
                                重试全部
                              </button>
                              <button
                                type="button"
                                onClick={handleClearFailedTasks}
                                className="p-1 rounded-lg hover:bg-rose-500/20 text-rose-400 hover:text-rose-300 transition-colors cursor-pointer"
                                title="清空全部异常任务"
                              >
                                <Trash2 className="h-3.5 w-3.5" />
                              </button>
                            </div>
                          </div>

                          {/* 展开的错误详情列表 */}
                          {isFailedTasksExpanded && failedTasks.length > 0 && (
                            <div className="mt-1 space-y-2 border-t border-rose-500/20 pt-2">
                              {failedTasks.map((t) => (
                                <div key={t.id} className="rounded-lg bg-white/60 dark:bg-[#0d1117] p-2 text-[0.68rem] font-mono border border-rose-500/10">
                                  <div className="flex items-center justify-between text-slate-800 dark:text-slate-200 font-semibold mb-1">
                                    <span className="truncate max-w-[280px]">{t.path}</span>
                                    <span className="text-[0.62rem] text-slate-400">已重试 {t.retryCount || 0} 次</span>
                                  </div>
                                  {t.lastError && (
                                    <p className="text-rose-600 dark:text-rose-300 break-words leading-tight bg-rose-500/10 rounded p-1">
                                      {t.lastError}
                                    </p>
                                  )}
                                </div>
                              ))}
                            </div>
                          )}
                        </div>
                      )}
                    </div>

                    {/* ── 已经配置的 GitHub 凭据与仓库资产看板（本地运行专属无阻碍查看） ── */}
                    {repoConfig && (
                      <div className="rounded-2xl border border-slate-200/80 dark:border-white/8 bg-white dark:bg-[#0d1117]/60 p-4.5 shadow-xs space-y-3.5">
                        <div className="flex items-center justify-between border-b border-slate-100 dark:border-white/5 pb-2.5">
                          <div className="flex items-center gap-2">
                            <ShieldCheck className="h-4 w-4 text-emerald-500" />
                            <h4 className="text-xs font-bold text-slate-800 dark:text-[#e6edf3]">
                              已配置的 GitHub 凭据与仓库资产
                            </h4>
                          </div>
                          <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/10 px-2 py-0.5 text-[0.62rem] font-medium text-emerald-600 dark:text-emerald-400 border border-emerald-500/20">
                            本地沙盒存储 · 无需过度保密
                          </span>
                        </div>

                        {/* 1. 目标仓库与 Git Clone 地址 */}
                        <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 p-3 rounded-xl bg-slate-50 dark:bg-white/[0.02] border border-slate-200/60 dark:border-white/5">
                          <div className="space-y-1 min-w-0">
                            <div className="flex items-center gap-1.5 text-xs font-medium text-slate-500 dark:text-slate-400">
                              <GithubIcon className="h-3.5 w-3.5 text-slate-700 dark:text-slate-300" />
                              <span>目标仓库与分支</span>
                            </div>
                            <div className="flex items-center gap-2 flex-wrap">
                              <span className="font-mono text-xs font-bold text-slate-900 dark:text-slate-100">
                                {repoConfig.owner} / {repoConfig.repo}
                              </span>
                              <span className="flex items-center gap-1 font-mono text-[0.68rem] px-2 py-0.5 rounded-md bg-blue-500/10 text-blue-600 dark:text-blue-400 border border-blue-500/20">
                                <GitBranch className="h-3 w-3" />
                                {repoConfig.branch}
                              </span>
                            </div>
                            <div className="text-[0.68rem] text-slate-400 font-mono truncate max-w-sm sm:max-w-md select-all">
                              https://github.com/{repoConfig.owner}/{repoConfig.repo}.git
                            </div>
                          </div>

                          <div className="flex items-center gap-2 shrink-0">
                            {/* 复制 Git 克隆链接 */}
                            <button
                              type="button"
                              onClick={() => handleCopyText(`https://github.com/${repoConfig.owner}/${repoConfig.repo}.git`, 'repoUrl')}
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-medium bg-slate-100 hover:bg-slate-200 dark:bg-white/5 dark:hover:bg-white/10 text-slate-700 dark:text-slate-200 transition-colors cursor-pointer"
                              title="复制 Git Clone URL"
                            >
                              {copiedField === 'repoUrl' ? (
                                <>
                                  <Check className="h-3.5 w-3.5 text-emerald-500" />
                                  <span className="text-emerald-600 dark:text-emerald-400 font-bold">已复制</span>
                                </>
                              ) : (
                                <>
                                  <Copy className="h-3.5 w-3.5 text-slate-400" />
                                  <span>复制 Git 地址</span>
                                </>
                              )}
                            </button>

                            {/* 浏览器新标签直达仓库 */}
                            <a
                              href={`https://github.com/${repoConfig.owner}/${repoConfig.repo}`}
                              target="_blank"
                              rel="noopener noreferrer"
                              className="inline-flex items-center gap-1 px-2.5 py-1.5 rounded-lg text-xs font-medium bg-blue-500/10 hover:bg-blue-500/20 text-blue-600 dark:text-blue-400 transition-colors cursor-pointer"
                              title="在 GitHub 中打开目标仓库"
                            >
                              <ExternalLink className="h-3.5 w-3.5" />
                              <span>访问远端</span>
                            </a>
                          </div>
                        </div>

                        {/* 2. 访问令牌 (PAT) 查看与一键复制 */}
                        <div className="space-y-2 p-3 rounded-xl bg-slate-50 dark:bg-white/[0.02] border border-slate-200/60 dark:border-white/5">
                          <div className="flex items-center justify-between">
                            <div className="flex items-center gap-1.5 text-xs font-medium text-slate-500 dark:text-slate-400">
                              <Key className="h-3.5 w-3.5 text-amber-500" />
                              <span>已配置访问令牌 (Personal Access Token)</span>
                            </div>
                            <button
                              type="button"
                              onClick={() => setIsConfigTokenRevealed(!isConfigTokenRevealed)}
                              className="inline-flex items-center gap-1 text-[0.7rem] text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 transition-colors px-1.5 py-0.5 rounded cursor-pointer"
                              title={isConfigTokenRevealed ? '遮蔽令牌' : '明文显示令牌'}
                            >
                              {isConfigTokenRevealed ? <EyeOff className="h-3 w-3" /> : <Eye className="h-3 w-3" />}
                              <span>{isConfigTokenRevealed ? '隐藏' : '明文显示'}</span>
                            </button>
                          </div>

                          <div className="flex items-center gap-2">
                            <div className="flex-1 font-mono text-xs px-3 py-2 rounded-xl bg-white dark:bg-[#161b22] border border-slate-200/80 dark:border-[#30363d] text-slate-800 dark:text-slate-200 select-all overflow-x-auto break-all tracking-tight shadow-2xs">
                              {isConfigTokenRevealed
                                ? repoConfig.token
                                : repoConfig.token.length > 8
                                  ? `${repoConfig.token.slice(0, 4)}••••••••••••••••••••••••${repoConfig.token.slice(-4)}`
                                  : '••••••••••••••••'}
                            </div>
                            <Button
                              size="sm"
                              variant="flat"
                              onPress={() => handleCopyText(repoConfig.token, 'token')}
                              className="shrink-0 h-9 font-semibold text-xs rounded-xl cursor-pointer"
                              startContent={copiedField === 'token' ? <Check className="h-3.5 w-3.5 text-emerald-500" /> : <Copy className="h-3.5 w-3.5" />}
                            >
                              {copiedField === 'token' ? '已复制令牌' : '复制令牌'}
                            </Button>
                          </div>

                          <p className="text-[0.68rem] text-slate-400 dark:text-slate-500 flex items-center gap-1">
                            <span>💡 贴心提示：本地运行无需保密。可一键复制该 Token，直接粘贴至 Android 手机端（Xiaomi 17）完成双向漫游配对。</span>
                          </p>
                        </div>
                      </div>
                    )}

                    {/* 云端同步策略分段控制器 (手动提交 vs 即时自动漫游) */}
                    <div className="rounded-2xl border border-slate-200/80 dark:border-white/6 p-4.5 bg-slate-50/50 dark:bg-white/[0.02] flex flex-col gap-3">
                      <div className="flex items-center justify-between gap-2">
                        <div className="space-y-0.5">
                          <h4 className="text-xs font-bold text-slate-800 dark:text-[#e6edf3]">
                            云端同步策略
                          </h4>
                          <p className="setting-desc text-slate-400 dark:text-[#8b949e]">
                            决定保存代码片段时是立即自动提交推送，还是保留为本地变更由您手动审阅与提交
                          </p>
                        </div>
                        {changes.length > 0 && (
                          <button
                            type="button"
                            onClick={() => {
                              closeSettingsModal();
                              openSourceControl();
                            }}
                            className="text-xs font-semibold px-2.5 py-1 rounded-lg bg-blue-500/10 text-blue-600 dark:text-[#58a6ff] hover:bg-blue-500/20 transition-colors cursor-pointer shrink-0"
                          >
                            查看未提交变更 ({changes.length}) →
                          </button>
                        )}
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                        <button
                          type="button"
                          onClick={() => setSyncMode('manual')}
                          className={`p-3.5 rounded-xl border text-left transition-all cursor-pointer ${
                            syncMode === 'manual'
                              ? 'bg-blue-500/10 border-blue-500/40 text-blue-900 dark:text-blue-100 ring-1 ring-blue-500/25'
                              : 'bg-white dark:bg-[#161b22] border-slate-200/80 dark:border-[#30363d] text-slate-600 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-[#21262d]'
                          }`}
                        >
                          <div className="flex items-center justify-between mb-1.5">
                            <span className="text-xs font-bold flex items-center gap-1.5">
                              <GitBranch className="h-3.5 w-3.5 text-blue-500" />
                              手动审阅推送 (Git Commit)
                            </span>
                            <span className="text-[0.62rem] font-bold px-1.5 py-0.5 rounded bg-blue-500/15 text-blue-500">
                              推荐
                            </span>
                          </div>
                          <p className="setting-desc text-slate-600 dark:text-slate-300 opacity-90 mt-1">
                            代码优先落盘本地，支持在面板细致对比行级 Diff，由您自主审阅推送远端。
                          </p>
                        </button>

                        <button
                          type="button"
                          onClick={() => setSyncMode('auto')}
                          className={`p-3.5 rounded-xl border text-left transition-all cursor-pointer ${
                            syncMode === 'auto'
                              ? 'bg-blue-500/10 border-blue-500/40 text-blue-900 dark:text-blue-100 ring-1 ring-blue-500/25'
                              : 'bg-white dark:bg-[#161b22] border-slate-200/80 dark:border-[#30363d] text-slate-600 dark:text-slate-400 hover:bg-slate-100 dark:hover:bg-[#21262d]'
                          }`}
                        >
                          <div className="flex items-center justify-between mb-1.5">
                            <span className="text-xs font-bold flex items-center gap-1.5">
                              <RefreshCw className="h-3.5 w-3.5 text-amber-500" />
                              即时自动漫游模式
                            </span>
                          </div>
                          <p className="setting-desc text-slate-600 dark:text-slate-300 opacity-90 mt-1">
                            修改保存后后台静默提交推送到远端，适合多设备无感漫游与免手动维护。
                          </p>
                        </button>
                      </div>
                    </div>

                    {/* 凭据与分支配置修改抽屉 */}
                    <div className="rounded-2xl border border-slate-200/70 dark:border-white/6 bg-slate-50/40 dark:bg-white/[0.02] overflow-hidden transition-all">
                      <button
                        type="button"
                        onClick={() => setIsCredentialsOpen(!isCredentialsOpen)}
                        className="w-full flex items-center justify-between px-4.5 py-3 text-left hover:bg-slate-100/60 dark:hover:bg-white/[0.03] transition-colors cursor-pointer"
                      >
                        <div className="flex items-center gap-2">
                          <Lock className="h-4 w-4 text-slate-400" />
                          <span className="text-xs font-bold text-slate-700 dark:text-slate-300">
                            高级设置：修改目标分支与访问令牌 (PAT)
                          </span>
                        </div>
                        <div className="flex items-center gap-1.5 text-xs text-slate-400">
                          <span className="text-[0.72rem]">{isCredentialsOpen ? '收起' : '修改'}</span>
                          {isCredentialsOpen ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                        </div>
                      </button>

                      {isCredentialsOpen && (
                        <div className="border-t border-slate-200/60 dark:border-[#30363d] p-4.5 space-y-3.5 bg-white/60 dark:bg-[#0d1117]/50">
                          <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                            <Input
                              size="sm"
                              label="目标分支 (Branch)"
                              placeholder="如 main 或 dev"
                              value={branchInput}
                              onValueChange={setBranchInput}
                              description="切换后将自动更新至该分支"
                            />

                            <Input
                              size="sm"
                              label="Personal Access Token (PAT)"
                              type={isTokenVisible ? 'text' : 'password'}
                              value={tokenInput}
                              onValueChange={setTokenInput}
                              description="仅保存在本地沙箱"
                              endContent={
                                <button
                                  type="button"
                                  onClick={() => setIsTokenVisible(!isTokenVisible)}
                                  className="p-1 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 cursor-pointer"
                                  aria-label={isTokenVisible ? '隐藏密码' : '显示密码'}
                                >
                                  {isTokenVisible ? <EyeOff className="h-3.5 w-3.5" /> : <Eye className="h-3.5 w-3.5" />}
                                </button>
                              }
                            />
                          </div>

                          {configError && (
                            <div className="flex items-center gap-1.5 text-xs text-rose-500 bg-rose-500/10 p-2.5 rounded-xl border border-rose-500/20">
                              <AlertCircle className="h-4 w-4 shrink-0" />
                              <span>{configError}</span>
                            </div>
                          )}

                          {configSuccess && (
                            <div className="flex items-center gap-1.5 text-xs text-emerald-600 dark:text-emerald-400 bg-emerald-500/10 p-2.5 rounded-xl border border-emerald-500/20">
                              <Check className="h-4 w-4 shrink-0" />
                              <span>配置已更新并校验通过！</span>
                            </div>
                          )}

                          <div className="flex justify-end pt-1">
                            <Button
                              size="sm"
                              variant="primary"
                              color="primary"
                              onPress={handleSaveGitConfig}
                              isLoading={isUpdatingConfig}
                              isDisabled={isUpdatingConfig}
                              className="rounded-xl font-semibold cursor-pointer"
                            >
                              保存并应用配置
                            </Button>
                          </div>
                        </div>
                      )}
                    </div>

                    {/* 登出区域 */}
                    <div className="flex items-center justify-between rounded-xl px-4 py-3 bg-slate-100/50 dark:bg-white/[0.02] border border-slate-200/50 dark:border-white/5">
                      <div>
                        <p className="text-xs font-semibold text-slate-700 dark:text-slate-300">
                          当前登录：<span className="font-mono text-blue-500">{username}</span>
                        </p>
                        <p className="text-[0.68rem] text-slate-400">
                          若需切换账号或重新配对目标仓库，可断开当前连接
                        </p>
                      </div>
                      {isConfirmingLogout ? (
                        <div className="flex items-center gap-2">
                          <Button
                            size="sm"
                            variant="light"
                            className="rounded-lg text-xs cursor-pointer"
                            onPress={() => setIsConfirmingLogout(false)}
                          >
                            取消
                          </Button>
                          <Button
                            size="sm"
                            color="danger"
                            className="rounded-lg text-xs font-semibold cursor-pointer"
                            onPress={logout}
                          >
                            确认断开
                          </Button>
                        </div>
                      ) : (
                        <Button
                          size="sm"
                          variant="flat"
                          color="danger"
                          className="rounded-xl text-xs font-semibold cursor-pointer"
                          startContent={<LogOut className="h-3.5 w-3.5" />}
                          onPress={() => setIsConfirmingLogout(true)}
                        >
                          断开连接
                        </Button>
                      )}
                    </div>
                  </>
                )}
              </div>
            )}

            {/* ════════ Tab 2: 本地工作区 (Local Vault & 导出) ════════ */}
            {activeTab === 'vault' && (
              <div className="space-y-4">
                {/* 物理磁盘目录映射 */}
                <div className="rounded-2xl border border-slate-200/80 dark:border-white/8 bg-gradient-to-b from-slate-50/80 to-white dark:from-white/[0.04] dark:to-transparent p-5 shadow-xs space-y-4">
                  <div className="flex items-center justify-between gap-3">
                    <div className="flex items-center gap-2.5 min-w-0">
                      <div className={`flex h-8 w-8 shrink-0 items-center justify-center rounded-xl ring-1 ${
                        isNativeVault
                          ? 'bg-emerald-500/10 text-emerald-500 ring-emerald-500/25'
                          : 'bg-blue-500/10 text-blue-500 ring-blue-500/25'
                      }`}>
                        {isNativeVault ? <Zap className="h-4 w-4" /> : <HardDrive className="h-4 w-4" />}
                      </div>
                      <div className="min-w-0 space-y-0.5">
                        <h3 className="text-xs font-bold text-slate-900 dark:text-slate-100 flex items-center gap-1.5">
                          <span>本地代码库落盘</span>
                          {isNativeVault && (
                            <span className="inline-flex items-center gap-0.5 rounded px-1.5 py-0.5 text-[10px] font-mono font-bold bg-emerald-500/15 text-emerald-600 dark:text-emerald-400 border border-emerald-500/20">
                              ⚡ 原生微核
                            </span>
                          )}
                        </h3>
                        <p className="text-xs text-slate-400 leading-normal">
                          {isNativeVault
                            ? '已接入本地原生 Node.js 微核，保存时直接走系统内核落盘（0 授权/零弹窗/1ms 极速 I/O）。'
                            : '授权访问本地磁盘文件夹后，保存片段时将自动同步生成源码文件，实现电脑本地实时落盘。'}
                        </p>
                      </div>
                    </div>
                    {isNativeVault ? (
                      <span className="shrink-0 whitespace-nowrap inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-bold border bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border-emerald-500/20">
                        ⚡ 原生就绪 (免授权)
                      </span>
                    ) : localVaultFolderName ? (
                      <span className={`shrink-0 whitespace-nowrap inline-flex items-center gap-1 rounded-full px-2.5 py-0.5 text-xs font-bold border ${
                        !localVaultHandle
                          ? 'bg-amber-500/10 text-amber-600 dark:text-amber-400 border-amber-500/20'
                          : vaultStatus === 'need_permission'
                            ? 'bg-amber-500/10 text-amber-600 dark:text-amber-400 border-amber-500/20'
                            : 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 border-emerald-500/20'
                      }`}>
                        {!localVaultHandle
                          ? '需重新授权'
                          : vaultStatus === 'need_permission'
                            ? '需激活读写权限'
                            : '已就绪'}
                      </span>
                    ) : (
                      <span className="shrink-0 whitespace-nowrap inline-flex items-center gap-1 rounded-full bg-slate-200/60 dark:bg-white/10 px-2.5 py-0.5 text-xs font-medium text-slate-500 dark:text-slate-400">
                        未关联
                      </span>
                    )}
                  </div>

                  {isNativeVault ? (
                    <div className="space-y-3.5 pt-1">
                      {isEditingNativePath ? (
                        <div className="rounded-xl bg-slate-100/70 dark:bg-white/5 p-3 border border-emerald-500/40 dark:border-emerald-500/40 space-y-2">
                          <div className="flex items-center gap-2">
                            <Input
                              size="sm"
                              value={customNativePathInput}
                              onChange={(e) => setCustomNativePathInput(e.target.value)}
                              placeholder="请输入本地物理文件夹绝对路径，如 D:\snippets"
                              className="font-mono text-xs flex-1"
                              onKeyDown={(e) => {
                                if (e.key === 'Enter') handleSaveCustomNativePath();
                                if (e.key === 'Escape') setIsEditingNativePath(false);
                              }}
                              autoFocus
                            />
                            <Button
                              size="sm"
                              variant="primary"
                              color="primary"
                              className="rounded-xl text-xs font-semibold cursor-pointer shrink-0"
                              onPress={handleSaveCustomNativePath}
                              isLoading={isSavingCustomPath}
                            >
                              保存路径
                            </Button>
                            <Button
                              size="sm"
                              variant="flat"
                              className="rounded-xl text-xs cursor-pointer shrink-0"
                              onPress={() => setIsEditingNativePath(false)}
                            >
                              取消
                            </Button>
                          </div>
                          <p className="text-[11px] text-slate-400">
                            支持直接粘贴本地物理绝对路径（自动创建目录，支持包含中文路径）。按 Enter 保存。
                          </p>
                        </div>
                      ) : (
                        <div className="flex items-center justify-between rounded-xl bg-slate-100/70 dark:bg-white/5 px-3.5 py-2.5 border border-slate-200/60 dark:border-white/6">
                          <div className="flex items-center gap-2 min-w-0" title={nativeVaultPath || ''}>
                            <FolderOpen className="h-4 w-4 text-emerald-500 shrink-0" />
                            <div className="flex items-center gap-1.5 min-w-0">
                              <span className="text-xs font-mono font-bold text-slate-800 dark:text-slate-100 truncate">
                                {nativeVaultPath || localVaultFolderName || 'snippets'}
                              </span>
                              {nativeVaultPath?.includes('\ufffd') && (
                                <span className="inline-flex items-center px-1.5 py-0.5 rounded text-[10px] font-bold bg-amber-500/10 text-amber-500 border border-amber-500/20 shrink-0">
                                  ⚠️ 路径异常
                                </span>
                              )}
                            </div>
                            <button
                              type="button"
                              onClick={handleStartEditNativePath}
                              title="手动输入或粘贴物理路径"
                              className="p-1 rounded-md text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 hover:bg-slate-200/60 dark:hover:bg-white/10 transition-colors cursor-pointer shrink-0"
                            >
                              <Pencil className="h-3 w-3" />
                            </button>
                          </div>
                          <div className="flex items-center gap-2 shrink-0">
                            <Button
                              size="sm"
                              variant="flat"
                              className="rounded-xl text-xs font-semibold cursor-pointer"
                              startContent={<FolderOpen className="h-3.5 w-3.5" />}
                              onPress={handleMountDirectory}
                            >
                              更换目录
                            </Button>
                            <Button
                              size="sm"
                              variant="primary"
                              color="primary"
                              className="rounded-xl text-xs font-semibold shadow-xs cursor-pointer"
                              startContent={<Download className="h-3.5 w-3.5" />}
                              onPress={handleExportToVault}
                              isLoading={isExportingVault}
                            >
                              立即全量落盘
                            </Button>
                          </div>
                        </div>
                      )}

                      <div className="flex items-center justify-between pt-1 border-t border-slate-200/50 dark:border-white/5">
                        <div className="space-y-0.5">
                          <p className="text-xs font-bold text-slate-800 dark:text-slate-200">
                            保存片段时自动同步落盘
                          </p>
                          <p className="setting-desc text-slate-400 dark:text-[#8b949e]">
                            开启后，每次保存代码都会在本地微核目录同步写入物理文件
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={toggleAutoLocalVault}
                          className={`apple-press-sm relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 focus:outline-hidden ${
                            isAutoLocalVaultEnabled ? 'bg-emerald-600 shadow-xs shadow-emerald-500/30' : 'bg-slate-300 dark:bg-white/20'
                          }`}
                          aria-label="切换自动保存落盘"
                        >
                          <span
                            className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow-md ring-0 transition-transform duration-200 ${
                              isAutoLocalVaultEnabled ? 'translate-x-5' : 'translate-x-0'
                            }`}
                          />
                        </button>
                      </div>
                    </div>
                  ) : fsSupported ? (
                    <div className="space-y-3.5 pt-1">
                      {localVaultFolderName ? (
                        <div className="flex items-center justify-between rounded-xl bg-slate-100/70 dark:bg-white/5 px-3.5 py-2.5 border border-slate-200/60 dark:border-white/6">
                          <div className="flex items-center gap-2.5 min-w-0">
                            <FolderOpen className="h-4 w-4 text-blue-500 shrink-0" />
                            <span className="text-xs font-mono font-bold text-slate-800 dark:text-slate-100 truncate">
                              {localVaultFolderName}
                            </span>
                          </div>
                          <div className="flex items-center gap-2 shrink-0">
                            {/* 当需要权限时突出激活权限；就绪时展示全量落盘，避免多按钮堆叠 */}
                            {!localVaultHandle || vaultStatus === 'need_permission' ? (
                              <Button
                                size="sm"
                                variant="flat"
                                color="warning"
                                className="rounded-xl text-xs font-bold bg-amber-500/15 text-amber-700 dark:text-amber-300 border border-amber-500/30 cursor-pointer"
                                startContent={<Key className="h-3.5 w-3.5" />}
                                onPress={async () => {
                                  const ok = await requestVaultPermission();
                                  if (ok) {
                                    setVaultNotice(`已成功激活本地目录「${localVaultFolderName}」读写权限`);
                                    setTimeout(() => setVaultNotice(null), 3000);
                                  }
                                }}
                              >
                                激活读写权限
                              </Button>
                            ) : (
                              <Button
                                size="sm"
                                variant="primary"
                                color="primary"
                                className="rounded-xl text-xs font-semibold shadow-xs cursor-pointer"
                                startContent={<Download className="h-3.5 w-3.5" />}
                                onPress={handleExportToVault}
                                isLoading={isExportingVault}
                              >
                                立即全量落盘
                              </Button>
                            )}
                            <Button
                              size="sm"
                              variant="light"
                              className="rounded-xl text-xs font-medium text-slate-400 hover:text-rose-500 hover:bg-rose-500/10 cursor-pointer"
                              onPress={unlinkLocalVault}
                            >
                              解除映射
                            </Button>
                          </div>
                        </div>
                      ) : (
                        <Button
                          variant="primary"
                          color="primary"
                          className="font-semibold rounded-xl shadow-md shadow-blue-500/15 cursor-pointer"
                          startContent={<FolderOpen className="h-4 w-4" />}
                          onPress={handleMountDirectory}
                        >
                          选择电脑本地代码目录进行映射
                        </Button>
                      )}

                      {localVaultFolderName && (
                        <div className="flex items-center justify-between pt-1 border-t border-slate-200/50 dark:border-white/5">
                          <div className="space-y-0.5">
                            <p className="text-xs font-bold text-slate-800 dark:text-slate-200">
                              保存片段时自动同步落盘
                            </p>
                            <p className="setting-desc text-slate-400 dark:text-[#8b949e]">
                              开启后，在网页端每次保存片段都会在本地目录同步更新对应源码文件
                            </p>
                          </div>
                          <button
                            type="button"
                            onClick={toggleAutoLocalVault}
                            className={`apple-press-sm relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 focus:outline-hidden ${
                              isAutoLocalVaultEnabled ? 'bg-blue-600 shadow-xs shadow-blue-500/30' : 'bg-slate-300 dark:bg-white/20'
                            }`}
                            aria-label="切换自动保存落盘"
                          >
                            <span
                              className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow-md ring-0 transition-transform duration-200 ${
                                isAutoLocalVaultEnabled ? 'translate-x-5' : 'translate-x-0'
                              }`}
                            />
                          </button>
                        </div>
                      )}
                    </div>
                  ) : (
                    <div className="rounded-xl bg-amber-50 dark:bg-amber-950/30 p-3 text-xs text-amber-700 dark:text-amber-400 border border-amber-200 dark:border-amber-900/50">
                      当前浏览器环境不支持底层文件夹直接授权挂载（推荐使用 Chrome 或 Edge 桌面端）。您仍可使用下方的一键全量导出功能。
                    </div>
                  )}

                  {vaultNotice && (
                    <div className="flex items-center gap-1.5 text-xs text-blue-600 dark:text-blue-400 bg-blue-500/10 p-2.5 rounded-xl border border-blue-500/20 animate-fade-in">
                      <CheckCircle2 className="h-4 w-4 shrink-0" />
                      <span>{vaultNotice}</span>
                    </div>
                  )}
                </div>

                {/* 全量数据备份与导出 Bento 卡片 */}
                <div className="space-y-2.5">
                  <div className="flex items-center justify-between px-1">
                    <h3 className="text-xs font-bold text-slate-800 dark:text-slate-200">
                      全量数据备份与导出
                    </h3>
                    <span className="text-[0.68rem] text-slate-400">100% 浏览器本地生成 · 无需联网</span>
                  </div>

                  <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                    {/* Bento 1: ZIP 源码包 */}
                    <div className="group relative rounded-2xl border border-slate-200/80 dark:border-white/8 bg-gradient-to-b from-slate-50/50 to-white dark:from-white/[0.02] dark:to-transparent p-3.5 flex flex-col justify-between gap-3 hover:border-emerald-500/40 transition-colors shadow-xs">
                      <div>
                        <div className="flex items-center gap-2.5">
                          <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 ring-1 ring-emerald-500/25">
                            <Download className="h-4 w-4" />
                          </div>
                          <div>
                            <h4 className="text-xs font-bold text-slate-900 dark:text-slate-100">
                              源码 ZIP 打包
                            </h4>
                            <span className="text-[0.65rem] text-emerald-600 dark:text-emerald-400 font-medium">按分类目录层级组织</span>
                          </div>
                        </div>
                        <p className="setting-desc text-slate-500 dark:text-slate-400 mt-1.5">
                          按分类文件夹将所有活跃片段打包为标准 ZIP，方便在本地 IDE 批量查阅。
                        </p>
                      </div>
                      <Button
                        size="sm"
                        className="crystal-press font-semibold rounded-xl bg-emerald-500/10 text-emerald-700 dark:text-emerald-300 hover:bg-emerald-500/20 border border-emerald-500/20 cursor-pointer w-full"
                        startContent={<Download className="h-3.5 w-3.5" />}
                        onPress={() => downloadSnippetsAsZip(snippets)}
                      >
                        下载源码 ZIP ({snippets.length} 个片段)
                      </Button>
                    </div>

                    {/* Bento 2: JSON 全量快照备份 */}
                    <div className="group relative rounded-2xl border border-slate-200/80 dark:border-white/8 bg-gradient-to-b from-slate-50/50 to-white dark:from-white/[0.02] dark:to-transparent p-3.5 flex flex-col justify-between gap-3 hover:border-blue-500/40 transition-colors shadow-xs">
                      <div>
                        <div className="flex items-center gap-2.5">
                          <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-blue-500/10 text-blue-600 dark:text-blue-400 ring-1 ring-blue-500/25">
                            <ShieldCheck className="h-4 w-4" />
                          </div>
                          <div>
                            <h4 className="text-xs font-bold text-slate-900 dark:text-slate-100">
                              JSON 完整备份
                            </h4>
                            <span className="text-[0.65rem] text-blue-600 dark:text-blue-400 font-medium">包含元数据与星标状态</span>
                          </div>
                        </div>
                        <p className="setting-desc text-slate-500 dark:text-slate-400 mt-1.5">
                          导出包含代码正文、标签与目录结构的完整快照，支持灾备与全量迁移。
                        </p>
                      </div>
                      <Button
                        size="sm"
                        className="crystal-press font-semibold rounded-xl bg-blue-500/10 text-blue-700 dark:text-blue-300 hover:bg-blue-500/20 border border-blue-500/20 cursor-pointer w-full"
                        startContent={<Download className="h-3.5 w-3.5" />}
                        onPress={() => downloadSnippetsBackupJson(snippets)}
                      >
                        下载 JSON 快照备份
                      </Button>
                    </div>
                  </div>
                </div>
              </div>
            )}

            {/* ════════ Tab 3: 编辑器与关于 ════════ */}
            {activeTab === 'preferences' && (
              <div className="space-y-4">
                {/* Monaco 编辑器偏好 */}
                <div className="rounded-2xl border border-slate-200/80 dark:border-white/8 bg-gradient-to-b from-slate-50/80 to-white dark:from-white/[0.04] dark:to-transparent p-4.5 shadow-xs space-y-3">
                  <div className="flex items-center gap-2 border-b border-slate-200/50 dark:border-white/6 pb-2.5">
                    <Terminal className="h-4 w-4 text-blue-500" />
                    <h3 className="text-xs font-bold text-slate-900 dark:text-slate-100">
                      Monaco 代码编辑器偏好
                    </h3>
                  </div>

                  <div className="divide-y divide-slate-200/50 dark:divide-white/6 text-xs">
                    {/* 代码小地图开关 */}
                    {/* 代码缩略图 */}
                    <div className="flex items-center justify-between py-2.5 gap-4">
                      <div className="space-y-0.5 flex-1 min-w-0 pr-2">
                        <p className="font-semibold text-xs text-slate-800 dark:text-slate-200">代码缩略图 (Minimap)</p>
                        <p className="setting-desc text-slate-400 dark:text-[#8b949e]">在编辑器右侧展示全局代码微缩导航</p>
                      </div>
                      <button
                        type="button"
                        onClick={handleMinimapToggle}
                        className={`apple-press-sm relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 focus:outline-hidden ${
                          editorMinimap ? 'bg-blue-600 shadow-xs shadow-blue-500/30' : 'bg-slate-300 dark:bg-white/20'
                        }`}
                        aria-label="切换代码缩略图"
                      >
                        <span
                          className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow-md ring-0 transition-transform duration-200 ${
                            editorMinimap ? 'translate-x-5' : 'translate-x-0'
                          }`}
                        />
                      </button>
                    </div>

                    {/* Tab 缩进空格 */}
                    <div className="flex items-center justify-between py-2.5 gap-4">
                      <div className="space-y-0.5 flex-1 min-w-0 pr-2">
                        <p className="font-semibold text-xs text-slate-800 dark:text-slate-200">Tab 缩进空格 (Tab Size)</p>
                        <p className="setting-desc text-slate-400 dark:text-[#8b949e]">设定代码缩进与排版空格量级</p>
                      </div>
                      <div className="flex items-center gap-1 rounded-xl bg-slate-200/60 dark:bg-white/10 p-1 shrink-0">
                        <button
                          type="button"
                          onClick={() => handleTabSizeChange(2)}
                          className={`px-3 py-1 rounded-lg text-xs font-mono font-bold transition-all cursor-pointer ${
                            editorTabSize === 2
                              ? 'bg-white dark:bg-blue-600 text-blue-600 dark:text-white shadow-xs'
                              : 'text-slate-500 hover:text-slate-900 dark:hover:text-slate-200'
                          }`}
                        >
                          2 空格
                        </button>
                        <button
                          type="button"
                          onClick={() => handleTabSizeChange(4)}
                          className={`px-3 py-1 rounded-lg text-xs font-mono font-bold transition-all cursor-pointer ${
                            editorTabSize === 4
                              ? 'bg-white dark:bg-blue-600 text-blue-600 dark:text-white shadow-xs'
                              : 'text-slate-500 hover:text-slate-900 dark:hover:text-slate-200'
                          }`}
                        >
                          4 空格
                        </button>
                      </div>
                    </div>

                    {/* 自动折行 */}
                    <div className="flex items-center justify-between py-2.5 gap-4">
                      <div className="space-y-0.5 flex-1 min-w-0 pr-2">
                        <p className="font-semibold text-xs text-slate-800 dark:text-slate-200">自动折行 (Word Wrap)</p>
                        <p className="setting-desc text-slate-400 dark:text-[#8b949e]">超出编辑视窗边界的代码行自动平滑折行</p>
                      </div>
                      <button
                        type="button"
                        onClick={handleWordWrapToggle}
                        className={`apple-press-sm relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 focus:outline-hidden ${
                          editorWordWrap === 'on' ? 'bg-blue-600 shadow-xs shadow-blue-500/30' : 'bg-slate-300 dark:bg-white/20'
                        }`}
                        aria-label="切换自动折行"
                      >
                        <span
                          className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow-md ring-0 transition-transform duration-200 ${
                            editorWordWrap === 'on' ? 'translate-x-5' : 'translate-x-0'
                          }`}
                        />
                      </button>
                    </div>

                    {/* 代码字体大小调节 */}
                    <div className="flex items-center justify-between py-2.5 gap-4">
                      <div className="space-y-0.5 flex-1 min-w-0 pr-2">
                        <p className="font-semibold text-xs text-slate-800 dark:text-slate-200">代码字体大小 (Font Size)</p>
                        <p className="setting-desc text-slate-400 dark:text-[#8b949e]">设定代码编辑区显示字号</p>
                      </div>
                      <div className="flex items-center gap-1 rounded-xl bg-slate-200/60 dark:bg-white/10 p-1 shrink-0">
                        {[13, 14, 16].map((size) => (
                          <button
                            key={size}
                            type="button"
                            onClick={() => handleFontSizeChange(size)}
                            className={`px-2.5 py-1 rounded-lg text-xs font-mono font-bold transition-all cursor-pointer ${
                              Math.round(editorFontSize) === size
                                ? 'bg-white dark:bg-blue-600 text-blue-600 dark:text-white shadow-xs'
                                : 'text-slate-500 hover:text-slate-900 dark:hover:text-slate-200'
                            }`}
                          >
                            {size}px
                          </button>
                        ))}
                      </div>
                    </div>

                    {/* 编程连字 (Font Ligatures) 开关 */}
                    <div className="flex items-center justify-between py-2.5 gap-4">
                      <div className="space-y-0.5 flex-1 min-w-0 pr-2">
                        <p className="font-semibold text-xs text-slate-800 dark:text-slate-200">编程连字 (Font Ligatures)</p>
                        <p className="setting-desc text-slate-400 dark:text-[#8b949e]">
                          将 <code className="font-mono text-blue-500 font-semibold">&gt;=</code>, <code className="font-mono text-blue-500 font-semibold">=&gt;</code>, <code className="font-mono text-blue-500 font-semibold">!==</code> 等合并为极客连字符形
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={handleFontLigaturesToggle}
                        className={`apple-press-sm relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 focus:outline-hidden ${
                          editorFontLigatures ? 'bg-blue-600 shadow-xs shadow-blue-500/30' : 'bg-slate-300 dark:bg-white/20'
                        }`}
                        aria-label="切换编程连字"
                      >
                        <span
                          className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow-md ring-0 transition-transform duration-200 ${
                            editorFontLigatures ? 'translate-x-5' : 'translate-x-0'
                          }`}
                        />
                      </button>
                    </div>

                    {/* 代码字体风格 (Font Family) 选择与对齐手机端实时预览 */}
                    <div className="pt-3 pb-1 space-y-2">
                      <div className="space-y-0.5">
                        <div className="flex items-center gap-2">
                          <p className="font-semibold text-xs text-slate-800 dark:text-slate-200">
                            代码字体风格 (Code Font)
                          </p>
                          <span className="text-[0.65rem] text-blue-600 dark:text-blue-400 font-normal bg-blue-500/10 px-1.5 py-0.5 rounded border border-blue-500/20">
                            对齐手机端
                          </span>
                        </div>
                        <p className="setting-desc text-slate-400 dark:text-[#8b949e]">
                          支持离线秒开的旗舰等宽字体，同步作用于 Monaco 编辑器与全站代码预览
                        </p>
                      </div>

                      <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 pt-1">
                        {CODE_FONTS.map((font) => {
                          const isSelected = editorFontFamily.toUpperCase() === font.id.toUpperCase();
                          return (
                            <div
                              key={font.id}
                              onClick={() => handleFontFamilyChange(font.id)}
                              className={`group relative rounded-xl p-3 border transition-all cursor-pointer select-none flex flex-col justify-between ${
                                isSelected
                                  ? 'bg-blue-500/[0.08] dark:bg-blue-500/[0.14] border-blue-500/60 shadow-xs ring-1 ring-blue-500/30'
                                  : 'bg-white/60 dark:bg-white/[0.02] border-slate-200/80 dark:border-white/6 hover:border-slate-300 dark:hover:border-white/15 hover:bg-slate-50 dark:hover:bg-white/[0.04]'
                              }`}
                            >
                              <div>
                                <div className="flex items-center justify-between mb-1.5">
                                  <div className="flex items-center gap-2">
                                    <div
                                      className={`h-4 w-4 rounded-full flex items-center justify-center transition-colors shrink-0 ${
                                        isSelected
                                          ? 'bg-blue-600 text-white'
                                          : 'border border-slate-300 dark:border-white/20 text-transparent'
                                      }`}
                                    >
                                      <Check className="h-2.5 w-2.5 stroke-[3]" />
                                    </div>
                                    <span
                                      className={`text-xs font-bold ${
                                        isSelected ? 'text-blue-600 dark:text-blue-400' : 'text-slate-900 dark:text-slate-100'
                                      }`}
                                    >
                                      {font.displayName}
                                    </span>
                                  </div>
                                </div>

                                <p className="setting-desc text-slate-500 dark:text-slate-400 mb-2">
                                  {font.subtitle}
                                </p>
                              </div>

                              {/* 实时微晶字样预览框 */}
                              <div
                                style={{
                                  fontFamily: font.fontFamily,
                                  fontVariantLigatures: editorFontLigatures ? 'contextual common-ligatures' : 'none',
                                }}
                                className={`px-2.5 py-1.5 rounded-lg text-xs leading-normal border transition-colors truncate ${
                                  isSelected
                                    ? 'bg-white dark:bg-[#0d1117] text-slate-800 dark:text-slate-200 border-blue-500/30 shadow-2xs font-semibold'
                                    : 'bg-slate-100/70 dark:bg-white/[0.03] text-slate-600 dark:text-slate-400 border-slate-200/60 dark:border-white/5'
                                }`}
                              >
                                {font.previewCode}
                              </div>
                            </div>
                          );
                        })}
                      </div>
                    </div>
                  </div>
                </div>

                {/* 关于 SnippetStudio */}
                <div className="rounded-2xl border border-slate-200/80 dark:border-white/8 bg-gradient-to-b from-slate-50/60 to-white dark:from-white/[0.02] dark:to-transparent p-4.5 space-y-3.5">
                  <div className="flex items-center justify-between">
                    <div className="flex items-center gap-2">
                      <div className="h-2 w-2 rounded-full bg-blue-500" />
                      <h3 className="text-xs font-bold text-slate-800 dark:text-slate-200">
                        关于 SnippetStudio
                      </h3>
                    </div>
                    <span className="text-xs font-mono text-slate-400">
                      Companion v1.0.0
                    </span>
                  </div>

                  <div className="grid grid-cols-1 md:grid-cols-3 gap-2.5 text-xs">
                    <div className="rounded-xl bg-slate-100/60 dark:bg-white/[0.03] p-3 space-y-1">
                      <p className="font-bold text-slate-800 dark:text-slate-200 flex items-center gap-1">
                        <span>🛡️</span> 本地优先与安全
                      </p>
                      <p className="text-xs text-slate-500 dark:text-slate-400 leading-normal">
                        直连 GitHub 官方 API 与本地磁盘，零第三方服务器中转，数据私密掌控。
                      </p>
                    </div>

                    <div className="rounded-xl bg-slate-100/60 dark:bg-white/[0.03] p-3 space-y-1">
                      <p className="font-bold text-slate-800 dark:text-slate-200 flex items-center gap-1">
                        <span>📱</span> 多端互通协作
                      </p>
                      <p className="text-xs text-slate-500 dark:text-slate-400 leading-normal">
                        与移动端采用统一存储规范与目录结构，代码片段随时随地拉取查阅。
                      </p>
                    </div>

                    <div className="rounded-xl bg-slate-100/60 dark:bg-white/[0.03] p-3 space-y-1">
                      <p className="font-bold text-slate-800 dark:text-slate-200 flex items-center gap-1">
                        <span>⚡</span> 极致轻量极速
                      </p>
                      <p className="text-xs text-slate-500 dark:text-slate-400 leading-normal">
                        纯前端静态架构，离线依然全功能可用，毫秒级即时检索与落盘。
                      </p>
                    </div>
                  </div>

                  {/* 快捷操作与说明 */}
                  <div className="flex flex-wrap items-center justify-between gap-2 pt-2 border-t border-slate-200/50 dark:border-white/6 text-xs text-slate-500 dark:text-slate-400">
                    <div className="flex items-center gap-3">
                      <span className="flex items-center gap-1.5">
                        <Keyboard className="h-3.5 w-3.5 text-slate-400" />
                        <span className="text-xs">
                          <kbd className="apple-keycap font-mono text-[0.65rem]">Ctrl/⌘+S</kbd> 保存
                        </span>
                      </span>
                      <span className="flex items-center gap-1.5">
                        <span className="text-xs">
                          <kbd className="apple-keycap font-mono text-[0.65rem]">Ctrl/⌘+K</kbd> 搜索
                        </span>
                      </span>
                    </div>

                    <a
                      href="https://github.com/echeao/SnippetStudio"
                      target="_blank"
                      rel="noreferrer"
                      className="inline-flex items-center gap-1.5 text-xs text-blue-500 hover:text-blue-600 dark:hover:text-blue-400 font-medium transition-colors"
                    >
                      <GithubIcon className="h-3.5 w-3.5" />
                      <span>GitHub 开源主页</span>
                      <ExternalLink className="h-3 w-3" />
                    </a>
                  </div>
                </div>

                {/* 底部版权与环境小字 */}
                <div className="flex items-center justify-between text-xs text-slate-400 px-3 py-1.5 bg-slate-100/40 dark:bg-white/[0.02] rounded-xl border border-slate-200/40 dark:border-white/5">
                  <span>SnippetStudio Web · Local-First Code Manager</span>
                  <span>MIT License</span>
                </div>
              </div>
            )}
          </div>

          {/* ── 底部操作栏 ── */}
          <div className="flex items-center justify-between border-t border-slate-200/60 px-6 py-3.5 dark:border-white/8 bg-slate-50/50 dark:bg-white/[0.015]">
            <span className="text-xs text-slate-400">
              按 <kbd className="apple-keycap font-sans text-[0.68rem]">Esc</kbd> 快速关闭
            </span>
            <Button
              size="sm"
              variant="flat"
              className="rounded-xl font-semibold px-6 text-slate-700 dark:text-slate-200 bg-slate-100 hover:bg-slate-200 dark:bg-white/10 dark:hover:bg-white/15 cursor-pointer"
              onPress={closeSettingsModal}
            >
              完成
            </Button>
          </div>
      </ModalContent>
    </Modal>
  );
}

