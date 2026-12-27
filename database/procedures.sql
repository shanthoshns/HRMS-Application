-- Generate payroll for a given employee & pay period based on current basic_salary
CREATE OR REPLACE PROCEDURE generate_payroll(
    p_employee_id BIGINT,
    p_pay_period VARCHAR,
    p_bonus NUMERIC,
    p_deduction NUMERIC
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_basic NUMERIC(12,2);
BEGIN
    SELECT basic_salary INTO v_basic FROM employees WHERE employee_id = p_employee_id;

    INSERT INTO payroll (employee_id, pay_period, basic_salary, bonus, deduction, net_pay)
    VALUES (p_employee_id, p_pay_period, v_basic, p_bonus, p_deduction, v_basic + p_bonus - p_deduction)
    ON CONFLICT (employee_id, pay_period)
    DO UPDATE SET bonus = EXCLUDED.bonus,
                  deduction = EXCLUDED.deduction,
                  net_pay = EXCLUDED.net_pay,
                  generated_at = now();
END;
$$;

-- Mark daily attendance in bulk-safe way (upsert)
CREATE OR REPLACE PROCEDURE mark_attendance(
    p_employee_id BIGINT,
    p_date DATE,
    p_status VARCHAR,
    p_check_in TIME,
    p_check_out TIME
)
LANGUAGE plpgsql
AS $$
BEGIN
    INSERT INTO attendance (employee_id, attendance_date, status, check_in, check_out)
    VALUES (p_employee_id, p_date, p_status, p_check_in, p_check_out)
    ON CONFLICT (employee_id, attendance_date)
    DO UPDATE SET status = EXCLUDED.status,
                  check_in = EXCLUDED.check_in,
                  check_out = EXCLUDED.check_out;
END;
$$;
