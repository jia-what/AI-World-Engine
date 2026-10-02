# 真实 LLM 联调验收清单（P1）

> 后续补充：2026-10-02 B3 已通过受控 ProposalProvider + 真实 WorldRuntime + 独立 MySQL 测试库验证，见文末。原始联调记录保留原日期和结果。

> 状态：Active  
> 起点：milestone `ecd0c96 restore project baseline after recovery`  
> 约束：不改 Foundation；不扩 V1 范围；不引入 SSE / 微服务  
> 依据：[07-ai-proposal-provider.md](../design/07-ai-proposal-provider.md)

---

## 1. 本阶段目标

验证在 **不改 Runtime 边界** 的前提下：

1. `app.ai.provider=llm` 时，Hotel Check-in **完整闭环**可跑通  
2. AI 失败 / 非法 Proposal **不污染** Instance Truth（`instance_states` / `committed_events`）  
3. 多轮英语互动体验符合产品定位（有角色、有任务推进，不是裸聊）

**非目标（本阶段不做）：** SSE、管理端、新情景、UI 大改、微服务。

---

## 2. 架构不变式（联调时持续核对）

```text
Controller → Application → WorldRuntime
  → ProposalProvider (LLM)
  → ProposalValidator
  → InstanceTruthRepository.commit
```

- AI 只返回 `Proposal`
- 只有 Validate 通过后才 Commit
- 失败只允许：`interaction_turns.failed` + `ai_call_logs`，**不得**提升 `state_version`、不得新增成功事件

---

## 3. 配置步骤（本地，不进 Git）

1. 复制：

```text
backend/src/main/resources/application-local.yml.example
→ backend/src/main/resources/application-local.yml
```

2. 填入配置。**DeepSeek（本阶段默认联调厂商）示例：**

```yaml
app:
  ai:
    provider: llm
    base-url: https://api.deepseek.com
    api-key: sk-...          # 平台申请，勿提交 Git
    model: deepseek-v4-flash # 或 deepseek-v4-pro
    timeout-ms: 60000
    temperature: 0.4
```

说明：客户端请求 `{base-url}/chat/completions`，与 DeepSeek 文档一致。  
也可用环境变量 `AI_API_KEY` / `AI_BASE_URL` / `AI_MODEL`（仍需 `provider: llm`）。

3. 一键启动（推荐）：双击根目录 `start-dev.bat`  
   已自动带 `spring-boot.run.profiles=local`，会加载 `application-local.yml`。

   或手动只起后端：

