# 乡村助学平台 — 按角色梳理的项目结构与链路

## 系统架构总览

```mermaid
graph TB
    subgraph 前端["前端 (client/)"]
        direction TB
        Router["React Router<br/>路由 + 守卫"]
        Pages["Pages<br/>按角色分页面"]
        Components["Components<br/>RoleShell / common"]
        API["api/index.js<br/>Axios + JWT 拦截"]
        Store["Zustand Store<br/>用户状态"]
        Realtime["SockJS + STOMP<br/>实时通信"]
    end

    subgraph 后端["后端 (backend/)"]
        direction TB
        Controllers["Controllers<br/>按角色分组"]
        Filters["JwtFilter + RateLimitFilter"]
        Services["Services<br/>业务编排"]
        Mappers["MyBatis-Plus Mapper"]
        WS["WebSocketEventService<br/>消息推送"]
    end

    subgraph 数据库["MySQL"]
        Tables["12 张业务表"]
    end

    Router --> Pages
    Pages --> API
    Pages --> Realtime
    API -->|"HTTP /api/*"| Filters
    Realtime -->|"WS /ws"| WS
    Filters --> Controllers
    Controllers --> Services
    Services --> Mappers
    Mappers --> Tables
    WS --> Realtime
```

---

## 公共基础设施（全角色共享）

### 认证链路

```
前端 LoginPage → POST /auth/login → AuthController.login()
  → AuthRefreshTokenService.login() → UserMapper + AuthRefreshTokenMapper
  → 返回 { access_token, user } + Set-Cookie: refresh_token
```

| 接口 | 方法 | 后端入口 | 说明 |
|------|------|----------|------|
| `/auth/login` | POST | `AuthController.login()` | 用户名密码登录 |
| `/auth/register` | POST | `AuthController.register()` | 注册新用户 |
| `/auth/refresh` | POST | `AuthController.refresh()` | Cookie 中的 refresh token 刷新 access token |
| `/auth/me` | GET | `AuthController.me()` | 获取当前登录用户信息 |
| `/auth/logout` | POST | `AuthController.logout()` | 注销并吊销 refresh token |
| `/auth/profile` | PUT | `AuthController.updateProfile()` | 更新个人资料 |

**涉及数据表**: `users`, `auth_refresh_tokens`, `teachers`, `students`, `parents`

### 聊天链路（跨角色共享组件 `ChatWorkspacePage`）

```
前端 ChatWorkspacePage → GET /{role}/chat/list → 对应 ChatController
  → MessageService.getConversationList() → MessageMapper → messages 表
  → WebSocket /ws 订阅 /user/{id}/queue/chat 实时推送
```

**涉及数据表**: `messages`, `users`

### 前端路由守卫

```
访问角色页面 → RequireAuth (检查 accessToken)
  → RoleGuard (比对 user.role 与路由角色)
  → RoleLayout → RoleShell (侧边栏 + Outlet)
```

---

## 角色一：学生（Student）

### 页面清单与功能

| 页面 | 路由 | 文件 | 核心功能 |
|------|------|------|----------|
| 仪表盘 | `/student` | `StudentDashboardPage.jsx` | 心理评估摘要、匹配列表、学习进度图表、待办事项 |
| 选择教师 | `/student/teacher-selection` | `StudentTeacherSelectionPage.jsx` | 浏览候选教师列表、按关键词搜索、发起匹配请求 |
| 消息沟通 | `/student/chat` | `StudentChatPage.jsx` | 与教师/家长的实时聊天（复用 ChatWorkspacePage） |
| 学习资源 | `/student/resources` | `StudentResourcesPage.jsx` | 查看教师分享的资源、下载、切换全部/分享视图 |
| 学习进度 | `/student/learning-progress` | `StudentLearningProgressPage.jsx` | 各科目进度条、均值与最高分统计 |
| 心理支持 | `/student/psychological` | `StudentPsychologicalPage.jsx` | 查看评估历史、提交心理自评 |
| AI 推荐 | `/student/ai-recommendation` | `StudentAiRecommendationPage.jsx` | AI 推荐教师列表、一键匹配 |
| AI 助手 | `/student/ai-chat` | `StudentAiChatPage.jsx` | 与 AI 对话（调用真实 `/ai/chat` 接口） |
| 匹配管理 | `/student/matches` | `StudentMatchesPage.jsx` | 查看匹配状态、确认/拒绝匹配请求 |

### 请求链路

