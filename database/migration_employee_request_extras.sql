-- ============================================================================
-- Employee Requests — Employee module extras
-- Run against hrms_db BEFORE starting the backend:
--   psql -U postgres -d hrms_db -f database/migration_employee_request_extras.sql
--
-- Adds the "date needed by" field used by the Employee "My Requests" screen.
-- The attachment_path column already exists (migration_employee_requests.sql), so
-- the multipart create endpoint needs no further schema change.
--
-- Idempotent — safe to re-run. Required under ddl-auto=validate: the EmployeeRequest
-- entity now maps date_needed_by, so the app won't start until this column exists.
-- ============================================================================

ALTER TABLE employee_requests ADD COLUMN IF NOT EXISTS date_needed_by DATE;
