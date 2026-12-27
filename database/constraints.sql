ALTER TABLE employees
    ADD CONSTRAINT chk_employees_status CHECK (status IN ('ACTIVE','ON_LEAVE','INACTIVE')),
    ADD CONSTRAINT chk_employees_salary CHECK (basic_salary >= 0);

ALTER TABLE attendance
    ADD CONSTRAINT chk_attendance_status CHECK (status IN ('PRESENT','ABSENT','HALF_DAY','ON_LEAVE'));

ALTER TABLE leave_requests
    ADD CONSTRAINT chk_leave_status CHECK (status IN ('PENDING','APPROVED','REJECTED','APPROVED_BY_TL')),
    ADD CONSTRAINT chk_leave_dates CHECK (to_date >= from_date);

ALTER TABLE payroll
    ADD CONSTRAINT chk_payroll_netpay CHECK (net_pay >= 0);

ALTER TABLE job_postings
    ADD CONSTRAINT chk_job_status CHECK (status IN ('OPEN','CLOSED'));

ALTER TABLE applicants
    ADD CONSTRAINT chk_applicant_stage CHECK (stage IN ('APPLIED','SCREENING','INTERVIEW','OFFER','HIRED','REJECTED'));

ALTER TABLE employee_requests
    ADD CONSTRAINT chk_request_priority CHECK (priority IN ('LOW','MEDIUM','HIGH')),
    ADD CONSTRAINT chk_request_status CHECK (status IN ('IN_REVIEW','APPROVED','REJECTED'));
