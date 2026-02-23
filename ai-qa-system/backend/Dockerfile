# ========== 构建阶段 ==========
FROM crpi-cw3ce781z0lkx3jp.cn-hangzhou.personal.cr.aliyuncs.com/nx-yyds/maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn package -DskipTests -B

# ========== 运行阶段 ==========
FROM crpi-cw3ce781z0lkx3jp.cn-hangzhou.personal.cr.aliyuncs.com/nx-yyds/eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "app.jar"]
