# Backend Workspace

`backend/` 是仓库唯一主后端目录。

## 当前事实

- 技术栈：Spring Boot 3.5 + Spring Security + MyBatis-Plus + JWT
- 默认端口：`3002`
- 配置入口：`src/main/resources/application.yml`
- 数据库基线：根目录 `database/schema.sql` 与 `database/seed.sql`
- 测试入口：`src/test/java/com/example/rural_education_platform/BackendIntegrationTests.java`

## 常用命令

```powershell
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

## 说明

- 详细启动方式看根目录 [`README.md`](/D:/rural-education-platform/README.md)
- 部署细节看 [`docs/06-local-deployment.md`](/D:/rural-education-platform/docs/06-local-deployment.md)
- 文件索引看 [`docs/05-file-index.md`](/D:/rural-education-platform/docs/05-file-index.md)
- 对外接口摘要看 [`API_DOCUMENTATION.md`](/D:/rural-education-platform/backend/API_DOCUMENTATION.md)
