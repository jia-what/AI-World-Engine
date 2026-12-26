# 数据库物理表草案

> 2026 年 12 月新增的路线、关卡与签到设计见[答辩后设计修订](09-study-paths-and-checkins.md)。

> 文档状态：Draft  
> 产品阶段：毕业设计 V1  
> 依赖：[02-database-design.md](./02-database-design.md)（已审阅通过）  
> 目标：最小可运行数据库（约 8~12 张核心表）  
> 非目标：索引优化、分库分表、Redis、微服务分库  
> 最后更新：2026-07-21

---

## 1. 文档目的

把已确认的概念实体落实为 V1 物理表草案，保证能跑通：

```text
用户登录
 → 创建英语情景实例
 → 用户输入英文行动
 → AI 生成 Proposal
 → Runtime 校验
 → Commit 更新状态
 → 保存学习记录
 → 下次恢复继续
```

本文件给出：

1. 概念实体 → 实际表
2. 主键与外键
3. 核心字段
4. InstanceState / Event 存储策略
5. 一次互动提交涉及哪些表

字段只列核心项，不写成完整数据字典。

---

## 2. 表数量控制

核心流程采用 **11 张业务与支撑表**，后台管理另有 4 张（见 5.12）：

| # | 表名 | 对应概念实体 |
|---|------|--------------|
| 1 | `users` | User + 登录凭证 |
| 2 | `scenarios` | Scenario |
| 3 | `scenario_versions` | ScenarioVersion + ScenarioContent |
| 4 | `learning_instances` | LearningInstance |
| 5 | `instance_states` | InstanceState（当前权威快照） |
| 6 | `committed_events` | CommittedEvent |
| 7 | `interaction_turns` | InteractionTurn |
| 8 | `learning_feedbacks` | LearningFeedback（含质量标记字段） |
| 9 | `ai_call_logs` | AiCallLog |
| 10 | `sentence_corrections` | SentenceCorrection |
| 11 | `learning_scores` | 每次对话的四项评分 |

不单独建表：

- FeedbackMark → 并入 `learning_feedbacks`
- RPG / NPC / Memory / 多人世界相关表 → 不做

---

## 3. 概念到表映射

| 概念实体 | 物理落点 | 说明 |
|----------|----------|------|
| User | `users` | 含角色与密码哈希 |
| Scenario | `scenarios` | 发布态与当前指向版本 |
| ScenarioVersion / Content | `scenario_versions` | 不可变内容快照 |
| LearningInstance | `learning_instances` | 一次学习运行 |
| InstanceState | `instance_states` | 与实例 1:1 的当前快照 |
| CommittedEvent | `committed_events` | 已提交历史 |
| InteractionTurn | `interaction_turns` | 回合容器与幂等键 |
| LearningFeedback | `learning_feedbacks` | 完成后的反馈 |
| AiCallLog | `ai_call_logs` | 辅助调用日志 |
| SentenceCorrection | `sentence_corrections` | 按用户保存的独立纠错结果 |

---

## 4. ER 关系（简图）

```text
users
  ├── 1:n ── sentence_corrections
  │ 1
  │
  │ n
learning_instances ──────── n:1 ── scenario_versions ── n:1 ── scenarios
  │ 1
  │
  ├── 1:1 ── instance_states
  │
  ├── 1:n ── committed_events
  │
  ├── 1:n ── interaction_turns ──── 0..1 ── ai_call_logs
  │              │
  │              └── 成功时可 1:1 关联 committed_events
  │
  └── 0..1 ── learning_feedbacks
```

---

## 5. 各表核心设计

字段类型以 MySQL 习惯表达，实现时可微调，语义不得改变。

### 5.1 `users`

