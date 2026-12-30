# CityFix - start everything
#   .\start.ps1            infrastructure (Docker) + Eureka + Signalement
#   .\start.ps1 -NoDocker  only Eureka + Signalement
param([switch]$NoDocker)

$ErrorActionPreference = "Stop"
$root = $PSScriptRoot

# Terminals opened before Docker was installed do not know "docker": reload the PATH.
$env:Path = [Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [Environment]::GetEnvironmentVariable("Path", "User")

function Wait-Url($url, $name, $seconds = 180) {
    Write-Host "  waiting for $name..." -NoNewline
    $end = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $end) {
        try { Invoke-WebRequest $url -UseBasicParsing -TimeoutSec 3 | Out-Null; Write-Host " OK" -ForegroundColor Green; return }
        catch { Start-Sleep -Seconds 2; Write-Host "." -NoNewline }
    }
    Write-Host " timeout" -ForegroundColor Red
}

# 1. Docker infrastructure
if (-not $NoDocker) {
    Write-Host "1/3 Docker: MongoDB, RabbitMQ, Keycloak, Prometheus, Grafana" -ForegroundColor Cyan
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        throw "Docker is not installed. Install Docker Desktop, or run .\start.ps1 -NoDocker"
    }
    docker info *> $null
    if ($LASTEXITCODE -ne 0) {
        Write-Host "  Docker Desktop is not running, starting it..."
        Start-Process "C:\Program Files\Docker\Docker\Docker Desktop.exe"
        $end = (Get-Date).AddMinutes(3)
        do { Start-Sleep -Seconds 3; docker info *> $null } while ($LASTEXITCODE -ne 0 -and (Get-Date) -lt $end)
        if ($LASTEXITCODE -ne 0) { throw "Docker Desktop did not start. Open it, wait for 'Engine running', then retry." }
    }
    Push-Location $root
    docker compose up -d mongo rabbitmq keycloak prometheus grafana
    Pop-Location
}

# 2. Eureka (own window)
Write-Host "2/3 Eureka eureka-server (8761)" -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='Eureka 8761'; Set-Location '$root\Backend\eureka-server'; `$env:SERVER_PORT=8761; `$env:SPRING_APPLICATION_NAME='eureka-server'; `$env:EUREKA_CLIENT_REGISTERWITHEUREKA='false'; `$env:EUREKA_CLIENT_FETCHREGISTRY='false'; .\mvnw.cmd spring-boot:run"
Wait-Url "http://localhost:8761/actuator/health" "Eureka"

# Relay Eureka and AMQP before starting Report.
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='Gateway'; Set-Location '$root\Backend\api-gateway'; .\mvnw.cmd spring-boot:run"
Wait-Url "http://localhost:18761/actuator/health" "Gateway Eureka relay"

# 3. Signalement (own window)
Write-Host "3/3 Signalement (8081)" -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='Signalement 8081'; Set-Location '$root\Backend\report-service'; .\mvnw.cmd spring-boot:run"
Wait-Url "http://localhost:8081/api/v1/hello" "Signalement"

Write-Host ""
Write-Host "CityFix is running:" -ForegroundColor Green
Write-Host "  Eureka      http://localhost:8761  (click report-service:8081 -> Swagger)"
Write-Host "  Swagger Signalement http://localhost:8081/swagger-ui.html"
if (-not $NoDocker) {
    Write-Host "  Grafana     http://localhost:3000   admin / admin"
    Write-Host "  Prometheus  http://localhost:9090/targets"
    Write-Host "  Keycloak    http://localhost:8180   admin / admin"
    Write-Host "  RabbitMQ    http://localhost:15672  cityfix / cityfix"
}
Write-Host "Stop everything with .\stop.ps1    -    all commands: .\help.ps1"
Start-Process "http://localhost:8761"
