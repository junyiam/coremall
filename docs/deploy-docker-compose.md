cd deploy/docker-compose
chmod +x init.sh

# 首次：生成配置、提取 SQL、创建网络（此时 RocketMQ 卷可能还不存在）
./init.sh dev

# 启动中间件（rocketmq-init / elasticsearch-setup 两个一次性容器会自动完成
# RocketMQ 卷授权与 kibana_system 密码初始化，无需再重跑 init.sh）
docker compose --env-file .env.dev -f docker-compose.middleware.yml up -d

# 验证全部服务健康
./healthcheck.sh dev

# ==================== Dubbo Admin（可选，按需启动） ====================
# 服务/接口治理控制台：动态查看 Nacos 中注册的 Dubbo 应用、接口定义
# （方法签名、参数/返回值类型、提供者实例、路由规则等）
docker compose --env-file .env.dev -f docker-compose.admin.yml up -d

# 控制台地址：http://localhost:38080
# 登录账号：root/root（由 .env.dev 中 DUBBO_ADMIN_USER/PASSWORD 配置）
# Nacos 凭据：NACOS_USERNAME/NACOS_PASSWORD（默认 nacos/nacos），通过 URL 参数传给 Admin
#
# 已知局限：Admin 0.6.0 的 NacosOpenapiUtil 裸调 /nacos/v1/ns/service/subscribers
# 不带 token，Nacos 开启认证时该请求 403（日志可见 ERROR），仅影响"订阅者/消费者
# 连接信息"视图；服务列表、接口定义（方法签名/参数类型）、提供者实例均正常。