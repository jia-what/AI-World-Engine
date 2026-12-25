# Backend (V1 Modular Monolith)

## Requirements

- JDK **17+**
- Maven 3.9+
- MySQL 8+

```powershell
$env:JAVA_HOME='C:\Program Files\Java\jdk-17.0.2'
$env:Path="$env:JAVA_HOME\bin;$env:Path"
```

## Setup

```bash
mysql -u root -p < src/main/resources/db/schema.sql
mysql -u root -p < src/main/resources/db/data.sql
```

Edit `application.yml` datasource password. Run:

```bash
mvn spring-boot:run
```

LLM（可选，DeepSeek 示例）：复制 `application-local.yml.example` → `application-local.yml`，填入 DeepSeek Key，然后：

```bash
mvn spring-boot:run "-Dspring-boot.run.profiles=local"
```

DeepSeek 默认建议：

- `base-url: https://api.deepseek.com`
- `model: deepseek-v4-flash`

## 已有数据库升级

在现有学习库执行 [独立句子纠错迁移](src/main/resources/db/migrations/20261126-sentence-corrections.sql) 后重启后端。首次安装直接执行上面的 `schema.sql`。迁移可重复执行。

## 本地管理员

先在系统注册专用账号。由本地数据库维护人员确认用户名后，将该启用账号的角色设为 `admin`，然后用该账号重新登录。

```sql
UPDATE users SET role = 'admin'
WHERE username = 'your_admin_username' AND role = 'learner' AND status = 'active';
```

后台入口位于 `/admin`，初始种子只提供学习情景。重跑 `data.sql` 会补齐缺失的预置情景，并保留现有发布状态和当前版本。

## Package Rules

```text
Controller → Application → WorldRuntime → ProposalProvider
                              ↓
                     InstanceTruthRepository (Commit)
```
