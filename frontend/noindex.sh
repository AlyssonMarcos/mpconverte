#!/bin/sh
# Servidor de teste (NOINDEX=true no .env): pede aos buscadores para nao indexar o site.
# O nginx oficial roda os scripts de /docker-entrypoint.d/ antes de iniciar.
set -e
if [ "$NOINDEX" = "true" ]; then
    printf 'User-agent: *\nDisallow: /\n' > /usr/share/nginx/html/robots.txt
    echo 'add_header X-Robots-Tag "noindex, nofollow" always;' > /etc/nginx/conf.d/noindex.inc
    echo "NOINDEX ativo: site fora dos buscadores"
fi
