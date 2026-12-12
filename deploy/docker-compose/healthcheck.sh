#!/usr/bin/env bash
set -uo pipefail

ENV="${1:-dev}"
ENV_FILE=".env.${ENV}"
PASS=0
FAIL=0

check() {
    local name="$1" result="$2" expected="$3"
    if echo "$result" | grep -q "$expected"; then
        echo "  [PASS] ${name}"
        PASS=$((PASS+1))
    else
        echo "  [FAIL] ${name} — 实际: ${result}"
        FAIL=$((FAIL+1))
    fi
}

echo "=========================================="
echo " coremall 中间件健康检查 - 环境: ${ENV}"
echo "=========================================="

# MySQL
MYSQL_ROOT_PW=$(grep '^MYSQL_ROOT_PASSWORD=' "$ENV_FILE" | cut -d= -f2-)
check "MySQL 商品库" \
  "$(docker exec coremall-mysql-product mysql -uroot -p"$MYSQL_ROOT_PW" -e 'SELECT 1' 2>/dev/null)" \
  "1"

# Redis
REDIS_PW=$(grep '^REDIS_PASSWORD=' "$ENV_FILE" | cut -d= -f2-)
check "Redis" \
  "$(docker exec coremall-redis redis-cli -a "$REDIS_PW" ping 2>/dev/null)" \
  "PONG"

# Nacos
check "Nacos" \
  "$(curl -s http://localhost:8848/nacos/actuator/health)" \
  '"status":"UP"'

# RocketMQ NameServer
check "RocketMQ NameServer" \
  "$(docker logs coremall-rocketmq-namesrv 2>&1 | grep -c 'boot success')" \
  "[1-9]"

# RocketMQ Broker
check "RocketMQ Broker" \
  "$(docker logs coremall-rocketmq-broker 2>&1 | grep -c 'boot success')" \
  "[1-9]"

# Elasticsearch
ES_PW=$(grep '^ES_PASSWORD=' "$ENV_FILE" | cut -d= -f2-)
check "Elasticsearch" \
  "$(curl -s -u "elastic:$ES_PW" http://localhost:9200/_cluster/health)" \
  '"status"'

# Kibana
check "Kibana" \
  "$(curl -s -o /dev/null -w '%{http_code}' http://localhost:5601/api/status)" \
  "200"

# Dubbo Admin（可选控制台，未启动时跳过）
ADMIN_CODE=$(curl -s -o /dev/null -w '%{http_code}' --max-time 3 http://localhost:38080/ || true)
if [ "$ADMIN_CODE" = "000" ]; then
    echo "  [SKIP] Dubbo Admin — 未启动（docker compose -f docker-compose.admin.yml up -d）"
else
    check "Dubbo Admin" "$ADMIN_CODE" "200"
fi

echo ""
echo "=========================================="
echo " 结果: ${PASS} 通过, ${FAIL} 失败"
echo "=========================================="

[ "$FAIL" -eq 0 ] && exit 0 || exit 1