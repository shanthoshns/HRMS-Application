-- ============================================================================
-- HRMS — INITIAL DATA (production-clean)
--
-- Seeds ONLY what the application needs to start: the role list and a set of
-- departments. No employees, no logins, no demo requests/jobs/applicants.
--
-- After a fresh install: open the app's Sign Up page to create the first admin
-- account (email + password of your choice). It is created with the ADMIN role
-- and the password is hashed automatically — no manual seeding needed.
--
-- The previous demo dataset is preserved as sample_data_demo.sql.bak if ever needed.
-- ============================================================================

-- Roles are required: every user references one of these.
INSERT INTO roles (name) VALUES
    ('ADMIN'), ('HR'), ('MANAGER'), ('EMPLOYEE'), ('TEAM_LEAD'), ('INTERN');

-- Standard departments as a starting scaffold. Heads are left blank for the
-- company to assign once employees are added.
INSERT INTO departments (name, head_name) VALUES
    ('IT', NULL),
    ('HR', NULL),
    ('Sales', NULL),
    ('Finance', NULL),
    ('Marketing', NULL);

-- No users, employees, leave requests, job postings, applicants, notifications,
-- or policy documents are seeded. The company creates its own data through the app.
