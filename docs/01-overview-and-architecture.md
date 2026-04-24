# 项目概览与架构

## 1. 仓库主线

当前仓库已经收敛为一条单仓主线：

- `client/`：React 19 + Vite 前端
- `backend/`：Spring Boot 3.5 + MyBatis-Plus 后端
- `database/`：`schema.sql`、`seed.sql`、重置脚本与种子资源
- `docs/`：运行文档与整理分析文档
- `uploads/`：运行期上传目录，默认不入库

## 2. 当前规模快照

基于当前代码目录统计：

- 前端页面：36 个 `*.jsx` 页面文件
- 后端控制器：28 个
- 后端服务接口：21 个
- 后端服务实现：17 个
- 核心实体表：13 张

## 3. 技术栈

### 前端

- React 19
- Vite 5
- React Router 7
- Ant Design 5
- Zustand
- Axios
- SockJS + STOMP

### 后端

- Spring Boot 3.5.13
- Spring Security
- MyBatis-Plus 3.5.10
- MySQL 8
- JWT Access Token
- Refresh Token 轮换与复用检测
- Spring WebSocket

## 4. 四角色业务分工视角

本项目不是按技术栈拆分，而是按四类核心角色组织业务与协作：

- 学生：平台的服务对象，负责发起学习支持需求、选择教师、查看资源、提交心理自评
- 教师：平台的教学执行者，负责学生管理、资源上传、学习进度维护、心理辅导和匹配处理
- 家长：平台的协同监督者，负责孩子绑定、报告查看、心理状态跟踪和匹配确认
- 管理员：平台的治理者，负责用户管理、聊天监控、内容管理、AI 配置和系统设置

如果按四个人分工，可以自然对应为：

- 第 1 人负责学生角色
- 第 2 人负责教师角色
- 第 3 人负责家长角色
- 第 4 人负责管理员角色

这种分工方式的优点是：

- 前端页面、后端接口和业务流程都能围绕同一角色闭环推进
- 汇报时可以直接按照角色展示“页面 -> 接口 -> 数据 -> 价值”
- 联调时角色边界更清晰，不容易出现职责交叉不清的问题

## 5. 分层结构

### 前端分层

- `router/`：路由定义、认证守卫、角色跳转
- `layouts/`：公开页、认证页、角色页布局壳
- `pages/`：按角色拆分的页面组件
- `components/`：通用 UI 原子组件、模式组件与角色壳
- `api/`：Axios 实例、刷新令牌逻辑、匹配与心理支持 API 包装
- `hooks/`：请求复用、聊天工作区、仪表盘实时刷新
- `realtime/`：WebSocket/STOMP 连接与订阅管理
- `store/`：用户态与访问令牌
- `styles/`：全局样式、变量、主题桥接

前端有两类请求入口：

- 认证请求直接走 `/auth/*`
- 业务请求默认走 `/api/*`，由 Vite 代理重写到后端真实路径

### 后端分层

- `controller/`：按角色和能力暴露接口
- `service/` / `service/impl/`：业务编排、鉴权、AI、聊天、资源、仪表盘
- `mapper/` + `resources/mapper/`：MyBatis-Plus 与自定义 SQL
- `entity/`：与 `database/schema.sql` 对齐的实体
- `dto/` / `vo/`：请求、响应与聚合视图
- `assembler/`：分页、用户、角色 DTO/VO 装配
- `config/` / `filter/` / `websocket/`：安全、限流、上传、WebSocket 配置

## 6. 认证机制

- Access Token：JWT，前端写入 `Authorization: Bearer <token>`
- Refresh Token：`HttpOnly Cookie`，路径固定为 `/auth`
- Refresh Token 数据持久化在 `auth_refresh_tokens`
- 登录与刷新时都会轮换 refresh token
- 若检测到 refresh token 重放，会吊销同一 `family_id` 下整条令牌链
- 后端定时任务 `AuthRefreshTokenCleanupServiceImpl` 会清理过期且已撤销的旧令牌记录

统一认证入口：

- `POST /auth/login`
- `POST /auth/register`
- `GET /auth/me`
- `PUT /auth/profile`
- `POST /auth/refresh`
- `POST /auth/logout`

## 7. 实时通信

- WebSocket 入口：`/ws`
- 聊天消息队列：`/user/{id}/queue/chat`
- 仪表盘刷新队列：`/user/{id}/queue/events`

当前核心事件：

- `chat:refresh`
- `chat:message`
- `dashboard:refresh`

前端通过：

- `useChatRealtime` 监听聊天刷新与新消息
- `useDashboardRealtime` 按 `scopes` 监听仪表盘相关刷新

## 8. 数据与配置基线

- 数据库结构基准：`database/schema.sql`
- 种子数据基准：`database/seed.sql`
- 种子资源目录：`database/seed-assets/`
- 一键重置脚本：`database/reset-local.ps1`
- 后端配置入口：`backend/src/main/resources/application.yml`

当前核心业务表：

- `users`
- `teachers`
- `parents`
- `students`
- `teacher_student_matches`
- `messages`
- `teaching_resources`
- `psychological_assessments`
- `ai_recommendations`
- `learning_progress`
- `resource_shares`
- `auth_refresh_tokens`
- `system_settings`
