# Backend API Notes

这份文件只保留当前主后端的接口摘要，不再维护旧端口、旧响应模型和旧手机号登录文档。

## Base URL

- 本地开发默认：`http://localhost:3002`

## Route Groups

- `POST /auth/login`
- `POST /auth/register`
- `POST /auth/refresh`
- `POST /auth/logout`
- `GET /auth/me`
- `PUT /auth/profile`
- `GET /admin/*`
- `GET|POST|PUT|PATCH|DELETE /teacher/*`
- `GET|POST|PUT|PATCH|DELETE /student/*`
- `GET|POST|PUT|PATCH|DELETE /parent/*`
- `GET /health`
- `WS /ws`

## Response Contract

```json
{
  "success": true,
  "status": "success",
  "message": "OK",
  "data": {}
}
```

## Auth Contract

- Access token 位于 `data.access_token`
- Refresh token 通过 `HttpOnly Cookie` 下发
- Refresh cookie path 固定为 `/auth`

## Further Reading

- 启动与环境变量：[`README.md`](/D:/rural-education-platform/README.md)
- 本地部署：[`docs/06-local-deployment.md`](/D:/rural-education-platform/docs/06-local-deployment.md)
- 文件索引：[`docs/05-file-index.md`](/D:/rural-education-platform/docs/05-file-index.md)
