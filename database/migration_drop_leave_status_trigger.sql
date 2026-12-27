-- ============================================================================
-- HRMS — REMOVE the leave→employee-status auto-flip trigger
--
-- The old trg_leave_status_sync trigger set employees.status = 'ON_LEAVE' the
-- moment any leave was approved, and never reverted it. Result: an employee
-- marked Present in attendance still showed "On Leave", because their record
-- status was stuck. Daily status belongs in the attendance table, not the
-- employee record, so this drops the trigger and clears the stuck statuses.
--
--   psql -U postgres -d hrms_db -f database/migration_drop_leave_status_trigger.sql
-- ============================================================================

DROP TRIGGER IF EXISTS trg_leave_status_sync ON leave_requests;
DROP FUNCTION IF EXISTS sync_employee_status_on_leave();

-- Reset anyone the trigger left stuck on ON_LEAVE back to ACTIVE. (INACTIVE
-- employees are left as-is — that status is set intentionally by HR.)
UPDATE employees SET status = 'ACTIVE' WHERE status = 'ON_LEAVE';
