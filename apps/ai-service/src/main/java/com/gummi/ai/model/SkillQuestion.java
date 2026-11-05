package com.gummi.ai.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A practical question from one career's test. Experts write, keep and retire these. */
@Entity
@Table(name = "skill_questions")
public class SkillQuestion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CareerCategory career;

    @Column(nullable = false, length = 500)
    private String prompt;

    /** One answer per line, the correct one first. Answers are shuffled for each person. */
    @Column(nullable = false, columnDefinition = "text")
    private String options;

    /** Null for the starter questions Gummi began with. */
    private UUID authorId;

    @Column(nullable = false)
    private boolean retired;

    @Column(nullable = false)
    private Instant createdAt = Instant.now();

    protected SkillQuestion() {
    }

    public SkillQuestion(CareerCategory career, String prompt, List<String> correctThenWrong, UUID authorId) {
        this.career = career;
        this.prompt = prompt;
        this.options = String.join("\n", correctThenWrong);
        this.authorId = authorId;
    }

    public void retire() {
        this.retired = true;
    }

    public List<String> optionList() {
        return List.of(options.split("\n"));
    }

    public UUID getId() {
        return id;
    }

    public CareerCategory getCareer() {
        return career;
    }

    public String getPrompt() {
        return prompt;
    }

    public UUID getAuthorId() {
        return authorId;
    }
}
