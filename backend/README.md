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

## Package Rules

```text
Controller → Application → WorldRuntime → ProposalProvider
                              ↓
                     InstanceTruthRepository (Commit)
```
