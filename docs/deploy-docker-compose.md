cd deploy/docker-compose
chmod +x init.sh

# 首次：生成配置、提取 SQL、创建网络（此时 RocketMQ 卷可能还不存在）
./init.sh dev

# 启动中间件（rocketmq-init / elasticsearch-setup 两个一次性容器会自动完成
# RocketMQ 卷授权与 kibana_system 密码初始化，无需再重跑 init.sh）
docker compose --env-file .env.dev -f docker-compose.middleware.yml up -d

# 验证全部服务健康
./healthcheck.sh dev