# Test coverage

## Run locally

```bat
.\gradlew.bat clean check
```

Same command as CI (see `.github/workflows/ci.yml`). H2 in-memory database; Docker not required.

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