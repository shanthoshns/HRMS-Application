-- ============================================================================
-- Team Lead module — foundation migration
-- Run against hrms_db BEFORE starting the backend:
--   psql -U postgres -d hrms_db -f database/migration_teamlead.sql
--
-- Idempotent. Adds the reporting relationship every Team Lead screen depends on:
-- which employees report to which team lead.
--
-- NOTE: the TL site's own database (hrms_teamlead) is NOT used. The Team Lead
-- module runs on hrms_db so that its data is the same data HR/Admin sees.
-- ============================================================================

-- Self-referencing link: an employee reports to another employee (their team lead).
-- ON DELETE SET NULL so removing a lead doesn't cascade-delete their team.
ALTER TABLE employees
    ADD COLUMN IF NOT EXISTS manager_id BIGINT REFERENCES employees(employee_id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_employees_manager ON employees(manager_id);

-- Guard: an employee must not be their own manager.
DO $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM pg_constraint WHERE conname = 'chk_employee_not_own_manager'
    ) THEN
        ALTER TABLE employees
            ADD CONSTRAINT chk_employee_not_own_manager
            CHECK (manager_id IS NULL OR manager_id <> employee_id);
    END IF;
END $$;
