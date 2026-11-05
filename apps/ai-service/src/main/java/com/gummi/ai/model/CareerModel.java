package com.gummi.ai.model;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Collectors;

/** The standard Experts have taught the evaluator for one career. */
@Entity
@Table(name = "career_models")
public class CareerModel {

    @Id
    @Enumerated(EnumType.STRING)
    @Column(length = 40)
    private CareerCategory career;

    @Column(nullable = false)
    private int version;

    @Column(nullable = false, length = 500)
    private String weights;

    @Column(nullable = false)
    private double bias;

    @Column(nullable = false)
    private int examples;

    @Column(nullable = false)
    private double accuracy;

    @Column(nullable = false)
    private UUID trainedBy;

    @Column(nullable = false)
    private Instant trainedAt;

    protected CareerModel() {
    }

    public CareerModel(CareerCategory career) {
        this.career = career;
    }

    public void learn(double[] weights, double bias, int examples, double accuracy, UUID trainedBy) {
        this.version++;
        this.weights = Arrays.stream(weights).mapToObj(Double::toString).collect(Collectors.joining(","));
        this.bias = bias;
        this.examples = examples;
        this.accuracy = accuracy;
        this.trainedBy = trainedBy;
        this.trainedAt = Instant.now();
    }

    public double[] weightValues() {
        return Arrays.stream(weights.split(",")).mapToDouble(Double::parseDouble).toArray();
    }

    /** Names the standard a decision was made by, so old decisions stay explainable. */
    public String name() {
        return career.name().toLowerCase() + "-v" + version;
    }

    public CareerCategory getCareer() {
        return career;
    }

    public int getVersion() {
        return version;
    }

    public double getBias() {
        return bias;
    }

    public int getExamples() {
        return examples;
    }

    public double getAccuracy() {
        return accuracy;
    }

    public Instant getTrainedAt() {
        return trainedAt;
    }
}
