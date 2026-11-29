# Production configuration and security

CarPick’s default `application.properties` and `docker-compose.yml` values are for **local development only**. Do not use Compose credentials or the bundled dev session secret in a real deployment.

## Environment variables (production)

With `MICRONAUT_ENVIRONMENTS=prod`, the app expects **explicit** configuration (see `application-prod.properties`). There are no JDBC or session-secret fallbacks in that profile.

| Variable | Purpose |
|----------|---------|
| `CARPICK_DB_HOST` | PostgreSQL host |
| `CARPICK_DB_PORT` | PostgreSQL port (e.g. `5432`) |
| `CARPICK_DB_NAME` | Database name |
| `CARPICK_DB_USER` | Database user |
| `CARPICK_DB_PASSWORD` | Database password |
| `CARPICK_SESSION_SECRET` | HMAC key for signed `CARPICK_SESSION` cookies (≥ 32 UTF-8 bytes) |
| `CARPICK_OPS_USERNAME` | HTTP Basic user for operators (detailed `/health`) |
| `CARPICK_OPS_PASSWORD` | HTTP Basic password for operators (use a strong secret) |

Expose these via your platform’s secret store (Kubernetes secrets, cloud parameter store, etc.), not committed files.

## Session signing secret

**Generate** a new secret per environment (example):

```bash
openssl rand -hex 32
```

Set `CARPICK_SESSION_SECRET` to that value before starting the app. The default dev string in `application.properties` is not used when the `prod` profile is active.

**Rotation:** deploy a new secret and restart app instances. Existing session cookies were signed with the old key, so users receive a new session on the next request (cookies fail HMAC validation and are replaced). Plan a brief overlap only if you run multiple app versions with different secrets during rollout.

## Docker Compose (local)

`docker-compose.yml` sets known Postgres and session values so the stack runs with zero setup. That file is **not** a production manifest. For production, use separate infrastructure, strong credentials, `MICRONAUT_ENVIRONMENTS=prod`, and TLS in front of the app (`carpick.cookies.secure=true`).

## Health endpoint

`GET /health` stays reachable for load balancers and orchestration probes (`endpoints.health.sensitive=false`) but **does not** expose JDBC or other subsystem details to anonymous callers (`endpoints.health.details-visible=AUTHENTICATED`). Operators use HTTP Basic with `CARPICK_OPS_USERNAME` / `CARPICK_OPS_PASSWORD` to read detailed health JSON. See [AUTHENTICATION.md](AUTHENTICATION.md).

## Logging and personal data

Application code does not log contact form fields, phone numbers, or cookie values. Keep root log level at **INFO** in production unless troubleshooting; avoid enabling verbose HTTP or JDBC logging that might echo request bodies or connection strings. Do not log environment variables that hold secrets.

Default logging is configured in `src/main/resources/logback.xml`.

## Related

- [README.md](../README.md) — run modes and configuration summary  
- Session cookies: `SessionCookies` (signed id + sliding idle expiry via `carpick.session.max-inactive-seconds`)