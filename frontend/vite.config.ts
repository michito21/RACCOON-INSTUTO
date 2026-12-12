
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

const backend = 'http://127.0.0.1:8080'

export default defineConfig({
  plugins: [react()],

  server: {
    host: '127.0.0.1',
    port: 5173,
    strictPort: true,

    proxy: {
      '/api': {
        target: backend,
        changeOrigin: false,
      },

      '/actuator': {
        target: backend,
        changeOrigin: false,
      },

      '/oauth2': {
        target: backend,
        changeOrigin: false,
      },

      '/login': {
        target: backend,
        changeOrigin: false,
      },

      '/logout': {
        target: backend,
        changeOrigin: false,
      },
    },
  },
})
