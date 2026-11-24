# Database migrations

| File | Purpose |
|------|---------|
| `V1__schema.sql` | Tables (catalog + submissions) |
| `V2__seed_car_brands.sql` | Brand tree and Estonian (`et`) labels |

## Layout

| Area | Tables | Grows via |
|------|--------|-----------|
| Catalog | `car_brand`, `car_brand_translation` | New Flyway seed for tree nodes or locales |
| Submissions | `contact_submission`, `contact_interest` | Runtime saves from the form |

- **`car_brand.code`** — stable key; **`car_brand_translation`** — display name per `locale`.
- Tree depth and sort order are handled in the application, not stored on `car_brand`.
- New locale: `V3__…` with `INSERT INTO car_brand_translation (…, locale) VALUES (…, 'en')`.