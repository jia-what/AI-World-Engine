# AI 情景英语学习系统

毕业设计：基于 Spring Boot + Vue 的 AI 情景英语学习系统设计与实现。

学习者在酒店入住、餐厅点餐等情景里与 AI 角色对话，完成沟通任务。AI 只提出回复和进度建议，由后端校验后才写入学习进度。

## 功能

**学习者**

- 情景明信片：免登录浏览所有情景，按章节分组，翻到背面看角色和目标，登录后走进照片开始练习
- 情景预习：对话前查看适合所选难度的关键词汇、常用句型和文化提示，词汇可一键加入生词本，附几道热身题
- 情景对话：从地图走进房子开始，每个地点有对应的场景画面；任务进度、暂停与继续、放弃、完成后的学习反馈
- 自选难度：每次对话前选 A1 到 C1，默认是水平测试的结果。难度决定 AI 的用词、句长和追问方式，也决定朗读速度和过关可看的例句数；任何难度通过都能解锁下一关，并记下通过了哪些难度（模拟模式的回复是固定的，看不出用词差别）
- 对话辅助：提示分两级，思路和句子开头随时可看，完整例句看多了不算过关（A1 最宽松，C1 不能看），逐句点评，有修改的句子自动进入复习
- 语音：朗读英文、语音输入（由浏览器提供，识别服务因浏览器而异，建议使用 Edge 或 Chrome）
- 水平测试：坐热气球分三段答 26 题（约 16 分钟），难度随表现升降，含选词、短文填空、读通知和听对话；给出 A1 到 C1 及以上的参考水平和分项成绩，用作对话的默认难度，不锁定内容。测到一半可以先停下、接着测或放弃；没作答的题不公布答案。题目为自编，未经真实考生校准；听力由浏览器朗读，没有英语语音时自动跳过
- 闯关地图：每个情景是地图上的一栋房子，对话过关后解锁下一关，每一章是一张大地图，上面有春夏秋冬四座岛，各章的景色按白天、黄昏、夜晚轮换，每座岛从自己的第一关开始解锁；含每日签到
- 句子纠错：在打字机上写句子，红笔直接标在原句上；改好的稿纸收进纠错本，可以翻页查看；有修改的句子自动进入复习
- 生词本：添加、搜索、编辑单词和短语；每个词是一盆花，按生长阶段筛选、分页查看；到期的词在花房里浇水复习，记得越牢长得越好（按 FSRS 估算的能记住天数分四个阶段：不到 3 天、3 天、10 天、30 天），忘记了会蔫下去；共 8 种花、18 种花色
- 今日复习：汇总当天到期的生词和句子，选一边进去；生词在花房浇水，改过的句子在行李转盘上复习（也可从纠错本进入）。对照答案后自评，由 FSRS 算法安排下次日期
- 学习分析：先看近 7 天或 30 天练了几天、复习记住率和下一步做什么，再看每天的对话、复习、纠错数量；下面是从开始到现在的累计、最容易忘的内容和练过的情景
- 学习记录
- 个人资料：设定每天的对话和复习目标（闯关地图和学习分析会显示进度），看水平和学习天数，选一张邮票当头像，修改邮箱和密码（改密码后其他设备自动退出登录）

**管理员**

- 情景管理：按状态筛选和搜索，用普通表单编辑（每次保存生成新版本）、上架与下架（下架只隐藏它自己的房子），管理预习素材，选择情景在闯关地图上的建筑（新情景自动分配）
- 新建情景：只填名称、房子和一句话，由 AI 起草角色、聊天边界、任务、三档难度的开场白、小插曲和预习素材，保存为草稿，逐项检查后再发布；也可以自己填写（模拟模式只给出固定示例）
- 大地图管理：每章四座岛、24 块空地，把房子拖到任意空地，可以跨岛、跨章节，每座岛沿小路的先后就是解锁顺序；随时开辟下一章，章名和岛名可改；一次保存整张地图
- 用户管理：按角色和状态筛选、搜索，查看最近学习日期和练习次数；停用后账号立即退出登录，数据保留，可重新启用
- 数据统计：用户、活跃、练习完成率、情景使用情况、AI 调用失败率与耗时

## 技术栈

| 部分 | 技术 |
|------|------|
| 后端 | Java 17、Spring Boot 3.3、Spring Security + JWT、MyBatis、MySQL 8 |
| 前端 | Vue 3、TypeScript、Vite、Pinia、Element Plus |
| 复习算法 | [FSRS](https://github.com/open-spaced-repetition)（Java 实现，MIT 许可） |
| AI | OpenAI 兼容接口（如 DeepSeek），默认使用不联网的模拟模式 |

## 目录

```text
backend/    后端，按业务模块划分（scenario、prep、instance、runtime、coach、correction、vocabulary、review、leveltest、study、analytics、user、ai）
frontend/   前端
design/     新版界面样稿和美术素材，打开方法见 design/README.md
docs/       设计文档
```

## 本地运行

需要 JDK 17、Maven 3.9+、MySQL 8、Node.js 20+。

**1. 初始化数据库**（在 MySQL 客户端中执行，避免终端编码影响中文）

```sql
SET NAMES utf8mb4;
SOURCE backend/src/main/resources/db/schema.sql;
SOURCE backend/src/main/resources/db/data.sql;
```

已有数据库升级时，按日期顺序执行 `backend/src/main/resources/db/migrations/` 下的脚本。

**2. 启动后端**（PowerShell）

```powershell
$env:SPRING_DATASOURCE_USERNAME='root'
$env:SPRING_DATASOURCE_PASSWORD='你的数据库密码'
$env:APP_JWT_SECRET='至少 32 位的随机字符串'
cd backend
mvn -DskipTests package
java -jar target/ai-english-learning-backend-0.1.0-SNAPSHOT.jar
```

不设置 `APP_JWT_SECRET` 时每次启动会随机生成，重启后需要重新登录。

项目路径含中文时，`mvn spring-boot:run` 可能找不到启动类，请使用上面的 jar 方式。

**3. 启动前端**

```powershell
cd frontend
npm ci
npm run dev
```

打开 http://localhost:5173 。

`start-dev.bat` 可以一键启动，使用前需把其中的 `JAVA_HOME` 改成本机路径。

**接入真实模型**：把 `backend/src/main/resources/application-local.yml.example` 复制为 `application-local.yml` 并填写密钥，启动时加 `--spring.profiles.active=local`。该文件已被忽略，不会提交。

## 测试

```powershell
cd backend
mvn test
```

默认使用 H2 内存数据库，并跳过仅限 MySQL 的一项。设置 `TEST_MYSQL_SERVER`、`TEST_MYSQL_USER`、`TEST_MYSQL_PASSWORD` 后，事务测试会在 MySQL 的临时库中运行。
