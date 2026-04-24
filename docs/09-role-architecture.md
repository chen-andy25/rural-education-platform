# 按角色梳理的项目结构、链路与分工

本文件用于角色化汇报。除了说明各角色的页面、接口和数据，还补充了“四个人按四个角色分工”的详细说明。完整接口清单请看 `04-request-chains.md`。

## 1. 共享基础设施

### 登录与跳转

- 登录页：`/login`
- 登录成功后：`RoleRedirect` 按当前用户角色跳转到 `/student`、`/teacher`、`/parent`、`/admin`
- 路由保护：`RequireAuth` + `RoleGuard`

### 共享聊天能力

- 前端共享页：`ChatWorkspacePage`
- WebSocket 入口：`/ws`
- 聊天队列：`/user/{id}/queue/chat`
- 仪表盘刷新队列：`/user/{id}/queue/events`

## 2. 学生

| 维度 | 内容 |
|------|------|
| 前端主路由 | `/student/*` |
| 核心页面 | 仪表盘、选择教师、消息沟通、学习资源、学习进度、心理支持、AI 推荐、AI 助手、匹配管理 |
| 主要控制器 | `StudentMatchesController`、`StudentChatController`、`StudentLearningProgressController`、`StudentWellbeingController`、`StudentResourcesController` |
| 主要服务 | `TeacherStudentMatchService`、`MessageService`、`LearningProgressService`、`PsychologicalAssessmentService`、`AICompletionService` |
| 关键表 | `students`、`teacher_student_matches`、`learning_progress`、`psychological_assessments`、`ai_recommendations`、`messages` |

补充说明：

- 学生心理支持接口不走 `/student/*`，而是 `/wellbeing/*`
- 学生资源接口为 `/resources/*`
- AI 助手接口为 `/ai/chat`

## 3. 教师

| 维度 | 内容 |
|------|------|
| 前端主路由 | `/teacher/*` |
| 核心页面 | 仪表盘、学生管理、消息沟通、教学资源、学习进度、心理辅导、AI 匹配、匹配管理 |
| 主要控制器 | `TeacherDashboardController`、`TeacherStudentController`、`TeacherChatController`、`TeacherResourcesController`、`TeacherLearningProgressController`、`TeacherPsychologyController`、`TeacherMatchesController` |
| 主要服务 | `TeacherDashboardService`、`StudentService`、`MessageService`、`TeachingResourceService`、`LearningProgressService`、`PsychologicalAssessmentService`、`TeacherStudentMatchService` |
| 关键表 | `teachers`、`teacher_student_matches`、`teaching_resources`、`learning_progress`、`psychological_assessments`、`resource_shares` |

## 4. 家长

| 维度 | 内容 |
|------|------|
| 前端主路由 | `/parent/*` |
| 核心页面 | 仪表盘、孩子管理、教师沟通、学习报告、心理状态、匹配确认 |
| 主要控制器 | `ParentDashboardController`、`ChildrenController`、`ParentChatController`、`ParentReportsController`、`ParentPsychologyController`、`ParentMatchesController` |
| 主要服务 | `ParentDashboardService`、`ParentChildrenService`、`MessageService`、`LearningProgressService`、`ParentAssessmentViewService`、`TeacherStudentMatchService` |
| 关键表 | `parents`、`students`、`teacher_student_matches`、`psychological_assessments` |

## 5. 管理员

| 维度 | 内容 |
|------|------|
| 前端主路由 | `/admin/*` |
| 核心页面 | 仪表盘、用户管理、聊天监控、内容管理、AI 配置、系统设置 |
| 主要控制器 | `AdminDashboardController`、`UserController`、`AdminChatController`、`AdminContentController`、`AIController`、`SettingController` |
| 主要服务 | `AdminDashboardService`、`UserService`、`MessageService`、`TeachingResourceService`、`SystemSettingService`、`ContentModerationService` |
| 关键表 | `users`、`system_settings`、`teaching_resources`、`teacher_student_matches`、`messages` |

## 6. 适合演示的角色主链路

### 学生

`登录 -> 学生仪表盘 -> 选择教师 -> 发起匹配 -> 消息沟通 -> AI 助手`

### 教师

`登录 -> 教师仪表盘 -> 学生管理 -> 上传资源 -> 心理评估 -> 匹配处理`

### 家长

`登录 -> 家长仪表盘 -> 孩子管理 -> 查看报告 -> 匹配确认`

### 管理员

`登录 -> 管理仪表盘 -> 用户管理 -> 内容管理 -> AI 配置 -> 系统设置`

## 7. 四个人按四个角色的详细分工

### 成员一：学生角色负责人

该成员围绕“学生如何获得帮助”这一主线开展工作，负责学生端完整业务闭环的实现与讲解。

主要职责：

- 负责学生端页面设计与实现，包括学生仪表盘、选择教师、消息沟通、学习资源、学习进度、心理支持、AI 推荐、AI 助手、匹配管理
- 负责学生相关前端路由与交互体验，确保学生登录后可以顺利进入自己的工作台
- 负责学生发起匹配、查看匹配状态、确认或拒绝匹配等核心流程
- 负责学生查看学习资源与下载资源的使用链路
- 负责学生查看学习进度、查看心理评估摘要、提交心理自评等功能
- 负责学生侧 AI 功能展示，包括 AI 推荐教师和 AI 助手对话

对应后端与数据：

