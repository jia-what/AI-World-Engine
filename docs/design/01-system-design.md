# 系统设计总览

> 文档状态：Draft  
> 产品阶段：毕业设计 V1  
> 产品依据：[software-requirements-specification.md](../product/software-requirements-specification.md)  
> 架构约束：AI World Engine Foundation v1.0  
> 非目标：数据库表、API 契约、微服务拓扑、部署编排  
> 最后更新：2026-07-21

---

## 1. 文档目的

本文档回答四个问题：

1. V1 系统整体如何组织？
2. 业务模块与工程模块边界在哪里？
3. 核心英语情景互动如何按 Propose / Commit 原则流转？
4. 第一版明确做什么、不做什么？

本文档是后续数据库设计、API 设计、仓库结构和编码的输入。当前只定义软件结构与职责，不规定表字段、接口路径或进程拆分数量。

---

## 2. System Design Overview

### 2.1 一句话架构

V1 采用前后端分离的 Web 系统：浏览器承载用户界面；后端承载业务能力与 World Runtime；外部大语言模型仅作为提案来源；数据库保存已确认的权威状态。

### 2.2 逻辑分层

用户给出的高层图示如下：

```text
用户
 ↓
Frontend
 ↓
Backend
 ↓
AI Service
 ↓
World Runtime
 ↓
Database
```

这张图表达的是主要参与方，但**不能按字面理解为严格串行调用顺序**。若 AI Service 位于 World Runtime 之上并直接写库，会违反 Foundation：

```text
AI proposes.
Runtime validates and commits.
Instance Truth is the lasting authority.
```

因此，V1 的实际控制流应为：

```text
用户
  │
  ▼
Frontend（展示与输入）
  │  HTTP / SSE
  ▼
Backend（业务入口 + 权限 + 编排）
  │
  ▼
World Runtime（校验与提交权威）
  │
  ├──► AI Service（仅生成 Proposal，不拥有状态）
  │
  └──► Persistence / Database（只写入已 Commit 的结果）
```

### 2.3 各层职责

| 层 | 职责 | 不负责 |
|----|------|--------|
| Frontend | 登录注册、情景浏览、互动输入、进度展示、反馈展示、管理端页面 | 直接调用大模型；自行判定世界事实；持有模型密钥 |
| Backend | 认证授权、业务用例编排、对外接口、调用 Runtime、管理端操作入口 | 把聊天记录当作权威世界；跳过校验直接落库 AI 结果 |
| AI Service | 理解用户英文输入；生成角色回应；提出候选状态变化；辅助学习反馈草稿 | 权限判定；最终状态提交；覆盖已保存进度 |
| World Runtime | 接收意图；组装上下文；校验提案；Commit / Reject；返回可展示结果 | 情景内容创作；前端渲染；长期记忆模型研究 |
| Database | 持久化用户、情景模板、实例、已提交状态、事件历史、反馈与日志 | 解释自然语言；决定故事走向 |

### 2.4 产品概念到工程概念的映射

| 产品 / SRS 概念 | Foundation 概念 | V1 工程落点 |
|-----------------|-----------------|-------------|
| 学习情景 | World Template | 情景内容与规则配置 |
| 情景实例 | World Instance | 学习者个人运行记录 |
| 情景状态 | World State / Instance Truth | Runtime 提交后的权威快照 + 事件历史 |
| 用户英文输入 | Player Intent | 互动回合输入 |
| AI 回复与候选变化 | Proposal | AI Service 输出 |
| 系统保存进度 | Commit | Runtime 校验通过后写入 Persistence |
| 学习反馈 | Scenario signal / Presentation 辅助信息 | 反馈模块生成与展示 |

### 2.5 V1 部署形态（原则，非拓扑）

V1 优先保证模块边界清晰，不要求一开始拆成多个可独立部署的微服务。

建议默认：

- Frontend 独立前端工程
- Backend 单体应用，内部按工程模块分包
- AI Service 作为 Backend 内可替换适配层，调用外部 LLM API
- World Runtime 作为 Backend 内核心领域模块
- Database 使用关系型数据库保存权威数据；缓存仅作辅助，不替代 Instance Truth

是否拆进程、是否引入网关与注册中心，留到后续 Service Design 再决定。本文件不把 Spring Cloud 全家桶当作架构必然结果。

