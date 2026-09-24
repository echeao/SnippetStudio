import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'
import { defineConfig } from 'vite'
import path from 'path'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    react(),
    tailwindcss(),
  ],
  resolve: {
    alias: {
      // 路径别名：指向 web/src 目录
      '@': path.resolve(import.meta.dirname, './src'),
    },
  },
  server: {
    // 固定端口 9527 与本地开机自启常驻服务一致
    port: 9527,
  },
})
