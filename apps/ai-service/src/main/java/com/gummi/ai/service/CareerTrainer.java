package com.gummi.ai.service;

import java.util.ArrayList;
import java.util.List;

/**
 * Learns one career's standard from Expert decisions, with no outside library or service:
 * logistic regression over the signals the evaluator already measures. Each career gets its own
 * weights, so film can come to value different things from software.
 */
final class CareerTrainer {

    static final int EXAMPLES_NEEDED = 20;
    /** A model that has only seen one kind of answer learns nothing about the line between them. */
    static final int EACH_KIND_NEEDED = 5;
    static final double LEAST_ACCURACY = 0.7;

    private static final int ROUNDS = 3000;
    private static final double STEP = 0.5;
    /** Keeps weights small, because the examples are few and one odd case shouldn't dominate. */
    private static final double RESTRAINT = 0.01;

    private CareerTrainer() {
    }

    /** One Expert decision: the signals, what the Expert said, and what the evaluator had said. */
    record Example(double[] signals, boolean professional, boolean evaluatorPassed) {
    }

    record Model(double[] weights, double bias) {

        double probability(double[] signals) {
            double sum = bias;
            for (int i = 0; i < weights.length; i++) {
                sum += weights[i] * signals[i];
            }
            return 1 / (1 + Math.exp(-sum));
        }

        boolean passes(double[] signals) {
            return probability(signals) >= 0.5;
        }
    }

    static boolean enough(List<Example> examples) {
        long professional = examples.stream().filter(Example::professional).count();
        return examples.size() >= EXAMPLES_NEEDED
                && professional >= EACH_KIND_NEEDED
                && examples.size() - professional >= EACH_KIND_NEEDED;
    }

    static Model fit(List<Example> examples) {
        int size = examples.get(0).signals().length;
        double[] weights = new double[size];
        double bias = 0;
        for (int round = 0; round < ROUNDS; round++) {
            Model current = new Model(weights, bias);
            double[] slope = new double[size];
            double biasSlope = 0;
            for (Example example : examples) {
                double error = current.probability(example.signals()) - (example.professional() ? 1 : 0);
                for (int i = 0; i < size; i++) {
                    slope[i] += error * example.signals()[i];
                }
                biasSlope += error;
            }
            double[] next = new double[size];
            for (int i = 0; i < size; i++) {
                next[i] = weights[i] - STEP * (slope[i] / examples.size() + RESTRAINT * weights[i]);
            }
            weights = next;
            bias -= STEP * biasSlope / examples.size();
        }
        return new Model(weights, bias);
    }

    /** Honest accuracy: each decision is predicted by a model that never saw it. */
    static double accuracy(List<Example> examples) {
        int right = 0;
        for (int held = 0; held < examples.size(); held++) {
            List<Example> others = new ArrayList<>(examples);
            Example example = others.remove(held);
            if (fit(others).passes(example.signals()) == example.professional()) right++;
        }
        return (double) right / examples.size();
    }

    /** How often the evaluator as it stood already agreed with the Experts. */
    static double currentAccuracy(List<Example> examples) {
        long right = examples.stream().filter(e -> e.evaluatorPassed() == e.professional()).count();
        return (double) right / examples.size();
    }
}
