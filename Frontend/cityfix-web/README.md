# cityfix-web : front-end Angular 18 (Ahmed Rajhi)

Le front ne connaît que l'API Gateway (`http://localhost:8080`) et Keycloak (`http://localhost:8180`).
Il n'appelle jamais directement un microservice.

| Élément | Rôle |
|---|---|
| `core/auth.service.ts` | connexion Keycloak (Authorization Code + PKCE, client `cityfix-web`), rôles, renouvellement du token |
| `core/auth.interceptor.ts` | ajoute `Authorization: Bearer <JWT>` aux seuls appels vers la Gateway |
| `core/api.service.ts` | tous les appels REST, et la lecture des erreurs Problem Details |
| `pages/report-list` | liste et carte des signalements, filtres, satisfaction moyenne |
| `pages/report-form` | création : position sur la carte, suggestion de l'IA |
| `pages/report-detail` | votes, commentaires, note, suivi ; changement de statut pour AGENT et ADMIN |

## Lancement

```bash
npm install
npm start                 # http://localhost:4200
```

Dans Docker : `npm run build`, puis à la racine `docker compose --profile apps up -d --build`.

Comptes : `citizen` / `citizen123`, `agent` / `agent123`, `admin` / `admin123`.
