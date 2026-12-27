-- ============================================================================
-- HRMS — ADMIN / ACCOUNT DISPLAY NAME
-- Adds users.full_name so an account can carry its own display name even when it
-- has no linked employee record — the case for the bootstrap ADMIN created at
-- first signup. HR-created people continue to get their name from the employee
-- record, so this column stays NULL for them.
--
-- Run once:
--   psql -U postgres -d hrms_db -f database/migration_admin_name.sql
--
-- ddl-auto=validate: the application will not start until this is applied.
-- Safe to re-run.
-- ============================================================================

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS full_name VARCHAR(150);
