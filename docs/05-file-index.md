# 文件索引

本索引只保留当前主线里最常用、最值得追踪的目录与文件。

## 1. 前端（client）

### 1.1 入口与路由

- `client/src/main.jsx`：应用启动入口，挂载主题、样式与根组件
- `client/src/App.jsx`：应用根组件，负责启动时自动 refresh
- `client/src/router/routes.jsx`：全量路由定义
- `client/src/router/guards.jsx`：认证守卫与角色守卫
- `client/src/router/RoleRedirect.jsx`：`/app` 到角色首页的跳转逻辑

### 1.2 API、状态与请求复用

- `client/src/api/index.js`：Axios 实例、JWT 注入、401 自动 refresh
- `client/src/api/matchApi.js`：学生匹配相关 API 包装
- `client/src/api/wellbeingApi.js`：学生心理支持 API 包装
- `client/src/store/userStore.js`：Zustand 用户态、token、认证解析状态
- `client/src/hooks/useFetch.js`：通用请求 hook
- `client/src/hooks/useDashboardRealtime.js`：仪表盘事件订阅
- `client/src/hooks/useChatWorkspace.js`：聊天工作区组合 hook
- `client/src/hooks/chat/*`：聊天联系人、会话、消息的细粒度 hook

### 1.3 实时通信与布局

- `client/src/realtime/socketClient.js`：SockJS/STOMP 连接、重连与多频道订阅
- `client/src/layouts/AppRootLayout.jsx`：应用根布局
- `client/src/layouts/PublicLayout.jsx`：公开页布局
- `client/src/layouts/AuthLayout.jsx`：认证页布局
- `client/src/layouts/RoleLayout.jsx`：角色页布局

### 1.4 配置与 UI

- `client/src/config/roleNavigation.js`：角色导航配置
- `client/src/config/roleTheme.js`：角色主题色与视觉配置
- `client/src/config/roleUi.js`：角色文案与标签工具
- `client/src/components/RoleShell/*`：角色工作台壳
- `client/src/components/common/ui/*`：通用 UI 原子组件
- `client/src/components/common/patterns/*`：页面级模式组件
- `client/src/components/common/Charts.jsx`：轻量图表组件
- `client/src/components/theme/AppThemeProvider.jsx`：Ant Design 主题桥接

### 1.5 页面目录

- `client/src/pages/public/*`：首页、关于页
- `client/src/pages/auth/*`：登录、注册、忘记密码
- `client/src/pages/student/*`：学生端页面
- `client/src/pages/teacher/*`：教师端页面
- `client/src/pages/parent/*`：家长端页面
- `client/src/pages/admin/*`：管理员页面
- `client/src/pages/shared/ChatWorkspacePage.jsx`：跨角色共享聊天页

### 1.6 样式与工具

- `client/src/styles/global.css`：全局样式入口
- `client/src/styles/variables.css`：设计令牌
- `client/src/styles/themeBridge.js`：设计令牌到 AntD 主题桥接
- `client/src/utils/contentModeration.js`：前端消息审核提示
- `client/src/utils/download.js`：下载工具

## 2. 后端（backend）

### 2.1 启动与配置

- `backend/pom.xml`：依赖与 Maven 构建配置
- `backend/start-local.ps1`：本地交付/联调用启动脚本，可按参数覆盖数据库密码
- `backend/start-local.cmd`：Windows 命令行包装脚本
- `backend/src/main/java/com/example/rural_education_platform/RuralEducationPlatformApplication.java`：启动入口
- `backend/src/main/resources/application.yml`：统一配置
- `backend/src/main/resources/application-local.yml`：本地 profile 默认配置
- `backend/src/main/java/com/example/rural_education_platform/config/SecurityConfig.java`：安全与放行规则
- `backend/src/main/java/com/example/rural_education_platform/config/RefreshTokenProperties.java`：refresh token 配置绑定
- `backend/src/main/java/com/example/rural_education_platform/config/WebSocketConfig.java`：WebSocket 配置
- `backend/src/main/java/com/example/rural_education_platform/config/FileUploadProperties.java`：上传配置

### 2.2 过滤器、异常与实时

- `backend/src/main/java/com/example/rural_education_platform/filter/JwtFilter.java`：JWT 解析
- `backend/src/main/java/com/example/rural_education_platform/filter/RateLimitFilter.java`：限流
- `backend/src/main/java/com/example/rural_education_platform/exception/ErrorCode.java`：错误码
- `backend/src/main/java/com/example/rural_education_platform/exception/GlobalExceptionHandler.java`：统一异常响应
- `backend/src/main/java/com/example/rural_education_platform/websocket/WebSocketEventService.java`：消息与仪表盘事件推送

### 2.3 控制器与服务

- `backend/src/main/java/com/example/rural_education_platform/controller/login/AuthController.java`：认证接口
- `backend/src/main/java/com/example/rural_education_platform/controller/admin/*`：管理员域接口
- `backend/src/main/java/com/example/rural_education_platform/controller/teacher/*`：教师域接口
- `backend/src/main/java/com/example/rural_education_platform/controller/student/*`：学生域接口
- `backend/src/main/java/com/example/rural_education_platform/controller/parent/*`：家长域接口
- `backend/src/main/java/com/example/rural_education_platform/service/AuthRefreshTokenService.java`：登录与刷新链路
- `backend/src/main/java/com/example/rural_education_platform/service/AuthRefreshTokenCleanupService.java`：refresh token 清理
- `backend/src/main/java/com/example/rural_education_platform/service/DashboardRefreshService.java`：仪表盘刷新广播
- `backend/src/main/java/com/example/rural_education_platform/service/MessageService.java`：聊天服务

### 2.4 装配器、数据访问与模型

- `backend/src/main/java/com/example/rural_education_platform/assembler/RoleDTOAssembler.java`：教师/学生 DTO 批量装配
- `backend/src/main/java/com/example/rural_education_platform/assembler/UserViewAssembler.java`：用户视图装配
- `backend/src/main/java/com/example/rural_education_platform/mapper/*`：Mapper 接口
- `backend/src/main/resources/mapper/messageMapper.xml`：消息查询 SQL
- `backend/src/main/java/com/example/rural_education_platform/entity/*`：实体模型
- `backend/src/main/java/com/example/rural_education_platform/dto/*`：请求 DTO 与统一响应 `Result`
- `backend/src/main/java/com/example/rural_education_platform/vo/*`：聚合视图对象
- `backend/src/main/java/com/example/rural_education_platform/util/JwtUtil.java`：JWT 工具

### 2.5 测试

- `backend/src/test/java/com/example/rural_education_platform/BackendIntegrationTests.java`：主集成测试
- `backend/src/test/java/com/example/rural_education_platform/filter/RateLimitFilterTest.java`：限流测试
- `backend/src/test/resources/application-test.yml`：测试环境
- `backend/src/test/resources/schema.sql` / `data.sql`：测试数据初始化

## 3. 数据库与脚本（database）

- `database/schema.sql`：唯一数据库结构基准
- `database/seed.sql`：唯一种子数据基准
- `database/seed-assets/*`：供下载链路验证的种子资源
- `database/reset-local.ps1`：本地数据库重置与资源复制脚本
- `database/JdbcSqlRunner.java`：无本地 `mysql` 命令时的 JDBC 执行器
- `database/README.md`：数据库说明

## 4. 文档与仓库根目录

- `README.md`：仓库主线入口
- `docs/00-README.md`：文档入口
- `docs/10-frontend-backend-design.md`：前后端项目设计说明
- `docs/06-local-deployment.md`：部署与验证
- `uploads/`：运行期上传目录，不纳入版本控制
