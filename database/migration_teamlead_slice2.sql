-- ============================================================================
-- Team Lead module — Slice 2 (Project Board, Performance Reviews, Announcements,
-- Timesheet approvals)
--
-- Run against hrms_db BEFORE starting the backend:
--   psql -U postgres -d hrms_db -f database/migration_teamlead_slice2.sql
--
-- Idempotent. All ids are BIGSERIAL to match the rest of hrms_db — the old
-- teamlead-site used UUIDs, which is why it could never share these tables.
-- Everything keys to employees(employee_id), so HR and TL see the same people.
-- ============================================================================

-- ---- Projects -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS projects (
    project_id    BIGSERIAL PRIMARY KEY,
    name          VARCHAR(150) NOT NULL,
    description   TEXT,
    owner_id      BIGINT REFERENCES employees(employee_id) ON DELETE SET NULL,
    deadline      DATE,
    priority      VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',   -- LOW | MEDIUM | HIGH
    status        VARCHAR(20)  NOT NULL DEFAULT 'ON_TRACK', -- ON_TRACK | AT_RISK | COMPLETED
    created_at    TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_projects_owner ON projects(owner_id);

-- ---- Tasks (the Kanban board) ---------------------------------------------
CREATE TABLE IF NOT EXISTS tasks (
    task_id       BIGSERIAL PRIMARY KEY,
    project_id    BIGINT REFERENCES projects(project_id) ON DELETE CASCADE,
    title         VARCHAR(200) NOT NULL,
    description   TEXT,
    assignee_id   BIGINT REFERENCES employees(employee_id) ON DELETE SET NULL,
    status        VARCHAR(20)  NOT NULL DEFAULT 'TODO',     -- TODO | IN_PROGRESS | DONE
    priority      VARCHAR(20)  NOT NULL DEFAULT 'MEDIUM',   -- LOW | MEDIUM | HIGH
    due_date      DATE,
    created_at    TIMESTAMP    NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP    NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_tasks_project  ON tasks(project_id);
CREATE INDEX IF NOT EXISTS idx_tasks_assignee ON tasks(assignee_id);
CREATE INDEX IF NOT EXISTS idx_tasks_status   ON tasks(status);

-- ---- Performance reviews ---------------------------------------------------
CREATE TABLE IF NOT EXISTS performance_reviews (
    review_id     BIGSERIAL PRIMARY KEY,
    employee_id   BIGINT NOT NULL REFERENCES employees(employee_id) ON DELETE CASCADE,
    reviewer_id   BIGINT REFERENCES employees(employee_id) ON DELETE SET NULL,
    review_cycle  VARCHAR(40),                              -- e.g. "Q1 2026"
    rating        INT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comments      TEXT,
    flagged       BOOLEAN NOT NULL DEFAULT false,
    created_at    TIMESTAMP NOT NULL DEFAULT now(),
    updated_at    TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_reviews_employee ON performance_reviews(employee_id);

-- ---- Team announcements ----------------------------------------------------
CREATE TABLE IF NOT EXISTS announcements (
    announcement_id BIGSERIAL PRIMARY KEY,
    title           VARCHAR(200) NOT NULL,
    message         TEXT,
    posted_by       BIGINT REFERENCES employees(employee_id) ON DELETE SET NULL,
    posted_by_name  VARCHAR(200),
    created_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_announcements_created ON announcements(created_at DESC);

-- ---- Timesheet approvals ---------------------------------------------------
-- Weekly hours are DERIVED from the attendance table (check-in/check-out), so there is
-- no timesheet-entry table. This records only the lead's decision for a given week.
CREATE TABLE IF NOT EXISTS timesheet_approvals (
    approval_id   BIGSERIAL PRIMARY KEY,
    employee_id   BIGINT NOT NULL REFERENCES employees(employee_id) ON DELETE CASCADE,
    week_start    DATE   NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'PENDING',   -- PENDING | APPROVED | REJECTED
    reviewed_by   BIGINT REFERENCES employees(employee_id) ON DELETE SET NULL,
    reviewed_at   TIMESTAMP,
    remarks       TEXT,
    CONSTRAINT uq_timesheet_week UNIQUE (employee_id, week_start)
);

CREATE INDEX IF NOT EXISTS idx_timesheet_week ON timesheet_approvals(week_start);
