# API 设计（V1 核心流程）

> 2026 年 12 月新增的路线、关卡与签到设计见[答辩后设计修订](09-study-paths-and-checkins.md)。

> 文档状态：Draft  
> 产品阶段：毕业设计 V1  
> 依据：[00-design-consistency-review.md](./00-design-consistency-review.md)  
> 依赖：System Design / Database Schema / Repository Structure  
> 范围：学习者主流程、个人资料和后台基础管理
> 最后更新：2026-07-21

---

## 1. 文档目的

定义支撑垂直切片的最小 API 集合：

```text
注册登录
 → 选择英语情景
 → 创建学习实例
 → 进入互动
 → 用户输入英文行动
 → AI 提案
 → Runtime 校验提交
 → 返回结果 / 反馈
 → 保存进度
 → 恢复学习
```

不追求完整平台 API。管理端接口本阶段不设计。

---

## 2. 约定

### 2.1 基础

| 项 | 约定 |
|----|------|
| Base URL | `/api/v1` |
| 数据格式 | JSON |
| 认证 | 登录后使用 `Authorization: Bearer <JWT>` |
| 时间 | ISO-8601，UTC 或统一服务端时区 |
| ID | 长整型或 UUID均可，实现时固定一种 |

### 2.2 统一响应

成功：

```json
{
  "success": true,
  "data": {},
  "requestId": "..."
}
```

失败：

```json
{
  "success": false,
  "error": {
    "code": "INSTANCE_NOT_ACTIVE",
    "message": "当前实例不可互动"
  },
  "requestId": "..."
}
```

### 2.3 常见错误码（最小集）

| code | 含义 |
|------|------|
| `UNAUTHORIZED` | 未登录或 token 无效 |
| `FORBIDDEN` | 无权访问他人实例 |
| `VALIDATION_ERROR` | 参数不合法 |
| `NOT_FOUND` | 资源不存在 |
| `SCENARIO_NOT_PUBLISHED` | 情景不可用 |
| `INSTANCE_NOT_ACTIVE` | 非进行中，不能提交互动 |
| `DUPLICATE_TURN` | 幂等键重复 |
| `AI_UNAVAILABLE` | 模型调用失败/超时 |
| `PROPOSAL_REJECTED` | 提案未通过校验，状态未改 |
| `CONFLICT` | 状态冲突（如重复完成） |

### 2.4 传输方式

- 除互动提交外，默认同步 HTTP。
- 互动提交：
  - **V1 主契约先支持同步** `POST .../turns`
  - 可选增强：同路径或 `POST .../turns:stream` 使用 SSE 推送 `processing` / `committed` / `failed`
- 垂直切片可先只实现同步，不阻塞主流程。

---

## 3. API 清单（最小）

| # | 方法 | 路径 | 用途 |
|---|------|------|------|
| 1 | POST | `/auth/register` | 注册 |
| 2 | POST | `/auth/login` | 登录 |
| 3 | GET | `/scenarios` | 已发布情景列表 |
| 4 | GET | `/scenarios/{scenarioId}` | 情景详情 |
| 5 | POST | `/instances` | 创建学习实例 |
| 6 | GET | `/instances` | 我的实例列表 |
| 7 | GET | `/instances/{instanceId}` | 恢复/查看实例（含当前状态） |
| 8 | POST | `/instances/{instanceId}/pause` | 暂停 |
| 9 | POST | `/instances/{instanceId}/resume` | 恢复为进行中 |
| 10 | POST | `/instances/{instanceId}/turns` | 提交英文行动（核心） |
| 11 | GET | `/instances/{instanceId}/events` | 已提交历史（回放） |
| 12 | POST | `/instances/{instanceId}/complete` | 确认完成（若条件满足） |
| 13 | GET | `/instances/{instanceId}/feedback` | 获取学习反馈 |

可选（垂直切片后置）：

| 方法 | 路径 | 用途 |
|------|------|------|
| POST | `/instances/{instanceId}/abandon` | 放弃 |
| POST | `/instances/{instanceId}/feedback/mark` | 反馈有用/无用 |

---

## 4. 认证

### 4.1 `POST /auth/register`

请求：

```json
{
  "username": "alice",
  "password": "********",
  "email": "alice@example.com"
}
```

响应 `data`：

```json
{
  "userId": 1,
  "username": "alice",
  "role": "learner"
}
```

### 4.2 `POST /auth/login`

请求：

```json
{
  "username": "alice",
  "password": "********"
}
```

响应 `data`：

```json
{
  "accessToken": "<jwt>",
  "tokenType": "Bearer",
  "expiresIn": 86400,
  "user": {
    "userId": 1,
    "username": "alice",
    "role": "learner"
  }
}
```

