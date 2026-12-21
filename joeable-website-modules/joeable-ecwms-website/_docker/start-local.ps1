#Requires -Version 7.4
param(
    [switch]$Rehearsal,
    [switch]$CheckOnly
)

$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true
$website = Split-Path $PSScriptRoot
$repo = (Resolve-Path "$website/../..").Path
$frontend = "$repo/joeable-frontend-modules/joeable-admin-monorepo"

$context = docker context show
$endpoint = docker context inspect $context --format '{{.Endpoints.docker.Host}}'
if ($endpoint -notmatch '^(npipe|unix)://') { throw '仅允许本机 Docker 引擎。' }
$compose = @('--context', $context, 'compose', '-f', "$PSScriptRoot/compose.yml")
if ($Rehearsal) {
    $compose += @('-f', "$PSScriptRoot/compose.rehearsal.yml", '-p', 'joeable-ecwms-rehearsal')
} else {
    $compose += @('-p', 'joeable-ecwms-local')
}
$config = docker @compose config --format json | ConvertFrom-Json -AsHashtable
if ($CheckOnly) {
    & "$PSScriptRoot/check-schema.ps1" -Compose $compose
    return
}
Get-Command mvn, node, pnpm, "$env:JAVA_HOME/bin/javac" | Out-Null
if ((& "$env:JAVA_HOME/bin/javac" -version) -notmatch '^javac 21\.') { throw '请将 JAVA_HOME 指向 JDK 21。' }
$running = @(docker @compose ps --status running --format json | ConvertFrom-Json)
$listeners = [Net.NetworkInformation.IPGlobalProperties]::GetIPGlobalProperties().GetActiveTcpListeners()
foreach ($service in $config.services.GetEnumerator()) {
    # 仅复用本项目中同一服务实际发布的端口。
    $published = ($running | Where-Object Service -eq $service.Key).Publishers.PublishedPort
    foreach ($binding in $service.Value.ports) {
        $port = [int]$binding.published
        if ($port -in $listeners.Port -and $port -notin $published) {
            throw "$($service.Key) 所需的本机端口 $port 已被占用。"
        }
    }
}

Push-Location $frontend
try {
    $workspace = Get-Content package.json -Raw | ConvertFrom-Json
    Write-Host "Node.js $(node --version)，工作区要求 $($workspace.engines.node)"
    if ("pnpm@$(pnpm --version)" -ne $workspace.packageManager) {
        throw '请使用前端工作区 package.json 指定的 pnpm 版本。'
    }
} finally {
    Pop-Location
}

mvn -B -f "$repo/pom.xml" -pl ':joeable-ecwms-website' -am clean package
docker @compose up -d --wait --wait-timeout 150 mysql redis
& "$PSScriptRoot/check-schema.ps1" -Compose $compose
docker @compose up -d --build --wait --wait-timeout 150 website
docker @compose ps
Write-Host "$($config.name) 已就绪 http://localhost:$($config.services.website.ports[0].published)/"
