-- Generic updated_at trigger function
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = now();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_departments_updated_at
    BEFORE UPDATE ON departments
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_employees_updated_at
    BEFORE UPDATE ON employees
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_leave_requests_updated_at
    BEFORE UPDATE ON leave_requests
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

CREATE TRIGGER trg_employee_requests_updated_at
    BEFORE UPDATE ON employee_requests
    FOR EACH ROW EXECUTE FUNCTION set_updated_at();

-- NOTE: a previous "sync_employee_status_on_leave" trigger used to flip an employee's
-- record status to ON_LEAVE the moment any leave was approved (and never reverted it).
-- That was removed: it fought with the attendance sheet (an employee marked Present still
-- showed On Leave), and it ignored the leave's actual date window. Daily present/absent/
-- on-leave status now lives ONLY in the attendance table, which is the single source of
-- truth. An employee's record status (ACTIVE/INACTIVE) is managed by HR explicitly.
