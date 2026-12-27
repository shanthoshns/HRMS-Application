-- ============================================================================
-- Recruitment module — pass 1 migration
-- Run against hrms_db BEFORE starting the backend:
--   psql -U postgres -d hrms_db -f database/migration_recruitment.sql
--
-- Idempotent: every statement uses IF NOT EXISTS, so re-running is harmless.
-- Nothing here drops or rewrites existing data.
-- ============================================================================

-- ---- job_postings: richer posting fields -----------------------------------
-- (title, department_id, job_type, description, status, created_at already exist)
ALTER TABLE job_postings ADD COLUMN IF NOT EXISTS requirements TEXT;
ALTER TABLE job_postings ADD COLUMN IF NOT EXISTS location     VARCHAR(150);
ALTER TABLE job_postings ADD COLUMN IF NOT EXISTS salary_min   NUMERIC(12,2);
ALTER TABLE job_postings ADD COLUMN IF NOT EXISTS salary_max   NUMERIC(12,2);
ALTER TABLE job_postings ADD COLUMN IF NOT EXISTS updated_at   TIMESTAMP NOT NULL DEFAULT now();

-- ---- applicants: contact + application content -----------------------------
-- (job_id, name, email, stage, applied_date, created_at already exist)
-- Resume/cover columns are added now so pass 2 (careers page + upload) needs no
-- further migration; they stay nullable and unused until then.
ALTER TABLE applicants ADD COLUMN IF NOT EXISTS phone        VARCHAR(30);
ALTER TABLE applicants ADD COLUMN IF NOT EXISTS cover_letter TEXT;
ALTER TABLE applicants ADD COLUMN IF NOT EXISTS resume_path  VARCHAR(300);
ALTER TABLE applicants ADD COLUMN IF NOT EXISTS updated_at   TIMESTAMP NOT NULL DEFAULT now();

-- The stage column is VARCHAR(30) and already documented as
-- APPLIED, SCREENING, INTERVIEW, OFFER, REJECTED — HIRED is also valid and needs
-- no schema change. No CHECK constraint is added so the app controls the vocabulary.

-- ---- interviews: one row per scheduled interview ---------------------------
CREATE TABLE IF NOT EXISTS interviews (
    interview_id    BIGSERIAL PRIMARY KEY,
    applicant_id    BIGINT NOT NULL REFERENCES applicants(applicant_id) ON DELETE CASCADE,
    interview_date  DATE NOT NULL,
    interview_time  TIME,
    interview_type  VARCHAR(40),          -- e.g. Phone, Video, In-person, Technical
    interviewer     VARCHAR(150),
    notes           TEXT,
    created_at      TIMESTAMP NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_interviews_applicant ON interviews(applicant_id);
CREATE INDEX IF NOT EXISTS idx_applicants_job        ON applicants(job_id);
CREATE INDEX IF NOT EXISTS idx_applicants_stage      ON applicants(stage);
CREATE INDEX IF NOT EXISTS idx_job_postings_status   ON job_postings(status);
