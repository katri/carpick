# CarPick — project notes

Architecture, data model, time estimate, and notes on the task. See also [README.md](README.md).

---

## Architecture and framework choices

| Choice | Role | Why |
|--------|------|-----|
| **Micronaut 4** | HTTP, DI, tests | Small deployable JAR, fast startup, compile-time DI |
| **PostgreSQL** | Runtime database | Relational catalog + submissions; supports full SQL dumps |
| **Flyway** | Schema and seeds | Versioned migrations; same scripts for Postgres and H2 tests |
| **Thymeleaf** | HTML UI | Server-side form, validation errors, `messages_*.properties` i18n |
| **JDBC** | Persistence | Clear SQL; no JPA for this scope |
| **Micronaut Security** | Ops HTTP Basic | Detailed `/health` only; public UI anonymous |

Also: HikariCP, signed session cookie (HMAC-SHA256), Bootstrap 5 (responsive), JaCoCo on `gradlew check` (≥ 80%).

---

## Data model

**Catalog** (reference) vs **submissions** (form saves).

```
car_brand ──< car_brand_translation (per locale)
     │
contact_submission ──< contact_interest >── car_brand
```

| Table | Purpose |
|-------|---------|
| `car_brand` | Tree: `parent_id`, stable `code`; order in `CarBrandService` |
| `car_brand_translation` | Display name per `locale` (`et`, `en`) |
| `contact_submission` | Contact fields + `session_id`; many rows per session (V3) |
| `contact_interest` | Selected brands per submission |

Brand labels: `COALESCE(user locale, fallback locale, code)` — see [db/migration/README.md](src/main/resources/db/migration/README.md).

---

## Session and editing

1. Signed **`CARPICK_SESSION`** cookie → `session_id` on save.
2. Updates require matching `session_id` + `submissionId` (tests cover cross-session denial).
3. **Save** without `submissionId` → insert; with id → update. **Edit latest** loads last row for the session.
4. Successful save → redirect + flash message (`CARPICK_FLASH`).

UI language: **`CARPICK_LANG`** cookie (`et` / `en`), separate from session.

---

## Development time

| | |
|--|--|
| **Estimate** (before start) | ~3 working days |
| **Actual coding** | ~25–26 hours |

On plan; no meaningful overrun. Commits span ~5 calendar days because work was done in **free time between day-job tasks**; timestamps are commit times, not hours per day.

---

## Known limitations

- Contact form: session cookie only (no end-user login). Ops: HTTP Basic for detailed `/health` only.
- CSRF: HMAC token per session on `POST /save` and `POST /edit-latest` (`CsrfTokens`, hidden `csrfToken` field).
- Catalog changes via Flyway, not admin UI.
- UI and seeded catalog: **Estonian + English** only.

---

## Assignment mockup vs implementation

See [docs/ASSIGNMENT_MOCKUP.md](docs/ASSIGNMENT_MOCKUP.md) for a submission-oriented comparison with the exercise’s sample `index.html` wireframe.

---

## Feedback on the task

Good end-to-end practice: hierarchy in SQL, validation, session edits, and extras (i18n, Docker, coverage) resemble real delivery work. Main difficulty: Thymeleaf + Micronaut views details (e.g. valid `th:with` syntax) and keeping ≥80% coverage without faking JDBC tests.

---

## Scope

| Area | Implementation |
|------|----------------|
| Contact form UI | `views/home.html`, Bootstrap, responsive layout |
| Brands in DB, nested A–Z | Flyway V2/V4, `CarBrandService.listNestedBrands` |
| Save: validate all fields | `ContactFormValidator`, re-render errors |
| Save to DB | `ContactSubmissionRepository` |
| Edit in same session | `session_id`, edit-latest, update by id |
| Full DB export | `handover/database/carpick-handover.sql` |
| Tests ≥80% | `gradlew check` + JaCoCo |
| i18n, RWD, signed session | et/en UI, Bootstrap, HMAC session cookie |