| 前端 API 调用 | HTTP | 后端 Controller | Service 层 | 数据表 |
|--------------|------|-----------------|-----------|--------|
| `/wellbeing/summary` | GET | `StudentWellbeingController.getSummary()` | `PsychologicalAssessmentService` | `psychological_assessments`, `students` |
| `/wellbeing/assessments` | GET | `StudentWellbeingController.getAssessments()` | `PsychologicalAssessmentService` | `psychological_assessments` |
| `/wellbeing/assessment` | POST | `StudentWellbeingController.createAssessment()` | `PsychologicalAssessmentService` | `psychological_assessments` |
| `/student/matches/list` | GET | `StudentMatchesController.list()` | `TeacherStudentMatchService` | `teacher_student_matches`, `teachers`, `users` |
| `/student/matches/create` | POST | `StudentMatchesController.create()` | `TeacherStudentMatchService` | `teacher_student_matches` |
| `/student/matches/{id}/status` | PUT | `StudentMatchesController.updateStatus()` | `TeacherStudentMatchService` | `teacher_student_matches` |
| `/student/matches/candidates` | GET | `StudentMatchesController.candidates()` | `TeacherStudentMatchService` | `teachers`, `users` |
| `/student/matches/recommendations` | GET | `StudentMatchesController.recommendations()` | `AIRecommendationService` | `ai_recommendations`, `teachers` |
| `/student/learning-progress` | GET | `StudentLearningProgressController.list()` | `LearningProgressService` | `learning_progress` |
| `/student/chat/*` | GET/POST | `StudentChatController` | `MessageService` | `messages`, `users` |
| `/resource-shares/my` | GET | `ResourceShareController.myShares()` | `ResourceShareService` | `resource_shares`, `teaching_resources` |
| `/ai/chat` | POST | `AIChatController.chat()` | `AICompletionService` | 外部 AI API 调用 |

### 关键数据表

| 表名 | 用途 |
|------|------|
| `students` | 学生档案（年级、学校、心理状态、guardian_id） |
| `teacher_student_matches` | 教师-学生匹配记录与状态机 |
| `learning_progress` | 各科目学习进度 |
| `psychological_assessments` | 心理评估记录 |
| `ai_recommendations` | AI 推荐教师结果 |
| `messages` | 聊天消息 |
| `resource_shares` | 资源分享关系 |

---

## 角色二：教师（Teacher）

### 页面清单与功能

| 页面 | 路由 | 文件 | 核心功能 |
|------|------|------|----------|
| 仪表盘 | `/teacher` | `TeacherDashboardPage.jsx` | 在辅学生数、待处理匹配、资源统计、科目分布图表 |
| 学生管理 | `/teacher/students` | `TeacherStudentsPage.jsx` | 查看已匹配学生列表 |
| 消息沟通 | `/teacher/chat` | `TeacherChatPage.jsx` | 与学生/家长的实时聊天 |
| 教学资源 | `/teacher/resources` | `TeacherResourcesPage.jsx` | 上传资源、管理列表、分享给学生 |
| 学习进度 | `/teacher/learning-progress` | `TeacherLearningProgressPage.jsx` | 查看/编辑学生各科进度 |
| 心理辅导 | `/teacher/psychology` | `TeacherPsychologyPage.jsx` | 为学生创建心理评估 |
| AI 匹配 | `/teacher/ai-match` | `TeacherAiMatchPage.jsx` | 查看 AI 推荐的学生匹配 |
| 匹配管理 | `/teacher/matches` | `TeacherMatchesPage.jsx` | 发起匹配、确认/拒绝、管理匹配状态 |

### 请求链路

| 前端 API 调用 | HTTP | 后端 Controller | Service 层 | 数据表 |
|--------------|------|-----------------|-----------|--------|
| `/teacher/dashboard/stats` | GET | `TeacherDashboardController.stats()` | `TeacherDashboardService` | `teacher_student_matches`, `teaching_resources`, `messages` |
| `/teacher/dashboard/tasks` | GET | `TeacherDashboardController.tasks()` | `TeacherDashboardService` | 同上 |
| `/teacher/students` | GET | `TeacherStudentController.list()` | `StudentService` | `students`, `teacher_student_matches`, `users` |
| `/teacher/resources` | GET | `TeacherResourcesController.list()` | `TeachingResourceService` | `teaching_resources` |
| `/teacher/resources` | POST | `TeacherResourcesController.upload()` | `TeachingResourceService` + `FileStorageService` | `teaching_resources` |
| `/teacher/resources/{id}` | DELETE | `TeacherResourcesController.delete()` | `TeachingResourceService` | `teaching_resources` |
| `/teacher/learning-progress/*` | GET/POST/PUT | `TeacherLearningProgressController` | `LearningProgressService` | `learning_progress` |
| `/teacher/psychology/*` | GET/POST | `TeacherPsychologyController` | `PsychologicalAssessmentService` | `psychological_assessments` |
| `/teacher/matches/*` | GET/POST/PUT | `TeacherMatchesController` | `TeacherStudentMatchService` | `teacher_student_matches` |
| `/teacher/chats/*` | GET/POST | `TeacherChatController` | `MessageService` | `messages` |
| `/resource-shares/resource/{id}` | POST | `ResourceShareController.share()` | `ResourceShareService` | `resource_shares` |
| `/resource-shares/resource/{id}/to-matched` | POST | `ResourceShareController.shareToMatched()` | `ResourceShareService` | `resource_shares` |

