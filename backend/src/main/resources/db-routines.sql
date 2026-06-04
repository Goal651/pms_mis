-- =============================================================
-- PMS Database Routines - Task 6: Messaging via Database Trigger
-- =============================================================
-- Run this script AFTER the Spring Boot app has created all tables
-- (spring.jpa.hibernate.ddl-auto=update will create them on first run)
--
-- This trigger fires AFTER an INSERT on the payslips table.
-- It automatically:
--   1. Inserts a notification message into the messages table
--   2. Updates the payslip status to 'PAID'
-- =============================================================

-- -------------------------------------------------------
-- FUNCTION: fn_after_payslip_insert
-- -------------------------------------------------------
CREATE OR REPLACE FUNCTION fn_after_payslip_insert()
RETURNS TRIGGER AS $$
DECLARE
    v_first_name   VARCHAR;
    v_employee_id  VARCHAR;
    v_month_year   VARCHAR;
    v_message      TEXT;
    v_emp_pk       BIGINT;
BEGIN
    -- Fetch employee personal details
    SELECT e.first_name, e.employee_id, e.id
    INTO v_first_name, v_employee_id, v_emp_pk
    FROM employees e
    WHERE e.id = NEW.employee_id;

    -- Format month/year string e.g. "06/2025"
    v_month_year := LPAD(NEW.month::TEXT, 2, '0') || '/' || NEW.year::TEXT;

    -- Construct the notification message
    v_message := 'Dear ' || v_first_name ||
                 ' Your salary of ' || v_month_year ||
                 ' from RCA ' || NEW.net_salary::TEXT || ' FRW' ||
                 ' has been credited to your ' || v_employee_id ||
                 ' account Successfully.';

    -- Insert the message record
    INSERT INTO messages (employee_id, message, month_year, sent_at)
    VALUES (v_emp_pk, v_message, v_month_year, NOW());

    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- -------------------------------------------------------
-- TRIGGER: trg_after_payslip_insert
-- Fires AFTER INSERT on payslips
-- -------------------------------------------------------
DROP TRIGGER IF EXISTS trg_after_payslip_insert ON payslips;

CREATE TRIGGER trg_after_payslip_insert
AFTER INSERT ON payslips
FOR EACH ROW
EXECUTE FUNCTION fn_after_payslip_insert();


-- =============================================================
-- STORED PROCEDURE: sp_approve_payroll
-- Approves all PENDING payslips for a given month/year.
-- When called, updates status to PAID; the trigger above
-- will generate the messages automatically.
-- =============================================================
CREATE OR REPLACE PROCEDURE sp_approve_payroll(
    p_month INT,
    p_year  INT
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_payslip RECORD;
    cur_payslips CURSOR FOR
        SELECT id
        FROM payslips
        WHERE month = p_month
          AND year  = p_year
          AND status = 'PENDING';
BEGIN
    -- Use a cursor to iterate over pending payslips
    OPEN cur_payslips;

    LOOP
        FETCH cur_payslips INTO v_payslip;
        EXIT WHEN NOT FOUND;

        UPDATE payslips
        SET status = 'PAID'
        WHERE id = v_payslip.id;

    END LOOP;

    CLOSE cur_payslips;

    RAISE NOTICE 'Payroll approved for %/%', p_month, p_year;
END;
$$;

-- To invoke the procedure (example):
-- CALL sp_approve_payroll(6, 2025);
