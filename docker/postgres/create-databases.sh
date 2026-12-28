#!/bin/bash
# Crea una base y un usuario por servicio. PostgreSQL lo ejecuta solo la primera vez, con el volumen vacío.
set -e

create_database() {
  local owner="$1" database="$2" password="$3"
  psql -v ON_ERROR_STOP=1 -v owner="$owner" -v database="$database" -v password="$password" \
    --username "$POSTGRES_USER" --dbname postgres <<-'SQL'
	CREATE ROLE :"owner" LOGIN PASSWORD :'password';
	CREATE DATABASE :"database" OWNER :"owner";
	REVOKE CONNECT ON DATABASE :"database" FROM PUBLIC;
	SQL
}

create_database elecciones elecciones "$ELECCIONES_DB_PASSWORD"
create_database empadronamiento empadronamiento_db "$EMPADRONAMIENTO_DB_PASSWORD"
create_database votacion votacion_db "$VOTACION_DB_PASSWORD"
create_database notificacion notificacion_db "$NOTIFICACION_DB_PASSWORD"
