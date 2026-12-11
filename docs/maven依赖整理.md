# Maven 依赖整理报告

> 日期：2026-12-11
> 工程：coremall 多模块（root pom → coremall-comm / coremall-product(api、provider) / coremall-bff(bff-admin)）
> 约束：JDK 21（`export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64`）

---

## 一、版本管理总原则（已落地）

**全工程版本号唯一登记处是根 `pom.xml`，子模块 pom 不出现任何第三方 `<version>`。** 分三层管理：

| 层级 | 管理方 | 覆盖内容 |
|---|---|---|
| 继承 | `spring-boot-starter-parent` 3.5.16 的 BOM | Spring、Jackson、Tomcat、Lombok、Caffeine、commons-pool2、mysql、lettuce、micrometer、maven-surefire-plugin 等 |
| 根 pom `dependencyManagement` | 本工程显式声明 | Dubbo 三构件、mybatis-plus-bom、RocketMQ、MapStruct、lombok-mapstruct-binding、内部模块 |
| 子模块 | 只写 groupId/artifactId/scope | 不再写版本 |

根 pom 集中的版本属性：

```xml
<dubbo.version>3.3.7</dubbo.version>
<mybatis-plus.version>3.5.9</mybatis-plus.version>
<rocketmq-spring.version>2.3.3</rocketmq-spring.version>
<mapstruct.version>1.6.2</mapstruct.version>
<lombok-mapstruct-binding.version>0.2.0</lombok-mapstruct-binding.version>
<!-- lombok 不在此声明，由 Boot BOM 托管 -->
```

### 关键设计决策：Dubbo 不 import BOM

`dubbo-bom`（3.3.0～3.3.7 均如此）在其 dependencyManagement 中把 `spring-*` 钉在 **5.3.39**、`jackson-*` 钉在 **2.13.x**。一旦 import，当前 POM 的 DM 优先级高于继承自父 POM 的 Boot BOM，Boot 3.5（Spring 6 / Jackson 2.21）会被全面降级，类路径 Spring 5/6 并存，运行期 `NoSuchMethodError`。

因此根 pom **不 import dubbo-bom**，只显式管理实际用到的三个构件（`dubbo`、`dubbo-spring-boot-starter`、`dubbo-nacos-spring-boot-starter`），版本用 `${dubbo.version}`。MyBatis-Plus 则可以安全 import 官方 `mybatis-plus-bom`（它只管理 com.baomidou 自身构件）。

---

## 二、已执行的改动记录

### 第 1 轮：Dubbo 升级与 BOM 冲突修复

1. provider `dubbo.version` 3.3.0 → 3.3.7，与 product-api 对齐。
2. 修复 dubbo-bom 降级 Spring/Jackson 的冲突（后被第 2 轮的根 pom 统一管理取代）。

### 第 2 轮：版本号全部上提根 pom（当前状态）

**根 `pom.xml`**
- 新增 5 个版本属性（见上）；删除临时的 `spring-boot.version`（不再需要 import Boot BOM，parent 继承即可）。
- dependencyManagement 增加：Dubbo 三构件显式管理、mybatis-plus-bom import、rocketmq、mapstruct、mapstruct-processor、lombok-mapstruct-binding。

**`coremall-product-api/pom.xml`**
- 删除 `dubbo.version` 属性；`dubbo` 依赖去掉 `<version>`（保留 provided）。

**`coremall-product-provider/pom.xml`**
- 删除整个本地 properties 版本块（含无引用的 shardingsphere、archunit 悬空属性）和自有 dependencyManagement。
- 所有第三方依赖去掉 `<version>`；annotationProcessorPaths 三个 path 全部去掉 `<version>`（lombok 走 Boot BOM，其余走根 pom DM）。
- 删除 maven-surefire-plugin 显式版本（3.5.3 → 父 POM 统一的 3.5.6）。
- 清理注释掉的 shardingsphere/archunit 依赖块。

### 验证结果（`clean package` + dependency:tree）

