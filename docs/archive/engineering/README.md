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
- [真实 LLM 联调验收记录](./llm-acceptance-checklist.md)：历史 A / B1 / B2 / C 已通过；B3 已补充受控提案与 MySQL 验证，见文末记录。

## 完成一致性修复约定

完成由 WorldRuntime 根据实例绑定版本的规则校验，再通过 TruthRepository 提交。生命周期、快照、递增版本和 INSTANCE_COMPLETED 事件使用同一事务；不创建虚假的 AI Turn。完成、互动 Commit、暂停/恢复统一按实例行锁协调，AI 调用期间不持锁。反馈仍在完成事务之后生成，失败不回滚完成。无需修改表结构或补写旧实例事件。

本项代码已修复。首轮 `mvn test` 共 22 项通过（新增 14 项），覆盖完成规则、归属、重复完成、版本冲突、事件/生命周期故障回滚，以及完成和互动的两种提交先后顺序。其后的 MySQL 和页面验收记录如下；本项已保存为提交 `d6fdfcb`。

后续验收已完成：同一事务测试在 MySQL 8 独立临时库执行，8 项全部通过，每项测试后删除其随机测试库。设置 `TEST_MYSQL_SERVER=jdbc:mysql://localhost:3306`、`TEST_MYSQL_USER`、`TEST_MYSQL_PASSWORD` 后运行 `mvn test -Dtest=InstanceTruthTransactionTest` 可复验；不设置时使用 H2，不可将 server 填为业务数据库 URL。

页面验收使用独立库 `awe_accept_20261002`、专用账号和 Mock：注册、登录、Hotel 三轮互动、完成、页面刷新、反馈展示均通过。数据库显示三轮后版本 3，完成后版本 4，且有唯一 `INSTANCE_COMPLETED` 事件（序号/版本均为 4）；完成后发送被 `INSTANCE_NOT_ACTIVE` 拒绝。原学习数据库未改动，未调用真实模型。

## 历史读取修复约定

AI 上下文读取最近 10 条对话事件，并按序号正序传入。实例详情返回最近 50 条事件和更早历史游标；事件接口按 `beforeSequenceNo` 向前翻页，每页仍正序展示，页面提供“加载更早记录”。反馈使用完整已提交对话，收尾计数仅使用全部 TURN_COMMITTED effects，排除开场、完成事件；不再复用固定前 N 条查询。当前 V1 的完整反馈仍可能受模型上下文长度限制，超限按现有规则回退，不增加摘要或 Memory。

修复验收：后端全部 26 项测试通过，其中数据库相关 12 项另在 MySQL 独立随机库通过；前端类型检查与生产构建通过。覆盖超过 250 条事件的近期上下文、完整反馈来源、游标翻页、翻页期间新事件、空页和整页边界。

页面使用独立验收库的合成历史实例 #2（251 条互动、开场共 252 个事件）：初始显示序号 202–251；连续加载 5 页更早记录后，251 条用户发言各出现一次且能看到开场；刷新回到最近 50 条。最后 3 条互动达到目标，额外互动计数为 2，发送按钮保持禁用。截图保存在本地 `output/playwright/history-recovery.png`（不纳入 Git）。这些长历史是验证边界的合成数据，不是 251 轮真实 LLM 联调。

## Proposal 校验与 B3 约定

候选效果仅接受 taskProgress、facts、completionStatus。任务字段必须已存在且使用 JSON 布尔值，已完成标记不得回退。facts 不得新增字段或改变已知类型，V1 中 location 只读；初始 null 的事实槽只接受非空文本（适用于 reservationName / orderedItem），已填写的事实不得清空。文本事实最多 256 字符。此策略是现有 V1 数据契约，不增加通用规则引擎或情景。

lightweightHints 必须是 original/suggestion 非空文本对象的数组（缺省为 []）；所有结构在 Commit 前验证。LLM 适配器保留错误提示结构交给 Validator 拒绝，不再悄悄转换为空提示。完成资格仍由 Runtime 根据 requiredFlags 判定。

