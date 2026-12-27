-- ============================================================================
-- HRMS — SEED BASE ROLES (run this if first signup fails with
-- "Default role not configured")
--
-- The first user to register is granted the ADMIN role, looked up by name.
-- If the roles table is empty, that lookup fails. This inserts the base roles.
--   psql -U postgres -d hrms_db -f database/seed_roles.sql
-- ============================================================================
INSERT INTO roles (name) VALUES
    ('ADMIN'), ('HR'), ('MANAGER'), ('TEAM_LEAD'), ('EMPLOYEE'), ('INTERN')
ON CONFLICT (name) DO NOTHING;

-- verify:
SELECT * FROM roles ORDER BY role_id;
