# Build context MUST be the repository root, e.g.:
#   docker build -f receiver-service/Dockerfile -t receiver-service:latest .

# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

COPY pom.xml ./pom.xml
COPY common ./common
COPY receiver-service ./receiver-service

RUN mvn -q -pl common,receiver-service -am -DskipTests package

# ---- Runtime stage ----
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

RUN useradd -r -u 1001 appuser
COPY --from=build /build/receiver-service/target/receiver-service.jar /app/app.jar

# Hazelcast (unlike Ignite) needs no special JVM module-opens flags on Java 17+.
ENV JAVA_OPTS=""
EXPOSE 8081

USER appuser
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
