# Monitoring: Prometheus + Grafana

| Tool | URL | Login |
|---|---|---|
| Grafana | http://localhost:3000 | admin / admin (click "Skip" on the password prompt) |
| Prometheus | http://localhost:9090 (Status > Targets) | none |

## Start

The Spring services can run with `mvnw` on the PC; only the monitoring runs in Docker:

```powershell
docker compose up -d prometheus grafana
```

Grafana opens directly on the **CityFix · Microservices overview** dashboard (folder *CityFix*):
services UP, requests/s, 5xx error rate, uptime, requests and p95 latency by endpoint,
responses by status, JVM heap, CPU and threads. A **Service** filter at the top selects one service.

## How services are found

Prometheus reads the Eureka registry (`docker/prometheus/prometheus.yml`, job `cityfix-services`).
Any service registered in Eureka with this metadata is scraped automatically, with no change to Prometheus:

```yaml
eureka:
  instance:
    metadata-map:
      prometheus.scrape: "true"
      prometheus.path: /actuator/prometheus
```

Each service also needs (see `report-service`):

- `pom.xml`: `io.micrometer:micrometer-registry-prometheus` (runtime)
- `application.yml`: expose `prometheus` in `management.endpoints.web.exposure.include`
  and tag the metrics with `management.metrics.tags.application: ${spring.application.name}`

Eureka itself does not register, so it has its own job (`eureka-server`).

## Files

| File | Role |
|---|---|
| `docker/prometheus/prometheus.yml` | Scrape jobs (Eureka discovery) |
| `docker/grafana/provisioning/datasources/prometheus.yml` | Prometheus datasource (uid `prometheus`) |
| `docker/grafana/provisioning/dashboards/cityfix.yml` | Loads every JSON in `docker/grafana/dashboards` |
| `docker/grafana/dashboards/cityfix-overview.json` | The overview dashboard |

To add a dashboard: build it in Grafana, then *Share > Export > Save to file* into
`docker/grafana/dashboards/`. It is reloaded within 30 seconds.
