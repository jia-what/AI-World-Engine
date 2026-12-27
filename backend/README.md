# 后端

Java 17、Spring Boot 3.3、Spring Security + JWT、MyBatis、MySQL 8，可选 Redis。安装和启动见[项目说明](../README.md#本地运行)，接口见 [docs/api.md](../docs/api.md)。

## 目录

```text
src/main/java/com/aiworldengine/
  modules/<模块>/
    api/             控制器：接收请求、检查格式
    application/     业务流程和事务
    domain/          不依赖数据库的规则（过关、复习日期、提案校验等）
    infrastructure/  MyBatis 的 Mapper、模型和邮件的客户端
  shared/            登录校验、统一返回、错误处理、分页、敏感词、短期数据和缓存（内存或 Redis）
src/main/resources/
  application.yml               默认配置
  application-local.yml.example 本机配置的样例（模型密钥、发信邮箱）
  db/schema.sql、db/data.sql     全新安装用的表和预置情景、题库
  db/migrations/                已有数据库升级用的脚本，按日期顺序执行，可以重复执行
```

| 模块 | 负责 |
|------|------|
| `user` | 注册、登录、图形和邮箱验证码、个人资料、用户管理 |
| `scenario` | 情景、版本、AI 起草、自建情景 |
| `prep` | 预习素材 |
| `study` | 签到、闯关地图、解锁顺序、推荐下一关 |
| `instance` | 一次对话的状态、历史、小结和评分 |
| `interaction`、`runtime` | 提交一句话，校验 AI 的提案并保存 |
| `coach` | 提示、例句、逐句点评 |
| `correction`、`vocabulary`、`review` | 句子纠错、生词本、按 FSRS 复习 |
| `leveltest` | 水平测试和题库 |
| `analytics` | 学习分析和后台统计 |
| `admin`、`notice` | 系统设置、操作日志、公告 |
| `ai` | 调用模型、记录用量、每日上限、模拟模式 |

## 管理员账号

先在页面上注册一个账号，再在数据库里改角色，然后重新登录，头像菜单里会出现“后台管理”。

```sql
UPDATE users SET role = 'admin' WHERE username = '你的用户名' AND status = 'active';
```

## 测试

`mvn test` 用 H2 内存数据库，不需要安装 MySQL。设置下面三个环境变量后，还会在 MySQL 上建临时库，运行事务测试和“从注册到通关”的整条流程，结束后删除临时库，不碰学习数据：

```powershell
$env:TEST_MYSQL_SERVER='jdbc:mysql://127.0.0.1:3306'
$env:TEST_MYSQL_USER='root'
$env:TEST_MYSQL_PASSWORD='你的数据库密码'
mvn test
```

设置 `TEST_REDIS`（例如 `127.0.0.1:6379`，不带密码）后，还会用真实的 Redis 检验计数、到期和缓存。Redis 连不上时系统怎么反应，不需要 Redis 就能测，每次都会运行。
