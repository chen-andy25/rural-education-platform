# 请求链路

本文件不再只列接口，而是按照“前端入口 -> HTTP 请求 -> 后端入口 -> 核心服务 -> 数据表 / WebSocket 副作用 -> 前端回显”的方式说明当前项目的主要链路。

## 0. 路径约定

- 认证请求：
  - 前端直接请求 `/auth/*`
  - 不经过 `/api` 代理前缀
- 业务请求：
  - 前端通常请求 `/api/*`
  - Vite 代理会去掉 `/api` 前缀，再转发给后端
- WebSocket：
  - 前端通过 `/ws` 建立 SockJS 连接
  - STOMP 用户订阅统一落在 `/user/{id}/queue/*`

这意味着：

- 前端看到的 `/api/student/matches/recommendations`
- 实际后端映射的是 `/student/matches/recommendations`

---

## 1. 登录与会话链路

### 1.1 首次登录

#### 前端入口

- 登录页提交账号密码
- 前端认证请求直接打到：
  - `POST /auth/login`

#### 前端处理逻辑

- 请求成功后，响应体里返回：
  - `data.user`
  - `data.access_token`
- 前端把：
  - 用户信息写入 `useUserStore`
  - access token 写入内存态
- 浏览器同时收到后端写入的 refresh token Cookie：
  - `HttpOnly`
  - path 固定为 `/auth`

#### 后端入口

- `AuthController#login`
- `AuthRefreshTokenServiceImpl#login`

#### 后端核心步骤

1. 校验 `username / password` 是否为空
2. 通过 `users` 表查用户
3. 用 `PasswordEncoder` 校验密码哈希
4. 校验账号是否启用
5. 生成 access token
   - 由 `JwtUtil` 生成
   - token 中写入 `userId / username / role`
6. 生成 refresh token
7. 为 refresh token 分配 `family_id`
8. 将 refresh token 的哈希值落到 `auth_refresh_tokens`
9. 返回登录响应，并由控制器写入 refresh cookie

#### 相关表

- `users`
- `auth_refresh_tokens`

#### 返回结果

- 前端立即获得 access token，可访问业务接口
- 浏览器保留 refresh cookie，用于后续静默续期

---

### 1.2 业务请求鉴权

#### 前端入口

- 所有业务请求统一走 `client/src/api/index.js`

#### 前端核心步骤

1. `api` 实例在 request interceptor 中读取 `useUserStore.accessToken`
2. 自动附加：
   - `Authorization: Bearer <access_token>`
3. 发送到 `/api/*`

#### 后端入口

- `JwtFilter`

#### 后端核心步骤

1. 从 `Authorization` 头提取 Bearer token
2. 调用 `JwtUtil` 校验 token 是否过期、是否合法
3. 解析出：
   - `userId`
   - `username`
   - `role`
4. 构造 `UserContextDTO`
5. 写入 Spring Security `SecurityContext`
6. 后续控制器 / 服务通过当前登录用户上下文执行业务

#### 失败分支

- 过期：
  - 返回 `AUTH_TOKEN_EXPIRED`
- 非法：
  - 返回 `AUTH_INVALID_TOKEN`

---

### 1.3 刷新恢复登录态

#### 前端入口

- 应用启动时：
  - `client/src/App.jsx`
- 401 自动恢复时：
  - `client/src/api/index.js`

#### 前端核心步骤

1. `useUserStore` 持久化的是 `user`
2. `accessToken` 不持久化，刷新浏览器后会丢失
3. `App.jsx` 启动后，如果没有 access token，会调用：
   - `POST /auth/refresh`
4. 如果 refresh 成功：
   - 重新写入新的 access token
   - 同步更新 user 信息
5. 如果业务请求收到 401，且错误码是：
   - `AUTH_TOKEN_EXPIRED`
   - 或用户已存在时的 `AUTH_REQUIRED`
6. Axios 响应拦截器会自动尝试一次 refresh
7. refresh 成功后，自动重放原请求

#### 后端入口

- `AuthController#refreshToken`
- `AuthRefreshTokenServiceImpl#refreshToken`

#### 后端核心步骤

