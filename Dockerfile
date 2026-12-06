# =============================================================================
# campus-trade · 校园二手物品交易平台
#
# 运行栈：Tomcat 11 + JDK 21（Jakarta Servlet 6，不能换成 Tomcat 9）
# 构建：Maven 多阶段，WAR 部署为 /campus-trade 上下文
#
# 一、构建
#   docker build -t campus-trade:1.0.0 .
#   国内网络访问 Maven Central 容易握手失败，构建阶段默认走阿里云镜像；
#   海外网络或私有仓库可覆盖：--build-arg MAVEN_MIRROR=<你的仓库地址>，
#   传空值则使用官方 Central：--build-arg MAVEN_MIRROR=
#
# 二、准备数据库（只需一次，步骤见 docs/04-部署与测试.md §3）
#   执行 sql/01_schema.sql，按需执行 sql/02_seed.sql
#
# 三、运行（Docker Desktop，MySQL 在宿主机）
#   docker run -d --name campus-trade -p 8080:8080 \
#     -e DB_URL="jdbc:mysql://host.docker.internal:3306/campus_trade?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true" \
#     -e DB_USERNAME=root \
#     -e DB_PASSWORD="你的MySQL密码" \
#     -e APP_JWT_SECRET="至少32位的随机字符串" \
#     -v campus-trade-uploads:/data/uploads \
#     campus-trade:1.0.0
#
#   访问：http://localhost:8080/campus-trade/
#   Linux 下 host.docker.internal 需要加 --add-host=host.docker.internal:host-gateway，
#   或把 DB_URL 换成 MySQL 容器/服务的地址（如 jdbc:mysql://mysql:3306/...）。
#   生产环境务必覆盖 DB_PASSWORD 与 APP_JWT_SECRET，并关闭演示相关配置。
# =============================================================================

# ------------------------------- 构建阶段 -------------------------------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build

# 默认使用阿里云 Maven 镜像（见文件头）；MAVEN_MIRROR 为空时走官方 Central
ARG MAVEN_MIRROR=https://maven.aliyun.com/repository/public
RUN set -eux; \
    if [ -n "$MAVEN_MIRROR" ]; then \
        mkdir -p /root/.m2; \
        printf '%s\n' \
            '<settings xmlns="http://maven.apache.org/SETTINGS/1.0.0">' \
            '  <mirrors>' \
            '    <mirror>' \
            '      <id>docker-mirror</id>' \
            '      <mirrorOf>*</mirrorOf>' \
            "      <url>${MAVEN_MIRROR}</url>" \
            '    </mirror>' \
            '  </mirrors>' \
            '</settings>' \
            > /root/.m2/settings.xml; \
    fi

# 先只拷贝 pom.xml 解析依赖，源码改动时可以复用这一层缓存
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline

COPY src ./src

# 默认跳过测试（测试依赖 H2 与内嵌 Tomcat，建议在 CI 里单独执行 mvn test）；
# 需要在构建时跑测试可传 --build-arg MAVEN_ARGS=""
ARG MAVEN_ARGS="-DskipTests"
RUN mvn -B ${MAVEN_ARGS} package

# ------------------------------- 运行阶段 -------------------------------
FROM tomcat:11.0-jdk21-temurin

LABEL org.opencontainers.image.title="campus-trade" \
      org.opencontainers.image.description="校园二手物品交易平台（Tomcat 11 + JDK 21）"

# 与项目一致：JSON 时间格式 yyyy-MM-dd HH:mm:ss 取 JVM 默认时区
ENV TZ=Asia/Shanghai

# curl：健康检查用，Tomcat 基础镜像默认不带；
# 同时清掉 Tomcat 自带的 ROOT/docs/examples/manager，只保留本项目
RUN set -eux; \
    apt-get update; \
    apt-get install -y --no-install-recommends curl; \
    rm -rf /var/lib/apt/lists/*; \
    rm -rf "$CATALINA_HOME"/webapps/*; \
    mkdir -p /data/uploads

# 上传文件必须放在 Web 应用之外（AGENTS.md §2.9），用卷持久化，容器重建不丢图
ENV APP_UPLOAD_DIR=/data/uploads
VOLUME ["/data/uploads"]

# 部署为 /campus-trade，与文档和前端约定一致
COPY --from=build /build/target/campus-trade.war /usr/local/tomcat/webapps/campus-trade.war

# 数据库与业务配置全部通过环境变量注入（db.url -> DB_URL，
# app.jwt.secret -> APP_JWT_SECRET，其余同理）；不要在镜像里写死密码。
#
# 沿用基础镜像默认的 root 用户，避免卷/绑定挂载时上传目录不可写；
# 如需非 root，请自行 useradd 并 chown /data/uploads 与 $CATALINA_HOME。

EXPOSE 8080

# 只验证 Tomcat 已启动且应用已部署；数据库连通性不在这里判断
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD curl -fsS http://127.0.0.1:8080/campus-trade/ >/dev/null || exit 1

CMD ["catalina.sh", "run"]
