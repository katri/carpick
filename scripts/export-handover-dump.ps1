#Requires -Version 5.1
$ErrorActionPreference = "Stop"

$ProjectRoot = Resolve-Path (Join-Path $PSScriptRoot "..")
$OutDir = Join-Path $ProjectRoot "handover\database"
$OutFile = Join-Path $OutDir "carpick-handover.sql"

if (-not (Test-Path $OutDir)) {
    New-Item -ItemType Directory -Path $OutDir | Out-Null
}

Push-Location $ProjectRoot
try {
    $status = docker compose ps postgres 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "docker compose failed. Is Docker running?"
    }

    Write-Host "Exporting database to $OutFile ..."
    docker compose exec -T postgres pg_dump -U carpick -d carpick --no-owner --no-acl | Set-Content -Path $OutFile -Encoding utf8

    if (-not (Test-Path $OutFile) -or (Get-Item $OutFile).Length -lt 100) {
        throw "Dump file missing or too small. Is postgres running and is the carpick DB populated?"
    }

    Write-Host "Done. Size: $((Get-Item $OutFile).Length) bytes"
    Write-Host "Include handover\database\carpick-handover.sql in your submission ZIP."
}
finally {
    Pop-Location
}