### 2.6 端到端业务流转概览

```text
游客/学习者/管理员
        │
        ▼
   Frontend 页面
        │
        ▼
   Backend 业务入口
        │
        ├── 用户管理 / 情景管理 / 后台管理 ──► Database
        │
        └── 互动学习请求
                │
                ▼
          World Runtime
                │
                ├── 读取当前 Instance Truth
                ├── 调用 AI Service 获取 Proposal
                ├── Validate
                ├── Commit 或 Reject
                └── 返回 Presentation / Feedback
                        │
                        ▼
                   Frontend 展示
```

---

## 3. Module Boundary Design

模块分两层：

- **业务模块**：按用户可理解的业务能力划分，对应 SRS。
- **工程模块**：按实现边界划分，决定代码归属与依赖方向。

业务模块描述“系统能做什么”；工程模块描述“这些能力落在哪一层实现”。

### 3.1 业务模块

#### 3.1.1 用户管理

**负责**

- 注册、登录、登出
- 身份凭证校验
- 个人资料查看与有限修改
- 学习者与管理员角色区分
- 账号启用 / 停用后的访问控制

**不负责**

- 情景内容配置
- 互动回合处理
- 学习反馈生成

#### 3.1.2 情景管理

**负责**

- 已发布情景的列表、详情、筛选
- 情景背景、角色、沟通目标、难度展示
- 管理员创建、编辑、发布、停用情景
- 情景版本与必要配置完整性检查

**不负责**

- 为某个学习者运行情景
- 保存个人进度
- 直接调用 AI 生成剧情

说明：产品术语中的“学习情景”对应 Foundation 的 Template；运行中的个人记录属于进度管理。

#### 3.1.3 互动学习

**负责**

- 接收学习者英文文本意图
- 组织一次互动回合
- 请求 AI 生成提案
- 把提案交给 Runtime 校验与提交
- 向界面返回本回合展示结果

**不负责**

- 用户认证本身
- 情景模板长期编辑
- 把未校验 AI 文本直接写成权威状态
- 完整课程体系或口语评分

#### 3.1.4 学习反馈

**负责**

- 情景完成后的学习总结
- 语法、词汇、表达自然度、语境适切性等文本建议
- 原始表达与建议表达对照
- 反馈辅助性质声明
- 用户对反馈质量的简单标记

**不负责**

- 发音评分
- 正式考试成绩或教师认证结论
- 在 AI 失败时回滚已成功提交的情景结果

#### 3.1.5 进度管理

**负责**

- 创建情景实例
- 维护进行中 / 已暂停 / 已完成 / 已放弃
- 保存已确认状态与任务进度
- 暂停、恢复、放弃
- 学习记录列表与历史查看

**不负责**

- 生成角色对白
- 决定 AI 提案内容
- 修改其他用户的实例

#### 3.1.6 后台管理

**负责**

- 用户查询与启停
- 情景内容管理入口
- AI 调用成功 / 失败概况查看
- 反馈问题标记查看
- 必要的系统运行信息查看

**不负责**

- 替学习者完成情景
- 在页面中展示完整模型密钥
- 重新定义 Runtime 提交规则

### 3.2 工程模块

#### 3.2.1 frontend

**负责**

- 学习者端与管理员端页面
- 表单校验、路由、状态展示
- 通过 HTTP 发起业务请求
- 通过 SSE 展示互动处理中与最终结果

**不负责**

- 保存权威情景状态
- 持有 LLM API Key
- 执行 Propose / Commit 决策

#### 3.2.2 backend

**负责**

- 对外业务入口
- 认证中间层与权限校验
- 编排用户、情景、进度、反馈、后台用例
- 将互动请求交给 runtime
- 统一错误返回与日志关联标识

**不负责**

- 前端页面布局
- 把外部模型原始输出无条件写入数据库

#### 3.2.3 ai-service

**负责**

- 封装对外部大语言模型的调用
- 按约定格式产出 Proposal：
  - 面向用户的叙事 / 角色回应
  - 候选状态变化
  - 可选的反馈草稿
- 处理超时、调用失败、输出解析失败并向 runtime 报告

**不负责**

