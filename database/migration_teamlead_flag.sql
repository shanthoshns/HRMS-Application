-- ============================================================================
-- Team Lead flag
-- Run against hrms_db BEFORE starting the backend:
--   psql -U postgres -d hrms_db -f database/migration_teamlead_flag.sql
--
-- Marks which employees are team leads. Before this, "who is a lead?" was a guess,
-- so the team picker listed every employee — including people who lead nobody.
-- ============================================================================

ALTER TABLE employees
    ADD COLUMN IF NOT EXISTS is_team_lead BOOLEAN NOT NULL DEFAULT false;

CREATE INDEX IF NOT EXISTS idx_employees_is_team_lead ON employees(is_team_lead);

-- Anyone who already has direct reports is, in practice, already leading a team.
UPDATE employees
SET is_team_lead = true
WHERE employee_id IN (SELECT DISTINCT manager_id FROM employees WHERE manager_id IS NOT NULL);
