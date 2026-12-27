-- ============================================================================
-- HRMS — EMPLOYEE MODULE DEMO DATA
--
-- Adds two working EMPLOYEE-role logins plus the attendance / leave / request /
-- task / payroll / review / notification rows needed to demo the Employee
-- self-service panel end to end. This is a NEW file: sample_data.sql, which
-- HR/Admin/Team Lead rely on, is left exactly as handed over.
--
-- Load order: run this AFTER schema.sql, constraints.sql, indexes.sql,
-- triggers.sql, views.sql, procedures.sql, sample_data.sql, and after the
-- migration_*.sql files (the module needs manager_id, is_team_lead, tasks,
-- performance_reviews and the employee_requests review columns, all of which
-- those migrations add).
--
--   psql -U postgres -d hrms_db -f database/sample_data_employee_demo.sql
--
-- Demo logins (password hashes below are real BCrypt hashes — these accounts
-- can sign in immediately, no manual re-hashing needed):
--   alex@company.com  / Employee@123   (Software Engineer, IT)
--   priya@company.com / Employee@123   (Sales Executive, Sales)
--
-- Safe to re-run against a clean DB loaded from sample_data.sql; it is NOT
-- idempotent against itself (re-running twice creates duplicate rows), same
-- convention as sample_data_demo.sql.bak.
-- ============================================================================

BEGIN;

-- ---- users --------------------------------------------------------------
INSERT INTO users (email, password_hash, role_id, is_active, must_change_password)
VALUES
    ('alex@company.com',  '$2b$12$m1IXBAwawowYDJB2Ia4WjOyhsBWMwrGwpOGF9JGCERWUNoWGN32kO',
        (SELECT role_id FROM roles WHERE name = 'EMPLOYEE'), true, false),
    ('priya@company.com', '$2b$12$H.St3G158s5VAlzjzvuTFu5ebNcKgbRdZwRPdaxc0m.PREY4JXmAC',
        (SELECT role_id FROM roles WHERE name = 'EMPLOYEE'), true, false);

-- ---- employees ------------------------------------------------------------
INSERT INTO employees (user_id, full_name, email, phone, department_id, role_title,
                       joining_date, basic_salary, status)
VALUES
    ((SELECT user_id FROM users WHERE email = 'alex@company.com'),
        'Alex Menon', 'alex@company.com', '+91 9876500001',
        (SELECT department_id FROM departments WHERE name = 'IT'),
        'Software Engineer', '2024-08-01', 62000, 'ACTIVE'),
    ((SELECT user_id FROM users WHERE email = 'priya@company.com'),
        'Priya Kannan', 'priya@company.com', '+91 9876500002',
        (SELECT department_id FROM departments WHERE name = 'Sales'),
        'Sales Executive', '2025-02-10', 48000, 'ACTIVE');

-- ---- attendance (last 5 working days) --------------------------------------
INSERT INTO attendance (employee_id, attendance_date, status, check_in, check_out)
SELECT e.employee_id, d.day, 'PRESENT', TIME '09:05:00', TIME '18:10:00'
FROM employees e
CROSS JOIN (VALUES
    (CURRENT_DATE - INTERVAL '1 day'),
    (CURRENT_DATE - INTERVAL '2 day'),
    (CURRENT_DATE - INTERVAL '3 day'),
    (CURRENT_DATE - INTERVAL '4 day')
) AS d(day)
WHERE e.email IN ('alex@company.com', 'priya@company.com')
ON CONFLICT (employee_id, attendance_date) DO NOTHING;

-- ---- leave requests ---------------------------------------------------------
INSERT INTO leave_requests (employee_id, leave_type, from_date, to_date, reason, status)
VALUES
    ((SELECT employee_id FROM employees WHERE email = 'alex@company.com'),
        'Sick Leave', CURRENT_DATE + 3, CURRENT_DATE + 4, 'Fever', 'PENDING'),
    ((SELECT employee_id FROM employees WHERE email = 'priya@company.com'),
        'Casual Leave', CURRENT_DATE - 10, CURRENT_DATE - 9, 'Personal work', 'APPROVED');

-- ---- employee requests to HR -------------------------------------------------
INSERT INTO employee_requests (employee_id, subject, request_type, priority, status, details)
VALUES
    ((SELECT employee_id FROM employees WHERE email = 'alex@company.com'),
        'Employment certificate for visa application', 'Certificate request', 'HIGH',
        'IN_REVIEW', 'Need an employment verification letter within 10 working days.'),
    ((SELECT employee_id FROM employees WHERE email = 'priya@company.com'),
        'WFH request for next Monday', 'Work from home', 'LOW',
        'APPROVED', 'Requesting work from home due to a home repair appointment.');

-- ---- payroll (current + previous month payslip) ------------------------------
INSERT INTO payroll (employee_id, pay_period, basic_salary, bonus, deduction, net_pay)
VALUES
    ((SELECT employee_id FROM employees WHERE email = 'alex@company.com'),
        to_char(CURRENT_DATE, 'YYYY-MM'), 62000, 6200, 7440, 60760),
    ((SELECT employee_id FROM employees WHERE email = 'alex@company.com'),
        to_char(CURRENT_DATE - INTERVAL '1 month', 'YYYY-MM'), 62000, 6200, 7440, 60760),
    ((SELECT employee_id FROM employees WHERE email = 'priya@company.com'),
        to_char(CURRENT_DATE, 'YYYY-MM'), 48000, 4800, 5760, 47040)
ON CONFLICT (employee_id, pay_period) DO NOTHING;

-- ---- a project + tasks assigned to the demo employees ------------------------
INSERT INTO projects (name, description, deadline, priority, status)
VALUES ('Employee Self-Service Rollout', 'Roll out the new Employee panel to all staff.',
        CURRENT_DATE + 30, 'MEDIUM', 'ON_TRACK');

INSERT INTO tasks (project_id, title, description, assignee_id, status, priority, due_date)
VALUES
    ((SELECT project_id FROM projects WHERE name = 'Employee Self-Service Rollout'),
        'Write unit tests', 'Cover the new /api/me endpoints.',
        (SELECT employee_id FROM employees WHERE email = 'alex@company.com'),
        'IN_PROGRESS', 'MEDIUM', CURRENT_DATE + 5),
    ((SELECT project_id FROM projects WHERE name = 'Employee Self-Service Rollout'),
        'Collect rollout feedback', 'Survey the sales team after go-live.',
        (SELECT employee_id FROM employees WHERE email = 'priya@company.com'),
        'TODO', 'LOW', CURRENT_DATE + 12);

-- ---- a performance review for each demo employee ------------------------------
INSERT INTO performance_reviews (employee_id, review_cycle, rating, comments)
VALUES
    ((SELECT employee_id FROM employees WHERE email = 'alex@company.com'),
        'Q2 2026', 4, 'Consistently reliable delivery; keep it up.'),
    ((SELECT employee_id FROM employees WHERE email = 'priya@company.com'),
        'Q2 2026', 5, 'Exceeded quarterly sales target.');

-- ---- notifications: one personal, one company-wide broadcast ------------------
INSERT INTO notifications (recipient_id, title, message)
VALUES
    ((SELECT employee_id FROM employees WHERE email = 'alex@company.com'),
        'New task assigned', 'You were assigned "Write unit tests" — due in 5 days.'),
    (NULL, 'Team meeting', 'All-hands meeting scheduled for Friday 5:00 PM.');

COMMIT;
