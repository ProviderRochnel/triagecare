#!/bin/bash
# Exécuté une seule fois, à la première création du volume PostgreSQL.
# Une base et un utilisateur par service (chaque microservice possède ses données).
set -euo pipefail

psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname postgres \
  -v triage_pw="$TRIAGE_DB_PASSWORD" -v ai_pw="$AI_DB_PASSWORD" <<-'EOSQL'
	CREATE ROLE triage LOGIN PASSWORD :'triage_pw';
	CREATE DATABASE triage OWNER triage;

	CREATE ROLE ai LOGIN PASSWORD :'ai_pw';
	CREATE DATABASE ai OWNER ai;
EOSQL

# Extension pgvector pour l'index des protocoles (RAG), créée en superutilisateur.
psql -v ON_ERROR_STOP=1 --username "$POSTGRES_USER" --dbname ai <<-'EOSQL'
	CREATE EXTENSION IF NOT EXISTS vector;
EOSQL
