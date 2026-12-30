# CityFix

> **Signalez. Suivez. C'est réparé.**
> Plateforme intelligente de signalement des problèmes urbains, basée sur une architecture microservices Spring Boot.
> Module AWD · Mini-projet · Année universitaire 2026–2027

## Sujet

Aujourd'hui, un citoyen qui signale un nid-de-poule, un lampadaire en panne ou un dépôt sauvage appelle la mairie. Le problème est noté sur papier, transmis au mauvais service, et le citoyen n'a jamais de retour.

**CityFix** boucle le cycle : le citoyen envoie une photo géolocalisée, une IA classe le problème et l'oriente vers le bon département, un agent est affecté, un délai SLA surveille chaque problème (alerte et escalade en cas de retard) et le citoyen note la réparation.

**Acteurs :** Citoyen · Agent municipal · Administrateur (mairie)

## Équipe

| Membre | Microservice(s) | Base de données |
|---|---|---|
| Youssef Laaradh | `report-service` (Signalement) · `eureka-server` | MongoDB |
| Bechir Hammoudi | `department-service` (Département & Agent) · `config-server` | MySQL |
| Oussema Seghir | `intervention-service` (Intervention) · `api-gateway` | PostgreSQL |
| Ahmed Rajhi | `engagement-service` (Engagement citoyen) · `Frontend/cityfix-web` | PostgreSQL |
| Rayen Sabri | `sla-service` (SLA & Escalade) | PostgreSQL |
| **Toute l'équipe** | `ai-classification-service` (MS5 partagé, technologie avancée : Python FastAPI + IA) | MongoDB |

## Architecture

![Architecture CityFix](Documentation/Diagrams/architecture.png)

| Composant | Technologie | Port |
|---|---|---|
| Front-end | Angular 18 | 4200 |
| API Gateway | Spring Cloud Gateway | 8080 |
| Eureka Server | Spring Cloud Netflix Eureka | 8761 |
| Config Server | Spring Cloud Config (profil native) | 8888 |
| Keycloak | OAuth2 / JWT | 8180 |
| report-service | Spring Boot 3 + MongoDB | 8081 |
| department-service | Spring Boot 3 + MySQL | 8082 |
| intervention-service | Spring Boot 3 + PostgreSQL + OpenFeign + Resilience4j | 8083 |
| engagement-service | Spring Boot 3 + PostgreSQL + OpenFeign + Resilience4j | 8084 |
| ai-classification-service | Python FastAPI + MongoDB | 8085 |
| sla-service | Spring Boot 3 + PostgreSQL + RabbitMQ + tâche planifiée | 8086 |
| RabbitMQ | exchange `cityfix.events` | 5672 / 15672 |

**Communication :**

- **Synchrone (OpenFeign + Resilience4j)** quand l'appelant a besoin de la réponse pour continuer :
  - Intervention → Signalement
  - Intervention → Département
  - Engagement → Signalement
- **Asynchrone (RabbitMQ)** quand les autres services doivent seulement réagir :
  - `ReportCreated`
  - `ReportClassified`
  - `InterventionStatusChanged`
  - `InterventionCompleted`
  - `PriorityBoosted`
  - `SlaBreached`

Le détail de la conception (acteurs, découpage, données, interactions, API REST) se trouve dans [Documentation/CityFix_Dossier.md](Documentation/CityFix_Dossier.md).

**Démo :** `.scriptsstart-all.ps1` démarre tout ; le déroulé pas à pas (avec la base de données de chaque service) est dans [Documentation/DEMO_GUIDE.md](Documentation/DEMO_GUIDE.md).

L'API Gateway (point d'entrée unique http://localhost:8080, Swagger regroupé sur http://localhost:8080/swagger-ui.html) est expliquée dans [Documentation/API_GATEWAY.md](Documentation/API_GATEWAY.md).

La communication synchrone (Intervention → Signalement, OpenFeign + Resilience4j) et asynchrone (Signalement → IA → Signalement, RabbitMQ) est expliquée et testée dans [Documentation/COMMUNICATION.md](Documentation/COMMUNICATION.md).

Le backlog (une liste de tâches par microservice, par séance) se trouve dans [Documentation/BACKLOG.md](Documentation/BACKLOG.md). `scripts/create-backlog.ps1` en crée les issues GitHub et le tableau GitHub Projects.

## Structure du dépôt

