# Test coverage

```bat
.\gradlew.bat clean check
```

| Metric | Minimum |
|--------|---------|
| Branch | 80% |
| Line   | 80% |

HTML report: `build/reports/jacoco/test/html/index.html`

Tests use in-memory H2; Docker is not required.