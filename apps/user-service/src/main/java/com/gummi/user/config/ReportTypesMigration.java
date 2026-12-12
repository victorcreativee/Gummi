package com.gummi.user.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * The database was created when reports only covered proofs, services and people, and automatic
 * schema updates never widen that list. The app checks report types itself, so the old rule goes.
 */
@Component
public class ReportTypesMigration implements ApplicationRunner {

    private final JdbcTemplate jdbc;

    public ReportTypesMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbc.execute("ALTER TABLE IF EXISTS reports DROP CONSTRAINT IF EXISTS reports_target_type_check");
    }
}
