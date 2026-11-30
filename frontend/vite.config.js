import tailwindcss from "@tailwindcss/vite"
import vue from "@vitejs/plugin-vue"
import { defineConfig, loadEnv } from "vite"

// 개발 서버는 /api 요청을 백엔드로 넘긴다 → 브라우저 기준 같은 출처라 백엔드에 CORS를 열지 않는다.
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), "")
  return {
    plugins: [vue(), tailwindcss()],
    server: {
      port: Number(env.VITE_PORT ?? 5173),
      proxy: {
        "/api": { target: env.VITE_API_TARGET ?? "http://localhost:8080", changeOrigin: true },
      },
    },
  }
})