1. 从 `/auth` 路径 cookie 中取出 refresh token
2. 对 refresh token 做 SHA-256 哈希
3. 在 `auth_refresh_tokens` 中查哈希
4. 判断：
   - 是否存在
   - 是否已撤销
   - 是否已被替换
   - 是否过期
5. 如果发现 token 重放：
   - 撤销整个 token family
6. 正常情况下：
   - 旧 refresh token 标记 `revoked_at`
   - 生成新 refresh token
   - 写入同一个 `family_id`
   - 建立 `replaced_by_id`
7. 返回新的 access token
8. 控制器重新写入 refresh cookie

#### 相关表

- `auth_refresh_tokens`

---

### 1.4 退出登录

#### 前端请求

- `POST /auth/logout`

#### 后端行为

- 根据当前 refresh token 找到 token family
- 撤销整条 family
- 清空 refresh cookie

#### 结果

- access token 在前端被清理
- refresh cookie 被删除
- 后续必须重新登录

---

## 2. 匹配链路

匹配链路分成两层：

- 普通候选浏览 / 发起匹配 / 状态确认
- AI 推荐匹配

### 2.1 学生或教师浏览候选对象

#### 前端请求

- 学生：
  - `GET /api/student/matches/candidates`
- 教师：
  - `GET /api/teacher/matches/candidates`

#### 后端入口

- `StudentMatchesController`
- `TeacherMatchesController`
- `TeacherStudentMatchServiceImpl#getMatchCandidates`

#### 后端核心步骤

1. 识别当前登录角色
2. 如果是学生：
   - 找出自己已有的有效匹配教师
   - 从 `teachers` 中筛出启用账号
   - 排除已在有效匹配中的教师
3. 如果是教师：
   - 找出自己已有的有效匹配学生
   - 从 `students` 中筛出启用账号
   - 排除已在有效匹配中的学生
4. 根据 `keyword` 进行模糊搜索
5. 用 `RoleDTOAssembler` 组装教师 / 学生 DTO

#### 相关表

- `teachers`
- `students`
- `teacher_student_matches`
- `users`

---

### 2.2 发起匹配申请

#### 前端请求

- 学生发起：
  - `POST /api/student/matches/create`
- 教师发起：
  - `POST /api/teacher/matches`

#### 后端入口

- `TeacherStudentMatchServiceImpl#createMatch`

#### 后端核心步骤

1. 根据当前角色判断是学生发起还是教师发起
2. 校验目标对象是否存在、是否启用
3. 校验该教师-学生对之间是否已存在有效匹配
4. 构建 `teacher_student_matches` 记录
5. 根据发起方设置：
   - `requester_type`
   - `teacher_confirm`
   - `student_confirm`
   - `parent_confirm`
6. 如果学生存在家长绑定：
   - 后续可能进入 `pending_parent`
7. 写入数据库
8. 调用 `DashboardRefreshService.refreshForTeacherStudent(...)`
9. 向相关教师、学生、家长、管理员推送 `dashboard:refresh`

#### 初始状态特点

- 学生发起时：
  - 学生自己已确认
  - 教师待确认
- 教师发起时：
  - 教师自己已确认
  - 学生待确认

---

### 2.3 学生 / 教师 / 家长确认匹配

#### 前端请求

- 学生：
  - `PUT /api/student/matches/{id}/status`
- 教师：
  - `PUT /api/teacher/matches/{id}`
- 家长：
  - `PATCH /api/parent/matches/{id}`

#### 后端入口

- `TeacherStudentMatchServiceImpl#updateMatchStatus`
- `TeacherStudentMatchServiceImpl#approveMatch`

#### 后端核心步骤

1. 查询匹配记录
2. 判断操作者是否有权操作这条记录
3. 根据传入状态判断是通过还是拒绝
4. 如果通过：
   - 更新对应确认位
   - 调用 `refreshStatus(...)`
5. `refreshStatus(...)` 会综合判断：
   - 教师是否确认
   - 学生是否确认
   - 是否需要家长确认
   - 家长是否确认
6. 最终状态可能是：
   - `pending`
   - `pending_parent`
   - `matched`
   - `rejected`
7. 更新 `updated_at`
8. 再次调用 `DashboardRefreshService`

#### 状态推进规则

- 双方都同意且无需家长：
  - 直接 `matched`
- 学生和教师都同意，但有家长：
  - `pending_parent`
