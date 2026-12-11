# coremall 全项目 BUG 审计清单（只盘点，未修正）

> 审计日期：2026-12-11
> 范围：工作区当前未提交的 DDD 多模块重构（43 文件变更，包名 `com.kern` → `com.juny`，单模块 → 6 个 Maven 模块：coremall-comm、coremall-product-api、coremall-product-provider、coremall-bff-admin）。
> 方法：分模块通读全部源码 + 对每条结论回源码 / MapStruct 生成代码 / DDL 逐条人工复核。
> 总体结论：**项目当前可以编译，但创建 / 查询 / 更新 / 删除四条主链路按 `schema.sql` 实际运行全部会失败，fat jar 也无法启动。**

---

## 一、BUG 是如何查出来的（定位方法）

| 方法 | 具体做法 | 查出的代表问题 |
|---|---|---|
| DDL × PO × MapStruct 三方对齐 | 拿 `schema.sql` 约束/列名反推 PO 字段，再读 `target/generated-sources` 里的生成 Impl | #1 #2 #3 #5 #11 |
| 同文件正反用法对比 | `ProductRepositoryImpl` 第 51 行 `id.value()` 正确、第 54 行直接传 `id` 错误 | #4 |
| 框架语义核验 | @TableLogic 只对 mapper.delete 生效、@Version 遇 null 跳过、@DubboService 是类型级注解、`ResponseEntity.status` 合法范围 100–999、Caffeine 不允许 null key | #6 #8 #14 #16 #21 |
| grep 调用方/死代码分析 | 全仓库搜 `assignSkuCode`、`publish()`、`regenerateProductNo`、`ProductStatusEnum` 等 | #1 #7 #13 |
| 注解落点 vs 实际入口 | grep 全仓 `@RestController`/`@DubboService`，发现 advice 在无 Controller 的进程、Web 进程无 advice | #9 |
| 配置/打包物核对 | pom mainClass 与主类全名比对、yaml 包名与真实包名比对、@Bean 缺失、环境变量依赖 | #10 #16 #17 #19 |
| 契约字段比对 | request record 与 command record 字段名/类型逐个对照 | #2 #27 |

---

## 二、P0：主链路必然失败（10 项，均已复核）

### #1 商品创建在 INSERT 阶段必然失败（两个 NOT NULL 断点）

- `schema.sql:14` `category_id BIGINT UNSIGNED NOT NULL`；但领域 `Product` 没有 categoryId，`ProductPoConverter.java:27-31` 无该映射，生成代码 `ProductPoConverterImpl.java:28-39` 不 set → null，MySQL 严格模式直接报错。
- `schema.sql:42` `sku_code ... NOT NULL`；`Sku.assignSkuCode`（`Sku.java:49`）全仓库无调用方，新建 SKU 的 skuCode 恒 null → SKU insert 违反非空约束。
- 触发：任意 createProduct 调用，product 先报错；即使绕过，sku 必报错。

### #2 MapStruct 契约错配：brandName 静默丢失、更新链路 categoryId 恒 null

- 请求是 `String brandName`（`CreateProductRequest.java:23`），命令要 `Long brandId`（`CreateProductCommand.java:15`）；生成 Impl `ProductApiConverterImpl.java:40` 写死 `Long brandId = null`；更新侧 `:64-65` categoryId/brandId 双 null（`UpdateProductRequest` 本身无 categoryId 字段）。
- 后果：`ProductCreateAppService.java:59` 品牌校验是死代码、品牌永远挂不上；`ProductUpdateAppService.java:52-58` 类目变更分支不可达。

### #3 SKU 规格 attributes 永不落库

- `ProductPoConverter.java:36` `@Mapping(target="attributes", ignore=true)`，而 `schema.sql:49` 有 JSON 列；用户传入的规格 Map 被静默丢弃，读回时 `parseAttributes` 只得空 map。

### #4 findById 把值对象当 SQL 参数，get/update/delete 全挂

- `ProductRepositoryImpl.java:54` `.eq(SkuPO::getProductId, id)` 传的是 `ProductId` record（对比 `:51` 正确的 `id.value()`）。MySQL 驱动对未知类型 `setObject` 抛 `SQLException: Can't infer the SQL type...`。三条需要先加载聚合的链路全部在仓储层失败。

### #5 PO 时间字段与表列名不匹配

- `ProductPO.java:29-30` `createAt/updateAt` 经下划线映射得到 `create_at/update_at`，表实际是 `created_at/updated_at`（`schema.sql:26-28`）→ MP 自动 SQL 报未知列；`SkuPO.java:33-34` 半错（createdAt 对、updateAt 错）。
- 连带：`ProductQueryMapper.xml:8` 显式 select 了正确列名，但 `ProductQueryMapper.java:43` 取 `getCreateAt()` 仍恒为 null。旁证：`CategoryPO/BrandPO` 用的是正确命名，属手误。

### #6 逻辑删除实际不生效