```
CityFix/
├── Backend/            un projet par microservice
├── Frontend/           application Angular
├── Documentation/
│   ├── Presentation/   support de présentation
│   └── Diagrams/       diagrammes d'architecture, de séquence et de données
├── docker-compose.yml
└── README.md
```

## Lancement

**Prérequis :** Java 17+, Maven 3.9+, Node 20+, Python 3.11+, Docker.

1. Démarrer l'infrastructure (bases de données, RabbitMQ, Keycloak, MailHog) :

   ```bash
   docker compose up -d
   ```

2. Démarrer les services dans cet ordre (un terminal par service) :

   ```bash
   cd Backend/eureka-server && mvn spring-boot:run      # http://localhost:8761
   cd Backend/config-server && mvn spring-boot:run      # http://localhost:8888
   cd Backend/api-gateway && mvn spring-boot:run        # http://localhost:8080
   cd Backend/report-service && mvn spring-boot:run     # puis les autres microservices
   ```

3. Démarrer le service IA :

   ```bash
   cd Backend/ai-classification-service
   pip install -r requirements.txt
   uvicorn app.main:app --port 8085
   ```

4. Démarrer le front-end :

   ```bash
   cd Frontend/cityfix-web && npm install && npm start  # http://localhost:4200
   ```

Tous les services s'enregistrent dans Eureka (http://localhost:8761). Chaque service Spring expose `/actuator/health`. La documentation Swagger de chaque microservice métier est sur `/swagger-ui.html`.

Pour tout lancer dans Docker, après `mvn clean package` dans chaque projet Spring (`clean` évite d'embarquer d'anciens fichiers de `target/`) et `npm run build` dans `Frontend/cityfix-web` :

```bash
docker compose --profile apps up -d --build
```

- Compter environ 2 minutes avant que tous les services soient visibles dans Eureka ; avant cela, la Gateway répond 503.
- Chaque service Spring est limité à 512 Mo de mémoire. Prévoir au moins 8 Go libres et arrêter les anciens conteneurs CityFix, qui occupent aussi les ports.
- `docker compose --profile apps stop` arrête tout sans effacer les données.

Services répartis sur plusieurs PC du même Wi-Fi (commandes en tête de chaque fichier) :

- `docker-compose.lan.yml` : ce PC héberge la plateforme, les coéquipiers s'y connectent ;
- `docker-compose.join.yml` : ce PC ne lance qu'`engagement-service` et rejoint l'Eureka d'un coéquipier.

Comptes de test : `citizen` / `citizen123`, `agent` / `agent123`, `admin` / `admin123`.

### Raccourcis Windows (eureka-server + report-service)

`eureka-server` et `report-service` contiennent le Maven Wrapper : Maven n'a pas besoin d'être installé (`.mvnw.cmd spring-boot:run`).

| Commande (à la racine) | Effet |
|---|---|
| `.start.ps1` | Docker (MongoDB, RabbitMQ, Keycloak, Prometheus, Grafana) + Eureka + Signalement, chacun dans sa fenêtre |
| `.start.ps1 -NoDocker` | Seulement Eureka + Signalement |
| `.stop.ps1` | Tout arrêter |
| `.help.ps1` | Liste de toutes les commandes utiles |

| Outil | URL | Identifiants |
|---|---|---|
| Keycloak (realm `cityfix` importé) | http://localhost:8180 | admin / admin |
| RabbitMQ (exchange et files créés) | http://localhost:15672 | cityfix / cityfix |
| Grafana (tableau de bord CityFix) | http://localhost:3000 | admin / admin |
| Prometheus | http://localhost:9090/targets | — |

Détails : [docker/keycloak](docker/keycloak/README.md), [docker/rabbitmq](docker/rabbitmq/README.md), [docker/grafana](docker/grafana/README.md).

### Eureka partagé entre plusieurs PC

Pour que toute l'équipe utilise un seul Eureka sans être sur le même réseau (Tailscale) : [Documentation/JOIN_SHARED_EUREKA.md](Documentation/JOIN_SHARED_EUREKA.md).

## Gestion de projet

- Tableau des tâches : *lien Jira / GitHub Projects à ajouter*
- Branches : `main` ← `develop` ← `feature/<service>-<tâche>`, fusion par pull request relue
- Commits : [Conventional Commits](https://www.conventionalcommits.org/fr/) (`feat(report): ...`, `fix(gateway): ...`, `docs: ...`)
