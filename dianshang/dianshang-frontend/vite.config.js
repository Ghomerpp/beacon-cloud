import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 开发期把 /api 和 /images（商品图片）代理到后端 8081 端口
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:8081',
        changeOrigin: true
      },
      '/images': {
        target: 'http://127.0.0.1:8081',
        changeOrigin: true
      }
    }
  }
})
