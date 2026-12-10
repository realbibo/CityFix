# eureka-server

Annuaire de services (Netflix Eureka). Responsable : **Youssef Laaradh**. Port : `8761`.

```powershell
.\mvnw.cmd spring-boot:run        # Linux / macOS : ./mvnw spring-boot:run
```

Tableau de bord : http://localhost:8761. Chaque instance enregistrée est un lien vers son Swagger.

- Self-preservation désactivée en développement (`EUREKA_SELF_PRESERVATION=true` pour la réactiver) :
  un service arrêté disparaît en ~30 s.
- Le bandeau rouge « RENEWALS ARE LESSER THAN THE THRESHOLD » est normal en développement.
- Métriques Prometheus : `/actuator/prometheus`.
- Eureka partagé entre plusieurs PC (Tailscale) : voir [Documentation/JOIN_SHARED_EUREKA.md](../../Documentation/JOIN_SHARED_EUREKA.md).
