import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// The source files use JSX inside plain .js files (legacy CRA layout), so the
// esbuild loader is told to treat .js as JSX. Build output goes to build/ so the
// Maven build keeps copying src/main/frontend/build into the Spring static dir.
export default defineConfig({
  base: '/',
  plugins: [react({ include: '**/*.{js,jsx}' })],
  server: {
    port: 3000,
    open: false,
  },
  build: {
    outDir: 'build',
    emptyOutDir: true,
  },
  esbuild: {
    loader: 'jsx',
    include: /src\/.*\.jsx?$/,
    exclude: /node_modules/,
  },
  optimizeDeps: {
    esbuildOptions: {
      loader: { '.js': 'jsx' },
    },
  },
  test: {
    globals: true,
    environment: 'jsdom',
    setupFiles: './src/setupTests.js',
  },
});
