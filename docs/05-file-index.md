# 文件索引（详细版）

## 1. 前端（client）

### 1.1 入口与全局
- `client/src/main.jsx`：应用启动入口，挂载 Router、样式与根组件。
- `client/src/App.jsx`：应用根组件。
- `client/src/index.css`：基础样式入口。
- `client/src/styles/global.css`：全局样式。
- `client/src/styles/variables.css`：主题变量与设计令牌。

### 1.2 API / Store / Hooks / Realtime
- `client/src/api/index.js`：Axios 实例、JWT 请求头注入、401 自动 refresh 重试。
- `client/src/store/userStore.js`：Zustand 登录态、用户信息、token 管理。
- `client/src/hooks/useFetch.js`：通用请求 hook。
- `client/src/hooks/useChatRealtime.js`：聊天实时订阅 hook。
- `client/src/realtime/socketClient.js`：SockJS + STOMP 客户端封装，负责 `/ws` 连接与 `/user/{id}/queue/chat` 订阅。

### 1.3 路由与布局
- `client/src/router/routes.jsx`：全量路由定义（public/auth/student/teacher/parent/admin）。
- `client/src/router/guards.jsx`：认证与角色守卫。
- `client/src/layouts/AppRootLayout.jsx`：应用根布局。
- `client/src/layouts/PublicLayout.jsx`：公开页面布局。
- `client/src/layouts/AuthLayout.jsx`：认证页面布局。
- `client/src/layouts/RoleLayout.jsx`：角色业务布局。

### 1.4 页面域
- `client/src/pages/student/*`：学生端页面（首页、匹配、聊天、资源、学习进度、心理评估、AI）。
- `client/src/pages/teacher/*`：教师端页面（学生管理、聊天、资源、匹配、心理评估、学习进度、AI）。
- `client/src/pages/parent/*`：家长端页面（孩子管理、聊天、报告、心理状态、匹配确认）。
- `client/src/pages/admin/*`：管理员页面（用户、内容、聊天监控、AI 配置、系统设置）。
- `client/src/pages/shared/ChatWorkspacePage.jsx`：跨角色聊天工作区。

### 1.5 构建与配置
- `client/package.json`：前端依赖与脚本。
- `client/package-lock.json`：前端锁定依赖。
- `client/vite.config.js`：Vite 构建与代理配置。
- `client/eslint.config.js`：前端 lint 规则。

## 2. 后端（backend）

### 2.1 启动与配置
- `backend/pom.xml`：Maven 依赖与构建配置。
- `backend/mvnw` / `backend/mvnw.cmd`：Maven Wrapper。
- `backend/src/main/java/com/example/rural_education_platform/RuralEducationPlatformApplication.java`：Spring Boot 启动入口。
- `backend/src/main/resources/application.yml`：环境变量驱动的统一配置入口。
- `uploads/`：本地上传文件目录（由 `APP_UPLOAD_DIR` 控制）。

### 2.2 安全、跨域与实时
- `backend/src/main/java/com/example/rural_education_platform/config/SecurityConfig.java`：Spring Security、接口放行规则与 401 JSON 契约。
- `backend/src/main/java/com/example/rural_education_platform/config/WebSocketConfig.java`：`/ws` SockJS/STOMP 配置。
- `backend/src/main/java/com/example/rural_education_platform/filter/JwtFilter.java`：JWT 提取、鉴权上下文注入。
- `backend/src/main/java/com/example/rural_education_platform/filter/RateLimitFilter.java`：限流策略入口。
- `backend/src/main/java/com/example/rural_education_platform/websocket/WebSocketEventService.java`：聊天刷新与消息推送封装。

### 2.3 控制器层
- `backend/src/main/java/com/example/rural_education_platform/controller/login/AuthController.java`：登录、刷新、当前用户、退出、资料更新。
- `backend/src/main/java/com/example/rural_education_platform/controller/HealthController.java`：`/health` 健康检查。
- `backend/src/main/java/com/example/rural_education_platform/controller/teacher/*`：教师域接口。
- `backend/src/main/java/com/example/rural_education_platform/controller/student/*`：学生域接口。
- `backend/src/main/java/com/example/rural_education_platform/controller/parent/*`：家长域接口。
- `backend/src/main/java/com/example/rural_education_platform/controller/admin/*`：管理员域接口。
- `backend/src/main/java/com/example/rural_education_platform/controller/ResourceShareController.java`：资源分享接口。

### 2.4 服务层
- `backend/src/main/java/com/example/rural_education_platform/service/AuthRefreshTokenService.java`：登录、refresh token 轮换、用户态查询。
- `backend/src/main/java/com/example/rural_education_platform/service/MessageService.java`：消息、会话与实时刷新编排。
- `backend/src/main/java/com/example/rural_education_platform/service/FileStorageService.java`：上传目录与文件存储。
- `backend/src/main/java/com/example/rural_education_platform/service/ContentModerationService.java`：内容审核能力。
- `backend/src/main/java/com/example/rural_education_platform/service/imp/*`：基于 MyBatis-Plus 的实体服务实现。

### 2.5 数据访问与模型
- `backend/src/main/java/com/example/rural_education_platform/mapper/*`：MyBatis-Plus Mapper。
- `backend/src/main/resources/mapper/*`：MyBatis 自定义 SQL。
- `backend/src/main/java/com/example/rural_education_platform/entity/*`：用户、教师、学生、家长、消息、匹配、资源、学习进度、refresh token 等实体。
- `backend/src/main/java/com/example/rural_education_platform/DTO/*`：请求 DTO、统一响应 `Result`。
- `backend/src/main/java/com/example/rural_education_platform/VO/*`：聚合视图对象。
- `backend/src/main/java/com/example/rural_education_platform/util/*`：JWT、密码、用户上下文等工具。
- `backend/src/main/java/com/example/rural_education_platform/exception/*`：统一异常与错误映射。

### 2.6 测试
- `backend/src/test/java/*`：后端集成与契约测试。
- `backend/src/test/resources/*`：H2 测试环境配置与初始化脚本。

## 3. 数据库与文档

- `database/schema.sql`：唯一数据库结构基准。
- `database/seed.sql`：唯一初始化数据基准。
- `docs/00-README.md`：文档目录入口。
- `docs/06-local-deployment.md`：当前单仓 Java 主线的本地部署说明。
