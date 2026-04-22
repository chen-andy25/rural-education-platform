# 文档总索引

本文档用于说明各专题文档的内容边界与建议阅读顺序。

## 1. 目录结构

- `01-overview-and-architecture.md`：项目概览与系统架构
- `02-frontend-role-pages.md`：前端四角色页面说明
- `03-backend-modules.md`：后端模块职责说明
- `04-request-chains.md`：主要请求链路摘要
- `05-file-index.md`：文件级索引
- `06-local-deployment.md`：本地部署与验证指南
- `07-role-accounts.md`：测试账号说明
- `08-directory-structure-proposal.md`：目录结构改造提案
- `09-role-architecture.md`：按角色梳理的项目结构与请求链路（分工汇报用）

## 2. 建议阅读顺序

### 首次接手

1. `06-local-deployment.md`
2. `01-overview-and-architecture.md`
3. `02-frontend-role-pages.md`
4. `03-backend-modules.md`
5. `04-request-chains.md`
6. `05-file-index.md`

### 联调排障

1. `04-request-chains.md`
2. `03-backend-modules.md`
3. `05-file-index.md`

### 功能扩展

1. `02-frontend-role-pages.md`
2. `03-backend-modules.md`
3. `04-request-chains.md`
4. `05-file-index.md`

## 3. 维护约定

- 新增业务接口时：
  - 更新 `04-request-chains.md`
  - 如涉及角色页面变动，更新 `02-frontend-role-pages.md`
- 新增核心模块或目录时：
  - 更新 `03-backend-modules.md` 或 `05-file-index.md`
- 部署步骤变更时：
  - 更新 `06-local-deployment.md`
