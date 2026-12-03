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

FROM node:22-alpine AS run
WORKDIR /app
ENV NODE_ENV=production
ENV NEXT_TELEMETRY_DISABLED=1
RUN addgroup -S next && adduser -S next -G next
COPY --from=build /app/.next/standalone ./
COPY --from=build /app/.next/static ./.next/static
COPY --from=build /app/public ./public
USER next
EXPOSE 3000
HEALTHCHECK --interval=10s --timeout=3s --start-period=20s --retries=20 \
  CMD wget -qO- http://127.0.0.1:3000/login | grep -q "WOM Credit" || exit 1
CMD ["node", "server.js"]
