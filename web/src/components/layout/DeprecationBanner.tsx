/**
 * ========================================
 * Web 端冻结横幅（M10 退役收尾）
 *
 * 定位：Web 端进入冻结维护后，让还在用它的人一眼看到"该换到哪去、怎么把数据带过去"。
 * 原则（写死在这里，别改）：
 *   1. **只提示，不改行为**——不删功能、不拦操作、不弹模态框，关掉就永久关掉；
 *   2. **不依赖远端链接**——迁移步骤直接写进展开区，避免仓库私有/链接失效后横幅变成死胡同；
 *   3. 关闭状态存 localStorage，不引入任何后端或配置项。
 * ========================================
 */

import { useState } from 'react';
import { Monitor, X, ChevronDown, ArrowRight } from 'lucide-react';

/** 关闭标记的存储键：带版本号，将来重新提示只需改版本号而不是清用户数据 */
const DISMISS_KEY = 'snippetstudio.web.freezeBannerDismissed.v1';

function readDismissed(): boolean {
  try {
    return localStorage.getItem(DISMISS_KEY) === '1';
  } catch {
    // 隐私模式 / 存储被禁用时按"未关闭"处理，宁可多显示一次也不要静默失效
    return false;
  }
}

export default function DeprecationBanner() {
  const [dismissed, setDismissed] = useState<boolean>(readDismissed);
  const [expanded, setExpanded] = useState(false);

  if (dismissed) return null;

  const dismiss = () => {
    try {
      localStorage.setItem(DISMISS_KEY, '1');
    } catch {
      // 存不进去就只在本次会话隐藏，不影响使用
    }
    setDismissed(true);
  };

  return (
    <div className="shrink-0 border-b border-amber-200/70 bg-amber-50/80 dark:border-amber-900/40 dark:bg-amber-950/25 text-amber-900 dark:text-amber-200">
      <div className="flex items-start gap-3 px-6 py-2">
        <Monitor className="mt-0.5 h-4 w-4 shrink-0 text-amber-600 dark:text-amber-400" />

        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-x-2 gap-y-1 text-xs">
            <span className="font-bold tracking-micro">Web 版已冻结维护</span>
            <span className="text-amber-800/90 dark:text-amber-200/80">
              新功能与修复只发生在 Windows 原生版，这里仅保证现有数据仍可访问。
            </span>
            <button
              type="button"
              onClick={() => setExpanded((v) => !v)}
              className="inline-flex items-center gap-1 rounded-md px-1.5 py-0.5 font-semibold underline-offset-2 hover:underline focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-amber-500 cursor-pointer"
              aria-expanded={expanded}
            >
              怎么迁移
              <ChevronDown
                className={`h-3 w-3 transition-transform duration-150 ${expanded ? 'rotate-180' : ''}`}
              />
            </button>
          </div>

          {expanded && (
            <ol className="mt-2 space-y-1.5 pb-1 text-[0.72rem] leading-relaxed text-amber-900/90 dark:text-amber-200/85">
              <li className="flex gap-1.5">
                <span className="font-tabular font-bold">1.</span>
                <span>
                  在本站 <strong>设置 → 本地工作区 → 全量数据备份与导出</strong> 下载 JSON 完整备份。
                </span>
              </li>
              <li className="flex gap-1.5">
                <span className="font-tabular font-bold">2.</span>
                <span>
                  打开 Windows 端 <strong>设置 → 本地数据 → 导入快照</strong>，选中刚下载的 JSON。
                  导入按正文去重、只增不改，导入前会自动备份当前 Vault。
                </span>
              </li>
              <li className="flex gap-1.5">
                <span className="font-tabular font-bold">3.</span>
                <span>
                  需要多设备同步，就在 Windows 端 <strong>设置 → 云端同步</strong>{' '}
                  绑定同一个 GitHub 仓库——两端的目录结构与文件名一致，可直接接续。
                </span>
              </li>
              <li className="flex items-center gap-1.5 text-amber-800/80 dark:text-amber-200/70">
                <ArrowRight className="h-3 w-3 shrink-0" />
                <span>迁移完成后本站可以随时停用，数据都在你自己的 Vault 与 GitHub 仓库里。</span>
              </li>
            </ol>
          )}
        </div>

        <button
          type="button"
          onClick={dismiss}
          title="不再提示"
          aria-label="不再提示"
          className="mt-0.5 shrink-0 rounded-md p-1 text-amber-700/70 hover:bg-amber-100 hover:text-amber-900 dark:text-amber-300/70 dark:hover:bg-amber-900/30 dark:hover:text-amber-100 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-amber-500 cursor-pointer"
        >
          <X className="h-3.5 w-3.5" />
        </button>
      </div>
    </div>
  );
}
