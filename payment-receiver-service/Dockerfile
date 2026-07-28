# Build context MUST be the repository root, e.g.:
#   docker build -f payment-receiver-service/Dockerfile -t payment-receiver-service:latest .

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml ./pom.xml
COPY common ./common
COPY payment-receiver-service ./payment-receiver-service
RUN mvn -q -pl common,payment-receiver-service -am -DskipTests package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN useradd -r -u 1001 appuser
COPY --from=build /build/payment-receiver-service/target/payment-receiver-service.jar /app/app.jar
ENV JAVA_OPTS=""
EXPOSE 8083
USER appuser
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
