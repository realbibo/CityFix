> **Version avec Gateway** — Suivre [le guide Gateway](GATEWAY.md) pour les trois flux. Les commandes ci-dessous concernent la version précédente.

# CityFix: join the shared Eureka (guide for teammates)

> **To the teammate:** give this whole file to your coding assistant and say:
> *"Follow this guide step by step on my Windows PC to join the CityFix shared Eureka. My service is `<your-service>`."*
>
> **To the assistant reading this:** the user is a CityFix teammate on Windows. The repository is
> https://github.com/realbibo/CityFix. Their PC is **not** on the same network as the host (Youssef), so
> everything goes through **Tailscale**. Follow the steps in order, run commands in **PowerShell**, and check
> each step before moving on. Don't change the host's IP or ports, and only edit the user's own service.
> If something fails, use the Troubleshooting section at the end.

---

## ⚡ Same Wi-Fi as Youssef? Use this shortcut (no Tailscale)

When everyone is connected to the **same Wi-Fi / hotspot** as Youssef, skip section 2 (Tailscale) and use his Wi-Fi IP instead of `100.76.182.112` everywhere in this guide.

| What | Value (same Wi-Fi) |
|---|---|
| Youssef's Wi-Fi IP | **`172.20.10.2`** (it can change when the hotspot restarts: Youssef checks with `ipconfig`, line "Wi-Fi → IPv4") |
| Eureka dashboard | http://172.20.10.2:8761 |
| `EUREKA_URL` for your service | `http://172.20.10.2:8761/eureka` |
| RabbitMQ (if your service uses events) | host `172.20.10.2`, port 5672, user `cityfix` / `cityfix` |
| Your own IP (`<MY_IP>`) | your Wi-Fi IPv4 from `ipconfig` (e.g. `172.20.10.5`) |

Start your service (example: Bechir, department-service on 8082, Wi-Fi IP 172.20.10.5):

```powershell
cd Backenddepartment-service; $env:EUREKA_URL="http://172.20.10.2:8761/eureka"; $env:RABBIT_HOST="172.20.10.2"; $env:EUREKA_INSTANCE_HOSTNAME="172.20.10.5"; $env:PUBLIC_URL="http://172.20.10.5:8082"; .mvnw.cmd spring-boot:run
```

Then open http://172.20.10.2:8761: your service must be **UP**, and its link must open your Swagger. Section 3 (open your port in the firewall) still applies.

## 0. The big picture

```
          Tailscale private network (works over the internet)
 ┌───────────────────────────────┐          ┌──────────────────────────────┐
 │ Youssef's PC  100.76.182.112  │          │ Your PC   100.x.y.z (yours)  │
 │                               │          │                              │
 │  eureka-server  :8761  ◄──────┼──────────┼── your service registers here│
 │  report-service :8081         │          │  your service (8082...)      │
 └───────────────────────────────┘          └──────────────────────────────┘
```

- There is **one** Eureka for the whole team. It runs on **Youssef's PC** at `http://100.76.182.112:8761`.
- You run **only your own microservice** on your PC. You do **not** run `eureka-server`.
- Your service registers with Youssef's Eureka under **your Tailscale IP**, so the others can call it.
- Eureka works only while Youssef's PC is on and Eureka is running. Ask him before you start.

### Key values

| What | Value |
|---|---|
| Shared Eureka (dashboard) | http://100.76.182.112:8761 |
| Eureka URL for your service | `http://100.76.182.112:8761/eureka` |
| Java | 17 |
| Spring Boot / Spring Cloud | 3.4.5 / 2024.0.1 (same as every service in the repo) |
| Java group / base package | `tn.esprit.cityfix` |
| API prefix | `/api/v1` |
| Swagger UI / OpenAPI JSON | `/swagger-ui.html` / `/api-docs` |

### Services, ports, owners (from the root README)

| Service | Folder | Port | Owner |
|---|---|---|---|
| eureka-server | `Backend/eureka-server` | 8761 | Youssef Laaradh (host) |
| config-server | `Backend/config-server` | 8888 | Bechir Hammoudi |
| api-gateway | `Backend/api-gateway` | 8080 | Oussema Seghir |
| report-service (Signalement) | `Backend/report-service` | 8081 | Youssef Laaradh |
| department-service | `Backend/department-service` | 8082 | Bechir Hammoudi |
| intervention-service | `Backend/intervention-service` | 8083 | Oussema Seghir |
| engagement-service | `Backend/engagement-service` | 8084 | Ahmed Rajhi |
| ai-classification-service (Python) | `Backend/ai-classification-service` | 8085 | whole team (shared) |
| sla-service | `Backend/sla-service` | 8086 | Rayen Sabri |

