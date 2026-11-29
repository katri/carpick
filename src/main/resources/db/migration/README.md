# Database migrations

| File | Purpose |
|------|---------|
| `V1__schema.sql` | Tables (catalog + submissions) |
| `V2__seed_car_brands.sql` | Brand tree and Estonian (`et`) labels |
| `V3__contact_submission_allow_many_per_session.sql` | Drop one-row-per-session unique on `contact_submission` |
| `V4__seed_car_brands_en.sql` | English (`en`) catalog labels |

## Layout

| Area | Tables | Grows via |
|------|--------|-----------|
| Catalog | `car_brand`, `car_brand_translation` | New Flyway seed for tree nodes or locales |
| Submissions | `contact_submission`, `contact_interest` | Runtime saves from the form |

- **`car_brand.code`** — stable key; **`car_brand_translation`** — display name per `locale` (at most one row per brand: `PRIMARY KEY (car_brand_id, locale)` in `V1__schema.sql`).
- **`contact_interest`** — one row per brand per submission (`PRIMARY KEY (contact_submission_id, car_brand_id)` in `V1__schema.sql`).
- Tree depth and sort order are handled in the application, not stored on `car_brand`.
- New locale: a Flyway seed with `INSERT INTO car_brand_translation (…, locale) VALUES (…, 'xx')`.

## Display names (application)

The UI language cookie (`CARPICK_LANG`, default `et`) selects the catalog locale. `CarBrandRepository` resolves the label as:

`COALESCE(translation for user locale, translation for carpick.catalog.fallback-locale, code)`

Fallback defaults to `en` (`carpick.catalog.fallback-locale`). UI strings live in `messages_et.properties` / `messages.properties` (Estonian) and `messages_en.properties`. Thymeleaf locale is resolved by `CarpickLocaleResolver` from the `CARPICK_LANG` cookie (`et` / `en`).

All rows in `car_brand` appear in the catalog; validation uses the same id set (`findAllIds`).

## Handover snapshot (schema + demo submissions)

Migrations do **not** include test contact rows. For a full PostgreSQL export (catalog + sample submissions), see [docs/DATABASE_HANDOVER.md](../../../../../docs/DATABASE_HANDOVER.md) and run `scripts/export-handover-dump.bat` (Windows) or `scripts/export-handover-dump.sh` (Linux/macOS).