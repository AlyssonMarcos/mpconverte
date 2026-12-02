# Testa os containers de ponta a ponta: build, subida e downloads reais pela API.
#
# Roda em um projeto Compose separado (mp-converte-test, porta 8088), entao nao
# mexe em uma instancia de producao que esteja rodando na mesma maquina.
#
# Uso (na raiz do projeto):
#   powershell -ExecutionPolicy Bypass -File scripts\smoke-test.ps1
#   ... -Service frontend    reconstroi so o frontend (o backend sobe da imagem atual)
#   ... -SkipBuild           so testa as imagens atuais
#   ... -Keep                deixa os containers rodando no final (http://localhost:8088)
#   ... -Port 9000           outra porta

param(
    [int]$Port = 8088,
    [ValidateSet('all', 'backend', 'frontend')]
    [string]$Service = 'all',
    [switch]$SkipBuild,
    [switch]$Keep
)

$ErrorActionPreference = 'Stop'
$project = 'mp-converte-test'
$base = "http://localhost:$Port"
# Video curto e estavel ("Me at the zoo", 19s), bom para teste rapido.
$videoUrl = 'https://www.youtube.com/watch?v=jNQXAC9IVRw'
# Video de 10:35 ("Big Buck Bunny"): com o limite de teste de 5 min abaixo, deve ser recusado.
$longVideoUrl = 'https://www.youtube.com/watch?v=aqz-KE-bpKQ'

# O Docker Bake no Windows falha se a letra do drive vier minuscula (c:\). Normaliza.
$root = Split-Path -Parent $PSScriptRoot
$root = $root.Substring(0, 1).ToUpper() + $root.Substring(1)
Set-Location $root
[Environment]::CurrentDirectory = $root
$env:APP_PORT = "$Port"
# Limite curto so no projeto de teste, para verificar a recusa de video longo.
$env:MAX_VIDEO_DURATION = '5m'

$results = [System.Collections.Generic.List[object]]::new()
$totalTimer = [Diagnostics.Stopwatch]::StartNew()

function Invoke-Compose {
    & docker compose -p $project @args
    if ($LASTEXITCODE -ne 0) { throw "docker compose $args falhou (exit $LASTEXITCODE)" }
}

function Test-Step([string]$name, [scriptblock]$check) {
    $timer = [Diagnostics.Stopwatch]::StartNew()
    try {
        $detail = & $check
        $results.Add([pscustomobject]@{ Etapa = $name; Resultado = 'PASSOU'; Tempo = '{0:N1}s' -f $timer.Elapsed.TotalSeconds; Detalhe = "$detail" })
        Write-Host ("  OK    {0} ({1:N1}s) {2}" -f $name, $timer.Elapsed.TotalSeconds, $detail) -ForegroundColor Green
        return $true
    } catch {
        $results.Add([pscustomobject]@{ Etapa = $name; Resultado = 'FALHOU'; Tempo = '{0:N1}s' -f $timer.Elapsed.TotalSeconds; Detalhe = $_.Exception.Message })
        Write-Host ("  FALHA {0}: {1}" -f $name, $_.Exception.Message) -ForegroundColor Red
        return $false
    }
}

function Invoke-Api([string]$method, [string]$path, $body) {
    $params = @{ Method = $method; Uri = "$base$path"; TimeoutSec = 90; UseBasicParsing = $true }
    if ($body) { $params.Body = ($body | ConvertTo-Json); $params.ContentType = 'application/json' }
    $response = Invoke-WebRequest @params
    # O PowerShell 5.1 le JSON sem charset como Latin-1; a API responde em UTF-8.
    [Text.Encoding]::UTF8.GetString($response.RawContentStream.ToArray()) | ConvertFrom-Json
}

function Wait-Until([string]$what, [int]$seconds, [scriptblock]$condition) {
    $deadline = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $deadline) {
        try { if (& $condition) { return } } catch { }
        Start-Sleep -Milliseconds 500
    }
    throw "$what nao ficou pronto em ${seconds}s"
}

function Get-HttpStatus([scriptblock]$request) {
    try { & $request | Out-Null; return 200 }
    catch [System.Net.WebException] { return [int]$_.Exception.Response.StatusCode }
}

