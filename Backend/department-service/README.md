# department-service (Département & Agent) : Bechir Hammoudi

**État :** squelette exécutable. Il démarre, se connecte à sa base MySQL, s'enregistre dans Eureka, est joignable via l'API Gateway et expose Swagger. Le code métier reste à écrire par Bechir.

À faire :
- Entités Department, Zone, Agent (MySQL) + données des 5 départements
- CRUD /api/departments, /api/agents
- GET /api/agents/available?dept&zone (appelé par Intervention)
- Consommer intervention.status-changed

Lancement : `.\mvnw.cmd spring-boot:run` (port 8082). Swagger : http://localhost:8082/swagger-ui.html · via la Gateway : http://localhost:8080/department-service/api/v1/hello

Exemples dans le dépôt : `report-service` (CRUD, événements RabbitMQ, tests) et `intervention-service` (appel OpenFeign + circuit breaker).
