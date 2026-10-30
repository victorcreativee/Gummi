package com.gummi.proof.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Proofs created before review statuses existed have none; they are waiting for review. */
@Component
public class ReviewStatusBackfill implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ReviewStatusBackfill.class);

    private final JdbcTemplate jdbc;

    public ReviewStatusBackfill(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void run(ApplicationArguments args) {
        int updated = jdbc.update("update proof_submissions set review_status = 'PENDING_REVIEW' where review_status is null");
        if (updated > 0) {
            log.info("Marked {} older proofs as pending review", updated);
        }
    }
}
