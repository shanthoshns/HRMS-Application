-- ============================================================
-- HRMS PostgreSQL Schema
-- ============================================================

CREATE TABLE departments (
    department_id   BIGSERIAL PRIMARY KEY,
    name            VARCHAR(100) NOT NULL UNIQUE,
    head_name       VARCHAR(150),
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE roles (
    role_id     BIGSERIAL PRIMARY KEY,
    name        VARCHAR(50) NOT NULL UNIQUE   -- ADMIN, HR, MANAGER, EMPLOYEE, TEAM_LEAD, INTERN
);

-- Seed the base roles immediately. The first user to sign up is granted the ADMIN role,
-- which the app looks up by name — so these MUST exist before anyone can register. Seeding
-- here (rather than only in a later migration) guarantees a fresh database can log in.
INSERT INTO roles (name) VALUES
    ('ADMIN'), ('HR'), ('MANAGER'), ('TEAM_LEAD'), ('EMPLOYEE'), ('INTERN')
ON CONFLICT (name) DO NOTHING;

CREATE TABLE users (
    user_id         BIGSERIAL PRIMARY KEY,
    email           VARCHAR(150) NOT NULL UNIQUE,
    password_hash   VARCHAR(255) NOT NULL,
    role_id         BIGINT NOT NULL REFERENCES roles(role_id),
    is_active       BOOLEAN NOT NULL DEFAULT true,
    reset_token     VARCHAR(255),
    reset_token_expiry TIMESTAMP,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE employees (
    employee_id     BIGSERIAL PRIMARY KEY,
    user_id         BIGINT UNIQUE REFERENCES users(user_id) ON DELETE SET NULL,
    full_name       VARCHAR(150) NOT NULL,
    email           VARCHAR(150) NOT NULL UNIQUE,
    phone           VARCHAR(20),
    department_id   BIGINT REFERENCES departments(department_id),
    role_title      VARCHAR(100) NOT NULL,        -- e.g. Team Lead, Employee, Manager, Intern, HR
    joining_date    DATE NOT NULL,
    basic_salary    NUMERIC(12,2) NOT NULL DEFAULT 0,
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, ON_LEAVE, INACTIVE
    profile_image   VARCHAR(255),
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

ALTER TABLE departments
    ADD COLUMN head_employee_id BIGINT REFERENCES employees(employee_id);

CREATE TABLE attendance (
    attendance_id   BIGSERIAL PRIMARY KEY,
    employee_id     BIGINT NOT NULL REFERENCES employees(employee_id) ON DELETE CASCADE,
    attendance_date DATE NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'PRESENT', -- PRESENT, ABSENT, HALF_DAY, ON_LEAVE
    check_in        TIME,
    check_out       TIME,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    UNIQUE (employee_id, attendance_date)
);

CREATE TABLE leave_requests (
    leave_id        BIGSERIAL PRIMARY KEY,
    employee_id     BIGINT NOT NULL REFERENCES employees(employee_id) ON DELETE CASCADE,
    leave_type      VARCHAR(50) NOT NULL,  -- Sick Leave, Casual Leave, Annual Leave, Maternity Leave
    from_date       DATE NOT NULL,
    to_date         DATE NOT NULL,
    reason          VARCHAR(500),
    status          VARCHAR(20) NOT NULL DEFAULT 'PENDING', -- PENDING, APPROVED, REJECTED, APPROVED_BY_TL
    approved_by     BIGINT REFERENCES employees(employee_id),
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE payroll (
    payroll_id      BIGSERIAL PRIMARY KEY,
    employee_id     BIGINT NOT NULL REFERENCES employees(employee_id) ON DELETE CASCADE,
    pay_period      VARCHAR(20) NOT NULL,   -- e.g. '2025-06'
    basic_salary    NUMERIC(12,2) NOT NULL,
    bonus           NUMERIC(12,2) NOT NULL DEFAULT 0,
    deduction       NUMERIC(12,2) NOT NULL DEFAULT 0,
    net_pay         NUMERIC(12,2) NOT NULL,
    generated_at    TIMESTAMP NOT NULL DEFAULT now(),
    UNIQUE (employee_id, pay_period)
);

CREATE TABLE job_postings (
    job_id          BIGSERIAL PRIMARY KEY,
    title           VARCHAR(150) NOT NULL,
    department_id   BIGINT REFERENCES departments(department_id),
    job_type        VARCHAR(30) NOT NULL,  -- Full-time, Contract, Part-time
    description     TEXT,
    status          VARCHAR(20) NOT NULL DEFAULT 'OPEN', -- OPEN, CLOSED
    created_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE applicants (
    applicant_id    BIGSERIAL PRIMARY KEY,
    job_id          BIGINT NOT NULL REFERENCES job_postings(job_id) ON DELETE CASCADE,
    name            VARCHAR(150) NOT NULL,
    email           VARCHAR(150) NOT NULL,
    stage           VARCHAR(30) NOT NULL DEFAULT 'APPLIED', -- APPLIED, SCREENING, INTERVIEW, OFFER, REJECTED
    applied_date    DATE NOT NULL DEFAULT CURRENT_DATE,
    created_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE policy_documents (
    document_id     BIGSERIAL PRIMARY KEY,
    name            VARCHAR(200) NOT NULL,
    file_path       VARCHAR(255) NOT NULL,
    file_size_kb    NUMERIC(10,2),
    uploaded_by     BIGINT REFERENCES employees(employee_id),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE notifications (
    notification_id BIGSERIAL PRIMARY KEY,
    recipient_id    BIGINT REFERENCES employees(employee_id) ON DELETE CASCADE,
    title           VARCHAR(200) NOT NULL,
    message         VARCHAR(500),
    is_read         BOOLEAN NOT NULL DEFAULT false,
    created_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE TABLE employee_requests (
    request_id      BIGSERIAL PRIMARY KEY,
    employee_id     BIGINT NOT NULL REFERENCES employees(employee_id) ON DELETE CASCADE,
    subject         VARCHAR(200) NOT NULL,
    request_type    VARCHAR(50) NOT NULL, -- Leave request, Certificate request, Equipment request, Work from home, Salary revision
    priority        VARCHAR(20) NOT NULL DEFAULT 'MEDIUM', -- LOW, MEDIUM, HIGH
    status          VARCHAR(20) NOT NULL DEFAULT 'IN_REVIEW', -- IN_REVIEW, APPROVED, REJECTED
    details         TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT now(),
    updated_at      TIMESTAMP NOT NULL DEFAULT now()
);
