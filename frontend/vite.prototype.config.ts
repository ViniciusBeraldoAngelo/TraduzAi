import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Build só do protótipo da prática, com caminhos relativos, para publicar como página estática.
export default defineConfig({
  plugins: [react()],
  base: './',
  build: {
    outDir: 'dist-prototype',
    emptyOutDir: true,
    rollupOptions: { input: 'prototype.html' },
  },
})
