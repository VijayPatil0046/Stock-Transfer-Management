CREATE TABLE app_users (
    id UUID PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    role VARCHAR(32) NOT NULL CHECK (role IN ('ADMIN', 'WAREHOUSE_MANAGER')),
    warehouse_id UUID REFERENCES warehouses(id) ON DELETE RESTRICT,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    token_version INT NOT NULL DEFAULT 0 CHECK (token_version >= 0),
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (
        (role = 'ADMIN' AND warehouse_id IS NULL)
        OR (role = 'WAREHOUSE_MANAGER' AND warehouse_id IS NOT NULL)
    )
);

CREATE UNIQUE INDEX uq_app_users_email_lower ON app_users (lower(email));
CREATE UNIQUE INDEX uq_app_users_single_admin ON app_users (role) WHERE role = 'ADMIN';
CREATE INDEX idx_app_users_warehouse ON app_users (warehouse_id);

CREATE TABLE audit_events (
    id UUID PRIMARY KEY,
    actor_user_id UUID REFERENCES app_users(id) ON DELETE SET NULL,
    action VARCHAR(64) NOT NULL,
    entity_type VARCHAR(64) NOT NULL,
    entity_id UUID,
    details TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_audit_events_created_at ON audit_events (created_at DESC);
CREATE INDEX idx_audit_events_actor ON audit_events (actor_user_id, created_at DESC);
