# GoaliasOS Docker 镜像
# 基于 Eclipse Temurin JRE 17（轻量级）
FROM eclipse-temurin:17-jre-alpine

# 设置时区
ENV TZ=Asia/Shanghai
RUN ln -snf /usr/share/zoneinfo/$TZ /etc/localtime && echo $TZ > /etc/timezone

# 创建工作目录
WORKDIR /app

# 创建必要的目录结构
RUN mkdir -p /app/logs

# 复制 JAR 文件（需要先在本地打包: mvn clean package -DskipTests）
COPY GoaliasOS.jar /app/GoaliasOS.jar

# 暴露端口
EXPOSE 7000

# JVM 参数优化
# -Xms384m: 初始堆内存
# -Xmx384m: 最大堆内存
ENV JAVA_OPTS="-Xms256m -Xmx320m \
  -XX:+UseContainerSupport \
  -XX:+UseG1GC \
  -XX:MaxGCPauseMillis=200 \
  -XX:MetaspaceSize=96m \
  -XX:MaxMetaspaceSize=192m \
  -XX:MaxDirectMemorySize=64m \
  -XX:ReservedCodeCacheSize=64m \
  -XX:+ExitOnOutOfMemoryError \
  -XX:+HeapDumpOnOutOfMemoryError \
  -XX:HeapDumpPath=/app/logs"
# 启动命令
# 定义启动命令
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar GoaliasOS.jar"]

#sudo docker build -t goaliasos:latest .
#
#sudo docker run -d \
#        --name goaliasos \
#        --restart always \
#        --network goaliasNet \
#        -p 7000:7000 \
#        -v $(pwd)/config:/app/os-startup/src/main/resources \
#        -v $(pwd)/logs:/app/logs \
#        -e GOALIAS_PASSWORD=$GOALIAS_PASSWORD \
#        -e GOALIAS_SERVER_IP=$GOALIAS_SERVER_IP \
#        -e GOALIAS_DOMAIN_NAME=$GOALIAS_DOMAIN_NAME \
#        -e UAPI_API_KEY=$UAPI_API_KEY \
#        -e GOALIAS_MAIL_USERNAME=$GOALIAS_MAIL_USERNAME \
#        -e GOALIAS_MAIL_PASSWORD=$GOALIAS_MAIL_PASSWORD \
#        -e MCP_API_KEY=$MCP_API_KEY \
#        -e PINECONE_API_KEY=$PINECONE_API_KEY \
#        goaliasos:latest