- 判断用户是否有权操作该实例
- 最终接受或拒绝状态变化
- 修改 Database 中的权威记录

#### 3.2.4 runtime

**负责**

- 实现 World Runtime 与 State Transition Pipeline 的工程形态
- Gate：实例是否可互动、权限是否成立、是否重复提交
- Assemble Context：读取当前 Instance Truth、情景规则、必要历史
- Obtain Proposal：调用 ai-service
- Extract / Validate / Decide / Commit
- Bind Presentation：只绑定已提交或明确拒绝后的可展示结果
- Close Turn：清理未提交临时数据

**不负责**

- 情景模板可视化编辑
- 前端 SSE 连接管理细节（可由 backend 适配）
- 独立决定产品学习目标文案

#### 3.2.5 persistence

**负责**

- 用户、情景模板、实例、已提交状态、事件历史、反馈、日志的读写
- 保证一次成功回合的状态与事件一致写入
- 支持按最近一次成功提交恢复

**不负责**

- 自然语言理解
- 业务权限策略制定
- 把未提交 Proposal 提升为事实

### 3.3 业务模块与工程模块对照

| 业务模块 | 主要落点 |
|----------|----------|
| 用户管理 | backend + frontend + persistence |
| 情景管理 | backend + frontend + persistence |
| 互动学习 | frontend + backend + runtime + ai-service + persistence |
| 学习反馈 | backend + ai-service（草稿）+ runtime/backend（落库边界）+ frontend + persistence |
| 进度管理 | backend + runtime + persistence + frontend |
| 后台管理 | frontend + backend + persistence |

### 3.4 依赖方向

允许的依赖方向：

```text
frontend → backend
backend → runtime
backend → persistence
runtime → ai-service
runtime → persistence
```

禁止的依赖方向：

```text
ai-service → persistence（直接写权威状态）
frontend → ai-service（绕过 backend / runtime）
persistence → runtime / ai-service
```

原则：

> 只有 runtime 有权把提案变成权威状态。  
> ai-service 可以失败，但不能“失败却已改库”。

---

## 4. Core Interaction Flow Design

### 4.1 设计目标

把 SRS 的核心学习流程落实为受 Runtime 治理的互动回合，并明确：

```text
AI = Proposal Provider
System（Runtime）= Validate + Commit Authority
```

### 4.2 主流程

```text
用户进入英语情景
        │
        ▼
创建或恢复学习实例
        │
        ▼
用户输入英文行动 / 对话
        │
        ▼
Backend 接收 Intent，交给 World Runtime
        │
        ▼
Runtime 组装上下文
（情景规则 + 当前状态 + 必要历史 + 本次输入）
        │
        ▼
AI Service 生成 Proposal
（角色回复建议 + 候选状态变化 + 可选反馈草稿）
        │
        ▼
Runtime 提取候选状态变化
        │
        ▼
规则校验
        │
        ├── 不通过 ──► 保留原状态，返回错误或澄清展示
        │
        └── 通过
                │
                ▼
           Commit 状态
           （更新 Instance Truth：状态快照 + 事件历史）
                │
                ▼
           绑定本回合展示结果
                │
                ▼
           如达到完成条件，触发生成学习反馈
                │
                ▼
           保存进度，返回 Frontend
```

### 4.3 与 Foundation Pipeline 的对应

| Foundation Pipeline | V1 工程动作 |
|---------------------|-------------|
| 0 Gate | 校验登录、实例归属、实例处于进行中、输入合法、防重复提交 |
| 1 Admit Intent | 接受英文文本意图，创建回合标识 |
| 2 Assemble Context | 读取情景规则、当前状态、近期已提交历史 |
| 3 Obtain Proposal | 调用 ai-service |
| 4 Extract Candidate Effects | 从 Proposal 中分离“展示文本”与“候选状态变化” |
| 5 Validate Effects | 检查格式、字段范围、情景约束、任务合法性 |
| 6 Decide Commit Set | 接受全部、接受部分或全部拒绝 |
| 7 Commit Instance Truth | 持久化新状态与事件；失败则整回合不提交 |
| 8 Bind Presentation | 只返回已提交结果或明确拒绝信息 |
| 9 Close Turn | 丢弃未提交临时提案，结束本回合 |

### 4.4 创建 / 恢复实例

