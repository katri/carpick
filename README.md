# CarPick

Micronaut contact form with car brand interests, session-scoped submissions, and Estonian/English UI.

## Requirements

- Docker (Compose) for the recommended full stack
- **JDK 17+** and the Gradle wrapper (`gradlew` / `gradlew.bat`) for tests and optional host-side `run`

Optional: copy [`gradle-local.properties.example`](gradle-local.properties.example) to `gradle-local.properties` (gitignored) for a machine-specific JDK path or **Windows corporate TLS** (`Windows-ROOT`). The Gradle wrapper loads that file before startup; shared `gradle.properties` stays portable for Linux, macOS, and CI.

## Run everything in Docker (recommended)

Build the JAR on the host, then the image only copies it (avoids TLS and Gradle cache issues inside Docker).

**Windows (PowerShell):**

```powershell
.\gradlew.bat prepareDocker
docker compose up --build -d
```

**Linux / macOS:**

```bash
./gradlew prepareDocker
docker compose up --build -d
```

Open http://localhost:8080. Flyway migrates on startup.

Detached mode: `docker compose up --build -d` then `docker compose logs -f app`.

Stop: `docker compose down`

Use `docker compose down -v` to remove the database volume.

Inside Compose, the app uses `CARPICK_DB_HOST=postgres` (the service name). JDBC defaults for a host-run app still use `localhost` (see below).

## Tests (host)

Does **not** need Docker: tests use in-memory H2 in PostgreSQL compatibility mode.

```bash
./gradlew clean check
```

(Windows: `.\gradlew.bat clean check`.)

**Coverage:** `check` enforces **≥ 80% branch and line** coverage (JaCoCo). Open the HTML report after a successful run:

`build/reports/jacoco/test/html/index.html`

See [docs/TEST_COVERAGE.md](docs/TEST_COVERAGE.md) for handover details.

## Troubleshooting

**Port 8080 already in use** — Stop `gradlew run`, an IDE run, or an existing `carpick` app container. Only one process can bind `:8080`.

**Two Postgres containers** (`db` and `postgres`) — Old compose project left running. Stop extras:

```powershell
docker compose down
docker ps -a
```

Remove old stacks or rename services so only one Postgres publishes `5432`.

**Docker build: JAR not found** — Run `prepareDocker` on the host (`./gradlew prepareDocker` or `.\gradlew.bat prepareDocker`) before `docker compose build`.

**`./gradlew`: Permission denied (Linux/macOS)** — Run `chmod +x gradlew` once, or ensure the wrapper was checked out with the executable bit (the repo sets this in Git).

**Gradle HTTPS / certificate errors on Windows** — Copy `gradle-local.properties.example` to `gradle-local.properties` and uncomment `systemProp.javax.net.ssl.trustStoreType=Windows-ROOT`.

## Optional: app on host, Postgres in Docker

Useful for IDE debugging with the same database:

```bash
docker compose up -d postgres
./gradlew run
```

(Windows: `.\gradlew.bat run`.)

| Variable | Default (host → published port) |
|----------|----------------------------------|
| `CARPICK_DB_HOST` | `localhost` |
| `CARPICK_DB_PORT` | `5432` |
| `CARPICK_DB_NAME` | `carpick` |
| `CARPICK_DB_USER` | `carpick` |
| `CARPICK_DB_PASSWORD` | `carpick` |

## Production profile

`docker-compose.yml` and JDBC defaults in `application.properties` are **local development only**. Production must set `MICRONAUT_ENVIRONMENTS=prod`, terminate TLS at the proxy, and provide database credentials plus `CARPICK_SESSION_SECRET` (no dev fallbacks in `application-prod.properties`).

See [docs/PRODUCTION.md](docs/PRODUCTION.md) for required variables, secret generation, rotation, and logging guidance.

Example (host run behind HTTPS, with Postgres already configured):

```powershell
$env:MICRONAUT_ENVIRONMENTS = "prod"
$env:CARPICK_SESSION_SECRET = "<generated-secret>"
$env:CARPICK_DB_HOST = "localhost"
$env:CARPICK_DB_PORT = "5432"
$env:CARPICK_DB_NAME = "carpick"
$env:CARPICK_DB_USER = "carpick"
$env:CARPICK_DB_PASSWORD = "<strong-password>"
.\gradlew.bat run
```

Generate a session secret: `openssl rand -hex 32` (details in [docs/PRODUCTION.md](docs/PRODUCTION.md)).

### Migrations

See `src/main/resources/db/migration/README.md`.

### Database handover dump (schema + sample submissions)

After you have the demo rows you want in Docker Postgres:

```powershell
.\scripts\export-handover-dump.bat
```

Produces `handover/database/carpick-handover.sql`. Restore and migration vs dump explained in [docs/DATABASE_HANDOVER.md](docs/DATABASE_HANDOVER.md).

## Configuration summary

| How you run | Database host | `carpick.cookies.secure` (default) |
|-------------|---------------|-------------------------------------|
| `docker compose up` (app service) | `postgres` | `false` (HTTP to container) |
| `gradlew run` + Compose Postgres | `localhost` | `false` |
| `prod` profile | **required** env (no defaults) | `true` |
| tests | in-memory H2 | `false` |