package com.gummi.ai.model;

import jakarta.persistence.*;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/** One sitting of a career's test. The clock runs on the server, so it can't be paused or reset. */
@Entity
@Table(name = "skill_test_attempts")
public class SkillTestAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private CareerCategory career;

    @Column(nullable = false, columnDefinition = "text")
    private String questionIds;

    /** Shuffles the answers differently for each sitting, so "the answer is B" can't be passed around. */
    @Column(nullable = false)
    private long shuffle;

    @Column(nullable = false)
    private Instant startedAt = Instant.now();

    @Column(nullable = false)
    private Instant deadline;

    private Instant finishedAt;

    private Integer correct;

    @Column(nullable = false)
    private boolean passed;

    protected SkillTestAttempt() {
    }

    public SkillTestAttempt(UUID userId, CareerCategory career, List<UUID> questions, long shuffle, Duration time) {
        this.userId = userId;
        this.career = career;
        this.questionIds = questions.stream().map(UUID::toString).collect(Collectors.joining(","));
        this.shuffle = shuffle;
        this.deadline = startedAt.plus(time);
    }

    public void finish(int correct, boolean passed) {
        this.correct = correct;
        this.passed = passed;
        this.finishedAt = Instant.now();
    }

    public boolean isOpen() {
        return finishedAt == null;
    }

    public List<UUID> questions() {
        return Arrays.stream(questionIds.split(",")).map(UUID::fromString).toList();
    }

    public long getShuffle() {
        return shuffle;
    }

    public Instant getDeadline() {
        return deadline;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public boolean isPassed() {
        return passed;
    }
}
