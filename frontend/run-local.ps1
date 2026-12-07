# Starts the Vite frontend. Reads frontend/.env automatically.
# Usage:  .\run-local.ps1
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
if (-not (Test-Path '.\.env')) {
    Copy-Item '.\.env.example' '.\.env'
    Write-Host "Created frontend/.env from .env.example" -ForegroundColor Yellow
}
# Bind all interfaces so both localhost and 127.0.0.1 work
npm run dev -- --host --port 5173