- `ProductDeleteAppService.java:39` 走 `save → updateById`；领域模型无 deleted 字段，PO.deleted=null，MP 默认 NOT_NULL 策略跳过该列 → deleted 永远为 0，只改了 status='DELETED'。分页 XML `WHERE deleted=0` 仍能查到"已删除"商品；`ProductRepositoryImpl.java:52` 的 `getDeleted()==1` 是死代码。

### #7 product_no 冲突重试必然再次失败

- `ProductCreateAppService.java:83-95` catch `DuplicateKeyException` 后用**同一对象、同一 productNo** 再 save 一次，从未重新发号（`noGen.nextProductNo()` 未在重试中调用，专门设计的 `Product.regenerateProductNo`（`Product.java:94`）无调用方）→ 同一唯一键确定性二次冲突，最终抛 PRODUCT_ID_GENERATE_FAILED。

### #8 CommErrorCode 状态码恒为 0，异常处理器自身崩溃

- `CommErrorCode.java:40-42` `getHttpStatus()` 返回 0、`:45-47` `getLogLevel()` 返回 null；`ProductExceptionHandler.java:47/57/64` 用它 `ResponseEntity.status(0)` → Spring 断言 100–999 失败抛 `IllegalArgumentException`，处理器二次崩溃，客户端拿到容器级 500 而非统一信封。

### #9 异常处理器放错进程 + 领域异常继承断裂

- grep 证实 provider 内没有任何 `@RestController`（唯一入口是 `ProductApiFacade.java:20` 的 `@DubboService`），`@RestControllerAdvice`（`ProductExceptionHandler.java:23`）在 Dubbo 进程里无的放矢；真正的 Web 进程 bff-admin 反而没有 advice，校验失败返回 Spring 默认错误 JSON。
- `InvalidStatusTransitionException.java:12`、`PriceMismatchException.java:10` 直接 extends RuntimeException，不继承 `ProductDomainException.java:10` → handler `:44` 专门分支拦不到，全部漏到兜底 Exception 当成系统错误。

### #10 fat jar 主类名配错，java -jar 启动即 ClassNotFoundException

- provider `pom.xml:244` mainClass 写的是 `...ProductServiceApplication`，实际主类是 `ProductProviderApplication.java:17`；target 内 jar 的 MANIFEST `Start-Class` 已确认指向不存在的旧类名。

---

## 三、P1：数据一致性 / 配置 / 中间件（13 项）

11. **乐观锁全链路失效**：领域 Product/Sku 无 version 字段，生成 Impl 从不 set version（null），`OptimisticLockerInnerInterceptor`（`MybatisPlusConfig.java:21`）对 null 直接跳过，丢失更新无防护。
12. **SKU 全量删插、身份漂移**：`ProductRepositoryImpl.java:40-46` 每次 save 先逻辑删再用新雪花 ID 重插；更新即换 skuId，订单/购物车引用悬空，t_sku 累积软删行；删除流程用 reconstitute 的旧 id 重插还会撞主键；`uk_sku_code(sku_code, deleted)`（schema.sql:57）与逻辑删除组合存在二次唯一键冲突隐患。
13. **上架/下架状态机不可达**：`Product.publish()/offShelf()` 无调用方、ProductApi 无上架接口，ON_SHELF 无法产生；`ProductPublishConsumer.java:24-31` 是空 try 块，监听的 PUBLISHED 事件无生产者；`ProductStatusEnum` 零引用死代码。
14. **Dubbo 方法级注解误用 + 版本不一致**：`ProductApi.java:15-28` 在接口方法上标类型级注解 `@DubboService`，timeout/retries/cluster 全部不生效，实际只有 `ProductApiFacade.java:20` 类级默认配置 → 非幂等 create 超时后可能被 failover 重复执行；api 用 dubbo 3.3.7、provider 用 3.3.0。
15. **MQ 三连**：topic 拼写错误 `"proudct-deleted-topic"`（`ProductEventPublisherImpl.java:47`）；`publishAfterCommit` 无事务时没有 else 分支、消息静默丢弃（`:63-73`，与 Javadoc `:57` "立即发送"矛盾）；doSend 失败仅 log 无重试/本地消息表。
16. **provider 裸启动失败**：`IdGeneratorConfig.java:18` 构建 Bean 时调 `WorkerIdResolver.resolve()`，缺少 `-Dmall.id.worker-id`/`WORKER_ID`/`POD_NAME` 即抛 IllegalStateException（`WorkerIdResolver.java:23`）。
17. **自定义 IdentifierGenerator 未注册**：`MybatisIdConfig.java:15` 方法漏标 `@Bean`。
18. **缓存失效早于事务提交**：三个 AppService 的 `cacheRepository.evict` 在事务内同步执行（如 `ProductCreateAppService.java:98`），回滚后缓存已清、存在并发回填旧值窗口；`ProductQueryAppService.java:31` 注释宣称"Caffeine+Redis 两级"，实际 `ProductCacheRepository` 只有 Redis 一级。
19. **中间件配置全缺 + 明文密码**：`application.yaml` 无 dubbo registry、rocketmq name-server、redis 连接配置；`:11` 明文数据库密码；`:34-35` 日志包名是过时的 `com.kern.coremall.productservice`，调试日志不生效。
20. **Dubbo 校验休眠 + BFF 空壳**：facade 未开 `validation="true"`，api 模块 DTO 上的 jakarta 约束在 RPC 侧全部休眠；`AdminProductService.java:20` create 直接 return null；bff-admin 不依赖 product-api、无 `@DubboReference`，两个进程目前完全不联通，且 BFF 无全局异常处理器。
21. **CategoryLocalAdapter 空指针**：`:35` 未对 null categoryId 防御（对照 `BrandLocalAdapter.java:32` 有），Caffeine 对 null key 直接 NPE。
22. **已"删除"商品仍可改名**：`Product.updateBasicInfo`（`Product.java:109-120`）不校验 DELETED 状态，叠加 #6 逻辑删除失效。
23. **零价防线缺口**：`SkuDTO` 要求 ≥0.01 但 provider 端校验未启用；`Money.of` 允许 0（`Money.java:14`），唯一拦零价的 `publish()` 又不可达（#13）。

