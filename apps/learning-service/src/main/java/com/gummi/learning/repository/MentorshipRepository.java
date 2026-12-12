package com.gummi.learning.repository;

import com.gummi.learning.model.Mentorship;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface MentorshipRepository extends JpaRepository<Mentorship, UUID> {

    List<Mentorship> findByMenteeIdOrderByAskedAtDesc(UUID menteeId);

    List<Mentorship> findByMentorIdOrderByAskedAtDesc(UUID mentorId);

    List<Mentorship> findByMentorIdIn(Collection<UUID> mentorIds);

    List<Mentorship> findByOfferIdAndStatus(UUID offerId, Mentorship.Status status);
}
