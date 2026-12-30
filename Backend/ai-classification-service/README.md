# ai-classification-service (Classification IA) : MS5 partagé, toute l'équipe

Python 3.12 · FastAPI · RabbitMQ (pika) · MongoDB · enregistré dans Eureka (py-eureka-client). Port 8085.

- **Asynchrone :** écoute `report.created`, classe le signalement, publie `report.classified`.
- **REST :** `POST /api/ai/classify` (suggestion en direct), `GET /api/ai/classifications/{reportId}`, `GET /api/ai/review-queue`, `GET /api/ai/models/current`, `GET /api/ai/health`.
- **Modèle :** v1 à règles (mots-clés FR/EN pondérés, mots de danger → priorité). Confiance < 0,6 → revue manuelle. À remplacer par un modèle ML entraîné (même fonction `classify()`).

Lancement (Python non requis, tout tourne dans Docker ; les tests s'exécutent pendant le build) :

```powershell
$env:AI_EUREKA_URL="http://host.docker.internal:8761/eureka"; docker compose --profile ai up -d --build ai-classification-service
```

Documentation interactive : http://localhost:8085/docs · Explications : [Documentation/COMMUNICATION.md](../../Documentation/COMMUNICATION.md).
