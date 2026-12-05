-- TriageCare : schéma initial de l'ai-service (J3).
-- Migration immuable : toute évolution passe par une nouvelle migration V2, V3, ...

-- Déjà créée en superutilisateur par infra/postgres/init ; nécessaire pour les bases de test.
CREATE EXTENSION IF NOT EXISTS vector;

-- Protocoles importés (F-12). Une seule version active par titre ; les anciennes versions
-- restent en base pour la traçabilité des suggestions déjà produites.
CREATE TABLE protocol (
    id              UUID          PRIMARY KEY,
    title           VARCHAR(200)  NOT NULL,
    version         VARCHAR(50)   NOT NULL,
    source          VARCHAR(500)  NOT NULL,
    content_sha256  CHAR(64)      NOT NULL,
    embedding_model VARCHAR(100)  NOT NULL,
    active          BOOLEAN       NOT NULL,
    imported_at     TIMESTAMPTZ   NOT NULL,
    CONSTRAINT protocol_title_version_uk UNIQUE (title, version)
);

CREATE UNIQUE INDEX protocol_one_active_version_idx ON protocol (title) WHERE active;

-- Passages d'un protocole, vectorisés pour la recherche sémantique (RAG).
-- La dimension (768) doit correspondre à triagecare.rag.embedding-dimensions.
CREATE TABLE protocol_chunk (
    id          UUID          PRIMARY KEY,
    protocol_id UUID          NOT NULL REFERENCES protocol (id) ON DELETE CASCADE,
    position    INTEGER       NOT NULL,
    section     VARCHAR(300)  NOT NULL,
    content     TEXT          NOT NULL,
    embedding   vector(768)   NOT NULL,
    CONSTRAINT protocol_chunk_position_uk UNIQUE (protocol_id, position)
);

CREATE INDEX protocol_chunk_embedding_idx ON protocol_chunk USING hnsw (embedding vector_cosine_ops);