- 任意一方拒绝：
  - `rejected`

---

### 2.4 查看已有匹配

#### 前端请求

- 学生：
  - `GET /api/student/matches/list`
- 教师：
  - `GET /api/teacher/matches`
- 家长：
  - `GET /api/parent/matches`

#### 后端入口

- `TeacherStudentMatchServiceImpl#getMatches`

#### 后端核心步骤

1. 按当前角色限定查询范围
2. 学生只看自己的匹配
3. 教师只看自己的匹配
4. 家长先查自己绑定的孩子，再看这些孩子的匹配
5. 使用 `RoleDTOAssembler` 填充教师与学生信息
6. 同时计算前端按钮能力：
   - `canTeacherConfirm`
   - `canStudentConfirm`
   - `canParentConfirm`
   - `canMessage`

---

## 3. 聊天与实时通信链路

聊天链路由两部分组成：

- HTTP 拉取与发送
- WebSocket 实时推送

### 3.1 建立 WebSocket 连接

#### 前端入口

- `useChatRealtime`
- `useDashboardRealtime`
- `socketClient.js`

#### 前端核心步骤

1. 从 `useUserStore` 取当前用户和 access token
2. 调用 `getOrCreateSocket(accessToken)`
3. 使用 SockJS 连接：
   - `/ws`
4. STOMP `CONNECT` 时附带：
   - `Authorization: Bearer <access_token>`
5. 建立后再订阅：
   - `/user/{userId}/queue/chat`
   - `/user/{userId}/queue/events`

#### 后端入口

- `WebSocketConfig`

#### 后端核心步骤

1. `CONNECT` 时读取 STOMP header 中的 `Authorization`
2. 用 `JwtUtil` 校验 token
3. 从 token 中取出 `userId`
4. 将当前 WebSocket principal 设置为该 `userId`
5. `SUBSCRIBE` 时校验订阅目标
6. 只允许订阅：
   - `/user/queue/*`

#### 结果

- 当前用户建立了受 JWT 保护的实时连接
- 后续可接收自己的聊天消息和仪表盘刷新事件

---

### 3.2 拉取会话列表与历史消息

#### 前端请求

- 学生：
  - `GET /api/student/chat/list`
  - `GET /api/student/chat/targets`
  - `GET /api/student/chat/messages/{id}`
- 教师：
  - `GET /api/teacher/chats`
  - `GET /api/teacher/chats/targets`
  - `GET /api/teacher/chats/{userId}`
- 家长：
  - `GET /api/parent/chats`
  - `GET /api/parent/chats/targets`
  - `GET /api/parent/chats/{id}/messages`
- 管理员：
  - `GET /api/admin/chats`
  - `GET /api/admin/chats/{userId}/messages`

#### 后端入口

- `StudentChatController`
- `TeacherChatController`
- `ParentChatController`
- `AdminChatController`
- `MessageServiceImpl`

#### 后端核心步骤

1. 按当前角色决定允许查看哪些对象
2. 普通角色的聊天目标并不是全站用户，而是：
   - 学生：已匹配教师 + 自己的家长
   - 教师：已匹配学生 + 这些学生的家长
   - 家长：自己孩子关联到的教师
3. 管理员拥有监控视角，可查看全站会话摘要
4. 拉历史消息时：
   - 普通角色只能查自己与目标用户之间的消息
   - 管理员可查目标用户相关会话
5. 拉消息时会把未读消息标记为已读

#### 相关表

- `messages`
- `teacher_student_matches`
- `students`
- `teachers`
- `parents`
- `users`

---

### 3.3 发送消息并实时推送

#### 前端请求

- 学生：
  - `POST /api/student/chat/send`
- 教师：
  - `POST /api/teacher/chats`
- 家长：
  - `POST /api/parent/chats`

#### 后端入口

- `MessageServiceImpl#sendMessage`

#### 后端核心步骤

1. 校验消息内容不能为空
2. 查询接收方用户
3. 校验当前角色是否允许和该目标角色通信
4. 调用 `ContentModerationService` 做文本审核
5. 将消息写入 `messages`
6. 组装实时消息 payload
7. 通过 `WebSocketEventService` 推送两类事件：
   - `chat:message`
   - `chat:refresh`
