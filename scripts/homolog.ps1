# Roda o MP Converte em homologacao sem Docker.
# Compila o frontend e o backend e sobe tudo em http://localhost:8080 (ou -Port).
#
# Uso (na raiz do projeto):
#   powershell -ExecutionPolicy Bypass -File scripts\homolog.ps1
#   powershell -ExecutionPolicy Bypass -File scripts\homolog.ps1 -Port 9090 -SkipBuild

param(
    [int]$Port = 8080,
    [switch]$SkipBuild
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$backend = Join-Path $root 'backend'
$frontend = Join-Path $root 'frontend'

# 1. Ferramentas obrigatorias
$missing = @()
foreach ($tool in 'java', 'node', 'npm', 'yt-dlp', 'ffmpeg') {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { $missing += $tool }
}
if ($missing.Count -gt 0) {
    Write-Host "Faltando no PATH: $($missing -join ', ')" -ForegroundColor Red
    Write-Host 'Instale com: winget install yt-dlp.yt-dlp Gyan.FFmpeg OpenJS.NodeJS.LTS EclipseAdoptium.Temurin.21.JDK'
    exit 1
}
if (-not (Get-Command deno -ErrorAction SilentlyContinue)) {
    Write-Host 'Aviso: deno nao encontrado. O yt-dlp pode falhar em alguns videos do YouTube.' -ForegroundColor Yellow
    Write-Host '       Instale com: winget install DenoLand.Deno' -ForegroundColor Yellow
}

# 2. Build
if (-not $SkipBuild) {
    Write-Host '>> Compilando frontend...' -ForegroundColor Cyan
    Push-Location $frontend
    try {
        npm ci
        if ($LASTEXITCODE -ne 0) { throw 'npm ci falhou' }
        npm run build
        if ($LASTEXITCODE -ne 0) { throw 'build do frontend falhou' }
    } finally { Pop-Location }

    Write-Host '>> Compilando backend...' -ForegroundColor Cyan
    Push-Location $backend
    try {
        .\mvnw.cmd -B -q package -DskipTests
        if ($LASTEXITCODE -ne 0) { throw 'build do backend falhou' }
    } finally { Pop-Location }
}

# 3. Executa
Write-Host ">> yt-dlp $(yt-dlp --version)" -ForegroundColor Cyan
Write-Host ">> Subindo em http://localhost:$Port  (Ctrl+C para parar)" -ForegroundColor Green
Push-Location $backend
try {
    java -jar target\app.jar --spring.profiles.active=homolog --server.port=$Port
} finally { Pop-Location }
