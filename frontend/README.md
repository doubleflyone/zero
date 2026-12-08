# 每日设备巡检系统

项目由 Vue 3 前端和 Spring Boot/MyBatis 后端组成，数据存储在 MySQL 中。

## 启动

1. 创建 MySQL 数据库：`inspection_db`。
2. 按 `.env.example` 设置后端进程环境变量。`JWT_SECRET` 必须至少 32 字节；首次启动可通过 `ADMIN_INITIAL_PASSWORD` 创建管理员。
3. 启动后端：

   ```powershell
   cd ../backend
   mvn spring-boot:run
   ```

4. 启动前端：

   ```powershell
   npm install
   npm run dev
   ```

前端运行在 `http://localhost:3000`，并将 `/api` 代理到 `http://localhost:8080`。

## 博客首页

登录后默认进入博客首页。管理员可以发布、编辑和删除文章；文章内容保存在 MySQL 的 `blog_posts` 表中，封面图默认保存在 `backend/data/uploads`。可通过 `UPLOAD_DIR` 修改图片目录，部署时请同时备份数据库和该图片目录。

## 验证

```powershell
npm run lint
npm run build
cd ../backend
mvn test
```
