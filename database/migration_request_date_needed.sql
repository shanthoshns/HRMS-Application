-- ============================================================================
-- HRMS — EMPLOYEE REQUEST: "date needed by"
-- The employee "New Request" form (Figma) collects a date the request is needed
-- by. attachment_path already exists; this adds the date column.
--   psql -U postgres -d hrms_db -f database/migration_request_date_needed.sql
-- ============================================================================
ALTER TABLE employee_requests
    ADD COLUMN IF NOT EXISTS date_needed_by DATE;
