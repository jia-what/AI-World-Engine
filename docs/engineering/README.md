# Engineering Phase

> Status: Active  
> Depends on: Architecture Foundation v1.0  
> Governing ADRs: [ADR 0001](../architecture/adr/0001-foundation-v1-accepted.md), [ADR 0002](../architecture/adr/0002-engineering-adapts-to-foundation.md)

## Milestone status

| # | Milestone | Status |
|---|-----------|--------|
| 1–5 | Design docs | Done → `docs/design/` |
| 6 | Skeleton | Done |
| 7 | Vertical Slice (Mock) | **Accepted** |
| 8–12 | Post-slice P0–P5 | **Done** |

Default AI: `app.ai.provider=mock`. LLM: see `docs/design/07-ai-proposal-provider.md`.

**当前阶段：** 核心学习闭环已实现，正在核对完整 SRS 的剩余差距。上表的 Post-slice Done 不代表全部 SRS 已验收。

- [SRS 与当前实现对照审查（2026-10-02）](./srs-implementation-audit-2026-10-02.md)：逐项实现状态、正确性问题与建议开发顺序。
- [真实 LLM 联调验收记录](./llm-acceptance-checklist.md)：历史 A / B1 / B2 / C 已通过；B3 未执行，不等同于本轮复测。

## 完成一致性修复约定

完成由 WorldRuntime 根据实例绑定版本的规则校验，再通过 TruthRepository 提交。生命周期、快照、递增版本和 INSTANCE_COMPLETED 事件使用同一事务；不创建虚假的 AI Turn。完成、互动 Commit、暂停/恢复统一按实例行锁协调，AI 调用期间不持锁。反馈仍在完成事务之后生成，失败不回滚完成。无需修改表结构或补写旧实例事件。

本项代码已修复。`mvn test` 共 22 项通过（新增 14 项），覆盖完成规则、归属、重复完成、版本冲突、事件/生命周期故障回滚，以及完成和互动的两种提交先后顺序。事务测试使用隔离 H2 与生产 Mapper SQL；尚未进行 MySQL 实库并发和页面端到端复验。没有修改学习数据库或自动提交 Git。

后续验收已完成：同一事务测试在 MySQL 8 独立临时库执行，8 项全部通过，每项测试后删除其随机测试库。设置 `TEST_MYSQL_SERVER=jdbc:mysql://localhost:3306`、`TEST_MYSQL_USER`、`TEST_MYSQL_PASSWORD` 后运行 `mvn test -Dtest=InstanceTruthTransactionTest` 可复验；不设置时使用 H2，不可将 server 填为业务数据库 URL。

页面验收使用独立库 `awe_accept_20261002`、专用账号和 Mock：注册、登录、Hotel 三轮互动、完成、页面刷新、反馈展示均通过。数据库显示三轮后版本 3，完成后版本 4，且有唯一 `INSTANCE_COMPLETED` 事件（序号/版本均为 4）；完成后发送被 `INSTANCE_NOT_ACTIVE` 拒绝。原学习数据库未改动，未调用真实模型。
