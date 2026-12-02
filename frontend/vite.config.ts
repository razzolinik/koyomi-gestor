import { defineConfig } from 'vitest/config'
import react from '@vitejs/plugin-react'
import tailwindcss from '@tailwindcss/vite'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server: {
    port: 5173,
    strictPort: true,
    // Mismo origen que la API: la cookie de sesión y la de CSRF viajan sin CORS.
    proxy: { '/api': 'http://localhost:8080' },
  },
  test: { environment: 'node', include: ['src/**/*.test.ts'] },
})
