# AI Proposal Provider 设计（OpenAI 兼容）

> 文档状态：Draft（实现依据）  
> 依赖：Vertical Slice Accepted（Mock）  
> 约束：AI 只返回 Proposal，不得写入 Instance Truth  
> 最后更新：2026-07-21

---

## 1. 目的

将 `ProposalProvider` 从 Mock 扩展为可切换的真实 LLM 适配器，不破坏 Runtime 边界。

```text
WorldRuntime → ProposalProvider.propose → ProposalValidator → Commit
```

---

## 2. 切换策略

| `app.ai.provider` | Bean | 用途 |
|-------------------|------|------|
| `mock`（默认） | `MockProposalProvider` | 无 Key、离线演示 |
| `llm` | `LlmProposalProvider` | OpenAI 兼容 Chat Completions |

密钥：环境变量或 `application-local.yml`（gitignore）。

---

## 3. Proposal JSON 契约

```json
{
  "presentationText": "Role reply",
  "candidateEffects": {
    "taskProgress": { "existingKey": true },
    "facts": {},
    "completionStatus": "in_progress"
  },
  "lightweightHints": []
}
```

非法 key / 非法 status → `PROPOSAL_REJECTED`，不 Commit。  
网络/超时 → `AI_UNAVAILABLE`。

`completionStatus` 的权威不在模型：`ProposalValidator` 按情景版本的 `completion_rules_json.requiredFlags` 判定。任务条件满足则写入 `ready_to_complete`；模型写 `completed` 会被钳制为 `ready_to_complete`。实例真正完成只发生在学习者点击「完成情景」。

目标达成后允许有限补充互动：`maxExtraTurns`（默认 2）。超出后 Runtime 在调用模型前拒绝新回合（`GOAL_REACHED`），输入锁定，仅可完成情景。

---

## 5. 完成后学习反馈

完成情景时：先提交 Instance Truth（`lifecycle=completed`），再根据 `committed_events` 里的学习者原句生成 `learning_feedbacks`。

| `app.ai.provider` | 行为 |
|-------------------|------|
| `llm` | 再调一次 Chat Completions；`improvements.original` 必须能在原句中匹配，否则丢弃 |
| 失败 / `mock` | 规则回退，仍引用真实原句，禁止假例句 |

反馈失败不得回滚已完成实例（FR-043）。反馈是练习建议，不是考试成绩。

---

## 4. 配置面

```yaml
app:
  ai:
    provider: mock
    base-url: https://api.openai.com/v1
    api-key: ${AI_API_KEY:}
    model: gpt-4o-mini
    timeout-ms: 30000
    temperature: 0.4
```
