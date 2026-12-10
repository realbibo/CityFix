# intervention-service (Intervention) : Oussema Seghir

**État :** squelette. Il ne contient que l'**appel synchrone vers Signalement** (OpenFeign + Resilience4j), réalisé en groupe pour la partie « communication entre microservices ». Le reste du service appartient à Oussema.

| Déjà fait | À faire (Oussema) |
|---|---|
| `ReportClient` : `GET /api/reports/{id}` via Eureka | Entités Intervention / InterventionLog (PostgreSQL) |
| Circuit breaker, timeout, fallback 503 / 404 | CRUD `/api/interventions`, affectation, statuts |
| `GET /api/interventions/plan/{reportId}` (démo) | Consommer `report.classified`, publier `intervention.*` |
| Test du fallback | Appel vers Département (agent disponible) |

Lancement : `.\mvnw.cmd spring-boot:run` (port 8083). Swagger : http://localhost:8083/swagger-ui.html · état du circuit : http://localhost:8083/actuator/circuitbreakers

Explications : [Documentation/COMMUNICATION.md](../../Documentation/COMMUNICATION.md).
