# syntax=docker/dockerfile:1

# ---------- Etapa 1: build do jar ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# O cache do ~/.m2 sobrevive entre builds: mudar o codigo nao baixa as dependencias de novo.
# Os testes rodam fora do Docker (./mvnw test e scripts/smoke-test.ps1).
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# ---------- Etapa 2: imagem de execucao ----------
FROM eclipse-temurin:21-jre

# ffmpeg: junta audio+video e converte para mp3 | python3: roda o yt-dlp
RUN apt-get update \
    && apt-get install -y --no-install-recommends ffmpeg python3 curl ca-certificates unzip \
    && rm -rf /var/lib/apt/lists/*

# yt-dlp (ultima versao). Para fixar uma versao: --build-arg YTDLP_VERSION=2026.11.23
ARG YTDLP_VERSION=latest
RUN if [ "$YTDLP_VERSION" = "latest" ]; then \
        URL=https://github.com/yt-dlp/yt-dlp/releases/latest/download/yt-dlp; \
    else \
        URL=https://github.com/yt-dlp/yt-dlp/releases/download/${YTDLP_VERSION}/yt-dlp; \
    fi \
    && mkdir -p /opt/yt-dlp \
    && curl -fsSL -o /opt/yt-dlp/yt-dlp "$URL" \
    && chmod a+rx /opt/yt-dlp/yt-dlp
# Pasta propria (e nao /usr/local/bin): o "yt-dlp -U" grava yt-dlp.new ao lado do
# binario e renomeia, entao o usuario precisa poder escrever no diretorio.
ENV PATH="/opt/yt-dlp:${PATH}"

# Deno: runtime JavaScript que o yt-dlp usa para resolver os desafios do YouTube
ARG TARGETARCH
RUN case "${TARGETARCH:-amd64}" in \
        arm64) DENO_ARCH=aarch64 ;; \
        *)     DENO_ARCH=x86_64 ;; \
    esac \
    && curl -fsSL -o /tmp/deno.zip \
       "https://github.com/denoland/deno/releases/latest/download/deno-${DENO_ARCH}-unknown-linux-gnu.zip" \
    && unzip -q /tmp/deno.zip -d /usr/local/bin \
    && rm /tmp/deno.zip \
    && chmod a+rx /usr/local/bin/deno

# Usuario sem privilegios. Ele e dono da pasta do yt-dlp para conseguir se atualizar (yt-dlp -U).
RUN useradd --system --create-home --uid 10001 app \
    && mkdir -p /data/downloads \
    && chown -R app:app /data /opt/yt-dlp

WORKDIR /app
COPY --from=build /app/target/app.jar app.jar
COPY docker-entrypoint.sh /usr/local/bin/docker-entrypoint.sh
RUN chmod a+rx /usr/local/bin/docker-entrypoint.sh

USER app
ENV DOWNLOAD_DIR=/data/downloads \
    YTDLP_AUTO_UPDATE=true \
    JAVA_OPTS="-XX:MaxRAMPercentage=75"

EXPOSE 8080
# --start-interval: enquanto sobe, checa a cada 2s (e nao a cada 30s), entao o
# frontend, que espera o backend ficar saudavel, sobe logo.
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --start-interval=2s --retries=3 \
    CMD curl -fs http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["docker-entrypoint.sh"]
