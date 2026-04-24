# 后端模块说明

当前后端唯一运行基线为 `backend/` 下的 Spring Boot 应用。

## 1. 启动与配置

- `RuralEducationPlatformApplication.java`：Spring Boot 启动入口
- `config/SecurityConfig.java`：Security 过滤链、放行规则、CSP 与 401 JSON 契约
- `config/WebSocketConfig.java`：`/ws` SockJS/STOMP 配置
- `config/MybatisPlusConfig.java`：MyBatis-Plus 分页与插件配置
- `config/RefreshTokenProperties.java`：refresh token 名称、路径、时长、清理策略
- `config/FileUploadProperties.java` / `UploadFileConfig.java`：上传目录与静态访问配置
- `src/main/resources/application.yml`：统一环境变量入口

## 2. 过滤器与异常

- `filter/JwtFilter.java`：提取 JWT 并写入用户上下文
- `filter/RateLimitFilter.java`：登录、刷新、聊天、AI 接口限流
- `exception/AppException.java`：业务异常封装
- `exception/ErrorCode.java`：统一错误码枚举
- `exception/GlobalExceptionHandler.java`：统一错误响应映射

## 3. 控制器入口

### 认证与公共能力

- `controller/login/AuthController.java`：登录、注册、资料、刷新、登出
- `controller/HealthController.java`：健康检查
- `controller/AIChatController.java`：AI 对话
- `controller/ResourceShareController.java`：资源分享

### 角色接口

- `controller/admin/*`：管理员仪表盘、用户、内容、AI、设置、聊天监控
- `controller/teacher/*`：仪表盘、学生、匹配、资源、学习进度、心理评估、聊天
- `controller/student/*`：匹配、聊天、学习进度、心理支持
- `controller/parent/*`：仪表盘、孩子管理、匹配确认、报告、心理、聊天

补充说明：

- 学生心理支持入口在 `/wellbeing/*`
- 学生资源入口在 `/resources/*`
- AI 对话入口在 `/ai/chat`

## 4. Service 层职责

- `AuthRefreshTokenService`：登录、注册、用户信息、refresh token 轮换
- `AuthRefreshTokenCleanupService`：定时清理过期且已撤销的 refresh token
- `DashboardRefreshService`：向相关角色推送 `dashboard:refresh`
- `MessageService`：会话列表、聊天对象、消息发送、内容审核、实时推送
- `TeacherStudentMatchService`：候选人查询、匹配创建、状态流转、AI 推荐读取
- `TeachingResourceService`：教师与管理员资源上传、下载、删除、编辑
- `ResourceShareService`：资源分享给学生或已匹配学生
- `PsychologicalAssessmentService`：学生自评、教师评估、心理摘要
- `LearningProgressService`：学生学习进度查询与教师维护
- `ParentAssessmentViewService`：家长心理视图装配
- `AdminDashboardService` / `TeacherDashboardService` / `ParentDashboardService`：角色仪表盘聚合
- `AICompletionService` / `AIRecommendationService`：AI 对话与推荐能力
- `FileStorageService`：上传目录存储与下载响应
- `SystemSettingService` / `ContentModerationService`：系统设置与内容审核

## 5. 装配器、模型与数据访问

- `assembler/PageResponseAssembler.java`：分页响应装配
- `assembler/RoleDTOAssembler.java`：教师/学生角色 DTO 批量装配
- `assembler/StudentViewAssembler.java` / `UserViewAssembler.java`：视图转换
- `mapper/*`：MyBatis-Plus Mapper
- `resources/mapper/messageMapper.xml`：消息相关自定义 SQL
- `entity/*`：与 `database/schema.sql` 对齐的实体
- `dto/*`：请求 DTO、统一响应 `Result`
- `vo/*`：前端消费的聚合视图

## 6. 基础设施

- `websocket/WebSocketEventService.java`：聊天与仪表盘事件推送
- `util/JwtUtil.java`：JWT 生成与校验
- `constant/*`：鉴权、匹配状态、系统设置键常量

当前 `util/` 目录只保留 `JwtUtil`，旧的密码工具类已不再作为独立工具维护。

## 7. 测试

- `src/test/java/.../BackendIntegrationTests.java`：主集成测试
- `src/test/java/.../RateLimitFilterTest.java`：限流测试
- `src/test/resources/application-test.yml`：测试配置
- `src/test/resources/schema.sql` / `data.sql`：测试库初始化脚本
