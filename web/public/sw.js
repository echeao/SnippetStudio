/**
 * ============================================================================
 * SnippetStudio 原生高性能 Service Worker 离线守护引擎
 * 核心策略：
 * 1. 静态资源 Cache-First / Stale-While-Revalidate：150ms 纯本地秒开
 * 2. HTML 导航 Network-First：断网时优雅回退至本地离线外壳
 * 3. GitHub API 与外部网络穿透不缓存，保障业务数据实时性
 * ============================================================================
 */

const CACHE_NAME = 'snippet-studio-cache-v1.3';

// 核心预缓存文件清单
const PRECACHE_URLS = [
  '/',
  '/index.html',
  '/favicon.svg',
  '/pwa-192x192.png',
  '/pwa-512x512.png',
  '/manifest.webmanifest',
  '/fonts/jetbrains-mono-regular.ttf',
  '/fonts/maple-mono-regular.ttf',
];

// 安装阶段：预缓存核心静态资产并立即接管
self.addEventListener('install', (event) => {
  event.waitUntil(
    caches.open(CACHE_NAME).then((cache) => {
      return cache.addAll(PRECACHE_URLS).catch((err) => {
        console.warn('[SW] 部分非关键预缓存资源加载失败:', err);
      });
    }).then(() => self.skipWaiting())
  );
});

// 监听前台更新指令
self.addEventListener('message', (event) => {
  if (event.data && event.data.type === 'SKIP_WAITING') {
    self.skipWaiting();
  }
});

// 激活阶段：清理废弃版本缓存
self.addEventListener('activate', (event) => {
  event.waitUntil(
    caches.keys().then((cacheNames) => {
      return Promise.all(
        cacheNames
          .filter((name) => name !== CACHE_NAME)
          .map((name) => caches.delete(name))
      );
    }).then(() => self.clients.claim())
  );
});

// 请求拦截阶段
self.addEventListener('fetch', (event) => {
  const request = event.request;
  const url = new URL(request.url);

  // 1. 过滤非 GET 请求以及浏览器扩展、外部 API 请求
  if (request.method !== 'GET') return;
  if (!url.protocol.startsWith('http')) return;

  // 排除 GitHub API、网络通信等动态数据接口
  if (url.hostname.includes('api.github.com') || url.pathname.startsWith('/api/')) {
    return;
  }

  // 2. 页面导航请求 (HTML)：Network-First 策略，离线时回退到缓存
  if (request.mode === 'navigate') {
    event.respondWith(
      fetch(request)
        .then((response) => {
          if (response.status === 200) {
            const responseClone = response.clone();
            caches.open(CACHE_NAME).then((cache) => cache.put(request, responseClone));
          }
          return response;
        })
        .catch(() => {
          return caches.match('/index.html').then((cached) => {
            return cached || caches.match('/');
          });
        })
    );
    return;
  }

  // 3. 静态构建产物 (JS/CSS/SVG/字体/图片)：Stale-While-Revalidate 策略
  if (
    url.pathname.startsWith('/assets/') ||
    url.pathname.endsWith('.js') ||
    url.pathname.endsWith('.css') ||
    url.pathname.endsWith('.svg') ||
    url.pathname.endsWith('.woff2') ||
    url.pathname.endsWith('.ttf') ||
    url.pathname.endsWith('.png')
  ) {
    event.respondWith(
      caches.match(request).then((cachedResponse) => {
        const fetchPromise = fetch(request)
          .then((networkResponse) => {
            if (networkResponse && networkResponse.status === 200) {
              const clone = networkResponse.clone();
              caches.open(CACHE_NAME).then((cache) => cache.put(request, clone));
            }
            return networkResponse;
          })
          .catch(() => cachedResponse);

        // 如果本地已缓存则立即返回（极速秒开），同时后台拉取更新
        return cachedResponse || fetchPromise;
      })
    );
    return;
  }

  // 4. 其他常规请求：直接走网络，网络失败时尝试缓存
  event.respondWith(
    fetch(request).catch(() => caches.match(request))
  );
});
