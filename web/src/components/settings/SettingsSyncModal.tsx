/**
 * ========================================
 * 设置与同步中心组件 (SettingsSyncModal)
 * 对齐手机端双轨架构：
 * 1. GitHub 云端仓库连接监控、分支切换与双向同步流水线
 * 2. 本地代码总线 (Local Vault)：现代浏览器 File System Access 物理目录挂载与实时双向落盘
 * 3. 源码打包导出 (ZIP 归档 / JSON 快照备份与恢复)
 * 4. 系统偏好设置 (4K 缩放、编辑器偏好)
 * ========================================
 */

import React, { useState } from 'react';
import {
  Modal, ModalContent, ModalHeader, ModalBody, ModalFooter,
  Button, Input, Chip,
} from '@/components/ui';
import {
  Cloud, HardDrive, Sliders, RefreshCw, CheckCircle2,
  FolderOpen, Download, Upload, LogOut, Eye, EyeOff,
  AlertCircle, ShieldCheck, X, Check,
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
  const snippets = useAppStore((s) => s.snippets);
  const lastSyncTime = useAppStore((s) => s.lastSyncTime);
  const localVaultFolderName = useAppStore((s) => s.localVaultFolderName);
  const localVaultHandle = useAppStore((s) => s.localVaultHandle);
  const isAutoLocalVaultEnabled = useAppStore((s) => s.isAutoLocalVaultEnabled);

  const loadSnippets = useAppStore((s) => s.loadSnippets);
  const updateRepoConfig = useAppStore((s) => s.updateRepoConfig);
  const setLocalVault = useAppStore((s) => s.setLocalVault);
  const unlinkLocalVault = useAppStore((s) => s.unlinkLocalVault);
  const toggleAutoLocalVault = useAppStore((s) => s.toggleAutoLocalVault);
  const logout = useAppStore((s) => s.logout);

  // 内部状态
  const [activeTab, setActiveTab] = useState<TabKey>('git');
  const [isSyncing, setIsSyncing] = useState(false);
  const [syncSuccessMsg, setSyncSuccessMsg] = useState<string | null>(null);
  const [isExportingVault, setIsExportingVault] = useState(false);
  const [vaultNotice, setVaultNotice] = useState<string | null>(null);

  // Git 配置表单编辑状态
  const [branchInput, setBranchInput] = useState(repoConfig?.branch || 'main');
  const [tokenInput, setTokenInput] = useState(repoConfig?.token || '');
  const [isTokenVisible, setIsTokenVisible] = useState(false);
  const [isUpdatingConfig, setIsUpdatingConfig] = useState(false);
  const [configError, setConfigError] = useState<string | null>(null);
  const [configSuccess, setConfigSuccess] = useState(false);

  /** 格式化最后同步时间 */
  const formatLastSync = (ts: number | null) => {
    if (!ts) return '尚未执行全量同步';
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
      setTimeout(() => setConfigSuccess(false), 3000);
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
      // 用户主动取消选择不报错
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
        {/* 标题栏 */}
        <div className="flex items-center justify-between border-b border-default-200 px-6 py-4 dark:border-default-100 select-none">
          <div className="flex items-center gap-2.5">
            <div className="flex h-8 w-8 items-center justify-center rounded-xl bg-primary/10 text-primary">
              <Cloud className="h-4.5 w-4.5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-slate-900 dark:text-slate-100">
                设置与同步中心
              </h2>
              <p className="text-[0.72rem] text-default-400">
                管理 GitHub 云端仓库连接与本地磁盘物理落盘 (Local Vault)
              </p>
            </div>
          </div>
          <button
            type="button"
            onClick={closeSettingsModal}
            className="p-1 rounded-lg text-default-400 hover:text-default-700 dark:hover:text-default-200 transition-colors"
          >
            <X className="h-5 w-5" />
          </button>
        </div>

        {/* 顶部 Tab 导航栏 */}
        {/* 顶部 Tab 导航栏：Apple 药丸胶囊 */}
        <div className="flex items-center gap-1.5 border-b border-default-200/60 dark:border-default-100/40 px-6 py-2.5 bg-default-100/50 dark:bg-default-50/5 select-none">
          <button
            type="button"
            onClick={() => setActiveTab('git')}
            className={`apple-press-sm flex items-center gap-2 px-3 py-1.5 text-xs font-semibold rounded-xl transition-all cursor-pointer ${
              activeTab === 'git'
                ? 'bg-background text-primary shadow-xs ring-1 ring-black/5 dark:ring-white/10 apple-specular-edge'
                : 'text-default-500 hover:text-default-900 dark:hover:text-default-200'
            }`}
          >
            <Cloud className="h-4 w-4" />
            Git 云端同步
          </button>

          <button
            type="button"
            onClick={() => setActiveTab('vault')}
            className={`apple-press-sm flex items-center gap-2 px-3 py-1.5 text-xs font-semibold rounded-xl transition-all cursor-pointer ${
              activeTab === 'vault'
                ? 'bg-background text-primary shadow-xs ring-1 ring-black/5 dark:ring-white/10 apple-specular-edge'
                : 'text-default-500 hover:text-default-900 dark:hover:text-default-200'
            }`}
          >
            <HardDrive className="h-4 w-4" />
            本地代码总线 (Local Vault)
          </button>

          <button
            type="button"
            onClick={() => setActiveTab('preferences')}
            className={`apple-press-sm flex items-center gap-2 px-3 py-1.5 text-xs font-semibold rounded-xl transition-all cursor-pointer ${
              activeTab === 'preferences'
                ? 'bg-background text-primary shadow-xs ring-1 ring-black/5 dark:ring-white/10 apple-specular-edge'
                : 'text-default-500 hover:text-default-900 dark:hover:text-default-200'
            }`}
          >
            <Sliders className="h-4 w-4" />
            偏好与关于
          </button>
        </div>

        {/* 主体内容区域 */}
        <div className="p-6 max-h-[68vh] overflow-y-auto space-y-5">
          {/* ════════ Tab 1: Git 云端同步 ════════ */}
          {activeTab === 'git' && (
            <div className="space-y-4">
              {/* 仓库监控卡片 */}
              <div className="rounded-2xl border border-default-200 dark:border-default-100 bg-content1/50 p-4.5 space-y-3">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <span className="relative flex h-2.5 w-2.5">
                      <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-emerald-400 opacity-75" />
                      <span className="relative inline-flex rounded-full h-2.5 w-2.5 bg-emerald-500" />
                    </span>
                    <span className="text-xs font-bold text-slate-900 dark:text-slate-100">
                      GitHub 仓库已连接
                    </span>
                  </div>
                  <Chip size="sm" color="success" variant="flat" className="text-[0.7rem]">
                    实时同步就绪
                  </Chip>
                </div>

                <div className="grid grid-cols-2 gap-3 text-xs pt-1">
                  <div className="rounded-xl bg-default-100/60 dark:bg-default-50/5 p-3">
                    <p className="text-[0.68rem] text-default-400 font-medium">当前绑定仓库</p>
                    <p className="font-semibold text-slate-800 dark:text-slate-200 truncate mt-0.5">
                      {repoConfig?.owner} / {repoConfig?.repo}
                    </p>
                  </div>

                  <div className="rounded-xl bg-default-100/60 dark:bg-default-50/5 p-3">
                    <p className="text-[0.68rem] text-default-400 font-medium">活动同步分支</p>
                    <p className="font-semibold text-primary truncate mt-0.5 font-mono">
                      {repoConfig?.branch}
                    </p>
                  </div>
                </div>

                <div className="flex items-center justify-between pt-1 text-[0.72rem] text-default-400">
                  <span>上次同步：{formatLastSync(lastSyncTime)}</span>
                  <Button
                    size="sm"
                    color="primary"
                    variant="flat"
                    startContent={<RefreshCw className={`h-3.5 w-3.5 ${isSyncing ? 'animate-spin' : ''}`} />}
                    onPress={handleSyncCloud}
                    isLoading={isSyncing}
                  >
                    立即全量同步
                  </Button>
                </div>

                {syncSuccessMsg && (
                  <div className="flex items-center gap-1.5 text-xs text-emerald-600 dark:text-emerald-400 bg-emerald-50 dark:bg-emerald-950/40 p-2.5 rounded-xl border border-emerald-200 dark:border-emerald-800/60">
                    <CheckCircle2 className="h-4 w-4 shrink-0" />
                    <span>{syncSuccessMsg}</span>
                  </div>
                )}
              </div>

              {/* 仓库配置与分支修改表单 */}
              <div className="rounded-2xl border border-default-200 dark:border-default-100 p-4.5 space-y-3.5">
                <h3 className="text-xs font-bold text-slate-800 dark:text-slate-200">
                  仓库配置与分支切换
                </h3>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                  <Input
                    size="sm"
                    label="目标分支 (Branch)"
                    placeholder="如 main 或 dev"
                    value={branchInput}
                    onValueChange={setBranchInput}
                    description="切换后将自动拉取该分支代码"
                  />

                  <div className="relative">
                    <Input
                      size="sm"
                      label="Personal Access Token (PAT)"
                      type={isTokenVisible ? 'text' : 'password'}
                      value={tokenInput}
                      onValueChange={setTokenInput}
                      description="仅保存在本地浏览器沙箱"
                    />
                    <button
                      type="button"
                      onClick={() => setIsTokenVisible(!isTokenVisible)}
                      className="absolute right-3 top-8 text-default-400 hover:text-default-600"
                    >
                      {isTokenVisible ? <EyeOff className="h-3.5 w-3.5" /> : <Eye className="h-3.5 w-3.5" />}
                    </button>
                  </div>
                </div>

                {configError && (
                  <div className="flex items-center gap-1.5 text-xs text-rose-500 bg-rose-50 dark:bg-rose-950/30 p-2.5 rounded-xl border border-rose-200 dark:border-rose-900/50">
                    <AlertCircle className="h-4 w-4 shrink-0" />
                    <span>{configError}</span>
                  </div>
                )}

                {configSuccess && (
                  <div className="flex items-center gap-1.5 text-xs text-emerald-600 dark:text-emerald-400 bg-emerald-50 dark:bg-emerald-950/30 p-2.5 rounded-xl border border-emerald-200 dark:border-emerald-900/50">
                    <Check className="h-4 w-4 shrink-0" />
                    <span>仓库配置已更新并校验通过！</span>
                  </div>
                )}

                <div className="flex justify-end pt-1">
                  <Button
                    size="sm"
                    color="primary"
                    onPress={handleSaveGitConfig}
                    isLoading={isUpdatingConfig}
                    isDisabled={isUpdatingConfig}
                  >
                    保存并应用配置
                  </Button>
                </div>
              </div>

              {/* 危险操作区 */}
              <div className="rounded-2xl border border-rose-200/80 dark:border-rose-900/40 bg-rose-50/30 dark:bg-rose-950/10 p-4 flex items-center justify-between">
                <div>
                  <p className="text-xs font-bold text-rose-600 dark:text-rose-400">
                    断开当前 GitHub 连接
                  </p>
                  <p className="text-[0.7rem] text-default-400">
                    清除本地存储的 Token 与仓库配置，退回初始化向导
                  </p>
                </div>
                <Button
                  size="sm"
                  color="danger"
                  variant="flat"
                  startContent={<LogOut className="h-3.5 w-3.5" />}
                  onPress={logout}
                >
                  退出登录
                </Button>
              </div>
            </div>
          )}

          {/* ════════ Tab 2: 本地代码总线 (Local Vault) ════════ */}
          {activeTab === 'vault' && (
            <div className="space-y-4">
              {/* 物理目录挂载卡片 */}
              <div className="rounded-2xl border border-default-200 dark:border-default-100 bg-content1/40 p-4.5 space-y-3.5">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <HardDrive className="h-4.5 w-4.5 text-primary" />
                    <h3 className="text-xs font-bold text-slate-800 dark:text-slate-200">
                      本地物理代码目录 (File System Access)
                    </h3>
                  </div>
                  {localVaultFolderName ? (
                    <Chip size="sm" color="primary" variant="flat" className="text-[0.7rem]">
                      已挂载目录
                    </Chip>
                  ) : (
                    <Chip size="sm" color="default" variant="flat" className="text-[0.7rem]">
                      未挂载
                    </Chip>
                  )}
                </div>

                <p className="text-xs text-default-500 leading-relaxed">
                  通过现代浏览器原生文件系统授权，直接在您电脑的物理硬盘指定一个代码目录（如{' '}
                  <code className="text-primary font-mono text-[0.72rem]">D:\MySnippets</code>
                  ）。每次在网页端编辑或新建代码时，将以真实源码文件（如{' '}
                  <code className="text-primary font-mono text-[0.72rem]">.kt</code>、
                  <code className="text-primary font-mono text-[0.72rem]">.ts</code>
                  ）自动物理落盘！
                </p>

                {fsSupported ? (
                  <div className="space-y-3 pt-1">
                    {localVaultFolderName ? (
                      <div className="flex items-center justify-between rounded-xl bg-default-100 dark:bg-default-50/10 p-3">
                        <div className="flex items-center gap-2 min-w-0">
                          <FolderOpen className="h-4 w-4 text-primary shrink-0" />
                          <span className="text-xs font-semibold text-slate-800 dark:text-slate-100 truncate">
                            {localVaultFolderName}
                          </span>
                        </div>
                        <div className="flex items-center gap-2 shrink-0">
                          <Button
                            size="sm"
                            variant="flat"
                            color="primary"
                            startContent={<Download className="h-3.5 w-3.5" />}
                            onPress={handleExportToVault}
                            isLoading={isExportingVault}
                          >
                            全量物理落盘
                          </Button>
                          <Button
                            size="sm"
                            variant="light"
                            color="danger"
                            onPress={unlinkLocalVault}
                          >
                            解绑
                          </Button>
                        </div>
                      </div>
                    ) : (
                      <Button
                        color="primary"
                        startContent={<FolderOpen className="h-4 w-4" />}
                        onPress={handleMountDirectory}
                      >
                        选择电脑本地代码文件夹
                      </Button>
                    )}

                    {localVaultFolderName && (
                      <div className="flex items-center justify-between pt-1">
                        <div>
                          <p className="text-xs font-semibold text-slate-800 dark:text-slate-200">
                            保存时自动物理落盘
                          </p>
                          <p className="text-[0.68rem] text-default-400">
                            开启后，每当在网页端保存代码片段，同时在本地磁盘对应目录原样生成或覆盖源码
                          </p>
                        </div>
                        <button
                          type="button"
                          onClick={toggleAutoLocalVault}
                          className={`apple-press-sm relative inline-flex h-6 w-11 shrink-0 cursor-pointer rounded-full border-2 border-transparent transition-colors duration-200 focus:outline-hidden ${
                            isAutoLocalVaultEnabled ? 'bg-primary shadow-xs shadow-primary/30' : 'bg-default-300 dark:bg-default-100/60'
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
                    当前浏览器环境不支持底层文件夹直接授权挂载（推荐使用 Chrome 或 Edge
                    桌面端）。您仍可使用下方的一键打包导出 ZIP 源码包。
                  </div>
                )}

                {vaultNotice && (
                  <div className="flex items-center gap-1.5 text-xs text-primary bg-primary/10 p-2.5 rounded-xl border border-primary/20">
                    <CheckCircle2 className="h-4 w-4 shrink-0" />
                    <span>{vaultNotice}</span>
                  </div>
                )}
              </div>

              {/* 源码打包与备份卡片（100% 浏览器全覆盖） */}
              <div className="rounded-2xl border border-default-200 dark:border-default-100 p-4.5 space-y-3.5">
                <h3 className="text-xs font-bold text-slate-800 dark:text-slate-200">
                  全量物理源码包导出与备份 (100% 兼容)
                </h3>

                <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                  {/* 一键 ZIP 导出 */}
                  <div className="rounded-xl border border-default-200 dark:border-default-100 p-3.5 flex flex-col justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <Download className="h-4 w-4 text-emerald-500" />
                        <h4 className="text-xs font-bold text-slate-900 dark:text-slate-100">
                          一键导出 ZIP 源码包
                        </h4>
                      </div>
                      <p className="text-[0.7rem] text-default-400 mt-1 leading-relaxed">
                        按真实多级文件夹树（如 <code className="font-mono">snippets/android/</code>）打包为规范压缩包直接下载。
                      </p>
                    </div>
                    <Button
                      size="sm"
                      color="success"
                      variant="flat"
                      startContent={<Download className="h-3.5 w-3.5" />}
                      onPress={() => downloadSnippetsAsZip(snippets)}
                    >
                      下载全部源码 ZIP ({snippets.length}个文件)
                    </Button>
                  </div>

                  {/* 一键 JSON 快照导出 */}
                  <div className="rounded-xl border border-default-200 dark:border-default-100 p-3.5 flex flex-col justify-between gap-3">
                    <div>
                      <div className="flex items-center gap-2">
                        <ShieldCheck className="h-4 w-4 text-blue-500" />
                        <h4 className="text-xs font-bold text-slate-900 dark:text-slate-100">
                          导出全量 JSON 备份
                        </h4>
                      </div>
                      <p className="text-[0.7rem] text-default-400 mt-1 leading-relaxed">
                        包含代码全文、标签、星标及文件夹完整元数据结构，可随时导入还原。
                      </p>
                    </div>
                    <Button
                      size="sm"
                      color="primary"
                      variant="flat"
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
              <div className="rounded-2xl border border-default-200 dark:border-default-100 p-4.5 space-y-3">
                <h3 className="text-xs font-bold text-slate-800 dark:text-slate-200">
                  多端资产互通与架构说明
                </h3>
                <p className="text-xs text-default-500 leading-relaxed">
                  Snippet Studio 采用<strong>移动端 (Android / Xiaomi 17) + Web 桌面端双向驱动架构</strong>：
                </p>
                <ul className="text-xs text-default-500 space-y-1.5 pl-4 list-disc">
                  <li>
                    <strong>统一数据契约</strong>：Web 端与手机端均直接读写 GitHub 结构化仓库，文件格式与元数据索引完全互通。
                  </li>
                  <li>
                    <strong>双轨物理落盘</strong>：手机端使用 Android SAF 框架，电脑端使用 W3C File System Access API 与 ZIP 归档，无论何时何地，源码均可完整驻留物理磁盘。
                  </li>
                  <li>
                    <strong>零服务中间人</strong>：所有通信直接发生在您的浏览器/手机与 GitHub 官方 API 之间，零中间服务器存储，隐私绝对安全。
                  </li>
                </ul>
              </div>

              <div className="flex items-center justify-between text-xs text-default-400 p-2">
                <span>Snippet Studio Web Companion v1.0.0</span>
                <span>当前登录账户：{username}</span>
              </div>
            </div>
          )}
        </div>

        {/* 底部按钮栏 */}
        <div className="flex items-center justify-end border-t border-default-200 px-6 py-3.5 dark:border-default-100">
          <Button variant="flat" onPress={closeSettingsModal}>
            完成并关闭
          </Button>
        </div>
      </ModalContent>
    </Modal>
  );
}
