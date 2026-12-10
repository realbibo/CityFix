# report-service

Microservice Signalement (MongoDB). Responsable : **Youssef Laaradh**. Port : `8081`.

```powershell
.\mvnw.cmd spring-boot:run        # Linux / macOS : ./mvnw spring-boot:run
```

| Vérification | URL |
|---|---|
| Hello | http://localhost:8081/api/v1/hello |
| Swagger | http://localhost:8081/swagger-ui.html |
| OpenAPI (JSON) | http://localhost:8081/api-docs |
| Santé | http://localhost:8081/actuator/health |
| Métriques Prometheus | http://localhost:8081/actuator/prometheus |

Démarrer `eureka-server` d'abord : le service s'y enregistre et le lien dans le tableau de bord Eureka ouvre ce Swagger.
MongoDB et RabbitMQ (`docker compose up -d mongo rabbitmq`) ne sont nécessaires que pour les fonctionnalités qui les utilisent.

Variables utiles :

| Variable | Défaut | Rôle |
|---|---|---|
| `EUREKA_URL` | `http://localhost:8761/eureka` | Eureka à rejoindre |
| `EUREKA_INSTANCE_HOSTNAME` | `localhost` | Adresse annoncée aux autres services (IP Tailscale en Eureka partagé) |
| `PUBLIC_URL` | `http://localhost:8081` | Lien Swagger affiché dans Eureka |
| `MONGO_URI` | `mongodb://localhost:27017/cityfix_reports` | MongoDB |
| `RABBIT_HOST` / `RABBIT_USER` / `RABBIT_PASS` | `localhost` / `cityfix` / `cityfix` | RabbitMQ |