---

## 四、P2：健壮性 / 整洁度 / 文档（10 项）

24. 孤儿 `ProductSkuMapper.xml`：namespace 是旧包 `com.kern...ProductSkuMapper`、表 `t_product_sku`、列 `spu_id/spec_json` 均不存在于当前 DDL，仍会被 mapper-locations 加载，误调用即炸。
25. `ProductPoConverter.java:64` 每次解析都 new ObjectMapper()，且 catch 吞异常返回空 map，脏数据不可观测。
26. `JacksonConfig.java:17,20` 类与 @Bean 全被注释，定制配置死亡（Boot 自动装配的 JavaTimeModule 仍在，仅自定义格式失效）。
27. `ProductAssembler.java:24` 显式 ignore categoryId → 所有详情响应 categoryId 恒 null；`ProductQueryMapper.java:42` 列表 SKU 恒为空 list。
28. `ErrorCode.category()`（`ErrorCode.java:46-48`）把 SUCCESS 码 `"000000"` 归类为 SYSTEM；`ErrorCategory`、`PageResponse`、`category()` 当前均无调用方。
29. `BizException` 无 cause 构造器、对 null errorCode 无防御（`BizException.java:14`），与 SystemException 能力不对称。
30. 11 个 api DTO record 与 `ProductEventMessage` 均未实现 Serializable，Dubbo Hessian2 序列化存在风险。
31. 零测试（仅存空目录，还残留 `com/juny/egomall` 旧包）；CLAUDE.md、`docs/提交记录.md` 整体过时（描述的还是单模块 product-service）；无 README。
32. 杂项：`ProductCreateAppService.java:86` 日志占位符拼成 `productNod`；类名 `ProductNotGeneratorConfig` 拼写错误（Not→No，功能正常）；`ProductMapper.java:11` 漏 @Mapper 靠 @MapperScan 兜底；yaml 全局 `id-type: auto` 与无自增列的 DDL 冲突（PO 上 ASSIGN_ID 暂时覆盖）；`ProductRepositoryImpl.java:52` Integer 拆箱有理论 NPE 风险（DB NOT NULL 兜底，低危）。
33. comm 模块 `pom.xml:17,26-36` 注释声称提供 GlobalExceptionHandler，实际该类不存在于 comm，且无 `AutoConfiguration.imports`，能力描述与实现不符。

---

## 五、建议的修复顺序（本次不执行）

1. **第一批（打通主链路）**：#10 主类名 → #2 契约字段（统一 brandId/brandName、补 categoryId）→ #1 categoryId/skuCode 落库 → #3 attributes → #5 时间列名 → #4 ProductId 参数 → #8 状态码。
2. **第二批（一致性）**：#6 逻辑删除、#7 重试重新发号、#11 乐观锁、#12 SKU 持久化策略、#9 异常体系与处理器归位。
3. **第三批（中间件与配置）**：#14 Dubbo 注解与版本、#15 MQ、#16/#17 ID 装配、#19 配置补齐、#20 BFF 联通。
4. **收尾**：P2 清理 + 补测试（MapStruct 映射测试、仓储集成测试、状态机单测）+ 更新过时文档。
5. 防御性手段：MapStruct 开 `unmappedTargetPolicy = ReportingPolicy.ERROR`，让 #2 类问题在编译期暴露。

## 六、修复后的验证方式

- 编译：`export JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 && ./mvnw clean verify`（本机默认 JAVA_HOME 是 Java 17，必须显式切换）。
- 打包物检查：`unzip -p target/*.jar META-INF/MANIFEST.MF | grep Start-Class`。
- 端到端：用 Testcontainers MySQL 执行 `schema.sql` 后跑 create→get→list→update→delete 全链路，断言 category_id/sku_code/attributes/时间列均正确落库与回读。
- 补回归测试后再启用 CI；当前 `mvn test` 执行 0 个用例，不能作为质量门禁。
