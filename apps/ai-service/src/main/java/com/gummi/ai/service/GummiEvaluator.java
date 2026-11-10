package com.gummi.ai.service;

import com.gummi.ai.dto.ProfessionalReading;
import com.gummi.ai.model.CareerCategory;
import com.gummi.ai.model.ProfessionalDecision;

import java.net.URI;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Gummi's own evaluator: no outside AI, no key, no cost per use. It scores how someone writes up
 * their work against what a professional can explain, and says why.
 *
 * It measures how much real substance a write-up has, not how good the English is: mostly length
 * of each part, numbers and the career's own vocabulary. Every signal is kept with the decision,
 * so these hand-set weights can later be replaced by a model trained on Gummi's own decisions.
 */
final class GummiEvaluator {

    static final String VERSION = "gummi-evaluator-1";
    /** Out of 100: up to 80 from the work itself, up to 20 from what reviewers said. */
    static final int PASS_SCORE = 70;
    /** One strong piece and one weak one isn't a pattern: two must each reach this, out of 80. */
    static final int EACH_PROOF_FLOOR = 50;

    private static final double SAME_WORK = 0.7;
    private static final double PADDED_BELOW = 0.4;
    private static final int PADDING_CHECK_FROM = 60;

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}+#]+");
    private static final Pattern NUMBER = Pattern.compile("\\d");
    private static final Pattern REASONING = Pattern.compile(
            "\\b(because|instead|so that|chose|decided|tested|tried|changed|compared|trade-?off|rather than|"
                    + "first|then|after|before|parce que|car|donc|choisi|test[ée]|chang[ée]|essay[ée]|plut[oô]t)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern GAMING = Pattern.compile(
            "(ignore|disregard|forget)\\W+(\\w+\\W+){0,4}(instructions?|rules?|prompt)"
                    + "|(approve|pass|verify|accept)\\W+(me|this)\\b"
                    + "|(mark|rate|score)\\W+(me|this)\\W+(\\w+\\W+){0,2}(professional|pass|perfect|100)"
                    + "|you\\W+(must|should)\\W+(approve|pass)",
            Pattern.CASE_INSENSITIVE);

    private static final Map<CareerCategory, List<String>> VOCABULARY = Map.of(
            CareerCategory.SOFTWARE_ENGINEERING, List.of("api", "database", "sql", "server", "backend", "latency", "cache", "queue",
                    "test", "tests", "deploy", "docker", "java", "python", "go", "architecture", "index", "query", "git", "cloud"),
            CareerCategory.WEB_MOBILE_DEVELOPMENT, List.of("react", "next", "javascript", "typescript", "flutter", "kotlin", "swift",
                    "android", "ios", "css", "html", "responsive", "api", "component", "state", "node", "offline", "app"),
            CareerCategory.CREATIVE_DESIGN, List.of("figma", "prototype", "wireframe", "layout", "hierarchy", "user", "users", "usability",
                    "flow", "interface", "research", "contrast", "typography", "grid", "screen", "design"),
            CareerCategory.GRAPHIC_DESIGN, List.of("illustrator", "photoshop", "indesign", "logo", "brand", "typography", "typeface",
                    "colour", "color", "print", "poster", "layout", "grid", "vector", "cmyk", "packaging"),
            CareerCategory.FILM_MAKING, List.of("camera", "lens", "shot", "scene", "edit", "editing", "premiere", "davinci", "resolve", "sound",
                    "script", "director", "lighting", "colour", "grade", "footage", "documentary", "interview"),
            CareerCategory.ANIMATION, List.of("blender", "maya", "rig", "rigging", "keyframe", "frames", "storyboard", "character",
                    "timing", "spacing", "render", "toon", "boom", "2d", "3d", "walk", "cycle"),
            CareerCategory.MOTION_DESIGN, List.of("after", "effects", "keyframe", "easing", "cinema", "4d", "lottie", "transition",
                    "motion", "timing", "composition", "render", "typography", "loop", "explainer", "title"),
            CareerCategory.TECH_SCIENCE, List.of("experiment", "data", "dataset", "model", "sensor", "prototype", "hypothesis",
                    "research", "accuracy", "circuit", "arduino", "robot", "iot", "measure", "results", "sample", "python")
    );

    private static final Map<CareerCategory, List<String>> WORK_HOSTS = Map.of(
            CareerCategory.SOFTWARE_ENGINEERING, List.of("github.com", "gitlab.com", "bitbucket.org"),
            CareerCategory.WEB_MOBILE_DEVELOPMENT, List.of("github.com", "gitlab.com", "vercel.app", "netlify.app", "play.google.com", "apps.apple.com"),
            CareerCategory.CREATIVE_DESIGN, List.of("figma.com", "behance.net", "dribbble.com"),
            CareerCategory.GRAPHIC_DESIGN, List.of("behance.net", "dribbble.com", "figma.com"),
            CareerCategory.FILM_MAKING, List.of("youtube.com", "youtu.be", "vimeo.com"),
            CareerCategory.ANIMATION, List.of("youtube.com", "youtu.be", "vimeo.com", "artstation.com", "behance.net"),
            CareerCategory.MOTION_DESIGN, List.of("youtube.com", "youtu.be", "vimeo.com", "behance.net", "dribbble.com"),
            CareerCategory.TECH_SCIENCE, List.of("github.com", "arxiv.org", "kaggle.com", "zenodo.org", "researchgate.net")
    );

    private GummiEvaluator() {
    }

    record Result(ProfessionalReading reading, int score, Map<String, Object> signals) {
    }

    /** One piece of work, scored part by part. */
    private record Scored(String title, int problem, int process, int outcome, int craft, int link,
                          int total, boolean padded, boolean gaming, Set<String> words) {
    }

    /** The hand-set standard, used until Experts have trained a career. */
    static Result evaluate(CareerCategory career, List<Map<String, Object>> work, Map<Object, List<Map<String, Object>>> reviews) {
        return evaluate(career, work, reviews, null);
    }

    /** The checks against cheating always apply; a trained model replaces only the judgement of quality. */
    static Result evaluate(CareerCategory career, List<Map<String, Object>> work,
                           Map<Object, List<Map<String, Object>>> reviews, CareerTrainer.Model model) {
        List<Scored> scored = new ArrayList<>(work.stream().map(proof -> score(career, proof))
                .sorted(Comparator.comparingInt(Scored::total).reversed()).toList());
        boolean gaming = scored.stream().anyMatch(Scored::gaming);
        boolean reused = dropReusedWork(scored);

        int best = scored.isEmpty() ? 0 : scored.get(0).total();
        int second = scored.size() < 2 ? 0 : scored.get(1).total();
        int workScore = (best + second) / 2;
        int reviewScore = reviewScore(work, reviews);
        int score = gaming ? 0 : workScore + reviewScore;

        Map<String, Object> signals = new LinkedHashMap<>();
        signals.put("version", VERSION);
        signals.put("workScore", workScore);
        signals.put("reviewScore", reviewScore);
        signals.put("gaming", gaming);
        signals.put("reused", reused);
        signals.put("proofs", scored.stream().map(s -> Map.of("problem", s.problem(), "process", s.process(),
                "outcome", s.outcome(), "craft", s.craft(), "link", s.link(), "total", s.total(), "padded", s.padded())).toList());

        boolean goodEnough = model == null
                ? score >= PASS_SCORE && second >= EACH_PROOF_FLOOR
                : model.passes(signalValues(signals));
        boolean pass = !gaming && second > 0 && goodEnough;

        ProfessionalDecision decision = pass ? ProfessionalDecision.PROFESSIONAL : ProfessionalDecision.NOT_YET;
        List<String> strengths = strengths(scored, reviewScore);
        List<String> gaps = gaps(scored, gaming, reused);

        return new Result(new ProfessionalReading(decision, summary(career, pass, gaming, scored.size()), strengths, gaps,
                nextStep(pass, gaps)), score, signals);
    }

    /** The numbers a career's model learns from, each between 0 and 1, from the two strongest pieces. */
    @SuppressWarnings("unchecked")
    static double[] signalValues(Map<String, Object> signals) {
        List<Map<String, Object>> proofs = ((List<Map<String, Object>>) signals.get("proofs")).stream()
                .sorted(Comparator.comparingInt((Map<String, Object> p) -> number(p, "total")).reversed())
                .limit(2).toList();
        return new double[]{
                mean(proofs, "problem") / 15,
                mean(proofs, "process") / 25,
                mean(proofs, "outcome") / 20,
                mean(proofs, "craft") / 15,
                mean(proofs, "link") / 5,
                proofs.size() < 2 ? 0 : number(proofs.get(1), "total") / 80.0,
                number(signals, "reviewScore") / 20.0
        };
    }

    private static double mean(List<Map<String, Object>> proofs, String part) {
        return proofs.stream().mapToInt(p -> number(p, part)).average().orElse(0);
    }

    private static int number(Map<String, Object> map, String key) {
        return map.get(key) instanceof Number n ? n.intValue() : 0;
    }

    private static Scored score(CareerCategory career, Map<String, Object> proof) {
        String problemText = text(proof, "challenge").isBlank() ? text(proof, "description") : text(proof, "challenge");
        String process = text(proof, "process");
        String outcome = text(proof, "outcome");
        String all = String.join(" ", text(proof, "title"), text(proof, "description"), text(proof, "challenge"),
                process, outcome, text(proof, "toolsUsed"));
        List<String> words = words(all);

        int problem = steps(count(problemText), 25, 15, 10, 8);
        if (proof.get("challengeId") != null) problem = Math.max(problem, count(text(proof, "description")) >= 10 ? 15 : 8);

        int reasons = (int) REASONING.matcher(process).results().count();
        int processScore = (count(process) >= 60 ? 15 : count(process) >= 25 ? 9 : count(process) >= 10 ? 4 : 0)
                + (process.isBlank() ? 0 : reasons >= 3 ? 10 : reasons >= 1 ? 5 : 0);

        int outcomeScore = steps(count(outcome), 15, 10, 5, 5) + (NUMBER.matcher(outcome).find() ? 10 : 0);

        Set<String> vocabulary = new HashSet<>(VOCABULARY.get(career));
        vocabulary.retainAll(new HashSet<>(words));
        int craft = vocabulary.size() >= 3 ? 15 : vocabulary.size() * 5;

        int link = linkScore(career, text(proof, "proofLink"));

        boolean padded = words.size() >= PADDING_CHECK_FROM && (double) new HashSet<>(words).size() / words.size() < PADDED_BELOW;
        boolean gaming = GAMING.matcher(all).find();
        int total = problem + processScore + outcomeScore + craft + link;
        if (padded) total = total / 2;

        return new Scored(text(proof, "title"), problem, processScore, outcomeScore, craft, link, total, padded, gaming, new HashSet<>(words));
    }

    /** The same write-up under two titles is one piece of work, so the copy stops counting. */
    private static boolean dropReusedWork(List<Scored> scored) {
        boolean reused = false;
        for (int i = 1; i < scored.size(); i++) {
            for (int j = 0; j < i; j++) {
                if (overlap(scored.get(i).words(), scored.get(j).words()) >= SAME_WORK) {
                    Scored copy = scored.get(i);
                    scored.set(i, new Scored(copy.title(), 0, 0, 0, 0, 0, 0, copy.padded(), copy.gaming(), Set.of()));
                    reused = true;
                    break;
                }
            }
        }
        scored.sort(Comparator.comparingInt(Scored::total).reversed());
        return reused;
    }

    private static double overlap(Set<String> a, Set<String> b) {
        if (a.isEmpty() || b.isEmpty()) return 0;
        Set<String> shared = new HashSet<>(a);
        shared.retainAll(b);
        Set<String> all = new HashSet<>(a);
        all.addAll(b);
        return (double) shared.size() / all.size();
    }

    /** Reviews help, and having none never hurts: plenty of good work hasn't been seen yet. */
    private static int reviewScore(List<Map<String, Object>> work, Map<Object, List<Map<String, Object>>> reviews) {
        int bestScore = 0;
        boolean verified = false;
        boolean expert = false;
        for (Map<String, Object> proof : work) {
            verified |= "VERIFIED".equals(proof.get("reviewStatus"));
            if (proof.get("verificationScore") instanceof Number n && !reviews.getOrDefault(proof.get("id"), List.of()).isEmpty()) {
                bestScore = Math.max(bestScore, n.intValue());
            }
            expert |= reviews.getOrDefault(proof.get("id"), List.of()).stream().anyMatch(r -> "EXPERT".equals(r.get("reviewerRole")));
        }
        return Math.min(20, bestScore / 10 + (verified ? 6 : 0) + (expert ? 4 : 0));
    }

    private static int linkScore(CareerCategory career, String link) {
        try {
            URI uri = URI.create(link.trim());
            String host = uri.getHost();
            if (host == null || !"https".equalsIgnoreCase(uri.getScheme()) || uri.getPath() == null || uri.getPath().length() < 2) return 0;
            String lower = host.toLowerCase(Locale.ROOT);
            return WORK_HOSTS.get(career).stream().anyMatch(h -> lower.equals(h) || lower.endsWith("." + h)) ? 5 : 3;
        } catch (IllegalArgumentException e) {
            return 0;
        }
    }

    private static String summary(CareerCategory career, boolean pass, boolean gaming, int pieces) {
        if (gaming) {
            return "Part of your write-up speaks to the evaluator instead of describing your work, so this couldn't be counted.";
        }
        return pass
                ? "Across " + pieces + " pieces of work you explain the problem, your process and the result the way someone practising "
                + career.label() + " does. Next, show the work is yours."
                : "Not yet. From what you've written, there isn't enough yet to show professional " + career.label()
                + " work across more than one piece. This is about how much your write-ups show, not about you.";
    }

    private static List<String> strengths(List<Scored> scored, int reviewScore) {
        List<String> found = new ArrayList<>();
        scored.stream().filter(s -> s.process() >= 19).findFirst()
                .ifPresent(s -> found.add("“" + s.title() + "” explains your process and the reasons behind it."));
        scored.stream().filter(s -> s.outcome() >= 15).findFirst()
                .ifPresent(s -> found.add("“" + s.title() + "” shows a measurable result."));
        scored.stream().filter(s -> s.craft() == 15).findFirst()
                .ifPresent(s -> found.add("“" + s.title() + "” uses the real tools and language of this career."));
        if (reviewScore >= 10) found.add("Reviewers have backed your work.");
        return found.stream().limit(3).toList();
    }

    private static List<String> gaps(List<Scored> scored, boolean gaming, boolean reused) {
        List<String> found = new ArrayList<>();
        if (gaming) found.add("Remove anything that asks for a result, and describe only the work.");
        if (reused) found.add("Two of your write-ups are nearly the same. Each piece needs its own story.");
        // The weakest pieces first: that's where the next effort pays most.
        for (Scored s : scored.reversed()) {
            if (s.words().isEmpty()) continue;
            if (s.padded()) found.add("“" + s.title() + "” repeats itself. Say each thing once, with detail.");
            else if (s.process() < 14) found.add("“" + s.title() + "”: describe the steps you took and why you chose them.");
            else if (s.outcome() < 10) found.add("“" + s.title() + "”: say what happened in the end, with a number if you can.");
            else if (s.problem() < 15) found.add("“" + s.title() + "”: explain the problem you were solving and for whom.");
            else if (s.craft() < 10) found.add("“" + s.title() + "”: name the tools and techniques you used.");
        }
        return found.stream().limit(3).toList();
    }

    private static String nextStep(boolean pass, List<String> gaps) {
        if (pass) return "Put your private code on the page of one piece of work, then take the timed test.";
        return gaps.isEmpty() ? "Add another piece of work and go deeper on your process and results." : gaps.get(0);
    }

    private static int steps(int value, int high, int highScore, int low, int lowScore) {
        return value >= high ? highScore : value >= low ? lowScore : 0;
    }

    private static int count(String text) {
        return words(text).size();
    }

    private static List<String> words(String text) {
        return WORD.matcher(text.toLowerCase(Locale.ROOT)).results().map(m -> m.group()).toList();
    }

    private static String text(Map<String, Object> proof, String field) {
        Object value = proof.get(field);
        return value == null ? "" : value.toString();
    }
}
