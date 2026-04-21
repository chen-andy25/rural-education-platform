# 目录结构改造提案

本文对比当前仓库结构与建议目标结构，方便后续继续做架构治理、职责下沉和前后端契约收口。

## 当前结构摘要

```text
rural-education-platform/
├─ backend/
│  ├─ src/main/java/com/example/rural_education_platform/
│  │  ├─ assembler/
│  │  ├─ config/
│  │  ├─ controller/
│  │  ├─ dto/
│  │  ├─ entity/
│  │  ├─ exception/
│  │  ├─ filter/
│  │  ├─ mapper/
│  │  ├─ pojo/
│  │  ├─ service/
│  │  ├─ util/
│  │  └─ vo/
│  └─ src/test/
├─ client/
│  └─ src/
│     ├─ api/
│     ├─ components/
│     ├─ config/
│     ├─ hooks/
│     ├─ pages/
│     ├─ realtime/
│     ├─ store/
│     ├─ styles/
│     └─ utils/
├─ database/
└─ docs/
```

## 当前问题

- 后端以技术分层为主，角色域逻辑散落在 `controller/service/vo/dto` 多处，按业务追链路时跳转成本高。
- 前端 `pages` 目录按角色堆叠，但页面状态、接口契约、实时能力和复用逻辑没有完全按领域聚合。
- 测试仍以单个集成测试文件为主，难以承载认证、匹配、聊天、资源等子域回归。

## 建议目标结构

```text
rural-education-platform/
├─ backend/
│  ├─ src/main/java/com/example/rural_education_platform/
│  │  ├─ common/
│  │  │  ├─ config/
│  │  │  ├─ exception/
│  │  │  ├─ security/
│  │  │  ├─ support/
│  │  │  └─ web/
│  │  ├─ modules/
│  │  │  ├─ auth/
│  │  │  │  ├─ controller/
│  │  │  │  ├─ dto/
│  │  │  │  ├─ service/
│  │  │  │  └─ vo/
│  │  │  ├─ match/
│  │  │  ├─ chat/
│  │  │  ├─ resource/
│  │  │  ├─ assessment/
│  │  │  ├─ dashboard/
│  │  │  ├─ settings/
│  │  │  └─ user/
│  │  └─ shared/
│  │     ├─ assembler/
│  │     ├─ mapper/
│  │     └─ entity/
│  └─ src/test/java/com/example/rural_education_platform/
│     ├─ auth/
│     ├─ chat/
│     ├─ match/
│     ├─ resource/
│     └─ support/
├─ client/
│  └─ src/
│     ├─ app/
│     ├─ features/
│     │  ├─ auth/
│     │  ├─ match/
│     │  ├─ chat/
│     │  ├─ resource/
│     │  ├─ dashboard/
│     │  └─ settings/
│     ├─ entities/
│     ├─ shared/
│     │  ├─ api/
│     │  ├─ components/
│     │  ├─ hooks/
│     │  ├─ realtime/
│     │  ├─ store/
│     │  └─ utils/
│     └─ pages/
├─ database/
│  ├─ migrations/
│  ├─ schema.sql
│  └─ seed.sql
└─ docs/
```

## 迁移建议

- 第一步先抽 `common/support` 与 `modules/*` 包壳，旧类就地迁移，不在同一批次里同时改命名和逻辑。
- 第二步按业务域拆测试目录，让认证、匹配、聊天和资源链路分别拥有自己的集成测试入口。
- 第三步让前端 `features/chat`、`features/match` 承接页面 hook、接口转换和状态管理，`pages` 只保留路由装配层。
