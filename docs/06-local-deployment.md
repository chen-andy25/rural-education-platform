# 本地部署指南

本文档对应当前单仓主线：

```text
client/    React 前端
backend/   Spring Boot 后端
database/  MySQL 初始化脚本与种子资源
docs/      项目文档
uploads/   运行期上传目录
```

## 1. 环境要求

| 软件 | 推荐版本 | 说明 |
|------|----------|------|
| Java | 17 | `backend/` 运行时要求 |
| Node.js | 18 或 20 | `client/` 开发与构建 |
| MySQL | 8.0+ | 业务数据存储 |

建议先确认版本：

```bash
java -version
node -v
npm -v
mysql --version
```

## 2. 初始化数据库

### 方式 A：使用重置脚本（推荐，Windows）

脚本会完成三件事：

1. 重建 `rural_education_platform`
2. 执行 `schema.sql` 与 `seed.sql`
3. 将 `database/seed-assets/` 复制到运行期 `uploads/`

```powershell
cd database
.\reset-local.ps1 -DbPassword "你的密码"
```

如果本地 MySQL 就是 `root / 8908`，也可以直接使用默认值：

```powershell
cd database
.\reset-local.ps1
```

如需自定义目录，可额外传入：

```powershell
.\reset-local.ps1 -DbHost "127.0.0.1" -DbPort 3306 -DbUsername "root" -DbPassword "你的密码" -UploadDir "uploads"
```

### 方式 B：手动初始化

先创建数据库：

```sql
CREATE DATABASE IF NOT EXISTS rural_education_platform
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
```

再从仓库根目录执行：

```bash
mysql -u root -p rural_education_platform < database/schema.sql
mysql -u root -p rural_education_platform < database/seed.sql
```

如需让种子下载资源立即可用，再把 `database/seed-assets/` 下文件复制到仓库根目录 `uploads/`。

## 3. 启动后端

后端基线目录为 `backend/`，默认端口 `3002`。

### 推荐：使用本地启动脚本（适合打包给别人）

```powershell
cd backend
.\start-local.ps1 -DbPassword "你的密码"
```

如果对方机器仍使用项目当前默认约定 `root / 8908`，可以直接：

```powershell
cd backend
.\start-local.ps1
```

这个脚本会统一注入：

- 数据库连接
- JWT 本地密钥
- AI 本地配置
- 上传目录
- `local` profile

所以交付给别人时，不需要再手动一条条设置环境变量。

### Windows PowerShell

```powershell
cd backend

$env:SERVER_PORT="3002"
$env:SPRING_DATASOURCE_URL="jdbc:mysql://127.0.0.1:3306/rural_education_platform?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai"
$env:SPRING_DATASOURCE_USERNAME="root"
$env:SPRING_DATASOURCE_PASSWORD="你的密码"
$env:JWT_SECRET="please-change-this-secret-at-least-32-chars"
$env:CORS_ORIGIN="http://localhost:5173,http://127.0.0.1:5173"
$env:APP_UPLOAD_DIR="uploads"

.\mvnw.cmd spring-boot:run
```

### macOS / Linux

```bash
cd backend

export SERVER_PORT=3002
export SPRING_DATASOURCE_URL='jdbc:mysql://127.0.0.1:3306/rural_education_platform?useUnicode=true&characterEncoding=UTF-8&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Shanghai'
export SPRING_DATASOURCE_USERNAME=root
export SPRING_DATASOURCE_PASSWORD='你的密码'
export JWT_SECRET='please-change-this-secret-at-least-32-chars'
export CORS_ORIGIN='http://localhost:5173,http://127.0.0.1:5173'
export APP_UPLOAD_DIR='uploads'

./mvnw spring-boot:run
```

### 关键配置项

- `SERVER_PORT`：默认 `3002`
- `SPRING_DATASOURCE_*`：MySQL 连接信息
- `JWT_SECRET`：JWT 密钥，生产环境必须替换
- `REFRESH_TOKEN_PATH`：默认 `/auth`
- `REFRESH_TOKEN_EXPIRES_DAYS`：默认 `7`
- `APP_UPLOAD_DIR`：默认 `uploads`
- `AI_ENABLED` / `AI_API_KEY` / `AI_API_URL` / `AI_MODEL`：AI 能力配置

补充说明：

- refresh cookie 在 `localhost/127.0.0.1` 的 HTTP 本地调试场景会自动降级为非 `Secure`
- `FileStorageService` 会优先使用当前工作目录或上级目录中已存在的 `uploads/`

## 4. 启动前端

```powershell
cd client
npm install
npm run dev
```

Vite 已内置代理：

- `/auth` -> `http://localhost:3002`
- `/api` -> `http://localhost:3002`，并去掉 `/api` 前缀
- `/ws` -> `http://localhost:3002`
- `/uploads` -> `http://localhost:3002`

## 5. 验证部署

### 基础验证

```bash
curl http://localhost:3002/health
```

预期返回：

```json
{
  "success": true,
  "status": "success",
  "message": "OK",
  "data": {
    "service": "rural-education-platform",
    "status": "UP",
    "uptime": 12345
  }
}
```

### 访问地址

- 前端：`http://localhost:5173`
- 后端：`http://localhost:3002`
- 健康检查：`http://localhost:3002/health`

### 默认测试账号

详见 `docs/07-role-accounts.md`，种子数据默认密码统一为 `123456`。

## 6. 常用验证命令

```powershell
cd backend
.\mvnw.cmd test

cd ..\client
npm run build
```

## 7. 打包给别人时怎么启动

如果你是把整个项目源码直接打包给别人，在对方本地启动时建议按下面流程：

1. 让对方先安装 `Java 17`、`Node.js 18/20`、`MySQL 8`
2. 在对方机器执行 `database/reset-local.ps1 -DbPassword "对方自己的 MySQL 密码"`
3. 在对方机器执行 `backend/start-local.ps1 -DbPassword "对方自己的 MySQL 密码"`
4. 前端执行 `cd client && npm install && npm run dev`
5. 浏览器访问 `http://localhost:5173`

最省事的交付约定有两种：

1. 约定对方 MySQL 也使用 `root / 8908`
2. 不改仓库里的 AI key、JWT、密码等内容，只在启动时把 `-DbPassword` 换成对方本地密码

为了避免旧数据库残留配置影响运行，交付时优先让对方执行 `reset-local.ps1`，不要直接复用旧库。

## 8. 常见问题

### 8.1 MySQL 连接失败

优先检查：

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- MySQL 服务是否已启动

### 8.2 登录后立刻 401

优先检查：

- 登录响应里是否有 `data.access_token`
- 浏览器是否成功写入 `/auth` 路径下的 refresh cookie
- `JWT_SECRET` 是否稳定一致

### 8.3 WebSocket 无法连接

优先检查：

- 后端是否已启动
- 前端是否通过 `/ws` 建立 SockJS 连接
- STOMP `Authorization` 头是否带上 access token

### 8.4 上传或下载文件失败

优先检查：

- `APP_UPLOAD_DIR` 是否存在
- `uploads/` 下是否有种子资源或上传文件
- 代理是否正确转发 `/uploads`

### 8.5 聊天链路异常或消息不持久化

如果本地库还保留旧版 `messages.content` 结构，而不是当前的 `messages.message` 字段，聊天相关 SQL 会直接失效。

处理方式：

1. 重建 `rural_education_platform`
2. 重新执行 `database/schema.sql`
3. 重新执行 `database/seed.sql`

不要继续复用旧聊天表结构。