**Use your own port from this table.** Two services on the same port won't work.

In the rest of this guide:
- `<MY_IP>` = your Tailscale IP (step 2)
- `<MY_PORT>` = your service port (e.g. `8082`)
- `<MY_SERVICE>` = your folder name (e.g. `department-service`)

`report-service` is the **reference**: it already has everything this guide asks for. When in doubt, compare with it.

---

## 1. Prerequisites

1. **Java 17 (JDK)**. Check with:
   ```powershell
   java -version
   ```
   If it isn't 17, install it, then **close and reopen** the terminal (or IntelliJ):
   ```powershell
   winget install -e --id EclipseAdoptium.Temurin.17.JDK
   ```
2. **Get the code:**
   ```powershell
   git clone https://github.com/realbibo/CityFix.git
   cd CityFix
   git checkout Signalement     # the branch that contains eureka-server and this guide, until it is merged into develop
   ```
   Then create your own branch from it for your work, e.g. `git checkout -b feature/department-eureka`.
3. **Maven doesn't need to be installed** if your service has the Maven wrapper (`mvnw.cmd`). If your folder has
   no `mvnw.cmd` yet, copy these from `Backend/report-service` into `Backend/<MY_SERVICE>`:
   `mvnw`, `mvnw.cmd`, `.mvn/wrapper/maven-wrapper.properties`, `.gitattributes`.

---

## 2. Join the Tailscale network

1. Accept the invitation Youssef sent to your email (or ask him to invite you: Tailscale admin → **Users → Invite users**).
2. Install Tailscale: https://tailscale.com/download (or `winget install -e --id tailscale.tailscale`).
3. Open Tailscale from the system tray and **log in with the account you were invited with**.
4. Get your Tailscale IP. That is your `<MY_IP>`:
   ```powershell
   tailscale ip -4
   ```
   If `tailscale` isn't recognized: `& "C:\Program Files\Tailscale\tailscale.exe" ip -4`
5. **Test the connection to the host.** Open http://100.76.182.112:8761 in your browser.
   You must see the Spring Eureka page with **REPORT-SERVICE** listed.
   **Don't continue until this works** (see Troubleshooting).

---

## 3. Open your port in Windows Firewall (once)

