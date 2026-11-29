# Assignment mockup vs CarPick implementation

This note is for submission and review. It compares the exercise’s sample **`index.html`** wireframe (static HTML sketch) with what CarPick actually ships.

The mockup describes **what** to collect; CarPick replaces invalid markup and missing server behaviour with a complete Micronaut application.

---

## What the assignment `index.html` contained

Estonian copy and fields aligned with the task:

- Introduction text
- Full name, phone
- Multi-select **Automargid** (brands) with visually indented options (Mercedes-Benz, BMW, Audi, Citroën, Muu, …)
- “Kehtiv juhiluba?” and **Salvesta**

It is not a runnable application: no backend, validation, persistence, or i18n.

---

## Mockup issues and how CarPick addresses them

### Markup and form behaviour

| Issue in mockup | CarPick |
|-----------------|--------|
| Minimal/invalid HTML (no `<!DOCTYPE>`, no proper `<head>` / `<body>`) | Valid HTML5 Thymeleaf view: `src/main/resources/views/home.html` |
| `</br>` line breaks instead of structure | Bootstrap layout (`container`, spacing utilities) |
| No `<form>`, no `method` / `action` | `POST /save`, `POST /edit-latest` |
| Inputs without `name` attributes | Named fields bound to `ContactForm` |
| Salvesta not wired to a server | Controller + service + JDBC repository |
| No charset / viewport | `UTF-8`, viewport meta, responsive CSS (Bootstrap 5) |

### Data and UX

| Issue in mockup | CarPick |
|-----------------|--------|
| Flat `<option>` list; hierarchy faked with `&nbsp;` | Tree in PostgreSQL (`car_brand.parent_id`); nested display via `CarBrandService.listNestedBrands()` |
| Option text only, no stable IDs | Options use database `brand.id` values |
| Hard-coded brand list in HTML | Flyway migrations + seeds; labels via `car_brand_translation` |
| Single checkbox for driving licence (ambiguous if unchecked) | Required **Yes / No** radio group + validation |
| No field validation | `ContactFormValidator` (required fields, phone format, known brands, duplicates, name length, submission id) |
| No database | `contact_submission`, `contact_interest`, full handover SQL under `handover/database/` |
| Estonian only in sketch | Estonian + English (`messages.properties`, `messages_en.properties`, locale cookie) |

### Security and operations (beyond the sketch)

The mockup implies none of the following; they are implemented for a production-minded hand-in:

| Topic | CarPick |
|-------|---------|
| CSRF on form POSTs | Session-bound `csrfToken` (`CsrfTokens`, hidden field, tests) |
| Session integrity | HMAC-signed `CARPICK_SESSION` cookie |
| Health endpoint | Anonymous aggregate status; JDBC details only with ops HTTP Basic auth — see [AUTHENTICATION.md](AUTHENTICATION.md) |
| Audit trail (no PII in logs) | [AUDIT_LOGGING.md](AUDIT_LOGGING.md) |
| Production config | [PRODUCTION.md](PRODUCTION.md) |

---

## Features required by the task but not shown in the mockup

These are in scope of the written assignment / `PROJECT_NOTES.md`, not in the static HTML:

- **Save** creates a row; **update** by submission id within the same session
- **Edit latest** loads the most recent submission for the current session
- **Cancel** clears in-progress input (client-side enablement + navigation)
- Success flash after save; validation errors re-rendered on the same page
- Tests and JaCoCo **≥ 80%** line and branch on `gradlew check` — see [TEST_COVERAGE.md](TEST_COVERAGE.md)
- Docker Compose stack (app + PostgreSQL)

---

## Responsive design (RWD)

The mockup has no styling. CarPick uses **Bootstrap 5**, viewport meta, and a narrow centered column suited to phones and desktops. Multi-select help text mentions mobile (long-press) vs desktop (Ctrl). Details: [PROJECT_NOTES.md](../PROJECT_NOTES.md) (scope table: responsive layout, RWD).

---

## Where to verify

| Concern | Location |
|---------|----------|
| UI | `src/main/resources/views/home.html`, `public/css/carpick.css` |
| HTTP API | `HomeController`, `LocaleController` |
| Validation | `ContactFormValidator` |
| Persistence | `ContactSubmissionRepository`, Flyway under `src/main/resources/db/migration/` |
| Integration tests | `HomeControllerTest`, repository and service tests |

---

## One-sentence summary

The assignment **`index.html`** is a **content sketch** with invalid HTML and no server; **CarPick** implements the same business fields correctly with database-backed brands, validation, session-scoped save/edit, i18n, responsive UI, tests, and documented security and operations extras.