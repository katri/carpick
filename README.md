# CarPick

Micronaut contact form with car brand interests, session-scoped submissions, and Estonian/English UI.

More detail: [PROJECT_NOTES.md](PROJECT_NOTES.md) (architecture, data model, time estimate). Assignment wireframe vs implementation: [docs/ASSIGNMENT_MOCKUP.md](docs/ASSIGNMENT_MOCKUP.md). Business audit events: [docs/AUDIT_LOGGING.md](docs/AUDIT_LOGGING.md).

## Requirements

- **JDK 17+** and the Gradle wrapper (`gradlew` / `gradlew.bat`)
- **Docker** (recommended for running app + PostgreSQL)

On Windows behind corporate TLS, copy [`gradle-local.properties.example`](gradle-local.properties.example) to `gradle-local.properties` if Gradle cannot download dependencies.

## Run (Docker)

```powershell
.\gradlew.bat prepareDocker
docker compose up --build -d
```

Open http://localhost:8080. Flyway runs migrations on startup.

Stop: `docker compose down` (add `-v` to reset the database volume).

## Health

`GET /health` returns JSON application health (Micronaut management). **Anonymous** callers see only aggregate `status` (e.g. `UP`); JDBC details require **HTTP Basic** ops credentials (`CARPICK_OPS_USERNAME` / `CARPICK_OPS_PASSWORD`, role `ROLE_OPS`). The contact form and other routes stay public (`micronaut.security.intercept-url-map`).

```powershell
curl http://localhost:8080/health
curl -u "ops:<CARPICK_OPS_PASSWORD>" http://localhost:8080/health
```

See [docs/AUTHENTICATION.md](docs/AUTHENTICATION.md).

## Tests and code style

Format Java sources (Google Java Format via [Spotless](https://github.com/diffplug/spotless)):

```powershell
.\gradlew.bat spotlessApply
```

Run the full verification suite (format check, tests, JaCoCo **≥ 80%** branch and line coverage):

```powershell
.\gradlew.bat clean check
```

Report: `build/reports/jacoco/test/html/index.html`. Tests use in-memory H2; Docker is not required. One Playwright e2e test covers submit → edit-latest → reload; locally it uses installed Edge/Chrome (no browser download). CI runs `playwrightInstall` for bundled Chromium.

[`.github/workflows/ci.yml`](.github/workflows/ci.yml) runs `./gradlew check` on GitHub (Spotless, tests, JaCoCo; Gradle cache + retries only for transient dependency/Maven Central errors). Locally, use `clean check` for a full reset. Measured coverage: [docs/TEST_COVERAGE.md](docs/TEST_COVERAGE.md).

### Security on GitHub

Three complementary checks (no extra local setup):

1. **Dependabot** ([`dependabot.yml`](.github/dependabot.yml)) — GitHub emails/alerts when a library in `build.gradle` has a known CVE, and can open weekly update PRs for Gradle and Actions.
2. **Dependency Review** — On each PR, GitHub flags if the change **adds** a dependency with a high-severity advisory. Enable **Settings → Code security → Dependency graph** on GitHub first; after merge to `main`, CI submits the Gradle dependency list so the next PR can be compared.
3. **CodeQL** ([`codeql.yml`](.github/workflows/codeql.yml)) — Scans **your Java code** for issues (injection, unsafe crypto, auth mistakes); on push to `main`, PRs targeting `main`, and weekly (Monday 06:30 UTC).

## Run app on host (optional)

```powershell
docker compose up -d postgres
.\gradlew.bat run
```

JDBC defaults: `localhost:5432`, database `carpick`, user/password `carpick` (override with `CARPICK_DB_*`).

## Production profile

See [docs/PRODUCTION.md](docs/PRODUCTION.md). Local `docker-compose.yml` and default `application.properties` are for development only.

## Database

- Schema and catalog seeds: Flyway under `src/main/resources/db/migration/` ([migration README](src/main/resources/db/migration/README.md)).
- Full PostgreSQL export (structure, seeds, submission rows):

  ```powershell
  .\scripts\export-handover-dump.bat
  ```

  Output: `handover/database/carpick-handover.sql`. Export and restore: [docs/DATABASE_HANDOVER.md](docs/DATABASE_HANDOVER.md). Any **contact rows** in that file are **fictional sample data** for demos—not real people (see handover doc).

## Usage

1. Open `/`, fill all fields, choose car brands (nested list), save.
2. Same browser session: use **Edit latest** / save again to change data; validation runs on every save.
3. Language: drop-down (Estonian / English) sets `CARPICK_LANG` cookie.

## Privacy and logging (GDPR-oriented)

The contact form stores **personal data** (name, phone) in PostgreSQL. **Logs are not a second copy of that data:** audit events record only event type, timestamp, database `submissionId` where applicable, and validation **field names** (`errorFields`) — not names, phone numbers, session cookie values, or raw `session_id`. That reduces the risk that widely shared log files hold unnecessary personal data.

Details and event list: [docs/AUDIT_LOGGING.md](docs/AUDIT_LOGGING.md). CarPick is a teaching/demo app; a real production deployment would still need a lawful basis, retention policy, and data-subject rights processes beyond this repository.

**CSRF:** `POST /save` and `POST /edit-latest` require a session-bound `csrfToken` hidden field (HMAC tied to the session id). Invalid or missing tokens return **403** with a user-facing message.

## Troubleshooting

| Issue | Action |
|-------|--------|
| Port **8080** in use | Stop other `carpick` / `gradlew run` / Compose app service |
| Docker build: **JAR not found** | Run `.\gradlew.bat prepareDocker` first |
| **`gradlew` not executable** (Linux/macOS) | `chmod +x gradlew` |