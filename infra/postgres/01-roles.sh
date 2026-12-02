#!/bin/bash
# Crea los dos usuarios de base sin permisos sobre el esquema.
# Los permisos concretos los otorga Flyway (R__permisos.sql).
set -euo pipefail
psql -v ON_ERROR_STOP=1 -v app_pass="$APP_DB_PASSWORD" -v n8n_pass="$N8N_DB_PASSWORD" \
     --username "$POSTGRES_USER" --dbname "$POSTGRES_DB" <<'SQL'
CREATE ROLE app_turnos LOGIN PASSWORD :'app_pass';
CREATE ROLE n8n_notif  LOGIN PASSWORD :'n8n_pass';
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
SQL
