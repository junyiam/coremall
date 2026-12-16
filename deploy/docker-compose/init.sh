#!/usr/bin/env bash
set -euo pipefail

# ==================== 参数校验 ====================
ENV="${1:-}"
if [[ "$ENV" != "dev" && "$ENV" != "prod" ]]; then
    echo "用法: ./init.sh <dev|prod>"
    echo "  dev  - 开发环境（brokerIP1=localhost，适配 IDE 本地调试）"
    echo "  prod - 生产环境（brokerIP1=coremall-rocketmq-broker，适配容器内调用）"
    exit 1
fi

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

ENV_FILE=".env.${ENV}"
SECRETS_DIR="secrets/${ENV}"
BROKER_IP=$([[ "$ENV" == "dev" ]] && echo "localhost" || echo "coremall-rocketmq-broker")
BROKER_CONF="./rocketmq/${ENV}/broker.conf"

echo "=========================================="
echo " coremall 中间件初始化 - 环境: ${ENV}"
echo "=========================================="

# ==================== 前置检查 ====================
command -v docker >/dev/null 2>&1 || { echo "ERROR: docker 未安装"; exit 1; }
docker compose version >/dev/null 2>&1 || { echo "ERROR: docker compose (v2) 未安装"; exit 1; }
command -v openssl >/dev/null 2>&1 || { echo "ERROR: openssl 未安装"; exit 1; }

# ==================== 1. 生成环境变量文件 ====================
gen_password() {
    openssl rand -base64 32 2>/dev/null | tr -d '/+=' | head -c 24
}

if [ -f "$ENV_FILE" ]; then
    echo "WARN: ${ENV_FILE} 已存在，跳过密码生成。如需重置请先删除该文件和 ${SECRETS_DIR}/"
else
    echo ">>> 生成 ${ENV} 环境随机密码..."
    cat > "$ENV_FILE" <<EOF
# coremall ${ENV} 环境配置，自动生成于 $(date '+%Y-%m-%d %H:%M:%S')
# 重置方式：删除本文件和 ${SECRETS_DIR}/ 后重新执行 ./init.sh ${ENV}

# ==================== MySQL ====================
MYSQL_ROOT_PASSWORD=$(gen_password)
MYSQL_PASSWORD=$(gen_password)

# ==================== Redis ====================
REDIS_PASSWORD=$(gen_password)

# ==================== Nacos ====================
NACOS_MYSQL_ROOT_PASSWORD=$(gen_password)
NACOS_MYSQL_PASSWORD=$(gen_password)
NACOS_AUTH_TOKEN=$(openssl rand -base64 64 | tr -d '/+=' | head -c 64)
NACOS_AUTH_IDENTITY_KEY=serverIdentity
NACOS_AUTH_IDENTITY_VALUE=security
NACOS_USERNAME=nacos
NACOS_PASSWORD=nacos

# ==================== Dubbo Admin ====================
DUBBO_ADMIN_USER=root
DUBBO_ADMIN_PASSWORD=root

# ==================== Elasticsearch ====================
ES_PASSWORD=$(gen_password)
KIBANA_SYSTEM_PASSWORD=$(gen_password)

# ==================== RocketMQ ====================
ROCKETMQ_BROKER_CONF=${BROKER_CONF}

# ==================== 应用 ====================
# Spring profile 与 init.sh 的环境参数对齐：./init.sh dev → dev，prod → prod
SPRING_PROFILES_ACTIVE=${ENV}
# bff-admin 验签与 auth 服务签发共用，HS256 要求至少 32 字节
JWT_SECRET=$(openssl rand -base64 48 | tr -d '\n')
WORKER_ID=0
TRACING_SAMPLE=$([[ "$ENV" == "dev" ]] && echo "1.0" || echo "0.1")
APP_VERSION=1.0.0
EOF
    echo "    已生成 ${ENV_FILE}"
fi

# ==================== 2. 生成 secrets 目录 ====================
mkdir -p "$SECRETS_DIR"
chmod 700 "$SECRETS_DIR"

declare -A SECRET_MAP=(
    ["mysql_root_password"]="MYSQL_ROOT_PASSWORD"
    ["mysql_password"]="MYSQL_PASSWORD"
    ["redis_password"]="REDIS_PASSWORD"
    ["nacos_mysql_root_password"]="NACOS_MYSQL_ROOT_PASSWORD"
    ["nacos_mysql_password"]="NACOS_MYSQL_PASSWORD"
    ["es_password"]="ES_PASSWORD"
)

for file in "${!SECRET_MAP[@]}"; do
    var="${SECRET_MAP[$file]}"
    if [ ! -f "${SECRETS_DIR}/${file}" ]; then
        grep "^${var}=" "$ENV_FILE" | cut -d= -f2- > "${SECRETS_DIR}/${file}"
        echo "    已生成 ${SECRETS_DIR}/${file}"
    fi