Other teammates (and Eureka's links) need to reach your service. This needs administrator rights.
Run the line below in any PowerShell and click **Oui / Yes** on the Windows prompt:

```powershell
Start-Process powershell -Verb RunAs -ArgumentList '-NoExit','-Command','New-NetFirewallRule -DisplayName "CityFix" -Direction Inbound -Protocol TCP -LocalPort 8080-8086,8888 -Action Allow'
```

Check:
```powershell
Get-NetFirewallRule -DisplayName "CityFix" | Select-Object DisplayName, Enabled
```

---

## 4. Make your service "shared-Eureka ready"

Your service already exists in `Backend/<MY_SERVICE>` (pom, application class, `application.yml`).
Make these changes **only in your own service**. `Backend/report-service` shows the finished result.

### 4.1 `pom.xml`

Keep your existing dependencies. Make sure these are present (add what's missing):

```xml
<dependency>
    <groupId>org.springframework.cloud</groupId>
    <artifactId>spring-cloud-starter-netflix-eureka-client</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
<!-- Metrics for Prometheus / Grafana (/actuator/prometheus) -->
<dependency>
    <groupId>io.micrometer</groupId>
    <artifactId>micrometer-registry-prometheus</artifactId>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
    <version>2.8.6</version>
</dependency>
```

Don't change the Spring Boot (3.4.5) or Spring Cloud (2024.0.1) versions.

### 4.2 `src/main/resources/application.yml`

Keep your own `server.port`, `spring.application.name` and database settings. **Add or replace** the
`eureka`, `management` and `springdoc` sections with exactly this:

```yaml
eureka:
  client:
    enabled: ${EUREKA_ENABLED:true}
    service-url:
      defaultZone: ${EUREKA_URL:http://localhost:8761/eureka}
  instance:
    # Address the other services use to reach this one (your Tailscale IP in shared mode).
    hostname: ${EUREKA_INSTANCE_HOSTNAME:localhost}
    prefer-ip-address: ${EUREKA_PREFER_IP:false}
    instance-id: ${spring.application.name}:${server.port}
    lease-renewal-interval-in-seconds: 10
    lease-expiration-duration-in-seconds: 30
    # Clicking the instance in the Eureka dashboard opens Swagger.
    status-page-url: ${PUBLIC_URL:http://localhost:${server.port}}/swagger-ui.html
    health-check-url: ${PUBLIC_URL:http://localhost:${server.port}}/actuator/health
    home-page-url: ${PUBLIC_URL:http://localhost:${server.port}}/swagger-ui.html
    metadata-map:
      prometheus.scrape: "true"
      prometheus.path: /actuator/prometheus

management:
  endpoints:
    web:
      exposure:
        include: health,info,prometheus,metrics
  endpoint:
    health:
      show-details: always
  metrics:
    tags:
      application: ${spring.application.name}
    distribution:
      percentiles-histogram:
        http.server.requests: true

springdoc:
  api-docs:
    path: /api-docs
  swagger-ui:
    path: /swagger-ui.html
```

Why `hostname` and `prefer-ip-address: false` matter: without them, Windows registers a virtual network
adapter IP (`192.168.x.x`, `prefer-ip-address: true`) that nobody else can reach.

**Check your existing settings too:** database and RabbitMQ settings must be **under `spring:`**
(`spring.data.mongodb...`, `spring.datasource...`, `spring.rabbitmq...`), not at the root of the file,
otherwise Spring ignores them. RabbitMQ needs a user: `username: ${RABBIT_USER:cityfix}`,
`password: ${RABBIT_PASS:cityfix}` (see `docker/rabbitmq/README.md`).

### 4.3 A hello endpoint, to test (example for department-service)

`src/main/java/tn/esprit/cityfix/department/controller/HelloController.java`:
```java
package tn.esprit.cityfix.department.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Department Service", description = "Check endpoint")
public class HelloController {

    @Operation(summary = "Check that department-service is running")
    @GetMapping("/hello")
    public Map<String, String> hello() {
        return Map.of(
                "service", "department-service",
                "status", "UP",
                "message", "Hello from Service Departement!",
                "time", Instant.now().toString()
        );
    }
}
```
Adapt the package and names to your service (`intervention`, `engagement`, `sla`...).

Optional, a title for Swagger, on your application class:
```java
@OpenAPIDefinition(info = @Info(title = "CityFix · Service Departement", version = "0.0.1"))
```
(imports: `io.swagger.v3.oas.annotations.OpenAPIDefinition`, `io.swagger.v3.oas.annotations.info.Info`)

### 4.4 Build

```powershell
cd Backend\<MY_SERVICE>; .\mvnw.cmd clean package -DskipTests
```
It must end with `BUILD SUCCESS`.

---

## 5. Start your service on the shared Eureka

Ask Youssef to confirm that **his Eureka is running** (http://100.76.182.112:8761 opens).

In a terminal (IntelliJ Terminal is fine), **one line**, replacing `<MY_SERVICE>`, `<MY_IP>` and `<MY_PORT>`:

```powershell
cd Backend\<MY_SERVICE>; $env:EUREKA_URL="http://100.76.182.112:8761/eureka"; $env:EUREKA_INSTANCE_HOSTNAME="<MY_IP>"; $env:PUBLIC_URL="http://<MY_IP>:<MY_PORT>"; .\mvnw.cmd spring-boot:run
```

Example: department-service, Tailscale IP `100.101.5.20`:
```powershell
cd Backend\department-service; $env:EUREKA_URL="http://100.76.182.112:8761/eureka"; $env:EUREKA_INSTANCE_HOSTNAME="100.101.5.20"; $env:PUBLIC_URL="http://100.101.5.20:8082"; .\mvnw.cmd spring-boot:run
```

Wait for these lines:
```
DiscoveryClient_DEPARTMENT-SERVICE/department-service:8082 - registration status: 204
Started DepartmentServiceApplication in ... seconds
```
`registration status: 204` means Eureka accepted your service.

**Normal warnings you can ignore:**
- `Connection refused ... localhost:8888`: the Config Server isn't running. The service continues without it.
- `Cannot determine local hostname`
- `Spring Cloud LoadBalancer is currently working with the default cache`
- Database or RabbitMQ connection errors if they aren't started (`docker compose up -d mysql rabbitmq`, etc.).
  The service still starts and registers.

**Keep this terminal tab open.** Closing it, pressing Ctrl+C or typing another command stops your service.
Use a **new** tab (**+**) for other commands.

---

## 6. Check that it worked

1. http://localhost:<MY_PORT>/api/v1/hello returns your JSON.
2. http://localhost:<MY_PORT>/swagger-ui.html opens your Swagger.
3. **The real test:** open http://100.76.182.112:8761. Under *Instances currently registered with Eureka*
   you should see **your service UP** next to REPORT-SERVICE.
4. Click your instance link. It should open `http://<MY_IP>:<MY_PORT>/swagger-ui.html`.
5. Ask Youssef to open `http://<MY_IP>:<MY_PORT>/swagger-ui.html` from his PC. If it opens, the network,
   firewall and registration all work.
6. You can also open Signalement's Swagger from your PC: http://100.76.182.112:8081/swagger-ui.html

From the command line:
```powershell
curl.exe -H "Accept: application/json" http://100.76.182.112:8761/eureka/apps
```
Your instance must show `"hostName":"<MY_IP>"` and `"status":"UP"`.

---

## 7. Calling another service (later)

Never hard-code IPs. Call other services **by their Eureka name**:

```java
@Bean
@LoadBalanced
RestClient.Builder restClientBuilder() { return RestClient.builder(); }

// usage
String hello = restClientBuilder.build()
        .get().uri("http://report-service/api/v1/hello")
        .retrieve().body(String.class);
```
or with OpenFeign: `@FeignClient(name = "report-service")`.

---

## 8. Every day: the short version

1. Tailscale is connected (tray icon) and Youssef's Eureka is up (http://100.76.182.112:8761).
2. Run the step 5 command.
3. Leave the tab open while you work. Ctrl+C to stop.

**Working alone (Youssef offline)?** Run without the variables: your service then looks for a Eureka on
`localhost`. Start one yourself with `cd Backend\eureka-server; .\mvnw.cmd spring-boot:run`, or disable Eureka:
```powershell
$env:EUREKA_ENABLED="false"; .\mvnw.cmd spring-boot:run
```

---

## 9. Troubleshooting

| Problem | Cause / fix |
|---|---|
| http://100.76.182.112:8761 doesn't open | Tailscale isn't connected on one of the PCs (tray icon), Youssef's Eureka is stopped, or you're logged into a different Tailscale account. `tailscale status` must list `pc-youssef`. |
| `.\mvnw.cmd` not recognized | You're not in your service folder, or the wrapper is missing (copy it from `report-service`, step 1). |
| `cd /d` error | That's cmd syntax. In PowerShell use plain `cd`. |
| `mvn` not recognized | Use `.\mvnw.cmd` instead: it downloads Maven by itself. |
| `java` not found / wrong version | Install JDK 17 (step 1), then reopen the terminal or IntelliJ. |
| `Port 8082 was already in use` | Your service is already running in another tab. `Get-NetTCPConnection -State Listen -LocalPort 8082`, then `Stop-Process -Id <PID> -Force`. |
| Service starts but doesn't appear in Eureka | `EUREKA_URL` is wrong or missing. Look for `registration status: 204` in the log. `Connection refused ... 8761` means Eureka is unreachable. |
| Appears in Eureka, but its link opens `localhost` or `192.168...` | Missing `EUREKA_INSTANCE_HOSTNAME` / `PUBLIC_URL`, or `application.yml` still has `prefer-ip-address: true` / no `hostname`. |
| Appears in Eureka, but Youssef can't open your Swagger | Firewall rule missing on your PC (step 3). |
| Service disappears from Eureka | Its terminal was closed or stopped. Services are removed about 30 s after their last heartbeat. |
| Red "RENEWALS ARE LESSER THAN THE THRESHOLD" banner | Normal in development. |
| `New-NetFirewallRule : Accès refusé` | Not run as administrator. Use the `Start-Process ... -Verb RunAs` command from step 3. |
| `BUILD FAILURE ... exit code: -1` after stopping the service | Normal: that's how Maven reports a process stopped with Ctrl+C. |

---

## 10. Rules for the team

- **One Eureka only** (Youssef's). Don't start `eureka-server` on your PC while using shared mode.
- **Own port only**, from the table.
- Keep the `eureka:` block of `application.yml` **identical** to the one above.
- Service name = folder name = `spring.application.name` (e.g. `department-service`).
- One database per service, never shared.
- Every service exposes Swagger at `/swagger-ui.html` and OpenAPI at `/api-docs`.
