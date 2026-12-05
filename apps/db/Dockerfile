# PostgreSQL 17 for the isolated WOM POC.
# Build:  docker compose build db
# Run:    docker compose up -d db
# The official image already runs as the non-root `postgres` user and reads its
# credentials from POSTGRES_* environment variables supplied by compose.
# This image only pins the version so the stack builds `legacy_modernization-db`
# instead of pulling an implicit `postgres:latest`.
FROM postgres:17.12-alpine

# Fail fast: a container without a password must not start.
ENV POSTGRES_INITDB_ARGS="--data-checksums"