### 关键数据表

| 表名 | 用途 |
|------|------|
| `teachers` | 教师档案（科目、学历、特长、评分） |
| `teaching_resources` | 教学资源（文件路径、类型、分类） |
| `teacher_student_matches` | 匹配记录 |
| `learning_progress` | 学生学习进度（教师可编辑） |
| `psychological_assessments` | 教师创建的心理评估 |
| `resource_shares` | 资源分享记录 |

---

## 角色三：家长（Parent）

### 页面清单与功能

| 页面 | 路由 | 文件 | 核心功能 |
|------|------|------|----------|
| 仪表盘 | `/parent` | `ParentDashboardPage.jsx` | 孩子数量、待确认匹配、最近评估日期 |
| 孩子管理 | `/parent/children` | `ParentChildrenPage.jsx` | 绑定/解绑孩子、编辑档案（年级、学校、心理状态） |
| 教师沟通 | `/parent/chat` | `ParentChatPage.jsx` | 与教师的实时聊天 |
| 学习报告 | `/parent/reports` | `ParentReportsPage.jsx` | 查看孩子学习进度报告 |
| 心理状态 | `/parent/psychology` | `ParentPsychologyPage.jsx` | 查看孩子心理评估记录 |
| 匹配确认 | `/parent/matches` | `ParentMatchesPage.jsx` | 审批 pending_parent 状态的匹配请求 |

### 请求链路

| 前端 API 调用 | HTTP | 后端 Controller | Service 层 | 数据表 |
|--------------|------|-----------------|-----------|--------|
| `/parent/dashboard` | GET | `ParentDashboardController.dashboard()` | `ParentDashboardService` | `parents`, `students`, `teacher_student_matches`, `psychological_assessments` |
| `/parent/children` | GET | `ChildrenController.list()` | `ParentChildrenService` | `students`, `users`, `parents` |
| `/parent/children/bind` | POST | `ChildrenController.bind()` | `ParentChildrenService` | `students`, `users`, `parents` |
| `/parent/children/{id}` | PUT | `ChildrenController.update()` | `ParentChildrenService` | `students` |
| `/parent/children/{id}` | DELETE | `ChildrenController.unbind()` | `ParentChildrenService` | `students` |
| `/parent/chats/*` | GET/POST | `ParentChatController` | `MessageService` | `messages` |
| `/parent/reports/*` | GET | `ParentReportsController` | `LearningProgressService` | `learning_progress` |
| `/parent/psychology/*` | GET | `ParentPsychologyController` | `ParentAssessmentViewService` | `psychological_assessments` |
| `/parent/matches/*` | GET/PUT | `ParentMatchesController` | `TeacherStudentMatchService` | `teacher_student_matches` |

### 关键数据表

| 表名 | 用途 |
|------|------|
| `parents` | 家长档案（职业、家庭关系） |
| `students` | 通过 `guardian_id → parents.id` 绑定孩子 |
| `teacher_student_matches` | 家长需确认 `pending_parent` 状态的匹配 |

### 匹配确认流程（三方确认）

```mermaid
stateDiagram-v2
    [*] --> pending: 学生/教师发起匹配
    pending --> pending: 对方确认(student_confirm/teacher_confirm)
    pending --> pending_parent: 双方均确认
    pending_parent --> matched: 家长确认(parent_confirm)
    pending --> rejected: 任一方拒绝
    pending_parent --> rejected: 家长拒绝
```

---

## 角色四：管理员（Admin）

### 页面清单与功能

| 页面 | 路由 | 文件 | 核心功能 |
|------|------|------|----------|
| 仪表盘 | `/admin` | `AdminDashboardPage.jsx` | 各角色用户数、匹配统计、最新用户预览 |
| 用户管理 | `/admin/users` | `AdminUsersPage.jsx` | CRUD 四角色用户、启用/禁用账号、筛选与分页 |
| 聊天监控 | `/admin/chats` | `AdminChatMonitorPage.jsx` | 查看全平台聊天记录 |
| 内容管理 | `/admin/content` | `AdminContentPage.jsx` | 管理全平台资源、指定教师上传、编辑/删除 |
| AI 配置 | `/admin/ai-config` | `AdminAIConfigPage.jsx` | 配置 AI 服务参数 |
| 系统设置 | `/admin/settings` | `AdminSettingsPage.jsx` | 维护系统级键值配置 |

