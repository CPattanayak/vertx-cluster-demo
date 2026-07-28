# Build context MUST be the repository root, e.g.:
#   docker build -f order-receiver-service/Dockerfile -t order-receiver-service:latest .

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml ./pom.xml
COPY common ./common
COPY order-receiver-service ./order-receiver-service
RUN mvn -q -pl common,order-receiver-service -am -DskipTests package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN useradd -r -u 1001 appuser
COPY --from=build /build/order-receiver-service/target/order-receiver-service.jar /app/app.jar
ENV JAVA_OPTS=""
EXPOSE 8082
USER appuser
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar /app/app.jar"]
