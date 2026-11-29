CREATE TABLE IF NOT EXISTS learned_variation (
    id              UUID         NOT NULL DEFAULT gen_random_uuid(),
    namespace       VARCHAR(255) NOT NULL,
    template_name   VARCHAR(255) NOT NULL,
    pattern         TEXT         NOT NULL,
    learned_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    PRIMARY KEY (id),
    CONSTRAINT uq_learned_variation UNIQUE (namespace, template_name, pattern)
);

CREATE INDEX IF NOT EXISTS idx_lv_namespace ON learned_variation (namespace);