| 字段 | 说明 |
|------|------|
| `id` PK | 用户 ID |
| `username` | 登录名（唯一） |
| `email` | 可选，唯一 |
| `password_hash` | 单向哈希，不明文 |
| `role` | `learner` / `admin` |
| `status` | `active` / `disabled` |
| `stamp` | 当头像用的邮票名称 |
| `daily_turns` / `daily_reviews` | 每天的对话和复习目标，默认 10 轮、15 项 |
| `toured` | 新人引导是否已经结束（看完或跳过） |
| `start_level` | 引导里选的难度，可空。没做过水平测试时用作对话的默认难度 |
| `token_version` | 修改密码时加一，使之前签发的令牌失效 |
| `created_at` / `updated_at` | 时间戳 |

### 5.2 `scenarios`

| 字段 | 说明 |
|------|------|
| `id` PK | 情景 ID |
| `code` | 业务编码（唯一，便于管理） |
| `title` | 名称 |
| `summary` | 简介 |
| `difficulty` | 难度 |
| `topic` | 主题（如 hotel / interview） |
| `place` / `room` | 地图上的建筑、对话时的室内画面。`room` 为空时用建筑自带的画面 |
| `focus` | 重点练哪一项：`grammar` / `words` / `tone`，可空。用于推荐下一关 |
| `publish_status` | `draft` / `published` / `disabled` |
| `current_version_id` | 当前发布版本（可空；FK → scenario_versions，注意创建顺序） |
| `created_by` | 管理员用户 ID |
| `owner_id` / `idea` | 学习者自建情景的主人和当时写的那句话。预置和管理员建的情景这两项为空 |
| `created_at` / `updated_at` | 时间戳 |

新人引导和自建情景的字段，现有库执行 [体验迁移](../../../backend/src/main/resources/db/migrations/20270106-experience.sql)，再执行 [对话画面迁移](../../../backend/src/main/resources/db/migrations/20270107-rooms.sql)。

说明：`current_version_id` 仅表示“新实例应使用哪个版本”，旧实例不读此字段。

### 5.3 `scenario_versions`

| 字段 | 说明 |
|------|------|
| `id` PK | 版本 ID |
| `scenario_id` FK | 所属情景 |
| `version_no` | 版本号（同情景内递增，唯一） |
| `background` | 情景背景 |
| `learner_role` | 学习者角色 |
| `ai_role` | AI 角色 |
| `communication_goal` | 沟通目标 |
| `opening_text` | 开场文本 |
| `rules_json` | 规则与约束（结构化 JSON）：任务名称、说明和例句，三档开场白 `openings`，聊天边界 `boundary`，小插曲 `surprises` |
| `initial_state_json` | 创建实例时的初始状态模板 |
| `completion_rules_json` | 完成条件 |
| `feedback_policy_json` | 反馈生成要求（可选） |
| `created_at` | 创建时间 |

约束：

- `(scenario_id, version_no)` 唯一
- 版本一旦被实例引用，内容视为不可变

### 5.4 `learning_instances`

| 字段 | 说明 |
|------|------|
| `id` PK | 实例 ID |
| `user_id` FK | 归属学习者 |
| `scenario_id` FK | 情景（便于列表展示） |
| `scenario_version_id` FK | **创建时锁定的版本** |
| `level` | 学习者选的对话难度，A1 到 C1；此前的练习取情景的难度 |
| `lifecycle_status` | `active` / `paused` / `completed` / `abandoned` |
| `started_at` | 开始时间 |
| `last_interacted_at` | 最近成功互动时间 |
| `completed_at` / `abandoned_at` | 结束时间 |
| `created_at` / `updated_at` | 时间戳 |

说明：生命周期放在实例表，便于列表查询；权威情景事实仍以 `instance_states` 为准。

### 5.5 `instance_states`

与 `learning_instances` **一对一**。

| 字段 | 说明 |
|------|------|
| `instance_id` PK/FK | 实例 ID |
| `state_version` | 成功 Commit 后递增的版本号，从 0 或 1 起 |
| `task_progress_json` | 任务/目标进度 |
| `facts_json` | 对后续回合有约束力的情景事实 |
| `completion_status` | `in_progress` / `ready_to_complete` / `completed` 等 |
| `updated_at` | 最后提交时间 |

