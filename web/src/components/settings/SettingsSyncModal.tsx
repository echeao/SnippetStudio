/**
 * ========================================
 * 设置与同步中心组件 (SettingsSyncModal)
 * 工业级极客质感重构版：
 * 1. Git 云端拓扑管道卡片 (Git Node Pipeline) 与凭证收敛抽屉
 * 2. 本地代码总线 (Local Vault) 与 100% 对称的 Bento 导出磁贴
 * 3. 真实落地生产力偏好控制台 (Minimap / Tab 缩进 / 换行 / 字体)
 * 4. 三端架构规范卡片与极简关于本机徽章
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
  ChevronDown, ChevronUp, Lock, Terminal, Cpu,
  Sparkles,
} from 'lucide-react';
import { useAppStore } from '@/stores/appStore';
import {
  isFileSystemAccessSupported, pickLocalDirectory,
  exportAllToLocalVault, downloadSnippetsAsZip,
  downloadSnippetsBackupJson,
} from '@/utils/localVault';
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
  const localVaultFolderName = useAppStore((s) => s.localVaultFolderName);
  const localVaultHandle = useAppStore((s) => s.localVaultHandle);
  const isAutoLocalVaultEnabled = useAppStore((s) => s.isAutoLocalVaultEnabled);

  const isAuthenticated = useAppStore((s) => s.isAuthenticated);
  const login = useAppStore((s) => s.login);
  const loadSnippets = useAppStore((s) => s.loadSnippets);
  const updateRepoConfig = useAppStore((s) => s.updateRepoConfig);
  const setLocalVault = useAppStore((s) => s.setLocalVault);
  const unlinkLocalVault = useAppStore((s) => s.unlinkLocalVault);
  const toggleAutoLocalVault = useAppStore((s) => s.toggleAutoLocalVault);
  const logout = useAppStore((s) => s.logout);

  // ── Tab 导航与同步状态 ──
  const [activeTab, setActiveTab] = useState<TabKey>('git');
  const [isSyncing, setIsSyncing] = useState(false);
  const [syncSuccessMsg, setSyncSuccessMsg] = useState<string | null>(null);
  const [isExportingVault, setIsExportingVault] = useState(false);
  const [vaultNotice, setVaultNotice] = useState<string | null>(null);

  // ── 初次绑定 GitHub 仓库表单状态（未连接模式） ──
  const [connectToken, setConnectToken] = useState('');
  const [connectOwner, setConnectOwner] = useState('');
  const [connectRepo, setConnectRepo] = useState('snippet-studio-vault');
  const [connectBranch, setConnectBranch] = useState('main');
  const [isConnecting, setIsConnecting] = useState(false);
  const [connectError, setConnectError] = useState<string | null>(null);
  const [showTokenHelp, setShowTokenHelp] = useState(false);

  // ── Git 配置表单与高级抽屉展开状态（已连接模式） ──
  const [isCredentialsOpen, setIsCredentialsOpen] = useState(false);
  const [branchInput, setBranchInput] = useState(repoConfig?.branch || 'main');
  const [tokenInput, setTokenInput] = useState(repoConfig?.token || '');
  const [isTokenVisible, setIsTokenVisible] = useState(false);
  const [isUpdatingConfig, setIsUpdatingConfig] = useState(false);
  const [configError, setConfigError] = useState<string | null>(null);
  const [configSuccess, setConfigSuccess] = useState(false);
  const [isConfirmingLogout, setIsConfirmingLogout] = useState(false);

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

  const handleMinimapToggle = () => {
    const next = !editorMinimap;
    setEditorMinimap(next);
    try {
      localStorage.setItem('snippet-studio-editor-minimap', String(next));
      window.dispatchEvent(new Event('snippet-studio-editor-prefs-changed'));
    } catch { /* 忽略 */ }
  };

  const handleTabSizeChange = (size: number) => {
    setEditorTabSize(size);
    try {
      localStorage.setItem('snippet-studio-editor-tabsize', String(size));
      window.dispatchEvent(new Event('snippet-studio-editor-prefs-changed'));
    } catch { /* 忽略 */ }
  };

  const handleWordWrapToggle = () => {
    const next = editorWordWrap === 'on' ? 'off' : 'on';
    setEditorWordWrap(next);
    try {
      localStorage.setItem('snippet-studio-editor-wordwrap', next);
      window.dispatchEvent(new Event('snippet-studio-editor-prefs-changed'));
    } catch { /* 忽略 */ }
  };

  /** 格式化最后同步时间 */
  const formatLastSync = (ts: number | null) => {
    if (!ts) return '尚未全量同步';
    const diff = Date.now() - ts;
    const minutes = Math.floor(diff / 60000);
    if (minutes < 1) return '刚刚完成';
    if (minutes < 60) return `${minutes} 分钟前`;
    const hours = Math.floor(minutes / 3600000);
    if (hours < 24) return `${hours} 小时前`;
    return new Date(ts).toLocaleString('zh-CN', {
      month: '2-digit', day: '2-digit', hour: '2-digit', minute: '2-digit',
    });
  };

  /** 处理立即与云端同步 */
  const handleSyncCloud = async () => {
    setIsSyncing(true);
    setSyncSuccessMsg(null);
    try {
      await loadSnippets();
      setSyncSuccessMsg('云端双向同步完成，已拉取最新代码');
      setTimeout(() => setSyncSuccessMsg(null), 3000);
    } catch {
      // 错误由 store 统一捕获
    } finally {
      setIsSyncing(false);
    }
  };

  /** 处理初次或重新绑定连接 GitHub 仓库 */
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
      setSyncSuccessMsg('GitHub 仓库连接成功，已开启双向云端漫游！');
      setTimeout(() => setSyncSuccessMsg(null), 3000);
    } catch (e: unknown) {
      setConnectError(e instanceof Error ? e.message : '连接 GitHub 失败，请核对 Token 权限与仓库信息');
    } finally {
      setIsConnecting(false);
    }
  };

  /** 处理更新 Git 配置（如切换分支） */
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
        setIsCredentialsOpen(false); // 保存成功后优雅自动收起
      }, 1500);
    } catch (e: unknown) {
      setConfigError(e instanceof Error ? e.message : '更新配置失败');
    } finally {
      setIsUpdatingConfig(false);
    }
  };

  /** 挂载本地物理代码文件夹 */
  const handleMountDirectory = async () => {
    try {
      const handle = await pickLocalDirectory();
      setLocalVault(handle, handle.name);
      setVaultNotice(`成功挂载本地文件夹：${handle.name}`);
      setTimeout(() => setVaultNotice(null), 3500);
    } catch (e: unknown) {
      if (e instanceof Error && e.name !== 'AbortError') {
        setVaultNotice(`挂载失败: ${e.message}`);
      }
    }
  };

  /** 一键物理落盘至挂载文件夹 */
  const handleExportToVault = async () => {
    if (!localVaultHandle) return;
    setIsExportingVault(true);
    setVaultNotice(null);
    try {
      const count = await exportAllToLocalVault(localVaultHandle, snippets);
      setVaultNotice(`已成功将 ${count} 个代码片段物理落盘到 ${localVaultFolderName}`);
      setTimeout(() => setVaultNotice(null), 4000);
    } catch (e: unknown) {
      setVaultNotice(`落盘失败: ${e instanceof Error ? e.message : '未知错误'}`);
    } finally {
      setIsExportingVault(false);
    }
  };

  const fsSupported = isFileSystemAccessSupported();

  return (
    <Modal isOpen={isSettingsModalOpen} onOpenChange={closeSettingsModal} size="xl">
      <ModalContent>
        <div className="-m-6 flex flex-col overflow-hidden rounded-2xl">
        {/* ── 顶部标题栏：晶体极光中枢 ── */}
        <div className="flex items-center justify-between border-b border-slate-200/70 dark:border-white/8 px-6 py-4.5 select-none bg-gradient-to-r from-slate-50/70 via-white to-slate-50/70 dark:from-white/[0.03] dark:via-transparent dark:to-white/[0.03]">
          <div className="flex items-center gap-3.5">
            {/* 呼吸感流体渐变双层晶体底座 */}
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-2xl bg-gradient-to-br from-blue-500/25 via-blue-500/15 to-indigo-500/25 ring-1 ring-blue-500/35 shadow-md shadow-blue-500/15">
              <Cloud className="h-5 w-5 text-blue-600 dark:text-blue-400 drop-shadow-xs" />
            </div>
            <div>
              <div className="flex items-center gap-2.5">
                <h2 className="text-base font-extrabold text-slate-900 dark:text-white tracking-tight">
                  设置与同步中心
                </h2>
                <span className="inline-flex items-center gap-1.5 rounded-full bg-blue-500/10 px-2.5 py-0.5 text-[0.68rem] font-bold text-blue-600 dark:text-blue-400 ring-1 ring-blue-500/25">
                  <span className="h-1.5 w-1.5 rounded-full bg-blue-500 animate-pulse" />
                  Dual-Sync v1.0
                </span>
              </div>
              <p className="text-[0.72rem] text-slate-400 dark:text-slate-500 mt-0.5 font-medium leading-normal">
                GitHub 云端资产与本地磁盘物理落地管线控制台
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={closeSettingsModal}
            className="crystal-press p-2 rounded-xl text-slate-400 hover:text-slate-700 hover:bg-slate-100 dark:hover:text-slate-200 dark:hover:bg-white/10 transition-all cursor-pointer"
          >
            <X className="h-4.5 w-4.5" />
          </button>
        </div>

        {/* ── 顶栏 Tab 切换器：极光悬浮药丸岛 ── */}
        <div className="px-6 py-3 border-b border-slate-200/60 dark:border-white/8 bg-slate-50/50 dark:bg-white/[0.015] select-none">
          <div className="inline-flex items-center p-1.5 rounded-2xl bg-slate-200/60 dark:bg-white/[0.06] backdrop-blur-xl ring-1 ring-slate-300/60 dark:ring-white/10 gap-1.5 shadow-inner">
            <button
              type="button"
              onClick={() => setActiveTab('git')}
              className={`flex items-center gap-2 px-4 py-2 text-xs font-bold rounded-xl transition-all duration-200 cursor-pointer ${
                activeTab === 'git'
                  ? 'bg-white text-blue-600 shadow-md shadow-slate-300/50 dark:bg-blue-600 dark:text-white dark:shadow-blue-500/40 ring-1 ring-slate-200/60 dark:ring-0 scale-[1.02]'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white hover:bg-white/40 dark:hover:bg-white/5'
              }`}
            >
              <Cloud className="h-4 w-4" />
              <span>Git 云端中枢</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveTab('vault')}
              className={`flex items-center gap-2 px-4 py-2 text-xs font-bold rounded-xl transition-all duration-200 cursor-pointer ${
                activeTab === 'vault'
                  ? 'bg-white text-blue-600 shadow-md shadow-slate-300/50 dark:bg-blue-600 dark:text-white dark:shadow-blue-500/40 ring-1 ring-slate-200/60 dark:ring-0 scale-[1.02]'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white hover:bg-white/40 dark:hover:bg-white/5'
              }`}
            >
              <HardDrive className="h-4 w-4" />
              <span>本地代码总线 (Local Vault)</span>
            </button>

            <button
              type="button"
              onClick={() => setActiveTab('preferences')}
              className={`flex items-center gap-2 px-4 py-2 text-xs font-bold rounded-xl transition-all duration-200 cursor-pointer ${
                activeTab === 'preferences'
                  ? 'bg-white text-blue-600 shadow-md shadow-slate-300/50 dark:bg-blue-600 dark:text-white dark:shadow-blue-500/40 ring-1 ring-slate-200/60 dark:ring-0 scale-[1.02]'
                  : 'text-slate-600 dark:text-slate-400 hover:text-slate-900 dark:hover:text-white hover:bg-white/40 dark:hover:bg-white/5'
              }`}
            >
              <Sliders className="h-4 w-4" />
              <span>偏好与关于</span>
            </button>
          </div>
        </div>

        {/* ── 主体面板滚动视窗 ── */}
        <div className="p-6 max-h-[66vh] overflow-y-auto space-y-4">
          {/* ════════ Tab 1: Git 云端中枢 ════════ */}
          {activeTab === 'git' && (
            <div className="space-y-4">
              {!isAuthenticated || !repoConfig ? (
                /* ── 未连接状态：引导录入与绑定 GitHub 仓库 ── */
                <div className="space-y-4">
                  {/* Hero 卡片 */}
                  <div className="relative overflow-hidden rounded-2xl border border-slate-200/80 bg-gradient-to-b from-slate-50/80 to-white dark:from-white/[0.04] dark:to-transparent dark:border-white/8 p-5 shadow-xs">
                    <div className="pointer-events-none absolute -right-12 -top-12 h-36 w-36 rounded-full bg-blue-500/10 blur-2xl" />
                    <div className="flex items-start gap-3.5">
                      <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-2xl bg-blue-500/10 text-blue-600 dark:text-blue-400 ring-1 ring-blue-500/20">
                        <Cloud className="h-6 w-6" />
                      </div>
                      <div className="flex-1 min-w-0">
                        <div className="flex items-center gap-2">
                          <h3 className="text-sm font-bold text-slate-900 dark:text-slate-100">
                            连接 GitHub 仓库 · 开启云端漫游
                          </h3>
                          <span className="inline-flex items-center gap-1 rounded-full bg-amber-500/10 px-2 py-0.5 text-[0.65rem] font-bold text-amber-600 dark:text-amber-400 border border-amber-500/20">
                            离线工作模式
                          </span>
                        </div>
                        <p className="mt-1 text-xs text-slate-500 dark:text-slate-400 leading-relaxed">
                          当前为纯本地免登录模式，所有新建和编辑的代码片段均安全存留在本地。绑定 GitHub 仓库后，即可与手机端保持双向自动漫游与版本安全备份。
                        </p>
                      </div>
                    </div>
                  </div>

                  {/* 凭据与仓库配置卡片 */}
                  <div className="rounded-2xl border border-slate-200/80 dark:border-white/8 bg-white/60 dark:bg-white/[0.02] p-5 space-y-4">
                    <div className="flex items-center justify-between">
                      <div className="flex items-center gap-2">
                        <Lock className="h-4 w-4 text-blue-500" />
                        <h4 className="text-xs font-bold text-slate-800 dark:text-slate-200">
                          GitHub 鉴权与目标仓库配对
                        </h4>
                      </div>
                      <button
                        type="button"
                        onClick={() => setShowTokenHelp(!showTokenHelp)}
                        className="text-[0.72rem] text-blue-500 hover:text-blue-600 dark:hover:text-blue-400 font-medium cursor-pointer"
                      >
                        {showTokenHelp ? '收起 Token 指南' : '如何获取 Token？'}
                      </button>
                    </div>

                    {showTokenHelp && (
                      <div className="rounded-xl bg-slate-100/80 dark:bg-white/[0.04] p-3.5 text-xs text-slate-600 dark:text-slate-300 space-y-1.5 border border-slate-200/60 dark:border-white/6">
                        <p className="font-semibold text-slate-900 dark:text-white">获取个人访问令牌 (PAT) 步骤：</p>
                        <ol className="list-decimal pl-4 space-y-1 text-[0.72rem] text-slate-500 dark:text-slate-400">
                          <li>进入 GitHub 网页 → 点击右上角头像 → Settings</li>
                          <li>拉到底部进入 Developer Settings → Personal access tokens → Tokens (classic)</li>
                          <li>点击 Generate new token，勾选核心的 <code className="bg-slate-200 dark:bg-white/10 px-1 rounded text-blue-500 font-mono">repo</code> 权限</li>
                          <li>生成后复制以 <code className="font-mono text-emerald-500">ghp_</code> 开头的 Token 粘贴至下方</li>
                        </ol>
                      </div>
                    )}

                    <div className="space-y-3">
                      <div className="relative">
                        <Input
                          size="sm"
                          label="Personal Access Token (PAT)"
                          placeholder="ghp_xxxxxxxxxxxxxxxx"
                          type={isTokenVisible ? 'text' : 'password'}
                          value={connectToken}
                          onValueChange={(v) => { setConnectToken(v); setConnectError(null); }}
                          description="凭证密文存储在浏览器本地沙箱，绝不上报任何三方服务器"
                          isRequired
                        />
                        <button
                          type="button"
                          onClick={() => setIsTokenVisible(!isTokenVisible)}
                          className="absolute right-3 top-8 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 cursor-pointer"
                        >
                          {isTokenVisible ? <EyeOff className="h-3.5 w-3.5" /> : <Eye className="h-3.5 w-3.5" />}
                        </button>
                      </div>

                      <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                        <Input
                          size="sm"
                          label="仓库所有者 (Owner)"
                          placeholder="你的 GitHub 用户名"
                          value={connectOwner}
                          onValueChange={(v) => { setConnectOwner(v); setConnectError(null); }}
                          startContent={<span className="text-[0.72rem] text-slate-400">github.com/</span>}
                          isRequired
                        />

                        <Input
                          size="sm"
                          label="仓库名称 (Repo)"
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

                    <div className="flex justify-end pt-1">
                      <Button
                        size="md"
                        color="primary"
                        onPress={handleConnectRepo}
                        isLoading={isConnecting}
                        isDisabled={isConnecting || !connectToken.trim() || !connectOwner.trim() || !connectRepo.trim()}
                        className="rounded-xl font-bold shadow-md shadow-blue-500/20 px-6 cursor-pointer"
                        startContent={!isConnecting && <Cloud className="h-4 w-4" />}
                      >
                        {isConnecting ? '正在校验并连接 GitHub...' : '立即验证并连接仓库'}
                      </Button>
                    </div>
                  </div>
                </div>
              ) : (
                /* ── 已连接状态：拓扑管道卡片 + 高级修改抽屉 + 登出 ── */
                <>
                  {/* Git 拓扑节点管道卡片 (Git Pipeline Card) */}
                  <div className="relative overflow-hidden rounded-2xl border border-slate-200/80 bg-gradient-to-b from-slate-50/80 to-white dark:from-white/[0.04] dark:to-transparent dark:border-white/8 p-5 shadow-xs">
                    {/* 装饰性极光光斑 */}
                    <div className="pointer-events-none absolute -right-12 -top-12 h-36 w-36 rounded-full bg-blue-500/10 blur-2xl" />

                    <div className="flex items-start justify-between gap-4">
                      <div className="flex items-center gap-3">
                        {/* GitHub 头像或官方徽标 */}
                        <div className="relative">
                          {avatarUrl ? (
                            <img
                              src={avatarUrl}
                              alt={username}
                              className="h-11 w-11 rounded-2xl object-cover ring-2 ring-blue-500/30"
                            />
                          ) : (
                            <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-blue-500/10 text-blue-600 dark:text-blue-400">
                              <Cloud className="h-6 w-6" />
                            </div>
                          )}
                          <span className="absolute -bottom-0.5 -right-0.5 flex h-3.5 w-3.5">
                            <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-emerald-400 opacity-75" />
                            <span className="relative inline-flex rounded-full h-3.5 w-3.5 bg-emerald-500 border-2 border-white dark:border-slate-900" />
                          </span>
                        </div>

                        <div>
                          <div className="flex items-center gap-2">
                            <span className="font-mono text-sm font-bold text-slate-900 dark:text-slate-100 tracking-tight">
                              {repoConfig?.owner} / {repoConfig?.repo}
                            </span>
                            <span className="inline-flex items-center gap-1 rounded-full bg-emerald-500/10 px-2 py-0.5 text-[0.65rem] font-bold text-emerald-600 dark:text-emerald-400 border border-emerald-500/20">
                              已互联
                            </span>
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

                      {/* 同步动作按钮 */}
                      <Button
                        size="sm"
                        color="primary"
                        className="crystal-press font-semibold shadow-md shadow-blue-500/15 rounded-xl cursor-pointer"
                        startContent={<RefreshCw className={`h-3.5 w-3.5 ${isSyncing ? 'animate-spin' : ''}`} />}
                        onPress={handleSyncCloud}
                        isLoading={isSyncing}
                      >
                        立即全量同步
                      </Button>
                    </div>

                    {syncSuccessMsg && (
                      <div className="mt-3.5 flex items-center gap-2 text-xs text-emerald-600 dark:text-emerald-400 bg-emerald-500/10 p-2.5 rounded-xl border border-emerald-500/20 animate-fade-in">
                        <CheckCircle2 className="h-4 w-4 shrink-0" />
                        <span>{syncSuccessMsg}</span>
                      </div>
                    )}
                  </div>

                  {/* 凭据与分支高级设置（可折叠抽屉） */}
                  <div className="rounded-2xl border border-slate-200/70 dark:border-white/6 bg-slate-50/40 dark:bg-white/[0.02] overflow-hidden transition-all">
                    <button
                      type="button"
                      onClick={() => setIsCredentialsOpen(!isCredentialsOpen)}
                      className="w-full flex items-center justify-between px-4.5 py-3 text-left hover:bg-slate-100/60 dark:hover:bg-white/[0.03] transition-colors cursor-pointer"
                    >
                      <div className="flex items-center gap-2">
                        <Lock className="h-4 w-4 text-slate-400" />
                        <span className="text-xs font-bold text-slate-700 dark:text-slate-300">
                          高级设置：目标分支与访问令牌 (PAT)
                        </span>
                      </div>
                      <div className="flex items-center gap-1.5 text-xs text-slate-400">
                        <span className="text-[0.72rem]">{isCredentialsOpen ? '收起配置' : '修改配置'}</span>
                        {isCredentialsOpen ? <ChevronUp className="h-3.5 w-3.5" /> : <ChevronDown className="h-3.5 w-3.5" />}
                      </div>
                    </button>

                    {isCredentialsOpen && (
                      <div className="border-t border-slate-200/60 dark:border-white/6 p-4.5 space-y-3.5 bg-white/60 dark:bg-black/20">
                        <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                          <Input
                            size="sm"
                            label="目标分支 (Branch)"
                            placeholder="如 main 或 dev"
                            value={branchInput}
                            onValueChange={setBranchInput}
                            description="切换后将自动拉取该分支最新代码"
                          />

                          <div className="relative">
                            <Input
                              size="sm"
                              label="Personal Access Token (PAT)"
                              type={isTokenVisible ? 'text' : 'password'}
                              value={tokenInput}
                              onValueChange={setTokenInput}
                              description="仅密文保存在本地浏览器沙箱"
                            />
                            <button
                              type="button"
                              onClick={() => setIsTokenVisible(!isTokenVisible)}
                              className="absolute right-3 top-8 text-slate-400 hover:text-slate-600 dark:hover:text-slate-200 cursor-pointer"
                            >
                              {isTokenVisible ? <EyeOff className="h-3.5 w-3.5" /> : <Eye className="h-3.5 w-3.5" />}
                            </button>
                          </div>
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
                            <span>仓库分支与凭证已更新并校验通过！</span>
                          </div>
                        )}

                        <div className="flex justify-end pt-1">
                          <Button
                            size="sm"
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

                  {/* 危险区：克制优雅的登出防护条 */}
                  <div className="flex items-center justify-between rounded-xl px-4 py-3 bg-slate-100/50 dark:bg-white/[0.02] border border-slate-200/50 dark:border-white/5">
                    <div>
                      <p className="text-xs font-semibold text-slate-700 dark:text-slate-300">
                        当前账号：<span className="font-mono text-blue-500">{username}</span>
                      </p>
                      <p className="text-[0.68rem] text-slate-400">
                        如需切换 GitHub 账号或重新配对仓库，可断开当前连接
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
                          确认断开并退出
                        </Button>
                      </div>
                    ) : (
                      <Button
                        size="sm"
                        variant="flat"
                        color="danger"
                        className="crystal-press rounded-xl text-xs font-semibold cursor-pointer"
                        startContent={<LogOut className="h-3.5 w-3.5" />}
                        onPress={() => setIsConfirmingLogout(true)}
                      >
                        断开 GitHub 连接
                      </Button>
                    )}
                  </div>
                </>
              )}
            </div>
          )}

          {/* ════════ Tab 2: 本地代码总线 (Local Vault) ════════ */}
          {activeTab === 'vault' && (
            <div className="space-y-4">
              {/* 物理磁盘挂载中枢 */}
              <div className="rounded-2xl border border-slate-200/80 dark:border-white/8 bg-gradient-to-b from-slate-50/80 to-white dark:from-white/[0.04] dark:to-transparent p-5 shadow-xs space-y-4">
                <div className="flex items-center justify-between gap-3">
                  <div className="flex items-center gap-2.5 min-w-0">
                    <div className="flex h-8 w-8 shrink-0 items-center justify-center rounded-xl bg-blue-500/10 text-blue-500 ring-1 ring-blue-500/25">
                      <HardDrive className="h-4 w-4" />
                    </div>
                    <div className="min-w-0">
                      <h3 className="text-xs font-bold text-slate-900 dark:text-slate-100 truncate">
                        本地物理目录挂载 (W3C File System Access)
                      </h3>
                      <p className="text-[0.68rem] text-slate-400 truncate">
                        直接授权电脑真实磁盘目录，编辑或新建片段时以真实源码文件（.kt / .ts）无缝物理落盘
                      </p>
                    </div>
                  </div>
                  {localVaultFolderName ? (
                    <span className="shrink-0 whitespace-nowrap inline-flex items-center gap-1 rounded-full bg-blue-500/10 px-2.5 py-0.5 text-[0.68rem] font-bold text-blue-600 dark:text-blue-400 border border-blue-500/20">
                      已挂载
                    </span>
                  ) : (
                    <span className="shrink-0 whitespace-nowrap inline-flex items-center gap-1 rounded-full bg-slate-200/60 dark:bg-white/10 px-2.5 py-0.5 text-[0.68rem] font-medium text-slate-500 dark:text-slate-400">
                      待授权
                    </span>
                  )}
                </div>

                {fsSupported ? (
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
                          <Button
                            size="sm"
                            color="primary"
                            className="crystal-press rounded-xl text-xs font-semibold shadow-xs"
                            startContent={<Download className="h-3.5 w-3.5" />}
                            onPress={handleExportToVault}
                            isLoading={isExportingVault}
                          >
                            立即全量落盘
                          </Button>
                          <Button
                            size="sm"
                            variant="light"
                            color="danger"
                            className="rounded-xl text-xs font-medium text-rose-500 hover:bg-rose-500/10"
                            onPress={unlinkLocalVault}
                          >
                            解绑
                          </Button>
                        </div>
                      </div>
                    ) : (
                      <Button
                        color="primary"
                        className="crystal-press font-semibold rounded-xl shadow-md shadow-blue-500/15"
                        startContent={<FolderOpen className="h-4 w-4" />}
                        onPress={handleMountDirectory}
                      >
                        选择电脑本地代码目录进行挂载
                      </Button>
                    )}

                    {localVaultFolderName && (
                      <div className="flex items-center justify-between pt-1 border-t border-slate-200/50 dark:border-white/5">
                        <div>
                          <p className="text-xs font-bold text-slate-800 dark:text-slate-200">
                            保存时自动物理落盘
                          </p>
                          <p className="text-[0.68rem] text-slate-400">
                            开启后，每当在网页端保存片段，将在本地磁盘同步原样生成对应源码文件
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={toggleAutoLocalVault}
                          className={`apple-press-sm relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 focus:outline-hidden ${
                            isAutoLocalVaultEnabled ? 'bg-blue-600 shadow-xs shadow-blue-500/30' : 'bg-slate-300 dark:bg-white/20'
                          }`}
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

              {/* 导出与备份对等 Bento 磁贴 (100% 对称设计) */}
              <div className="space-y-2.5">
                <div className="flex items-center justify-between px-1">
                  <h3 className="text-xs font-bold text-slate-800 dark:text-slate-200">
                    全量物理源码包导出与备份 (100% 浏览器全覆盖)
                  </h3>
                  <span className="text-[0.68rem] text-slate-400">零依赖 · 即下即用</span>
                </div>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
                  {/* Bento 1: ZIP 源码包 */}
                  <div className="group relative rounded-2xl border border-slate-200/80 dark:border-white/8 bg-gradient-to-b from-slate-50/50 to-white dark:from-white/[0.02] dark:to-transparent p-4 flex flex-col justify-between gap-3.5 hover:border-emerald-500/40 transition-colors shadow-xs">
                    <div>
                      <div className="flex items-center gap-2.5">
                        <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-emerald-500/10 text-emerald-600 dark:text-emerald-400 ring-1 ring-emerald-500/25">
                          <Download className="h-4 w-4" />
                        </div>
                        <div>
                          <h4 className="text-xs font-bold text-slate-900 dark:text-slate-100">
                            一键导出 ZIP 源码包
                          </h4>
                          <span className="text-[0.65rem] text-emerald-600 dark:text-emerald-400 font-medium">多级真实代码目录树</span>
                        </div>
                      </div>
                      <p className="text-[0.7rem] text-slate-400 mt-2 leading-relaxed">
                        按真实多级文件夹树（如 <code className="font-mono text-emerald-600 dark:text-emerald-400">snippets/android/</code>）打包为标准压缩包直接下载。
                      </p>
                    </div>
                    <Button
                      size="sm"
                      className="crystal-press font-semibold rounded-xl bg-emerald-500/10 text-emerald-700 dark:text-emerald-300 hover:bg-emerald-500/20 border border-emerald-500/20"
                      startContent={<Download className="h-3.5 w-3.5" />}
                      onPress={() => downloadSnippetsAsZip(snippets)}
                    >
                      下载全部源码 ZIP ({snippets.length} 个文件)
                    </Button>
                  </div>

                  {/* Bento 2: JSON 全量快照备份 */}
                  <div className="group relative rounded-2xl border border-slate-200/80 dark:border-white/8 bg-gradient-to-b from-slate-50/50 to-white dark:from-white/[0.02] dark:to-transparent p-4 flex flex-col justify-between gap-3.5 hover:border-blue-500/40 transition-colors shadow-xs">
                    <div>
                      <div className="flex items-center gap-2.5">
                        <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-blue-500/10 text-blue-600 dark:text-blue-400 ring-1 ring-blue-500/25">
                          <ShieldCheck className="h-4 w-4" />
                        </div>
                        <div>
                          <h4 className="text-xs font-bold text-slate-900 dark:text-slate-100">
                            导出全量 JSON 备份
                          </h4>
                          <span className="text-[0.65rem] text-blue-600 dark:text-blue-400 font-medium">包含元数据与星标状态</span>
                        </div>
                      </div>
                      <p className="text-[0.7rem] text-slate-400 mt-2 leading-relaxed">
                        包含代码全文、标签、星标及文件夹完整元数据索引结构，支持快速灾备还原。
                      </p>
                    </div>
                    <Button
                      size="sm"
                      className="crystal-press font-semibold rounded-xl bg-blue-500/10 text-blue-700 dark:text-blue-300 hover:bg-blue-500/20 border border-blue-500/20"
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

          {/* ════════ Tab 3: 偏好与关于 ════════ */}
          {activeTab === 'preferences' && (
            <div className="space-y-4">
              {/* 编辑器核心开发偏好控制台 */}
              <div className="rounded-2xl border border-slate-200/80 dark:border-white/8 bg-gradient-to-b from-slate-50/80 to-white dark:from-white/[0.04] dark:to-transparent p-4.5 shadow-xs space-y-3">
                <div className="flex items-center gap-2 border-b border-slate-200/50 dark:border-white/6 pb-2.5">
                  <Terminal className="h-4 w-4 text-blue-500" />
                  <h3 className="text-xs font-bold text-slate-900 dark:text-slate-100">
                    Monaco 代码编辑器偏好设置
                  </h3>
                </div>

                <div className="divide-y divide-slate-200/50 dark:divide-white/6 text-xs">
                  {/* 代码小地图开关 */}
                  <div className="flex items-center justify-between py-2.5">
                    <div>
                      <p className="font-semibold text-slate-800 dark:text-slate-200">代码缩略图 (Minimap)</p>
                      <p className="text-[0.68rem] text-slate-400">在编辑器右侧展示全局代码微缩轮廓导航</p>
                    </div>
                    <button
                      type="button"
                      onClick={handleMinimapToggle}
                      className={`apple-press-sm relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 focus:outline-hidden ${
                        editorMinimap ? 'bg-blue-600 shadow-xs shadow-blue-500/30' : 'bg-slate-300 dark:bg-white/20'
                      }`}
                    >
                      <span
                        className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow-md ring-0 transition-transform duration-200 ${
                          editorMinimap ? 'translate-x-5' : 'translate-x-0'
                        }`}
                      />
                    </button>
                  </div>

                  {/* Tab 缩进空格 */}
                  <div className="flex items-center justify-between py-2.5">
                    <div>
                      <p className="font-semibold text-slate-800 dark:text-slate-200">Tab 缩进空格 (Tab Size)</p>
                      <p className="text-[0.68rem] text-slate-400">设定代码缩进与排版空格量级</p>
                    </div>
                    <div className="flex items-center gap-1 rounded-xl bg-slate-200/60 dark:bg-white/10 p-1">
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

                  {/* 自动换行 */}
                  <div className="flex items-center justify-between py-2.5">
                    <div>
                      <p className="font-semibold text-slate-800 dark:text-slate-200">自动折行 (Word Wrap)</p>
                      <p className="text-[0.68rem] text-slate-400">超出编辑视窗边界的代码行自动平滑折行显示</p>
                    </div>
                    <button
                      type="button"
                      onClick={handleWordWrapToggle}
                      className={`apple-press-sm relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 focus:outline-hidden ${
                        editorWordWrap === 'on' ? 'bg-blue-600 shadow-xs shadow-blue-500/30' : 'bg-slate-300 dark:bg-white/20'
                      }`}
                    >
                      <span
                        className={`pointer-events-none inline-block h-5 w-5 transform rounded-full bg-white shadow-md ring-0 transition-transform duration-200 ${
                          editorWordWrap === 'on' ? 'translate-x-5' : 'translate-x-0'
                        }`}
                      />
                    </button>
                  </div>
                </div>
              </div>

              {/* 架构说明卡片 */}
              <div className="rounded-2xl border border-slate-200/80 dark:border-white/8 bg-gradient-to-b from-slate-50/60 to-white dark:from-white/[0.02] dark:to-transparent p-4.5 space-y-3">
                <div className="flex items-center gap-2">
                  <Cpu className="h-4 w-4 text-emerald-500" />
                  <h3 className="text-xs font-bold text-slate-800 dark:text-slate-200">
                    多端资产互通与架构契约
                  </h3>
                </div>

                <div className="grid grid-cols-1 gap-2 text-xs">
                  <div className="flex items-start gap-2.5 rounded-xl bg-slate-100/60 dark:bg-white/[0.03] p-2.5">
                    <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-lg bg-blue-500/10 text-blue-600 font-bold text-[0.65rem]">1</span>
                    <div>
                      <strong className="text-slate-800 dark:text-slate-200">统一数据契约</strong>：Web 伴侣端与 Xiaomi 17 手机端直接读写 GitHub 结构化仓库，文件与索引规范完全互通。
                    </div>
                  </div>

                  <div className="flex items-start gap-2.5 rounded-xl bg-slate-100/60 dark:bg-white/[0.03] p-2.5">
                    <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-lg bg-emerald-500/10 text-emerald-600 font-bold text-[0.65rem]">2</span>
                    <div>
                      <strong className="text-slate-800 dark:text-slate-200">双轨物理落盘</strong>：手机端使用 Android SAF 框架，电脑端使用 W3C File System Access API 与规范 ZIP，源码全量驻留磁盘。
                    </div>
                  </div>

                  <div className="flex items-start gap-2.5 rounded-xl bg-slate-100/60 dark:bg-white/[0.03] p-2.5">
                    <span className="flex h-5 w-5 shrink-0 items-center justify-center rounded-lg bg-purple-500/10 text-purple-600 font-bold text-[0.65rem]">3</span>
                    <div>
                      <strong className="text-slate-800 dark:text-slate-200">零服务中间人</strong>：所有通信直接发生在终端与 GitHub 官方 REST API 之间，零中间服务器存储，隐私绝对安全。
                    </div>
                  </div>
                </div>
              </div>

              {/* 优雅的关于本机微型徽章 */}
              <div className="flex items-center justify-between text-[0.72rem] text-slate-400 px-3 py-1 bg-slate-100/40 dark:bg-white/[0.02] rounded-xl border border-slate-200/40 dark:border-white/5">
                <span className="flex items-center gap-1.5 font-mono">
                  <Sparkles className="h-3 w-3 text-blue-500" />
                  Snippet Studio Companion v1.0.0 (120Hz)
                </span>
                <span>当前环境：W3C + GitHub Rest API</span>
              </div>
            </div>
          )}
        </div>

        {/* ── 底部操作栏 ── */}
        <div className="flex items-center justify-between border-t border-slate-200/60 px-6 py-3.5 dark:border-white/8 bg-slate-50/50 dark:bg-white/[0.015]">
          <span className="text-[0.7rem] text-slate-400">
            按 <kbd className="apple-keycap font-sans text-[0.68rem]">Esc</kbd> 快速关闭
          </span>
          <Button
            size="sm"
            color="primary"
            variant="flat"
            className="crystal-press rounded-xl font-semibold px-5"
            onPress={closeSettingsModal}
          >
            完成并关闭
          </Button>
        </div>
        </div>
      </ModalContent>
    </Modal>
  );
}
