#!/bin/sh
# Roda no servidor (cron, a cada minuto): se o ramo atual tiver commit novo no GitHub,
# baixa e sobe os containers de novo. Sem commit novo, sai sem fazer nada.
#
#   * * * * * flock -n /tmp/mpc-deploy.lock /opt/mpconverte/scripts/auto-deploy.sh >> /var/log/mpc-deploy.log 2>&1
set -e
cd "$(dirname "$0")/.."

BRANCH=$(git rev-parse --abbrev-ref HEAD)
git fetch -q origin "$BRANCH"
if [ "$(git rev-parse HEAD)" = "$(git rev-parse "origin/$BRANCH")" ]; then
    exit 0
fi

echo "$(date '+%F %T') atualizando $BRANCH: $(git rev-parse --short HEAD) -> $(git rev-parse --short "origin/$BRANCH")"
# --ff-only: se alguem editou arquivos direto no servidor, para aqui em vez de sobrescrever.
git merge -q --ff-only "origin/$BRANCH"
docker compose up -d --build --remove-orphans
# Imagens antigas de cada deploy enchem o disco.
docker image prune -f > /dev/null
echo "$(date '+%F %T') pronto: $(git log --oneline -1)"
