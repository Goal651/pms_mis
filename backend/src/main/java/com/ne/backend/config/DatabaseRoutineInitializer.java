package com.ne.backend.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;

/**
 * Executes src/main/resources/db/triggers.sql at application startup
 * to create/replace PostgreSQL triggers, stored procedures, and cursors.
 *
 * Using CREATE OR REPLACE ensures this is idempotent – safe to run on every start.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DatabaseRoutineInitializer {

    private final DataSource dataSource;

    @PostConstruct
    public void initRoutines() {
        try {
            log.info("Applying DB routines (triggers / stored procedures)...");
            ResourceDatabasePopulator populator = new ResourceDatabasePopulator();
            populator.addScript(new ClassPathResource("db/triggers.sql"));
            populator.setSeparator("$$;");   // match PL/pgSQL dollar-quoting blocks
            populator.execute(dataSource);
            log.info("DB routines applied successfully.");
        } catch (Exception e) {
            log.error("Failed to apply DB routines: {}", e.getMessage(), e);
        }
    }
}
