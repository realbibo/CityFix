# CityFix : communication entre microservices

Ce document explique les deux modes de communication mis en œuvre, avec un exemple de chaque, réellement implémenté et testé.

**Notre règle :**

- l'appelant **a besoin de la réponse pour continuer** → appel **synchrone** (OpenFeign + Resilience4j) ;
- les autres services doivent **seulement réagir** à un fait → **événement asynchrone** (RabbitMQ).

| | Synchrone | Asynchrone |
|---|---|---|
| Exemple implémenté | Intervention → Signalement | Signalement → Classification IA → Signalement |
| Technologie | OpenFeign + Eureka + Resilience4j | RabbitMQ, exchange topic `cityfix.events` |
| L'appelant attend ? | Oui, il lui faut la réponse | Non, il publie et continue |
| Couplage | Fort : l'appelé doit être disponible | Faible : le consommateur peut être arrêté |
| Si l'autre service est en panne | Fallback immédiat (503 clair), circuit breaker | Le message attend dans une file durable |

---

## 1. Synchrone : Intervention → Signalement (OpenFeign)

### Pourquoi synchrone ?

Pour planifier une intervention, le service Intervention **doit** connaître la position et l'état du signalement. Sans cette réponse, il ne peut pas continuer : c'est un besoin immédiat, donc un appel synchrone.

### Comment ça marche

```
Client ──GET /api/interventions/plan/{id}──▶ intervention-service
                                              │  ReportClient (OpenFeign)
                                              │  « report-service » → Eureka → localhost:8081
                                              ▼
                                         report-service ──GET /api/reports/{id}──▶ MongoDB
```

- **Pas d'URL en dur.** `@FeignClient(name = "report-service")` : OpenFeign demande l'adresse à **Eureka**, et le load balancer choisit une instance. Si Signalement change de machine ou de port, rien ne change dans Intervention.
- **Code :**
  - le client : `Backend/intervention-service/.../client/ReportClient.java`
  - le plan B : `ReportClientFallback.java`
  - l'endpoint : `web/InterventionController.java`

### Résilience (Resilience4j)

