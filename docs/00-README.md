# 文档总索引

`docs/` 现在分成两层：

- 核心运行文档：面向开发、联调、排障
- 补充分析文档：面向整理、汇报、后续治理

## 1. 核心运行文档

- `01-overview-and-architecture.md`：仓库主线、技术栈、认证与实时通信总览
- `02-frontend-role-pages.md`：前端角色页面、共享页面与路由入口
- `03-backend-modules.md`：后端配置、控制器、服务、装配器与测试结构
- `04-request-chains.md`：认证、匹配、聊天、资源、心理支持等主链路
- `05-file-index.md`：高频目录与关键文件索引
- `06-local-deployment.md`：本地数据库初始化、前后端启动与验证
- `07-role-accounts.md`：种子账号清单

## 2. 补充分析文档

- `08-directory-structure-proposal.md`：基于当前代码的项目分析与整理建议
- `09-role-architecture.md`：按角色快速梳理页面、接口和核心数据
- `10-frontend-backend-design.md`：前端与后端项目设计说明

## 3. 建议阅读顺序

### 首次接手

1. `06-local-deployment.md`
2. `01-overview-and-architecture.md`
3. `04-request-chains.md`
4. `02-frontend-role-pages.md`
5. `03-backend-modules.md`
6. `05-file-index.md`

### 联调排障

1. `04-request-chains.md`
2. `03-backend-modules.md`
3. `05-file-index.md`
4. `07-role-accounts.md`

### 汇报或整理项目

1. `01-overview-and-architecture.md`
2. `08-directory-structure-proposal.md`
3. `09-role-architecture.md`
4. `10-frontend-backend-design.md`

## 4. 维护约定

- 接口路径、请求方式或角色权限变动时：更新 `04-request-chains.md`
- 页面入口、页面职责或共享组件结构变动时：更新 `02-frontend-role-pages.md`
- 目录、核心模块或关键文件落点变动时：更新 `03-backend-modules.md` 与 `05-file-index.md`
- 部署、环境变量或数据库初始化方式变动时：更新 `06-local-deployment.md`
- 进行仓库整理后：同步回写 `08-directory-structure-proposal.md`
