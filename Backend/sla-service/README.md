# sla-service

Microservice **SLA & Escalade** (MySQL). Responsable : **Rayen Sabri**. Port : `8086`.

Il fixe un délai par catégorie et par priorité, surveille chaque signalement et escalade les retards
en alertant les bonnes personnes.

```bash
.\mvnw.cmd spring-boot:run
```

- Swagger : http://localhost:8086/swagger-ui.html (bouton « Authorize » : connexion Keycloak)
- Via l'API Gateway : http://localhost:8080/api/sla/policies · vérification : http://localhost:8080/sla-service/api/v1/hello
- Santé : http://localhost:8086/actuator/health
- Circuit breaker vers Département : http://localhost:8086/actuator/circuitbreakers

## Données (MySQL, base `cityfix_sla`, créée au premier démarrage)

| Entité | Rôle |
|---|---|
| `SlaPolicy` | délai maximal et seuil d'alerte pour une catégorie (ROADS, LIGHTING, WASTE, WATER, GREEN) et une priorité ; 20 politiques créées au démarrage |
| `SlaTracker` | le « chronomètre » d'un signalement : `ON_TRACK → AT_RISK → BREACHED`, ou `MET` si réparé à temps ; `reportId` unique (idempotence), index `(status, deadline)` |
| `Alert` | alerte `IN_APP` (cloche) ou `EMAIL` pour un utilisateur, un département (`department:ROADS`) ou l'administration (`admin`) |

MySQL : les transitions de statut et la création des alertes se font dans une même transaction (InnoDB, ACID).

## API REST

| Méthode | URI | Codes |
|---|---|---|
| GET | `/api/sla/policies?category` | 200 |
| PATCH | `/api/sla/policies/{category}` | 200 · 400 · 404 |
| POST | `/api/sla/trackers` (démarrage manuel, équivalent de ReportClassified) | 201 · 400 · 409 |
| GET | `/api/sla/trackers?status&dept` | 200 |
| GET | `/api/sla/trackers/{reportId}` | 200 · 404 |
| GET | `/api/sla/breaches?dept` | 200 |
| PATCH | `/api/sla/trackers/{id}/escalate` | 200 · 404 · 409 |
| POST | `/api/sla/check` (contrôle des échéances immédiat) | 200 |
| GET | `/api/alerts/me` (en-tête `X-User-Id` posé par la Gateway) | 200 · 401 |
| GET | `/api/alerts?recipientId` ou `?reportId` | 200 · 400 |
| PATCH | `/api/alerts/{id}/read` | 200 · 404 |

Erreurs au format RFC 7807 (`application/problem+json`).

## Communication

| Type | Avec | Pourquoi |
|---|---|---|
| Synchrone (OpenFeign + Resilience4j) | `department-service` : `GET /api/departments/{code}` | pour escalader, il faut savoir **qui** alerter (e-mail du responsable) |
| Asynchrone (RabbitMQ, file `sla-service.events`) | reçoit `report.classified` | démarre le suivi et calcule l'échéance |
| | reçoit `intervention.status-changed` | mémorise l'avancement ; `DONE` clôt le suivi |
| | reçoit `intervention.completed` | clôt le suivi : `MET` à temps, sinon reste `BREACHED` |
| | publie `sla.breached` | `{reportId, departmentCode, escalationLevel}`, lu par report-service |
| Planifié (`@Scheduled`) | toutes les 5 min | le temps qui passe ne produit aucun événement : il faut vérifier les échéances |

## Si une dépendance tombe

- **Département injoignable** : le circuit breaker s'ouvre, l'escalade est marquée `escalationPending`,
  l'administrateur est prévenu, et l'escalade est relancée au contrôle suivant.
- **RabbitMQ arrêté** : les événements attendent dans la file durable ; un message illisible part dans `cityfix.dlq`
  après 3 tentatives. `sla.breached` n'est publié qu'après le commit de la transaction.

## Variables d'environnement

| Variable | Défaut | Rôle |
|---|---|---|
| `MYSQL_URL` | `jdbc:mysql://localhost:3306/cityfix_sla?createDatabaseIfNotExist=true&serverTimezone=UTC` | base MySQL (XAMPP) |
| `MYSQL_USER` / `MYSQL_PASSWORD` | `root` / vide | identifiants MySQL |
| `EVENTS_ENABLED` | `false` | active RabbitMQ (abonnements + publication) |
| `MAIL_ENABLED` | `false` | envoie réellement les alertes EMAIL (MailHog : http://localhost:8025) |
| `EUREKA_ENABLED` | `true` | enregistrement dans Eureka |

## Démonstration (profil `demo`)

```bash
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=demo
```

Les délais sont lus en **minutes** et le contrôle tourne toutes les 15 secondes. Exemple :
`POST /api/sla/trackers` avec `{"reportId":"demo-1","category":"WATER","priority":"CRITICAL"}` (2 min)
→ `AT_RISK` après 1 min 30 → `BREACHED` après 2 min, avec les alertes et l'escalade visibles dans Swagger.

## Tests

```bash
.\mvnw.cmd test
```

9 tests (H2, sans MySQL ni RabbitMQ) : vérification `/api/v1/hello`, politiques, validation, cycle complet AT_RISK → BREACHED → administrateur,
département en panne puis relance, MET et 409, idempotence de ReportClassified, 401 sans utilisateur.
