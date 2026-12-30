# CityFix: demo guide for the prof (step by step)

Total time: about 15 minutes. Each step says **what to open**, **what to do**, **what to show**, and a sentence to **say** (in French).

## Each microservice and its database

| Service | Port | Owner | Database | Type | Viewer |
|---|---|---|---|---|---|
| **report-service** (Signalement) | 8081 | Youssef | `cityfix_reports` | **MongoDB** (documents + geo index) | http://localhost:8088 |
| **department-service** (Département & Agent) | 8082 | Bechir | `cityfix_departments` | **MySQL** | http://localhost:8089 |
| **intervention-service** | 8083 | Oussema | `cityfix_interventions` (created, not connected yet) | **PostgreSQL** | http://localhost:8089 |
| **engagement-service** (Engagement citoyen) | 8084 | Ahmed | `cityfix_engagement` | **PostgreSQL** | http://localhost:8089 |
| **sla-service** (SLA & Escalade) | 8086 | Rayen | `cityfix_sla` | **PostgreSQL** | http://localhost:8089 |
| **ai-classification-service** (IA, Python) | 8085 | team | `cityfix_ai` | **MongoDB** | http://localhost:8088 |

**Why different databases ("database per service")?** Each service owns its data, and no service reads another service's database. They only talk through REST (OpenFeign) or events (RabbitMQ). We picked each database for its data:
- **MongoDB for Signalement:** a report is a flexible document (photos, status history), and MongoDB has a geographic index (2dsphere) for "reports near me".
- **MySQL for Département:** small reference data with fixed relations (department → zones → agents).
- **PostgreSQL for Intervention, Engagement and SLA:** transactions and constraints. For example, `UNIQUE(reportId, citizenId)` stops a citizen from voting twice.

## Step 0: before the prof arrives (5 minutes earlier)

1. Start **Docker Desktop** and wait until it shows "running".
2. In PowerShell, in the `CityFix-team` folder:
   ```powershell
   .\scripts\start-all.ps1
   ```
   This opens one window per service. Wait about 1 minute.
3. Open these tabs in your browser, in this order:

| Tab | URL | Login |
|---|---|---|
| Eureka | http://localhost:8761 | |
| Swagger (gateway) | http://localhost:8080/swagger-ui.html | |
| RabbitMQ | http://localhost:15672 | `cityfix` / `cityfix` |
| MongoDB viewer | http://localhost:8088 | |
| MySQL/PostgreSQL viewer | http://localhost:8089 | see below |
| Keycloak | http://localhost:8180 | `admin` / `admin` |

**Check:** Eureka shows **7 applications UP**. If one is missing, look at its window for the error.

---

## Step 1: the architecture (Eureka), 1 minute

**Open:** Eureka.
**Show:** the 7 applications: the gateway and the 6 services.
**Say:** « Chaque microservice s'enregistre dans Eureka. Personne n'utilise d'adresse en dur : la Gateway et OpenFeign demandent l'adresse à Eureka. »

## Step 2: the gateway and Keycloak security, 2 minutes

**Open:** Swagger (gateway) and select **Signalement (report-service)** in the dropdown at the top right.

1. Run `GET /api/reports/me` (Try it out → Execute) **without logging in** → **401**.
   **Say:** « Sans token Keycloak, la Gateway refuse. »
2. Click **Authorize** (padlock button), enter username `citizen` and password `citizen123` → Authorize → Close.
3. Run it again → **200**.
   **Say:** « La Gateway vérifie le JWT une seule fois, puis transmet l'identité au service dans X-User-Id et X-User-Roles. »
4. Optional: in Keycloak, open the realm **cityfix** → **Users** to show citizen, agent and admin, and **Realm roles** to show CITIZEN, AGENT and ADMIN.

## Step 3: Signalement with MongoDB, 3 minutes

Still logged in as `citizen`, in Swagger **Signalement**:

1. `POST /api/reports` with this body (no category on purpose):
   ```json
   {"title":"Fuite d'eau","description":"Canalisation cassée, la rue est inondée","latitude":36.81,"longitude":10.17}
   ```
   You get **201**. Copy the `id`.
2. `GET /api/reports/{id}` shows `"status": "CLASSIFIED"`, `"category": "WATER"`, and a `history` entry with `changedBy: ai-classification-service`. (Step 4 explains this.)
3. `GET /api/reports` with `near` = `36.81,10.17` and `radiusKm` = `2` finds the report. Try `near` = `35.0,9.0`: no results there.
   **Say:** « Recherche géographique grâce à l'index 2dsphere de MongoDB. »

