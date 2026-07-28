# Build context MUST be the repository root (where the parent pom.xml lives), e.g.:
#   docker build -f producer-service/Dockerfile -t producer-service:latest .

# ---- Build stage ----
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build

COPY pom.xml ./pom.xml
COPY common ./common
COPY producer-service ./producer-service

RUN mvn -q -pl common,producer-service -am -DskipTests package

# ---- Runtime stage ----
FROM eclipse-temurin:17-jre-jammy
WORKDIR /app

RUN useradd -r -u 1001 appuser
COPY --from=build /build/producer-service/target/producer-service.jar /app/app.jar

# Hazelcast (unlike Ignite) needs no special JVM module-opens flags on Java 17+.
ENV JAVA_OPTS=""
EXPOSE 8080

USER appuser
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
