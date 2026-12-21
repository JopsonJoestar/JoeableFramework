import { cwd } from 'node:process';
import { fileURLToPath } from 'node:url';

import { defineConfig } from '@vben/vite-config';

import { loadEnv } from 'vite';

export default defineConfig(async ({ mode }) => {
  const env = loadEnv(mode, cwd());
  return {
    vite: {
      build: {
        rolldownOptions: {
          output: {
            assetFileNames: 'assets/[ext]/[name]-[hash].[ext]',
            chunkFileNames: 'assets/js/[name]-[hash].js',
            entryFileNames: 'assets/js/entry-[name]-[hash].js',
          },
        },
      },
      resolve: {
        alias: [
          {
            // 只替换动态入口，离线实现继续从 @iconify/vue/offline 加载。
            find: /^@iconify\/vue$/,
            replacement: fileURLToPath(
              import.meta.resolve('@joeable/core/adapter/icons'),
            ),
          },
        ],
      },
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
