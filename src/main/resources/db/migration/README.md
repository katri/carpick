# Database migrations

| File | Purpose |
|------|---------|
| `V1__schema.sql` | Tables (catalog + submissions) |
| `V2__seed_car_brands.sql` | Brand tree and Estonian (`et`) labels |
| `V3__contact_submission_allow_many_per_session.sql` | Drop one-row-per-session unique on `contact_submission` |

## Layout

| Area | Tables | Grows via |
|------|--------|-----------|
| Catalog | `car_brand`, `car_brand_translation` | New Flyway seed for tree nodes or locales |
| Submissions | `contact_submission`, `contact_interest` | Runtime saves from the form |

- **`car_brand.code`** — stable key; **`car_brand_translation`** — display name per `locale` (at most one row per brand: `PRIMARY KEY (car_brand_id, locale)` in `V1__schema.sql`).
- **`contact_interest`** — one row per brand per submission (`PRIMARY KEY (contact_submission_id, car_brand_id)` in `V1__schema.sql`).
- Tree depth and sort order are handled in the application, not stored on `car_brand`.
- New locale: `V3__…` with `INSERT INTO car_brand_translation (…, locale) VALUES (…, 'en')`. For an English UI with Estonian backup, use `carpick.catalog.locale=en` and `carpick.catalog.fallback-locale=et`.

## Display names (application)

`CarBrandRepository` resolves the label as:

`COALESCE(translation for carpick.catalog.locale, translation for carpick.catalog.fallback-locale, code)`

Defaults: `locale=et`, `fallback-locale=en` (override in `application.properties` if needed). With only Estonian seed data, labels still come from `et`; English rows apply when added via Flyway. If both locales are missing, `code` is shown.

All rows in `car_brand` appear in the catalog; validation uses the same id set (`findAllIds`).