package com.ne.backend.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.Statement;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Creates / replaces all PostgreSQL routines (stored procedures, trigger
 * functions, triggers) on every application startup via raw JDBC.
 *
 * Each entry in the map is:  label → SQL statement
 * Executed in insertion order so dependencies are satisfied
 * (procedure before the trigger function that calls it).
 *
 * Triggers are DROP + CREATE because PostgreSQL has no
 * CREATE OR REPLACE syntax for triggers themselves.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DatabaseRoutineInitializer {

    private final DataSource dataSource;

    @PostConstruct
    public void initRoutines() {
        Map<String, String> statements = buildStatements();
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {

            for (Map.Entry<String, String> entry : statements.entrySet()) {
                try {
                    stmt.execute(entry.getValue());
                    log.debug("DB routine applied: {}", entry.getKey());
                } catch (Exception e) {
                    log.error("Failed to apply DB routine [{}]: {}", entry.getKey(), e.getMessage());
                }
            }
            log.info("DB routines initialised ({} statements).", statements.size());

        } catch (Exception e) {
            log.error("Could not open DB connection for routine init: {}", e.getMessage(), e);
        }
    }

    private Map<String, String> buildStatements() {
        // LinkedHashMap preserves insertion order
        Map<String, String> s = new LinkedHashMap<>();

        // ── 1. DROP stale triggers first ─────────────────────────────────
        // Must happen before we replace the functions they depend on.
        s.put("drop trigger: bills",
            "DROP TRIGGER IF EXISTS trg_bill_insert_notification ON bills");

        s.put("drop trigger: payments",
            "DROP TRIGGER IF EXISTS trg_payment_full_notification ON payments");

        // ── 2. STORED PROCEDURE: generate_bill_notification ──────────────
        // p_amount is double precision to match JPA's mapping of Double.
        s.put("procedure: generate_bill_notification",
            "CREATE OR REPLACE PROCEDURE generate_bill_notification(\n"
          + "    p_customer_id BIGINT,\n"
          + "    p_bill_id     BIGINT,\n"
          + "    p_month       INT,\n"
          + "    p_year        INT,\n"
          + "    p_amount      DOUBLE PRECISION\n"
          + ")\n"
          + "LANGUAGE plpgsql AS $$\n"
          + "DECLARE\n"
          + "    v_name    VARCHAR;\n"
          + "    v_period  VARCHAR;\n"
          + "    v_msg     TEXT;\n"
          + "BEGIN\n"
          + "    SELECT full_names INTO v_name FROM customers WHERE id = p_customer_id;\n"
          + "    v_period := TRIM(TO_CHAR(TO_DATE(p_month::TEXT,'MM'),'Month'))\n"
          + "                || '/' || p_year;\n"
          + "    v_msg := FORMAT(\n"
          + "        'Dear %s, Your %s utility bill of %s FRW has been successfully processed.',\n"
          + "        v_name, v_period, TO_CHAR(p_amount,'FM999,999,999.00')\n"
          + "    );\n"
          + "    INSERT INTO notifications(customer_id,bill_id,type,message,sent,created_at)\n"
          + "    VALUES (p_customer_id, p_bill_id, 'BILL_GENERATED', v_msg, FALSE, NOW());\n"
          + "END;\n"
          + "$$");

        // ── 3. TRIGGER FUNCTION: after bill INSERT ────────────────────────
        s.put("trigger fn: trg_fn_bill_insert_notification",
            "CREATE OR REPLACE FUNCTION trg_fn_bill_insert_notification()\n"
          + "RETURNS TRIGGER LANGUAGE plpgsql AS $$\n"
          + "BEGIN\n"
          + "    CALL generate_bill_notification(\n"
          + "        NEW.customer_id, NEW.id,\n"
          + "        NEW.billing_month, NEW.billing_year,\n"
          + "        NEW.total_amount\n"
          + "    );\n"
          + "    RETURN NEW;\n"
          + "END;\n"
          + "$$");

        // ── 4. TRIGGER on bills ───────────────────────────────────────────
        s.put("create trigger: bills",
            "CREATE TRIGGER trg_bill_insert_notification\n"
          + "AFTER INSERT ON bills\n"
          + "FOR EACH ROW EXECUTE FUNCTION trg_fn_bill_insert_notification()");

        // ── 5. TRIGGER FUNCTION: after payment INSERT ─────────────────────
        s.put("trigger fn: trg_fn_payment_full_notification",
            "CREATE OR REPLACE FUNCTION trg_fn_payment_full_notification()\n"
          + "RETURNS TRIGGER LANGUAGE plpgsql AS $$\n"
          + "DECLARE\n"
          + "    v_bill  bills%ROWTYPE;\n"
          + "    v_name  VARCHAR;\n"
          + "    v_period VARCHAR;\n"
          + "    v_msg   TEXT;\n"
          + "BEGIN\n"
          + "    SELECT * INTO v_bill FROM bills WHERE id = NEW.bill_id;\n"
          + "    IF v_bill.outstanding_balance <= 0 THEN\n"
          + "        SELECT full_names INTO v_name FROM customers WHERE id = v_bill.customer_id;\n"
          + "        v_period := TRIM(TO_CHAR(TO_DATE(v_bill.billing_month::TEXT,'MM'),'Month'))\n"
          + "                    || '/' || v_bill.billing_year;\n"
          + "        v_msg := FORMAT(\n"
          + "            'Dear %s, Your %s utility bill of %s FRW has been successfully processed.',\n"
          + "            v_name, v_period, TO_CHAR(v_bill.total_amount,'FM999,999,999.00')\n"
          + "        );\n"
          + "        INSERT INTO notifications(customer_id,bill_id,type,message,sent,created_at)\n"
          + "        VALUES (v_bill.customer_id, v_bill.id, 'PAYMENT_RECEIVED', v_msg, FALSE, NOW());\n"
          + "    END IF;\n"
          + "    RETURN NEW;\n"
          + "END;\n"
          + "$$");

        // ── 6. TRIGGER on payments ────────────────────────────────────────
        s.put("create trigger: payments",
            "CREATE TRIGGER trg_payment_full_notification\n"
          + "AFTER INSERT ON payments\n"
          + "FOR EACH ROW EXECUTE FUNCTION trg_fn_payment_full_notification()");

        // ── 7. STORED PROCEDURE: report_unpaid_bills (uses a CURSOR) ──────
        // Call manually from psql:  CALL report_unpaid_bills();
        s.put("procedure: report_unpaid_bills",
            "CREATE OR REPLACE PROCEDURE report_unpaid_bills()\n"
          + "LANGUAGE plpgsql AS $$\n"
          + "DECLARE\n"
          + "    cur_bills CURSOR FOR\n"
          + "        SELECT b.id, c.full_names, b.bill_reference,\n"
          + "               b.total_amount, b.outstanding_balance\n"
          + "        FROM   bills b\n"
          + "        JOIN   customers c ON c.id = b.customer_id\n"
          + "        WHERE  b.status IN ('UNPAID','PARTIALLY_PAID')\n"
          + "        ORDER  BY c.full_names, b.billing_year, b.billing_month;\n"
          + "    rec RECORD;\n"
          + "BEGIN\n"
          + "    RAISE NOTICE 'Unpaid / Partially Paid Bills Report';\n"
          + "    RAISE NOTICE '%-6s %-25s %-18s %-12s %-12s',\n"
          + "        'ID','Customer','Reference','Total','Outstanding';\n"
          + "    OPEN cur_bills;\n"
          + "    LOOP\n"
          + "        FETCH cur_bills INTO rec;\n"
          + "        EXIT WHEN NOT FOUND;\n"
          + "        RAISE NOTICE '%-6s %-25s %-18s %-12s %-12s',\n"
          + "            rec.id, rec.full_names, rec.bill_reference,\n"
          + "            TO_CHAR(rec.total_amount,       'FM999,999.00'),\n"
          + "            TO_CHAR(rec.outstanding_balance,'FM999,999.00');\n"
          + "    END LOOP;\n"
          + "    CLOSE cur_bills;\n"
          + "END;\n"
          + "$$");

        return s;
    }
}
