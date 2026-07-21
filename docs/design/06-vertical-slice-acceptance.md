# Vertical Slice 验收记录（Mock AI）

> 文档状态：Accepted  
> 日期：2026-07-21  
> 范围：学习者主流程垂直切片（同步 HTTP + Mock ProposalProvider）

---

## 1. 验收结论

**通过。** 已证明在不接入真实大模型的前提下，系统可完成完整学习闭环，且遵守 Foundation 约束：

```text
AI 只提供 Proposal → Runtime Validate → Commit → Instance Truth
```

---

## 2. 已验证路径

| 步骤 | 结果 |
|------|------|
| 注册 / 登录（JWT） | 通过 |
| 情景列表 / Hotel Check-in 详情 | 通过（种子数据） |
| 创建学习实例 + OPENING 事件 | 通过 |
| 多轮英文 Turn → Mock Proposal → Validate → Commit | 通过 |
| 刷新页面恢复对话与任务进度 | 通过 |
| 完成情景 + 本页学习反馈展示 | 通过 |

---

## 3. 演示脚本（约 5 分钟）

### 准备

1. MySQL 已导入 `schema.sql` + `data.sql`
2. `application.yml` 数据库密码正确
3. 双击 `start-dev.bat`
4. 浏览器打开 http://localhost:5173

### 话术

1. **注册**新账号并登录  
2. 打开 **Hotel Check-in** → **开始学习**  
3. 依次发送：
   - `I'd like to check in.`
   - `My name is Alice.`
   - `Here is my passport.`
4. 确认任务进度四项均为 `done`，状态为 `ready_to_complete`
5. 点击 **刷新恢复**，对话仍在  
6. 点击 **完成情景**，页面下方出现 **学习反馈**

---

## 4. 已知限制

- Proposal 来自 **Mock**，非真实 LLM（可用 `provider=llm` 切换）  
- 互动为同步 HTTP，无 SSE  
- 无管理端；情景靠种子数据  
