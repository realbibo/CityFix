# CityFix - stop everything started by start.ps1
$env:Path = [Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [Environment]::GetEnvironmentVariable("Path", "User")

# Spring services: whatever listens on the Eureka and Signalement ports
foreach ($port in 8761, 8081) {
    Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue |
        ForEach-Object { Stop-Process -Id $_.OwningProcess -Force -ErrorAction SilentlyContinue; Write-Host "Stopped service on port $port" }
}

# Docker containers (stopped, not deleted: Grafana and Keycloak data are kept)
if (Get-Command docker -ErrorAction SilentlyContinue) {
    Push-Location $PSScriptRoot
    docker compose stop
    Pop-Location
}
Write-Host "CityFix stopped." -ForegroundColor Green
