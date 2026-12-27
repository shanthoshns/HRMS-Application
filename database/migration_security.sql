-- ============================================================================
-- Security hardening migration  (Confidentiality / Integrity / Availability)
-- Run before starting the backend:
--   psql -U postgres -d hrms_db -f database/migration_security.sql
-- Idempotent.
-- ============================================================================

-- INTEGRITY: immutable trail of who changed what, when, and whether it succeeded.
CREATE TABLE IF NOT EXISTS audit_logs (
    audit_id      BIGSERIAL PRIMARY KEY,
    actor_email   VARCHAR(200),            -- null = unauthenticated request
    action        VARCHAR(10)  NOT NULL,   -- HTTP method
    resource      VARCHAR(300) NOT NULL,   -- request path
    status_code   INT          NOT NULL,
    success       BOOLEAN      NOT NULL,
    client_ip     VARCHAR(60),
    detail        VARCHAR(500),
    created_at    TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_audit_created ON audit_logs(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_audit_actor   ON audit_logs(actor_email);

-- AVAILABILITY / CONFIDENTIALITY: brute-force resistance on the login endpoint.
ALTER TABLE users ADD COLUMN IF NOT EXISTS failed_login_attempts INT NOT NULL DEFAULT 0;
ALTER TABLE users ADD COLUMN IF NOT EXISTS lockout_until         TIMESTAMP;
