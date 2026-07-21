# AI World Engine

长期目标：开源 AI World Engine。  
毕业设计 V1：基于情景角色扮演的 AI 英语互动学习平台。

## 仓库结构

```text
AI-World-Engine/
├── README.md
├── PROJECT_CONSTITUTION.md
├── start-dev.bat / stop-dev.bat
├── backend/                  # Spring Boot 3 模块化单体
├── frontend/                 # Vue3 + Vite + Element Plus
└── docs/
```

## 当前阶段

**Post-Slice P0–P5 已完成**（Mock 垂直切片 + LLM 适配 + UX + 第二情景 + 毕设包装）。

日常演示默认 Mock。若数据库需刷新种子（含 Restaurant Ordering）：

```bash
mysql -u root -p < backend/src/main/resources/db/schema.sql
mysql -u root -p < backend/src/main/resources/db/data.sql
```

## 一键启动（Windows）

双击 `start-dev.bat`。浏览器：http://localhost:5173

## 文档入口

| 文档 | 说明 |
|------|------|
| [产品定位](./docs/product/product-positioning.md) | 毕设交付边界 |
| [Vertical Slice 验收](./docs/design/06-vertical-slice-acceptance.md) | 演示验收 |
| [AI Proposal 设计](./docs/design/07-ai-proposal-provider.md) | 真模型接入 |
| [毕设包装](./docs/reviews/thesis-packaging-guide.md) | 论文/演示结构 |