恢复时主读本表。

### 5.6 `committed_events`

| 字段 | 说明 |
|------|------|
| `id` PK | 事件 ID |
| `instance_id` FK | 所属实例 |
| `turn_id` FK | 对应成功回合（可空：仅创建事件） |
| `sequence_no` | 实例内有序序号 |
| `event_type` | `instance_created` / `turn_committed` / `lifecycle_changed` 等 |
| `input_text` | 用户输入（创建事件可空） |
| `presentation_text` | 最终展示给用户的回应 |
| `accepted_effects_json` | 本回合接受的状态变化 |
| `state_version_after` | 提交后的 state_version |
| `created_at` | 提交时间 |

约束：

- `(instance_id, sequence_no)` 唯一
- 只有 Validate 通过后才插入

### 5.7 `interaction_turns`

| 字段 | 说明 |
|------|------|
| `id` PK | 回合 ID |
| `instance_id` FK | 所属实例 |
| `user_id` FK | 提交者 |
| `client_turn_key` | 幂等键（防重复提交） |
| `status` | `processing` / `committed` / `failed` |
| `input_text` | 用户英文输入 |
| `failure_code` / `failure_message` | 失败信息 |
| `committed_event_id` | 成功后关联事件（可空） |
| `created_at` / `finished_at` | 时间 |

约束：

- `(instance_id, client_turn_key)` 唯一

### 5.8 `learning_feedbacks`

| 字段 | 说明 |
|------|------|
| `id` PK | 反馈 ID |
| `instance_id` FK | 所属实例（建议唯一：一实例一份正式总结） |
| `goal_completion_summary` | 目标完成情况 |
| `strengths_json` | 较好表达 |
| `improvements_json` | 改进建议：原句、改法、错误类型、说明 |
| `detail_json` | 来源（`llm` / `rules`）等附加信息，四项评分在 `learning_scores` |
| `helpful_mark` | `null` / `helpful` / `unhelpful` |
| `status` | `generated` / `failed` |
| `created_at` / `updated_at` | 时间 |

说明：反馈失败只改本表状态，不回滚 `instance_states`。

### 5.9 `ai_call_logs`

| 字段 | 说明 |
|------|------|
| `id` PK | 日志 ID |
| `user_id` FK | 发起调用的账号，也用来计算当天的用量 |
| `kind` | 用途：`turn` 对话、`feedback` 小结、`hint` 提示、`correction` 纠错、`draft` 起草情景 |
| `turn_id` FK | 关联回合（可空） |
| `instance_id` FK | 关联实例（可空，纠错和起草情景不属于某次练习） |
| `provider` | `llm` 或 `mock` |
| `status` | `success` / `failed` |
| `latency_ms` | 耗时 |
| `prompt_tokens`、`completion_tokens` | 模型服务返回的用量，模拟模式为空 |
| `error_summary` | 错误码 |
| `created_at` | 时间 |

不存完整密钥；原始模型全文默认不作为恢复数据。V1 若需排错，可另加受限调试字段，但仍属辅助。

---

### 5.10 `sentence_corrections`

| 字段 | 用途 |
|---|---|
| `id`、`created_at` | 纠错记录编号与创建时间 |
| `user_id` | 外键指向 `users.id`，由 JWT 认证身份确定 |
| `client_request_id` | 客户端 UUID，与 `user_id` 组成唯一键，支持重试 |
| `original_text`、`corrected_text` | 原句（最多 500 字符）和建议表达（最多 1000 字符） |
| `error_type` | 错误类型，如 `tense`、`article`；没有改动或旧记录为空 |
| `explanation`、`source` | 修改说明（最多 1000 字符）与模型来源（`llm` 或 `mock`） |

模型返回有效结果后一次写入该表。按 `(user_id, id)` 索引倒序分页读取历史。学习统计可直接按 `user_id` 聚合。新库执行 [schema.sql](../../../backend/src/main/resources/db/schema.sql)，现有库执行 [独立纠错迁移](../../../backend/src/main/resources/db/migrations/20261126-sentence-corrections.sql)。对话小结里要改的句子也写入该表。

