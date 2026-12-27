-- ============================================================================
-- HRMS — PRE-HANDOVER CLEANUP
-- Removes all demo/seed data from the LIVE database while keeping the pieces the
-- application needs to run: the role list and the department list.
--
-- Run once, against the live DB:
--   psql -U postgres -d hrms_db -f database/cleanup_before_handover.sql
--
-- KEEPS:   roles, departments (names kept, demo head names cleared)
-- REMOVES: all employees, attendance, leave, payroll, job postings, applicants,
--          interviews, employee requests, notifications, policy document rows,
--          and the placeholder admin user.
--
-- Wrapped in a transaction: if anything fails, nothing is deleted.
-- ============================================================================

BEGIN;

-- 1) Release department -> employee links before employees are removed.
--    (departments.head_employee_id has no ON DELETE rule, so it must be cleared first.)
--    Also clear the demo head names ("riyas", "Vinayak", ...) so no fake people remain.
UPDATE departments SET head_employee_id = NULL, head_name = NULL;

-- 2) Recruitment demo data (children first).
DELETE FROM interviews;
DELETE FROM applicants;
DELETE FROM job_postings;

-- 3) Employee-linked transactional demo data.
DELETE FROM attendance;
DELETE FROM payroll;
DELETE FROM leave_requests;
DELETE FROM employee_requests;
DELETE FROM notifications;
DELETE FROM team_messages;
DELETE FROM announcements;
DELETE FROM performance_reviews;
DELETE FROM tasks;
DELETE FROM projects;
DELETE FROM timesheet_approvals;
DELETE FROM audit_logs;
DELETE FROM policy_documents;

-- 4) Employees themselves (now unreferenced).
DELETE FROM employees;

-- 5) Remove the placeholder admin. Its password hash is a non-working placeholder,
--    so it can't log in anyway. The company creates their real admin via the app's
--    Sign Up page after this script runs (that endpoint hashes the password correctly).
DELETE FROM users;

-- 6) Reset ID counters so the company's first real records start at 1.
--    (Departments are intentionally left untouched — they are being kept.)
SELECT setval(pg_get_serial_sequence('employees',        'employee_id'),   1, false);
SELECT setval(pg_get_serial_sequence('attendance',       'attendance_id'), 1, false);
SELECT setval(pg_get_serial_sequence('leave_requests',   'leave_id'),      1, false);
SELECT setval(pg_get_serial_sequence('payroll',          'payroll_id'),    1, false);
SELECT setval(pg_get_serial_sequence('job_postings',     'job_id'),        1, false);
SELECT setval(pg_get_serial_sequence('applicants',       'applicant_id'),  1, false);
SELECT setval(pg_get_serial_sequence('interviews',       'interview_id'),  1, false);
SELECT setval(pg_get_serial_sequence('employee_requests','request_id'),    1, false);
SELECT setval(pg_get_serial_sequence('notifications',    'notification_id'),1, false);
SELECT setval(pg_get_serial_sequence('policy_documents', 'document_id'),   1, false);
SELECT setval(pg_get_serial_sequence('users',            'user_id'),       1, false);

COMMIT;

-- ----------------------------------------------------------------------------
-- AFTER RUNNING THIS SCRIPT:
--   1. Also delete any uploaded files left on disk (resumes / policy documents):
--        the folder configured by app.upload.documents-dir  (default: uploads/documents)
--   2. Open the app and use the Sign Up page to create the company's admin account
--      with their own email + password. That account gets the ADMIN role automatically.
-- ----------------------------------------------------------------------------
