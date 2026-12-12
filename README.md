以下是 `coremall-product-provider` 从零到可运行的全流程执行顺序，覆盖构建、中间件启动、数据库初始化、应用部署和验证五个阶段。每一步都标注了执行目录和预期结果，便于按顺序操作。

---

## 阶段一：构建应用镜像

### 1.1 构建 `product-api` 并安装到本地仓库

`coremall-product-provider` 依赖 `product-api` 契约包，必须先构建它。

```bash
cd product-api
mvn clean install -DskipTests
```

预期：`product-api-1.0.0-SNAPSHOT.jar` 安装到 `~/.m2/repository`。

### 1.2 构建 `mall-comm` 并安装到本地仓库

`coremall-product-provider` 依赖 `mall-comm` 的 `ErrorCode`、`BizException`、`SystemException`、`ApiResponse` 等公共类。

```bash
cd mall-comm
mvn clean install -DskipTests
```

### 1.3 构建 `coremall-product-provider`

```bash
cd coremall-product-provider
mvn clean package
```

预期：`target/coremall-product-provider-1.0.0-SNAPSHOT.jar` 生成。

### 1.4 构建 Docker 镜像

```bash
cd coremall-product-provider
docker build -t coremall/coremall-product-provider:1.0.0 .
docker tag coremall/coremall-product-provider:1.0.0 \
           coremall/coremall-product-provider:latest
```

`Dockerfile` 应在项目根目录，内容基于 `eclipse-temurin:21-jre` 或 `openjdk:21-jdk-slim`，`COPY target/*.jar /app/app.jar`，`ENTRYPOINT ["java","-jar","/app/app.jar"]`。

---

## 阶段二：启动中间件

### 2.1 准备环境变量文件

```bash
cd deploy/docker-compose
cp .env.example .env
```

编辑 `.env`，填入真实密码。关键变量：`MYSQL_ROOT_PASSWORD`、`MYSQL_PASSWORD`、`REDIS_PASSWORD`、`NACOS_MYSQL_ROOT_PASSWORD`、`NACOS_MYSQL_PASSWORD`、`NACOS_AUTH_TOKEN`、`ES_PASSWORD`、`KIBANA_SYSTEM_PASSWORD`。

### 2.2 准备初始化 SQL

`init-sql/01-schema.sql` 已包含商品库建表语句。`nacos-init-sql/` 下需要两个文件：

```bash
# 从 Nacos 镜像提取官方建表脚本
cid=$(docker create nacos/nacos-server:v2.4.3)
docker cp "$cid":/home/nacos/conf/mysql-schema.sql \
  ./nacos-init-sql/01-nacos-schema.sql
docker rm "$cid"

# 手动创建管理员初始化脚本
cat > ./nacos-init-sql/02-init-admin-user.sql <<'EOF'
USE `nacos_config`;
INSERT INTO `users` (`username`, `password`, `enabled`)
VALUES ('nacos', '$2a$10$EuWPZHzz32dJN7jexM34MOeYirDdFAZm2kuWj7VEOJhhZkDrxfvUu', TRUE);
INSERT INTO `roles` (`username`, `role`)
VALUES ('nacos', 'ROLE_ADMIN');
EOF
```

### 2.3 启动中间件

```bash
docker compose -f docker-compose.middleware.yml up -d
```

### 2.4 等待所有健康检查通过

```bash
docker compose -f docker-compose.middleware.yml ps
```

预期所有服务状态为 `healthy`。`nacos-server` 依赖 `nacos-mysql` 健康后才启动，`rocketmq-broker` 依赖 `rocketmq-namesrv` 健康后才启动，`kibana` 依赖 `elasticsearch` 健康后才启动。首次启动 MySQL 初始化可能需要 1~2 分钟。

### 2.5 验证中间件

```bash
# Nacos 控制台
curl -u nacos:nacos http://localhost:8848/nacos/actuator/health

# Elasticsearch
curl -u elastic:${ES_PASSWORD} http://localhost:9200/_cluster/health

# RocketMQ Dashboard
curl -I http://localhost:9999

# MySQL 商品库表
docker exec -it coremall-mysql-product \
  mysql -uroot -p${MYSQL_ROOT_PASSWORD} -e "USE mall_product; SHOW TABLES;"
```

预期：Nacos 返回 `{"status":"UP"}`，ES 返回 `green` 或 `yellow`，MySQL 显示五张表（`t_product`、`t_sku`、`t_category`、`t_brand`、`t_product_audit`）。

---

## 阶段三：配置 Nacos

### 3.1 登录 Nacos 控制台

浏览器打开 `http://localhost:8848/nacos`，用 `nacos` / `nacos` 登录。**首次登录后立即修改密码**，生产环境不能保留默认凭据。

### 3.2 创建命名空间

在「命名空间」页面创建 `prod` 命名空间，记下命名空间 ID（如 `a1b2c3d4-...`）。

### 3.3 创建应用配置

在 `prod` 命名空间下，创建 Data ID 为 `coremall-product-provider-prod.yaml` 的配置，Group 为 `DEFAULT_GROUP`，内容为之前确定的 Nacos 配置：

