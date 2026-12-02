import { fileURLToPath } from 'node:url'
import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import { pageInputs, staticPages } from './seo/plugin.js'

const root = fileURLToPath(new URL('.', import.meta.url))

// Site com várias páginas: cada pasta com index.html (ver src/content.js e seo/) vira
// uma URL, com metas e conteúdo já no HTML. O React monta só a ferramenta.
// Em desenvolvimento, /api e repassado para o Spring Boot local.
// Em producao quem faz isso e o nginx (ver nginx.conf).
export default defineConfig({
  appType: 'mpa',
  plugins: [react(), staticPages(root)],
  build: {
    rollupOptions: {
      input: pageInputs(root),
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api': 'http://localhost:8080',
    },
  },
})
