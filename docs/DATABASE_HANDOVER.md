# Database handover

## Flyway (schema + catalog)

| Migration | Purpose |
|-----------|---------|
| `V1__schema.sql` | Tables (`car_brand`, `car_brand_translation`, `contact_submission`, `contact_interest`) |
| `V2__seed_car_brands.sql` | Car brand tree, Estonian (`et`) names |
| `V3__contact_submission_allow_many_per_session.sql` | Allow many submissions per browser session |
| `V4__seed_car_brands_en.sql` | English (`en`) catalog names |

On a **new** database, starting the app runs Flyway and creates schema + reference data. **No contact submissions** are in migrations — those come from the form or from restoring a dump.

## Dump file

`handover/database/carpick-handover.sql` is a **PostgreSQL plain-SQL snapshot** of database `carpick`, including:

- Schema and Flyway history (as of export time)
- Car catalog (same as after V1–V4)
- `contact_submission` / `contact_interest` rows present in the database at export time

Use PostgreSQL **16** (same major version as `docker-compose.yml`) when restoring.

---

## Create or refresh the dump

Compose Postgres must be running and contain the data you want in the file.

**Windows:**

```powershell
.\scripts\export-handover-dump.bat
```

**Linux / macOS:**

```bash
./scripts/export-handover-dump.sh
```

Output: `handover/database/carpick-handover.sql`

---

## Restore

### Option A — reset volume and restore dump

```powershell
docker compose down -v
docker compose up -d postgres
```

**Windows:**

```powershell
Get-Content handover\database\carpick-handover.sql | docker compose exec -T postgres psql -U carpick -d carpick
```

**Linux / macOS:**

```bash
docker compose exec -T postgres psql -U carpick -d carpick < handover/database/carpick-handover.sql
```

```powershell
docker compose up -d app
```

### Option B — migrations only (empty submissions)

```powershell
docker compose down -v
docker compose up -d
```

Flyway applies V1–V4 on startup; catalog exists, submissions stay empty until the form is used.

---

## After a new Flyway migration (V5+)

1. Deploy the app so Flyway runs.
2. Do not edit old migration files.
3. Re-run the export script if the snapshot should include new schema or data.

---

## Check submissions after restore

```powershell
docker compose exec postgres psql -U carpick -d carpick -c "SELECT id, session_id, full_name, phone FROM contact_submission ORDER BY id;"
```