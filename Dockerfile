# ==================== 构建阶段 ====================
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /build

# 先复制各级 POM 文件，利用 Docker 层缓存加速依赖下载
COPY pom.xml ./
COPY coremall-comm/pom.xml coremall-comm/
COPY coremall-product/pom.xml coremall-product/
COPY coremall-product/coremall-product-api/pom.xml coremall-product/coremall-product-api/
COPY coremall-product/coremall-product-provider/pom.xml coremall-product/coremall-product-provider/

# 预下载依赖（如果 pom 未变，这一层会被缓存）
RUN mvn -B -pl coremall-product/coremall-product-provider -am dependency:go-offline -DskipTests || true

# 复制源码并构建
COPY coremall-comm/src coremall-comm/src
COPY coremall-product/coremall-product-api/src coremall-product/coremall-product-api/src
COPY coremall-product/coremall-product-provider/src coremall-product/coremall-product-provider/src

RUN mvn -B -pl coremall-product/coremall-product-provider -am clean package -DskipTests

# ==================== 运行阶段 ====================
FROM eclipse-temurin:21-jre-jammy

# 安装 curl 用于健康检查，安装 tzdata 设置时区
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl tzdata \
    && ln -sf /usr/share/zoneinfo/Asia/Shanghai /etc/localtime \
    && echo "Asia/Shanghai" > /etc/timezone \
    && rm -rf /var/lib/apt/lists/*

# 创建非 root 用户
RUN groupadd -r coremall && useradd -r -g coremall -s /sbin/nologin coremall

WORKDIR /app

# 从构建阶段复制 jar
COPY --from=builder /build/coremall-product/coremall-product-provider/target/*.jar /app/app.jar

# 调整文件权限
RUN chown -R coremall:coremall /app

USER coremall

# JVM 参数：容器感知、G1 GC、OOM 时 dump 堆、随机熵源
ENV JAVA_OPTS="-XX:+UseContainerSupport \
    -XX:MaxRAMPercentage=75.0 \
    -XX:+UseG1GC \
    -XX:MaxGCPauseMillis=200 \
    -XX:+HeapDumpOnOutOfMemoryError \
    -XX:HeapDumpPath=/app/dumps \
    -Djava.security.egd=file:/dev/./urandom \
    -Duser.timezone=Asia/Shanghai"

# 应用端口：HTTP 8082、Dubbo Triple 50052、Dubbo QoS 22223
EXPOSE 8082 50052 22223

# 健康检查：与 docker-compose.app.yml 的 healthcheck 呼应
HEALTHCHECK --interval=30s --timeout=10s --start-period=60s --retries=3 \
    CMD curl -f http://localhost:8082/actuator/health || exit 1

# 用 exec 形式启动，确保 Java 进程是 PID 1，能接收 SIGTERM 优雅停机
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]