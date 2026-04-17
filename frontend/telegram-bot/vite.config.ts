import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'
import vueDevTools from 'vite-plugin-vue-devtools'
import vuetify from 'vite-plugin-vuetify'


// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vuetify(),
    vueJsx(),
    vueDevTools(),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8081',
        changeOrigin: true,
      }
    },
    // middlewareMode: false,
    // middleware: [
    //   (req, res, next) => {
    //     // Redirect all non-file requests to index.html (SPA History API fallback)
    //     if (req.url.match(/^\/[^.]*(?!\.html)$/) && !req.url.startsWith('/personen')) {
    //       req.url = '/index.html'
    //     }
    //     next()
    //   }
    // ]
  }
})