说明：V1 不强制 refresh token。

---

## 5. 情景（只读）

### 5.1 `GET /scenarios`

查询参数（可选）：`topic`, `difficulty`

响应 `data`：

```json
{
  "items": [
    {
      "scenarioId": 10,
      "title": "Hotel Check-in",
      "summary": "Practice checking into a hotel",
      "difficulty": "A2",
      "topic": "hotel",
      "place": "hotel",
      "communicationGoal": "Successfully check in and get the room key"
    }
  ]
}
```

只返回 `published` 情景。`place` 是情景所在的建筑，页面用它选择图片。

### 5.2 `GET /scenarios/{scenarioId}`

响应 `data`：

```json
{
  "scenarioId": 10,
  "title": "Hotel Check-in",
  "summary": "...",
  "difficulty": "A2",
  "topic": "hotel",
  "place": "hotel",
  "learnerRole": "Traveler",

  "aiRole": "Front desk clerk",
  "background": "...",
  "communicationGoal": "...",
  "openingPreview": "Welcome to the Grand Hotel..."
}
```

不返回仅供 Runtime 使用的隐藏规则全文（若有）。

---

## 6. 学习实例与恢复

### 6.1 `POST /instances`

请求：

```json
{
  "scenarioId": 10
}
```

行为：

- 绑定当前发布的 `scenario_version`
- 初始化 `learning_instances` + `instance_states` + 创建事件
- 返回开场展示与当前状态摘要

响应 `data`：

```json
{
  "instanceId": 1001,
  "scenarioId": 10,
  "scenarioVersionId": 55,
  "lifecycleStatus": "active",
  "stateVersion": 0,
  "openingText": "Welcome to the Grand Hotel...",
  "communicationGoal": "Successfully check in and get the room key",
  "taskProgress": {},
  "facts": {}
}
```

### 6.2 `GET /instances`

可选参数为 `status=active|paused|completed|abandoned` 和从 1 开始的 `page`。按最近互动时间倒序，同一时间按实例编号倒序。返回 `items` 和 `hasMore`，每页最多 20 条。记录包含 `instanceId`、`scenarioTitle`、`lifecycleStatus`、`startedAt`、`lastInteractedAt`、`completedAt`。

同一页面单独请求 `GET /instances/stats`，取得本人累计情景会话数 `totalInstances`、已完成数 `completedInstances`、已保存独立纠错数 `correctionCount`。统计直接汇总已存储的记录。列表状态筛选只作用于 `GET /instances`。

### 6.3 `GET /instances/{instanceId}`

用途：**恢复学习的主读取接口**。

响应 `data`：

```json
{
  "instanceId": 1001,
  "scenarioId": 10,
  "title": "Hotel Check-in",
  "place": "hotel",
  "lifecycleStatus": "active",
  "stateVersion": 3,
  "communicationGoal": "...",
  "learnerRole": "Traveler",
  "aiRole": "Front desk clerk",
  "taskProgress": {
    "hasProvidedId": true,
    "hasReceivedKey": false
  },
  "facts": {
    "roomType": "standard"
  },
  "recentEvents": [
    {
      "sequenceNo": 3,
      "inputText": "I have a reservation under Alice.",
      "presentationText": "Certainly. May I see your passport?",
      "stateVersionAfter": 3,
      "createdAt": "2026-07-21T10:00:00Z"
    }
  ]
}
```

规则：

- 只能读自己的实例
- 状态来自 `instance_states`，事件来自 `committed_events`
- 不返回未提交 Proposal / AI 原始输出

### 6.4 `POST /instances/{instanceId}/pause`

将 `active → paused`。已完成/已放弃返回 `CONFLICT`。

### 6.5 `POST /instances/{instanceId}/resume`

将 `paused → active`。不重新生成世界，只恢复生命周期。

---

## 7. 核心互动：提交英文行动

### 7.1 `POST /instances/{instanceId}/turns`

请求：

```json
{
  "clientTurnKey": "ui-20260721-0007",
  "inputText": "I'd like to check in. My name is Alice."
}
```

| 字段 | 要求 |
|------|------|
| `clientTurnKey` | 必填；同一实例内唯一，用于幂等 |
| `inputText` | 必填；非空；限制最大长度（实现时定，如 1000） |

**服务端必须走：**

```text
Controller → InteractionApplicationService → WorldRuntime
 → ProposalProvider → Validate → Commit → 返回结果
```

禁止 Controller / AI 直接更新 `instance_states`。

#### 成功响应 `data`

