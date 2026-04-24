FROM maven:3.9.0-eclipse-temurin-17 AS builder
WORKDIR /app

COPY pom.xml .
COPY account-service account-service/
COPY transaction-service transaction-service/
COPY notification-service notification-service/
COPY config-server config-server/

RUN mvn clean package -DskipTests -pl config-server -am

FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY --from=builder /app/config-server/target/config-server-*.jar app.jar
EXPOSE 8888
ENTRYPOINT ["java", "-jar", "app.jar"]