```yaml
spring:
  datasource:
    hikari:
      maximum-pool-size: 50
      minimum-idle: 15

coremall:
  cache:
    product-ttl-minutes: 30
    category-ttl-minutes: 10
    brand-ttl-minutes: 30

rocketmq:
  producer:
    send-message-timeout: 3000
    retry-times-when-send-failed: 2

management:
  tracing:
    sampling:
      probability: 0.05

logging:
  level:
    com.juny.egomall.product: INFO
```

### 3.4 在应用中启用 Nacos Config

`coremall-product-provider` 的 `pom.xml` 需要引入 `spring-cloud-starter-alibaba-nacos-config`，`application.yaml` 中需要配置 `spring.config.import` 或 `spring.cloud.nacos.config` 相关参数。如果当前项目只用了 Nacos 作为 Dubbo 注册中心、没有引入 Nacos Config，这一步可以跳过——Nacos 仅承担注册中心职责，所有配置都在 `application.yaml` 和环境变量中。

---

## 阶段四：启动应用

### 4.1 确认应用与中间件在同一网络

`docker-compose.app.yml` 中已声明 `networks: coremall-net: external: true`。`docker-compose.middleware.yml` 创建了 `coremall-net`，应用容器加入该网络后，可以通过容器名访问中间件。

### 4.2 启动应用容器

```bash
cd deploy/docker-compose
docker compose -f docker-compose.app.yml up -d
```

### 4.3 查看启动日志

```bash
docker logs -f coremall-product-provider
```

关键日志检查点：

- `The following 1 profile is active: "prod"` —— Profile 正确激活
- `Nacos registry, ... register ... success` —— Dubbo 注册到 Nacos 成功
- `Started ProductServiceApplication in X seconds` —— 应用启动完成
- `Tomcat started on port 8082` —— HTTP 端口就绪

### 4.4 验证 Dubbo 注册

打开 Nacos 控制台「服务管理 → 服务列表」，在 `prod` 命名空间下应看到 `coremall-product-provider` 服务，实例数为 1（或你启动的副本数）。

### 4.5 验证健康检查

```bash
curl http://localhost:8082/actuator/health
```

预期返回 `{"status":"UP"}`。

---

## 阶段五：端到端验证

### 5.1 通过 Dubbo 调用验证（可选）

如果 `bff-admin` 已启动，调用其商品创建接口：

```bash
curl -X POST http://localhost:8083/api/admin/product/create \
  -H "Content-Type: application/json" \
  -H "Authorization: Bearer <JWT>" \
  -d '{
    "productName": "iPhone 15 Pro",
    "categoryId": 111,
    "brandId": 1,
    "skus": [
      {"skuName": "iPhone 15 Pro 黑色 256G", "price": 8999.00, "attributes": {"颜色":"黑色","存储":"256G"}}
    ]
  }'
```

预期返回 `code=000000` 和商品详情。数据库 `t_product` 和 `t_sku` 应有对应记录。

### 5.2 验证缓存

```bash
docker exec -it coremall-redis redis-cli -a ${REDIS_PASSWORD} KEYS "product:*"
```

预期看到 `product:detail:{productId}` 的缓存键（首次查询后才会写入）。

### 5.3 验证消息发送

在 RocketMQ Dashboard（`http://localhost:9999`）的「消息查询」页面，按 Topic `product-created-topic` 查询，应能看到商品创建事件。

---

## 完整执行顺序速查表

| 阶段 | 步骤 | 命令/操作 | 预期结果 |
|---|---|---|---|
| 一 | 构建 `product-api` | `mvn clean install -DskipTests` | 契约包安装到本地仓库 |
| 一 | 构建 `mall-comm` | `mvn clean install -DskipTests` | 公共模块安装到本地仓库 |
| 一 | 构建 `coremall-product-provider` | `mvn clean package` | fat jar 生成 |
| 一 | 构建 Docker 镜像 | `docker build -t ...` | 镜像就绪 |
| 二 | 准备 `.env` 和初始化 SQL | `cp .env.example .env` + 提取 Nacos schema | 初始化文件就位 |
| 二 | 启动中间件 | `docker compose -f docker-compose.middleware.yml up -d` | 所有服务 `healthy` |
| 二 | 验证中间件 | `curl` + `docker exec` | Nacos/ES/MySQL 可访问 |
| 三 | 登录 Nacos，修改密码，创建命名空间和配置 | 浏览器操作 | 配置就位 |
| 四 | 启动应用 | `docker compose -f docker-compose.app.yml up -d` | 应用容器运行 |
| 四 | 检查日志和注册状态 | `docker logs` + Nacos 控制台 | Dubbo 注册成功 |
| 四 | 健康检查 | `curl /actuator/health` | `{"status":"UP"}` |
| 五 | 端到端调用 | `curl` BFF 接口 | 商品创建成功，DB/Redis/MQ 有数据 |

这套顺序的核心原则是：**先构建依赖包，再启动中间件，再配置注册中心，最后启动应用**。任何一步失败都不要继续下一步——中间件未就绪时启动应用，Dubbo 注册会失败；Nacos 未配置时启动应用，配置拉取会报错。