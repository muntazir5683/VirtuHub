# Loads gitignored backend/.env then starts Spring Boot.
# Usage:  .\run-local.ps1
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot

$envFile = Join-Path $PSScriptRoot '.env'
if (-not (Test-Path $envFile)) {
    Write-Error "Missing backend/.env — copy from backend/.env.example and set DB_PASSWORD / JWT_SECRET."
}

Get-Content $envFile | ForEach-Object {
    if ($_ -match '^\s*#' -or $_ -match '^\s*$') { return }
    $k, $v = $_.Split('=', 2)
    [Environment]::SetEnvironmentVariable($k.Trim(), $v.Trim(), 'Process')
}

Write-Host "Starting VirtuHub backend on port $($env:SERVER_PORT) with DB=$($env:DB_NAME)@$($env:DB_HOST)..." -ForegroundColor Cyan
.\mvnw.cmd spring-boot:run
