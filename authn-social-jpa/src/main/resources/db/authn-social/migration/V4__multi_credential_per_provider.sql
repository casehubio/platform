ALTER TABLE authn_static_credential ADD COLUMN name VARCHAR(255) NOT NULL DEFAULT 'default';
ALTER TABLE authn_static_credential ADD COLUMN is_default BOOLEAN NOT NULL DEFAULT true;

DROP INDEX IF EXISTS idx_static_cred_actor;
CREATE UNIQUE INDEX idx_static_cred_actor_name ON authn_static_credential(actor_id, provider, tenancy_id, name);