# Inicia a busca e acompanha ate terminar. Guarda as etapas de progresso em $script:lookupSteps.
function Invoke-Lookup([string]$url) {
    $lookup = Invoke-Api POST '/api/videos/lookups' @{ url = $url }
    $script:lookupSteps = [System.Collections.Generic.List[int]]::new()
    $script:lookupSteps.Add($lookup.progress)
    $script:lookupResult = $lookup
    if ($lookup.status -ne 'RUNNING') { return $lookup }
    Wait-Until 'busca do video' 120 {
        $script:lookupResult = Invoke-Api GET "/api/videos/lookups/$($lookup.id)"
        if ($script:lookupSteps[-1] -ne $script:lookupResult.progress) { $script:lookupSteps.Add($script:lookupResult.progress) }
        $script:lookupResult.status -ne 'RUNNING'
    }
    $script:lookupResult
}

function Test-Download([string]$format, $quality, [string]$extension) {
    $job = Invoke-Api POST '/api/downloads' @{ url = $videoUrl; format = $format; quality = $quality }
    Wait-Until "download $format" 180 {
        $script:status = Invoke-Api GET "/api/downloads/$($job.id)"
        $script:status.status -in 'DONE', 'ERROR'
    }
    if ($script:status.status -ne 'DONE') { throw "status $($script:status.status): $($script:status.error)" }
    $file = Invoke-WebRequest -Uri "$base/api/downloads/$($job.id)/file" -UseBasicParsing -TimeoutSec 60
    if ($file.Content.Length -le 0) { throw 'arquivo vazio' }
    if ($script:status.fileName -notlike "*.$extension") { throw "extensao inesperada: $($script:status.fileName)" }
    '{0} ({1:N0} KB)' -f $script:status.fileName, ($file.Content.Length / 1KB)
}

Write-Host "`n== Smoke test dos containers ($project, porta $Port) ==" -ForegroundColor Cyan

