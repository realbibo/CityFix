# CityFix - every command you might need.   Run:  .\help.ps1
$root = $PSScriptRoot

function Section($title) { Write-Host ""; Write-Host "== $title ==" -ForegroundColor Cyan }
function Cmd($command, $what) {
    Write-Host ("  {0,-62} " -f $command) -ForegroundColor Yellow -NoNewline
    Write-Host $what -ForegroundColor Gray
}

Write-Host ""
Write-Host "CityFix - commands   (run them from $root)" -ForegroundColor Green

Section "Start / stop everything"
Cmd ".\start.ps1"                        "Docker + Eureka + Signalement, opens Eureka in the browser"
Cmd ".\start.ps1 -NoDocker"              "Only Eureka + Signalement (no Keycloak/RabbitMQ/Grafana)"
Cmd ".\stop.ps1"                         "Stop the services and the containers"
Cmd ".\help.ps1"                         "Show this list"

Section "Fix 'docker' not recognized (old terminal)"
Cmd '$env:Path = [Environment]::GetEnvironmentVariable("Path","Machine") + ";" + [Environment]::GetEnvironmentVariable("Path","User")' ""
Write-Host "  (or just open a new terminal)" -ForegroundColor Gray

Section "Docker infrastructure"
Cmd "docker compose up -d mongo rabbitmq keycloak prometheus grafana" "Start the infrastructure"
Cmd "docker compose up -d keycloak"      "Start one container (rabbitmq, keycloak, prometheus, grafana)"
Cmd "docker compose ps"                  "What is running"
Cmd "docker compose logs -f keycloak"    "Follow a container's logs (Ctrl-C to quit)"
Cmd "docker compose restart grafana"     "Restart one container"
Cmd "docker compose stop"                "Stop containers (data kept)"
Cmd "docker compose down"                "Remove containers (Grafana data kept in its volume)"
Cmd "docker compose down -v"             "Remove containers AND volumes (full reset)"

Section "Spring services (each in its own terminal, Ctrl-C to stop)"
Cmd "cd Backend\eureka-server; .\mvnw.cmd spring-boot:run"  "Eureka on 8761 (start it first)"
Cmd "cd Backend\report-service; .\mvnw.cmd spring-boot:run" "Signalement on 8081"
Cmd ".\mvnw.cmd test"                    "Run the tests (inside a service folder)"
Cmd ".\mvnw.cmd clean package"           "Build the jar into target\"
Cmd ".\mvnw.cmd clean package -DskipTests" "Build without tests"
Cmd ".\mvnw.cmd spring-boot:run -D`"spring-boot.run.arguments=--server.port=8091`"" "Run on another port"

Section "Quick checks"
Cmd "curl.exe http://localhost:8081/api/v1/hello"         "Signalement hello endpoint"
Cmd "curl.exe http://localhost:8081/actuator/health"      "Signalement health"
Cmd "curl.exe http://localhost:8081/actuator/prometheus"  "Signalement metrics"
Cmd "curl.exe -H `"Accept: application/json`" http://localhost:8761/eureka/apps" "Services registered in Eureka"

Section "Keycloak token (for Swagger / Postman)"
Cmd "curl.exe -s http://localhost:8180/realms/cityfix/protocol/openid-connect/token -d grant_type=password -d client_id=cityfix-swagger -d username=citizen -d password=citizen123" ""
Write-Host "  users: citizen/citizen123  agent/agent123  admin/admin123" -ForegroundColor Gray

Section "Ports / processes"
Cmd "Get-NetTCPConnection -State Listen -LocalPort 8081"  "Who uses port 8081 (see OwningProcess)"
Cmd "Stop-Process -Id <PID> -Force"                       "Kill that process"

Section "URLs"
Cmd "http://localhost:8761"                    "Eureka (click a service -> its Swagger)"
Cmd "http://localhost:8081/swagger-ui.html"    "Swagger Signalement"
Cmd "http://localhost:3000"                    "Grafana        admin / admin"
Cmd "http://localhost:9090/targets"            "Prometheus"
Cmd "http://localhost:8180"                    "Keycloak       admin / admin"
Cmd "http://localhost:15672"                   "RabbitMQ       cityfix / cityfix"
Write-Host ""
