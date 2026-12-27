-- ============================================================================
-- HRMS — FIX applicant stage constraint (allow HIRED)
--
-- The Applicant.Stage enum includes HIRED, but the original chk_applicant_stage
-- constraint did not — so moving an applicant to "Hired" failed with a check
-- constraint violation. This drops and recreates the constraint to match the code.
--
--   psql -U postgres -d hrms_db -f database/migration_fix_applicant_stage.sql
-- ============================================================================

ALTER TABLE applicants DROP CONSTRAINT IF EXISTS chk_applicant_stage;
ALTER TABLE applicants
    ADD CONSTRAINT chk_applicant_stage
    CHECK (stage IN ('APPLIED','SCREENING','INTERVIEW','OFFER','HIRED','REJECTED'));
