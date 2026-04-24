# 前端角色页面说明

当前前端路由入口统一定义在 `client/src/router/routes.jsx`，角色导航配置在 `client/src/config/roleNavigation.js`。

## 1. 学生端 `/student/*`

- `StudentDashboardPage`：学习进度、心理摘要、匹配状态总览
- `StudentTeacherSelectionPage`：教师筛选与发起匹配
- `StudentChatPage`：消息入口，复用 `ChatWorkspacePage`
- `StudentResourcesPage`：查看与下载资源
- `StudentLearningProgressPage`：查看学习进度
- `StudentPsychologicalPage`：提交心理自评与查看历史评估
- `StudentAiRecommendationPage`：查看 AI 推荐教师
- `StudentAiChatPage`：学生 AI 助手，调用真实 `/ai/chat`
- `StudentMatchesPage`：查看匹配记录与状态变更

补充说明：

- `/student/vibe-code` 已重定向到 `/student/ai-chat`
- 学生聊天页与教师/家长聊天页共享同一套聊天工作区组件

## 2. 教师端 `/teacher/*`

- `TeacherDashboardPage`：在辅学生、资源、活跃度概览
- `TeacherStudentsPage`：学生列表与查看详情
- `TeacherChatPage`：教师聊天工作区
- `TeacherResourcesPage`：上传、删除、下载、分享资源
- `TeacherLearningProgressPage`：维护学生学习进度
- `TeacherPsychologyPage`：创建和维护心理评估
- `TeacherAiMatchPage`：查看 AI 匹配候选
- `TeacherMatchesPage`：发起和处理匹配

## 3. 家长端 `/parent/*`

- `ParentDashboardPage`：孩子数量、待确认匹配、最近评估日期
- `ParentChildrenPage`：绑定、编辑、解绑孩子
- `ParentChatPage`：家校沟通
- `ParentReportsPage`：查看学习报告
- `ParentPsychologyPage`：查看孩子心理评估
- `ParentMatchesPage`：确认或拒绝匹配

## 4. 管理员端 `/admin/*`

- `AdminDashboardPage`：平台规模与匹配统计
- `AdminUsersPage`：用户管理
- `AdminChatMonitorPage`：聊天只读监控
- `AdminContentPage`：跨教师管理资源
- `AdminAIConfigPage`：AI 参数与开关配置
- `AdminSettingsPage`：系统设置维护

## 5. 公开页与共享页

- `HomePage`：项目公开首页
- `AboutPage`：平台介绍与案例说明
- `LoginPage` / `RegisterPage` / `ForgotPasswordPage`
- `ChatWorkspacePage`：跨角色共享聊天工作区
- `NotFoundPage`

## 6. 路由行为补充

- `/app` 会经过 `RoleRedirect` 自动跳到当前用户角色首页
- 角色路由由 `RequireAuth` + `RoleGuard` 双层守卫保护
- 公开页、认证页、角色页分别挂在 `PublicLayout`、`AuthLayout`、`RoleLayout`
