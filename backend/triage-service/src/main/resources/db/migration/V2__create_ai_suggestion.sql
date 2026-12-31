-- TriageCare : suggestions de l'IA (J3).
-- Chaque demande à l'ai-service est conservée, y compris les échecs, pour la traçabilité (RG-06) :
-- modèle, version du prompt, sources, passages consultés et date. La plus récente est affichée.

CREATE TABLE ai_suggestion (
    id              UUID          PRIMARY KEY,
    consultation_id UUID          NOT NULL REFERENCES consultation (id) ON DELETE CASCADE,
    status          VARCHAR(30)   NOT NULL CHECK (status IN (
                        'SUGGESTED', 'INSUFFICIENT_INFORMATION', 'REJECTED', 'UNAVAILABLE')),
    message         VARCHAR(500),
    orientation     VARCHAR(20)   CHECK (orientation IN ('SUR_PLACE', 'REFERER', 'URGENCE')),
    hypotheses      JSONB         NOT NULL DEFAULT '[]',
    conduct         JSONB         NOT NULL DEFAULT '[]',
    sources         JSONB         NOT NULL DEFAULT '[]',
    passages        JSONB         NOT NULL DEFAULT '[]',
    model           VARCHAR(100),
    prompt_version  VARCHAR(50),
    created_at      TIMESTAMPTZ   NOT NULL,
    -- RG-04 : une suggestion présentée au soignant a toujours une orientation et au moins une source.
    CONSTRAINT ai_suggestion_sourced CHECK (
        status <> 'SUGGESTED' OR (orientation IS NOT NULL AND jsonb_array_length(sources) > 0))
);

CREATE INDEX ai_suggestion_consultation_idx ON ai_suggestion (consultation_id, created_at DESC);
