CREATE TABLE authn_provider_config_tenant (
    provider    VARCHAR(100) NOT NULL,
    tenancy_id  VARCHAR(100) NOT NULL,
    client_id   TEXT         NOT NULL,
    client_secret TEXT       NOT NULL,
    redirect_uri  TEXT,
    tenant_id     TEXT,
    PRIMARY KEY (provider, tenancy_id)
);
