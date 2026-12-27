-- ============================================================================
-- HRMS — USER PROVISIONING & EMAIL ONBOARDING
-- Adds the first-login flag used to force a password change after an account is
-- created with a system-generated temporary password.
--
-- Run once, against the live DB:
--   psql -U postgres -d hrms_db -f database/migration_user_provisioning.sql
--
-- Safe to re-run: every statement is guarded.
-- NOTE: spring.jpa.hibernate.ddl-auto=validate, so the application will refuse to
-- start until this migration has been applied.
-- ============================================================================

BEGIN;

-- 1) First-login flag. Existing accounts default to false: people who already chose
--    their own password must not be pushed through a change screen.
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS must_change_password BOOLEAN NOT NULL DEFAULT false;

-- 2) The six roles the application assigns by name (never by hardcoded id).
--    ON CONFLICT keeps this idempotent and leaves existing role_ids untouched.
INSERT INTO roles (name) VALUES
    ('ADMIN'), ('HR'), ('MANAGER'), ('TEAM_LEAD'), ('EMPLOYEE'), ('INTERN')
ON CONFLICT (name) DO NOTHING;

-- 3) Provisioning looks accounts up by email on every employee creation.
CREATE INDEX IF NOT EXISTS idx_users_email ON users (LOWER(email));

-- 4) The employee -> user link is what the whole flow hangs on; make sure it is indexed.
CREATE INDEX IF NOT EXISTS idx_employees_user_id ON employees (user_id);

COMMIT;
