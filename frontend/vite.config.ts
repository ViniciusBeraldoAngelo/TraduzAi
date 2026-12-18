import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// Em desenvolvimento, /api é repassado para o back-end Spring Boot.
// O cabeçalho Origin é removido porque, pelo proxy, a chamada já é de mesma origem;
// assim o Vite funciona em qualquer porta sem mexer no CORS do back-end.
export default defineConfig({
  plugins: [react()],
  server: {
    proxy: {
      '/api': {
        target: process.env.VITE_API_PROXY ?? 'http://localhost:8080',
        configure: (proxy) => {
          proxy.on('proxyReq', (proxyReq) => proxyReq.removeHeader('origin'))
        },
      },
    },
  },
})
