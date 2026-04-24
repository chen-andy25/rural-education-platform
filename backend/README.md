# Backend — 乡村助学平台后端

基于 **Spring Boot 3.5 + MyBatis-Plus** 的 RESTful API 服务，集成 JWT 认证、Spring Security、WebSocket 实时通信与文件存储。

## 技术栈

| 技术 | 用途 |
|------|------|
| Spring Boot 3.5 | 应用框架 |
| Spring Security | 认证与授权 |
| MyBatis-Plus 3.5 | ORM 与数据访问 |
| MySQL 8 | 关系型数据库 |
| JWT (jjwt 0.12) | Access Token 签发与验证 |
| Spring WebSocket | SockJS + STOMP 实时推送 |
| Lombok | 样板代码简化 |
| Hutool | 工具库 |

## 包结构

```text
com.example.rural_education_platform/
├── assembler/       # DTO/VO 装配器（对象转换）
├── config/          # Security、WebSocket、MyBatis、文件上传配置
├── constant/        # 常量定义（AuthConstants）
├── controller/      # 按角色分组的 REST 控制器
│   ├── admin/       # 管理员接口（用户、内容、AI、仪表盘、设置）
│   ├── login/       # 认证接口（登录、注册、refresh、登出）
│   ├── parent/      # 家长接口（孩子管理、聊天、报告、匹配）
│   ├── student/     # 学生接口（聊天、资源、匹配、心理评估）
│   └── teacher/     # 教师接口（学生、资源、匹配、心理、仪表盘）
├── dto/             # 请求 DTO 与统一响应 Result
├── entity/          # 数据库实体（与 schema.sql 对齐）
├── exception/       # 统一异常处理（AppException + GlobalExceptionHandler）
├── filter/          # JWT 鉴权过滤器、限流过滤器
├── mapper/          # MyBatis-Plus Mapper 接口
├── service/         # 业务服务接口
│   ├── impl/        # 服务实现
│   └── support/     # 角色感知基类（AbstractRoleAwareService）
├── util/            # JWT 工具、密码工具
├── vo/              # 响应视图对象
└── websocket/       # WebSocket 推送服务
```

## 接口路由

| 路由前缀 | 说明 |
|----------|------|
| `POST /auth/*` | 认证（login, register, refresh, logout, me, profile） |
| `/admin/*` | 管理员操作 |
| `/teacher/*` | 教师操作 |
| `/student/*` | 学生操作 |
| `/parent/*` | 家长操作 |
| `GET /health` | 健康检查 |
| `/ws` | WebSocket SockJS 端点 |

## 响应契约

```json
{
  "success": true,
  "status": "success",
  "message": "OK",
  "data": {}
}
```

## 关键环境变量

| 变量 | 默认值 | 说明 |
|------|--------|------|
| `SERVER_PORT` | `3002` | 服务端口 |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://...` | 数据库连接 |
| `SPRING_DATASOURCE_USERNAME` | `root` | 数据库用户 |
| `SPRING_DATASOURCE_PASSWORD` | _(空)_ | 数据库密码 |
| `JWT_SECRET` | _(需更换)_ | JWT 密钥（≥32字符） |
| `CORS_ORIGIN` | `http://localhost:5173` | 允许的前端源 |
| `APP_UPLOAD_DIR` | `uploads` | 文件上传目录 |
| `AI_ENABLED` | `true` | 是否启用 AI 能力 |

完整配置见 `src/main/resources/application.yml`。

本地交付时也可以直接使用：

```powershell
.\start-local.ps1 -DbPassword "8908"
```

如果接收方机器的 MySQL 密码不同，只需要改 `-DbPassword`，不必手动再拼一串环境变量。

## 常用命令

```powershell
# 编译
.\mvnw.cmd compile

# 运行测试
.\mvnw.cmd test

# 启动服务
.\mvnw.cmd spring-boot:run

# 用本地交付脚本启动
.\start-local.ps1 -DbPassword "8908"

# 打包
.\mvnw.cmd package -DskipTests
```

## 数据库

- 结构基线：[database/schema.sql](/D:/rural-education-platform/database/schema.sql)
- 种子数据：[database/seed.sql](/D:/rural-education-platform/database/seed.sql)
- 说明文档：[database/README.md](/D:/rural-education-platform/database/README.md)

## 更多信息

- 启动指南：[根目录 README](/D:/rural-education-platform/README.md)
- 部署指南：[docs/06-local-deployment.md](/D:/rural-education-platform/docs/06-local-deployment.md)
- 文件索引：[docs/05-file-index.md](/D:/rural-education-platform/docs/05-file-index.md)
- 接口摘要：[API_DOCUMENTATION.md](/D:/rural-education-platform/backend/API_DOCUMENTATION.md)
