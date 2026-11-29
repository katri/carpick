# Test coverage

## Run locally

```bat
.\gradlew.bat clean check
```

Same command as CI (see `.github/workflows/ci.yml`). H2 in-memory database; Docker not required.

**Playwright e2e (one test):** On local Windows/macOS, the test drives **installed Edge or Chrome** (`PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD=1`), so `playwrightInstall` is not run. Override with `CARPICK_E2E_BROWSER_CHANNEL` (e.g. `chrome`). On **CI** (`CI=true`), Gradle runs `playwrightInstall` to download bundled Chromium.

Run only the e2e test:

```bat
.\gradlew.bat test --tests "com.example.e2e.ContactFormHappyPathE2eTest"
```

In PowerShell, use the `.\` prefix: `.\gradlew.bat`, not bare `gradlew.bat`.

## Policy

| Metric | Minimum (enforced in `build.gradle`) |
|--------|--------------------------------------|
| Branch | 80% |
| Line   | 80% |

HTML report: `build/reports/jacoco/test/html/index.html`

## Classes in scope

JaCoCo counts `com.example` **main** bytecode after these excludes (`build.gradle`):

| Excluded | Reason |
|----------|--------|
| `Application*.class` | Bootstrap entrypoint |
| `*$[0-9]*.class` | Numbered synthetic / anonymous inners (`$1`, `$12`, …) |
| `*$$*.class` | Lambda holder classes |
| `*$Definition*`, `*$Intercepted*`, `*$Introspection*` | Micronaut framework-generated |

**Named** nested types (e.g. `ContactSubmissionRepository$SubmissionHeader`) stay in scope so coverage totals reflect real application logic.

## Verified (example)

After a successful `clean check`, JaCoCo totals for the filtered project classes (see `build.gradle`) were:

| Metric | Measured | Passes ≥ 80%? |
|--------|----------|----------------|
| Line   | **95%** (27 missed / 528 lines) | Yes |
| Branch | **86%** (28 missed / 202 branches) | Yes |

Recorded: 2026-11-29 (broad `**/$*` inner-class exclude tightened — re-run `clean check` and refresh this table).