- 重点接口：`/student/matches/*`、`/student/chat/*`、`/student/learning-progress`、`/wellbeing/*`、`/resources/*`、`/ai/chat`
- 重点控制器：`StudentMatchesController`、`StudentChatController`、`StudentLearningProgressController`、`StudentWellbeingController`、`StudentResourcesController`
- 重点服务：`TeacherStudentMatchService`、`MessageService`、`LearningProgressService`、`PsychologicalAssessmentService`、`AICompletionService`
- 重点数据表：`students`、`teacher_student_matches`、`learning_progress`、`psychological_assessments`、`ai_recommendations`、`messages`

汇报时可重点强调：

- 学生是平台的核心服务对象
- 平台如何帮助学生完成“找教师、学知识、看进度、获支持”的全过程
- 学生端体现了平台的直接使用价值

### 成员二：教师角色负责人

该成员围绕“教师如何提供辅导与资源支持”这一主线开展工作，负责教师端业务闭环。

主要职责：

- 负责教师端页面设计与实现，包括教师仪表盘、学生管理、消息沟通、教学资源、学习进度、心理辅导、AI 匹配、匹配管理
- 负责教师查看学生信息、维护学习进度、处理匹配申请等核心功能
- 负责教师上传、删除、下载和分享教学资源的完整流程
- 负责教师为学生进行心理评估和辅导建议填写
- 负责教师与学生、家长之间的沟通链路
- 负责教师视角下的 AI 匹配候选和业务决策支持展示

对应后端与数据：

- 重点接口：`/teacher/dashboard/*`、`/teacher/students`、`/teacher/chats/*`、`/teacher/resources/*`、`/teacher/learning-progress/*`、`/teacher/psychology/assessments/*`、`/teacher/matches/*`
- 重点控制器：`TeacherDashboardController`、`TeacherStudentController`、`TeacherChatController`、`TeacherResourcesController`、`TeacherLearningProgressController`、`TeacherPsychologyController`、`TeacherMatchesController`
- 重点服务：`TeacherDashboardService`、`StudentService`、`MessageService`、`TeachingResourceService`、`LearningProgressService`、`PsychologicalAssessmentService`、`TeacherStudentMatchService`
- 重点数据表：`teachers`、`teacher_student_matches`、`teaching_resources`、`learning_progress`、`psychological_assessments`、`resource_shares`

汇报时可重点强调：

- 教师是平台教育支持的执行主体
- 平台如何帮助教师完成“找学生、管学生、教学生、辅导学生”
- 教师端体现了平台在教学协同方面的核心能力

### 成员三：家长角色负责人

该成员围绕“家长如何参与孩子的教育协同”这一主线开展工作，负责家长端业务闭环。

主要职责：

- 负责家长端页面设计与实现，包括家长仪表盘、孩子管理、教师沟通、学习报告、心理状态、匹配确认
- 负责孩子绑定、编辑、解绑等家庭关系维护功能
- 负责家长查看孩子学习进度报告与心理状态的展示逻辑
- 负责家长确认或拒绝教师匹配请求的流程实现
- 负责家长与教师之间的消息沟通功能
- 负责突出家校协同在平台中的监督与反馈作用

对应后端与数据：

- 重点接口：`/parent/dashboard`、`/parent/children/*`、`/parent/chats/*`、`/parent/reports`、`/parent/psychology`、`/parent/matches/*`
- 重点控制器：`ParentDashboardController`、`ChildrenController`、`ParentChatController`、`ParentReportsController`、`ParentPsychologyController`、`ParentMatchesController`
- 重点服务：`ParentDashboardService`、`ParentChildrenService`、`MessageService`、`LearningProgressService`、`ParentAssessmentViewService`、`TeacherStudentMatchService`
- 重点数据表：`parents`、`students`、`teacher_student_matches`、`psychological_assessments`

汇报时可重点强调：

- 家长不是旁观者，而是平台协同链路的重要参与者
- 平台如何帮助家长了解孩子学习和心理情况
- 家长端体现了家校联动和监督确认机制

### 成员四：管理员角色负责人

该成员围绕“平台如何被管理和治理”这一主线开展工作，负责管理员端业务闭环。

主要职责：

- 负责管理员端页面设计与实现，包括管理仪表盘、用户管理、聊天监控、内容管理、AI 配置、系统设置
- 负责平台用户的创建、编辑、启停状态管理
- 负责平台聊天记录的只读监控与全局查看能力
- 负责教学资源的后台内容管理
- 负责 AI 参数、系统设置、内容审核配置等平台级能力的维护
- 负责从全局视角展示平台用户规模、匹配情况和系统运行状态

对应后端与数据：

- 重点接口：`/admin/dashboard`、`/admin/users/*`、`/admin/chats/*`、`/admin/content/resources/*`、`/admin/ai/*`、`/admin/settings`
- 重点控制器：`AdminDashboardController`、`UserController`、`AdminChatController`、`AdminContentController`、`AIController`、`SettingController`
- 重点服务：`AdminDashboardService`、`UserService`、`MessageService`、`TeachingResourceService`、`SystemSettingService`、`ContentModerationService`
- 重点数据表：`users`、`system_settings`、`teaching_resources`、`teacher_student_matches`、`messages`

汇报时可重点强调：

- 管理员角色保证整个平台稳定运行
- 平台不仅服务单个用户，也具备完整的后台治理能力
- 管理员端体现了系统化、平台化和可持续运维能力

