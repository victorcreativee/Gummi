package com.gummi.proof.repository;

import com.gummi.proof.model.CareerCategory;
import com.gummi.proof.model.Challenge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ChallengeRepository extends JpaRepository<Challenge, UUID> {

    List<Challenge> findAllByOrderByCreatedAtDesc();

    List<Challenge> findByCareerCategoryOrderByCreatedAtDesc(CareerCategory careerCategory);
}
