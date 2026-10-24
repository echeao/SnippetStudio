import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { defineConfig, type Plugin } from 'vite'
import path from 'path'
import { createRequire } from 'module'

const require = createRequire(import.meta.url)
// eslint-disable-next-line @typescript-eslint/no-explicit-any
let handleVaultApi: any = null
try {
  const vaultModule = require('./scripts/vault_service.cjs')
  handleVaultApi = vaultModule.handleVaultApi
} catch {}

/** 本地原生物理代码库中间件插件 */
function vaultDevServerPlugin(): Plugin {
  return {
    name: 'snippetstudio-vault-plugin',
    configureServer(server) {
      if (!handleVaultApi) return
      server.middlewares.use(async (req, res, next) => {
        if (req.url && req.url.startsWith('/api/vault')) {
          try {
            const handled = await handleVaultApi(req, res)
            if (handled) return
          } catch (err) {
            console.error('[Vite Vault Middleware] 异常:', err)
          }
        }
        next()
      })
    },
  }
}

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    react(),
    tailwindcss(),
    vaultDevServerPlugin(),
  ],
  resolve: {
    alias: {
      // 路径别名：指向 web/src 目录
      '@': path.resolve(import.meta.dirname, './src'),
    },
  },
  server: {
    // 固定端口 9527：本地 Vault 中间件与既有浏览器书签保持一致
    port: 9527,
  },
})

