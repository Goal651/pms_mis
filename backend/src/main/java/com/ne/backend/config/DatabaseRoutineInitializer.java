package com.ne.backend.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.List;

/**
 * Executes PostgreSQL stored procedures, trigger functions, and triggers
 * at application startup using raw JDBC statements.
 *
 * Each PL/pgSQL block is executed as a single Statement to avoid the
 * dollar-quoting parsing issues that occur with ResourceDatabasePopulator.
 *
 * All statements use CREATE OR REPLACE — fully idempotent and safe to run
 * on every restart.
 */
@Component
@RequiredArgsConstructor
@Slf4j 
public class DatabaseRoutineInitializer {
 
    private final DataSource dataSource;

    @PostConstruct
    public void initRoutines() {
        List<String> statements = buildStatements();
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            for (String sql : statements) {
                stmt.execute(sql);
            }
            log.info("DB routines applied successfully ({} statements).", statements.size());

        } catch (Exception e) {
            log.error("Failed to apply DB routines: {}", e.getMessage(), e);
        }
    }

    private List<String> buildStatements() {
        // ----------------------------------------------------------------
        // 1. STORED PROCEDURE: generate_bill_notification
        //    Inserts a BILL_GENERATED notification for a given bill.
        // ----------------------------------------------------------------
        String procBillNotification =
            "CREATE OR REPLACE PROCEDURE generate_bill_notification(\n" +
            "    p_customer_id BIGINT,\n" +
            "    p_bill_id     BIGINT,\n" +
            "    p_month       INT,\n" +
            "    p_year        INT,\n" +
            "    p_amount      NUMERIC\n" +
            ")\n" +
            "LANGUAGE plpgsql\n" +
            "AS $$\n" +
            "DECLARE\n" +
            "    v_customer_name VARCHAR;\n" +
            "    v_month_name    VARCHAR;\n" +
            "    v_message       TEXT;\n" +
            "BEGIN\n" +
            "    SELECT full_names INTO v_customer_name\n" +
            "    FROM customers WHERE id = p_customer_id;\n" +
            "\n" +
            "    v_month_name := TRIM(TO_CHAR(TO_DATE(p_month::TEXT, 'MM'), 'Month'))\n" +
            "                    || '/' || p_year;\n" +
            "\n" +
            "    v_message := FORMAT(\n" +
            "        'Dear %s, Your %s utility bill of %s FRW has been successfully processed.',\n" +
            "        v_customer_name,\n" +
            "        v_month_name,\n" +
            "        TO_CHAR(p_amount, 'FM999,999,999.00')\n" +
            "    );\n" +
            "\n" +
            "    INSERT INTO notifications (customer_id, bill_id, type, message, sent, created_at)\n" +
            "    VALUES (p_customer_id, p_bill_id, 'BILL_GENERATED', v_message, FALSE, NOW());\n" +
            "END;\n" +
            "$$";

        // ----------------------------------------------------------------
        // 2. TRIGGER FUNCTION: after bill INSERT → call the procedure
        // ----------------------------------------------------------------
        String fnBillTrigger =
            "CREATE OR REPLACE FUNCTION trg_fn_bill_insert_notification()\n" +
            "RETURNS TRIGGER\n" +
            "LANGUAGE plpgsql\n" +
            "AS $$\n" +
            "BEGIN\n" +
            "    CALL generate_bill_notification(\n" +
            "        NEW.customer_id,\n" +
            "        NEW.id,\n" +
            "        NEW.billing_month,\n" +
            "        NEW.billing_year,\n" +
            "        NEW.total_amount\n" +
            "    );\n" +
            "    RETURN NEW;\n" +
            "END;\n" +
            "$$";

        // ----------------------------------------------------------------
        // 3. DROP + CREATE TRIGGER on bills table
        // ----------------------------------------------------------------
        String dropBillTrigger =
            "DROP TRIGGER IF EXISTS trg_bill_insert_notification ON bills";

        String createBillTrigger =
            "CREATE TRIGGER trg_bill_insert_notification\n" +
            "AFTER INSERT ON bills\n" +
            "FOR EACH ROW\n" +
            "EXECUTE FUNCTION trg_fn_bill_insert_notification()";

        // ----------------------------------------------------------------
        // 4. TRIGGER FUNCTION: after payment INSERT → notify on full payment
        // ----------------------------------------------------------------
        String fnPaymentTrigger =
            "CREATE OR REPLACE FUNCTION trg_fn_payment_full_notification()\n" +
            "RETURNS TRIGGER\n" +
            "LANGUAGE plpgsql\n" +
            "AS $$\n" +
            "DECLARE\n" +
            "    v_bill          bills%ROWTYPE;\n" +
            "    v_customer_name VARCHAR;\n" +
            "    v_month_name    VARCHAR;\n" +
            "    v_message       TEXT;\n" +
            "BEGIN\n" +
            "    SELECT * INTO v_bill FROM bills WHERE id = NEW.bill_id;\n" +
            "\n" +
            "    IF v_bill.outstanding_balance <= 0 THEN\n" +
            "        SELECT full_names INTO v_customer_name\n" +
            "        FROM customers WHERE id = v_bill.customer_id;\n" +
            "\n" +
            "        v_month_name := TRIM(TO_CHAR(TO_DATE(v_bill.billing_month::TEXT, 'MM'), 'Month'))\n" +
            "                        || '/' || v_bill.billing_year;\n" +
            "\n" +
            "        v_message := FORMAT(\n" +
            "            'Dear %s, Your %s utility bill of %s FRW has been successfully processed.',\n" +
            "            v_customer_name,\n" +
            "            v_month_name,\n" +
            "            TO_CHAR(v_bill.total_amount, 'FM999,999,999.00')\n" +
            "        );\n" +
            "\n" +
            "        INSERT INTO notifications (customer_id, bill_id, type, message, sent, created_at)\n" +
            "        VALUES (v_bill.customer_id, v_bill.id, 'PAYMENT_RECEIVED', v_message, FALSE, NOW());\n" +
            "    END IF;\n" +
            "\n" +
            "    RETURN NEW;\n" +
            "END;\n" +
            "$$";

        // ----------------------------------------------------------------
        // 5. DROP + CREATE TRIGGER on payments table
        // ----------------------------------------------------------------
        String dropPaymentTrigger =
            "DROP TRIGGER IF EXISTS trg_payment_full_notification ON payments";

        String createPaymentTrigger =
            "CREATE TRIGGER trg_payment_full_notification\n" +
            "AFTER INSERT ON payments\n" +
            "FOR EACH ROW\n" +
            "EXECUTE FUNCTION trg_fn_payment_full_notification()";

        // ----------------------------------------------------------------
        // 6. STORED PROCEDURE: report_unpaid_bills (uses a CURSOR)
        //    Run manually:  CALL report_unpaid_bills();
        // ----------------------------------------------------------------
        String procReportUnpaid =
            "CREATE OR REPLACE PROCEDURE report_unpaid_bills()\n" +
            "LANGUAGE plpgsql\n" +
            "AS $$\n" +
            "DECLARE\n" +
            "    cur_bills CURSOR FOR\n" +
            "        SELECT b.id, c.full_names, b.bill_reference,\n" +
            "               b.total_amount, b.outstanding_balance\n" +
            "        FROM bills b\n" +
            "        JOIN customers c ON c.id = b.customer_id\n" +
            "        WHERE b.status IN ('UNPAID', 'PARTIALLY_PAID')\n" +
            "        ORDER BY c.full_names, b.billing_year, b.billing_month;\n" +
            "    rec RECORD;\n" +
            "BEGIN\n" +
            "    RAISE NOTICE 'Unpaid / Partially Paid Bills Report';\n" +
            "    RAISE NOTICE '%-6s %-25s %-18s %-12s %-12s',\n" +
            "        'ID', 'Customer', 'Reference', 'Total', 'Outstanding';\n" +
            "    OPEN cur_bills;\n" +
            "    LOOP\n" +
            "        FETCH cur_bills INTO rec;\n" +
            "        EXIT WHEN NOT FOUND;\n" +
            "        RAISE NOTICE '%-6s %-25s %-18s %-12s %-12s',\n" +
            "            rec.id, rec.full_names, rec.bill_reference,\n" +
            "            TO_CHAR(rec.total_amount,       'FM999,999.00'),\n" +
            "            TO_CHAR(rec.outstanding_balance,'FM999,999.00');\n" +
            "    END LOOP;\n" +
            "    CLOSE cur_bills;\n" +
            "END;\n" +
            "$$";

        return List.of(
            procBillNotification,
            fnBillTrigger,
            dropBillTrigger,
            createBillTrigger,
            fnPaymentTrigger,
            dropPaymentTrigger,
            createPaymentTrigger,
            procReportUnpaid
        );
    }
}
