# CityFix : l'API Gateway

## 1. C'est quoi ?

L'API Gateway est **la seule porte d'entrée** de CityFix. Le frontend Angular (et Postman, et le prof) appelle toujours **http://localhost:8080**, jamais directement les ports 8081 à 8086.

```
                 Angular (4200) / Postman / navigateur
                                │
                                ▼
                  ┌──────────────────────────┐
                  │   API Gateway  :8080     │  routage, CORS, circuit breaker,
                  │   (Spring Cloud Gateway) │  Swagger regroupé, (plus tard) JWT
                  └────────────┬─────────────┘
                               │ « où est report-service ? »
                               ▼
                         Eureka :8761
                               │
     ┌──────────┬──────────────┼──────────────┬────────────┬──────────────┐
     ▼          ▼              ▼              ▼            ▼              ▼
 Signalement Intervention  Département   Engagement      SLA        Classification IA
   :8081       :8083         :8082         :8084        :8086          :8085
```

**Sans Gateway**, le frontend devrait connaître 6 adresses, gérer CORS dans 6 services, et ne marcherait plus si un service change de port ou de machine. **Avec la Gateway**, il connaît une seule adresse ; c'est la Gateway qui demande à Eureka où se trouve chaque service.

## 2. Ce qu'elle fait dans CityFix

| Rôle | Comment | Où |
|---|---|---|
| **Routage** | `/api/reports/**` → `lb://report-service`, etc. `lb://` = adresse demandée à Eureka + répartition de charge si plusieurs instances | `application.yml`, `spring.cloud.gateway.routes` |
| **Route par nom de service** | `/report-service/api/v1/hello` → report-service `/api/v1/hello` (discovery locator) | `discovery.locator.enabled: true` |
| **CORS** | une seule configuration autorise Angular (`http://localhost:4200`) | `globalcors` |
| **Résilience** | chaque route passe par un circuit breaker Resilience4j (timeout 5 s). Service arrêté → **503** propre (`/fallback`) au lieu d'une erreur brute | `default-filters`, `FallbackController.java` |
| **Swagger unique** | http://localhost:8080/swagger-ui.html : un menu déroulant pour la documentation de chaque service | `springdoc.swagger-ui.urls` |
| **Traçabilité** | en-tête `X-Gateway: cityfix-api-gateway` sur chaque réponse ; routes visibles sur `/actuator/gateway/routes` | `default-filters`, actuator |
| **Sécurité (étape suivante)** | valider le JWT Keycloak une seule fois ici, puis transmettre `X-User-Id` / `X-User-Roles` aux services | à ajouter (section 5) |

### Table de routage

| Chemin appelé sur :8080 | Service |
|---|---|
| `/api/reports/**` | report-service (Signalement) |
| `/api/interventions/**` | intervention-service |
| `/api/departments/**`, `/api/agents/**` | department-service |
| `/api/votes/**`, `/api/comments/**`, `/api/feedbacks/**`, `/api/engagement/**` | engagement-service |
| `/api/sla/**`, `/api/alerts/**` | sla-service |
| `/api/ai/**` | ai-classification-service |

## 3. Comment elle a été ajoutée (pas à pas)

1. **Projet** `Backend/api-gateway`, dépendances (`pom.xml`) :
   - `spring-cloud-starter-gateway` : la Gateway (serveur réactif Netty, **pas** de `spring-boot-starter-web`, sinon conflit) ;
   - `spring-cloud-starter-netflix-eureka-client` : pour résoudre `lb://nom-du-service` ;
   - `spring-cloud-starter-circuitbreaker-reactor-resilience4j` : fallback ;
   - `springdoc-openapi-starter-webflux-ui` : Swagger regroupé (version **webflux**, car la Gateway est réactive).
2. **Routes** dans `application.yml` : un `id`, une `uri: lb://<nom Eureka>`, un prédicat `Path=...`.
   Attention : plusieurs chemins dans un prédicat doivent être **entre guillemets** (`["Path=/a/**,/b/**"]`), sinon YAML coupe à la virgule.
3. **Fallback** : `FallbackController` renvoie un `ProblemDetail` 503.
4. **Côté services** : `server.forward-headers-strategy: framework`, pour que les liens Swagger utilisent l'adresse de la Gateway.
5. **Tests** (`ApiGatewayApplicationTests`) : les routes sont chargées ; sans service disponible, la Gateway répond 503 avec son fallback.

### Ajouter un nouveau service à la Gateway

```yaml
        - id: mon-service
          uri: lb://mon-service            # = spring.application.name du service
          predicates: ["Path=/api/mon-chemin/**"]
```

et une ligne dans `springdoc.swagger-ui.urls` pour sa documentation. Rien à changer dans le service lui-même, à part s'enregistrer dans Eureka.

## 4. Tests réalisés (tout passe par :8080)

| Test | Résultat |
|---|---|
| Les 7 applications dans Eureka (Gateway + 6 services) | UP |
| `GET /<service>/api/v1/hello` pour chaque service | 200, message du bon service |
| `POST /api/reports` via la Gateway | 201, puis classé **LIGHTING / CLASSIFIED** par l'IA (RabbitMQ) |
| `GET /api/interventions/plan/{id}` via la Gateway | 200 (Gateway → Intervention → OpenFeign → Signalement) |
| `GET /api/ai/health` | `{"status":"UP","rabbitmq":"UP"}` |
| Documentation des 6 services via la Gateway | 200 pour chacune |
| CORS depuis `http://localhost:4200` | `Access-Control-Allow-Origin: http://localhost:4200` |
| Service arrêté | 503 « Service indisponible (fallback de la Gateway) » |

## 5. Étape suivante : la sécurité à la Gateway (Keycloak)

Ajouter `spring-boot-starter-oauth2-resource-server` à la Gateway, avec `issuer-uri: http://localhost:8180/realms/cityfix`. La Gateway rejette les requêtes sans JWT valide (401), puis un filtre copie l'identifiant (`sub`) et les rôles du token dans `X-User-Id` et `X-User-Roles`. Les services lisent déjà ces en-têtes, donc ils n'ont rien à changer.

## 6. Questions probables du jury

- **Gateway ou Eureka, quelle différence ?** Eureka est l'annuaire (qui est où). La Gateway est la porte d'entrée qui *utilise* l'annuaire pour transmettre les requêtes.
- **Pourquoi Spring Cloud Gateway et pas Zuul ?** Zuul 1 est abandonné ; Spring Cloud Gateway est l'outil officiel, réactif (non bloquant), donc il supporte beaucoup de connexions simultanées.
- **Si la Gateway tombe ?** C'est un point unique d'entrée : en production on lance plusieurs instances derrière un load balancer. Les services continuent à communiquer entre eux (OpenFeign, RabbitMQ) sans elle.
- **Pourquoi `lb://` ?** Si on lance 2 instances de report-service, la Gateway répartit les requêtes entre les deux, sans configuration supplémentaire.
