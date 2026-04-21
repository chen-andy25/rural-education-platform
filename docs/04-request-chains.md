# 请求链路

这里只保留当前主后端的高频链路摘要，不再依赖外部 `REQUEST_CHAINS.md`。

## 1. 认证链路

- `POST /auth/login`
  - `AuthController`
  - `AuthRefreshTokenService`
  - JWT + refresh token cookie
- `POST /auth/refresh`
  - refresh token 轮换
  - 返回新的 `data.access_token`
- `GET /auth/me`
  - `JwtFilter` 写入用户上下文
  - service 返回当前用户

## 2. 匹配链路

- 学生发起：`POST /student/matches/create`
- 教师审批：`PUT /teacher/matches/{id}`
- 家长审批：`PATCH /parent/matches/{id}`
- 核心服务：`TeacherStudentMatchServiceImpl`

## 3. 聊天链路

- 会话列表：`GET /{role}/chat/conversations`
- 消息详情：`GET /{role}/chat/messages`
- 发送消息：`POST /{role}/chat/send`
- 核心服务：`MessageServiceImpl`
- 实时推送：`WebSocketEventService` -> `/ws`

## 4. 资源链路

- 教师上传：`POST /teacher/resources`
- 教师删除：`DELETE /teacher/resources/{id}`
- 学生查询：`GET /student/resources`
- 资源分享：`POST /resource-shares/resource/{id}`

## 5. 心理与报告链路

- 教师评估：`POST /teacher/psychology/assessments`
- 学生自评：`POST /wellbeing/assessment`
- 家长心理查看：`GET /parent/psychology`
- 家长报告查看：`GET /parent/reports`

## 6. 孩子管理链路

- 绑定孩子：`POST /parent/children/bind`
- 查询孩子：`GET /parent/children`
- 编辑孩子：`PUT /parent/children/{studentId}`
- 解绑孩子：`DELETE /parent/children/{studentId}`
