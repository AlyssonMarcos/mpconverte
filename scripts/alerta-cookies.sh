#!/bin/bash
# Roda no servidor (cron, a cada hora): se o backend registrou COOKIES_EXPIRADOS na ultima hora,
# avisa o dono no Telegram. No maximo 1 aviso a cada 24h. Com --teste, so manda uma mensagem de teste.
#
#   0 * * * * flock -n /tmp/mpc-alerta-cookies.lock /bin/bash /opt/mpconverte/scripts/alerta-cookies.sh >> /var/log/mpc-alerta-cookies.log 2>&1
#
# Token e chat id em secrets/telegram.env (TELEGRAM_BOT_TOKEN=..., TELEGRAM_CHAT_ID=...), modo 600.
# Nunca use set -x aqui: imprimiria o token.
set -eu
cd "$(dirname "$0")/.."

ENV_FILE=secrets/telegram.env
# Em secrets/ (e nao em /tmp): sobrevive a reboot, entao reiniciar o servidor nao gera aviso repetido.
STATE_FILE=secrets/.alerta-cookies.last
INTERVALO=$((24 * 60 * 60))

if [ ! -r "$ENV_FILE" ]; then
    echo "$(date '+%F %T') faltando $PWD/$ENV_FILE (TELEGRAM_BOT_TOKEN e TELEGRAM_CHAT_ID); veja o README." >&2
    exit 1
fi
. "./$ENV_FILE"
if [ -z "${TELEGRAM_BOT_TOKEN:-}" ] || [ -z "${TELEGRAM_CHAT_ID:-}" ]; then
    echo "$(date '+%F %T') TELEGRAM_BOT_TOKEN ou TELEGRAM_CHAT_ID vazio em $PWD/$ENV_FILE." >&2
    exit 1
fi

enviar() {
    # URL pelo stdin (--config -): o token nao aparece no ps nem nas mensagens de erro.
    printf 'url = "https://api.telegram.org/bot%s/sendMessage"\n' "$TELEGRAM_BOT_TOKEN" |
        curl --config - --fail --silent --show-error --max-time 20 -o /dev/null \
            --data-urlencode "chat_id=$TELEGRAM_CHAT_ID" --data-urlencode "text=$1"
}

if [ "${1:-}" = "--teste" ]; then
    enviar "MP Converte: teste do aviso de cookies. Se chegou, a configuração está certa."
    echo "Mensagem de teste enviada."
    exit 0
fi

# Capturado em variavel (e nao em pipe) para uma falha do docker parar o script com erro.
LOGS=$(docker compose logs --no-color --since 65m backend)
if ! grep -q COOKIES_EXPIRADOS <<< "$LOGS"; then
    exit 0
fi

AGORA=$(date +%s)
ULTIMO=$(cat "$STATE_FILE" 2>/dev/null || true)
case "$ULTIMO" in ''|*[!0-9]*) ULTIMO=0 ;; esac
if [ $((AGORA - ULTIMO)) -lt "$INTERVALO" ]; then
    exit 0
fi

enviar "MP Converte: os cookies do YouTube venceram. Exporte um novo cookies.txt e rode scripts/enviar-cookies.ps1."
echo "$AGORA" > "$STATE_FILE"
echo "$(date '+%F %T') aviso de cookies vencidos enviado."
