# 设备巡检系统 - 微信小程序

本目录是「每日设备巡检系统」的微信小程序客户端，复用项目原有的 Spring Boot 后端 API。

## 功能

- 登录（用户名/密码 + JWT）
- 每日巡检填写（选日期、选卫星、按分类填写 UTC 00/08/16 三个时段状态、备注）
- 分类导航快速筛选
- 公告/博客浏览（列表 + 详情）
- 个人中心与退出登录

## 开发环境准备

1. 安装 [微信开发者工具](https://developers.weixin.qq.com/miniprogram/dev/devtools/download.html)
2. 打开开发者工具，导入项目，目录选择 `miniprogram/`
3. 填入你的 AppID（或在 `project.config.json` 中替换 `appid` 字段）
4. 在开发者工具 → 详情 → 本地设置中，勾选「不校验合法域名」（开发联调用）
5. 启动后端 Spring Boot 服务（默认 `http://localhost:8080`）

## 后端地址配置

在 `app.js` 中修改 `BASE_URL` 常量：

```js
const BASE_URL = 'http://localhost:8080'  // 本地开发
// const BASE_URL = 'https://your-domain.com'  // 生产环境
```

## 目录结构

```
miniprogram/
├── app.js              全局逻辑：启动检查登录、后端地址
├── app.json            页面注册、tabBar、全局样式
├── app.wxss            全局样式
├── project.config.json 项目配置（AppID 等）
├── sitemap.json
├── utils/
│   ├── request.js      请求封装：JWT 注入、401 拦截
│   ├── auth.js         token/用户存储
│   └── format.js       日期格式化工具
└── pages/
    ├── login/          登录页
    ├── inspection/     每日巡检填写（核心页面）
    ├── blog/           公告列表
    ├── blog-detail/    公告详情
    └── profile/        个人中心
```

## 对接的后端 API

| 功能       | 方法 | 路径                    | 鉴权 |
|------------|------|------------------------|------|
| 登录       | POST | `/api/login`           | 否   |
| 取当天巡检 | GET  | `/api/inspections?date=` | 是   |
| 更新巡检项 | POST | `/api/inspections/{id}`  | 是   |
| 博客列表   | GET  | `/api/blog-posts`      | 否   |
| 博客详情   | GET  | `/api/blog-posts/{id}` | 否   |

## 上线注意事项

1. 后端必须配置 HTTPS，微信生产环境不支持 HTTP 请求
2. 在小程序管理后台 → 开发管理 → 服务器域名，添加后端域名到 request 合法域名
3. 如果博客有封面图，还需将图片域名添加到 image/downloadFile 合法域名
4. `project.config.json` 中 `urlCheck: false` 仅用于开发，上线时开发者工具会自动校验

## 后续可扩展

- 接入 `wx.login` 微信原生登录
- 历史巡检记录查询
- 异常项统计概览
- 消息推送提醒
