-- TriageCare J5 : validation humaine, revue médicale et traçabilité.

ALTER TABLE consultation
    ADD COLUMN validated_at  TIMESTAMPTZ,
    ADD COLUMN validated_by  VARCHAR(100),
    ADD COLUMN reviewed_at   TIMESTAMPTZ,
    ADD COLUMN reviewed_by   VARCHAR(100),
    ADD COLUMN review_note   VARCHAR(2000);

CREATE TABLE audit_event (
    id              UUID          PRIMARY KEY,
    consultation_id UUID          REFERENCES consultation (id),
    patient_id      UUID          REFERENCES patient (id),
    action          VARCHAR(50)   NOT NULL,
    actor           VARCHAR(100)  NOT NULL,
    details         JSONB         NOT NULL DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ   NOT NULL
);

CREATE INDEX audit_event_consultation_idx
    ON audit_event (consultation_id, created_at DESC);
