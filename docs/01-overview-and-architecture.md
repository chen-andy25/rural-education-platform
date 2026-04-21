# 项目概览与架构

## 1. 项目定位

乡村助学平台是一个四角色协同系统：
- 学生
- 教师
- 家长
- 管理员

核心能力覆盖鉴权、匹配、聊天、资源共享、学习进度、心理评估与 AI 辅助推荐。

## 2. 技术栈

### 前端
- React 19 + Vite
- Ant Design
- React Router
- Zustand
- Axios
- SockJS + STOMP

### 后端
- Spring Boot 3
- Maven
- MyBatis-Plus + MyBatis XML
- MySQL 8
- JWT + Refresh Token
- Spring WebSocket（SockJS + STOMP）

## 3. 架构分层

### 前端分层
- `pages`：按角色组织的业务页面
- `components`：可复用 UI 组件
- `layouts`：应用与角色布局壳
- `api`：HTTP 请求封装与认证续期
- `hooks`：请求与实时能力复用
- `store`：全局认证态与用户上下文
- `realtime`：SockJS/STOMP 连接管理

### 后端分层
- `controller`：对外暴露 `/auth/*`、`/admin/*`、`/teacher/*`、`/student/*`、`/parent/*`、`/health` 等接口
- `service`：认证、聊天、匹配、资源、家长/教师/管理员等业务编排
- `mapper`：基于 MyBatis-Plus / XML 的数据库访问
- `entity`：与 `database/schema.sql` 对齐的实体模型
- `DTO` / `VO`：请求与响应载荷
- `config` / `filter` / `websocket`：安全、跨域、JWT、WebSocket 配置与推送

## 4. 认证机制

- Access Token：JWT，放在 `Authorization: Bearer <token>` 头中
- Refresh Token：HttpOnly Cookie，路径固定 `/auth`
- 统一认证接口：
  - `POST /auth/login`
  - `POST /auth/refresh`
  - `GET /auth/me`
  - `POST /auth/logout`
- 过期令牌错误统一为 `401` 且 `error=AUTH_TOKEN_EXPIRED`
- 前端 Axios 拦截该错误后自动 refresh 并重放请求

## 5. 实时通信

- 前端通过 `/ws` 建立 SockJS 连接并升级为 STOMP
- STOMP `connectHeaders` 携带 JWT
- 用户订阅路径为 `/user/{id}/queue/chat`
- 当前核心推送事件：
  - `chat:refresh`
  - `chat:message`

## 6. 数据与配置基线

- 数据库唯一基准为 `database/schema.sql` 与 `database/seed.sql`
- 后端配置入口为 `backend/src/main/resources/application.yml`
- 关键环境变量包括：
  - `SERVER_PORT`
  - `SPRING_DATASOURCE_*`
  - `JWT_*`
  - `REFRESH_TOKEN_*`
  - `CORS_*`
  - `APP_UPLOAD_DIR`
  - `AI_*`
