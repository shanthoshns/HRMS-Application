-- ============================================================================
-- Policy Documents module migration
-- Run against hrms_db BEFORE starting the backend:
--   psql -U postgres -d hrms_db -f database/migration_policy_documents.sql
--
-- Idempotent. Adds the metadata columns the module needs and clears the old
-- placeholder rows so the module starts empty (requirement 1).
-- ============================================================================

ALTER TABLE policy_documents ADD COLUMN IF NOT EXISTS description       TEXT;
ALTER TABLE policy_documents ADD COLUMN IF NOT EXISTS file_name         VARCHAR(300);
ALTER TABLE policy_documents ADD COLUMN IF NOT EXISTS file_type         VARCHAR(30);
ALTER TABLE policy_documents ADD COLUMN IF NOT EXISTS uploaded_by_name  VARCHAR(200);
ALTER TABLE policy_documents ADD COLUMN IF NOT EXISTS share_token       VARCHAR(64);
ALTER TABLE policy_documents ADD COLUMN IF NOT EXISTS created_at        TIMESTAMP NOT NULL DEFAULT now();

-- A share token, when present, must be unique (it's the public link key).
CREATE UNIQUE INDEX IF NOT EXISTS uq_policy_share_token
    ON policy_documents(share_token) WHERE share_token IS NOT NULL;

-- Requirement 1: start with NO documents. These placeholder rows from the original
-- sample data point at files that were never on disk, so removing them is safe.
DELETE FROM policy_documents WHERE name IN (
    'Employee Handbook 2025',
    'Leave Policy Document',
    'Code of Conduct',
    'Remote Work Guidelines',
    'Anti-Harassment Policy'
);
