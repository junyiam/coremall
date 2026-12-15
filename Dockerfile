# ==================== 构建阶段 ====================
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /build

# 先复制各级 POM 文件，利用 Docker 层缓存加速依赖下载
# 注意：根 pom 聚合了 4 个模块，reactor 解析要求所有模块的 pom 都在，
# 即使 -pl 只构建其中一部分；未选中模块的 src 不复制即可
COPY pom.xml ./
COPY coremall-comm/pom.xml coremall-comm/
COPY coremall-product/pom.xml coremall-product/
COPY coremall-product/coremall-product-api/pom.xml coremall-product/coremall-product-api/
COPY coremall-product/coremall-product-provider/pom.xml coremall-product/coremall-product-provider/
COPY coremall-bff/pom.xml coremall-bff/
COPY coremall-bff/coremall-bff-admin/pom.xml coremall-bff/coremall-bff-admin/
COPY coremall-auth/pom.xml coremall-auth/
COPY coremall-user/pom.xml coremall-user/
COPY coremall-user/coremall-user-api/pom.xml coremall-user/coremall-user-api/
COPY coremall-user/coremall-user-provider/pom.xml coremall-user/coremall-user-provider/

# 国内构建走阿里云 Maven 镜像，避免直连 Central 过慢
COPY docker/maven-settings.xml /usr/share/maven/conf/settings.xml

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

# 创建非 root 用户；-m 创建家目录，Dubbo 元数据缓存(~/.dubbo)与
# Nacos 客户端日志(~/logs/nacos)都需要可写的家目录
RUN groupadd -r coremall \
    && useradd -r -m -d /home/coremall -g coremall -s /sbin/nologin coremall

WORKDIR /app

# 从构建阶段复制 jar
COPY --from=builder /build/coremall-product/coremall-product-provider/target/*.jar /app/app.jar

# 调整文件权限并预置 OOM dump 目录
RUN mkdir -p /app/dumps && chown -R coremall:coremall /app /home/coremall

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