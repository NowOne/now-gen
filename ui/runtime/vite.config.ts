import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'
import tailwind from '@tailwindcss/vite'
export default defineConfig(({ mode }) => ({
  base: './',
  plugins: [react(), tailwind()],
  build: {
    emptyOutDir: true,
    rolldownOptions: {
      input:
        mode === 'nowjs'
          ? { nowjs: 'src/main.tsx', auth: 'src/auth.ts', pages: 'src/pages.ts' }
          : 'index.html',
      output: {
        entryFileNames: '[name].min.js',
        assetFileNames: (a) =>
          a.names[0]?.endsWith('.css') ? '[name].min.css' : 'assets/[name]-[hash][extname]',
      },
    },
  },
}))
