# WOM API (Spring Boot modular monolith).
# Build:  docker compose build api
# Run:    docker compose up -d api
# The runtime container talks to the compose `db` service; it never reaches the
# legacy Oracle database, and the `local` profile below is the POC-only dev auth.
# syntax=docker/dockerfile:1

FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace

# Sources first, then the full reactor build. The Maven cache is kept in a
# BuildKit cache mount so rebuilds do not re-download every dependency.
COPY . .
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -DskipTests package

FROM eclipse-temurin:25-jre-alpine AS runtime
WORKDIR /app

RUN addgroup -S wom && adduser -S wom -G wom
COPY --from=build /workspace/wom-api/target/wom-api-*.jar /app/app.jar
RUN chown -R wom:wom /app

USER wom
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
