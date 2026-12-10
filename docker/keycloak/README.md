# Keycloak — realm `cityfix`

`cityfix-realm.json` is imported automatically when the container starts (`--import-realm`).
It is only imported if the realm does not exist yet: to re-import after a change, delete the realm in the console or run `docker compose down -v`.

- Admin console: http://localhost:8180 (admin / admin)
- Issuer: `http://localhost:8180/realms/cityfix`
- Realm roles: `CITIZEN` (default for new sign-ups), `AGENT`, `ADMIN`

| Client | Type | Use |
|---|---|---|
| `cityfix-web` | public, PKCE | Angular app on http://localhost:4200 |
| `cityfix-swagger` | public, password grant on | Getting tokens from Swagger / Postman during development |
| `cityfix-gateway` | confidential, service account | API gateway / service-to-service calls |

## Test users (development only)

| Username | Password | Role |
|---|---|---|
| `citizen` | `citizen123` | CITIZEN |
| `agent` | `agent123` | AGENT |
| `admin` | `admin123` | ADMIN |

The `cityfix-gateway` secret is `cityfix-gateway-secret`. These values are for local development only: change them before any real deployment.

## Get a token (PowerShell)

```powershell
$t = Invoke-RestMethod -Method Post http://localhost:8180/realms/cityfix/protocol/openid-connect/token -Body @{ grant_type='password'; client_id='cityfix-swagger'; username='citizen'; password='citizen123' }
$t.access_token
```
