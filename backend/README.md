# 巡检系统 Java 后端

要求 Java 17、Maven 3.6+ 和 MySQL 5.7/8.0+。启动前请先创建 `inspection_db`，并设置以下环境变量：

- `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`
- `JWT_SECRET`：至少 32 字节的随机密钥
- `ADMIN_INITIAL_PASSWORD`：仅首次创建管理员时需要

启动命令：

```powershell
mvn spring-boot:run
```

服务默认监听 `http://localhost:8080`。数据库表会自动创建，旧版本缺少的巡检字段会在启动时补齐。
