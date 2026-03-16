# 巡检系统 Java 后端

这是一个用于卫星巡检系统的 Spring Boot 后端项目。它使用 **MyBatis** 进行数据访问，并连接到 **MySQL** 数据库。

## 环境要求

- Java 17 或更高版本
- Maven 3.6+ (可选，你可以使用项目自带的 wrapper)
- MySQL Server (版本 5.7 或 8.0+)

## 数据库配置

在运行应用程序之前，你需要有一个正在运行且可访问的 MySQL 服务器。

1. 创建一个名为 `inspection_db` 的数据库（或者让应用程序自动创建）。
2. 如果你的 MySQL 用户名/密码与默认值不同，请在 `src/main/resources/application.properties` 中更新数据库凭据：
   ```properties
   spring.datasource.username=root
   spring.datasource.password=123456
   ```

*注意：应用程序已配置为在启动时使用 `schema.sql` 文件自动创建必要的表。*

## 如何运行

1. 打开终端并导航到此目录 (`java-backend`)。
2. 使用 Maven 运行应用程序：

   ```bash
   # Windows 系统
   mvnw.cmd spring-boot:run

   # Mac/Linux 系统
   ./mvnw spring-boot:run
   ```

   *如果你在全局安装了 Maven，你可以直接运行 `mvn spring-boot:run`*

3. 服务器将在 `http://localhost:8080` 上启动。
  
## 连接前端

要将 Vue 前端连接到此 Java 后端：

1. 打开 `src/config.ts`（或前端中定义 API 基础 URL 的任何位置）。
2. 将 API URL 从 `http://localhost:3000/api` 更改为 `http://localhost:8080/api`。
3. 重启前端开发服务器。

## 默认管理员账号

当应用程序首次启动时，它会自动创建一个默认的管理员账号：
- **用户名:** `admin`
- **密码:** `admin123`
