package com.gummi.auth.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Accounts created before roles existed were stored as BUILDER; they are Members now. */
@Component
public class LegacyRoleMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LegacyRoleMigration.class);

    private final JdbcTemplate jdbcTemplate;

    public LegacyRoleMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        int updated = jdbcTemplate.update("UPDATE users SET role = 'MEMBER' WHERE role = 'BUILDER'");
        if (updated > 0) {
            log.info("Moved {} BUILDER accounts to MEMBER", updated);
        }
    }
}
