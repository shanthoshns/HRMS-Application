CREATE INDEX idx_employees_department ON employees(department_id);
CREATE INDEX idx_employees_status ON employees(status);
CREATE INDEX idx_employees_email ON employees(email);

CREATE INDEX idx_attendance_employee_date ON attendance(employee_id, attendance_date);
CREATE INDEX idx_attendance_date ON attendance(attendance_date);

CREATE INDEX idx_leave_employee ON leave_requests(employee_id);
CREATE INDEX idx_leave_status ON leave_requests(status);

CREATE INDEX idx_payroll_employee_period ON payroll(employee_id, pay_period);

CREATE INDEX idx_applicants_job ON applicants(job_id);
CREATE INDEX idx_applicants_stage ON applicants(stage);

CREATE INDEX idx_notifications_recipient ON notifications(recipient_id, is_read);

CREATE INDEX idx_requests_status ON employee_requests(status);
CREATE INDEX idx_requests_employee ON employee_requests(employee_id);
