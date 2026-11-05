package com.gummi.ai.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.SkillQuestion;
import com.gummi.ai.repository.SkillQuestionRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/** Gives each career a starting test, for Experts to improve. Never touches a career that has questions. */
@Component
public class SkillQuestionSeeder implements ApplicationRunner {

    private final SkillQuestionRepository questions;
    private final ObjectMapper json;

    public SkillQuestionSeeder(SkillQuestionRepository questions, ObjectMapper json) {
        this.questions = questions;
        this.json = json;
    }

    @Override
    public void run(ApplicationArguments args) throws IOException {
        try (InputStream file = new ClassPathResource("skill-questions.json").getInputStream()) {
            Map<CareerCategory, List<List<String>>> starters = json.readValue(file, new TypeReference<>() {
            });
            starters.forEach((career, list) -> {
                if (questions.countByCareer(career) > 0) return;
                list.forEach(row -> questions.save(new SkillQuestion(career, row.get(0), row.subList(1, row.size()), null)));
            });
        }
    }
}
