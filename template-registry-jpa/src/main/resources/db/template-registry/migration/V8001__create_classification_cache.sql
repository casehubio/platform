CREATE TABLE IF NOT EXISTS classification_cache (
    id                  UUID         NOT NULL DEFAULT gen_random_uuid(),
    namespace           VARCHAR(255) NOT NULL,
    input               TEXT         NOT NULL,
    entry_type          VARCHAR(30)  NOT NULL,
    template_name       VARCHAR(255),
    pattern_index       INTEGER,
    fields              TEXT,
    confidence          DOUBLE PRECISION,
    suggested_variation TEXT,
    similarity          DOUBLE PRECISION,
    inserted_at         TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uq_classification_cache UNIQUE (namespace, input, entry_type)
);

CREATE INDEX IF NOT EXISTS idx_cc_namespace   ON classification_cache (namespace);
CREATE INDEX IF NOT EXISTS idx_cc_inserted_at ON classification_cache (inserted_at);