```json
{
  "turnId": 9001,
  "status": "committed",
  "stateVersion": 4,
  "presentationText": "Of course. May I have your passport, please?",
  "taskProgress": {
    "hasProvidedId": false,
    "hasReceivedKey": false
  },
  "facts": {},
  "completionStatus": "in_progress",
  "lightweightHints": [
    {
      "original": "I'd like to check in.",
      "suggestion": "I'd like to check in, please."
    }
  ]
}
```

说明：

- `lightweightHints` 可选；不是正式学习总结
- 权威进度以 `taskProgress` / `facts` / `stateVersion` 为准

#### 失败且状态未改

例如 AI 超时：

```json
{
  "success": false,
  "error": {
    "code": "AI_UNAVAILABLE",
    "message": "模型服务暂时不可用，请重试"
  }
}
```

或提案被拒：

```json
{
  "success": false,
  "error": {
    "code": "PROPOSAL_REJECTED",
    "message": "系统未能接受本回合状态变化，进度未更新"
  }
}
```

此时 `instance_states` 与已提交事件保持不变；可写 `interaction_turns.failed` 与 `ai_call_logs`。

#### 幂等

同一 `clientTurnKey` 必须携带相同原文，否则返回 `IDEMPOTENCY_CONFLICT`。若已 `committed`，返回原回合回复和最新权威状态，不二次 Commit，即使实例已完成也允许查询该提交结果。前端随后重读实例历史，避免重复追加回复。

网络失败后前端保留原文与编号，刷新后可确认/重试。失败回合可原键重试；处理中的回合返回 `TURN_PROCESSING`，仅处理租期过后可接管。新尝试通过数据库条件更新取得 token；提交和失败标记均校验 token，旧工作者不能覆盖新尝试。租期至少 180 秒，并随 AI 超时配置延长。

### 7.2 SSE 可选增强

若实现流式：

事件类型建议：

- `turn.accepted`：已受理
- `turn.processing`：正在生成
- `turn.committed`：最终成功（载荷同同步成功 `data`）
- `turn.failed`：失败（载荷含 error code）

最终权威仍以 `committed` 事件为准；流中途断开不得留下半提交状态。

---

## 8. 历史、完成与反馈

### 8.1 `GET /instances/{instanceId}/events`

查询参数：`limit`（默认 20，最大 20），可选 `beforeSequenceNo`（非负序号，排他游标）。

无游标时返回最近一页；有游标时返回该序号之前最近的一页。页内始终按提交序号正序排列。响应 data 为 `items`、`hasMore`、`nextBeforeSequenceNo`（无更多时为 null），不含失败回合的 AI 原文。

实例详情 `recentEvents` 同样为最近 20 条，另返回 `hasEarlierEvents` 和 `nextBeforeSequenceNo`，供页面加载更早记录。翻页不会改变或重新推断权威快照。

### 8.2 `POST /instances/{instanceId}/complete`

前提：当前快照满足绑定情景版本的完成规则；不能只凭历史 `ready_to_complete` 标记放行。

行为：

1. Runtime 校验并在同一事务中更新生命周期、快照、递增版本，保存 `INSTANCE_COMPLETED` 事件；重复完成返回冲突
2. 触发生成并保存 `learning_feedbacks`（可异步，但接口可阻塞等待 V1 简化）
3. 返回反馈摘要

若条件不满足：`CONFLICT` / 业务错误码。

### 8.3 `GET /instances/{instanceId}/feedback`

响应 `data`：

```json
{
  "status": "generated",
  "goalCompletionSummary": "You checked in and received the room key.",
  "strengths": ["Clear greeting", "Provided name politely"],
  "improvements": [
    {
      "original": "Give me key",
      "suggestion": "Could I have my room key, please?",
      "reason": "More polite request"
    }
  ],
  "disclaimer": "本反馈由 AI 辅助生成，仅供练习参考，不作为正式考试成绩。"
}
```

若反馈尚未生成、处理中或失败：返回 `status=pending|processing|failed`，**不影响**已完成实例的世界状态。GET 不触发生成。

### 8.4 `POST /instances/{instanceId}/feedback/retry`

恢复入口，无请求体，响应同 GET feedback。仅实例所有者且生命周期为 completed 时允许调用；未完成返回 CONFLICT。已生成反馈复用，失败/尚未生成反馈尝试生成，处理中返回当前状态，过期处理允许接管。反馈写入校验本次 generation token，不重复执行完成操作，也不修改快照或新增事件。前端提供“检查/重新生成反馈”。

---

## 9. 与表 / 模块的对应

| API | 主写/读表 | 主模块 |
|-----|-----------|--------|
| register/login | `users` | `user` |
| scenarios | `scenarios`, `scenario_versions` | `scenario` |
| create/get instances | `learning_instances`, `instance_states`, `committed_events` | `instance` + `runtime` |
| turns | `interaction_turns`, `instance_states`, `committed_events`, `ai_call_logs` | `interaction` + `runtime` + `ai` |
| feedback | `learning_feedbacks` | `feedback` |

