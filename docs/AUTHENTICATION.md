# Authentication (ops HTTP Basic)

CarPick does **not** use login accounts for the public contact form. Sessions are anonymous visitors identified by a signed `CARPICK_SESSION` cookie.

**Micronaut Security** is enabled for **operators only**: HTTP Basic auth validates against `carpick.ops.username` / `carpick.ops.password` (environment: `CARPICK_OPS_USERNAME`, `CARPICK_OPS_PASSWORD`). Successful authentication assigns `ROLE_OPS`.

## What it protects

| Area | Anonymous | Authenticated ops |
|------|-----------|-------------------|
| Contact form, locale, static assets | Allowed | Allowed (same as public) |
| `GET /health` aggregate `status` | Allowed | Allowed |
| `GET /health` JDBC / subsystem details | Hidden | Visible |

Configuration:

- `micronaut.security.intercept-url-map` — `/**` → `isAnonymous()` so the UI stays public.
- `endpoints.health.details-visible=AUTHENTICATED` — details only when a `Principal` is present after Basic auth.

**Invalid or wrong Basic credentials** (e.g. bad `GET /health` auth): Micronaut Security may respond with **401 Unauthorized**, or the request may be treated as **anonymous**. In both cases the caller must **not** receive JDBC or other protected health details—only aggregate `status` when the endpoint allows anonymous access. See `HealthEndpointTest.healthInvalidOpsBasicAuthDoesNotExposeJdbcDetails`.

## Implementation

- `com.example.security.OpsAuthenticationProvider` — constant-time credential check, no user database.
- Login endpoint disabled (`micronaut.security.endpoints.login.enabled=false`).

## Local / Docker

Defaults in `application.properties` are for development only. Override via environment before exposing the app to a network.

## Production

`application-prod.properties` requires `CARPICK_OPS_USERNAME` and `CARPICK_OPS_PASSWORD` with no fallback defaults. Store them in your secret manager; rotate with a controlled restart (same as session secret rotation).