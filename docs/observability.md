# Observability (Epic 5)

This project uses Spring Boot Actuator and Micrometer Prometheus for health checks and metrics.

## Endpoints

- Health: GET /actuator/health (always enabled; liveness/readiness via `management.endpoint.health.probes.enabled=true`)
- Info: GET /actuator/info
- Prometheus metrics: GET /actuator/prometheus

## Profiles and exposure

- Dev (`application-dev.properties`)
  - `management.endpoints.web.exposure.include=health,info,prometheus`
  - `management.prometheus.metrics.export.enabled=true`
  - Security allows `/actuator/health`, `/actuator/info`, and `/actuator/prometheus`.
- Prod (`application-prod.properties`)
  - `management.endpoints.web.exposure.include=health,info`
  - `management.prometheus.metrics.export.enabled=false`
  - Security allows only `/actuator/health` and `/actuator/info`.

To temporarily enable Prometheus in prod (edge should restrict access):

```
management.endpoints.web.exposure.include=health,info,prometheus
management.prometheus.metrics.export.enabled=true
```

## Grafana/Prometheus

Point Prometheus at the app (dev) using `http://localhost:8080/actuator/prometheus`.

Docker compose (optional):

- `docker-compose.observability.yml` spins up Prometheus and Grafana.
- Configure Prometheus scrape in `prometheus.yml` (already points to localhost:8080 by default).

Quick start:

```
# Start app (dev profile)
./gradlew bootRun

# In another terminal, start observability stack
docker compose -f docker-compose.observability.yml up -d
```

Grafana will be accessible on http://localhost:3000 and Prometheus on http://localhost:9090.

## Notes

- Keep `/actuator/prometheus` off in prod by default and rely on the edge (ingress) for auth/IP allowlisting when temporarily enabled.
- Health probes are enabled to integrate with container orchestrators.

## CORS quick reference (prod)

In the prod profile, CORS is controlled by `app.cors.allowed-origins` (comma-separated). Example for local testing:

```
app.cors.allowed-origins=http://example.com
```

- Allowed origin: requests include `Origin: http://example.com` and the server reflects `Access-Control-Allow-Origin: http://example.com`.
- Disallowed origin: preflight `OPTIONS` with `Origin: http://not-allowed.com` and `Access-Control-Request-Method: GET` receives `403` with no ACAO header.

See tests: `CorsProdIT` validates both allowed and blocked cases.
