# 后端模块说明

当前后端唯一主线为 `backend/` 下的 Spring Boot 应用。

## 1. 启动与配置

- `src/main/java/.../RuralEducationPlatformApplication.java`：启动入口
- `config/SecurityConfig.java`：认证放行、鉴权失败响应、跨域
- `config/WebSocketConfig.java`：`/ws` STOMP/SockJS 配置
- `config/MybatisPlusConfig.java`：分页等 MyBatis-Plus 配置
- `src/main/resources/application.yml`：环境变量驱动配置

## 2. 过滤器与异常

- `filter/JwtFilter.java`：JWT 提取与用户上下文写入
- `filter/RateLimitFilter.java`：登录、聊天、AI 等限流
- `exception/GlobalExceptionHandler.java`：统一异常返回

## 3. 控制器分层

- `controller/login/*`：登录、注册、刷新、资料
- `controller/admin/*`：用户、内容、设置、仪表盘、AI
- `controller/teacher/*`：学生、资源、匹配、心理、聊天、仪表盘
- `controller/student/*`：匹配、资源、学习进度、心理、聊天
- `controller/parent/*`：孩子管理、匹配确认、报告、心理、聊天、仪表盘
- `controller/ResourceShareController.java`：资源分享
- `controller/HealthController.java`：健康检查

## 4. Service 层职责

- `AuthRefreshTokenService`：登录、refresh token 轮换、用户态
- `MessageService`：会话、消息、实时推送、敏感词处理
- `TeacherStudentMatchService`：匹配申请与状态流转
- `TeachingResourceService` / `ResourceShareService`：资源上传、删除、分享、下载
- `PsychologicalAssessmentService`：教师/学生/家长心理评估链路
- `LearningProgressService`：学习进度维护
- `AdminDashboardService` / `TeacherDashboardService` / `ParentDashboardService`：角色仪表盘聚合
- `ParentAssessmentViewService`：家长报告和心理视图装配

## 5. 数据与契约

- `mapper/*`：MyBatis-Plus Mapper
- `resources/mapper/*`：自定义 SQL
- `entity/*`：数据库实体
- `DTO/*`：入参、内部传输、统一响应 `Result`
- `VO/*`：前端消费视图模型
- `assembler/*`：分页与页面视图装配层

## 6. 基础能力

- `service/FileStorageService.java`：外部上传目录存储
- `service/ContentModerationService.java`：敏感词审核
- `websocket/WebSocketEventService.java`：聊天消息实时广播
- `util/*`：JWT、密码、refresh token 等工具