8. 调用 `DashboardRefreshService.refreshForUsers(...)`
9. 向双方及管理员推送 `dashboard:refresh`

#### 实时事件落点

- `/user/{id}/queue/chat`
  - `chat:message`
  - `chat:refresh`
- `/user/{id}/queue/events`
  - `dashboard:refresh`

#### 前端回显逻辑

- `useChatWorkspace` 收到 `chat:message` 后：
  - 如果当前就在该会话，直接追加消息
  - 更新会话预览
  - 静默刷新会话列表
- 收到 `chat:refresh` 后：
  - 重新加载会话列表

---

### 3.4 仪表盘实时刷新

#### 前端入口

- `useDashboardRealtime`

#### 核心特点

- 订阅 `/user/{id}/queue/events`
- 监听事件：
  - `dashboard:refresh`
- 支持按 `scopes` 过滤
  - 例如 `['ai', 'matches']`
  - 只有事件里作用域匹配时才触发刷新

#### 典型触发场景

- 发消息后
- 发起匹配后
- 确认 / 拒绝匹配后
- 生成 AI 推荐后
- 资源分享后

---

## 4. 资源链路

### 4.1 教师上传和管理资源

#### 前端请求

- `GET /api/teacher/resources`
- `POST /api/teacher/resources`
- `DELETE /api/teacher/resources/{id}`
- `GET /api/teacher/resources/{id}/download`

#### 后端入口

- `TeacherResourcesController`
- `TeachingResourceService`
- `FileStorageService`

#### 核心流程

1. 教师上传文件和资源信息
2. 后端保存文件到 `uploads/`
3. 资源元数据写入 `teaching_resources`
4. 教师列表页再按当前教师过滤查询
5. 下载时通过资源记录定位文件

#### 相关表 / 目录

- `teaching_resources`
- `uploads/`

---

### 4.2 学生查看和下载资源库

#### 前端请求

- `GET /api/resources`
- `GET /api/resources/{id}/download`

#### 核心流程

1. 学生请求资源列表
2. 后端根据当前学生身份返回可见资源
3. 下载时根据资源记录定位文件
4. 最终仍通过 `FileStorageService` 输出文件内容

---

### 4.3 学生查看已收到的共享资源

#### 前端请求

- `GET /api/resource-shares/my`

#### 后端入口

- `ResourceShareController`
- `ResourceShareService`

#### 核心流程

1. 学生以自己身份请求“我的共享资源”
2. 后端按当前学生查 `resource_shares`
3. 再关联 `teaching_resources`
4. 返回资源及分享来源信息

#### 相关表

- `resource_shares`
- `teaching_resources`

---

### 4.4 教师分享资源给学生

#### 前端请求

- `POST /api/resource-shares/resource/{resourceId}`
- `POST /api/resource-shares/resource/{resourceId}/to-matched`

#### 后端入口

- `ResourceShareController`
- `ResourceShareService`

#### 核心流程

1. 教师选择某个资源
2. 可以手动指定学生列表
3. 也可以直接分享给全部已匹配学生
4. 后端写入 `resource_shares`
5. 学生端后续通过分享记录看到资源

#### 相关表

- `resource_shares`
- `teaching_resources`
- `teacher_student_matches`

---

### 4.5 管理员内容资源管理

#### 前端请求

- `GET /api/admin/content/resources`
- `POST /api/admin/content/resources`
- `PUT /api/admin/content/resources/{id}`
- `GET /api/admin/content/resources/{id}/download`
- `DELETE /api/admin/content/resources/{id}`

#### 核心流程

- 管理员直接维护全站资源内容
- 本质上仍走资源表与文件存储链路，只是角色权限更高

---

## 5. 心理支持、学习进度与报告链路

### 5.1 学生心理支持

#### 前端请求

- `GET /api/wellbeing/summary`
- `GET /api/wellbeing/assessments`
- `POST /api/wellbeing/assessment`

#### 后端入口

- `StudentWellbeingController`
- `PsychologicalAssessmentService`

#### 核心流程

1. 学生查看心理概览
2. 学生查看自己的评估历史
3. 学生提交新的评估
4. 后端写入 / 查询 `psychological_assessments`
5. 汇总结果返回给前端做风险展示

---

