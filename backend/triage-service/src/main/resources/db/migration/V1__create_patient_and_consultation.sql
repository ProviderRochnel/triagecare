-- TriageCare : schéma initial du triage-service (J2).
-- Migration immuable : toute évolution passe par une nouvelle migration V2, V3, ...

-- Patients : aucun nom ni coordonnée, uniquement un code interne (minimisation).
CREATE SEQUENCE patient_code_seq START WITH 1 INCREMENT BY 1;

CREATE TABLE patient (
    id                   UUID          PRIMARY KEY,
    version              BIGINT        NOT NULL,
    code                 VARCHAR(20)   NOT NULL UNIQUE,
    birth_date           DATE          NOT NULL,
    birth_date_estimated BOOLEAN       NOT NULL DEFAULT FALSE,
    sex                  VARCHAR(10)   NOT NULL CHECK (sex IN ('FEMALE', 'MALE')),
    pregnant             BOOLEAN,
    weight_kg            NUMERIC(5, 2) CHECK (weight_kg > 0),
    medical_history      VARCHAR(2000),
    allergies            VARCHAR(2000),
    created_at           TIMESTAMPTZ   NOT NULL,
    CONSTRAINT patient_pregnancy_requires_female CHECK (pregnant IS NOT TRUE OR sex = 'FEMALE')
);

CREATE INDEX patient_created_at_idx ON patient (created_at DESC);

-- Consultations : les constantes sont stockées avec la consultation (toutes facultatives).
CREATE TABLE consultation (
    id               UUID          PRIMARY KEY,
    version          BIGINT        NOT NULL,
    patient_id       UUID          NOT NULL REFERENCES patient (id),
    reason           VARCHAR(500)  NOT NULL,
    onset_days       INTEGER       CHECK (onset_days >= 0),
    status           VARCHAR(30)   NOT NULL CHECK (status IN (
                         'BROUILLON', 'EN_ATTENTE_VALIDATION', 'VALIDEE', 'REFEREE_URGENCE', 'REVUE')),
    temperature_c    NUMERIC(4, 1),
    heart_rate       INTEGER,
    respiratory_rate INTEGER,
    spo2             INTEGER       CHECK (spo2 BETWEEN 0 AND 100),
    systolic_bp      INTEGER,
    diastolic_bp     INTEGER,
    glucose_g_per_l  NUMERIC(4, 2),
    created_at       TIMESTAMPTZ   NOT NULL,
    evaluated_at     TIMESTAMPTZ,
    closed_at        TIMESTAMPTZ
);

CREATE INDEX consultation_patient_idx ON consultation (patient_id, created_at DESC);
CREATE INDEX consultation_status_idx ON consultation (status, created_at DESC);

-- Symptômes structurés (code du catalogue + libellé affiché au moment de la saisie).
CREATE TABLE symptom_entry (
    consultation_id UUID          NOT NULL REFERENCES consultation (id) ON DELETE CASCADE,
    position        INTEGER       NOT NULL,
    code            VARCHAR(50)   NOT NULL,
    label           VARCHAR(200)  NOT NULL,
    severity        VARCHAR(10)   CHECK (severity IN ('MILD', 'MODERATE', 'SEVERE')),
    free_text       VARCHAR(1000),
    PRIMARY KEY (consultation_id, position)
);

-- Alertes de danger : produites uniquement par le moteur de règles, avec la version de la règle (RG-02).
CREATE TABLE danger_alert (
    consultation_id UUID          NOT NULL REFERENCES consultation (id) ON DELETE CASCADE,
    position        INTEGER       NOT NULL,
    rule_id         VARCHAR(50)   NOT NULL,
    rule_version    VARCHAR(20)   NOT NULL,
    message         VARCHAR(500)  NOT NULL,
    created_at      TIMESTAMPTZ   NOT NULL,
    PRIMARY KEY (consultation_id, position)
);
