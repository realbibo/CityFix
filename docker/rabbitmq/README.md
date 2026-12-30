# RabbitMQ — `cityfix.events`

`definitions.json` est chargé au démarrage (`20-cityfix.conf`). Il crée :

- l'utilisateur `cityfix` / `cityfix` (administrateur, vhost `/`), pour le développement uniquement
- l'exchange topic **`cityfix.events`** et l'exchange fanout de lettres mortes **`cityfix.dlx`** → file `cityfix.dlq`
- une file durable par service, chacune redirigeant ses messages rejetés vers `cityfix.dlx`

Interface : http://localhost:15672 (cityfix / cityfix)

> Comme les définitions sont importées, l'utilisateur `guest` n'existe pas : chaque service se connecte avec `cityfix` / `cityfix`.

| Clé de routage | Publiée par | Files liées |
|---|---|---|
| `report.created` | report-service | `ai-classification-service.events` |
| `report.classified` | ai-classification-service | `report-service.events`, `intervention-service.events`, `sla-service.events` |
| `intervention.status-changed` | intervention-service | `report-service.events`, `department-service.events`, `sla-service.events` |
| `intervention.completed` | intervention-service | `engagement-service.events`, `sla-service.events` |
| `engagement.priority-boosted` | engagement-service | `report-service.events` |
| `sla.breached` | sla-service | `report-service.events` |

Configuration côté service Spring :

```yaml
spring:
  rabbitmq:
    host: ${RABBIT_HOST:localhost}
    username: ${RABBIT_USER:cityfix}
    password: ${RABBIT_PASS:cityfix}
```

Un message rejeté (ou en échec après les tentatives du listener) part dans `cityfix.dlq`.
