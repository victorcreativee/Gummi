package com.gummi.ai.repository;

import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.SkillQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SkillQuestionRepository extends JpaRepository<SkillQuestion, UUID> {

    List<SkillQuestion> findByCareerAndRetiredFalse(CareerCategory career);

    long countByCareer(CareerCategory career);
}
