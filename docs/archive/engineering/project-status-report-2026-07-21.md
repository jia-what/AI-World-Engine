# 项目状态报告（恢复后基线固化）

> 日期：2026-07-21  
> 目的：误删恢复后的状态确认与里程碑固化  
> 对照：Architecture Foundation v1.0

---

## 1. 当前阶段

**Post-Slice 基线已恢复并固化（Milestone）。**

| 阶段 | 状态 |
|------|------|
| Foundation v1.0 | Accepted（只读基线） |
| 产品定位 / SRS | 已确认 |
| 工程设计 00–05 | 已恢复 |
| Vertical Slice（Mock） | Accepted |
| Post-Slice P0–P5 | 已落地（文档 + 代码） |
| **下一步** | **真实 LLM 联调验收**（见 [llm-acceptance-checklist.md](./llm-acceptance-checklist.md)）；通过后再谈 SSE / 反馈 / UI |

默认运行配置：`app.ai.provider=mock`（无 Key 可演示）。

---

## 2. Foundation 一致性检查

| 约束 | 结论 | 证据 |
|------|------|------|
| Runtime：Proposal → Validate → Commit | **一致** | `WorldRuntime.handleTurn` 调用 `proposalProvider.propose` → `ProposalValidator.validate` → `InstanceTruthRepository.commit` |
| AI 只做 ProposalProvider | **一致** | `MockProposalProvider` / `LlmProposalProvider` 仅实现 `ProposalProvider`；`modules/ai` 内无 `InstanceStateMapper` / Commit 调用 |
| Instance Truth = snapshot + events | **一致** | `MyBatisInstanceTruthRepository` 同事务更新 `instance_states` + 插入 `committed_events` + 标记 turn |
| Controller 不直接改权威状态 | **一致** | Interaction / Instance Controller → Application；Turn 走 WorldRuntime |
| 未引入微服务 / SSE 主契约 / 管理端 CMS | **一致** | 仍为模块化单体 + 同步 HTTP |

**结论：恢复内容未引入新的架构变化，与 Foundation v1.0 核心原则一致。**

---

## 3. 已完成模块

### 后端（`backend/`）

- `user`：注册 / 登录 / JWT
- `scenario`：已发布情景列表与详情
- `instance`：创建 / 列表 / 详情恢复 / 暂停 / 恢复 / 完成 / 事件 / 反馈
- `interaction`：提交 Turn（委托 Runtime）
- `runtime`：`WorldRuntime` + `ProposalValidator` + `InstanceTruthRepository`
- `ai`：`MockProposalProvider`（默认）+ `LlmProposalProvider`（`provider=llm`）
- `shared`：安全、异常、统一响应、JSON 工具

### 前端（`frontend/`）

- 登录 / 注册
- 情景列表 / 详情 / 创建实例
- 互动页（发送、进度、刷新恢复、完成、学习反馈展示）
- 我的学习（实例列表入口）
- 友好错误码提示

### 文档

- `docs/architecture/` Foundation
- `docs/product/` 定位 / 调研 / SRS
- `docs/design/` 00–07 + 演示清单
- `docs/reviews/thesis-packaging-guide.md`
- `docs/engineering/README.md` 阶段表

### 工程配套

- `schema.sql` / `data.sql`（Hotel + Restaurant）
- `start-dev.bat` / `stop-dev.bat`
- `application-local.yml.example`

---

## 4. 已实现功能（可演示）

1. 注册登录 → 选情景 → 创建实例  
2. 多轮英文互动（Mock）→ Validate → Commit  
3. 刷新恢复对话与任务进度  
4. 完成情景 → 本页学习反馈  
5. 第二情景种子 Restaurant Ordering（Mock 分支）  
6. 可选切换 OpenAI 兼容 LLM（需本地配置，不进 Git）

---

## 5. 未完成 / 刻意后置

| 项 | 说明 |
|----|------|
| 真 LLM 实机联调验收 | 适配器已有，需有效 API Key 验证 |
| SSE 流式 | 规划后置 |
| 管理端 CMS | 规划后置；现用种子数据 |
| 语音 | 产品定位文本优先 |
| 微服务 / K8s | 不做 |
| 设计文档 01 等可能与历史长版有细微差异 | 从 transcript 恢复；语义以 Foundation + 现码为准 |

---

## 6. 下一阶段开发目标（本 commit 之后）

**不在本次提交中开发。** 建议顺序：

1. 真 LLM 联调验收（Hotel 多轮 + 失败不脏写）  
2. 轻量体验修补（若联调暴露问题）  
3. 答辩材料截图 / 演示视频  

在动手前先确认本报告与 commit。

---

## 7. Git 清理说明（提交前）

已清理 / 忽略：

- `backend/_decompiled/`（反编译临时产物）
- `backend/tools/`（CFR / 恢复脚本）
- `backend/target/`、`frontend/dist/`、`node_modules/`（gitignore）
- `application-local.yml`（密钥，gitignore）

提交范围：源码、文档、启动脚本、种子 SQL、gitignore 修复。