### 5.2 教师维护心理评估

#### 前端请求

- `GET /api/teacher/psychology/assessments`
- `POST /api/teacher/psychology/assessments`
- `PUT /api/teacher/psychology/assessments/{id}`

#### 核心流程

1. 教师查看自己负责学生的心理评估
2. 教师新增评估
3. 教师修正已有评估
4. 数据落到 `psychological_assessments`
5. 家长和学生后续可以在自己的视角看到结果

---

### 5.3 学习进度

#### 前端请求

- 学生：
  - `GET /api/student/learning-progress`
- 教师：
  - `GET /api/teacher/learning-progress/{studentId}`
  - `POST /api/teacher/learning-progress/{studentId}`

#### 核心流程

1. 学生查看自己的学习进度
2. 教师按学生维度维护学习进度
3. 数据落在 `learning_progress`
4. 家长报告链路可以复用这些学习数据

---

### 5.4 家长报告视角

#### 前端请求

- `GET /api/parent/reports`
- `GET /api/parent/psychology`

#### 核心流程

1. 家长先通过绑定关系拿到自己孩子
2. 后端汇总：
   - 学习进度
   - 心理评估
   - 匹配状态
3. 返回面向家长的简化视图，而不是直接把底层表原样返回

---

## 6. 家长孩子管理链路

### 6.1 家长查看孩子列表

#### 前端请求

- `GET /api/parent/children`

#### 后端入口

- `ChildrenController`
- `ParentChildrenService`

#### 核心流程

1. 家长登录后请求自己的孩子列表
2. 后端先根据当前用户查 `parents`
3. 再根据 `guardian_id = parent.id` 查询 `students`
4. 用装配器补全学生用户信息
5. 返回家长可管理的孩子清单

---

### 6.2 家长绑定孩子

#### 前端请求

- `POST /api/parent/children/bind`

#### 核心流程

1. 家长提交孩子识别信息
2. 后端校验孩子是否存在、是否允许绑定
3. 更新学生的 `guardian_id`
4. 绑定成功后，家长后续可参与：
   - 匹配审批
   - 心理查看
   - 报告查看

#### 相关表

- `parents`
- `students`

---

### 6.3 家长修改或解绑孩子

#### 前端请求

- `PUT /api/parent/children/{studentId}`
- `DELETE /api/parent/children/{studentId}`

#### 核心流程

1. 家长修改孩子资料时，后端先校验归属关系
2. 允许更新孩子的基础档案字段
3. 如果解绑，则清空学生与家长的绑定关系
4. 解绑后该家长将不再接收该学生相关的匹配审批和报告数据

---

## 7. AI 链路

AI 链路分为两条：

- AI 助手对话
- AI 智能匹配推荐

### 7.1 AI 助手对话

#### 前端请求

- `POST /api/ai/chat`

#### 后端入口

- `AIChatController`
- `AICompletionService#chat`

#### 核心流程

1. 前端传入：
   - `message`
   - `role`
2. 后端先解析 AI 配置
3. 配置优先级是：
   - `system_settings`
   - `application.yml`
4. 构造 system prompt：
   - 要求回答简洁、鼓励式
   - 要适配当前角色
5. 调用 DashScope 兼容接口：
   - `/chat/completions`
6. 取出大模型回复文本
7. 返回：
   - `reply`
   - `model`

#### 特点

- 这是纯对话链路
- 不写业务表
- 主要依赖 AI 配置和外部模型接口

---

### 7.2 学生侧 AI 推荐教师

#### 前端入口

- `StudentAiRecommendationPage`
- `matchApi.getStudentRecommendations()`
- 请求：
  - `GET /api/student/matches/recommendations`

#### 后端入口

- `StudentMatchesController`
- `TeacherStudentMatchServiceImpl#getAIRecommendations`
- `AIRecommendationServiceImpl#getRecommendationsForStudent`

#### 后端核心步骤

1. 根据当前登录用户拿到学生实体
2. 排除已处于有效匹配中的教师
3. 先做一轮规则预筛：
   - 学科关键词
   - 学习需求与教师专长重合度
   - 年级阶段
   - 教师评分
   - 心理支持适配度
