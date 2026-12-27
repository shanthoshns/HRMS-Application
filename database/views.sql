-- Dashboard summary view
CREATE OR REPLACE VIEW v_dashboard_summary AS
SELECT
    (SELECT COUNT(*) FROM employees WHERE status <> 'INACTIVE') AS total_employees,
    (SELECT COUNT(*) FROM attendance WHERE attendance_date = CURRENT_DATE AND status = 'PRESENT') AS present_today,
    (SELECT COUNT(*) FROM employees WHERE status = 'ON_LEAVE') AS on_leave,
    (SELECT COUNT(*) FROM leave_requests WHERE status = 'PENDING') AS pending_requests;

-- Department headcount view
CREATE OR REPLACE VIEW v_department_headcount AS
SELECT d.department_id, d.name, d.head_name, COUNT(e.employee_id) AS employee_count
FROM departments d
LEFT JOIN employees e ON e.department_id = d.department_id AND e.status <> 'INACTIVE'
GROUP BY d.department_id, d.name, d.head_name;

-- Payroll summary view (latest period per employee)
CREATE OR REPLACE VIEW v_payroll_summary AS
SELECT p.employee_id, e.full_name, e.department_id, p.pay_period,
       p.basic_salary, p.bonus, p.deduction, p.net_pay
FROM payroll p
JOIN employees e ON e.employee_id = p.employee_id;

-- Recruitment pipeline view
CREATE OR REPLACE VIEW v_recruitment_pipeline AS
SELECT j.job_id, j.title, j.status AS job_status,
       a.applicant_id, a.name, a.email, a.stage, a.applied_date
FROM job_postings j
LEFT JOIN applicants a ON a.job_id = j.job_id;
