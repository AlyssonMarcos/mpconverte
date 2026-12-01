#!/bin/sh
set -e

# O YouTube muda com frequencia; manter o yt-dlp atualizado evita downloads quebrados.
if [ "$YTDLP_AUTO_UPDATE" = "true" ]; then
    echo "Atualizando yt-dlp..."
    yt-dlp -U || echo "Aviso: nao foi possivel atualizar o yt-dlp, seguindo com a versao atual."
fi

echo "yt-dlp $(yt-dlp --version)"
exec java $JAVA_OPTS -jar /app/app.jar "$@"
