-- ============================================================
-- Utility Billing System – Database Routines
-- PostgreSQL Triggers & Stored Procedure
-- ============================================================

-- ============================================================
-- STORED PROCEDURE: generate_bill_notification
-- Inserts a notification row when a new bill is created.
-- ============================================================
CREATE OR REPLACE PROCEDURE generate_bill_notification(
    p_customer_id BIGINT,
    p_bill_id     BIGINT,
    p_month       INT,
    p_year        INT,
    p_amount      NUMERIC
)
LANGUAGE plpgsql
AS $$
DECLARE
    v_customer_name VARCHAR;
    v_month_name    VARCHAR;
    v_message       TEXT;
BEGIN
    SELECT full_names INTO v_customer_name
    FROM customers
    WHERE id = p_customer_id;

    v_month_name := TO_CHAR(TO_DATE(p_month::TEXT, 'MM'), 'Month') || '/' || p_year;

    v_message := FORMAT(
        'Dear %s, Your %s utility bill of %s FRW has been successfully processed.',
        v_customer_name,
        TRIM(v_month_name),
        TO_CHAR(p_amount, 'FM999,999,999.00')
    );

    INSERT INTO notifications (customer_id, bill_id, type, message, sent, created_at)
    VALUES (p_customer_id, p_bill_id, 'BILL_GENERATED', v_message, FALSE, NOW());
END;
$$;


-- ============================================================
-- TRIGGER FUNCTION: trg_fn_bill_insert_notification
-- Called automatically after a bill row is inserted.
-- Calls the stored procedure to insert the notification.
-- ============================================================
CREATE OR REPLACE FUNCTION trg_fn_bill_insert_notification()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    CALL generate_bill_notification(
        NEW.customer_id,
        NEW.id,
        NEW.billing_month,
        NEW.billing_year,
        NEW.total_amount
    );
    RETURN NEW;
END;
$$;

-- Drop trigger if it already exists, then re-create
DROP TRIGGER IF EXISTS trg_bill_insert_notification ON bills;

CREATE TRIGGER trg_bill_insert_notification
AFTER INSERT ON bills
FOR EACH ROW
EXECUTE FUNCTION trg_fn_bill_insert_notification();


-- ============================================================
-- TRIGGER FUNCTION: trg_fn_payment_full_notification
-- Called after a payment row is inserted.
-- If the bill is fully paid (outstanding_balance <= 0),
-- inserts a PAYMENT_RECEIVED notification.
-- ============================================================
CREATE OR REPLACE FUNCTION trg_fn_payment_full_notification()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_bill          bills%ROWTYPE;
    v_customer_name VARCHAR;
    v_month_name    VARCHAR;
    v_message       TEXT;
BEGIN
    SELECT * INTO v_bill FROM bills WHERE id = NEW.bill_id;

    IF v_bill.outstanding_balance <= 0 THEN
        SELECT full_names INTO v_customer_name
        FROM customers
        WHERE id = v_bill.customer_id;

        v_month_name := TO_CHAR(TO_DATE(v_bill.billing_month::TEXT, 'MM'), 'Month')
                        || '/' || v_bill.billing_year;

        v_message := FORMAT(
            'Dear %s, Your %s utility bill of %s FRW has been successfully processed.',
            v_customer_name,
            TRIM(v_month_name),
            TO_CHAR(v_bill.total_amount, 'FM999,999,999.00')
        );

        INSERT INTO notifications (customer_id, bill_id, type, message, sent, created_at)
        VALUES (v_bill.customer_id, v_bill.id, 'PAYMENT_RECEIVED', v_message, FALSE, NOW());
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_payment_full_notification ON payments;

CREATE TRIGGER trg_payment_full_notification
AFTER INSERT ON payments
FOR EACH ROW
EXECUTE FUNCTION trg_fn_payment_full_notification();


-- ============================================================
-- CURSOR EXAMPLE: List unpaid bills per customer
-- (Demonstrates cursor-based iteration for reporting)
-- ============================================================
CREATE OR REPLACE PROCEDURE report_unpaid_bills()
LANGUAGE plpgsql
AS $$
DECLARE
    cur_bills CURSOR FOR
        SELECT b.id, c.full_names, b.bill_reference, b.total_amount, b.outstanding_balance
        FROM bills b
        JOIN customers c ON c.id = b.customer_id
        WHERE b.status IN ('UNPAID', 'PARTIALLY_PAID')
        ORDER BY c.full_names, b.billing_year, b.billing_month;

    rec RECORD;
BEGIN
    RAISE NOTICE '%-10s %-30s %-20s %-15s %-15s',
        'Bill ID', 'Customer', 'Reference', 'Total', 'Outstanding';
    RAISE NOTICE '%', REPEAT('-', 95);

    OPEN cur_bills;
    LOOP
        FETCH cur_bills INTO rec;
        EXIT WHEN NOT FOUND;
        RAISE NOTICE '%-10s %-30s %-20s %-15s %-15s',
            rec.id, rec.full_names, rec.bill_reference,
            TO_CHAR(rec.total_amount, 'FM999,999.00'),
            TO_CHAR(rec.outstanding_balance, 'FM999,999.00');
    END LOOP;
    CLOSE cur_bills;
END;
$$;