try {
    if (-not $SkipBuild) {
        $targets = if ($Service -eq 'all') { @() } else { @($Service) }
        $ok = Test-Step "build ($Service)" { Invoke-Compose build @targets | Out-Host }
        if (-not $ok) { throw 'build falhou' }
    }

    $ok = Test-Step 'subir containers' {
        Invoke-Compose up -d --wait --wait-timeout 180 | Out-Host
        (& docker compose -p $project ps --format '{{.Service}}={{.Health}}') -join ' '
    }
    if (-not $ok) { throw 'containers nao ficaram saudaveis' }

    Test-Step 'site (nginx)' {
        $page = Invoke-WebRequest -Uri "$base/" -UseBasicParsing -TimeoutSec 10
        if ($page.Content -notmatch '<title>MP Converte') { throw 'index.html inesperado' }
        "HTTP $($page.StatusCode)"
    } | Out-Null

    Test-Step 'paginas de SEO, robots e sitemap' {
        $sitemap = Invoke-WebRequest -Uri "$base/sitemap.xml" -UseBasicParsing -TimeoutSec 10
        if ($sitemap.Headers['Content-Type'] -notmatch 'xml') { throw "sitemap com tipo $($sitemap.Headers['Content-Type'])" }
        # Cada pagina do sitemap precisa responder com o proprio HTML (metas e JSON-LD no HTML estatico).
        $paths = ([xml]$sitemap.Content).urlset.url | ForEach-Object { ([uri]$_.loc).AbsolutePath }
        foreach ($path in $paths) {
            $html = (Invoke-WebRequest -Uri "$base$path" -UseBasicParsing -TimeoutSec 10).Content
            if ($html -notmatch 'rel="canonical"' -or $html -notmatch 'application/ld\+json') { throw "$path sem canonical ou JSON-LD" }
        }
        $robots = Invoke-WebRequest -Uri "$base/robots.txt" -UseBasicParsing -TimeoutSec 10
        if ($robots.Content -notmatch 'Disallow: /api/') { throw 'robots.txt sem bloqueio de /api/' }
        "$($paths.Count) paginas no sitemap, todas com canonical e JSON-LD"
    } | Out-Null

    Test-Step 'yt-dlp no container' {
        (& docker compose -p $project exec -T backend yt-dlp --version).Trim()
    } | Out-Null

    Test-Step 'link invalido -> 400' {
        $code = Get-HttpStatus { Invoke-Api POST '/api/videos/lookups' @{ url = 'https://vimeo.com/1' } }
        if ($code -ne 400) { throw "esperava 400, veio $code" }
        'HTTP 400'
    } | Out-Null

    Test-Step 'buscar info do video' {
        $script:lookup = Invoke-Lookup $videoUrl
        if ($script:lookup.status -ne 'DONE') { throw "status $($script:lookup.status): $($script:lookup.error)" }
        if (-not $script:lookup.info.title) { throw 'sem titulo' }
        $qualities = @($script:lookup.info.qualities | ForEach-Object { "$($_.resolution)p" }) -join ' '
        if (-not $qualities) { throw 'nenhuma qualidade listada' }
        "'$($script:lookup.info.title)', qualidades: $qualities, progresso: $($script:lookupSteps -join '% > ')%"
    } | Out-Null

    Test-Step 'busca repetida (cache)' {
        $timer = [Diagnostics.Stopwatch]::StartNew()
        $cached = Invoke-Api POST '/api/videos/lookups' @{ url = 'https://youtu.be/jNQXAC9IVRw' }
        $ms = $timer.ElapsedMilliseconds
        if ($cached.status -ne 'DONE') { throw "esperava pronto na hora, veio $($cached.status)" }
        if ($ms -gt 1000) { throw "demorou ${ms}ms" }
        "pronta em ${ms}ms (outro formato de link, mesmo video)"
    } | Out-Null

    Test-Step 'limite de duracao (5 min no teste)' {
        $long = Invoke-Lookup $longVideoUrl
        if ($long.status -ne 'ERROR') { throw "video de 10 min deveria ser recusado, veio $($long.status)" }
        if ($long.error -notmatch 'longo demais') { throw "mensagem inesperada: $($long.error)" }
        $long.error
    } | Out-Null

    Test-Step 'download MP3 (ffmpeg)' { Test-Download 'MP3' $null 'mp3' } | Out-Null
    Test-Step 'download MP4 (qualidade da lista)' {
        $quality = @($script:lookup.info.qualities)[0]
        "$($quality.resolution)p: " + (Test-Download 'MP4' $quality.maxHeight 'mp4')
    } | Out-Null

    Test-Step 'download direto de video longo -> recusado' {
        # Sem passar pela busca: o proprio yt-dlp barra pelo --match-filters.
        $job = Invoke-Api POST '/api/downloads' @{ url = $longVideoUrl; format = 'MP3' }
        Wait-Until 'download recusado' 90 {
            $script:status = Invoke-Api GET "/api/downloads/$($job.id)"
            $script:status.status -in 'DONE', 'ERROR'
        }
        if ($script:status.status -ne 'ERROR') { throw "deveria ser recusado, veio $($script:status.status)" }
        if ($script:status.error -notmatch 'limite') { throw "mensagem inesperada: $($script:status.error)" }
        $script:status.error
    } | Out-Null

    # Por ultimo: depois deste teste o IP fica limitado por alguns segundos.
    Test-Step 'limite por IP -> 429' {
        $codes = 1..20 | ForEach-Object {
            Get-HttpStatus { Invoke-Api POST '/api/videos/lookups' @{ url = 'https://vimeo.com/1' } }
        }
        $limited = @($codes | Where-Object { $_ -eq 429 }).Count
        if ($limited -eq 0) { throw "nenhum 429 em 20 tentativas (codigos: $($codes -join ','))" }
        $response = try { Invoke-Api POST '/api/videos/lookups' @{ url = 'https://vimeo.com/1' } } catch { $_.ErrorDetails.Message }
        if ("$response" -notmatch 'Muitas tentativas') { throw "429 sem a mensagem esperada: $response" }
        "$limited de 20 tentativas recusadas com 429"
    } | Out-Null
} catch {
    Write-Host "  Interrompido: $($_.Exception.Message)" -ForegroundColor Red
} finally {
    # A partir daqui, saida do docker em stderr nao deve interromper o relatorio.
    $ErrorActionPreference = 'Continue'
    $failed = @($results | Where-Object Resultado -eq 'FALHOU').Count -gt 0 -or $results.Count -eq 0
    if ($failed) {
        Write-Host "`n-- Ultimas linhas do backend --" -ForegroundColor Yellow
        & docker compose -p $project logs --tail 40 backend
    }

    Write-Host ''
    $results | Format-Table -AutoSize | Out-Host

    if ($Keep) {
        Write-Host "Containers mantidos em $base  (parar: docker compose -p $project down -v)" -ForegroundColor Yellow
    } else {
        & docker compose -p $project down -v --remove-orphans | Out-Null
    }

    $verdict = if ($failed) { 'FALHOU' } else { 'PASSOU' }
    $color = if ($failed) { 'Red' } else { 'Green' }
    Write-Host ("Resultado: {0} em {1:N0}s" -f $verdict, $totalTimer.Elapsed.TotalSeconds) -ForegroundColor $color
    exit [int]$failed
}