4. 得到一批候选教师，并按分数排序
5. 截取前 `8` 个候选作为 AI 候选池
6. 用 `RoleDTOAssembler` 组装：
   - 学生画像 DTO
   - 教师候选 DTO
7. 调 `AICompletionService#recommendTeachersForStudent`
8. 向大模型发送：
   - 学生档案
   - 教师候选列表
   - 严格 JSON 输出要求
9. 模型返回：
   - `candidate_id`
   - `match_score`
   - `reason`
10. 后端校验返回候选是否合法
11. 将结果写入 `ai_recommendations`
12. 调用 `DashboardRefreshService.refreshForStudentNetwork(..., ['dashboard', 'ai'])`

#### 失败回退

- 如果 AI 没启用、调用失败或 JSON 解析失败：
  - 回退到规则排序结果
- 如果 AI 没给出理由：
  - 再调用 AI 生成短理由
  - 仍失败则使用固定兜底文案

#### 前端回显

1. 页面展示推荐教师卡片
2. 显示：
   - 匹配分
   - 推荐理由
   - 是否可发起匹配
3. `useDashboardRealtime` 监听 `['ai', 'matches']`
4. 当推荐刷新或匹配状态变化时自动重拉数据

---

### 7.3 教师侧 AI 推荐学生

#### 前端请求

- `GET /api/teacher/matches/ai`

#### 后端入口

- `TeacherMatchesController`
- `TeacherStudentMatchServiceImpl#getAIRecommendations`
- `AIRecommendationServiceImpl#getRecommendationsForTeacher`

#### 核心步骤

与学生侧相同，只是角色互换：

1. 获取当前教师实体
2. 排除已处于有效匹配中的学生
3. 规则打分预筛学生候选
4. 取前 `8` 个进入 AI 候选池
5. 把教师画像和学生候选发给大模型
6. 让模型输出最适合该教师的学生列表
7. 写入 `ai_recommendations`
8. 推送 `dashboard:refresh`

---

### 7.4 AI 推荐结果进入真实匹配流程

AI 推荐不是终点，而是匹配流程的前置入口。

#### 学生侧

1. 学生在 AI 推荐页点击“立即匹配”
2. 前端调用：
   - `POST /api/student/matches/create`
3. 后端进入普通匹配创建链路

#### 教师侧

1. 教师在 AI 推荐页选择学生
2. 前端调用：
   - `POST /api/teacher/matches`
3. 后端也进入普通匹配创建链路

所以 AI 推荐和普通匹配的关系是：

- AI 负责“推荐谁更适合”
- 匹配服务负责“真正建立关系、推进确认状态”

---

### 7.5 管理员 AI 配置链路

#### 前端请求

- `GET /api/admin/ai/config`
- `PUT /api/admin/ai/config`
- `GET /api/admin/ai/recommendations`

#### 后端入口

- `AIController`
- `SystemSettingService`
- `AIRecommendationService`

#### 核心流程

1. 管理员查看当前 AI 配置
2. 后端从：
   - `system_settings`
   - `application.yml`
   综合生成当前有效配置
3. 管理员修改：
   - `enabled`
   - `api_url`
   - `model`
   - `api_key`
4. 后端回写 `system_settings`
5. 后续 AI 助手与 AI 推荐都会优先使用这些运行时配置

---

## 8. 系统设置链路

#### 前端请求

- `GET /api/admin/settings`
- `PUT /api/admin/settings`
- `POST /api/admin/settings/reload`

#### 后端入口

- `SettingController`
- `SystemSettingServiceImpl`

#### 核心流程

1. 管理员查看系统设置
2. 修改后的 key-value 回写 `system_settings`
3. 某些设置变动后会触发运行时刷新
   - 例如敏感词配置
4. `reload` 接口用于手动让运行时重新加载相关配置

#### 相关表

- `system_settings`

---

## 9. 一句话总结

当前项目的主链路可以概括为：

1. 登录链路负责建立 access token + refresh token 的双令牌会话
2. HTTP 链路负责业务读写
3. WebSocket 链路负责聊天消息和仪表盘刷新推送
4. AI 助手链路负责角色化学习问答
5. AI 匹配链路负责先推荐，再进入真实匹配确认流程
6. 资源、心理、进度、报告与家长孩子管理链路共同支撑学生、教师、家长、管理员四类角色视角
