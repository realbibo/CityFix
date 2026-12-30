# Démarre toute la plateforme CityFix pour une démo.
#   .\scripts\start-all.ps1           -> Docker + tous les services (une fenêtre par service)
#   .\scripts\start-all.ps1 -NoJava   -> seulement Docker (bases, RabbitMQ, Keycloak, IA, outils)
param([switch]$NoJava)

$root = Split-Path -Parent $PSScriptRoot
Set-Location $root

Write-Host "1/3 Docker : bases de données, RabbitMQ, Keycloak, outils de visualisation" -ForegroundColor Cyan
docker compose up -d mongo mysql postgres rabbitmq keycloak
docker compose --profile tools up -d adminer mongo-express

if ($NoJava) { return }

Write-Host "2/3 Eureka (8761)" -ForegroundColor Cyan
Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='eureka 8761'; cd '$root\Backend\eureka-server'; `$env:SERVER_PORT=8761; `$env:SPRING_APPLICATION_NAME='eureka-server'; `$env:EUREKA_CLIENT_REGISTERWITHEUREKA='false'; `$env:EUREKA_CLIENT_FETCHREGISTRY='false'; .\mvnw.cmd spring-boot:run"
Start-Sleep -Seconds 25

Write-Host "3/3 Microservices + Gateway + IA" -ForegroundColor Cyan
$services = @(
    @{ Name = "api-gateway";          Port = 8080 }
    @{ Name = "report-service";       Port = 8081 },
    @{ Name = "department-service";   Port = 8082 },
    @{ Name = "intervention-service"; Port = 8083 },
    @{ Name = "engagement-service";   Port = 8084 },
    @{ Name = "sla-service";          Port = 8086 }
)
foreach ($s in $services) {
    Start-Process powershell -ArgumentList "-NoExit", "-Command", "`$Host.UI.RawUI.WindowTitle='$($s.Name) $($s.Port)'; cd '$root\Backend\$($s.Name)'; .\mvnw.cmd spring-boot:run"
}
$env:AI_GATEWAY_HOST = "host.docker.internal"
docker compose --profile ai up -d ai-classification-service

Write-Host ""
Write-Host "Attendre environ 1 minute, puis ouvrir :" -ForegroundColor Green
Write-Host "  Eureka            http://localhost:8761"
Write-Host "  Swagger (Gateway) http://localhost:8080/swagger-ui.html"
Write-Host "  RabbitMQ          http://localhost:15672   (cityfix / cityfix)"
Write-Host "  Keycloak          http://localhost:8180    (admin / admin)"
Write-Host "  MongoDB           http://localhost:8088"
Write-Host "  MySQL / Postgres  http://localhost:8089"
