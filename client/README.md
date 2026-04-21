# Client — 乡村助学平台前端

基于 **React 19 + Vite** 的单页应用，使用 Ant Design 组件库，Zustand 管理状态，SockJS/STOMP 实现实时通信。

## 技术栈

| 技术 | 用途 |
|------|------|
| React 19 | UI 框架 |
| Vite 5 | 构建与开发服务器 |
| Ant Design 5 | UI 组件库 |
| React Router 7 | 路由 |
| Zustand | 全局状态管理 |
| Axios | HTTP 请求 |
| SockJS + STOMP | 实时通信 |
| dayjs | 日期处理 |

## 目录结构

```text
src/
├── api/            # Axios 实例、JWT 注入、401 自动 refresh
├── components/     # 可复用组件
│   ├── RoleShell/  # 角色布局壳（侧边栏 + 内容区）
│   ├── common/     # 通用 UI 原子组件与模式组件
│   └── theme/      # Ant Design 主题桥接
├── config/         # 角色导航、主题、UI 常量
├── hooks/          # 请求 hook、聊天实时 hook
├── layouts/        # 根布局、公开页布局、认证布局、角色布局
├── pages/          # 按角色组织的业务页面
│   ├── admin/      # 管理员（用户管理、内容管理、AI 配置等）
│   ├── auth/       # 登录、注册、忘记密码
│   ├── parent/     # 家长（孩子管理、聊天、报告等）
│   ├── public/     # 首页、关于页
│   ├── shared/     # 跨角色共享（聊天工作区、404）
│   ├── student/    # 学生（匹配、资源、AI 助手等）
│   └── teacher/    # 教师（学生管理、资源、心理辅导等）
├── realtime/       # SockJS/STOMP 客户端封装
├── router/         # 路由定义、认证守卫
├── store/          # Zustand 用户状态
├── styles/         # 全局 CSS、设计令牌、主题桥接
└── utils/          # 内容审核等工具函数
```

## 设计系统

采用 **Organic / Natural** 设计风格，详见根目录 [`uip.md`](/D:/rural-education-platform/uip.md)。

核心设计令牌定义在 `src/styles/variables.css`，通过 `src/styles/themeBridge.js` 桥接到 Ant Design 主题系统。

## 常用命令

```powershell
# 安装依赖
npm install

# 启动开发服务器（http://localhost:5173）
npm run dev

# 构建生产版本
npm run build

# 代码检查
npm run lint
```

## 开发代理

Vite 开发服务器已配置代理，无需额外设置：

| 路径 | 目标 |
|------|------|
| `/api` | `http://localhost:3002` |
| `/ws` | `http://localhost:3002`（WebSocket） |
| `/uploads` | `http://localhost:3002` |

## 更多信息

- 启动指南：[根目录 README](/D:/rural-education-platform/README.md)
- 页面说明：[docs/02-frontend-role-pages.md](/D:/rural-education-platform/docs/02-frontend-role-pages.md)
- 部署指南：[docs/06-local-deployment.md](/D:/rural-education-platform/docs/06-local-deployment.md)
