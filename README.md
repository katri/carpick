# CarPick

Micronaut contact form with car brand interests, session-scoped submissions, and Estonian/English UI.

## Requirements

- Java 17
- Gradle (wrapper included)
- PostgreSQL for local runs (Docker Compose below)

## Local development

The app uses PostgreSQL. Start the database, then run the app.

```powershell
docker compose up -d
.\gradlew.bat run
```

Open http://localhost:8080. Flyway applies migrations in `src/main/resources/db/migration` on startup.

```powershell
.\gradlew.bat check
```

`check` does **not** need Docker: tests use in-memory H2 in PostgreSQL compatibility mode only inside the test JVM.

### Database connection defaults

These match `docker-compose.yml`:

| Variable | Default |
|----------|---------|
| `CARPICK_DB_HOST` | `localhost` |
| `CARPICK_DB_PORT` | `5432` |
| `CARPICK_DB_NAME` | `carpick` |
| `CARPICK_DB_USER` | `carpick` |
| `CARPICK_DB_PASSWORD` | `carpick` |

Override for a remote or managed Postgres instance.

Flyway needs `flyway-database-postgresql` on the runtime classpath (included in `build.gradle`).

## Production profile

Enable secure cookies over HTTPS:

```powershell
$env:MICRONAUT_ENVIRONMENTS = "prod"
.\gradlew.bat run
```

`application-prod.properties` sets `carpick.cookies.secure=true`. Database settings still come from the same `CARPICK_DB_*` variables unless you override them in prod config or secrets.

### Migrations

See `src/main/resources/db/migration/README.md` for catalog vs submission tables and locale seed data.

## Configuration summary

| Context | Database | `carpick.cookies.secure` |
|---------|----------|---------------------------|
| default (local HTTP) | PostgreSQL | `false` |
| `prod` | PostgreSQL | `true` |
| tests | in-memory H2 (PostgreSQL mode) | `false` |

## Stop Postgres

```powershell
docker compose down
```

Use `docker compose down -v` to delete the Docker volume and wipe local data.