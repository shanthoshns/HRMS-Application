-- ============================================================================
-- Employee Requests module migration
-- Run against hrms_db BEFORE starting the backend:
--   psql -U postgres -d hrms_db -f database/migration_employee_requests.sql
--
-- Idempotent. Adds the reviewer / remarks / attachment fields the workflow needs.
-- No seed data — the module starts empty (requirement 1).
-- ============================================================================

ALTER TABLE employee_requests ADD COLUMN IF NOT EXISTS reviewed_by       BIGINT REFERENCES employees(employee_id);
ALTER TABLE employee_requests ADD COLUMN IF NOT EXISTS reviewed_by_name  VARCHAR(200);
ALTER TABLE employee_requests ADD COLUMN IF NOT EXISTS reviewed_at       TIMESTAMP;
ALTER TABLE employee_requests ADD COLUMN IF NOT EXISTS remarks           TEXT;
ALTER TABLE employee_requests ADD COLUMN IF NOT EXISTS attachment_path   VARCHAR(300);

CREATE INDEX IF NOT EXISTS idx_emp_requests_status   ON employee_requests(status);
CREATE INDEX IF NOT EXISTS idx_emp_requests_employee ON employee_requests(employee_id);
