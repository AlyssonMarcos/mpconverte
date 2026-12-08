# Envia secrets\cookies.txt (cookies da conta dedicada do YouTube) para um ou mais servidores
# (vale na proxima tentativa com cookies, sem reiniciar nada). Usa o ssh/scp do OpenSSH do
# Windows; o conteudo nunca e impresso.
#
# Uso (na raiz do projeto, depois de exportar os cookies para secrets\cookies.txt):
#   powershell -ExecutionPolicy Bypass -File scripts\enviar-cookies.ps1    envia para serve@192.168.0.200
#   ... -Servers usuario@host1, usuario@host2    outros servidores
#   ... -RemoteDir /outro/caminho                pasta do projeto no servidor (padrao /opt/mpconverte)
#
# No servidor o arquivo fica so para o usuario do container (uid 10001, modo 600). Isso exige
# root ou sudo sem senha; sem isso, cai para modo 644 (legivel por todos no servidor) e avisa.

param(
    [string[]]$Servers = @('serve@192.168.0.200'),
    [string]$RemoteDir = '/opt/mpconverte'
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$local = Join-Path $root 'secrets\cookies.txt'

if (-not (Test-Path -LiteralPath $local -PathType Leaf)) {
    Write-Host "Arquivo nao encontrado: $local" -ForegroundColor Red
    Write-Host 'Exporte os cookies da conta dedicada (formato Netscape) para esse arquivo e rode de novo.'
    exit 1
}
foreach ($tool in 'ssh', 'scp') {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        Write-Host "Faltando no PATH: $tool (instale o Cliente OpenSSH do Windows)" -ForegroundColor Red
        exit 1
    }
}

$secrets = "$RemoteDir/secrets"
$tmp = "$secrets/.cookies.txt.tmp"
$failed = @()

foreach ($server in $Servers) {
    Write-Host ">> $server" -ForegroundColor Cyan
    try {
        # Cria o temporario vazio com umask 077 antes do scp, para ele nunca ficar legivel por outros.
        ssh $server "mkdir -p '$secrets' && (umask 077 && : > '$tmp')"
        if ($LASTEXITCODE -ne 0) { throw 'nao foi possivel criar a pasta secrets' }

        scp -q $local "${server}:$tmp"
        if ($LASTEXITCODE -ne 0) { throw 'falha ao copiar o arquivo' }

        # mv no mesmo diretorio e atomico: o backend nunca le um arquivo pela metade.
        $remote = @"
set -e
if chown 10001:10001 '$tmp' 2>/dev/null || sudo -n chown 10001:10001 '$tmp' 2>/dev/null; then
    chmod 600 '$tmp' 2>/dev/null || sudo -n chmod 600 '$tmp'
else
    chmod 644 '$tmp'
    echo 'Aviso: sem root/sudo para chown 10001; arquivo ficou com modo 644 (legivel por todos no servidor).'
fi
mv -f '$tmp' '$secrets/cookies.txt'
"@
        # Sem CR: o sh do servidor nao entende fim de linha do Windows.
        ssh $server ($remote -replace "`r", '')
        if ($LASTEXITCODE -ne 0) { throw 'falha ao instalar o arquivo' }

        Write-Host "   ok" -ForegroundColor Green
    } catch {
        Write-Host "   ERRO: $_" -ForegroundColor Red
        ssh $server "rm -f '$tmp'"
        $failed += $server
    }
}

if ($failed.Count -gt 0) {
    Write-Host "Falhou em: $($failed -join ', ')" -ForegroundColor Red
    exit 1
}
Write-Host 'Cookies enviados. Valem na proxima tentativa com cookies, sem reiniciar o backend.'
Write-Host 'Confira depois com: docker compose logs backend | grep COOKIES_EXPIRADOS'
