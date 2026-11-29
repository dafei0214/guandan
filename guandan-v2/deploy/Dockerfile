# 后端镜像（多阶段构建：Maven 打包 → JRE 运行）
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY server/pom.xml .
RUN mvn -q -B dependency:go-offline
COPY server/src ./src
COPY sql /sql
RUN mvn -q -B -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
ENV TZ=Asia/Shanghai JAVA_OPTS="-Xms256m -Xmx1024m"
COPY --from=build /src/target/guandan-server.jar app.jar
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -Djava.awt.headless=true -jar app.jar"]
