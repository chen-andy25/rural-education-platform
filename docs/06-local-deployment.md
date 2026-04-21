# 本地部署指南

本文档对应当前单仓 Java 主线结构：

```text
client/   React 前端
backend/  Spring Boot 后端
database/ MySQL 初始化脚本
docs/     文档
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

在 MySQL 中创建库：

```sql
CREATE DATABASE IF NOT EXISTS rural_education_platform
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_unicode_ci;
```

然后从仓库根目录执行：

```bash
mysql -u root -p rural_education_platform < database/schema.sql
mysql -u root -p rural_education_platform < database/seed.sql
```

`database/schema.sql` 与 `database/seed.sql` 是唯一数据库基准，后端代码默认按这两份脚本对应的表结构工作。

如果你之前用过旧版本本地库，尤其是 `messages` 表仍然是 `content` 字段而不是 `message` 字段，不能继续直接复用旧库。当前后端会在启动时校验聊天表结构，发现旧结构后直接报错并提示重建。

推荐直接按下面顺序重建：

```bash
mysql -u root -p -e "DROP DATABASE IF EXISTS rural_education_platform; CREATE DATABASE rural_education_platform DEFAULT CHARACTER SET utf8mb4 DEFAULT COLLATE utf8mb4_unicode_ci;"
mysql -u root -p rural_education_platform < database/schema.sql
mysql -u root -p rural_education_platform < database/seed.sql
```

注意：重建后旧本地聊天记录会被清空，演示数据以仓库种子数据为准。

## 3. 启动后端

后端基线目录为 `backend/`，默认监听 `3002`。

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
- `JWT_SECRET`：JWT 密钥，生产环境必须更换
- `REFRESH_TOKEN_PATH`：默认 `/auth`
- `APP_UPLOAD_DIR`：默认 `uploads`
- `AI_*`：如需启用 AI 能力，可继续配置 `AI_ENABLED`、`AI_API_KEY`、`AI_API_URL`、`AI_MODEL`

## 4. 启动前端

前端目录为 `client/`：

```powershell
cd client
npm install
npm run dev
```

Vite 已内置代理：

- `/api` -> `http://localhost:3002`
- `/ws` -> `http://localhost:3002`
- `/uploads` -> `http://localhost:3002`

因此前端本地开发无需额外改代理配置。

## 5. 验证部署

### 基础验证

```bash
curl http://localhost:3002/health
```

预期返回：

```json
{
  "status": "success",
  "message": "OK",
  "data": {
    "service": "rural-education-platform",
    "status": "UP",
    "uptime": 12345
  }
}
```

### 前端访问

- 前端开发地址：`http://localhost:5173`
- 后端地址：`http://localhost:3002`

### 默认测试账号

种子数据密码统一为 `123456`：

| 角色 | 用户名 |
|------|--------|
| 管理员 | `admin1` |
| 教师 | `teacher1` |
| 学生 | `student1` |
| 家长 | `parent1` |

## 6. 常用验证命令

```powershell
# 后端测试
cd backend
.\mvnw.cmd test

# 前端构建
cd client
npm run build
```

## 7. 常见问题

### 7.1 MySQL 连接失败

优先检查：

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- MySQL 服务是否已启动

### 7.2 前端调用 401

优先检查：

- 登录响应中是否拿到了 `data.access_token`
- 浏览器是否正确带上 `/auth` 路径下的 refresh token cookie
- `JWT_SECRET` 是否稳定一致

### 7.3 WebSocket 无法连接

优先检查：

- 后端是否已启动
- 前端是否通过 `/ws` 建立 SockJS 连接
- 访问令牌是否已写入前端 store 并随 STOMP `Authorization` 头发送

### 7.4 上传文件访问失败

优先检查：

- `APP_UPLOAD_DIR` 是否存在
- 上传记录中的 `file_path` 是否指向 `uploads/...`
- 代理是否已转发 `/uploads`

### 7.5 聊天发送失败或消息不持久化

如果后端启动时报“检测到旧聊天表结构”或聊天接口曾出现和 `messages.message` 相关的 SQL 错误，通常说明本地 MySQL 还停留在旧版 schema。

处理方式：

- 删除并重建 `rural_education_platform` 数据库
- 重新执行 `database/schema.sql`
- 重新执行 `database/seed.sql`

不要继续复用旧的 `messages.content` 结构，当前代码与测试都只支持 `messages.message`。
