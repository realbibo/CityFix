# engagement-service (Engagement citoyen) : Ahmed Rajhi

**État :** squelette exécutable. Il démarre, se connecte à sa base PostgreSQL, s'enregistre dans Eureka, est joignable via l'API Gateway et expose Swagger. Le code métier reste à écrire par Ahmed.

À faire :
- Entités Vote, Comment, Feedback (PostgreSQL), UNIQUE(reportId, citizenId)
- Endpoints /api/votes, /api/comments, /api/feedbacks, /api/engagement/{reportId}
- OpenFeign vers report-service (voir intervention-service/client pour l'exemple)
- Publier engagement.priority-boosted à 10 votes

Lancement : `.\mvnw.cmd spring-boot:run` (port 8084). Swagger : http://localhost:8084/swagger-ui.html · via la Gateway : http://localhost:8080/engagement-service/api/v1/hello

Exemples dans le dépôt : `report-service` (CRUD, événements RabbitMQ, tests) et `intervention-service` (appel OpenFeign + circuit breaker).
