# syntax=docker/dockerfile:1

FROM maven:3.9-eclipse-temurin-25 AS build

WORKDIR /app

COPY pom.xml ./
COPY server.app/pom.xml server.app/pom.xml
COPY server.dao/pom.xml server.dao/pom.xml
COPY server.domain/pom.xml server.domain/pom.xml
COPY server.json/pom.xml server.json/pom.xml
COPY server.services/pom.xml server.services/pom.xml

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp dependency:go-offline

COPY . .

RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -ntp clean verify

FROM eclipse-temurin:25-jre-alpine

LABEL version="1.2.0"
LABEL description="API Emulator Server con Java 25"
LABEL product="Spring Boot Server App"

RUN addgroup -S app && \
    adduser -S -G app app && \
    mkdir -p /app/logs && \
    chown -R app:app /app

COPY --from=build --chown=app:app /app/server.app/target/server.app-*.jar /app/servidor.jar

WORKDIR /app

USER app

ENV PORT=8050 \
    CONTEXT=/emulator \
    LOG_LEVEL=INFO \
    BD_ADDR=mysql \
    BD_PORT=3306 \
    BD_NAME=emulator \
    ENV=dev \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75.0"

EXPOSE 8050

HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
    CMD wget -q -O /dev/null "http://127.0.0.1:${PORT}${CONTEXT}/actuator/health" || exit 1

CMD ["java", "-jar", "/app/servidor.jar"]
