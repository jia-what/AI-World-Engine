# 接口说明

前端和后端之间的 91 个接口，以及主要流程中后端做了什么。表结构见 [schema.sql](../backend/src/main/resources/db/schema.sql)。

- [约定和错误码](#2-约定)
- [全部接口](#3-全部接口)
- 学习者：[账号](#4-认证)、[情景](#5-情景只读)、[对话](#7-核心互动提交英文行动)、[小结](#8-历史完成与反馈)、[提示与过关](#12-对话提示与过关)、[难度](#13-对话难度)、[评分和推荐](#16-评分错误归类和推荐下一关)、[水平测试](#11-水平测试)、[复习](#20-预习生词点评和复习)
- 管理员：[新建情景](#14-新建与编辑情景)、[地图](#19-签到和闯关地图)、[题库、公告、设置和日志](#17-后台题库公告设置和操作日志)

## 1. 说明

接口统一以 `/api/v1` 开头。除了 `/auth` 开头的和注明“免登录”的，都要带登录令牌；`/admin` 下的只有管理员能用。

## 2. 约定

### 2.1 基础

| 项 | 约定 |
|----|------|
| Base URL | `/api/v1` |
| 数据格式 | JSON |
| 认证 | 登录后使用 `Authorization: Bearer <JWT>` |
| 时间 | ISO-8601 |
| 编号 | 数据库主键，长整型 |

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

### 2.3 常见错误码

| code | 含义 |
|------|------|
| `UNAUTHORIZED` | 未登录或 token 无效 |
| `FORBIDDEN` | 无权访问他人实例 |
| `VALIDATION_ERROR` | 参数不合法 |
| `NOT_FOUND` | 资源不存在 |
| `SCENARIO_NOT_PUBLISHED` | 情景不可用 |
| `INSTANCE_NOT_ACTIVE` | 非进行中，不能提交互动 |
| `IDEMPOTENCY_CONFLICT` | 同一个提交编号带了不同的内容 |
| `TURN_PROCESSING`、`TURN_RETRYABLE` | 这句话还在处理、结果暂时无法确认，用原编号重试 |
| `GOAL_REACHED` | 任务已经全部完成，补充互动也用完了 |
| `AI_UNAVAILABLE` | 模型调用失败/超时 |
| `PROPOSAL_REJECTED` | 提案未通过校验，状态未改 |
| `CONFLICT` | 状态冲突（如重复完成） |
| `STEP_LOCKED` | 这一关在闯关地图上还没解锁 |
| `SENSITIVE_WORD` | 用户名或输入的句子里有不当用词 |
| `AI_DAILY_LIMIT` | 这个账号今天的 AI 用量到上限，明天恢复 |
| `SERVICE_UNAVAILABLE` | 数据库或 Redis 暂时连不上（HTTP 503），稍后重试 |
| `SIGN_UP_CLOSED` | 管理员关闭了注册 |
| `SCENARIO_IN_USE` | 情景发布过、有人练过或在大地图上，不能删除 |
| `QUESTION_USED` | 有人做过这组题，只能停用 |
| `QUESTION_NEEDED` | 停用、删除或改难度后，这一难度的这类题不够组成一次水平测试 |

## 3. 全部接口

**账号**（12 个）

| 方法 | 路径 | 用途 |
|---|---|---|
| GET | `/auth/options` | 是否开放注册 |
| GET | `/auth/captcha` | 取一张图形验证码 |
| POST | `/auth/email-code` | 发送注册或找回密码的邮箱验证码 |
| POST | `/auth/register` | 注册 |
| POST | `/auth/login` | 登录，返回 JWT |
| POST | `/auth/password-reset` | 凭邮箱验证码重设密码 |
| GET | `/users/me` | 个人资料 |
| PUT | `/users/me` | 修改邮票和每日目标 |
| PUT | `/users/me/tour` | 结束新人引导 |
| POST | `/users/me/email-code` | 向新邮箱发送验证码 |
| PUT | `/users/me/email` | 更换邮箱 |
| PUT | `/users/me/password` | 修改密码 |

**情景、地图和签到**（11 个）

| 方法 | 路径 | 用途 |
|---|---|---|
| GET | `/scenarios` | 已上架的情景（免登录） |
| GET | `/scenarios/{scenarioId}` | 情景详情（免登录） |
| GET | `/scenarios/{id}/prep` | 预习素材 |
| GET | `/my/scenarios` | 自建情景列表和剩余次数 |
| POST | `/my/scenarios` | 用一句话写一个情景 |
| DELETE | `/my/scenarios/{id}` | 删除自建情景 |
| GET | `/study-map` | 闯关地图和每一关的状态 |
| GET | `/study-map/next` | 推荐下一关 |
| POST | `/study-map/{scenarioId}` | 进入一关：继续、回看或重新开始 |
| GET | `/checkins` | 签到日历 |
| POST | `/checkins` | 签到 |

**对话**（16 个）

| 方法 | 路径 | 用途 |
|---|---|---|
| POST | `/instances` | 开始一次对话 |
| GET | `/instances` | 我的练习记录 |
| GET | `/instances/stats` | 练习和纠错的总数 |
| GET | `/instances/{instanceId}` | 对话的当前状态，用于恢复 |
| POST | `/instances/{instanceId}/pause` | 暂停 |
| POST | `/instances/{instanceId}/resume` | 继续 |
| POST | `/instances/{instanceId}/abandon` | 放弃 |
| POST | `/instances/{instanceId}/complete` | 完成并判断是否过关 |
| POST | `/instances/{instanceId}/turns` | 说一句话（核心接口） |
| GET | `/instances/{instanceId}/events` | 对话历史 |
| GET | `/instances/{instanceId}/feedback` | 小结和评分 |
| POST | `/instances/{instanceId}/feedback/retry` | 重新生成小结 |
| GET | `/instances/{instanceId}/coaching` | 已用的提示和点评 |
| POST | `/instances/{instanceId}/hints` | 思路和句子开头 |
| POST | `/instances/{instanceId}/hints/example` | 完整例句 |
| POST | `/instances/{instanceId}/events/{sequenceNo}/comment` | 点评一句话 |

**纠错、生词和复习**（12 个）

| 方法 | 路径 | 用途 |
|---|---|---|
| POST | `/corrections` | 句子纠错 |
| GET | `/corrections` | 纠错本 |
| DELETE | `/corrections/{id}` | 从纠错本删除，复习卡片一起删掉 |
| POST | `/corrections/{id}/review` | 加入复习 |
| DELETE | `/corrections/{id}/review` | 移出复习 |
| GET | `/vocabulary` | 生词本 |
| POST | `/vocabulary` | 添加生词 |
| PUT | `/vocabulary/{id}` | 编辑生词 |
| DELETE | `/vocabulary/{id}` | 删除生词 |
| GET | `/reviews/summary` | 今天到期的生词和句子各有多少 |
| GET | `/reviews/today` | 今天要复习的内容 |
| POST | `/reviews/{cardId}/check` | 对照答案 |
| POST | `/reviews/{cardId}/rating` | 自评，安排下次日期 |

**水平测试、分析和公告**（8 个）

| 方法 | 路径 | 用途 |
|---|---|---|
| GET | `/level-tests/latest` | 最近一次测试结果 |
| POST | `/level-tests` | 开始或接着测试 |
| POST | `/level-tests/{id}/stages/{stage}` | 交一段答案 |
| DELETE | `/level-tests/unfinished` | 放弃未完成的测试 |
| GET | `/analytics` | 学习分析 |
| GET | `/analytics/today` | 今天的进度 |
| GET | `/notices` | 正在显示的公告 |
| POST | `/notices/{id}/read` | 公告记为看过 |

**管理员**（31 个）

| 方法 | 路径 | 用途 |
|---|---|---|
| GET | `/admin/scenarios` | 情景列表 |
| POST | `/admin/scenarios` | 新建情景 |
| GET | `/admin/scenarios/generate` | 是否接入了模型 |
| POST | `/admin/scenarios/generate` | 由 AI 起草情景 |
| GET | `/admin/scenarios/{id}` | 情景详情 |
| PUT | `/admin/scenarios/{id}` | 编辑，保存为新版本 |
| DELETE | `/admin/scenarios/{id}` | 删除草稿 |
| PUT | `/admin/scenarios/{id}/status` | 上架、下架 |
| GET | `/admin/scenarios/{id}/prep` | 预习素材 |
| PUT | `/admin/scenarios/{id}/prep` | 保存预习素材 |
| GET | `/admin/study-map` | 整张大地图 |
| PUT | `/admin/study-map` | 保存大地图 |
| GET | `/admin/questions` | 题库 |
| POST | `/admin/questions` | 新建一组题 |
| PUT | `/admin/questions/{ref}` | 编辑一组题 |
| PUT | `/admin/questions/{ref}/active` | 停用、启用 |
| DELETE | `/admin/questions/{ref}` | 删除没人做过的题 |
| GET | `/admin/questions/template` | 下载导入模板 |
| GET | `/admin/questions/export` | 导出题库 |
| POST | `/admin/questions/import` | 导入题库 |
| GET | `/admin/users` | 用户列表 |
| GET | `/admin/users/export` | 导出用户名单 |
| PUT | `/admin/users/{id}/status` | 停用、启用账号 |
| GET | `/admin/analytics` | 数据统计 |
| GET | `/admin/notices` | 公告列表 |
| POST | `/admin/notices` | 发布公告 |
| PUT | `/admin/notices/{id}` | 编辑公告 |
| DELETE | `/admin/notices/{id}` | 删除公告 |
| GET | `/admin/settings` | 系统设置 |
| PUT | `/admin/settings` | 修改系统设置 |
| GET | `/admin/logs` | 操作日志 |

## 4. 认证

### 4.1 接口

| 接口 | 前端提交 | 返回 |
|---|---|---|
| `GET /auth/options` | — | `signUpOpen`，是否开放注册 |
| `GET /auth/captcha` | — | `id` 和图片 `image`（data URL）。答案只在后端 |
| `POST /auth/email-code` | `purpose`（`register` 或 `reset`）、`email`、`captchaId`、`captcha` | `mailed`，没有配置发信邮箱时为 `false`，验证码在后端日志里 |
| `POST /auth/register` | `username`、`password`、`email`、`code` | `userId`、`username`、`role` |
| `POST /auth/login` | `username`、`password`、`captchaId`、`captcha` | `accessToken`、`tokenType`、`expiresIn` 和 `user` |
| `POST /auth/password-reset` | `email`、`code`、`password` | `username` |
| `POST /users/me/email-code` | `email`（新邮箱，需登录） | `mailed` |
| `PUT /users/me/email` | `email`、`code`、`password`（现在的密码，需登录） | 个人资料 |

### 4.2 后端的处理

**图形验证码**：随机 4 个字符，后端画成带干扰线的图片，答案以 `id` 为键保存 5 分钟。核对时先取出并删除，所以无论对错，一张图只能用一次；不对返回 `CAPTCHA_WRONG`，前端换一张新图。

**邮箱验证码**

1. 核对图形验证码，防止程序批量发信。
2. 检查频率：同一邮箱 60 秒内只能发一次（`CODE_TOO_SOON`），每天最多 10 次（`CODE_TOO_MANY`）。
3. 注册和更换邮箱时，已被使用的邮箱返回 `EMAIL_ALREADY_IN_USE`。找回密码时，没有注册过的邮箱得到同样的成功回答，但不发信，避免被用来探测谁注册过。
4. 生成 6 位数字，保存 10 分钟并寄出。寄信失败返回 `MAIL_FAILED`，可以马上重发；找回密码时在后台寄信，不等结果，否则从快慢就能看出邮箱有没有注册过。
5. 使用时输错 5 次即作废，用过一次也作废，不对返回 `CODE_WRONG`。每种用途的验证码互不通用。

**登录**：先核对图形验证码，再查这个账号的错误次数。15 分钟内错 5 次后返回 `PASSWORD_LOCKED`，此时正确的密码也不能登录；凭邮箱重设密码可以立即解除。不存在的用户名按同样规则处理，回答也一样。密码以 BCrypt 摘要保存，核对成功后签发 24 小时有效的 JWT。

**重设密码**：核对邮箱验证码后保存新摘要，并把 `token_version` 加一，之前签发的 JWT 全部失效。

这些短期数据通过 `ShortLivedStore` 接口保存，由 `app.store` 决定放在哪里：`memory`（默认，直接用 jar 启动时）放在内存里，后端重启后清空；`redis`（用 Docker 部署时）放在 Redis 里，到期自动删除，重启后还在。计数和设置到期时间用一段脚本一次完成，不会出现永远不过期的计数。

**每个请求**：从 JWT 取出用户编号，再核对账号有没有停用、令牌版本对不对。用 Redis 时这一步读缓存（保留 1 分钟），停用账号、修改或重设密码后立即作废。情景列表和系统设置也用同样的方式缓存。数据改动时，缓存键先换成 5 秒的占位标记再允许重新写入，这样改动前读到旧数据的请求不会把旧数据写回去。Redis 连不上时，这些内容直接从数据库读。

## 5. 情景（只读）

### 5.1 `GET /scenarios`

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

只返回已上架（`published`）的情景，按大地图上的顺序排列。`place` 是情景所在的建筑，页面用它选择图片。已放上地图的情景另有 `chapter`（第几章，从 1 开始）和 `chapterTitle`（章名），没放上地图的排在最后，不带这两项。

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

聊天边界、小插曲和完成条件不在返回内容里。

## 6. 学习实例与恢复

### 6.1 `POST /instances`

请求：

```json
{
  "scenarioId": 10,
  "level": "B1"
}
```

行为：

- 绑定当前发布的 `scenario_version`
- `level` 是学习者选的难度，A1 到 C1；不传时取情景的建议难度。见[对话难度](#13-对话难度)
- 初始化 `learning_instances` + `instance_states` + 创建事件
- 返回开场展示与当前状态摘要

响应 `data`：

```json
{
  "instanceId": 1001,
  "scenarioId": 10,
  "scenarioVersionId": 55,
  "level": "B1",
  "lifecycleStatus": "active",
  "stateVersion": 0,
  "openingText": "Welcome to the Grand Hotel...",
  "communicationGoal": "Successfully check in and get the room key",
  "taskProgress": {},
  "facts": {}
}
```

### 6.2 `GET /instances`

可选参数为 `status=active|paused|completed|abandoned` 、从 1 开始的 `page` 和每页条数 `size`（1–20，默认 20）。按最近互动时间倒序，同一时间按实例编号倒序。返回 `items` 和当前筛选下的总数 `total`。记录包含 `instanceId`、`scenarioTitle`、`level`、`lifecycleStatus`、`startedAt`、`lastInteractedAt`、`completedAt`。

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
  "level": "B1",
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
| `inputText` | 必填，最多 1000 个字符 |

**后端的处理顺序：**

1. 核对这次练习属于本人、正在进行，检查用词，在 `interaction_turns` 记下这一句，状态 `processing`。
2. `WorldRuntime` 把情景、难度、当前进度和最近的对话交给模型。
3. 模型返回回复和建议的进度变化，这只是提案，不直接写入。
4. `ProposalValidator` 检查提案：字段是否认识、任务是否存在、类型对不对、有没有把已完成的任务改回未完成。
5. 通过后在一个事务里保存事件、更新 `instance_states`、把这一句标为 `committed`。任何一步失败都全部撤销。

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

此时学习进度和已有的对话保持不变，这一句在 `interaction_turns` 标为 `failed`，调用记在 `ai_call_logs`。

#### 重复提交

1. 前端为每句话生成一个 `clientTurnKey`。网络断开时保留原文和编号，刷新后用同一个编号重试。
2. 编号已经处理完：直接返回原来的回复，不会再调用模型，也不会记两次进度。
3. 编号相同但内容不同：返回 `IDEMPOTENCY_CONFLICT`。
4. 还在处理：返回 `TURN_PROCESSING`。超过 180 秒（模型超时设得更长时随之延长）仍没有结果，才允许重新处理。
5. 每次处理都有自己的 `attempt_token`，保存时一并核对，所以迟到的旧结果不能覆盖新的。

## 8. 历史、完成与反馈

### 8.1 `GET /instances/{instanceId}/events`

查询参数：`limit`（默认 20，最大 20），可选 `beforeSequenceNo`（非负序号，排他游标）。

无游标时返回最近一页；有游标时返回该序号之前最近的一页。页内始终按提交序号正序排列。响应 data 为 `items`、`hasMore`、`nextBeforeSequenceNo`（无更多时为 null），不含失败回合的 AI 原文。

实例详情 `recentEvents` 同样为最近 20 条，另返回 `hasEarlierEvents` 和 `nextBeforeSequenceNo`，供页面加载更早记录。翻页不会改变或重新推断权威快照。

### 8.2 `POST /instances/{instanceId}/complete`

前提：当前快照满足绑定情景版本的完成规则；不能只凭历史 `ready_to_complete` 标记放行。

行为：

1. Runtime 校验并在同一事务中更新生命周期、快照、递增版本，保存 `INSTANCE_COMPLETED` 事件；重复完成返回冲突
2. 生成小结和四项评分，保存到 `learning_feedbacks`、`learning_scores`
3. 返回小结（格式同 8.3），另有 `first` 表示这是不是第一次完成。是否过关用 `GET /instances/{instanceId}` 的 `passed` 查看

若条件不满足：`CONFLICT` / 业务错误码。

### 8.3 `GET /instances/{instanceId}/feedback`

响应 `data`：

```json
{
  "status": "generated",
  "goalCompletionSummary": "你顺利办好了入住，拿到了房卡。",
  "strengths": ["一开口先打招呼，再说事情。"],
  "improvements": [
    {
      "type": "tone",
      "original": "Give me the key.",
      "suggestion": "Could I have the key, please?",
      "explanation": "直接说 give me 像在下命令，用 Could I …, please? 更客气。"
    }
  ],
  "scores": [
    { "skill": "grammar", "stars": 5, "reason": "时态和冠词都用对了。" },
    { "skill": "words", "stars": 4, "reason": "用词准确，可以再丰富一些。" },
    { "skill": "tone", "stars": 3, "reason": "有 1 句话说得太直接。" },
    { "skill": "tasks", "stars": 5, "reason": "4 个任务都完成了，没有看例句。" }
  ],
  "source": "llm",
  "disclaimer": "评分由系统自动给出，只供练习参考，不是正式的考试成绩，也不影响过关。"
}
```

若反馈尚未生成、处理中或失败：返回 `status=pending|processing|failed`，**不影响**已完成实例的世界状态。GET 不触发生成。评分和错误归类的处理过程见第 16 节。

### 8.4 `POST /instances/{instanceId}/feedback/retry`

恢复入口，无请求体，响应同 GET feedback。仅实例所有者且生命周期为 completed 时允许调用；未完成返回 CONFLICT。已生成反馈复用，失败/尚未生成反馈尝试生成，处理中返回当前状态，过期处理允许接管。反馈写入校验本次 generation token，不重复执行完成操作，也不修改快照或新增事件。前端提供“检查/重新生成反馈”。

## 9. 独立句子纠错

| 接口 | 请求 | 成功结果 |
|---|---|---|
| `POST /corrections` | `{ "clientRequestId": "UUID", "text": "I has a reservation." }` | `id`、`originalText`、`correctedText`、`explanation`、`errorType`（句子没有改动时为 null）、`source`、`createdAt`、`inReview` |
| `GET /corrections` | 可选从 1 开始的 `page` 、每页条数 `size`（1–20，默认 20）和错误类型 `type` | 本人记录 `items`（新的在前）、总数 `total` 和每种类型的句数 `types` |

接口使用 JWT。后端校验原句和结构化模型结果后保存，失败时前端保留原句供重试。同一用户以相同请求编号和原句重试时，已保存的结果直接返回。编号与原句不匹配时返回 `IDEMPOTENCY_CONFLICT`。模型暂不可用或返回结果无效时返回 `AI_UNAVAILABLE`。模拟模式支持页面中的示例句，其他句子使用真实模型处理。

## 10. 个人资料和后台管理

| 接口 | 用途 |
|---|---|
| `GET /users/me` | 查看本人用户名、角色、邮箱（遮住中间几位）、注册时间、邮票 `stamp` 和每天的目标 `dailyTurns`、`dailyReviews` |
| `PUT /users/me` | 修改本人的邮票和目标（各 1–100）。邮箱用第 4 节的接口更换 |
| `PUT /users/me/password` | 用 `currentPassword` 验证后改为 `newPassword`，返回新的 `accessToken`；原密码不对返回 `WRONG_PASSWORD` |
| `GET /analytics/today` | 今天的对话轮数和复习次数、对应目标、待复习数量 `dueReviews` 和累计学习天数 `studyDays` |
| `GET /admin/users?page=1&filter=&keyword=` | 分页查看用户名、邮票、角色、状态、注册时间、练习次数和最近学习日期。`filter` 可选 `learner`、`admin`、`disabled`，`counts` 给出各筛选项的数量 |
| `GET /admin/scenarios?page=1&status=&keyword=` | 分页查看情景及其地图建筑、预习条数、练习次数和是否已放上大地图（`onMap`）。`status` 可选 `draft`、`published`、`archived`，`counts` 给出各状态的数量 |
| `GET /admin/scenarios/{id}` | 查看当前版本及可编辑的情景配置 |
| `POST /admin/scenarios` | 新建草稿并保存首个版本 |
| `PUT /admin/scenarios/{id}` | 依据 `versionId` 检查编辑冲突，保存新版本 |
| `PUT /admin/scenarios/{id}/status` | 发布或下架情景 |
| `DELETE /admin/scenarios/{id}` | 删除从没发布过、也没人练过的草稿，见第 17 节 |

个人资料接口从 JWT 取用户编号。JWT 带有账号的 `token_version`，修改密码会使它加一，之前签发的令牌随即失效。后台接口同时校验签发的身份和数据库中的当前管理员角色。账号列表每页最多 20 条。情景下架后，已创建的会话继续读取绑定版本。

## 11. 水平测试

| 接口 | 用途 |
|---|---|
| `GET /level-tests/latest` | `unfinished` 表示有没有未完成的测试，`latest` 是最近一次结果 |
| `POST /level-tests` | 开始测试；有未完成的测试时返回它当前的一段 |
| `DELETE /level-tests/unfinished` | 放弃未完成的测试，删除这次的作答，以前的结果保留；没有未完成的测试时也返回成功 |
| `POST /level-tests/{testId}/stages/{stage}` | 交一段答案 `{ "answers": [0, null, 2], "listening": true }`，返回下一段 `paper` 或最终 `result` |

一次测试分三段，第一段 10 题，后两段各 8 题。`answers` 按题目顺序给出选项下标，`null` 表示留空。

1. 第一段：A1–C1 每级 2 道选词题。答对 0–3 题从 A1 开始，4–5 题从 A2 开始，6–7 题从 B1 开始，8 题从 B2 开始，9–10 题从 C1 开始。
2. 第二段：同一级的 1 则通知、1 篇短文（5 个空）和 2 段对话。
3. 第三段：题型相同。第二段答对 75% 及以上升一级，不到 50% 降一级，其余留在原级。

第二、三段中，同级的题合并计算，答对 65% 及以上的最高一级就是结果；都没有达到时，结果比所测最低的一级再低一级，最低为 A1。C1 是最高一级，表示 C1 及以上，不单独区分 C2。`listening` 为 `false` 时，这一段的对话题不计分，后面也不再出现。抽题时先选该用户见得最少的题，同一次测试不会重复出现同一篇材料。

正确答案和解析只在测试完成后返回，没有作答的题 `answer` 和 `explanation` 为 `null`。重复提交已交过的一段不会改变答案，只返回当前进度。

## 12. 对话提示与过关

- `POST /instances/{instanceId}/hints`：返回当前任务的思路 `hint` 和句子开头 `starter`，不限次数，不影响过关。例句没有看过时 `example` 为空
- `POST /instances/{instanceId}/hints/example`：查看当前任务的完整例句，并记下这个任务看过例句。没有例句时返回 `NOT_FOUND`
- 两个接口和 `GET /instances/{instanceId}/coaching` 都返回 `help`：`usedTasks` 是看过例句的任务，`limit` 是过关最多可看的任务数，`free` 表示这个情景以前在同样或更高的难度过关
- 过关条件：看过例句的任务数不超过上限。A1 是总数的一半加 1（至少留一个任务自己完成），A2 和 B1 是一半，B2 是四分之一，C1 是 0，都向下取整。按任务计算，同一任务反复看只算一个。`free` 为真时不受限制，已经过的关不会收回
- 完成练习时在同一事务中写入 `learning_instances.passed`。超出限制仍可完成并得到反馈，但 `passed` 为 `false`，闯关地图不解锁下一关

## 13. 对话难度

难度写在 `learning_instances.level`，一次练习中不变。情景和任务不随难度变化，变化的是下面几项：

| 难度 | 每句最多词数 | 每次回复最多词数 | AI 怎么聊 |
|---|---|---|---|
| A1 | 10 | 25 | 一次只问一件事，听不懂就换更简单的说法或给两个选项 |
| A2 | 14 | 40 | 一次一个简单问题，没听懂会换个说法 |
| B1 | 20 | 60 | 问开放问题，追问理由或细节 |
| B2 | 28 | 80 | 追问、表示怀疑，加一个小意外 |
| C1 | 40 | 120 | 反驳，加一个需要应对的突发问题 |

- A1 到 B2 允许偶尔用一个高一级的词。规则定义在 `DialogueLevel`，每一轮都随系统提示词发送，并在用户消息末尾重复一次
- 回复超出词数上限 20% 以上时，把原回复连同上限发回模型，要求换成更短更简单的说法，最多一次。只采用新的文字，任务进度以第一次回复为准；第二次失败或没有变短时保留第一次的回复。第一次调用已超过时限的一半时不再重说
- 只有英语算数：整句是其他文字时，模型得知自己“没听懂”，请学习者用英语说；后端也会丢掉这一轮的任务进度。英语句子里夹名字或一两个外语词不受影响，规则在 `EnglishText`。法语这类同样用拉丁字母的语言只能靠模型分辨
- 对方先回应学习者说的话，再问最多一个问题；不替学习者说答案，也不要求复述
- 程序只检查句子和回复的长度，用词是否合适由模型按提示词控制
- 提示和学习反馈也使用这次练习的难度

`POST /study-map/{scenarioId}` 的请求体 `{ "level": "B1" }` 可省略：

- 有进行中的练习：难度相同或省略时继续；难度不同时放弃原练习，按新难度重新开始
- 已过关且省略难度：返回最近一次过关的练习，用于回看
- 其他情况：按所选难度新建练习

情景中按难度准备的内容分三档：`basic`（A1、A2）、`middle`（B1、B2）、`high`（C1）。

- 开场白：取所选难度那一档；没有时用建议难度那一档
- 预习：`GET /scenarios/{id}/prep?level=B1` 只返回该档和不分难度（`band` 为 `null`）的素材，不传 `level` 时返回全部
- 小插曲：B1 及以上的练习按练习编号从 `surprises` 中固定选一个发给模型，同一次练习中不变；A1、A2 不发

`GET /study-map` 的每一关带有 `level`（进行中练习的难度）、`runningId`（进行中练习的编号）和 `passedLevels`（通过的难度）。任一难度过关即解锁下一关。

## 14. 新建与编辑情景

| 接口 | 用途 |
|---|---|
| `GET /admin/scenarios/generate` | `{ "sample": true }` 表示没有接入模型，起草只会返回固定示例 |
| `POST /admin/scenarios/generate` | 起草情景和预习素材，存为草稿。请求体 `{ "title": "银行开户", "idea": "第一次去银行开账户", "place": "interview" }`，`place` 可省略 |
| `POST /admin/scenarios`、`PUT /admin/scenarios/{id}` | 保存管理员填写的内容 |

草稿 `draft` 的主要字段：

```json
{
  "difficulty": "A2",
  "openings": { "basic": "Hello!", "middle": "Good morning. How can I help?", "high": "Do take a seat." },
  "boundary": "只聊开户和手续费，不推荐理财产品。",
  "surprises": ["打印机坏了，要等十分钟。"],
  "tasks": [
    { "key": "askedFee", "label": "询问手续费", "description": "学习者问到了手续费", "example": "Is there a monthly fee?", "optional": false }
  ]
}
```

- `difficulty` 是建议难度，它所在那一档的开场白必填，其余两档可省略
- 任务 1 到 6 个，至少一个必做；新任务的 `key` 传 `null`，由服务端分配，之后不变
- 规则、初始状态和完成条件由 `ScenarioRules` 从这些字段生成，接口不再收发 JSON 设定。旧版本中没有对应字段的设置在保存时保留
- 模型返回的内容和手工填写的内容用同样的规则检查，不合格时返回 `AI_UNAVAILABLE`，不会写入数据库
- 名称至少 2 个字且不能全是数字或符号，`idea` 至少 8 个字，否则返回 `VALIDATION_ERROR`，不调用模型
- 模型认为内容无法变成一段对话时返回 `IDEA_UNCLEAR`，`message` 说明缺什么，不保存草稿

## 15. AI 调用的用量、记录和用词检查

对话、小结、提示、纠错、起草情景都经过同一个入口 `AiCalls`：

1. 查这个账号当天的调用次数，达到系统设置里的上限（没有设置过时用 `app.ai.daily-limit`，默认 200，0 为不限）时返回 `AI_DAILY_LIMIT`，不再请求模型。
2. 请求模型，记下耗时和模型服务返回的 token 用量。回复太难需要重写时，两次的用量加在一起。
3. 写入 `ai_call_logs`。记录失败只留一条警告，不影响学习者拿到结果。

`GET /admin/analytics` 的 `aiKinds` 按用途给出次数、失败、平均耗时和用量。

对话和纠错在请求模型前检查用词，命中词库返回 `SENSITIVE_WORD`，句子留在输入框里供修改，不产生回合；模型回复里的不当用词用星号遮住。英文按整个单词比较，中文忽略中间的空格和符号，词库在 `sensitive-words.txt`。

创建练习（`POST /instances`）和从地图进入（`POST /study-map/{scenarioId}`）使用同一个解锁检查，没有解锁时返回 `STEP_LOCKED`。

**解锁顺序**

1. 每一章的第一关和第二关一开始就开着，它们在这一章的春天岛上。
2. 从第三关起，通过上一关才会打开。顺序跟着小路走，春、夏、秋、冬四座岛首尾相接，空地跳过不算。
3. 春天岛没有房子时，从下一座有房子的岛算起。已经通过的和正在练的关，管理员搬动房子后仍然开着。

## 16. 评分、错误归类和推荐下一关

一次对话结束后的流程：

1. 前端提交 `POST /instances/{id}/complete`，没有请求体。后端先在事务里完成这次练习并判断是否过关，再生成小结，所以小结失败不影响过关。
2. `LearningFeedbackService` 把学习者说过的话编上号，连同情景、难度和任务完成情况交给模型。模型返回语法、用词、得体三项的星数和理由，以及要改的句子（句子编号、改法、错误类型、说明）。编号对不上、类型不认识或没有实际改动的条目会被丢掉，原句一律取自数据库，不采用模型复述的内容。
3. “任务完成”不交给模型，由后端计算：完成的任务数除以总数，看过例句的任务按一半算。
4. 某一项有错句时，这一项最多 4 星，避免星数和错句互相矛盾。
5. 要改的句子写入 `sentence_corrections`，同时生成复习卡片。对话中已经点评过的句子沿用原来的记录，不会重复。四项评分写入 `learning_scores`。
6. 前端用 `GET /instances/{id}/feedback` 显示四项评分、错句和说明。`source` 为 `rules` 表示没有用上模型，只按几条固定规则打分，最多 4 星（任务完成除外），页面会写明。

错误类型和所属的评分项：

| 评分项 | 错误类型 |
|---|---|
| `grammar` 语法 | `tense` 时态、`agreement` 主谓一致、`number` 单复数、`article` 冠词、`preposition` 介词、`structure` 句子结构 |
| `words` 用词 | `word` 用词、`spelling` 拼写 |
| `tone` 得体 | `tone` 语气 |
| `tasks` 任务完成 | 没有错误类型 |

`GET /study-map/next?except={scenarioId}` 推荐下一关，`except` 是刚练完的情景，可省略。返回 `scenarioId`、`title`、`place`、`island`、`skill`（针对的弱项，可空）和 `reason`，没有可推荐的返回 null。选择顺序：

1. 取最近 10 次对话四项评分的平均值，最低的一项低于 4.5 星时算作弱项。
2. 在已解锁、还没过的关里，找重点（`focus`）正好是弱项的第一关。
3. 没有的话，找已经通过、但这一项上次只有 3 星以下的情景，建议再练一次。
4. 都没有时，推荐聊到一半的或地图上下一个可以练的关。

推荐只是建议，不改变解锁顺序。情景的重点由管理员在编辑页选择（`focus`：`grammar`、`words`、`tone` 或 null），AI 起草情景时也会给出。

`GET /analytics` 增加 `skills`（四项最近 10 次的平均星数和次数）和 `mistakes`（每种错误的句数和最近一个例子）。

## 17. 后台：题库、公告、设置和操作日志

所有接口都在 `/admin` 下，只有管理员能用（学习者读公告的两个除外）。

| 接口 | 用途 |
|---|---|
| `GET /admin/questions?page=1&level=&kind=&filter=&keyword=` | 分页查看题库，每页 12 组。`filter` 可选 `active`、`stopped` |
| `POST /admin/questions`、`PUT /admin/questions/{ref}` | 新建、编辑一组题。编辑返回 `true` 表示旧题已停用、改好的存为新题 |
| `PUT /admin/questions/{ref}/active` | 停用或重新启用 |
| `DELETE /admin/questions/{ref}` | 删除没人做过的题 |
| `GET /admin/questions/template`、`GET /admin/questions/export` | 下载导入模板、按当前筛选导出题库（Excel） |
| `POST /admin/questions/import` | 上传 Excel（`file`），`save=false` 只检查，`save=true` 检查通过后写入 |
| `GET /admin/users/export` | 导出用户名单（Excel），不含邮箱 |
| `GET /admin/notices`、`POST`、`PUT /{id}`、`DELETE /{id}` | 管理公告。`filter` 可选 `showing`、`waiting`、`ended` |
| `GET /notices`、`POST /notices/{id}/read` | 学习者查看正在显示的公告、记为看过 |
| `GET /admin/settings`、`PUT /admin/settings` | 查看、修改系统设置 |
| `GET /admin/logs?page=1&filter=&keyword=` | 分页查看操作日志，每页 20 条 |

**题库的流程**

1. 一组题是一道选词题，或者一篇短文、通知、对话和它下面的所有题。编号 `ref` 以 `q`（单题）或 `p`（带材料的一组）开头。
2. 新建、编辑和导入用同一套检查：难度和题型有效、题目和选项填写完整、选项不重复、答案在选项里、空格数和题数对得上。
3. 编辑时先看有没有人做过。没人做过的直接修改；做过的停用旧题、另存新题，所以以前的成绩和解析不变。内容没有变化时什么也不做。
4. 停用后如果这一类题不够组成一次测试，返回 `QUESTION_NEEDED`，不执行。

**导入的流程**

1. 前端上传文件，`save=false`。后端用 Apache POI 读出每一行，逐行检查，并和题库里已有的题比较。
2. 有问题时返回行号和原因，一道题也不写入；没有问题时返回组数和题数。
3. 管理员确认后，前端把同一个文件再传一次，`save=true`。后端重新检查，在一个事务里全部写入，中途出错则全部撤销。

单个文件最大 2 MB。文件打不开或表头不对时返回 `VALIDATION_ERROR`。

**公告的流程**

1. 编辑器支持加粗、小标题、列表、编号和链接。前端把内容拆成段落，每段由文字、是否加粗和链接组成，不提交 HTML。
2. 后端检查段落类型和长度，链接只接受 `http://` 和 `https://`。前端显示时也只生成这几种元素，所以公告里不能夹带脚本。
3. 学习者打开地图时读取 `GET /notices`，只返回在显示时间内的公告，置顶的在前。有没看过的就弹出一次，关闭后写入 `notice_reads`，之后只能从铃铛里再看。

**系统设置**

`{ "aiDailyLimit": 200, "signUpOpen": true, "dailyTurns": 10, "dailyReviews": 15, "ownScenarios": true, "ownDaily": 3 }`

设置保存在 `system_settings`，每次使用时读取，所以改完立即生效。没有改过的项使用默认值。每日目标只用于之后注册的账号。关闭注册后，索取注册验证码和注册都返回 `SIGN_UP_CLOSED`。返回里的 `aiModel` 和 `mailReady` 只说明模型和邮箱有没有配置好；密钥和授权码只在本地配置文件里，接口不返回也不能修改。

**操作日志**

新建、编辑、发布、下架、删除情景，修改预习素材、地图、题库、公告、用户状态和系统设置，以及两种导出，都会在同一个事务里写一行 `admin_logs`：谁、什么时候、做了什么、对象和变化。操作失败时日志一起撤销。日志没有修改和删除接口。

**删除草稿**

只有从没发布过、没有人练过、也不在大地图上的草稿可以删除，它的各个版本和预习素材一起删除。其余情况返回 `SCENARIO_IN_USE`，只能下架，这样学习记录始终能找到对应的情景。

`GET /admin/analytics` 的用户、活跃和练习数据只统计学习者，不含管理员自己的试练；AI 调用仍统计全部账号，因为它反映实际用量。

## 18. 新人引导和自建情景

| 接口 | 用途 |
|---|---|
| `GET /users/me` | 增加 `toured`（引导是否结束）和 `startLevel`（引导里选的难度，可空） |
| `PUT /users/me/tour` | 结束引导，看完和跳过都调用。请求体 `{ "level": "A2" }`，没选难度时传 `null` |
| `GET /my/scenarios` | 自己写的情景，以及 `limit`（最多存几个）、`open`（是否允许新建）、`daily` 和 `left`（每天几个、今天还剩几个）、`sample`（没有接入模型，只会得到固定示例） |
| `POST /my/scenarios` | 写一个新的。请求体 `{ "idea": "下周去国外租车，要问清楚保险和押金", "replaces": null }`，重写时 `replaces` 传旧情景的编号 |
| `DELETE /my/scenarios/{id}` | 删除自己的情景 |

**引导的流程**

1. 学习者打开闯关地图，前端读取 `GET /users/me`。`toured` 为 `false` 时，等地图加载和入场动画结束后显示引导。
2. 第一步选难度，或者去做水平测试。去做测试时引导不算结束，测完回到地图从第二步接着走，并显示测出的等级。
3. 后面四步依次指出第一关、任务卡片、今日目标和底部菜单。
4. 看完、跳过或按 Esc 都会调用 `PUT /users/me/tour`，之后不再自动出现，可以从头像菜单重看。重看时也从第一关讲起，结束后回到原来的进度。公告等引导结束后才弹出。
5. 默认难度的顺序：学习者上次自己选的、水平测试的结果、引导里选的、情景的建议难度。
6. `POST /instances/{id}/complete` 返回 `first`，表示这是第一次完成的对话，小结里会多一句今日复习的说明。

**自建情景的流程**

1. 学习者写一句话。后端依次检查：长度和内容、不当用词、是否允许新建、当天的次数、已存的数量。同一个人上一个还没写完时返回 `CONFLICT`。
2. 通过后走和管理员起草相同的生成过程（第 14 节），用途记为 `OWN`，同时计入每天的 AI 次数。模型写出的内容也要通过格式和用词检查。
3. 在一个事务里保存情景、版本和预习素材，直接可以练，不经过草稿。重写时新情景保存成功才移除旧的，生成失败则旧的不变。
4. 练习、评分、复习和学习记录与其他情景相同，仍用 `POST /instances` 开始。自建情景不在地图上，不解锁任何关卡，也不参与推荐。
5. 删除时，没练过的连同版本和预习素材一起删掉；练过的只从列表里移除，以前的学习记录还能看。

只有主人能看到和练习自己的情景，其他学习者访问时返回 `NOT_FOUND`。管理员可以查看、下架和恢复，不能修改内容；下架后主人能看到它被下架，但不能练。系统设置的 `ownScenarios` 控制是否允许新建，`ownDaily` 是每人每天几个；关闭后已有的照常能练。

| 错误码 | 原因 |
|---|---|
| `OWN_SCENARIOS_CLOSED` | 管理员关闭了新建 |
| `OWN_SCENARIOS_LIMIT` | 今天的次数用完了 |
| `OWN_SCENARIOS_FULL` | 已经存满 10 个 |
| `IDEA_UNCLEAR`、`SENSITIVE_WORD` | 内容写不成对话、含有不当用词 |

**对话画面**

情景的 `room` 决定对话背景和明信片正面，共 26 张，取值见 `ScenarioDraft.ROOMS`。画面按下面的顺序确定：

1. AI 生成情景时，先选地点相同的专用画面（如 `cinema`、`camp`）。
2. 没有相同的，选最接近的通用画面：室内 `parlour`、`kitchen`、`club`、`classroom`、`workshop`，室外 `yard`、`park`、`trail`。
3. `room` 为空时，前端按建筑（`place`）决定。通用小屋、磨坊等建筑各有两三张备选，按情景编号固定取一张，所以同一情景每次都相同。

管理员可以在编辑页另选一张。

**自动签到**

1. 登录后，或已登录时打开网站，页面先用 `GET /checkins` 查今天有没有签到，没有就用 `POST /checkins` 签上，并提示连续天数。
2. 网站一直开着时，过了北京时间 0 点会再签一次。
3. 同一天重复提交只算一次。右上角的签到按钮只打开日历，不需要手动签到。

## 19. 签到和闯关地图

**签到**

`GET /checkins` 返回北京时间的今天 `today`、今天是否已签 `checked`、连续天数 `streak`、累计天数 `total` 和当月日期 `monthDays`。`POST /checkins` 按服务端日期签到，返回刷新后的日历。不接受补签日期，同一天重复提交只算一次（用户编号和日期是联合主键）。连续天数从今天往前数，今天没签时从昨天往前数，遇到第一个缺的日期停止。

**地图**

一章是一张大地图，上面有春、夏、秋、冬四座岛，每座岛 6 块空地。`GET /study-map` 返回章节、岛和每一关的状态：`done` 已通过、`started` 聊到一半、`ready` 可以开始、`locked` 未解锁。解锁顺序见第 15 节。

进入一关用 `POST /study-map/{scenarioId}`。后端先锁住用户这一行，再检查有没有解锁，所以同时点两次也只会产生一次练习。

**后台的大地图**

`GET /admin/study-map` 返回整张地图、修订号 `revision` 和还没摆放的情景 `waiting`。下架的房子 `open` 为 `false`，位置保留。`PUT /admin/study-map` 一次保存整张地图：

```json
{
  "revision": 3,
  "chapters": [
    { "id": 1, "title": "启程", "islands": [
      { "title": "湖畔绿野", "houses": [{ "plot": 1, "scenarioId": 3 }] },
      { "title": "椰风海湾", "houses": [] },
      { "title": "红叶山谷", "houses": [] },
      { "title": "雪原小镇", "houses": [] }
    ] }
  ]
}
```

1. 四座岛固定按春、夏、秋、冬排列。新开辟的章节 `id` 为 `null`，没有列出的章节会被去掉，它的房子回到待摆放。
2. `revision` 是读取时的修订号，每次保存加一。和数据库里的不一致说明别人先保存过，返回 `CONFLICT`。
3. 保存前检查位置、情景和名字没有重复，并且情景已经上架或原本就在地图上。
4. 搬动房子不影响学习进度，因为是否通过由学习者自己的练习记录算出来，不存在地图里。

## 20. 预习、生词、点评和复习

**预习素材**：`GET /scenarios/{id}/prep?level=A2` 返回适合这个难度的单词 `word`、句型 `sentence` 和文化提示 `culture`。管理员用 `PUT /admin/scenarios/{id}/prep` 整份保存，带上 `revision` 检查别人有没有先改过。

**逐句点评**：`POST /instances/{instanceId}/events/{sequenceNo}/comment` 点评对话里自己说的一句话，返回改好的句子、说明和错误类型。结果存进纠错本，同一句再点只返回已有的结果。

**生词本**：`GET /vocabulary?keyword=&filter=all&page=1&size=20`，`filter` 可选 `all`、`due`（今天要浇水）、`sprout`、`leaf`、`bud`、`bloom`。单词或短语只能用英文字母、空格、连字符和撇号，每人不能重复（`WORD_ALREADY_SAVED`）。添加后立即生成一张复习卡片，删除时卡片一起删掉。

**复习的流程**

1. `GET /reviews/today?type=word` 取今天到期的卡片，`type` 可选 `word`、`correction`，不传时两种都有。返回里没有答案。
2. 学习者写出答案，`POST /reviews/{cardId}/check` 返回对不对、正确答案、说明，以及四种自评各自会排到几天后。这一步不改复习进度。
   - `matched`：和存着的答案一样。大小写、标点不算差别，`I'll` 和 `I will` 这类缩写也算一样
   - `accepted`：说法对。句子和答案不同时请模型判断，意思和语法都对就为 true，`note` 是一句中文说明。这一次计入每日 AI 次数，结果保留两小时，同一个答案不会问两次
   - 模拟模式、模型不可用、次数用完或答案不是英语时不判断，`note` 为 null，由学习者自己决定
3. 学习者自评“忘了、困难、记得、简单”，`POST /reviews/{cardId}/rating` 提交 `rating`（`again`、`hard`、`good`、`easy`）、答案和 `reviewCount`。
4. 后端用 FSRS 算出新的记忆稳定度、难度和下次日期，写回 `review_cards`，并在 `review_logs` 记一行。忘了的第二天再来，最长间隔 365 天。
5. `reviewCount` 是取卡片时的复习次数。更新时一并比较，同一张卡片在两个页面里同时提交，只有一次生效，另一次返回 `REVIEW_ALREADY_DONE`。

生词的花有四个阶段，按稳定度（还有九成把握记得的天数）划分：不到 3 天刚发芽，3 天长叶，10 天有花苞，30 天开花。
