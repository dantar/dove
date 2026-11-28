import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'
import vueDevTools from 'vite-plugin-vue-devtools'
import { VitePWA } from 'vite-plugin-pwa'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    vueJsx(),
    //vueDevTools(),
    VitePWA({
      // the update is offered by PwaUpdatePrompt.vue, which also registers the service worker
      registerType: 'prompt',
      injectRegister: false,
      // icons are already matched by workbox.globPatterns
      includeManifestIcons: false,
      manifest: {
        id: '/',
        name: 'Dove',
        short_name: 'Dove',
        description: 'Gestione magazzino con codici QR',
        lang: 'it',
        start_url: '/',
        scope: '/',
        display: 'standalone',
        background_color: '#ffffff',
        theme_color: '#1f4e79',
        icons: [
          { src: 'pwa-64x64.png', sizes: '64x64', type: 'image/png' },
          { src: 'pwa-192x192.png', sizes: '192x192', type: 'image/png' },
          { src: 'pwa-512x512.png', sizes: '512x512', type: 'image/png' },
          { src: 'maskable-icon-512x512.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' },
        ],
      },
      workbox: {
        // app shell only: API, images and the runtime config.json always go to the network
        globPatterns: ['**/*.{js,css,html,ico,png,svg}'],
        globIgnores: ['config.json', 'config.template.json'],
        navigateFallback: '/index.html',
        navigateFallbackDenylist: [/^\/backend\//, /^\/images\//],
        cleanupOutdatedCaches: true,
      },
      devOptions: {
        enabled: false,
      },
    }),
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
})
