import { defineConfig } from '@vben/vite-config';

import { loadEnv } from 'vite';

export default defineConfig(async ({ mode }) => {
  const env = loadEnv(mode, process.cwd());
  return {
    vite: {
      server: {
        proxy: {
          '^/api(?:/|$)': {
            changeOrigin: true,
            rewrite: (path) => path.replace(/^\/api/, ''),
            target: env.VITE_API_PROXY_TARGET || 'http://127.0.0.1:8080',
          },
        },
      },
    },
  };
});
