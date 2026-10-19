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
  Maximize2,
  Minimize2,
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
  // 视口模式：'responsive' (自适应撑满) 或 'mobile' (模拟 392 × 852 小米17 旗舰紧凑标准全面屏)
  const [viewportMode, setViewportMode] = useState<'responsive' | 'mobile'>('responsive');
  // 移动端缩放模式：'fit' (自适应窗口完整呈现) 或 '100%' (原生像素点对点精准排版)
  const [zoomMode, setZoomMode] = useState<'fit' | '100%'>('fit');
  // 动态等比缩放因子 (对标 Chrome / Edge DevTools 设备仿真器)
  const [scale, setScale] = useState(1);
  // 是否处于沉浸式全景最大化模式
  const [isFullscreen, setIsFullscreen] = useState(false);
  // 防抖后的渲染内容
  const [debouncedContent, setDebouncedContent] = useState(content);
  // 强制刷新触发器计数
  const [reloadKey, setReloadKey] = useState(0);
  // 复制源码反馈状态
  const [copied, setCopied] = useState(false);

  const iframeRef = useRef<HTMLIFrameElement>(null);
  const scrollContainerRef = useRef<HTMLDivElement>(null);

  /** 键盘 Esc 监听：全屏沉浸预览下一键退出 */
  useEffect(() => {
    if (!isFullscreen) return;
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        setIsFullscreen(false);
      }
    };
    window.addEventListener('keydown', handleKeyDown);
    return () => window.removeEventListener('keydown', handleKeyDown);
  }, [isFullscreen]);

  // 由内容是否正在等待防抖自动衍生加载状态，彻底杜绝 cascading renders
  const isDebouncing = content !== debouncedContent;

  /** 350ms 智能防抖：避免连续敲字导致 iframe 剧烈刷新与闪烁 */
  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedContent(content);
    }, 350);

    return () => clearTimeout(timer);
  }, [content]);

  /** 对标 Chrome / Edge DevTools：动态测算并保持真实 392 × 852 (19.5:9) 逻辑视口自适应等比缩放 */
  useEffect(() => {
    if (viewportMode !== 'mobile') return;
    const el = scrollContainerRef.current;
    if (!el) return;

    const calculateScale = () => {
      if (zoomMode === '100%') {
        setScale(1);
        return;
      }
      // 小米 17 极窄边框机身物理占用外框基准为 400 × 860 px
      const availableH = el.clientHeight - 32;
      const availableW = el.clientWidth - 32;
      if (availableH <= 0 || availableW <= 0) return;
      const scaleY = availableH / 860;
      const scaleX = availableW / 400;
      const target = Math.min(1, scaleY, scaleX);
      setScale(Math.max(0.35, Math.round(target * 100) / 100));
    };

    calculateScale();
    const ro = new ResizeObserver(calculateScale);
    ro.observe(el);
    return () => ro.disconnect();
  }, [viewportMode, zoomMode]);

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

    // 片段级代码包裹标准 HTML 骨架（注入现代移动端 Viewport 标头）
    return `<!DOCTYPE html>
<html>
<head>
  <meta charset="utf-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no, viewport-fit=cover">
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
    <div
      className={`flex flex-col overflow-hidden transition-all duration-150 ${
        isFullscreen
          ? 'fixed inset-0 z-50 w-screen h-screen bg-slate-100 dark:bg-[#0d1117] shadow-2xl'
          : `h-full bg-slate-100/60 dark:bg-[#0d1117] ${className}`
      }`}
    >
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
              title="模拟 392 × 852 移动端全面屏真实视口 (小米17 / HyperOS 旗舰 19.5:9 标准)"
            >
              <Smartphone className="h-3.5 w-3.5" />
              <span className="text-[0.7rem]">移动端 (392×852)</span>
            </button>
          </div>

          {/* 移动端模式专属：分辨率规格与缩放切换胶囊 */}
          {viewportMode === 'mobile' && (
            <div className="hidden sm:flex items-center gap-1.5 pl-1 text-[0.68rem] text-slate-400 dark:text-slate-500">
              <span className="font-mono text-slate-500 dark:text-slate-400" title="小米 17 / HyperOS 旗舰黄金视口比例">
                392×852 · 19.5:9
              </span>
              <button
                type="button"
                onClick={() => setZoomMode((m) => (m === 'fit' ? '100%' : 'fit'))}
                className="px-1.5 py-0.5 rounded font-mono text-[0.65rem] bg-slate-200/80 hover:bg-slate-300 dark:bg-white/10 dark:hover:bg-white/15 text-slate-700 dark:text-slate-300 transition-colors cursor-pointer"
                title={zoomMode === 'fit' ? '当前为自适应视窗缩放，点击切换为 100% 原生尺寸' : '当前为 100% 原生尺寸，点击切换为自适应窗口缩放'}
              >
                {zoomMode === 'fit' ? `适合窗口 (${Math.round(scale * 100)}%)` : '100% 原生'}
              </button>
            </div>
          )}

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

          {/* 沉浸式全屏最大化 / 还原切换 */}
          <button
            type="button"
            onClick={() => setIsFullscreen(!isFullscreen)}
            className="p-1 rounded-md text-slate-500 hover:text-slate-800 dark:text-[#8b949e] dark:hover:text-[#e6edf3] hover:bg-slate-200/50 dark:hover:bg-[#21262d] transition-colors cursor-pointer"
            title={isFullscreen ? '退出全屏 (Esc)' : '沉浸全屏预览'}
            aria-label={isFullscreen ? '退出全屏' : '全屏预览'}
          >
            {isFullscreen ? <Minimize2 className="h-3.5 w-3.5 text-blue-500" /> : <Maximize2 className="h-3.5 w-3.5" />}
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

      {/* 核心视口容器：支持全景自适应或对标 DevTools 的精确 392×852 手机微晶机身 */}
      <div
        ref={scrollContainerRef}
        className="flex-1 overflow-auto flex items-center justify-center p-3 md:p-4 [scrollbar-width:thin] [scrollbar-color:hsl(0_0%_50%_/_0.2)_transparent]"
      >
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
          /* 2. 小米 17 / HyperOS 旗舰拟态真实机身：屏幕纯正 392 × 852 px (19.5:9)，外扩极窄微弧边框 */
          <div
            className="flex items-center justify-center shrink-0 transition-all duration-200 select-none"
            style={{
              width: `${Math.round(400 * scale)}px`,
              height: `${Math.round(860 * scale)}px`,
            }}
          >
            <div
              style={{
                transform: `scale(${scale})`,
                transformOrigin: 'center center',
              }}
              className="w-[400px] h-[860px] p-[4px] rounded-[2.75rem] bg-gradient-to-b from-slate-700 via-slate-800 to-slate-950 dark:from-[#2d333b] dark:via-[#1c2128] dark:to-[#0d1117] shadow-2xl relative shrink-0 ring-1 ring-slate-900/20 dark:ring-white/10"
            >
              {/* 微晶金属中框高光反射边 */}
              <div className="w-full h-full rounded-[2.55rem] overflow-hidden bg-black relative flex flex-col ring-1 ring-black/40">
                {/* 顶部超小居中微型挖孔前摄（绝对定位浮层，绝不侵占网页可视视口） */}
                <div className="absolute top-2.5 left-1/2 -translate-x-1/2 z-20 pointer-events-none select-none">
                  <div className="w-3.5 h-3.5 rounded-full bg-black ring-1 ring-white/15 flex items-center justify-center">
                    <div className="w-1.5 h-1.5 rounded-full bg-[#0d1829]" />
                  </div>
                </div>

                {/* 真正的 392 × 852 网页逻辑渲染视口 (纯正 19.5:9 黄金分辨率) */}
                <iframe
                  key={`mobile-${reloadKey}`}
                  ref={iframeRef}
                  title="HTML Mobile Preview (392x852)"
                  srcDoc={preparedDoc}
                  sandbox="allow-scripts allow-modals allow-forms"
                  style={{ width: '392px', height: '852px' }}
                  className="w-[392px] h-[852px] border-none block bg-white dark:bg-[#000000]"
                />

                {/* 底部全面屏悬浮手势白条微拟态（绝对定位浮层，绝不压缩网页纵向高度） */}
                <div className="absolute bottom-2 left-1/2 -translate-x-1/2 z-20 pointer-events-none select-none">
                  <div className="w-28 h-1 rounded-full bg-slate-900/30 dark:bg-white/25 backdrop-blur-xs" />
                </div>
              </div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

