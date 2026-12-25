# 仓库结构设计

> 文档状态：Draft  
> 产品阶段：毕业设计 V1  
> 依赖：  
> - [01-system-design.md](./01-system-design.md)（已审阅通过）  
> - [03-database-schema-design.md](./03-database-schema-design.md)（已审阅通过）  
> 非目标：API 契约、建表 SQL、Spring Boot 初始化、前后端业务代码  
> 最后更新：2026-07-21

---

## 1. 文档目的

把已确定的工程模块落实为可落地的仓库目录与后端分层，保证后续编码时：

```text
Controller
    ↓
Application Service
    ↓
World Runtime
    ↓
AI Proposal Provider
```

而不是：

```text
Controller → AI Service → 直接改库
```

本文件只定义结构与依赖方向，不初始化项目，不写接口细节。

---

## 2. 仓库总览（V1）

V1 采用 **单仓库、模块化单体后端 + 独立前端**。

```text
AI-World-Engine/
├── README.md
├── PROJECT_CONSTITUTION.md
├── docs/                          # 已有：architecture / product / design ...
├── frontend/                      # Vue3 学习者端 + 管理端
├── backend/                       # Spring Boot 模块化单体
├── deploy/                        # 后续：Docker / Nginx 草稿（本阶段可空）
└── scripts/                       # 后续：本地启动辅助（本阶段可空）
```

说明：

- 不在 V1 拆 `user-service` / `ai-service` 等多仓库或多进程微服务。
- `runtime` 与 `ai` 是 **backend 内包**，不是独立可部署服务。
- 宪法中的 Gateway / Nacos 等可作为后续选项；本仓库结构不要求现在引入。

---

## 3. 前端目录（概要）

前端只负责展示与请求，不拥有权威状态。

```text
frontend/
├── package.json
├── vite.config.*
├── index.html
├── public/
└── src/
    ├── main.ts
    ├── App.vue
    ├── router/
    ├── stores/                 # Pinia：会话与页面状态，非 Instance Truth
    ├── api/                    # 调用 backend，不含模型密钥
    ├── views/
    │   ├── auth/
    │   ├── learner/            # 情景列表、互动页、记录、反馈
    │   └── admin/              # 用户与情景管理
    ├── components/
    └── styles/
```

规则：

- `stores` 可缓存展示数据，恢复进度必须以 backend 返回的权威状态为准。
- 禁止前端直接调用 LLM API。

---

## 4. 后端总结构

后端按 **业务包 + 分层职责** 组织。

```text
backend/
├── pom.xml
└── src/main/java/com/aiworldengine/
    ├── AiWorldEngineApplication.java
    ├── modules/
    │   ├── user/                 # 用户管理
    │   ├── scenario/             # 情景管理
    │   ├── instance/             # 进度 / 实例生命周期
    │   ├── interaction/          # 互动学习入口（用例编排）
    │   ├── feedback/             # 学习反馈
    │   ├── runtime/              # World Runtime + Pipeline
    │   └── ai/                   # AI Proposal Provider 适配
    ├── shared/                   # 跨模块通用能力
    │   ├── security/             # JWT、鉴权注解等
    │   ├── error/                # 统一错误模型
    │   ├── web/                  # 通用 Web 配置（含 SSE 辅助）
    │   └── persistence/          # 数据源等基础设施配置
    └── infrastructure/           # 可选：跨模块技术适配集中区
        └── ...                   # 若实现时更倾向集中放置也可，但端口仍归 domain
```

每个业务包内部统一四层：

```text
modules/<name>/
├── api/                 # Controller、请求/响应 DTO（接口层）
├── application/         # 应用服务 / 用例（Application）
├── domain/              # 领域模型、领域服务、端口接口（Domain）
└── infrastructure/      # Repository 实现、外部适配（Infrastructure）
```

`runtime` 与 `ai` 同样遵守该分层，但对外暴露的是领域能力，而不是 CRUD Controller 堆砌。

---

## 5. 分层职责

### 5.1 api（接口层）

**负责**

- HTTP / SSE 入口
- 参数校验与鉴权注解
- DTO 与应用层命令/查询对象转换
- 把结果写成 HTTP 响应

**不负责**

- 调用 LLM
- 直接操作 MyBatis Mapper 改权威状态
- 实现 Propose / Validate / Commit

