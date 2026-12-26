import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '')
  const gateway = env.GATEWAY_URL || 'http://localhost:8085'

  return {
    plugins: [react()],
    server: {
      port: 3000,
      strictPort: true,
      // Tout ce qui commence par /api est envoyé à la Gateway.
      // Le navigateur ne parle qu'à localhost:3000 : pas de problème CORS.
      proxy: {
        '/api': {
          target: gateway,
          changeOrigin: true,
          configure(proxy) {
            proxy.on('proxyReq', (requete) => requete.removeHeader('origin'))
            proxy.on('error', (_erreur, _requete, reponse) => {
              if (reponse.writeHead && !reponse.headersSent) {
                reponse.writeHead(502, { 'Content-Type': 'application/json' })
                reponse.end(JSON.stringify({ message: 'La Gateway ne répond pas. Vérifiez que Docker est lancé.' }))
              }
            })
          },
        },
      },
    },
  }
})
