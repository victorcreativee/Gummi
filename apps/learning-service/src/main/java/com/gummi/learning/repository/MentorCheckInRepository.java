package com.gummi.learning.repository;

import com.gummi.learning.model.MentorCheckIn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface MentorCheckInRepository extends JpaRepository<MentorCheckIn, UUID> {

    List<MentorCheckIn> findByMentorshipIdOrderByCreatedAtAsc(UUID mentorshipId);

    @Query("select c.mentorshipId, count(c), max(c.createdAt) from MentorCheckIn c where c.mentorshipId in :ids group by c.mentorshipId")
    List<Object[]> summarize(Collection<UUID> ids);
}
