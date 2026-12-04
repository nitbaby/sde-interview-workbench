/// <reference types="vitest/config" />
import { defineConfig, type PluginOption } from 'vite';
import react from '@vitejs/plugin-react';

// Day 26 CORS experiment, fix #2: the dev-server proxy.
//   npm run dev        -> browser at :5190 calls http://localhost:8099/api directly (cross-origin -> CORS error
//                         until the mock server runs with CORS=1)
//   npm run dev:proxy  -> `vite --mode proxy`: the app calls /api on its own origin and Vite forwards it
//                         to the mock server, so the browser never sees a cross-origin request.
const MOCK = 'http://localhost:8099';
const apiProxy = { '/api': { target: MOCK, changeOrigin: true } };

export default defineConfig(async ({ mode }) => {
  const plugins: PluginOption[] = [react()];

  // `npm run analyze` -> dist/stats.html (treemap of what is in the bundle)
  if (mode === 'analyze') {
    const { visualizer } = await import('rollup-plugin-visualizer');
    plugins.push(visualizer({ filename: 'dist/stats.html', gzipSize: true, template: 'treemap' }));
  }

  return {
    plugins,
    server: {
      port: 5190,
      strictPort: true,
      proxy: mode === 'proxy' ? apiProxy : undefined,
    },
    // `npm run preview` serves the production build; it also needs /api forwarded (nginx plays this role in Docker).
    preview: { port: 5191, strictPort: true, proxy: apiProxy },
    test: {
      environment: 'jsdom',
      globals: true,
      setupFiles: ['tests/setup.ts'],
      include: ['tests/**/*.test.{ts,tsx}'],
      css: false,
    },
  };
});
