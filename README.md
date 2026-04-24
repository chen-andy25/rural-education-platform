# 乡村助学平台

仓库当前只保留一条运行主线：`backend/` + `client/` + `database/`。

```text
rural-education-platform/
├── backend/     # Spring Boot + Maven 主后端（唯一运行入口）
├── client/      # React + Vite 前端
├── database/    # schema.sql / seed.sql / README
├── docs/        # 项目文档
└── README.md
```

## 当前主线

- 后端以 `backend/` 为唯一运行基线
- 前端以 `client/` 为唯一运行基线
- 接口路由为：
  - `/auth/*`
  - `/admin/*`
  - `/teacher/*`
  - `/student/*`
  - `/parent/*`
- 健康检查路径：`GET /health`
- 实时通信入口：`/ws`
- 数据库基准：[`database/schema.sql`](/D:/rural-education-platform/database/schema.sql) 与 [`database/seed.sql`](/D:/rural-education-platform/database/seed.sql)
- 上传目录通过环境变量 `APP_UPLOAD_DIR` 配置，默认位于仓库根目录 `uploads/`

## 快速开始

1. 初始化数据库

```powershell
cd database
.\reset-local.ps1 -DbPassword "8908"
```

2. 启动 Java 后端

```powershell
cd backend
.\start-local.ps1 -DbPassword "8908"
```

3. 启动 React 前端

```powershell
cd client
npm install
npm run dev
```

4. 验证服务

- 前端：`http://localhost:5173`
- 后端：`http://localhost:3002`
- 健康检查：`http://localhost:3002/health`

补充说明：

- 如果对方机器的 MySQL 密码不是 `8908`，把上面两条命令里的 `-DbPassword` 改成对方本地密码即可
- 如果对方机器本地 MySQL 仍使用 `root / 8908`，可以直接按默认命令启动
- 当前仓库保留了本地 AI、JWT 等配置，适合课程演示或本地联调打包交付

## 默认开发契约

- 服务端口：`3002`
- 登录/刷新返回：`data.access_token`
- refresh token 使用 `HttpOnly Cookie`
- cookie path 固定为 `/auth`
- 统一响应结构：

```json
{
  "success": true,
  "status": "success",
  "message": "OK",
  "data": {}
}
```

## 常用命令

```powershell
cd backend
.\mvnw.cmd test

cd client
npm run build
```

## 数据库说明

- 详见 [`database/README.md`](/D:/rural-education-platform/database/README.md)
- `students.guardian_id` 引用 `parents.id`
- `psychological_assessments.assessor_id` 与 `resource_shares.shared_by` 统一使用 `users.id`

## 文档入口

- [`docs/00-README.md`](/D:/rural-education-platform/docs/00-README.md)
- [`docs/06-local-deployment.md`](/D:/rural-education-platform/docs/06-local-deployment.md)
