package com.gummi.project.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Brings rows from the first version of this service in line with the team model:
 * members without a status were already on the team, each owner leads their project,
 * and nobody is on the same team twice.
 */
@Component
public class LegacyProjectMigration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LegacyProjectMigration.class);

    private final JdbcTemplate jdbc;

    public LegacyProjectMigration(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int accepted = jdbc.update("""
                update project_members
                set status = 'ACCEPTED', joined_at = coalesce(joined_at, now()), requested_at = coalesce(requested_at, joined_at, now())
                where status is null
                """);

        int duplicates = jdbc.update("""
                delete from project_members a
                using project_members b
                where a.project_id = b.project_id
                  and a.user_id = b.user_id
                  and (a.joined_at > b.joined_at or (a.joined_at = b.joined_at and a.id > b.id))
                """);

        int leads = jdbc.update("""
                insert into project_members (id, project_id, user_id, role, status, requested_at, joined_at)
                select gen_random_uuid(), p.id, p.owner_id, 'Lead', 'ACCEPTED', p.created_at, p.created_at
                from projects p
                where p.owner_id is not null
                  and not exists (
                      select 1 from project_members m where m.project_id = p.id and m.user_id = p.owner_id
                  )
                """);

        // Hibernate made a check constraint listing the member statuses and never widens it,
        // so it's dropped to let INVITED in. Java's enum is what keeps the values honest.
        jdbc.execute("alter table project_members drop constraint if exists project_members_status_check");

        if (accepted + duplicates + leads > 0) {
            log.info("Updated legacy projects: {} members accepted, {} duplicates removed, {} leads added",
                    accepted, duplicates, leads);
        }
    }
}