**Database (MongoDB viewer, http://localhost:8088):**
- Click **cityfix_reports** → **reports**. Your report is the last document.
- Point out:
  - `location` is a GeoJSON point `{type: "Point", coordinates: [lng, lat]}`
  - `history` is the list of status changes
  - `citizenId` is the Keycloak id of the user
  - `createdEventPublished: true` is the outbox flag: the event was sent to RabbitMQ
- Click **Indexes** (if shown) to see `location` (2dsphere), `status` and `citizenId`.

**Say:** « Signalement utilise MongoDB : un signalement est un document avec son historique, et l'index géographique permet la carte. »

## Step 4: the AI service, RabbitMQ and MongoDB (asynchronous), 3 minutes

**Say:** « La création n'attend pas l'IA. Signalement publie report.created ; l'IA consomme, classe, et publie report.classified. »

1. **RabbitMQ** (http://localhost:15672):
   - **Exchanges → `cityfix.events` → Bindings** shows each routing key and its queue.
   - **Queues** shows `ai-classification-service.events` and `report-service.events` with **1 consumer** each, plus `cityfix.dlq`, the queue for broken messages.
2. **AI database (MongoDB viewer):** **cityfix_ai** → **classifications**. Find your `reportId` with its `category`, `priority`, `confidence` and `modelVersion: rules-v1`.
3. **Durability, the best proof:**
   - In a terminal: `docker compose stop ai-classification-service`
   - Create a report in Swagger. It stays **SUBMITTED**.
   - In RabbitMQ → Queues, `ai-classification-service.events` shows **0 consumers, 1 message waiting**.
   - Run `docker compose --profile ai start ai-classification-service`. Within about 5 seconds the message is consumed, and GET shows the report **CLASSIFIED**.

   **Say:** « Le message n'est pas perdu : la file est durable. »
4. The AI's own docs are in Swagger (dropdown **Classification IA**): `POST /api/ai/classify` with a title and description returns a suggestion.

## Step 5: Intervention, the synchronous call (OpenFeign + circuit breaker), 2 minutes

**Database:** PostgreSQL `cityfix_interventions`. The database exists; Oussema adds the tables with his entities. For now the service only holds the synchronous call.

1. In Swagger, choose **Intervention**. Call `GET /api/interventions/plan/{id}` as citizen → **403**.
   **Say:** « Seuls AGENT et ADMIN peuvent planifier. »
2. Click **Authorize → Logout**, then log in as `agent` / `agent123`. Call it again → **200**, with the report's data and `"source": "report-service via OpenFeign"`.
3. **Failure demo:** close the **report-service** window, call it again → **503** "Service Signalement indisponible…".
   - Open http://localhost:8083/actuator/circuitbreakers: after 5 failures the state is **OPEN**.
   - Restart report-service: `cd Backend\report-service; .\mvnw.cmd spring-boot:run`. After about 30 seconds the calls return **200** and the circuit goes back to **CLOSED**.

**Say:** « Appel synchrone, car Intervention a besoin de la position tout de suite. Le circuit breaker évite d'attendre un service en panne. »

## Step 6: Département with MySQL, 1 minute

1. Swagger → **Département & Agent** → `GET /api/v1/hello` → 200.
2. **Database (Adminer, http://localhost:8089):**
   - System: **MySQL**, Server: `mysql`, Username: `root`, Password: `root`, Database: `cityfix_departments` → Login.
   - The database exists and the service is connected to it. The tables (`department`, `zone`, `agent`) are created automatically by JPA (`ddl-auto: update`) when Bechir adds his entities.

## Step 7: Engagement and SLA with PostgreSQL, 1 minute

1. Swagger → **Engagement citoyen** and **SLA & Escalade** → `hello` → 200.
2. **Adminer:** Logout, then System: **PostgreSQL**, Server: `postgres`, Username: `postgres`, Password: `postgres`, Database: `cityfix_engagement` (then `cityfix_sla`).
   - Same as Département: the database exists and is connected, and the tables come with the owner's entities (Vote, Comment, Feedback / SlaPolicy, SlaTracker, Alert).

**Say:** « Trois SGBD différents pour 6 services : chacun choisit la base adaptée à ses données (polyglot persistence). »

## Step 8: wrap-up, 30 seconds

**Say:** « Résumé : Eureka pour la découverte, une API Gateway sécurisée par Keycloak comme point d'entrée unique, OpenFeign + Resilience4j pour le synchrone, RabbitMQ pour l'asynchrone, et une base de données par microservice. »

---

## If something goes wrong

| Problem | Fix |
|---|---|
| A service is missing in Eureka | Look at its window. "Port already in use" means an old copy is still running: close it. |
| 401 everywhere in Swagger | Your token expired (30 minutes): **Authorize → Logout**, then log in again. |
| Report stays SUBMITTED | The AI is stopped: `docker compose --profile ai start ai-classification-service` |
| Adminer: "Connection refused" | Use the container name as the server (`mysql` or `postgres`), not `localhost`. |
| Swagger dropdown shows an error for one service | That service isn't running yet. Wait 30 seconds and reload. |

More details: [COMMUNICATION.md](COMMUNICATION.md) (sync/async) and [API_GATEWAY.md](API_GATEWAY.md) (gateway and security).