### 5.2 application（应用层）

**负责**

- 一个用例一条应用服务方法（创建实例、提交互动、暂停、生成反馈等）
- 事务边界声明（尤其成功 Commit）
- 权限与资源归属的用例级检查
- 编排 domain 服务：尤其把互动请求交给 `runtime`

**不负责**

- 情景规则细节的随意散落实现
- 拼装底层 SQL
- 在应用层直接“调 AI 后 update 状态表”

### 5.3 domain（领域层）

**负责**

- 领域模型与不变量（实例生命周期、state_version、完成条件等）
- **World Runtime / State Transition Pipeline**
- 端口（Port）定义：Repository 接口、ProposalProvider 接口
- Validate / Decide Commit 的纯领域规则

**不负责**

- Spring Web 注解
- LangChain4j / HTTP 客户端细节
- 表映射注解驱动的持久化细节（可依赖端口）

### 5.4 infrastructure（基础设施层）

**负责**

- Repository 接口的 MyBatis / JPA 实现
- LLM 客户端实现 `ProposalProvider`
- 时钟、ID 生成、外部配置读取等技术细节

**不负责**

- 决定是否 Commit
- 改写领域不变量含义

---

## 6. 各业务包职责

| 包 | 对应业务模块 | 主要职责 | 不负责 |
|----|--------------|----------|--------|
| `user` | 用户管理 | 注册登录、角色、启停 | 互动推进 |
| `scenario` | 情景管理 | 情景与版本、发布 | 运行实例状态 |
| `instance` | 进度管理 | 创建/暂停/恢复/放弃、记录查询 | 生成 AI 对白 |
| `interaction` | 互动学习 | 接收英文输入、开启回合用例、返回展示 | 自己 Validate+Commit（交给 runtime） |
| `feedback` | 学习反馈 | 完成后总结、质量标记 | 回滚已提交世界状态 |
| `runtime` | （工程核心） | Pipeline、校验、Commit 编排 | 情景后台编辑 UI |
| `ai` | （工程核心） | Proposal 生成与解析失败处理 | 写 `instance_states` |

`shared` 只放真正跨模块通用物，避免变成第二业务层。

---

## 7. Runtime 在代码中的位置

### 7.1 正确调用链

```text
interaction.api.InteractionController
        ↓
interaction.application.InteractionApplicationService
        ↓
runtime.domain.WorldRuntime  (或 RuntimePipeline)
        ↓
   1) 读取 Instance Truth（通过 Repository Port）
   2) 调用 ai 的 ProposalProvider Port
   3) Validate / Decide
   4) Commit（同一事务写 state + event + turn）
        ↓
返回 Presentation 给 application → api → frontend
```

### 7.2 禁止调用链

```text
Controller
  → AiClient.chat()
  → InstanceStateMapper.update(...)   ❌
```

```text
AiService
  → 直接依赖 persistence 改权威表   ❌
```

### 7.3 runtime 包建议结构

```text
modules/runtime/
├── application/                 # 如需：供其他模块调用的 Runtime Facade
│   └── WorldRuntimeFacade.java
├── domain/
│   ├── WorldRuntime.java        # 入口
│   ├── pipeline/                # Gate → ... → CloseTurn
│   ├── model/                   # Proposal、Effect、CommitResult 等
│   └── port/
│       ├── InstanceTruthRepository.java
│       ├── TurnRepository.java
│       └── ProposalProvider.java
└── infrastructure/
    └── persistence/             # 实现 truth/turn 仓储（或复用 instance 包实现）
```

说明：

- `ProposalProvider` 端口定义在 `runtime.domain.port`
- `ai` 模块提供实现类，由配置注入
- Runtime **依赖端口，不依赖 ai 实现类**

### 7.4 ai 包建议结构

```text
modules/ai/
├── domain/                      # 可选：Proposal DTO 的防腐映射辅助
├── application/                 # 一般不需要独立用例
└── infrastructure/
    ├── LlmProposalProvider.java # implements ProposalProvider
    ├── prompt/                  # 提示组装（非权威）
    └── parser/                  # 输出解析；失败向上抛/返回失败结果
```

规则：

- `LlmProposalProvider` 只返回 Proposal 或失败原因
- 不注入可以更新 `instance_states` 的写仓储
- 可以读“上下文快照”的只读对象（由 Runtime 传入），避免 AI 层自己再查库拼真相