### 请求链路

| 前端 API 调用 | HTTP | 后端 Controller | Service 层 | 数据表 |
|--------------|------|-----------------|-----------|--------|
| `/admin/dashboard` | GET | `AdminDashboardController.dashboard()` | `AdminDashboardService` | `users`, `teacher_student_matches` |
| `/admin/users` | GET | `UserController.list()` | `UserService` | `users` |
| `/admin/users` | POST | `UserController.create()` | `UserService` | `users`, `teachers/students/parents` |
| `/admin/users/{id}` | PUT | `UserController.update()` | `UserService` | `users` |
| `/admin/users/{id}/status` | PATCH | `UserController.updateStatus()` | `UserService` | `users` |
| `/admin/chats/*` | GET | `AdminChatController` | `MessageService` | `messages` |
| `/admin/content/resources` | GET | `AdminContentController.list()` | `TeachingResourceService` | `teaching_resources` |
| `/admin/content/resources` | POST | `AdminContentController.create()` | `TeachingResourceService` + `FileStorageService` | `teaching_resources` |
| `/admin/content/resources/{id}` | PUT | `AdminContentController.update()` | `TeachingResourceService` | `teaching_resources` |
| `/admin/content/resources/{id}` | DELETE | `AdminContentController.delete()` | `TeachingResourceService` | `teaching_resources` |
| `/admin/content/moderation/*` | GET/PUT | `AdminContentController` | `ContentModerationService` | `system_settings` |
| `/admin/ai/*` | GET/PUT | `AIController` | `SystemSettingService` | `system_settings` |
| `/admin/settings` | GET/PUT | `SettingController` | `SystemSettingService` | `system_settings` |

### 关键数据表

| 表名 | 用途 |
|------|------|
| `users` | 全角色用户主表 |
| `system_settings` | 系统配置键值对 |
| `teaching_resources` | 管理员可跨教师管理资源 |

---

## 数据库 ER 关系总览

```mermaid
erDiagram
    users ||--o| teachers : "1:1 user_id"
    users ||--o| students : "1:1 user_id"
    users ||--o| parents : "1:1 user_id"
    parents ||--o{ students : "guardian_id"
    teachers ||--o{ teacher_student_matches : "teacher_id"
    students ||--o{ teacher_student_matches : "student_id"
    students ||--o{ learning_progress : "student_id"
    students ||--o{ psychological_assessments : "student_id"
    users ||--o{ psychological_assessments : "assessor_id"
    teachers ||--o{ teaching_resources : "teacher_id"
    teaching_resources ||--o{ resource_shares : "resource_id"
    students ||--o{ resource_shares : "student_id"
    users ||--o{ messages : "sender_id"
    users ||--o{ messages : "receiver_id"
    users ||--o{ auth_refresh_tokens : "user_id"
    students ||--o{ ai_recommendations : "student_id"
    teachers ||--o{ ai_recommendations : "recommended_teacher_id"
```

---

## 前端共享组件体系

| 组件 | 位置 | 说明 |
|------|------|------|
| `RoleShell` | `components/RoleShell/` | 角色布局壳：侧边栏导航 + 内容区 |
| `PageScaffold` | `components/common/patterns/` | 页面级骨架：标题 + 副标题 + 内容 |
| `MetricGrid` | `components/common/patterns/` | 统计指标卡片网格 |
| `DataTableShell` | `components/common/patterns/` | 数据表格壳：工具栏 + 表格 |
| `SurfaceCard` | `components/common/ui/` | 设计系统卡片组件 |
| `StatusTag` | `components/common/ui/` | 状态标签（success/warning/error/info） |
| `AppButton` | `components/common/ui/` | 设计系统按钮 |
| `ChatWorkspacePage` | `pages/shared/` | 跨角色共享聊天工作区 |
| `Charts` | `components/common/Charts.jsx` | 饼图/柱状图/折线图 |
| `WorkbenchPanel` | `components/common/patterns/` | 双栏工作台布局（用于 AI 助手等沉浸式工作区页面） |

---

## 分工汇报建议

每个角色汇报时可以按以下结构组织：

1. **角色定位**：该角色在系统中的职责
2. **页面总览**：该角色拥有的所有页面及功能
3. **核心链路演示**：选 2-3 个关键链路（如登录→仪表盘→核心操作）
4. **前后端对接**：展示请求从前端组件 → API → Controller → Service → 数据库的完整流转
5. **数据表设计**：该角色涉及的核心表结构
6. **安全机制**：JWT 鉴权 + 路由守卫 + 角色校验
