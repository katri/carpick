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

## Verified (example)

After a successful `clean check`, JaCoCo totals for the filtered project classes (see `build.gradle`) were:

| Metric | Measured | Passes ≥ 80%? |
|--------|----------|----------------|
| Line   | **95%** (27 missed / 528 lines) | Yes |
| Branch | **86%** (28 missed / 202 branches) | Yes |

Recorded: 2026-11-29. Re-run `clean check` before handover and update this table if numbers change.