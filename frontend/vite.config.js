import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';

const spaHtmlBypass = (req) => {
  if (req.headers.accept && req.headers.accept.includes('text/html')) {
    return '/index.html';
  }
};

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const apiTarget = env.VITE_API_URL || 'http://localhost:8080';

  return {
    plugins: [react()],
    server: {
      port: 5173,
      host: true,
      proxy: {
        '/auth': {
          target: apiTarget,
          changeOrigin: true,
          secure: false,
          bypass: spaHtmlBypass,
        },
        '/shipments': {
          target: apiTarget,
          changeOrigin: true,
          secure: false,
          bypass: spaHtmlBypass,
        },
        '/tracking': {
          target: apiTarget,
          changeOrigin: true,
          secure: false,
          bypass: spaHtmlBypass,
        },
        '/notifications': {
          target: apiTarget,
          changeOrigin: true,
          secure: false,
          bypass: spaHtmlBypass,
        },
      },
    },
  };
});
