package com.gummi.learning.repository;

import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.MentorOffer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MentorOfferRepository extends JpaRepository<MentorOffer, UUID> {

    List<MentorOffer> findByOpenTrue();

    List<MentorOffer> findByOpenTrueAndCareer(CareerCategory career);

    List<MentorOffer> findByMentorIdOrderByCreatedAtAsc(UUID mentorId);

    Optional<MentorOffer> findByMentorIdAndCareer(UUID mentorId, CareerCategory career);
}
