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
