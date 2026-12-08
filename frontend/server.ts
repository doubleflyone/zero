import express from 'express';
import { createServer as createViteServer } from 'vite';
import path from 'path';

const app = express();
const BACKEND_URL = process.env.BACKEND_URL || 'http://localhost:8080';

async function startServer() {
  // 创建 Vite 服务器
  const vite = await createViteServer({
    server: { 
      middlewareMode: true,
      // 关键配置：代理所有 /api 请求到 Spring Boot
      proxy: {
        '/api': {
          target: BACKEND_URL,
          changeOrigin: true,
          secure: false,
        },
        '/uploads': {
          target: BACKEND_URL,
          changeOrigin: true,
          secure: false,
        },
      },
    },
    appType: 'spa',
  });

  // 使用 Vite 中间件
  app.use(vite.middlewares);

  const PORT = Number(process.env.PORT) || 3000;
  app.listen(PORT, '0.0.0.0', () => {
    console.log(`✅ Frontend Server running on http://localhost:${PORT}`);
    console.log(`🔄 Proxying backend requests to ${BACKEND_URL}`);
    console.log(`💾 Data is now persisted in MySQL database.`);
  });
}

startServer();
