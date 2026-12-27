# 用 Docker 部署

一条命令启动整套系统，运行时不需要 JDK、Node.js 或开发工具。

| 容器 | 镜像 | 作用 | 对外端口 |
|------|------|------|------|
| `frontend` | nginx:1.28-alpine 加前端页面 | 放网页，把 `/api/` 开头的请求转给后端 | 80 |
| `backend` | eclipse-temurin:17-jre 加后端 jar | Spring Boot | 不对外 |
| `mysql` | mysql:8.0 | 学习数据，存在数据卷 `mysql-data` | 3307（只限本机，方便用客户端查看） |
| `redis` | redis:7.4-alpine | 验证码、计数和缓存，存在数据卷 `redis-data` | 不对外 |

启动顺序由健康检查控制：MySQL 和 Redis 能用了才启动后端，后端能用了才启动前端。

## 第一次启动

需要 Docker Desktop，以及打包用的 JDK 17、Maven 3.9+、Node.js 20+。

1. 要接真实模型和邮箱时，先按[项目说明](../README.md#本地运行)写好 `application-local.yml`。没有这个文件就用模拟回复，验证码写在后端日志里。
2. 要带上已有的数据时，把它导出成 `deploy/mysql/import/backup.sql`（只在第一次启动、数据库还是空的时候导入）：

   ```powershell
   mysqldump -u root -p --default-character-set=utf8mb4 --single-transaction --no-tablespaces --result-file=deploy/mysql/import/backup.sql ai_english_learning
   ```

   没有这个文件就建一个新库，带预置情景和题库。
3. 打开 Docker Desktop，等它就绪，然后双击项目根目录的 `deploy.bat`。它会生成随机密码（`deploy/.env`）、打包前后端、做成镜像并启动。

完成后打开 http://localhost 。

改了代码以后再运行一次 `deploy.bat`，数据不会丢。

## 日常使用

在 `deploy` 目录里执行：

| 命令 | 作用 |
|------|------|
| `docker compose ps` | 看四个容器是否正常 |
| `docker compose logs -f backend` | 看后端日志 |
| `docker compose stop` | 停止 |
| `docker compose up -d` | 再次启动，不重新打包 |
| `docker compose exec redis redis-cli --scan --pattern "awe:*"` | 看 Redis 里现在存了什么 |

`docker compose down` 只删除容器，数据还在；加上 `-v` 会**连学习数据一起删除**。

## Redis 里存什么

| 键 | 内容 | 保留多久 |
|------|------|------|
| `awe:captcha:*` | 图形验证码的答案，核对一次就删 | 5 分钟 |
| `awe:mail-*` | 邮箱验证码、发送间隔、输错和发送次数 | 60 秒到 1 天 |
| `awe:wrong-password:*` | 输错密码的次数 | 15 分钟 |
| `awe:answer:*` | 模型对复习答案的判断，避免重复提问 | 2 小时 |
| `awe:writing:*` | 谁正在生成自建情景，防止重复提交 | 写完就删，最多 5 分钟 |
| `awe:cache:access:*` | 账号是否停用、令牌版本，每个请求都要核对 | 1 分钟 |
| `awe:cache:scenarios` | 情景列表 | 30 分钟 |
| `awe:cache:settings` | 系统设置 | 10 分钟 |

`cache` 下面的只是副本，数据库里的数据改了会立即作废。Redis 停掉时，副本自动改从 MySQL 读，已登录的人可以继续学习；验证码只存在 Redis 里，这时会提示稍后重试。

## 密码和密钥

- `deploy/.env`：数据库、Redis 和登录令牌的密码，第一次启动时随机生成。
- `application-local.yml`：模型密钥和邮箱授权码，启动时从外面挂进容器，不会打进镜像。

两个文件都不会提交到仓库，换电脑时要自己复制。

## 遇到问题

- **80 端口被占用**：把 `deploy/.env` 里的 `WEB_PORT` 改成别的，例如 8088。
- **同一网络里的其他电脑打不开**：默认只允许本机访问，把 `WEB_ADDRESS` 改成 `0.0.0.0`。用 IP 打开时没有 HTTPS，浏览器会禁用麦克风，语音输入用不了。
- **镜像下载很慢或失败**：再运行一次 `deploy.bat`，已经下好的部分不会重下。
