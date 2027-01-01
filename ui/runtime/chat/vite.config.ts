import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

// 개발 서버에서도 배포와 같은 하위 경로와 호스트 세션을 사용한다.
export default defineConfig(({ command }) => {
  const backend = command === 'serve' ? new URL(process.env.CHAT_DEV_URL ?? 'http://127.0.0.1:8080/chat/') : null
  const base = backend ? backend.pathname.replace(/\/?$/, '/') : './'
  return {
    base,
    plugins: [react()],
    build: { outDir: '../build/chat', emptyOutDir: true },
    server: backend ? {
      host: '127.0.0.1',
      proxy: {
        [base + 'login']: backend.origin,
        [base + 'api/']: backend.origin,
        [base + 'signal/']: { target: backend.origin, ws: true },
      },
    } : undefined,
  }
})
