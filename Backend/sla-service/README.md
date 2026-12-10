# sla-service (SLA & Escalade) : Rayen Sabri

**État :** squelette exécutable. Il démarre, se connecte à sa base PostgreSQL, s'enregistre dans Eureka, est joignable via l'API Gateway et expose Swagger. Le code métier reste à écrire par Rayen.

À faire :
- Entités SlaPolicy, SlaTracker, Alert (PostgreSQL)
- Endpoints /api/sla/policies, /api/sla/trackers, /api/sla/breaches, /api/alerts/me
- Consommer report.classified, intervention.*, publier sla.breached
- Contrôle planifié des échéances (@Scheduled)

Lancement : `.\mvnw.cmd spring-boot:run` (port 8086). Swagger : http://localhost:8086/swagger-ui.html · via la Gateway : http://localhost:8080/sla-service/api/v1/hello

Exemples dans le dépôt : `report-service` (CRUD, événements RabbitMQ, tests) et `intervention-service` (appel OpenFeign + circuit breaker).
