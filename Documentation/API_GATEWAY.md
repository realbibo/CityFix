# CityFix : l'API Gateway

## 1. C'est quoi ?

L'API Gateway est **la seule porte d'entrée** de CityFix. Le frontend Angular (et Postman, et le prof) appelle toujours **http://localhost:8080**, jamais directement les ports 8081 à 8086.

```
                 Angular (4200) / Postman / navigateur
                                │
                                ▼
                  ┌──────────────────────────┐
                  │   API Gateway  :8080     │  routage, CORS, circuit breaker,
                  │   (Spring Cloud Gateway) │  Swagger regroupé, JWT Keycloak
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
| **Sécurité Keycloak** | vérifie le JWT une seule fois ici (401 / 403 selon le rôle), puis transmet `X-User-Id` / `X-User-Roles` aux services | `SecurityConfig.java`, `UserHeadersFilter.java` (section 5) |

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

## 5. Sécurité Keycloak à la Gateway (fait)

### Le principe

```
1. Utilisateur ──login──► Keycloak :8180 ──► JWT signé (sub, preferred_username, realm_access.roles)
2. Client ──Authorization: Bearer <JWT>──► Gateway :8080
3. Gateway : vérifie la signature (clés publiques du realm), l'expiration, l'émetteur
             pas de token / token invalide → 401 ; mauvais rôle → 403
4. Gateway ──X-User-Id, X-User-Name, X-User-Roles──► microservice (qui n'a rien à vérifier lui-même)
```

- **Une seule vérification**, à l'entrée : les services ne dépendent pas de Keycloak et lisent simplement les en-têtes.
- **Anti-usurpation** : la Gateway **supprime** les en-têtes `X-User-*` envoyés par le client avant de mettre les vrais. Ajouter soi-même `X-User-Roles: ADMIN` ne sert à rien.
- Le realm `cityfix` (rôles, clients, utilisateurs de test) est importé automatiquement : `docker/keycloak/cityfix-realm.json`.

### Règles d'accès

| Chemin | Accès |
|---|---|
| Documentation, Swagger, `/actuator/**`, `/<service>/api/v1/hello`, `/api/ai/health` | public |
| `/api/interventions/**` | AGENT, ADMIN |
| `GET /api/departments/**`, `GET /api/agents/**` | tout utilisateur connecté |
| autres méthodes sur départements / agents | ADMIN |
| `/api/sla/**` | AGENT, ADMIN |
| `/api/ai/review-queue` | ADMIN |
| tout le reste de `/api/**` | tout utilisateur connecté (CITIZEN, AGENT, ADMIN) |

Chaque règle s'applique aussi à la forme `/<service>/api/...` (utilisée par Swagger), sinon on pourrait la contourner.
Les règles « métier » fines restent dans les services : par exemple, un citoyen ne supprime que **son** signalement tant qu'il est SUBMITTED.

### Code

| Fichier | Rôle |
|---|---|
| `pom.xml` | `spring-boot-starter-oauth2-resource-server` (+ `spring-security-test` pour les tests) |
| `application.yml` | `spring.security.oauth2.resourceserver.jwt.issuer-uri: http://localhost:8180/realms/cityfix` |
| `SecurityConfig.java` | règles d'accès, conversion `realm_access.roles` → `ROLE_CITIZEN`, `ROLE_AGENT`, `ROLE_ADMIN` |
| `UserHeadersFilter.java` | supprime puis ajoute `X-User-Id` (= `sub`), `X-User-Name`, `X-User-Roles` |
| `OpenApiSecurityConfig.java` (chaque service) | bouton **Authorize** dans Swagger (connexion Keycloak) |

### Tests réalisés avec de vrais tokens Keycloak

| # | Requête | Résultat |
|---|---|---|
| 1 | sans token | **401** |
| 2 | faux token | **401** |
| 3 | citizen crée un signalement | **201**, `citizenId` = `sub` du token (identité transmise par la Gateway) |
| 4 | citizen → `/api/interventions/plan/{id}` | **403** |
| 5 | agent → même URL | **200** |
| 6 | citizen → `/intervention-service/api/interventions/...` (contournement) | **403** |
| 7 | citizen → `/api/ai/review-queue` | **403** |
| 8 | admin → `/api/ai/review-queue` | **200** |
| 9 | agent supprime le signalement d'un citoyen en ajoutant `X-User-Roles: ADMIN` | **403** (en-tête usurpé ignoré) |
| 10 | admin supprime | **204** |
| 11 | documentation et hello | **200** sans token |

Tests automatiques : `ApiGatewayApplicationTests` (401, 403 sur les deux formes d'URL, conversion des rôles, fallback).

### Démonstration dans le navigateur

1. Ouvrir http://localhost:8080/swagger-ui.html, choisir **Signalement**.
2. Essayer `GET /api/reports` sans se connecter : **401**.
3. Cliquer **Authorize** → username `citizen`, password `citizen123`, client_id `cityfix-swagger` (déjà rempli) → Authorize.
4. Refaire l'appel : **200**. Créer un signalement : le `citizenId` est l'identifiant Keycloak du citoyen.
5. Choisir **Intervention**, appeler `/api/interventions/plan/{id}` en citizen : **403**. Logout, Authorize en `agent` / `agent123` : **200**.
6. Bonus : coller le token sur https://jwt.io pour montrer `realm_access.roles`.

## 6. Questions probables du jury

- **Gateway ou Eureka, quelle différence ?** Eureka est l'annuaire (qui est où). La Gateway est la porte d'entrée qui *utilise* l'annuaire pour transmettre les requêtes.
- **Pourquoi Spring Cloud Gateway et pas Zuul ?** Zuul 1 est abandonné ; Spring Cloud Gateway est l'outil officiel, réactif (non bloquant), donc il supporte beaucoup de connexions simultanées.
- **Pourquoi vérifier le token à la Gateway et pas dans chaque service ?** Une seule configuration, une seule dépendance à Keycloak, et des services plus simples. Les services restent protégés tant qu'on ne les expose pas directement (en production, seuls les ports de la Gateway sont ouverts).
- **Comment la Gateway vérifie-t-elle le token sans appeler Keycloak à chaque requête ?** Elle télécharge une fois les clés publiques du realm (JWKS) et vérifie la signature localement.
- **Si la Gateway tombe ?** C'est un point unique d'entrée : en production on lance plusieurs instances derrière un load balancer. Les services continuent à communiquer entre eux (OpenFeign, RabbitMQ) sans elle.
- **Pourquoi `lb://` ?** Si on lance 2 instances de report-service, la Gateway répartit les requêtes entre les deux, sans configuration supplémentaire.
