# Database handover

## Flyway provides (source of truth for schema + catalog)

| Migration | Purpose |
|-----------|---------|
| `V1__schema.sql` | Tables (`car_brand`, `car_brand_translation`, `contact_submission`, `contact_interest`) |
| `V2__seed_car_brands.sql` | Car brand tree, Estonian (`et`) names |
| `V3__contact_submission_allow_many_per_session.sql` | Allow many submissions per browser session |
| `V4__seed_car_brands_en.sql` | English (`en`) catalog names |

On a **new** database, starting the app runs Flyway and creates schema + reference data. **No contact submissions** are in migrations — those come from the form or from restoring a dump.

## Handover dump contains

`handover/database/carpick-handover.sql` is a **PostgreSQL plain-SQL snapshot** of database `carpick`, including:

- Schema and Flyway history (as of export time)
- Car catalog (same as after V1–V4)
- **Sample `contact_submission` / `contact_interest` rows** (synthetic demo data for reviewers)

Timestamps in the dump are stored as the app writes them (UTC wall time in `TIMESTAMP` columns).

**PostgreSQL version:** use the same major version as in `docker-compose.yml` (16) for restore.

---

## Create or refresh the dump (after you have the data you want)

Ensure Compose Postgres is running and contains the rows you want to ship.

**Windows (recommended — works without PowerShell script signing):**

```powershell
.\scripts\export-handover-dump.bat
```

**Windows (PowerShell)** — if execution policy blocks `.ps1`, either use the `.bat` above or:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\export-handover-dump.ps1
```

**Linux / macOS:**

```bash
./scripts/export-handover-dump.sh
```

Output: `handover/database/carpick-handover.sql`

---

## Restore the dump (empty or reset database)

### Option A — wipe Compose volume and restore

```powershell
docker compose down -v
docker compose up -d postgres
```

Wait until Postgres is healthy, then:

**Windows:**

```powershell
Get-Content handover\database\carpick-handover.sql | docker compose exec -T postgres psql -U carpick -d carpick
```

**Linux / macOS:**

```bash
docker compose exec -T postgres psql -U carpick -d carpick < handover/database/carpick-handover.sql
```

Start the app when ready:

```powershell
docker compose up -d app
```

### Option B — new empty DB, migrations only (no demo submissions)

```powershell
docker compose down -v
docker compose up -d
```

Flyway applies V1–V4 on app startup; catalog exists, submissions table is empty until someone uses the form.

---

## After a new Flyway migration (V5+)

1. Deploy the app so Flyway runs on each environment.
2. Do **not** edit old migration files.
3. Regenerate the handover dump only if the assignment needs an updated snapshot that includes V5+ schema/data.

---

## Verify submissions after restore

```powershell
docker compose exec postgres psql -U carpick -d carpick -c "SELECT id, session_id, full_name, phone FROM contact_submission ORDER BY id;"
```