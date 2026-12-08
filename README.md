# MP Converte

Site para baixar vídeos do YouTube, Facebook e Instagram em **MP4** ou extrair o áudio em **MP3**, usando o
[yt-dlp](https://github.com/yt-dlp/yt-dlp) (código aberto).

| Pasta       | Tecnologia                                   |
|-------------|----------------------------------------------|
| `backend/`  | Java 21 + Spring Boot 4 (API REST + yt-dlp)  |
| `frontend/` | React 19 + Vite, servido por nginx em produção |

## Como funciona

```
Navegador ──► nginx (frontend :80) ──/api──► Spring Boot (:8080) ──► yt-dlp + ffmpeg
```

1. `POST /api/videos/lookups` `{ "url": "..." }` → inicia a busca do vídeo.
2. `GET /api/videos/lookups/{id}` → status (`RUNNING`, `DONE`, `ERROR`), progresso em % e, quando
   pronto, título, canal, miniatura, duração e as qualidades disponíveis
   (`resolution`, `maxHeight` e tamanho aproximado `approxBytes`). O progresso vem das etapas
   do yt-dlp (página, player, desafio do YouTube, formatos).
3. `POST /api/downloads` `{ "url": "...", "format": "MP4" | "MP3", "quality": 720 }` → cria o job. `quality` é o
   `maxHeight` de uma das qualidades listadas; o MP4 prefere H.264 (toca em qualquer aparelho) e usa
   AV1/VP9 só onde não há H.264 (acima de 1080p).
4. `GET /api/downloads/{id}` → status (`QUEUED`, `DOWNLOADING`, `PROCESSING`, `DONE`, `ERROR`) e progresso.
5. `GET /api/downloads/{id}/file` → entrega o arquivo. Ele é apagado após `FILE_TTL` (padrão 30 min).

Só são aceitos links do YouTube (`youtube.com`, `youtu.be`, `youtube-nocookie.com`), do Facebook
(`facebook.com`, `fb.watch`, `fb.com`) e do Instagram (`instagram.com`), sem login. Isso impede
que o servidor seja usado para acessar outros sites ou a rede interna. Posts do Instagram que só
abrem com login não podem ser baixados, e alguns chegam sem áudio para quem não está logado.

## Produção (Docker)

Requisitos: Docker e Docker Compose.

```bash
cp .env.example .env      # ajuste porta e limites se quiser
docker compose up -d --build
```

Acesse `http://localhost` (ou a porta definida em `APP_PORT`).

> **Windows:** se o terminal abrir com o drive em minúsculo (`c:\`, comum no VS Code), o
> `docker compose` falha com `additional privileges requested: pass "--allow=fs.read=...\Dockerfile"`.
> Use o atalho `.\compose` no lugar de `docker compose`, que corrige isso:
> `.\compose up -d --build`, `.\compose logs -f backend`, `.\compose down`.

Comandos úteis:

```bash
docker compose logs -f backend   # logs da API / yt-dlp
docker compose ps                # status e healthcheck
docker compose down              # parar
docker compose up -d --build     # atualizar após um git pull
```

### Testar os containers depois de uma atualização

Um comando faz o build, sobe os containers, espera ficarem saudáveis e testa a API de verdade
(site, link inválido, busca, download MP3 e MP4). No final mostra **PASSOU/FALHOU** com o tempo de
cada etapa e, se falhar, os logs do backend:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1                    # tudo
powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1 -Service frontend  # só reconstrói o frontend
powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1 -Service backend   # só reconstrói o backend
powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1 -SkipBuild         # testa as imagens atuais
powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1 -Keep              # deixa rodando em :8088
```

Ele roda em um projeto separado (`mp-converte-test`, porta 8088), sem mexer na instância de produção,
e apaga tudo no final. Os builds usam cache do Maven e do npm, então depois de uma mudança no código
o teste completo leva cerca de 1 minuto. O primeiro build da máquina leva uns 3 minutos.

O container do backend já inclui `yt-dlp`, `ffmpeg`, `python3` e `deno` (runtime JS que o yt-dlp
usa no YouTube). Por padrão o yt-dlp se atualiza ao iniciar o container (`YTDLP_AUTO_UPDATE=true`),
porque o YouTube muda com frequência. Se os downloads pararem de funcionar, reinicie o backend:
`docker compose restart backend`.

## Homologação (sem Docker)

Um único processo: o Spring Boot serve a API e o site compilado (`frontend/dist`), sem nginx.
Precisa de Java 21+, Node, `yt-dlp` e `ffmpeg` no PATH (`deno` é recomendado).

```powershell
powershell -ExecutionPolicy Bypass -File scripts\homolog.ps1              # compila e sobe em :8080
powershell -ExecutionPolicy Bypass -File scripts\homolog.ps1 -Port 9090   # outra porta
powershell -ExecutionPolicy Bypass -File scripts\homolog.ps1 -SkipBuild   # sobe sem recompilar
```

Configuração no perfil `backend/src/main/resources/application-homolog.yml`. Os downloads ficam em
`backend/data/downloads`. Mantenha o yt-dlp atualizado com `yt-dlp -U`.

## Desenvolvimento local

**Backend** (precisa do `yt-dlp` e do `ffmpeg` instalados e no PATH):

```bash
cd backend
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run
./mvnw test
```

No Windows: `winget install yt-dlp.yt-dlp` e `winget install Gyan.FFmpeg`.

**Frontend** (o Vite repassa `/api` para `localhost:8080`):

```bash
cd frontend
npm install
npm run dev                     # http://localhost:5173
```

## Configuração

| Variável                   | Padrão | Descrição                                   |
|----------------------------|--------|---------------------------------------------|
| `APP_PORT`                 | `80`   | Porta pública do site                       |
| `MAX_CONCURRENT_DOWNLOADS` | `3`    | Downloads simultâneos                       |
| `DOWNLOAD_TIMEOUT`         | `30m`  | Tempo máximo por download                   |
| `FILE_TTL`                 | `30m`  | Tempo até o arquivo ser apagado             |
| `MAX_VIDEO_DURATION`       | `1h`   | Vídeos mais longos (e lives) são recusados  |
| `MAX_FILE_SIZE`            | `4GB`  | Tamanho máximo por arquivo; qualidades maiores somem da lista |
| `COOKIES_FILE`             | `/run/secrets/mpconverte/cookies.txt` | Cookies de conta dedicada (de `./secrets/cookies.txt`), usados só na 2ª tentativa quando o vídeo pede login; vazio desliga |
| `YTDLP_AUTO_UPDATE`        | `true` | Atualiza o yt-dlp ao iniciar o container    |
| `YTDLP_VERSION`            | `latest` | Versão do yt-dlp instalada no build       |

## Proteções e desempenho

- **Limite por IP (nginx):** 10 buscas/downloads por minuto (folga de 5) e 20 chamadas de API por
  segundo (folga de 40). Acima disso a resposta é `429` com mensagem. Atrás de outro proxy (Caddy,
  Traefik), configure `real_ip` no nginx para o limite usar o IP do usuário e não o do proxy.
- **Limite de duração e tamanho:** aplicado na busca (vídeo recusado com mensagem; qualidades grandes
  somem da lista) e repetido no download (`--match-filters` e `--max-filesize` do yt-dlp), para valer
  mesmo chamando a API direto.
- **Cache de buscas:** 15 minutos por ID do vídeo (até 500 vídeos). A segunda busca responde em ~70 ms.

## Cookies da conta dedicada

Quando a tentativa com cookies também pede login (e o vídeo não é privado nem de membros), o
backend registra um aviso, no máximo 1 por hora. Para achar:

```bash
docker compose logs backend | grep COOKIES_EXPIRADOS
```

Para renovar: entre na conta dedicada no navegador, exporte os cookies do YouTube (formato
Netscape) para `secrets\cookies.txt` e rode no Windows, na raiz do projeto:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\enviar-cookies.ps1
```

Sem `-Servers`, envia para `serve@192.168.0.200`; para outros, `-Servers usuario@host1, usuario@host2`.

O script copia o arquivo para `/opt/mpconverte/secrets/cookies.txt` (outra pasta com `-RemoteDir`),
deixa-o legível só pelo usuário do container (precisa de root ou sudo sem senha; sem isso fica 644,
com aviso). Não precisa reiniciar: o backend lê o arquivo a cada tentativa com cookies.

### Aviso no Telegram

`scripts/alerta-cookies.sh` roda no servidor a cada hora, procura `COOKIES_EXPIRADOS` nos logs da
última hora e, se achar, manda uma mensagem no Telegram (no máximo uma a cada 24h; o horário do
último aviso fica em `secrets/.alerta-cookies.last`).

1. No Telegram, fale com o **@BotFather**, mande `/newbot`, escolha nome e usuário. Ele responde
   com o token (`123456:ABC...`).
2. Mande qualquer mensagem para o bot novo e abra no navegador
   `https://api.telegram.org/bot<TOKEN>/getUpdates`. O chat id é o número em `"chat":{"id":...}`.
3. No servidor, crie `/opt/mpconverte/secrets/telegram.env` (fora do Git) e proteja-o:

   ```bash
   TELEGRAM_BOT_TOKEN=123456:ABC...
   TELEGRAM_CHAT_ID=123456789
   ```

   ```bash
   chmod 600 /opt/mpconverte/secrets/telegram.env
   ```

4. Teste: `bash /opt/mpconverte/scripts/alerta-cookies.sh --teste` (deve chegar uma mensagem).
5. Agende no cron do usuário `serve` (`crontab -e`):

   ```cron
   0 * * * * flock -n /tmp/mpc-alerta-cookies.lock /bin/bash /opt/mpconverte/scripts/alerta-cookies.sh >> /var/log/mpc-alerta-cookies.log 2>&1
   ```

   O usuário precisa poder escrever em `/var/log/mpc-alerta-cookies.log` (crie o arquivo com
   `sudo touch` + `sudo chown serve` ou troque o caminho do log).

## Antes de expor na internet

- Coloque HTTPS na frente (Caddy, Traefik, ou Nginx Proxy Manager com Let's Encrypt).
- Os jobs ficam em memória: reiniciar o backend descarta downloads em andamento.

## Aviso legal

Use apenas para conteúdo que você tem direito de baixar. Respeite os direitos autorais e os
Termos de Serviço do YouTube.
