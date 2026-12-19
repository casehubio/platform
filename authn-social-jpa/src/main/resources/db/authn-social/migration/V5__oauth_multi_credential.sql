ALTER TABLE authn_oauth_token ADD COLUMN name VARCHAR(255) NOT NULL DEFAULT 'default';
ALTER TABLE authn_oauth_token ADD COLUMN is_default BOOLEAN NOT NULL DEFAULT true;

ALTER TABLE authn_oauth_token DROP CONSTRAINT authn_oauth_token_pkey;
ALTER TABLE authn_oauth_token ADD PRIMARY KEY (actor_id, provider, tenancy_id, name);
