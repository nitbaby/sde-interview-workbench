import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

// Relative base + HashRouter => the built site works from any sub-path
// (GitHub Pages project sites, S3, Netlify, a plain static server...).
export default defineConfig({
  base: './',
  plugins: [react()],
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          react: ['react', 'react-dom', 'react-router-dom'],
          markdown: ['react-markdown', 'remark-gfm'],
        },
      },
    },
  },
  // Only the app's own tests: labs/ projects have their own test setups.
  test: { environment: 'node', include: ['src/**/*.test.ts'] },
});
