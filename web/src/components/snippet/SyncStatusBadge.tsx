/**
 * ============================================================================
 * 现代化代码片段同步状态徽标组件 (SyncStatusBadge)
 * 直观呈现 [已同步 / 仅本地草稿 / 排队中 / 同步异常 / 冲突副本]
 * 采用微晶体轻质胶囊设计，消灭跨端信息黑盒
 * ============================================================================
 */

import React from 'react';
import { Check, CloudOff, RefreshCw, AlertCircle, GitFork } from 'lucide-react';
import { getSnippetSyncStatus, getSyncStatusMeta } from '@/utils/syncStatus';
import type { Snippet } from '@/types/snippet';

interface SyncStatusBadgeProps {
  snippet: Snippet;
  /** 是否仅在异常/草稿时显示（默认 true，已同步状态下静默隐藏，保持界面极度清爽与高信噪比） */
  hideIfSynced?: boolean;
  className?: string;
  onClick?: (e: React.MouseEvent) => void;
}

export default function SyncStatusBadge({
  snippet,
  hideIfSynced = true,
  className = '',
  onClick,
}: SyncStatusBadgeProps) {
  const status = getSnippetSyncStatus(snippet);

  // 若已同步且要求静默，则不占用视觉空间
  if (status === 'synced' && hideIfSynced) {
    return null;
  }

  const meta = getSyncStatusMeta(status);

  return (
    <span
      onClick={onClick}
      title={meta.tooltip}
      className={`
        inline-flex items-center gap-1 px-1.5 py-0.5 rounded-full text-[0.68rem] font-medium border transition-colors select-none
        ${meta.badgeClass}
        ${onClick ? 'cursor-pointer hover:opacity-80 active:scale-95' : 'cursor-default'}
        ${className}
      `}
    >
      {meta.iconName === 'check' && <Check className="w-2.5 h-2.5 shrink-0 stroke-[2.5]" />}
      {meta.iconName === 'cloud-off' && <CloudOff className="w-2.5 h-2.5 shrink-0 stroke-[2.5]" />}
      {meta.iconName === 'refresh' && <RefreshCw className="w-2.5 h-2.5 shrink-0 animate-spin stroke-[2.5]" />}
      {meta.iconName === 'alert' && <AlertCircle className="w-2.5 h-2.5 shrink-0 stroke-[2.5]" />}
      {meta.iconName === 'git-fork' && <GitFork className="w-2.5 h-2.5 shrink-0 stroke-[2.5]" />}
      <span>{meta.label}</span>
    </span>
  );
}
