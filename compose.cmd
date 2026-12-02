@echo off
rem Atalho para "docker compose" que funciona mesmo quando o terminal abre com o
rem drive em minusculo (ex.: c:\ no terminal do VS Code). O Docker Bake no Windows
rem compara caminhos diferenciando maiusculas e falha com:
rem   additional privileges requested: pass "--allow=fs.read=...\Dockerfile"
rem
rem Uso:  compose up -d --build   |   compose logs -f backend   |   compose down
setlocal
for %%L in (A B C D E F G H I J K L M N O P Q R S T U V W X Y Z) do (
    if /i "%~d0"=="%%L:" cd /d %%L:\
)
cd "%~p0"
docker compose %*
