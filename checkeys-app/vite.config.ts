import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    // Acessível pela rede e por túnel HTTPS (cloudflared/ngrok) para testar no celular.
    host: true,
    allowedHosts: ['.trycloudflare.com', '.ngrok-free.app', '.ngrok.app'],
    // O app chama /api no mesmo endereço e o Vite repassa para a API Spring Boot.
    // Em outro host (ex.: container "backend" no Docker), defina API_PROXY_TARGET=http://backend:8080.
    // O cabeçalho Origin é removido: pelo proxy a chamada é da mesma origem da página, e sem isso
    // a API recusaria (403, CORS) os POSTs feitos pelo endereço do túnel.
    proxy: {
      '/api': {
        target: process.env.API_PROXY_TARGET || 'http://localhost:8080',
        configure: (proxy) => proxy.on('proxyReq', (req) => req.removeHeader('origin')),
      },
    },
  },
  build: {
    chunkSizeWarningLimit: 1500,
  },
})