B3 使用受控 ProposalProvider 注入非法提案，经真实 Runtime 和数据库 Mapper 执行，检查快照内容、版本、事件数量不变及 Turn.failed，最后验证同实例合法提案可继续。它验证失败隔离，不替代真实 DeepSeek 的学习体验验收。

2026-10-02 验证完成：58 项后端测试在启用独立 MySQL 测试库时通过（其中 13 项数据库测试）；随后新增的 2 项 Provider 契约测试通过，合计 60 项无失败。B3 覆盖未知任务、任务错误类型、任务倒退、修改位置、新增事实、事实错误类型、破损 JSON、畸形 hints 共 8 个拒绝案例，均保持原快照和版本 0、事件数 0，并写入 failed 回合；合法提案随后将同实例推进至版本 1、事件数 1。MySQL 测试库自动清理，原学习库未改动。

Provider 测试证明 LLM 适配器不会吞掉错误 hints，Mock Hotel 三轮流程仍可达成目标。Runtime 已把返回结果的收尾计算移到 Commit 前，正常提交后不再额外查询数据库或解析历史。结构校验不等于验证所有叙事事实或内容安全；真实 DeepSeek 在收紧规则后的体验尚未复测。

## 重试与反馈恢复约定

前端在 sessionStorage 中按用户、实例保存待确认提交（原文与 clientTurnKey），网络失败及刷新后复用原编号；确认提交后重新读取权威状态。后端同键必须同原文，已提交回合允许在完成后重取结果，失败回合条件抢占重试；处理中回合仅在处理租期到期后重领。每次处理使用新 token，旧处理者不能提交或标记新尝试失败。租期至少 180 秒，且大于模型连接/读取超时之和加 30 秒；到期本身不授权旧工作者写入，写入必须匹配 token。

反馈恢复使用已完成实例的 `POST /instances/{id}/feedback/retry`，保留归属检查。已生成反馈直接复用；处理中/失败反馈同样采用 token 和租期，生成期间不持有数据库事务。失败不改变已完成状态，GET 只查询不触发生成。页面提供反馈补生成/检查入口，不需要再次完成情景。

现有安装需先停后端，再在目标库执行 `backend/src/main/resources/db/migrations/20261002-retry-recovery.sql`，然后启动新代码；新安装 schema.sql 已含字段。迁移仅新增现有表字段，不改已有学习内容。不能让旧代码和新代码同时写同一库。测试使用隔离库验证迁移和并发归属。

本次验证完成：MySQL 模式 64 项测试全部通过；默认 H2 模式 63 项通过、1 项 MySQL 专项跳过；前端类型检查和生产构建通过。新增覆盖并发重领、旧 token 提交回滚、旧处理者失败标记隔离、同键不同原文拒绝、完成后重取提交结果、迁移保留数据，以及反馈写入故障恢复与已生成结果复用。

Mock 页面验收：隔离库实例 #3 的第一轮已 Commit 后主动丢弃响应，刷新页面再确认原提交，版本仍为 1、TURN_COMMITTED 仍只有 1 条，待确认记录已清除。实例 #1 模拟反馈 failed 后通过页面补生成，刷新可恢复反馈，版本和事件数不变；再次请求复用 generated，未完成实例请求反馈恢复返回 CONFLICT。截图位于本地 `output/playwright/retry-recovered.png` 与 `feedback-recovered.png`。未调用真实模型。

本机 `ai_english_learning` 与隔离库已执行此迁移，无需重复执行。业务库迁移前备份位于忽略目录 `tmp/before-retry-recovery.sql`，其中含业务数据，不纳入 Git。其他已有安装仍需运行上述迁移。待确认提交保存在当前浏览器标签页 sessionStorage，覆盖网络失败和刷新，不承诺关闭标签页后的草稿恢复。
