# 开题阶段需求与 UML 模型

课题名称为《基于 Spring Boot + Vue 的 AI 情景英语学习系统设计与实现》。本模型采用任务书 2026 年 11 月的进度要求，定义角色、核心用例及其联系，供开题报告和下一阶段设计使用。原 [软件需求规格说明书](../product/software-requirements-specification.md) 提供情景版本、会话状态、回合校验等细节。毕业设计交付以书面任务书为准。

普通用户完成“选择情景 → AI 对话 → 单句纠错 → 查看学习记录”的练习流程。管理员维护情景内容和查看用户列表。AI 提供对话及纠错结果，后台应用负责校验、权限检查和保存。系统处理英文文本，训练目标是情景中的文字表达与交流。

## 用例图

下图已同步本轮开发。包含后续预习和复习的完整目标见[答辩后设计修订](09-study-paths-and-checkins.md)。

```plantuml
@startuml
left to right direction
actor "游客" as Guest
actor "学习者" as Learner
actor "管理员" as Admin
actor "第三方语言模型" as Model

rectangle "AI 情景英语学习系统" {
  usecase "注册和登录" as Auth
  usecase "浏览情景及详情" as Browse
  usecase "创建会话" as Start
  usecase "进行情景对话" as Dialogue
  usecase "提交英文句子纠错" as Correction
  usecase "查看学习记录和统计" as History
  usecase "管理个人信息" as Profile
  usecase "查看分级学习路线" as Routes
  usecase "进入或继续关卡" as Enter
  usecase "每日签到" as Sign
  usecase "查看签到日历" as Calendar
  usecase "编排与发布路线" as Manage
  usecase "管理情景" as Scenes
  usecase "查看用户列表" as Users
  usecase "检查管理员角色" as Role
  usecase "检查会话归属和状态" as Guard
  usecase "请求模型结果" as Generate
}

Guest -- Auth
Learner -- Routes
Learner -- Enter
Learner -- Sign
Learner -- Calendar
Admin -- Manage
Manage ..> Role : <<include>>
Learner -- Browse
Learner -- Start
Learner -- Dialogue
Learner -- Correction
Learner -- History
Learner -- Profile
Admin -- Auth
Admin -- Scenes
Admin -- Users
Scenes ..> Role : <<include>>
Users ..> Role : <<include>>
Dialogue ..> Guard : <<include>>
Dialogue ..> Generate : <<include>>
Correction ..> Generate : <<include>>
Generate -- Model
@enduml
```

| 用例 | 成功结果和验收条件 | 开题时的实现状态 |
| --- | --- | --- |
| 注册和登录 | 账号创建成功，登录获得 JWT，受保护接口检查身份 | 注册、登录与 JWT 路径已有 |
| 浏览情景及详情 | 返回已发布情景及背景、难度、双方角色和沟通目标 | 情景列表与详情已有。公开查询范围与前端路由仍需对齐 |
| 创建会话并进行对话 | 根据选择的情景建立会话。每轮校验归属、状态及模型返回，提交后可恢复进度和历史 | 原型已有同步 HTTP、模拟与真实模型适配、回合校验及已提交状态恢复 |
| 提交英文句子纠错 | 可独立提交原句，获得修正与说明。成功后可查询纠错结果，失败时保留输入供重试 | 原型已有会话反馈。独立纠错入口、接口和持久化待实现 |
| 查看学习记录和统计 | 可按本人查询对话次数与纠错历史。消息及学习记录分页，每页最多 20 条 | 原型已有会话列表、游标历史、反馈。列表分页、20 条上限统一及统计待补齐 |
| 管理个人信息 | 登录后可查看、更新本人资料 | 待实现 |
| 管理情景 | 管理员可新增、查看、编辑、移除或停用情景。停用保留既有会话的版本 | 已有情景版本及发布状态供管理模块使用。页面、管理接口及角色鉴权待实现 |
| 查看用户列表 | 只有管理员可访问列表。响应只包含业务必需字段 | 待实现 |

## 情景对话时序图

```mermaid
sequenceDiagram
    actor L as 学习者
    participant W as Vue 前端
    participant A as Spring Boot 应用服务
    participant R as 互动运行模块
    participant M as 模型适配器
    participant D as MySQL
    L->>W: 选择情景并开始练习
    W->>A: 创建情景会话
    A->>D: 保存会话与初始状态
    A-->>W: 会话编号、目标与开场
    loop 英文对话回合
        L->>W: 输入英文
        W->>A: 提交输入与本轮请求编号
        A->>R: 检查会话归属和状态
        R->>D: 读取情景版本、状态及近期已提交历史
        R->>M: 请求候选回复和任务状态变化
        M-->>R: 模型提案或调用失败
        alt 提案合法且会话版本匹配
            R->>D: 事务保存回合事件与新状态
            R-->>A: 已提交回复与进度
            A-->>W: 展示回复和进度
        else 调用失败、提案被拒或状态冲突
            R-->>A: 返回失败原因
            A-->>W: 提示失败并保留输入
        end
    end
```

图中以成功创建会话为起点。提交后的历史供学习记录和学习反馈读取。发送后响应丢失时，前端复用原请求编号查询或重试。同一编号已提交时返回已有结果。独立纠错使用同一模型接入方式，写入本人的纠错历史，情景任务进度仍由对话回合推进。

## 本阶段核对结果

- 2026 年 12 月 12 日完成签到、分级路线和管理端编排。73 项后端测试通过，前端构建通过。

- 需求已按任务书收敛到用户、情景、对话、纠错、学习记录与后台管理。用例图覆盖两个业务角色、游客和外部服务，时序图给出对话的成功与失败路径。
- 2026 年 11 月 21 日复核原型。JDK 17 下执行 `mvn -B -o test`，63 项通过，MySQL 专项跳过 1 项。`npm run build` 完成类型检查与生产构建。已有的 [MySQL 和页面验收记录](../engineering/README.md) 与 [模型联调记录](../engineering/llm-acceptance-checklist.md) 可供后续复验。
- 2026 年 11 月 26 日已完成独立纠错页面、接口和持久化。通过浏览器验证 DeepSeek 返回英文修改和中文说明，刷新后可读取历史。后端测试覆盖输入与响应校验、重试、账号隔离和每页 20 条。
- 2026 年 11 月 27 日已完成学习统计，汇总本人情景会话数、完成数和已保存纠错数。会话列表和对话历史每页最多 20 条。已使用独立 MySQL 数据验证账号隔离、空记录、筛选和分页。
- 2026 年 11 月 27 日已实现资料查询和邮箱更新，以及管理员情景维护、版本冲突检查、发布和下架、分页用户列表。隔离 MySQL 和浏览器验收覆盖普通账号拒绝访问、邮箱冲突、旧版本继续练习、下架后限制新建，以及预置脚本重复导入。资料、情景、用户列表与学习统计等 5 个接口各请求 20 次，P95 为 5.7–30.4 ms。
- 后续整体验收检查外部配置和核心页面的首屏时间。核心接口测试报告应包含正常路径与模型异常，常规本地接口分别测量至少 20 次请求的 P95，核心页面按 3 秒首屏目标测量。
