/**
 * =========================================================================================
 * 组件名称：HTML 实时沙箱预览组件 (HtmlPreview.tsx)
 * 业务职责：
 * 1. 采用隔离沙箱 <iframe> (sandbox 严格约束)，安全执行 HTML5、CSS3 与 JavaScript；
 * 2. 对标 Android 端设计，提供【自适应桌面宽屏 (Desktop)】与【移动视口 (392px 拟态全面屏)】双模态切换；
 * 3. 内置 350ms 防抖更新引擎，杜绝在编辑器键入时高频重载引发的白屏抖动；
 * 4. 提供在新标签页独立弹窗预览、强制刷新与全屏沙箱适配；
 * 5. 全面融入 Pure OLED 与微晶体视觉规范，深色模式下自适应 OLED 纯黑底色。
 * =========================================================================================
 */

import React, { useState, useEffect, useRef, useMemo } from 'react';
import {
  RotateCw,
  ExternalLink,
  Smartphone,
  Monitor,
  Copy,
  Check,
  CodeXml,
} from 'lucide-react';

interface HtmlPreviewProps {
  /** 原始 HTML 源码 */
  content: string;
  /** 可选的类名修饰 */
  className?: string;
  /** 是否处于暗黑模式 */
  isDark?: boolean;
}

export default function HtmlPreview({ content, className = '', isDark = false }: HtmlPreviewProps) {
  // 视口模式：'responsive' (自适应撑满) 或 'mobile' (模拟移动端全面屏 392px)
  const [viewportMode, setViewportMode] = useState<'responsive' | 'mobile'>('responsive');
  // 防抖后的渲染内容
  const [debouncedContent, setDebouncedContent] = useState(content);
  // 强制刷新触发器计数
  const [reloadKey, setReloadKey] = useState(0);
  // 复制源码反馈状态
  const [copied, setCopied] = useState(false);
  const iframeRef = useRef<HTMLIFrameElement>(null);

  // 由内容是否正在等待防抖自动衍生加载状态，彻底杜绝 cascading renders
  const isDebouncing = content !== debouncedContent;

  /** 350ms 智能防抖：避免连续敲字导致 iframe 剧烈刷新与闪烁 */
  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedContent(content);
    }, 350);

    return () => clearTimeout(timer);
  }, [content]);

  /** 构造注入环境的完整 HTML 文档 */
  const preparedDoc = useMemo(() => {
    const raw = debouncedContent.trim();
    const scrollbarStyle = `
  <style id="snippet-studio-injected-style">
    * { scrollbar-width: thin; scrollbar-color: rgba(140, 140, 140, 0.3) transparent; }
    ::-webkit-scrollbar { width: 5px; height: 5px; }
    ::-webkit-scrollbar-track { background: transparent; }
    ::-webkit-scrollbar-thumb { background: rgba(140, 140, 140, 0.25); border-radius: 4px; }
    ::-webkit-scrollbar-thumb:hover { background: rgba(140, 140, 140, 0.45); }
  </style>`;

    if (!raw) {
      return `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  ${scrollbarStyle}
  <style>
    body {
      margin: 0;
      min-height: 100vh;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif;
      color: ${isDark ? '#8b949e' : '#94a3b8'};
      background-color: ${isDark ? '#000000' : '#ffffff'};
      text-align: center;
      user-select: none;
    }
    h4 { margin: 0 0 6px 0; font-size: 14px; font-weight: 600; color: ${isDark ? '#e6edf3' : '#64748b'}; }
    p { margin: 0; font-size: 12px; }
  </style>
</head>
<body>
  <div>
    <h4>(暂无 HTML 标签内容)</h4>
    <p>在左侧编辑器中键入 HTML 代码即可在此实时渲染呈现</p>
  </div>
</body>
</html>`;
    }

    const hasHtmlTag = /<html[\s>]/i.test(raw) || /<!doctype/i.test(raw);

    // 如果已经是完整页面，注入自适应基础与默认背景
    if (hasHtmlTag) {
      if (/<head[\s>]/i.test(raw)) {
        return raw.replace(/<head[\s>]/i, (match) => `${match}\n${scrollbarStyle}`);
      }
      return `${scrollbarStyle}\n${raw}`;
    }

    // 片段级代码包裹标准 HTML 骨架
    return `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  ${scrollbarStyle}
  <style>
    body {
      margin: 16px;
      font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'PingFang SC', sans-serif;
      color: ${isDark ? '#e6edf3' : '#0f172a'};
      background-color: ${isDark ? '#000000' : '#ffffff'};
    }
  </style>
</head>
<body>
${raw}
</body>
</html>`;
  }, [debouncedContent, isDark]);

  /** 在独立新标签页中打开渲染结果 */
  const handleOpenInNewTab = () => {
    const blob = new Blob([preparedDoc], { type: 'text/html;charset=utf-8' });
    const url = URL.createObjectURL(blob);
    window.open(url, '_blank');
  };

  /** 复制 HTML 源码 */
  const handleCopy = () => {
    navigator.clipboard.writeText(content);
    setCopied(true);
    setTimeout(() => setCopied(false), 1500);
  };

  return (
    <div className={`flex flex-col h-full overflow-hidden bg-slate-100/60 dark:bg-[#0d1117] ${className}`}>
      {/* 顶部现代化预览操作浮动工具条 */}
      <div className="flex items-center justify-between px-3.5 py-2 border-b border-slate-200/80 dark:border-[#30363d] bg-white/70 dark:bg-[#161b22]/90 backdrop-blur-md shrink-0 select-none z-10">
        <div className="flex items-center gap-2">
          <div className="flex items-center gap-1.5 text-xs font-semibold text-slate-700 dark:text-[#e6edf3]">
            <CodeXml className="h-4 w-4 text-orange-500" />
            <span>HTML 实时沙箱</span>
          </div>

          {isDebouncing && (
            <span className="flex h-2 w-2 relative">
              <span className="animate-ping absolute inline-flex h-full w-full rounded-full bg-orange-400 opacity-75" />
              <span className="relative inline-flex rounded-full h-2 w-2 bg-orange-500" />
            </span>
          )}
        </div>

        <div className="flex items-center gap-2">
          {/* 视口模式双态切换微胶囊 */}
          <div className="flex items-center rounded-lg bg-slate-200/60 dark:bg-[#161b22] p-0.5 border border-slate-300/60 dark:border-[#30363d] text-xs">
            <button
              type="button"
              onClick={() => setViewportMode('responsive')}
              className={`flex items-center gap-1 px-2 py-0.5 rounded-md font-medium transition-colors cursor-pointer ${
                viewportMode === 'responsive'
                  ? 'bg-white dark:bg-[#21262d] text-blue-600 dark:text-[#58a6ff] dark:border dark:border-[#30363d]/80 shadow-xs'
                  : 'text-slate-500 dark:text-[#8b949e] hover:text-slate-900 dark:hover:text-[#e6edf3]'
              }`}
              title="铺满全屏自适应视口"
            >
              <Monitor className="h-3.5 w-3.5" />
              <span className="text-[0.7rem]">自适应</span>
            </button>
            <button
              type="button"
              onClick={() => setViewportMode('mobile')}
              className={`flex items-center gap-1 px-2 py-0.5 rounded-md font-medium transition-colors cursor-pointer ${
                viewportMode === 'mobile'
                  ? 'bg-white dark:bg-[#21262d] text-blue-600 dark:text-[#58a6ff] dark:border dark:border-[#30363d]/80 shadow-xs'
                  : 'text-slate-500 dark:text-[#8b949e] hover:text-slate-900 dark:hover:text-[#e6edf3]'
              }`}
              title="模拟 392px 移动端全面屏视口 (小米17 / 移动设备排版)"
            >
              <Smartphone className="h-3.5 w-3.5" />
              <span className="text-[0.7rem]">移动端 (392px)</span>
            </button>
          </div>

          <div className="h-3.5 w-px bg-slate-300/60 dark:bg-[#30363d]" />

          {/* 刷新按键 */}
          <button
            type="button"
            onClick={() => setReloadKey((k) => k + 1)}
            className="p-1 rounded-md text-slate-500 hover:text-slate-800 dark:text-[#8b949e] dark:hover:text-[#e6edf3] hover:bg-slate-200/50 dark:hover:bg-[#21262d] transition-colors cursor-pointer"
            title="重新渲染沙箱"
          >
            <RotateCw className="h-3.5 w-3.5" />
          </button>

          {/* 新标签页打开 */}
          <button
            type="button"
            onClick={handleOpenInNewTab}
            className="p-1 rounded-md text-slate-500 hover:text-slate-800 dark:text-[#8b949e] dark:hover:text-[#e6edf3] hover:bg-slate-200/50 dark:hover:bg-[#21262d] transition-colors cursor-pointer"
            title="在新标签页中打开渲染网页"
          >
            <ExternalLink className="h-3.5 w-3.5" />
          </button>

          {/* 复制源码 */}
          <button
            type="button"
            onClick={handleCopy}
            className="flex items-center gap-1 px-2 py-1 rounded-md text-[0.7rem] text-slate-600 dark:text-[#8b949e] hover:bg-slate-200/50 dark:hover:bg-[#21262d] dark:hover:text-[#e6edf3] transition-colors cursor-pointer"
            title="复制完整 HTML 代码"
          >
            {copied ? <Check className="h-3 w-3 text-emerald-500" /> : <Copy className="h-3 w-3" />}
            <span>{copied ? '已复制' : '复制'}</span>
          </button>
        </div>
      </div>

      {/* 核心视口容器：支持全景或手机边框排版，彻底消除 Windows 原生粗白滚动条破坏沉浸感 */}
      <div className="flex-1 overflow-y-auto overflow-x-hidden flex items-center justify-center p-2 md:p-3 [scrollbar-width:thin] [scrollbar-color:hsl(0_0%_50%_/_0.2)_transparent]">
        {viewportMode === 'responsive' ? (
          /* 1. 响应式撑满视口 */
          <div className="w-full h-full rounded-xl overflow-hidden border border-slate-200/80 dark:border-[#30363d] bg-white dark:bg-[#000000] shadow-sm relative">
            <iframe
              key={`responsive-${reloadKey}`}
              ref={iframeRef}
              title="HTML Responsive Preview"
              srcDoc={preparedDoc}
              sandbox="allow-scripts allow-modals allow-forms"
              className="w-full h-full border-none block"
            />
          </div>
        ) : (
          /* 2. 模拟 392px 移动端全面屏视口 (小米17 / HyperOS 超窄微弧边框机身) */
          <div className="w-[392px] max-w-full h-full max-h-[760px] aspect-[392/780] rounded-[2.5rem] border-[5px] border-slate-800/90 dark:border-[#21262d] bg-white dark:bg-[#000000] shadow-2xl overflow-hidden flex flex-col relative shrink-0 ring-1 ring-slate-900/10 dark:ring-white/10">
            {/* 顶部居中极窄挖孔灵动区 */}
            <div className="h-6 w-full bg-slate-900 dark:bg-[#0a0c10] flex items-center justify-center shrink-0 select-none">
              <div className="h-3 w-16 bg-slate-800 dark:bg-[#161b22] rounded-full flex items-center justify-center">
                <span className="h-1.5 w-1.5 rounded-full bg-slate-950 dark:bg-[#000000]" />
              </div>
            </div>

            <iframe
              key={`mobile-${reloadKey}`}
              ref={iframeRef}
              title="HTML Mobile Preview"
              srcDoc={preparedDoc}
              sandbox="allow-scripts allow-modals allow-forms"
              className="w-full flex-1 border-none block"
            />

            {/* 底部全面屏手势白条微拟态 */}
            <div className="h-4 w-full bg-slate-900 dark:bg-[#0a0c10] flex items-center justify-center shrink-0 select-none">
              <div className="h-1 w-28 bg-white/30 dark:bg-white/20 rounded-full" />
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
