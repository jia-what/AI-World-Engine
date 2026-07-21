# 设计阶段一致性审查

> 文档状态：Accepted（审查结论）  
> 审查日期：2026-07-21  
> 范围：Foundation → Positioning → SRS → System / Database / Schema / Repository Design  
> 结论：**无阻塞问题，可进入核心流程 API Design**

---

## 1. 总评

当前设计链路一致，没有出现“数据库倒逼业务”或“AI 直接改权威状态”的结构性错误。

```text
Foundation Architecture（Accepted）
        ↓
Product Positioning（Accepted）
        ↓
SRS（导师已确认）
        ↓
System Design（通过）
        ↓
Database + Schema（通过）
        ↓
Repository Structure（通过）
        ↓
API Design（可开始，仅核心流程）
```

V1 主闭环可被现有设计支撑：

```text
注册登录 → 选情景 → 创建实例 → 多轮文本互动
→ AI Proposal → Runtime Validate/Commit → 反馈与进度 → 恢复
```

---

## 2. SRS 业务流程 vs System Design

| SRS 流程 | System Design 支撑 | 结论 |
|----------|--------------------|------|
| 注册登录 / 浏览情景 | Frontend + Backend user/scenario | 通过 |
| 创建实例与初始状态 | instance + runtime 初始化 Commit | 通过 |
| 提交英文行动 → AI → 校验 → 提交 | interaction → runtime → ai → persistence | 通过 |
| 失败保留上一状态 | 失败不改 `instance_states` / `committed_events` | 通过 |
| 暂停与恢复 | 生命周期字段 + 读权威快照 | 通过 |
| 完成后学习反馈 | feedback 后置，失败不回滚世界状态 | 通过 |
| SSE 返回处理状态 | Frontend SSE + Backend 推送适配 | 通过（实现时可选先同步后 SSE） |

**非阻塞说明：** SRS 含后台管理 Must 项。编码第一刀可先用预置/种子情景数据支撑学习者主流程；管理端 API 与页面后补，不阻塞垂直切片。

---

## 3. Database Schema 支撑检查

| 能力 | 落点 | 结论 |
|------|------|------|
| Instance Truth | `instance_states` + `committed_events` | 通过 |
| World State Snapshot | `instance_states`（1:1 + `state_version`） | 通过 |
| Committed Event History | `committed_events` | 通过 |
| Commit 一致性 | 同事务更新 state + event + turn | 通过 |
| 失败隔离 | 只写 turn failed / ai_call_logs | 通过 |
| 情景版本锁定 | `learning_instances.scenario_version_id` | 通过 |
| 学习反馈 | `learning_feedbacks` | 通过 |
| 恢复不靠聊天/AI 原文 | 恢复读快照，不用辅助日志作真相 | 通过 |

未发现需要推翻的表结构问题。

---

## 4. Repository Structure vs Foundation

| Foundation 约束 | 仓库设计 | 结论 |
|-----------------|----------|------|
| AI = Proposal Provider | `ProposalProvider` 端口在 runtime；ai 只实现 | 通过 |
| Runtime = Validate + Commit | `modules/runtime` 为提交权威 | 通过 |
| Controller 不直接改状态 | api → application → runtime → truth repo | 通过 |
| AI 不写权威库 | 禁止 ai → instance_states 写仓储 | 通过 |
| 模块化单体 | `frontend/` + `backend/`，不强制微服务 | 通过 |

依赖方向与 System Design 一致。

---

## 5. 过度设计与风险

### 5.1 不过度、应保留

- Instance Truth 双面（快照 + 事件）：产品差异点，答辩可讲清
- ScenarioVersion：防止改模板污染旧进度
- Runtime / AI 分包：防止“调模型直接 update”

### 5.2 需控制、但不阻塞

| 风险 | 说明 | 建议 |
|------|------|------|
| 宪法中的 Spring Cloud 全家桶 | 与“V1 单体”易冲突 | 编码阶段默认单体；Gateway/Nacos 不进第一刀 |
| 每包四层 | 对毕设略重 | 保留分层规则，空壳可以薄，禁止为分层而造空类爆炸 |
| 每回合 SSE | 实现复杂度高于同步 API | API 先定义同步主契约，SSE 作增强或同路径可选 |
| `facts_json` 校验 | 规则过泛会难实现 | V1 每个情景只约定少量可校验键 |
| 管理端同期开发 | 分散精力 | 垂直切片先种子情景；管理 API 后置 |

### 5.3 可删减（实现优先级，非删设计）

第一垂直切片可不先做：

- 反馈质量标记
- 放弃实例以外的复杂生命周期文案
- 管理端完整 CRUD
- `ai_call_logs` 以外的审计体系

这些不是设计错误，只是编码排序问题。

---

## 6. 审查结论

**无阻塞问题。**

允许进入 `05-api-design.md`，且必须遵守：

1. 只做核心用户流程 API  
2. 暂不做后台管理 / 复杂配置 / 多场景扩展 API  
3. 目标是尽快进入可编码的垂直切片  

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-21 | 完成设计阶段一致性审查；结论：可进入核心 API Design |
