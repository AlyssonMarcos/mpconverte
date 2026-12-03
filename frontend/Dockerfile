# syntax=docker/dockerfile:1

# ---------- Etapa 1: build do React ----------
FROM node:24-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
# Cache do npm entre builds: mudar dependencias nao baixa tudo de novo.
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
RUN npm run build

# ---------- Etapa 2: nginx servindo os arquivos e fazendo proxy da API ----------
FROM nginx:stable-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
COPY --chmod=755 noindex.sh /docker-entrypoint.d/40-noindex.sh
EXPOSE 80
HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --start-interval=2s --retries=3 \
    CMD wget -qO- http://127.0.0.1/ >/dev/null || exit 1