---

## 8. Repository 接口放哪里

### 8.1 原则

```text
接口（Port）定义在 domain
实现（Adapter）放在 infrastructure
```

### 8.2 V1 推荐端口

| 端口 | 定义位置 | 实现位置 | 用途 |
|------|----------|----------|------|
| `UserRepository` | `user.domain.port` | `user.infrastructure` | 用户读写 |
| `ScenarioRepository` / `ScenarioVersionRepository` | `scenario.domain.port` | `scenario.infrastructure` | 情景与版本 |
| `LearningInstanceRepository` | `instance.domain.port` | `instance.infrastructure` | 实例生命周期 |
| `InstanceTruthRepository` | `runtime.domain.port` | `runtime` 或 `instance` 的 infrastructure | 快照+事件的权威读写 |
| `TurnRepository` | `runtime.domain.port` 或 `interaction.domain.port` | 对应 infrastructure | 回合与幂等 |
| `FeedbackRepository` | `feedback.domain.port` | `feedback.infrastructure` | 反馈 |
| `AiCallLogRepository` | `ai.domain.port` 或 `runtime` | infrastructure | 辅助日志 |
| `ProposalProvider` | `runtime.domain.port` | `ai.infrastructure` | AI 提案 |

### 8.3 Commit 写入口

成功互动的权威写入应集中在：

```text
InstanceTruthRepository.saveCommit(CommitBundle)
```

或 Runtime 内明确的单一领域服务方法，保证一次调用写入：

- `instance_states`
- `committed_events`
- `interaction_turns`（成功态）

避免 application 里手写三次 update 却漏事务。

---

## 9. 模块依赖规则

### 9.1 允许

```text
api → application → domain
infrastructure → domain（实现端口）
interaction.application → runtime（Facade / domain service）
runtime.domain → ProposalProvider（端口）
runtime.domain → InstanceTruthRepository（端口）
user → shared
```

### 9.2 禁止

```text
domain → infrastructure
domain → api
ai.infrastructure → instance_states 写仓储
api → infrastructure（绕过 application）
frontend → ai 实现细节
modules/* → 另一模块的 infrastructure 实现类（只可通过 application/domain 公共门面）
```

### 9.3 依赖方向总图

```text
frontend
   ↓ HTTP/SSE
modules/*.api
   ↓
modules/*.application
   ↓
modules/runtime.domain
   ├──► ports: ProposalProvider      ◄── modules/ai.infrastructure
   └──► ports: Truth/Turn Repository ◄── modules/*/infrastructure
                                              ↓
                                           MySQL
```

---

## 10. 业务表的包归属

| 表 | 主属包 |
|----|--------|
| `users` | `user` |
| `scenarios` / `scenario_versions` | `scenario` |
| `learning_instances` | `instance` |
| `instance_states` / `committed_events` | `runtime`（读写）+ `instance`（查询协助） |
| `interaction_turns` | `interaction` / `runtime` |
| `learning_feedbacks` | `feedback` |
| `ai_call_logs` | `ai` |
| `sentence_corrections` | `correction` |

若实现时把 Mapper XML 集中放在 `resources/mapper/`，仍按上表分包管理，避免单文件大杂烩。

---

## 11. 后续编码顺序（仍不在本阶段执行）

仓库结构确认后：

```text
Repository Structure（本文件）
        ↓
API Design
        ↓
Backend Skeleton（空壳分包 + 依赖约束）
        ↓
Frontend Skeleton
        ↓
Vertical Slice（登录→创建实例→一轮 Commit→恢复）
```

Vertical Slice 之前仍不批量堆 CRUD。

---

## 12. 待确认问题

1. 是否同意 V1 单仓库：`frontend/` + `backend/` 模块化单体，不拆微服务工程？
2. 是否同意每个业务包固定 `api / application / domain / infrastructure` 四层？
3. 是否同意 `ProposalProvider` 端口定义在 `runtime.domain`，由 `ai.infrastructure` 实现？
4. 是否同意权威 Commit 只通过 Runtime + Truth 仓储入口，禁止 AI / Controller 直接改 `instance_states`？

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-21 | 创建 Draft：仓库总览、后端分层、Runtime/AI 位置、依赖规则 |
