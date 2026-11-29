# CarPick

Micronaut contact form with car brand interests, session-scoped submissions, and Estonian/English UI.

## Requirements

- Docker (Compose) for the recommended full stack
- Java 17 + Gradle (wrapper) for tests and optional host-side `run`

## Run everything in Docker (recommended)

Build the JAR on the host, then the image only copies it (avoids TLS and Gradle cache issues inside Docker).

```powershell
.\gradlew.bat prepareDocker
docker compose up --build -d
```

Open http://localhost:8080. Flyway migrates on startup.

Detached mode:

```powershell
docker compose up --build -d
docker compose logs -f app
```

Stop:

```powershell
docker compose down
```

Use `docker compose down -v` to remove the database volume.

Inside Compose, the app uses `CARPICK_DB_HOST=postgres` (the service name). JDBC defaults for a host-run app still use `localhost` (see below).

## Tests (host)

```powershell
.\gradlew.bat check
```

Does **not** need Docker: tests use in-memory H2 in PostgreSQL compatibility mode.

## Troubleshooting

**Port 8080 already in use** — Stop `gradlew run`, an IDE run, or an existing `carpick` app container. Only one process can bind `:8080`.

**Two Postgres containers** (`db` and `postgres`) — Old compose project left running. Stop extras:

```powershell
docker compose down
docker ps -a
```

Remove old stacks or rename services so only one Postgres publishes `5432`.

**Docker build: JAR not found** — Run `.\gradlew.bat prepareDocker` before `docker compose build`.

## Optional: app on host, Postgres in Docker

Useful for IDE debugging with the same database:

```powershell
docker compose up -d postgres
.\gradlew.bat run
```

| Variable | Default (host → published port) |
|----------|----------------------------------|
| `CARPICK_DB_HOST` | `localhost` |
| `CARPICK_DB_PORT` | `5432` |
| `CARPICK_DB_NAME` | `carpick` |
| `CARPICK_DB_USER` | `carpick` |
| `CARPICK_DB_PASSWORD` | `carpick` |

## Production profile

Behind HTTPS, enable secure cookies:

```powershell
$env:MICRONAUT_ENVIRONMENTS = "prod"
.\gradlew.bat run
```

For a container deployment, set `MICRONAUT_ENVIRONMENTS=prod` in the app service environment and terminate TLS at the proxy.

`application-prod.properties` only sets `carpick.cookies.secure=true`.

### Migrations

See `src/main/resources/db/migration/README.md`.

## Configuration summary

| How you run | Database host | `carpick.cookies.secure` (default) |
|-------------|---------------|-------------------------------------|
| `docker compose up` (app service) | `postgres` | `false` (HTTP to container) |
| `gradlew run` + Compose Postgres | `localhost` | `false` |
| `prod` profile | (env) | `true` |
| tests | in-memory H2 | `false` |