### 5.11 `learning_scores`

| 字段 | 说明 |
|---|---|
| `instance_id` FK | 哪一次对话 |
| `skill` | `grammar` 语法、`words` 用词、`tone` 得体、`tasks` 任务完成 |
| `stars` | 1 到 5 |
| `reason` | 打分理由（最多 200 字符） |

主键是 `(instance_id, skill)`，一次对话最多四行。单独成表是为了按项目求平均，学习分析和推荐下一关都要用。现有库执行 [评分迁移](../../../backend/src/main/resources/db/migrations/20270104-scores.sql)。

### 5.12 后台管理的表

| 表 | 主要字段 | 说明 |
|---|---|---|
| `admin_logs` | `admin_id` FK、`action`、`target`、`detail`、`created_at` | 管理员的每次操作，只增加，不修改。对象的名称直接存文字，对象删除后记录仍然看得懂 |
| `system_settings` | `name` PK、`setting_value`、`updated_at` | 一项设置一行，没有改过的不存，用配置文件里的默认值 |
| `notices` | `title`、`body`、`pinned`、`starts_at`、`ends_at` | 公告。`body` 是段落的 JSON，`ends_at` 为空表示一直显示 |
| `notice_reads` | `notice_id` FK、`user_id` FK、`read_at` | 主键是 `(notice_id, user_id)`，记录谁看过，用来决定是否弹出 |

水平测试的 `level_passages` 增加 `active`，短文可以和单题一样停用。现有库执行 [后台管理迁移](../../../backend/src/main/resources/db/migrations/20270105-administration.sql)。

## 6. InstanceState / Event 存储策略

### 6.1 为什么快照与事件都要落库

| 面 | 表 | 回答的问题 |
|----|-----|------------|
| 当前快照 | `instance_states` | 现在世界是什么 |
| 已提交历史 | `committed_events` | 如何变成现在这样 |

恢复主路径读快照；历史用于回放、答辩解释、核对。

### 6.2 JSON 字段的使用边界

允许 JSON 承载：

- 情景差异较大的 `facts_json` / `rules_json`
- 任务进度结构
- 接受的 effects 列表
- 反馈分项

不把 JSON 当成随意垃圾桶：

- 生命周期、用户归属、版本号、回合状态等高频约束字段保持结构化列
- Runtime Validate 必须认识并检查写入 `facts_json` / `accepted_effects_json` 的关键键
- V1 不为每个可能事实建宽表列

### 6.3 state_version 规则

```text
创建实例：state_version = 0（或 1），写入 initial_state_json 物化结果
每次成功 Commit：state_version = state_version + 1
失败回合：state_version 不变
```

`committed_events.state_version_after` 必须等于提交后的快照版本。

### 6.4 不采用的策略

- 只存聊天消息表，恢复时靠模型“回忆”
- 只存事件、每次恢复全量重放（V1 过重）
- AI 原始输出直接 upsert 进 `instance_states`

---

## 7. 一次成功互动提交涉及哪些表

### 7.1 提交前（只读 / 预写）

| 动作 | 表 |
|------|-----|
| 校验用户与实例归属 | `users`, `learning_instances` |
| 读取规则与当前真相 | `scenario_versions`, `instance_states` |
| 创建 processing 回合 | `interaction_turns` |
| 记录 AI 调用结果 | `ai_call_logs`（辅助，可同事务或紧随其后） |

### 7.2 Commit 事务内（必须原子）

同一事务中完成：

1. 更新 `instance_states`  
   - `task_progress_json` / `facts_json` / `completion_status`  
   - `state_version + 1`
2. 插入 `committed_events`  
   - `sequence_no`、`accepted_effects_json`、`presentation_text`、`state_version_after`
3. 更新 `interaction_turns`  
   - `status = committed`  
   - 绑定 `committed_event_id`
