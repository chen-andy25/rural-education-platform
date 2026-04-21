# 前端四角色页面说明

## 1. 学生端 `/student/*`

- `StudentDashboardPage`：学生概览与关键指标。
- `StudentTeacherSelectionPage`：教师筛选与匹配发起。
- `StudentChatPage`：消息沟通入口（复用 `ChatWorkspacePage`）。
- `StudentResourcesPage`：资源查看与下载。
- `StudentLearningProgressPage`：学习进度查看。
- `StudentPsychologicalPage`：心理评估提交与摘要查看。
- `StudentAiRecommendationPage`：AI 推荐查看。
- `StudentMatchesPage`：匹配记录查看与状态反馈。

## 2. 教师端 `/teacher/*`

- `TeacherDashboardPage`：教师统计、任务、动态。
- `TeacherStudentsPage`：学生列表与搜索。
- `TeacherChatPage`：教师聊天入口。
- `TeacherResourcesPage`：上传/删除/分享资源。
- `TeacherLearningProgressPage`：维护学生学习进度。
- `TeacherPsychologyPage`：心理评估管理。
- `TeacherAiMatchPage`：AI 匹配推荐。
- `TeacherMatchesPage`：匹配处理。

## 3. 家长端 `/parent/*`

- `ParentDashboardPage`：家长概览页。
- `ParentChildrenPage`：孩子绑定/编辑/解绑。
- `ParentChatPage`：家长与教师沟通。
- `ParentReportsPage`：学习报告查看。
- `ParentPsychologyPage`：心理状态查看。
- `ParentMatchesPage`：匹配确认。

## 4. 管理员端 `/admin/*`

- `AdminDashboardPage`：系统统计总览。
- `AdminUsersPage`：用户管理。
- `AdminChatMonitorPage`：聊天监控。
- `AdminContentPage`：内容资源管理。
- `AdminAIConfigPage`：AI 配置页面。
- `AdminSettingsPage`：系统设置。

## 5. 共用页面

- `LoginPage` / `RegisterPage` / `ForgotPasswordPage`
- `HomePage` / `AboutPage`
- `ChatWorkspacePage`（聊天核心工作区）
- `NotFoundPage`