done
chmod 600 "${SECRETS_DIR}"/*

# ==================== 3. 提取 Nacos 建表脚本 ====================
mkdir -p nacos-init-sql
if [ ! -f nacos-init-sql/01-nacos-schema.sql ]; then
    echo ">>> 从 Nacos 镜像提取建表脚本..."
    cid=$(docker create nacos/nacos-server:v2.4.3)
    docker cp "$cid":/home/nacos/conf/mysql-schema.sql \
        nacos-init-sql/01-nacos-schema.sql
    docker rm "$cid"
    echo "    已提取 nacos-init-sql/01-nacos-schema.sql"
fi

if [ ! -f nacos-init-sql/02-init-admin-user.sql ]; then
    cat > nacos-init-sql/02-init-admin-user.sql <<'EOF'
USE `nacos_config`;
INSERT INTO `users` (`username`, `password`, `enabled`)
VALUES ('nacos', '$2a$10$EuWPZHzz32dJN7jexM34MOeYirDdFAZm2kuWj7VEOJhhZkDrxfvUu', TRUE);
INSERT INTO `roles` (`username`, `role`)
VALUES ('nacos', 'ROLE_ADMIN');
EOF
    echo "    已生成 nacos-init-sql/02-init-admin-user.sql"
fi

# ==================== 4. 生成 RocketMQ broker.conf ====================
mkdir -p "rocketmq/${ENV}"
BROKER_CONF="rocketmq/${ENV}/broker.conf"
if [ ! -f "$BROKER_CONF" ]; then
    cat > "$BROKER_CONF" <<EOF
brokerClusterName = DefaultCluster
brokerName = broker-a
brokerId = 0
deleteWhen = 04
fileReservedTime = 48
brokerRole = ASYNC_MASTER
flushDiskType = ASYNC_FLUSH
autoCreateTopicEnable = true
autoCreateSubscriptionGroup = true
listenPort = 10911
namesrvAddr = coremall-rocketmq-namesrv:9876
brokerIP1 = ${BROKER_IP}
EOF
    echo "    已生成 ${BROKER_CONF}（brokerIP1=${BROKER_IP}）"
fi

# ==================== 5. 检查商品库建表脚本 ====================
mkdir -p init-sql
if [ ! -f init-sql/05-product-schema.sql ]; then
    echo "WARN: init-sql/05-product-schema.sql 不存在，请从项目仓库复制商品库建表 SQL"
fi
chmod 644 init-sql/*.sql 2>/dev/null || true
chmod 644 nacos-init-sql/*.sql 2>/dev/null || true
chmod 644 "$BROKER_CONF"

# ==================== 6. 创建 Docker 网络 ====================
if ! docker network inspect coremall-net >/dev/null 2>&1; then
    docker network create coremall-net
    echo "    已创建 Docker 网络 coremall-net"
fi

# ==================== 7. 修复 RocketMQ 日志卷权限并创建 rocketmqlogs 子目录 ====================
echo ">>> 修复 RocketMQ 卷权限并创建 rocketmqlogs 子目录（UID 3000）..."
for volume in coremall_rocketmq-namesrv-logs coremall_rocketmq-broker-logs coremall_rocketmq-broker-store; do
    if docker volume inspect "$volume" >/dev/null 2>&1; then
        docker run --rm -v "${volume}:/data" alpine sh -c \
          "mkdir -p /data/rocketmqlogs && chown -R 3000:3000 /data && chmod -R 755 /data" >/dev/null
        echo "    已修复 ${volume}（含 rocketmqlogs 子目录）"
    else
        echo "    跳过 ${volume}（卷尚未创建，首次 up 后需重新执行本脚本）"
    fi
done

# ==================== 8. 输出结果 ====================
echo ""
echo "=========================================="
echo " 初始化完成 - 环境: ${ENV}"
echo "=========================================="
echo ""
echo " 环境变量文件: ${ENV_FILE}"
echo " Secrets 目录: ${SECRETS_DIR}/"
echo " Broker 配置:  ${BROKER_CONF}（brokerIP1=${BROKER_IP}）"
echo ""
echo " 查看密码:"
echo "   grep PASSWORD ${ENV_FILE}"
echo ""
echo " 启动中间件:"
echo "   docker compose --env-file ${ENV_FILE} -f docker-compose.middleware.yml up -d"
echo ""
echo " 启动应用:"
echo "   docker compose --env-file ${ENV_FILE} -f docker-compose.app.yml up -d"
echo ""
echo " Nacos 控制台默认账号：nacos / nacos（首次登录后立即修改）"
echo ""
echo " RocketMQ 卷权限已由 compose 中的 rocketmq-init 服务在首次 up 时自动修复，"
echo " 无需再次执行本脚本；第 7 步仅作为手动修复的兜底手段。"
echo ""