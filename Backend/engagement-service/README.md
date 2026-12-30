# engagement-service (Engagement citoyen) : Ahmed Rajhi

Votes, commentaires et notes de satisfaction des citoyens. Port **8084**, base **PostgreSQL** `cityfix_engagement`.

## API (via la Gateway, http://localhost:8080)

| Méthode | URI | Codes |
|---|---|---|
| POST | `/api/votes` | 201, 400, 401, 404, 409, 503 |
| DELETE | `/api/votes/{reportId}` | 204, 401, 404 |
| GET | `/api/votes/reports/{reportId}` | 200, 401 |
| POST | `/api/comments` | 201, 400, 401, 404, 503 |
| GET | `/api/comments/{id}` · `/api/comments/me` · `/api/comments/reports/{reportId}` | 200, 401, 404 |
| PUT | `/api/comments/{id}` | 200, 400, 401, 403, 404 |
| DELETE | `/api/comments/{id}` | 204, 401, 403, 404 |
| POST | `/api/feedbacks` | 201, 400, 401, 404, 409, 422, 503 |
| GET | `/api/feedbacks/{id}` · `/api/feedbacks/reports/{reportId}` · `/api/feedbacks/stats?dept=` | 200, 401, 404 |
| PUT | `/api/feedbacks/{id}` | 200, 400, 401, 403, 404 |
| DELETE | `/api/feedbacks/{id}` | 204, 401, 403, 404 |
| GET | `/api/engagement/{reportId}` | 200, 401 |
| GET | `/api/engagement/welcome` | 200, 401 |

Swagger : http://localhost:8080/swagger-ui.html, menu « Engagement citoyen », bouton **Authorize**.
Erreurs au format Problem Details (RFC 7807).

## Règles métier

- Un vote par citoyen et par signalement : contrainte `UNIQUE(report_id, citizen_id)` en base, donc valable aussi pour deux requêtes simultanées. Pas de vote sur un signalement résolu ou rejeté.
- Au seuil de votes (10, réglable), la priorité du signalement est relevée, une seule fois.
- La note n'est possible qu'une fois l'intervention terminée (sinon 422), et une seule fois par citoyen.
- Seul l'auteur modifie ; l'auteur ou un ADMIN supprime (sinon 403).
- L'identité vient des en-têtes `X-User-*` posés par la Gateway après vérification du JWT, jamais du corps de la requête.

## Communication

| Sens | Mode | Détail |
|---|---|---|
| Engagement → Signalement | synchrone, OpenFeign | `GET /api/reports/{id}` par nom Eureka. Arrêt ou timeout → **503**, rien n'est enregistré ; circuit breaker après 50 % d'échecs. Un 404 n'est pas compté comme une panne. |
| Engagement → Signalement | asynchrone, RabbitMQ | `engagement.priority-boosted` `{reportId, votes}`. Passe par une table outbox : si RabbitMQ est arrêté, le vote est accepté et l'événement part plus tard. |
| Intervention → Engagement | asynchrone, RabbitMQ | `intervention.completed` `{interventionId, reportId}` ouvre la notation. Idempotent ; message illisible → `cityfix.dlq`. |

`intervention-service` ne publie pas encore `intervention.completed`. En attendant, un signalement au statut `RESOLVED` ouvre aussi la notation.

## Configuration centralisée

Le seuil de votes et le message d'accueil viennent du Config Server (`config-server/src/main/resources/config/engagement-service.yml`).
Pour les changer sans redémarrer : modifier le fichier, puis

```bash
curl -X POST http://localhost:8084/actuator/refresh
```

`GET /api/engagement/welcome` montre la nouvelle valeur.

## Code

| Paquet | Contenu |
|---|---|
| `controller` | HTTP et Swagger uniquement |
| `service` | règles métier et transactions |
| `repository`, `entity` | JPA |
| `client` | OpenFeign et fallback |
| `messaging` | événements, écoute, outbox |
| `config` | utilisateur courant, propriétés, sécurité Swagger |

Tests : `./mvnw test` (base H2, ni Docker ni PostgreSQL nécessaires).
