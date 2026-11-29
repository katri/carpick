@echo off
setlocal EnableExtensions
cd /d "%~dp0.."

if not exist "handover\database" mkdir "handover\database"

echo Exporting database to handover\database\carpick-handover.sql ...
docker compose exec -T postgres pg_dump -U carpick -d carpick --no-owner --no-acl > handover\database\carpick-handover.sql
if errorlevel 1 (
    echo docker compose pg_dump failed. Is Docker running and is postgres up? >&2
    exit /b 1
)

for %%A in (handover\database\carpick-handover.sql) do set SIZE=%%~zA
if not defined SIZE set SIZE=0
if %SIZE% LSS 100 (
    echo Dump file is missing or too small. >&2
    exit /b 1
)

echo Done. Size: %SIZE% bytes
echo Include handover\database\carpick-handover.sql in your submission ZIP.
exit /b 0