4. 更新 `learning_instances.last_interacted_at`  
   - 若达到完成条件，可同时更新 `lifecycle_status`

任一步失败则全部回滚，权威状态保持提交前版本。

### 7.3 提交后（可独立）

| 动作 | 表 |
|------|-----|
| 生成学习总结 | `learning_feedbacks`、`learning_scores`、`sentence_corrections` |
| 补充调用日志细节 | `ai_call_logs` |

反馈失败不影响已提交 Instance Truth。

### 7.4 失败回合

| 动作 | 表 |
|------|-----|
| 标记回合失败 | `interaction_turns` |
| 记录调用失败 | `ai_call_logs` |
| **不修改** | `instance_states`, `committed_events` |

---

## 8. 关键与恢复的数据动作

### 8.1 创建实例

同一事务：

1. 插入 `learning_instances`（绑定 `scenario_version_id`，`lifecycle_status=active`）
2. 插入 `instance_states`（物化 `initial_state_json`，`state_version` 初始值）
3. 插入 `committed_events`（`event_type=instance_created`，写入开场 `presentation_text`）

### 8.2 恢复实例

1. 按 `user_id + instance_id` 读取 `learning_instances`
2. 读取对应 `instance_states`
3. 按需读取最近 N 条 `committed_events` 做界面回放
4. 规则仍来自创建时的 `scenario_versions`，不是 `scenarios.current_version_id`

### 8.3 暂停 / 放弃 / 完成

- 更新 `learning_instances.lifecycle_status`
- 可追加一条 `lifecycle_changed` 事件
- 不重写历史 `committed_events`
- 已完成 / 已放弃后，不再接受新的 `interaction_turns` Commit

---

## 9. 外键与完整性（V1 最小集）

| 子表 | 外键 | 父表 |
|------|------|------|
| `scenario_versions.scenario_id` | → | `scenarios.id` |
| `learning_instances.user_id` | → | `users.id` |
| `learning_instances.scenario_id` | → | `scenarios.id` |
| `learning_instances.scenario_version_id` | → | `scenario_versions.id` |
| `instance_states.instance_id` | → | `learning_instances.id` |
| `committed_events.instance_id` | → | `learning_instances.id` |
| `committed_events.turn_id` | → | `interaction_turns.id` |
| `interaction_turns.instance_id` | → | `learning_instances.id` |
| `interaction_turns.user_id` | → | `users.id` |
| `learning_feedbacks.instance_id` | → | `learning_instances.id` |
| `learning_scores.instance_id` | → | `learning_instances.id` |
| `ai_call_logs.turn_id` | → | `interaction_turns.id` |
| `ai_call_logs.instance_id` | → | `learning_instances.id` |

应用层额外保证：

- 学习者只能访问自己的实例
- 停用用户不能新建互动
- 未发布情景不能创建新实例

---

## 10. V1 明确不建的表

- `items` / `inventory` / `combat_*`
- `npc_profiles` 独立关系网（角色信息放进 version 内容即可）
- `memory_embeddings` / 向量表
- `rooms` / `world_maps`
- `party_members` / 多人会话表
- 独立 `sessions` 表（JWT 无状态即可；若需强制下线可后补）

---

## 11. 待确认问题

1. 后续任务书功能如需新增表，应先验证现有表是否能满足查询及完整性要求。
2. 是否同意 `instance_states` 与实例 1:1，并用 `facts_json` + `task_progress_json` 承载情景差异？
3. 是否同意成功互动的 Commit 事务至少同时更新：`instance_states` + `committed_events` + `interaction_turns`？
4. 是否同意 `ai_call_logs` / 反馈表失败不影响权威快照？

确认后，下一阶段建议进入：**仓库结构（Repository Structure）** 或 **API Design**（二选一，仍先设计后编码）。

---

## Document History

| Date | Change |
|------|--------|
| 2026-07-21 | 创建 Draft：9 表物理草案、存储策略、提交事务边界 |