**创建**

1. 学习者选择已发布情景。
2. 系统复制创建时的情景版本，生成独立实例。
3. 写入初始状态与开场展示。
4. 实例进入进行中。

**恢复**

1. 学习者打开未完成实例。
2. 系统只从最近一次成功 Commit 恢复。
3. 不使用未提交 AI 草稿、前端本地缓存或中断前的半成品提案作为权威来源。

### 4.5 成功回合与失败回合

**成功回合**

- Proposal 通过校验
- 状态与事件一起提交
- Frontend 收到最终展示
- 进度可被再次恢复

**失败回合**

以下任一情况均不得修改最近一次成功状态：

- AI 调用超时或不可用
- 输出无法解析
- 候选状态变化不合法
- 校验拒绝

系统应返回可理解错误，并允许在条件允许时重试；重试不得造成重复 Commit。

### 4.6 学习反馈在流程中的位置

学习反馈不是每一次短回复都必须完整生成。

V1 约定：

- 回合内：AI 可以附带轻量表达提示，但仍属 Proposal / Presentation 辅助信息
- 情景完成后：系统生成正式学习总结并保存
- 反馈生成失败：不影响已经 Commit 的任务结果与进度

### 4.7 暂停、放弃、完成

| 操作 | 是否走故事提案 | 权威写入方 |
|------|----------------|------------|
| 暂停 | 否 | Runtime / 进度管理写入生命周期状态 |
| 恢复 | 否 | 读取最近一次 Commit |
| 放弃 | 否 | Runtime / 进度管理确认后写入 |
| 完成 | 可由状态条件触发 | 以已提交状态判断，不由 AI 口头宣布单独生效 |

AI 可以说“看起来任务完成了”，但完成与否以已提交状态和情景完成条件为准。

---

## 5. V1 Implementation Boundary

### 5.1 第一版要做

1. 学习者注册登录与权限隔离
2. 有限数量的英语学习情景配置与发布
3. 创建、暂停、恢复、放弃、完成情景实例
4. 文本英文多轮互动
5. AI Proposal + Runtime Validate/Commit
6. 任务进度与情景状态保存
7. 情景完成后的文本学习反馈
8. 学习记录查看
9. 管理员用户管理与情景管理
10. AI 调用成功/失败的基础可观测信息
11. 一条可演示的端到端主路径

### 5.2 第一版明确不做

1. 语音输入、语音输出、发音评分
2. 多人在线、实时社交、派对模式
3. 通用世界创作平台与开放插件市场
4. 无限动态世界 / 大型开放世界生成
5. 完整英语课程、题库、考试系统
6. 装备、战斗、经济、大型技能树等复杂 RPG
7. 把 AI 设为最终状态权威
8. 以聊天原始日志替代 Instance Truth
9. 数据库级分库分表、复杂搜索引擎
10. Kubernetes、多活容灾、完整可观测平台
11. 为“以后可能用到”而提前拆一堆微服务

### 5.3 范围控制规则

后续设计或实现若提出新能力，先问三个问题：

1. 是否直接服务于“选择情景 → 多轮文本互动 → 保存进度 → 查看反馈”？
2. 是否可以在不修改 Foundation 语义的前提下实现？
3. 是否会显著增加单人毕设按时交付风险？

若第 1 问为否，或第 3 问为是，默认推迟到 V1 之后。

### 5.4 本阶段后续设计顺序

本文件确认后，建议按以下顺序继续，仍然先设计后编码：

1. 仓库与工程结构
2. 数据库设计
3. API 设计
4. 垂直切片（端到端最小可运行路径）
5. 编码实现

---

## 6. 待确认问题

请在进入下一设计文档前确认：

1. 是否同意将 AI Service 与 World Runtime 放在 Backend 进程内的模块边界中，而不是现在就拆独立服务？
2. 是否同意核心控制流采用“Runtime 调用 AI，而不是 AI 调用 Runtime / 直接写库”？
3. 是否同意 V1 先完成单情景、单用户文本主路径，管理端只做支撑配置？
4. 本文对业务模块与工程模块的划分是否足够进入仓库结构与数据库设计？

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-21 | 创建 Draft：系统总览、模块边界、核心互动流、V1 实现边界 |
