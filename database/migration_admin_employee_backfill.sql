-- ============================================================================
-- HRMS — BACKFILL EMPLOYEE RECORD FOR EXISTING ADMIN(S)
-- New admins created at first signup now get an HR employee record automatically.
-- Admins created before that change have no employee row; this creates one for
-- each, links it, and makes them head of the HR department.
--
-- Run once, AFTER migration_admin_name.sql:
--   psql -U postgres -d hrms_db -f database/migration_admin_employee_backfill.sql
--
-- Idempotent: an admin who already has an employee row is skipped.
-- ============================================================================

BEGIN;

-- 1) One employee row per ADMIN account that doesn't already have one.
--    Role title HR, department HR (if it exists), zero salary / today's date as
--    placeholders for the admin to edit. No manager: an admin reports to no one.
INSERT INTO employees (user_id, full_name, email, role_title, joining_date,
                       basic_salary, status, department_id, created_at, updated_at)
SELECT u.user_id,
       COALESCE(u.full_name, split_part(u.email, '@', 1)),
       u.email,
       'Admin',
       CURRENT_DATE,
       0,
       'ACTIVE',
       (SELECT department_id FROM departments WHERE LOWER(name) = 'hr' LIMIT 1),
       NOW(),
       NOW()
FROM users u
JOIN roles r ON r.role_id = u.role_id
WHERE r.name = 'ADMIN'
  AND NOT EXISTS (SELECT 1 FROM employees e WHERE e.email = u.email);

-- 2) Make each such admin the head of the HR department.
UPDATE departments d
SET head_employee_id = e.employee_id,
    head_name        = e.full_name,
    updated_at       = NOW()
FROM employees e
JOIN users u ON u.user_id = e.user_id
JOIN roles r ON r.role_id = u.role_id
WHERE LOWER(d.name) = 'hr'
  AND r.name = 'ADMIN'
  AND e.role_title = 'Admin';

COMMIT;