---

## 10. 本阶段明确不做的 API

- 管理端用户启停、情景编辑发布
- 自定义开放世界 / 插件
- 语音上传与发音评分
- 社交、多人、排行榜
- 完整 OpenAPI 全量资源 CRUD

演示所需情景数据可通过数据库种子或手工 SQL 准备。

---

## 11. 垂直切片建议实现顺序

1. register / login  
2. GET scenarios（种子数据）  
3. POST/GET instances（创建与恢复）  
4. POST turns（同步 Commit 主路径）  
5. GET events  
6. complete + GET feedback  

完成以上即可进入编码骨架与垂直切片，不必等管理端 API。

---

## 12. 待确认问题

1. 是否同意互动主契约先同步 HTTP，SSE 仅作可选增强？
2. 是否同意本阶段 13 个核心接口足够支撑编码第一刀？
3. 是否同意管理端 API 继续后置，情景先用种子数据？

---

## 13. 独立句子纠错

| 接口 | 请求 | 成功结果 |
|---|---|---|
| `POST /corrections` | `{ "clientRequestId": "UUID", "text": "I has a reservation." }` | `id`、`originalText`、`correctedText`、`explanation`、`source`、`createdAt` |
| `GET /corrections` | 可选 `beforeId`，省略时读取最新一页 | 本人记录 `items`、下一页游标 `nextBeforeId`，每页最多 20 条 |

接口使用 JWT。后端校验原句和结构化模型结果后保存，失败时前端保留原句供重试。同一用户以相同请求编号和原句重试时，已保存的结果直接返回。编号与原句不匹配时返回 `IDEMPOTENCY_CONFLICT`。模型暂不可用或返回结果无效时返回 `AI_UNAVAILABLE`。模拟模式支持页面中的示例句，其他句子使用真实模型处理。

## 14. 个人资料和后台管理

| 接口 | 用途 |
|---|---|
| `GET /users/me` | 查看本人用户名、角色、邮箱和注册时间 |
| `PUT /users/me` | 修改本人邮箱。空值清除邮箱，已占用的邮箱返回冲突 |
| `GET /admin/users?page=1` | 分页查看用户编号、用户名、角色、状态和注册时间 |
| `GET /admin/scenarios?page=1` | 分页查看草稿、已发布和已下架情景 |
| `GET /admin/scenarios/{id}` | 查看当前版本及可编辑的情景配置 |
| `POST /admin/scenarios` | 新建草稿并保存首个版本 |
| `PUT /admin/scenarios/{id}` | 依据 `versionId` 检查编辑冲突，保存新版本 |
| `PUT /admin/scenarios/{id}/status` | 发布或下架情景 |

个人资料接口从 JWT 取用户编号。后台接口同时校验签发的身份和数据库中的当前管理员角色。账号列表每页最多 20 条。情景下架后，已创建的会话继续读取绑定版本。

## 15. 水平测试

| 接口 | 用途 |
|---|---|
| `GET /level-tests/latest` | `unfinished` 表示有没有未完成的测试，`latest` 是最近一次结果 |
| `POST /level-tests` | 开始测试；有未完成的测试时返回它当前的一段 |
| `POST /level-tests/{testId}/stages/{stage}` | 交一段答案 `{ "answers": [0, null, 2], "listening": true }`，返回下一段 `paper` 或最终 `result` |

一次测试分三段，第一段 10 题，后两段各 8 题。`answers` 按题目顺序给出选项下标，`null` 表示留空。

1. 第一段：A1–C1 每级 2 道选词题。答对 0–3 题从 A1 开始，4–5 题从 A2 开始，6–7 题从 B1 开始，8 题从 B2 开始，9–10 题从 C1 开始。
2. 第二段：同一级的 1 则通知、1 篇短文（5 个空）和 2 段对话。
3. 第三段：题型相同。第二段答对 75% 及以上升一级，不到 50% 降一级，其余留在原级。

第二、三段中，同级的题合并计算，答对 65% 及以上的最高一级就是结果；都没有达到时，结果比所测最低的一级再低一级，最低为 A1。C1 是最高一级，表示 C1 及以上，不单独区分 C2。`listening` 为 `false` 时，这一段的对话题不计分，后面也不再出现。抽题时先选该用户见得最少的题，同一次测试不会重复出现同一篇材料。

正确答案和解析只在测试完成后返回。重复提交已交过的一段不会改变答案，只返回当前进度。


## Document History

| Date | Change |
|------|--------|
| 2026-07-21 | 创建 Draft：仅核心学习者流程 API |
