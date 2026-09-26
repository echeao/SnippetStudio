/**
 * ========================================
 * GitHub PAT 配置向导页面
 * 首次使用时引导用户输入 Token 和仓库信息
 * ========================================
 */

import { useState } from 'react';
import {
  Card, Button, Input, Spacer, Chip,
} from '@/components/ui';
import { KeyRound, GitBranch, FolderGit2, ArrowRight, Loader2, AlertCircle } from 'lucide-react';
import { useAppStore } from '@/stores/appStore';

export default function TokenSetup() {
  const login = useAppStore((s) => s.login);
  const isLoading = useAppStore((s) => s.isLoading);
  const error = useAppStore((s) => s.error);
  const clearError = useAppStore((s) => s.clearError);

  const [token, setToken] = useState('');
  const [owner, setOwner] = useState('');
  const [repo, setRepo] = useState('snippet-studio-vault');
  const [branch, setBranch] = useState('main');
  const [step, setStep] = useState(1);

  /** 处理 Token 校验并进入下一步 */
  const handleTokenSubmit = () => {
    if (!token.trim()) return;
    clearError();
    setStep(2);
  };

  /** 处理最终登录 */
  const handleLogin = async () => {
    if (!owner.trim()) return;
    try {
      await login(token.trim(), owner.trim(), repo.trim(), branch.trim());
    } catch {
      // 错误已由 store 处理
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-background p-4">
      <div className="w-full max-w-md">
        {/* 品牌标题区域 */}
        <div className="mb-8 text-center">
          <div className="mb-3 inline-flex h-16 w-16 items-center justify-center rounded-2xl bg-primary/10">
            <FolderGit2 className="h-8 w-8 text-primary" />
          </div>
          <h1 className="text-2xl font-bold tracking-tight">Snippet Studio</h1>
          <p className="mt-1 text-sm text-default-500">Web 伴侣端 · 连接你的 GitHub 仓库</p>
        </div>

        {/* 步骤指示器 */}
        <div className="mb-6 flex items-center justify-center gap-2">
          <Chip
            size="sm"
            color={step >= 1 ? 'primary' : 'default'}
            variant={step === 1 ? 'solid' : 'flat'}
          >
            1. Token
          </Chip>
          <ArrowRight className="h-3 w-3 text-default-400" />
          <Chip
            size="sm"
            color={step >= 2 ? 'primary' : 'default'}
            variant={step === 2 ? 'solid' : 'flat'}
          >
            2. 仓库
          </Chip>
        </div>

        <Card className="p-6 shadow-lg">
          {step === 1 ? (
            /* ── 步骤 1：输入 GitHub PAT ── */
            <div>
              <h2 className="mb-1 text-lg font-semibold">输入 GitHub 令牌</h2>
              <p className="mb-4 text-xs text-default-500">
                需要一个具有 <code className="rounded bg-default-100 px-1 py-0.5 text-xs">repo</code> 权限的 Personal Access Token
              </p>

              <Input
                id="pat-input"
                label="Personal Access Token"
                placeholder="ghp_xxxxxxxxxxxxxxxx"
                type="password"
                value={token}
                onValueChange={(v) => { setToken(v); clearError(); }}
                startContent={<KeyRound className="h-4 w-4 text-default-400" />}
                description="Token 仅存储在浏览器本地，不会上传到任何服务器"
                isRequired
              />

              <Spacer y={4} />

              <Button
                id="btn-next-step"
                color="primary"
                fullWidth
                onPress={handleTokenSubmit}
                isDisabled={!token.trim()}
              >
                下一步
                <ArrowRight className="ml-1 h-4 w-4" />
              </Button>

              <div className="mt-4 rounded-lg bg-default-100 p-3 text-xs text-default-600 dark:bg-default-50/10 space-y-1">
                <p className="font-medium text-default-800 dark:text-default-200">💡 提示：</p>
                <p>1. PAT 需勾选 <code className="text-primary font-mono font-semibold">repo</code> 权限（或细粒度 Token 的 Contents 读写权限）。</p>
                <p>2. 如配合手机端使用，请确保手机端「Git 同步」已切换至「GitHub 仓库」模式。</p>
              </div>

              <p className="mt-3 text-center text-xs text-default-400">
                如何获取 PAT？→ GitHub Settings → Developer settings → Personal access tokens
              </p>
            </div>
          ) : (
            /* ── 步骤 2：配置目标仓库 ── */
            <div>
              <h2 className="mb-1 text-lg font-semibold">配置目标仓库</h2>
              <p className="mb-4 text-xs text-default-500">
                指定存储代码片段的 GitHub 仓库（需与手机端「GitHub 仓库」模式下的配置一致）
              </p>

              <div className="flex flex-col gap-3">
                <Input
                  id="owner-input"
                  label="仓库所有者"
                  placeholder="你的 GitHub 用户名"
                  value={owner}
                  onValueChange={(v) => { setOwner(v); clearError(); }}
                  startContent={<span className="text-xs text-default-400">github.com/</span>}
                  isRequired
                />

                <Input
                  id="repo-input"
                  label="仓库名称"
                  placeholder="snippet-studio-vault"
                  value={repo}
                  onValueChange={(v) => { setRepo(v); clearError(); }}
                  startContent={<FolderGit2 className="h-4 w-4 text-default-400" />}
                  isRequired
                />

                <Input
                  id="branch-input"
                  label="分支"
                  placeholder="main"
                  value={branch}
                  onValueChange={(v) => { setBranch(v); clearError(); }}
                  startContent={<GitBranch className="h-4 w-4 text-default-400" />}
                />
              </div>

              {error && (
                <div className="mt-3 flex items-center gap-2 rounded-lg bg-danger-50 p-3 text-xs text-danger dark:bg-danger-50/10">
                  <AlertCircle className="h-4 w-4 shrink-0" />
                  {error}
                </div>
              )}

              <Spacer y={4} />

              <div className="flex gap-2">
                <Button
                  id="btn-back"
                  variant="flat"
                  className="shrink-0 px-4"
                  onPress={() => setStep(1)}
                >
                  返回
                </Button>
                <Button
                  id="btn-connect"
                  color="primary"
                  fullWidth
                  onPress={handleLogin}
                  isLoading={isLoading}
                  isDisabled={!owner.trim() || !repo.trim()}
                  spinner={<Loader2 className="h-4 w-4 animate-spin" />}
                >
                  {isLoading ? '连接中...' : '连接仓库'}
                </Button>
              </div>
            </div>
          )}
        </Card>
      </div>
    </div>
  );
}
