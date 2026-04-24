FROM maven:3.9.0-eclipse-temurin-17 AS builder
WORKDIR /app

COPY pom.xml .
COPY account-service account-service/
COPY transaction-service transaction-service/
COPY notification-service notification-service/
COPY config-server config-server/

RUN mvn clean package -DskipTests -pl notification-service -am

FROM eclipse-temurin:17-jdk-alpine
WORKDIR /app
COPY --from=builder /app/notification-service/target/notification-service-*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-jar", "app.jar"]