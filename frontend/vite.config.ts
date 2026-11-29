import { defineConfig } from 'vite';

export default defineConfig({
  base: '/',
  build: {
    outDir: '../src/main/resources/static/assets',
    emptyOutDir: true,
    rollupOptions: {
      input: {
        'private/client-dashboard': 'src/ts/dashboards/client-dashboard.ts',
        'private/admin': 'src/ts/dashboards/admin-dashboard.ts',

        'private/ops-supervision-dashboard': 'src/ts/dashboards/ops-supervision-dashboard.ts',

        'private/ops-dashboard': 'src/ts/dashboards/operations/ops-dashboard.ts',
        'private/ops-planification-dashboard': 'src/ts/dashboards/operations/ops-planification-dashboard.ts',
        'private/ops-coverage-dashboard': 'src/ts/dashboards/operations/ops-coverage-dashboard.ts',
        'private/ops-patrols-dashboard': 'src/ts/dashboards/operations/ops-patrols-dashboard.ts',
      },
      output: {
        entryFileNames: '[name].js',
        chunkFileNames: 'chunks/[name]-[hash].js',
        assetFileNames: 'assets/[name]-[hash][extname]',
      }
    }
  },
  server: {
    port: 5173,
    proxy: { '/api': 'http://localhost:8080' }
  }
});
