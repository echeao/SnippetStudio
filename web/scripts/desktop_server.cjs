/**
 * ============================================================================
 * SnippetStudio 本地桌面静默微核服务 (Desktop Micro Server)
 * 核心目标：
 * 1. 极致轻量：纯 Node.js 原生 http/fs 模块，无任何第三方依赖
 * 2. 内存占用仅 10MB 左右，CPU 待机 0.0%
 * 3. 端口防抢占：自动检查 9527 端口，若已运行则优雅退出复用已有服务
 * 4. 完整的单页应用 (SPA) 路由与 MIME Type 支持
 * ============================================================================
 */

const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = 9527;
const HOST = '127.0.0.1';
const DIST_DIR = path.resolve(__dirname, '../dist');

// 常见静态文件 MIME 类型映射
const MIME_TYPES = {
  '.html': 'text/html; charset=utf-8',
  '.js': 'application/javascript; charset=utf-8',
  '.css': 'text/css; charset=utf-8',
  '.json': 'application/json; charset=utf-8',
  '.webmanifest': 'application/manifest+json; charset=utf-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.gif': 'image/gif',
  '.svg': 'image/svg+xml',
  '.ico': 'image/x-icon',
  '.woff2': 'font/woff2',
  '.woff': 'font/woff',
  '.ttf': 'font/ttf',
};

const { handleVaultApi } = require('./vault_service.cjs');

const server = http.createServer(async (req, res) => {
  // 优先拦截并分发本地原生代码库 API 请求 (0 授权原生落盘)
  if (await handleVaultApi(req, res)) {
    return;
  }

  // 规范化请求路径
  const parsedUrl = new URL(req.url, `http://${HOST}:${PORT}`);
  let pathname = decodeURIComponent(parsedUrl.pathname);

  if (pathname === '/') {
    pathname = '/index.html';
  }

  let filePath = path.join(DIST_DIR, pathname);

  // 安全检查：防止目录穿越攻击
  if (!filePath.startsWith(DIST_DIR)) {
    res.writeHead(403, { 'Content-Type': 'text/plain' });
    res.end('403 Forbidden');
    return;
  }

  fs.stat(filePath, (err, stats) => {
    // 若请求的文件不存在且非静态资源，回退给 index.html (SPA 支持)
    if (err || !stats.isFile()) {
      const ext = path.extname(pathname);
      if (!ext || ext === '.html') {
        filePath = path.join(DIST_DIR, 'index.html');
      } else {
        res.writeHead(404, { 'Content-Type': 'text/plain' });
        res.end('404 Not Found');
        return;
      }
    }

    const ext = path.extname(filePath).toLowerCase();
    const contentType = MIME_TYPES[ext] || 'application/octet-stream';

    // 静态资源缓存控制：支持本地秒开
    const headers = {
      'Content-Type': contentType,
      'Access-Control-Allow-Origin': '*',
    };

    if (ext === '.html' || ext === '.webmanifest' || pathname === '/sw.js') {
      headers['Cache-Control'] = 'no-cache, no-store, must-revalidate';
    } else {
      headers['Cache-Control'] = 'public, max-age=31536000, immutable';
    }

    res.writeHead(200, headers);
    fs.createReadStream(filePath).pipe(res);
  });
});

// 端口监听错误处理：若端口已占用，说明已经有实例在跑，直接退出
server.on('error', (err) => {
  if (err.code === 'EADDRINUSE') {
    // 端口已被占用，直接退出由已有进程继续服务
    process.exit(0);
  } else {
    console.error('微核服务异常:', err);
    process.exit(1);
  }
});

server.listen(PORT, HOST, () => {
  console.log(`[SnippetStudio MicroServer] 运行于 http://${HOST}:${PORT}`);
});