| 构件 | 统一后版本 | 来源 |
|---|---|---|
| Dubbo 全套（api provided + provider 两个 starter） | 3.3.7 | 根 pom |
| MyBatis-Plus starter / jsqlparser | 3.5.9 | 根 pom import BOM |
| RocketMQ starter | 2.3.3 | 根 pom |
| MapStruct / processor | 1.6.2 | 根 pom |
| lombok-mapstruct-binding | 0.2.0 | 根 pom |
| Lombok（全工程，含注解处理器） | 1.18.46 | Boot BOM（原 provider 钉的 1.18.34 已消除） |
| spring-* / jackson-* | 6.2.19 / 2.21.4 | Boot BOM，确认未被降级 |
| maven-surefire-plugin | 3.5.6 | Boot 父 POM |
| mysql-connector-j / caffeine / lettuce / brave 等 | Boot BOM 托管 | 无需声明 |

- 全 7 模块 `./mvnw -DskipTests clean package` **BUILD SUCCESS**。
- `dependency:analyze` 警告与重构前完全一致，未引入新问题。
- grep 确认子模块 pom 中除 parent 的 `1.0.0-SNAPSHOT` 外无任何 `<version>`。

---

## 三、当前依赖结构

```
coremall (pom, parent=spring-boot-starter-parent 3.5.16, Java 21)
├── coremall-comm            starter-web + starter-validation + spring-tx + lombok + starter-test
├── coremall-product (pom)
│   ├── coremall-product-api dubbo(provided) + validation-api + lombok(provided) + coremall-comm
│   └── coremall-product-provider
│        product-api + comm + dubbo starter/nacos + mybatis-plus + mysql(runtime)
│        + rocketmq + cache + caffeine + redis + commons-pool2 + mapstruct
│        + lombok + actuator + micrometer-tracing-brave + starter-test
└── coremall-bff (pom)
    └── coremall-bff-admin   starter-web + coremall-comm + lombok + starter-test
```

---

## 四、仍待整理（与 BUG 清单关联，本次未动）

### 高：coremall-comm 是过重的"公共库"，污染所有下游

- 实际代码只用 `jackson-annotations`（`@JsonInclude`）和 `slf4j-api`（`MDC`）；analyze 证实 starter-web、starter-validation、spring-tx、starter-test 均为 Unused declared，slf4j-api/jackson-annotations 反而是 Used undeclared（靠传递编译）。
- pom 注释描述的 GlobalExceptionHandler 在本模块不存在（BUG 清单 #9）。
- 连锁后果：契约 jar product-api 依赖 comm 后，把 Tomcat + 完整 Web 栈传递给所有 Dubbo 消费方。
- 建议：comm 瘦身为仅 `jackson-annotations` + `slf4j-api`，移除三个 starter 与 spring-tx；provider 按 BUG #9 处置 advice 后显式补/删 spring-web。

### 中：provider 打包配置

- `spring-boot-maven-plugin` 的 mainClass 仍是不存在的 `ProductServiceApplication`（BUG 清单 #10，实际类是 ProductProviderApplication），fat jar `java -jar` 必失败；且自定义 repackage execution 与父 POM 默认绑定重复执行，建议删 execution 只留 configuration 并修正主类名。

### 低

1. product-api 的 lombok 零使用（全是 record），可移除该依赖。
2. Dubbo 的 JUnit exclusions 在 3.3.7 已冗余（不再 compile 传递 JUnit），可留作保险。
3. bff-admin 尚未依赖 product-api、无 Dubbo consumer，两进程未联通（BUG 清单 #20）；接入时注意 comm 瘦身后的结构。
4. analyze 的 Used undeclared 多为 starter 模式误报，starter 体系下可接受。

---

## 五、常用排查命令

```bash
export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64
./mvnw dependency:tree -DoutputFile=/tmp/deptree-\${project.artifactId}.txt   # 分模块依赖树
./mvnw -pl coremall-product/coremall-product-provider dependency:tree -Dverbose=true  # 看仲裁过程
./mvnw dependency:analyze                                                      # 未声明/未使用依赖
./mvnw -pl <module> help:effective-pom                                         # 查看生效后的最终 pom
unzip -p <jar> META-INF/MANIFEST.MF | grep Start-Class                         # 核对 fat jar 主类
```