```powershell
cd E:\VM\AI-World-Engine\backend
$env:JAVA_HOME='C:\Program Files\Java\jdk-17.0.2'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

4. 联调结束可把 `application-local.yml` 里 `provider` 改回 `mock`，保证无 Key 演示。

---

## 4. 验收用例

### A. 成功路径（Happy Path）

| # | 步骤 | 期望 |
|---|------|------|
| A1 | 注册/登录，创建 Hotel Check-in 实例 | 有开场白，`state_version=0` |
| A2 | 发送自然英文，如 check-in / name / passport | 返回英文角色回复；进度可推进 |
| A3 | 刷新页面 | 对话与 `taskProgress` 恢复 |
| A4 | 达到可完成时点「完成情景」 | 出现学习反馈 |
| A5 | 查库 / 日志 | `ai_call_logs` 有 success；`committed_events` 随回合增加 |

**产品体验观察（主观但必记）：**

- 是否像前台职员，而非通用助手闲聊  
- 是否围绕 check-in 目标推进  
- 英文难度是否大致适合 A2 学习者  

### B. 失败不污染 Truth

记录每次失败前的：`state_version`、最新 `committed_events.sequence_no`。

| # | 操作 | 期望 |
|---|------|------|
| B1 | 错误 API Key 再发一轮 | HTTP 业务错误 `AI_UNAVAILABLE`；`state_version` **不变**；无新成功事件 |
| B2 | 恢复正确 Key 后同实例继续 | 可从原进度继续（非重建世界） |
| B3 | （可选）人为让模型输出非法 taskProgress key | `PROPOSAL_REJECTED`；状态不变 |

验证 SQL 示例：

```sql
SELECT state_version, completion_status FROM instance_states WHERE instance_id = ?;
SELECT sequence_no, event_type FROM committed_events WHERE instance_id = ? ORDER BY sequence_no;
SELECT status, failure_code FROM interaction_turns WHERE instance_id = ? ORDER BY id DESC LIMIT 5;
```

### C. 回切 Mock

| # | 步骤 | 期望 |
|---|------|------|
| C1 | `provider: mock` 重启 | 无 Key 仍可完整演示 Hotel |

---

## 5. 通过标准（全部打勾才算本阶段完成）

- [x] A 路径完整跑通（含刷新恢复）  
- [x] B1 失败后 `state_version` 与事件序列未前进  
- [x] B2 失败后可继续同一实例  
- [x] 体验笔记：符合「情景角色 + 任务」而非裸聊（至少一段文字记录）  
- [x] C1 Mock 仍可演示  
- [x] 未改 Foundation / 未引入 SSE / 微服务  

---

## 6. 联调记录（填写）

| 项 | 内容 |
|----|------|
| 日期 | 2026-08-14 |
| Provider / base-url / model | DeepSeek / `https://api.deepseek.com` / `deepseek-v4-flash` |
| A 结果 | Pass。Hotel 可完整互动；任务全绿后需点「完成情景」。Runtime 已按 `requiredFlags` 判定 `ready_to_complete`，目标达成后最多 2 轮补充互动。 |
| B 结果 | Pass。实例 #6：B1 错误 Key → `AI_UNAVAILABLE`（HTTP 401），`state_version` 停在 2，无新 `TURN_COMMITTED`，失败记在 `interaction_turns`；B2 恢复 Key 后同一实例从 `greeted=true` 继续，`providedName` 推进到 Alice Chen，`state_version=3`。B3 未做。 |
| C 结果 | Pass。`--app.ai.provider=mock` 重启后实例 #7：check-in → 姓名 → 护照，三轮即 `ready_to_complete`（Mock 固定台词 room 1208），完成情景成功。未改 `application-local.yml`。 |
| 体验结论 | Pass（有保留）。实例 #5 实录：角色稳定为前台（Mr. Kang、房卡 405、早餐时间、客房换毯），不是通用助手。主线仍是 check-in，但模型额外要了 confirmation number / 登记表 / 电话，这些不在 `taskProgress` 里，叙事比世界模型更“像真酒店”。英文难度约 A2–B1，短句礼貌用语为主；学习者真实错误（first time to here、information are、Ths u）未被打断去讲语法，符合情景练习。达目标后仍可闲聊（换毯子），已用 `maxExtraTurns=2` 收口。 |
| 是否进入 SSE / 反馈增强 / UI 优化 | 清单已 Pass。学习反馈已改为基于真实原句（LLM + 规则回退）；SSE / UI 大改仍暂缓。 |

---

## 7. 下一步决策门

本清单全部 Pass 后，再讨论：

1. 是否加 SSE  
2. 是否增强学习反馈  
3. 是否做前端体验优化  

任一项都必须服从：Foundation 不变、V1 范围不膨胀。

## 8. B3 补充验收（2026-10-02）

测试：`InstanceTruthTransactionTest.b3RuntimeRejectsBadProposalsWithoutChangingMysqlTruthAndCanContinue`，启用 TEST_MYSQL_SERVER / TEST_MYSQL_USER / TEST_MYSQL_PASSWORD 后执行 `mvn test`。每次使用新建的随机 awe_test_ 测试库，完成后删除，不在学习库注入异常数据。

8 类非法提案：未知任务键、非布尔进度、已完成任务回退、修改只读 location、未知事实字段、事实类型错误、破损 JSON、把有效进度与错误 hints 组合提交。每次均得到 PROPOSAL_REJECTED，Turn 记为 failed；任务及事实 JSON、state_version、CommittedEvent 数量均不变。最后同实例提交合法姓名提案，版本从 0 到 1，并产生一个已提交事件；提示列表可正常转换为响应。

结果：通过。此为可重复的失败注入测试，不是诱导真实 DeepSeek 随机生成错误，也未重新执行真实 LLM 的 A 路径。适配器另有模拟 HTTP 响应测试，确认错误 hints 不会被默默丢弃。Mock Hotel 三轮契约回归通过。
