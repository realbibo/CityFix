# CityFix : backlog

Un epic par microservice. Chaque tâche porte la séance visée (`[S5]` … `[S10]`), alignée sur le planning du module :
S5 API Gateway · S6 communication synchrone · S7 communication asynchrone · S8 Keycloak · S9 Docker · S10 soutenance.

`- [x]` = fait et poussé sur GitHub. `- [ ]` = à faire.
Le script `scripts/create-backlog.ps1` crée une issue GitHub par tâche non cochée, avec les labels du service et de la séance, puis les ajoute au tableau GitHub Projects « CityFix ».

Colonnes du tableau : **Backlog → À faire → En cours → Revue → Terminé**.

---

### infra : Infrastructure commune (Youssef · Bechir · Oussema)

- [x] [S4] Eureka Server partagé (Youssef)
- [x] [S4] RabbitMQ : exchange cityfix.events, une file par service, dead-letter queue
- [x] [S4] Keycloak : realm cityfix, rôles CITIZEN / AGENT / ADMIN, utilisateurs de test
- [x] [S4] Prometheus + Grafana : métriques de chaque service
- [ ] [S5] Config Server : un fichier de configuration par service (Bechir)
- [ ] [S5] API Gateway : routes lb:// vers chaque service via Eureka, CORS pour Angular (Oussema)
- [ ] [S8] API Gateway : validation du JWT Keycloak et transmission de X-User-Id / X-User-Roles (Oussema)
- [ ] [S9] docker compose --profile apps : tous les services démarrent avec une seule commande

### report : Service Signalement (Youssef)

- [x] [S5] Modèle Report (MongoDB) avec historique des statuts et index 2dsphere
- [x] [S5] CRUD /api/reports : création, détail, recherche (status, category, near), /me, suppression
- [x] [S5] Cycle de vie SUBMITTED → CLASSIFIED → IN_PROGRESS → RESOLVED, 409 si transition interdite
- [x] [S5] Erreurs au format RFC 7807 (400, 401, 403, 404, 409) et documentation Swagger
- [x] [S7] Publication de ReportCreated avec outbox (renvoi automatique si RabbitMQ est arrêté)
- [x] [S7] Consommation de ReportClassified, InterventionStatusChanged, PriorityBoosted, SlaBreached
- [x] [S7] Tests unitaires et web (28 tests)
- [ ] [S6] Upload des photos (multipart) et stockage des URLs
- [ ] [S8] Lire l'identité depuis le JWT transmis par la Gateway au lieu des en-têtes de test
- [ ] [S10] Collection Postman du scénario Signalement

### department : Service Département & Agent (Bechir)

- [ ] [S5] Entités Department, Zone, Agent (MySQL) et données initiales des 5 départements
- [ ] [S5] CRUD /api/departments et /api/agents avec validation et Swagger
- [ ] [S6] GET /api/agents/available?dept&zone pour Intervention
- [ ] [S7] Consommer InterventionStatusChanged pour mettre à jour la charge des agents
- [ ] [S7] Tests unitaires et web

### intervention : Service Intervention (Oussema)

- [ ] [S5] Entités Intervention et InterventionLog (PostgreSQL)
- [ ] [S5] CRUD /api/interventions, affectation et changement de statut avec Swagger
- [ ] [S6] OpenFeign + Resilience4j vers Signalement (GET /api/reports/{id}) et Département (agent disponible)
- [ ] [S7] Consommer ReportClassified pour créer l'intervention automatiquement
- [ ] [S7] Publier InterventionStatusChanged et InterventionCompleted
- [ ] [S7] Tests unitaires et web

### engagement : Service Engagement citoyen (Ahmed)

- [ ] [S5] Entités Vote, Comment, Feedback (PostgreSQL), UNIQUE(reportId, citizenId)
- [ ] [S5] Endpoints votes, commentaires, feedbacks et statistiques avec Swagger
- [ ] [S6] OpenFeign + Resilience4j vers Signalement (existence et statut), 503 si indisponible
- [ ] [S7] Publier PriorityBoosted à 10 votes ; consommer InterventionCompleted pour ouvrir la notation
- [ ] [S7] Tests unitaires et web

### sla : Service SLA & Escalade (Rayen)

- [ ] [S5] Entités SlaPolicy, SlaTracker, Alert (PostgreSQL) et politiques par catégorie et priorité
- [ ] [S5] Endpoints /api/sla et /api/alerts/me avec Swagger
- [ ] [S6] OpenFeign vers Département pour trouver le responsable à alerter
- [ ] [S7] Consommer ReportClassified, InterventionStatusChanged, InterventionCompleted ; publier SlaBreached
- [ ] [S7] Contrôle planifié des échéances toutes les 5 minutes
- [ ] [S7] Tests unitaires et web

### ai : Service Classification IA, partagé (toute l'équipe)

- [ ] [S6] Squelette FastAPI + MongoDB, /api/ai/health, enregistrement dans Eureka (py-eureka-client)
- [ ] [S6] POST /api/ai/classify : catégorie et priorité à partir du texte (premier modèle)
- [ ] [S7] Consommer ReportCreated et publier ReportClassified ; confiance < 0,6 → revue manuelle
- [ ] [S9] Classification à partir de la photo et file de revue /api/ai/review-queue

### frontend : Application Angular (Ahmed + équipe)

- [ ] [S8] Projet Angular 18, connexion Keycloak (keycloak-angular), appels via la Gateway
- [ ] [S8] Citoyen : formulaire de signalement avec carte Leaflet et suivi de mes signalements
- [ ] [S9] Agent : mes interventions et changement de statut
- [ ] [S9] Admin : départements, agents, revue IA et tableau de bord SLA

### quality : Qualité, documentation et soutenance (toute l'équipe)

- [ ] [S9] README final : lancement complet et description des API
- [ ] [S10] Collection Postman du scénario de bout en bout
- [ ] [S10] Diagrammes d'architecture à jour
- [ ] [S10] Démo de bout en bout et répétition de la soutenance