Chaque appel OpenFeign passe par un **circuit breaker** (`application.yml` d'intervention-service) :

| Paramètre | Valeur | Effet |
|---|---|---|
| `sliding-window-size` | 10 | on regarde les 10 derniers appels |
| `minimum-number-of-calls` | 5 | décision après au moins 5 appels |
| `failure-rate-threshold` | 50 % | au-delà, le circuit **s'ouvre** |
| `wait-duration-in-open-state` | 10 s | pendant 10 s, plus aucun appel n'est tenté |
| `timeout-duration` | 4 s | un appel trop lent compte comme un échec |

Le **fallback** distingue deux cas :

- **404** : le signalement n'existe pas. Ce n'est pas une panne, donc Intervention répond 404.
- **Autre erreur** (service arrêté, timeout, circuit ouvert) : réponse **503** « Service Signalement indisponible : l'intervention reste PLANNED, réessayez plus tard ». C'est la règle prévue dans la conception.

### Résultats des tests (exécution réelle)

| Situation | Résultat |
|---|---|
| Signalement démarré | **200**, données du signalement reçues via OpenFeign |
| Signalement inconnu | **404** |
| Signalement arrêté, appels 1 à 5 | **503** fallback, en moins de 0,13 s |
| Appels suivants | **circuit OPEN** : appels rejetés immédiatement, sans attendre le service en panne |
| Signalement redémarré | le circuit repasse **HALF_OPEN** puis **CLOSED**, appels à nouveau en **200** |

L'état du circuit est visible sur `http://localhost:8083/actuator/circuitbreakers`. Un test automatique (`ReportClientFallbackTest`) vérifie le fallback.

---

## 2. Asynchrone : Signalement → Classification IA → Signalement (RabbitMQ)

### Pourquoi asynchrone ?

Le citoyen ne doit pas attendre l'IA pour que son signalement soit enregistré. Signalement **annonce** qu'un signalement a été créé, et l'IA **réagit** quand elle peut. Si l'IA est arrêtée, rien n'est perdu.

### Comment ça marche

```
Citoyen ──POST /api/reports──▶ report-service ──▶ MongoDB (statut SUBMITTED, réponse 201 immédiate)
                                    │
                                    │ publie « report.created »
                                    ▼
                   exchange topic cityfix.events
                                    │ binding report.created
                                    ▼
                file ai-classification-service.events (durable)
                                    │
                                    ▼
             ai-classification-service (Python FastAPI)
             classe le texte : catégorie, priorité, département, confiance
                                    │
                                    │ publie « report.classified »
                                    ▼
                   exchange topic cityfix.events
                                    │ binding report.classified
                                    ▼
                  file report-service.events (durable)
                                    │
                                    ▼
             report-service : statut CLASSIFIED, catégorie, priorité, département
```

- **Exchange topic `cityfix.events`** : chaque service publie avec une *routing key* (`report.created`, `report.classified`…) ; chaque service a **sa propre file** et choisit les événements qui l'intéressent par des *bindings*. Ajouter un consommateur ne demande aucune modification du producteur.
- **Contrat des messages :** JSON. Exemple de `report.classified` :
  `{"reportId":"…","category":"LIGHTING","priority":"HIGH","departmentCode":"LIGHTING","confidence":1.0,"needsReview":false}`
- **Code :**
  - producteur : `report-service/.../messaging/ReportEventPublisher.java`
  - consommateur IA : `ai-classification-service/app/messaging.py`
  - retour : `report-service/.../messaging/ReportEventListener.java`

### Fiabilité

| Mécanisme | Ce qu'il garantit |
|---|---|
| Files **durables** + messages persistants | un service arrêté retrouve ses messages au redémarrage |
| **Outbox** dans Signalement | si RabbitMQ est arrêté, le signalement est quand même enregistré ; l'événement est renvoyé automatiquement ensuite |
| **Dead-letter queue** `cityfix.dlq` | un message illisible ne bloque pas la file : il est mis de côté après 3 essais |
| **Idempotence** | un événement reçu deux fois ne change pas le résultat (statut déjà à jour → ignoré) |
| Confiance < 0,6 | la classification part en revue manuelle (`/api/ai/review-queue`) |

### Résultats des tests (exécution réelle)

| Situation | Résultat |
|---|---|
| POST d'un signalement « Lampadaire éteint, rue noire devant l'école » sans catégorie | **201** immédiat, statut SUBMITTED |
| Quelques ms plus tard | statut **CLASSIFIED**, catégorie **LIGHTING**, priorité **HIGH** (mot « école »), historique : `CLASSIFIED by ai-classification-service` |
| IA **arrêtée**, nouveau signalement créé | **201**, reste SUBMITTED, le message attend dans la file |
| IA redémarrée | le message est consommé : statut **CLASSIFIED**, catégorie **WATER** |
| RabbitMQ arrêté pendant un POST | **201** quand même ; événement renvoyé par l'outbox au redémarrage de RabbitMQ |
| Message JSON invalide | envoyé dans **cityfix.dlq** |

---

## 3. Questions probables du jury (réponses courtes)

- **Pourquoi ne pas tout faire en synchrone ?** Le couplage : si l'IA était appelée en synchrone à la création, une panne de l'IA bloquerait les signalements des citoyens.
- **Pourquoi ne pas tout faire en asynchrone ?** Intervention a besoin de la position **maintenant** pour planifier ; attendre un événement compliquerait le code pour rien.
- **Que se passe-t-il si Eureka tombe ?** Les clients gardent en cache la liste des services (rafraîchie toutes les 30 s), donc les appels continuent quelque temps.
- **À quoi sert le circuit breaker, puisqu'il y a déjà un timeout ?** Sans lui, chaque appel attendrait le timeout (4 s) et bloquerait des threads. Ouvert, il répond tout de suite et laisse le service en panne redémarrer.
- **Comment éviter qu'un message soit traité deux fois ?** RabbitMQ garantit « au moins une fois », donc le consommateur est idempotent : si le statut est déjà le bon, l'événement est ignoré.
- **Pourquoi un topic exchange et pas une file directe ?** Un même événement (`report.classified`) intéresse plusieurs services (Signalement, Intervention, SLA) : chacun a sa file, liée par une routing key.

## 4. Démonstration en direct

1. Lancer : Docker (`docker compose up -d mongo rabbitmq`, puis `docker compose --profile ai up -d ai-classification-service`), puis Eureka, report-service, intervention-service.
2. Eureka (http://localhost:8761) : REPORT-SERVICE, INTERVENTION-SERVICE et AI-CLASSIFICATION-SERVICE sont UP.
3. **Asynchrone :** dans le Swagger de Signalement, POST d'un signalement sans catégorie, puis GET : il est CLASSIFIED par l'IA. Dans RabbitMQ (http://localhost:15672) → Exchanges → `cityfix.events`, on voit les messages passer.
4. **Synchrone :** dans le Swagger d'Intervention, `GET /api/interventions/plan/{id}` renvoie 200 avec `"source": "report-service via OpenFeign"`.
5. **Panne :** arrêter Signalement, rappeler l'endpoint : 503 fallback, puis circuit OPEN sur `/actuator/circuitbreakers`. Redémarrer Signalement : retour en 200.
