# Test coverage handover

## Run tests and enforce thresholds

```bash
./gradlew clean check
```

Windows:

```bat
.\gradlew.bat clean check
```

`check` runs the full unit/integration test suite and **JaCoCo coverage verification**.

## Minimum coverage (enforced in `build.gradle`)

| Metric | Threshold |
|--------|-----------|
| **Branch** | 80% |
| **Line**   | 80% |

Reported classes exclude Micronaut-generated `$…` types and `Application`.

## HTML report (for reviewers)

After `check` or `test`:

```
build/reports/jacoco/test/html/index.html
```

Open that file in a browser. Summary packages:

- `com.example.web` — validation, session cookies, controllers
- `com.example.repo` — JDBC repositories and error wrapping
- `com.example.service` — domain services

XML (CI): `build/reports/jacoco/test/jacocoTestReport.xml`

## Scope

Tests use in-memory H2 (PostgreSQL mode). Docker is **not** required for `check`.