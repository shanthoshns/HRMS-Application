-- ============================================================================
-- HRMS — LEAVE CERTIFICATE & DURATION ROUTING
-- Adds the certificate attachment path to leave_requests. Leaves longer than
-- 3 days require a supporting document (e.g. medical certificate), uploaded by
-- the employee at submission; short leaves (<= 3 days) do not.
--
-- Run once, after the other migrations:
--   psql -U postgres -d hrms_db -f database/migration_leave_certificate.sql
--
-- Idempotent. ddl-auto=validate: the app will not start until this is applied.
-- ============================================================================

ALTER TABLE leave_requests
    ADD COLUMN IF NOT EXISTS certificate_path VARCHAR(255);
