# Next.js web app (mockup + same-origin BFF proxy at /api/wom/*).
# Build:  docker compose build web
# Run:    docker compose up -d web
# WOM_API_BASE_URL is a runtime value (the proxy reads it per request), so it is
# passed by compose, not baked into the image.
# syntax=docker/dockerfile:1

FROM node:22-alpine AS deps
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci

FROM node:22-alpine AS build
WORKDIR /app
ENV NEXT_TELEMETRY_DISABLED=1
COPY --from=deps /app/node_modules ./node_modules
COPY . .
RUN npm run build

FROM node:22-alpine AS runtime
WORKDIR /app
ENV NODE_ENV=production \
    NEXT_TELEMETRY_DISABLED=1 \
    PORT=3000 \
    HOSTNAME=0.0.0.0

RUN addgroup -S web && adduser -S web -G web
COPY --from=build --chown=web:web /app ./

USER web
EXPOSE 3000
# `npm start` pins 127.0.0.1:3100 for local dev, so start Next directly.
CMD ["npx", "next", "start", "-p", "3000", "-H", "0.0.0.0"]
