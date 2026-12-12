package com.gummi.learning.service;

import com.gummi.learning.dto.Actor;
import com.gummi.learning.dto.PathRequest;
import com.gummi.learning.model.*;
import com.gummi.learning.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Learning paths: an Expert's ordered route through a career. Progress is read from what people
 * actually did (challenge entries, sessions attended, proofs, the evaluator's decision), so a
 * path can't be finished by ticking boxes.
 */
@Service
public class PathService {

    static final int MIN_STEPS_TO_PUBLISH = 3;

    private final LearningPathRepository paths;
    private final PathStepRepository steps;
    private final PathFollowRepository follows;
    private final StepEvidenceRepository evidence;
    private final LearningSessionRepository sessions;
    private final SeatRepository seats;
    private final ChallengeClient challenges;
    private final ProofClient proofs;
    private final ProfessionalClient professionals;

    public PathService(LearningPathRepository paths, PathStepRepository steps, PathFollowRepository follows,
                       StepEvidenceRepository evidence, LearningSessionRepository sessions, SeatRepository seats,
                       ChallengeClient challenges, ProofClient proofs, ProfessionalClient professionals) {
        this.paths = paths;
        this.steps = steps;
        this.follows = follows;
        this.evidence = evidence;
        this.sessions = sessions;
        this.seats = seats;
        this.challenges = challenges;
        this.proofs = proofs;
        this.professionals = professionals;
    }

    public record StepProgress(PathStep step, boolean done, String evidence, String link) {
    }

    public record PathView(LearningPath path, List<PathStep> steps) {
    }

    public record Progress(LearningPath path, boolean following, List<StepProgress> steps, int done, UUID nextStepId) {
    }

    public record Following(LearningPath path, int done, int total, PathStep next) {
    }

    public record Mine(List<Following> following, List<LearningPath> suggested, List<LearningPath> created) {
    }

    // ---- Reading ----

    public List<LearningPath> published(CareerCategory career) {
        return counted(career == null ? paths.findByPublishedTrueOrderByUpdatedAtDesc()
                : paths.findByPublishedTrueAndCareerOrderByUpdatedAtDesc(career));
    }

    public PathView view(UUID pathId) {
        LearningPath path = find(pathId);
        return new PathView(counted(List.of(path)).get(0), steps.findByPathIdOrderByPositionAsc(pathId));
    }

    /** What someone has done on a path, step by step, and what to do next. */
    public Progress progress(UUID pathId, UUID userId) {
        LearningPath path = counted(List.of(find(pathId))).get(0);
        List<PathStep> ordered = steps.findByPathIdOrderByPositionAsc(pathId);
        boolean following = follows.findByPathIdAndUserId(pathId, userId).isPresent();
        List<StepProgress> done = check(path, ordered, userId);
        UUID next = done.stream().filter(s -> !s.done()).map(s -> s.step().getId()).findFirst().orElse(null);
        return new Progress(path, following, done, (int) done.stream().filter(StepProgress::done).count(), next);
    }

    /** Paths someone follows with their next step, paths suggested for their fields, and paths they made. */
    public Mine mine(Actor actor, CareerCategory hint) {
        List<PathFollow> mineFollowed = follows.findByUserIdOrderByStartedAtDesc(actor.id());
        Map<UUID, LearningPath> byId = paths.findByIdIn(mineFollowed.stream().map(PathFollow::getPathId).toList()).stream()
                .collect(Collectors.toMap(LearningPath::getId, Function.identity()));

        List<Following> following = new ArrayList<>();
        Activity activity = null;
        for (PathFollow follow : mineFollowed) {
            LearningPath path = byId.get(follow.getPathId());
            if (path == null) continue;
            if (activity == null) activity = activity(actor.id());
            List<PathStep> ordered = steps.findByPathIdOrderByPositionAsc(path.getId());
            List<StepProgress> checked = check(path, ordered, actor.id(), activity);
            int done = (int) checked.stream().filter(StepProgress::done).count();
            PathStep next = checked.stream().filter(s -> !s.done()).map(StepProgress::step).findFirst().orElse(null);
            following.add(new Following(path, done, ordered.size(), next));
        }

        Set<String> careers = new HashSet<>(safeCareers(actor.id()));
        if (hint != null) careers.add(hint.name());
        Set<UUID> followed = byId.keySet();
        List<LearningPath> open = published(null).stream()
                .filter(p -> !followed.contains(p.getId()) && !p.getCreatorId().equals(actor.id()))
                .toList();
        List<LearningPath> fitting = open.stream().filter(p -> careers.contains(p.getCareer().name())).toList();
        List<LearningPath> suggested = (fitting.isEmpty() ? open : fitting).stream()
                .sorted(Comparator.comparingInt(LearningPath::getFollowerCount).reversed())
                .limit(3).toList();

        List<LearningPath> created = "EXPERT".equals(actor.role())
                ? counted(paths.findByCreatorIdOrderByUpdatedAtDesc(actor.id())) : List.of();
        return new Mine(following, suggested, created);
    }

    // ---- Building (Experts) ----

    @Transactional
    public PathView create(PathRequest request) {
        requireExpert(request.actor());
        LearningPath path = new LearningPath(request.actorId(), request.actor().displayName());
        path.describe(request.title(), request.summary(), request.career());
        paths.save(path);
        saveSteps(path, request.steps());
        return view(path.getId());
    }

    @Transactional
    public PathView update(UUID pathId, PathRequest request) {
        LearningPath path = requireCreator(pathId, request.actor());
        if (path.isPublished() && request.steps().size() < MIN_STEPS_TO_PUBLISH) {
            throw new NotAllowedException("A published path needs at least " + MIN_STEPS_TO_PUBLISH + " steps.");
        }
        path.describe(request.title(), request.summary(), request.career());
        path.setCreatorName(request.actor().displayName());
        paths.save(path);
        saveSteps(path, request.steps());
        return view(pathId);
    }

    @Transactional
    public LearningPath publish(UUID pathId, Actor actor, boolean publish) {
        LearningPath path = requireCreator(pathId, actor);
        if (publish && steps.findByPathIdOrderByPositionAsc(pathId).size() < MIN_STEPS_TO_PUBLISH) {
            throw new NotAllowedException("Add at least " + MIN_STEPS_TO_PUBLISH + " steps before publishing.");
        }
        path.setPublished(publish);
        return counted(List.of(paths.save(path))).get(0);
    }

    // ---- Following ----

    @Transactional
    public Progress follow(UUID pathId, Actor actor) {
        LearningPath path = find(pathId);
        if (!path.isPublished()) throw new NotAllowedException("This path isn't published yet.");
        if (path.getCreatorId().equals(actor.id())) throw new NotAllowedException("You made this path.");
        if (follows.findByPathIdAndUserId(pathId, actor.id()).isEmpty()) {
            follows.save(new PathFollow(pathId, actor.id()));
        }
        return progress(pathId, actor.id());
    }

    /** Stopping keeps nothing hidden: progress comes from real work, so it's all there if they come back. */
    @Transactional
    public void unfollow(UUID pathId, Actor actor) {
        follows.findByPathIdAndUserId(pathId, actor.id()).ifPresent(follows::delete);
    }

    /** Link one of their own proofs to a PROOF step. */
    @Transactional
    public Progress linkProof(UUID pathId, UUID stepId, UUID proofId, Actor actor) {
        PathStep step = steps.findById(stepId).filter(s -> s.getPathId().equals(pathId))
                .orElseThrow(() -> new NotFoundException("We couldn't find that step."));
        if (step.getKind() != StepKind.PROOF) throw new NotAllowedException("This step is completed by what you do, not by linking a proof.");
        if (follows.findByPathIdAndUserId(pathId, actor.id()).isEmpty()) {
            throw new NotAllowedException("Follow the path first.");
        }
        boolean theirs = proofs.proofsOf(actor.id()).stream().anyMatch(p -> p.id().equals(proofId));
        if (!theirs) throw new NotAllowedException("Choose one of your own proofs.");
        evidence.findByStepIdAndUserId(stepId, actor.id())
                .ifPresentOrElse(e -> e.relink(proofId), () -> evidence.save(new StepEvidence(stepId, actor.id(), proofId)));
        return progress(pathId, actor.id());
    }

    // ---- Checking progress ----

    /** Everything about a person that path steps look at, fetched once. */
    record Activity(List<ProofClient.ProofLine> proofs, Set<String> careers, List<LearningSession> attended) {
    }

    Activity activity(UUID userId) {
        List<ProofClient.ProofLine> work;
        try {
            work = proofs.proofsOf(userId);
        } catch (RuntimeException e) {
            work = List.of();
        }
        Set<UUID> sessionIds = seats.findByUserId(userId).stream().map(Seat::getSessionId).collect(Collectors.toSet());
        Instant now = Instant.now();
        List<LearningSession> attended = sessionIds.isEmpty() ? List.of() : sessions.findByIdInOrderByStartsAtDesc(sessionIds).stream()
                .filter(s -> !s.isCancelled() && s.getStartsAt().plusSeconds(60L * s.getDurationMinutes()).isBefore(now))
                .toList();
        return new Activity(work, new HashSet<>(safeCareers(userId)), attended);
    }

    private List<StepProgress> check(LearningPath path, List<PathStep> ordered, UUID userId) {
        return check(path, ordered, userId, activity(userId));
    }

    List<StepProgress> check(LearningPath path, List<PathStep> ordered, UUID userId, Activity activity) {
        Map<UUID, UUID> linked = ordered.isEmpty() ? Map.of() : evidence
                .findByUserIdAndStepIdIn(userId, ordered.stream().map(PathStep::getId).toList()).stream()
                .collect(Collectors.toMap(StepEvidence::getStepId, StepEvidence::getProofId));
        return ordered.stream().map(step -> checkOne(path, step, activity, linked.get(step.getId()))).toList();
    }

    static StepProgress checkOne(LearningPath path, PathStep step, Activity activity, UUID linkedProof) {
        switch (step.getKind()) {
            case CHALLENGE -> {
                Optional<ProofClient.ProofLine> entry = activity.proofs().stream()
                        .filter(p -> step.getChallengeId() != null && step.getChallengeId().equals(p.challengeId()))
                        .max(Comparator.comparing(ProofClient.ProofLine::verified));
                return entry.map(p -> new StepProgress(step, true,
                                (p.verified() ? "Entered, and reviewed: " : "Entered: ") + p.title(), "/proofs/" + p.id()))
                        .orElse(new StepProgress(step, false, null, step.getChallengeId() == null ? null : "/challenges/" + step.getChallengeId()));
            }
            case SESSION -> {
                Optional<LearningSession> session = activity.attended().stream()
                        .filter(s -> s.getFormat() == step.getFormat() && s.getCareerCategory() == path.getCareer())
                        .findFirst();
                return session.map(s -> new StepProgress(step, true, "Attended " + s.getTitle(), "/learn/" + s.getId()))
                        .orElse(new StepProgress(step, false, null, "/learn"));
            }
            case PROOF -> {
                Optional<ProofClient.ProofLine> proof = activity.proofs().stream()
                        .filter(p -> p.id().equals(linkedProof)).findFirst();
                return proof.map(p -> new StepProgress(step, true, (p.verified() ? "Reviewed: " : "Posted: ") + p.title(), "/proofs/" + p.id()))
                        .orElse(new StepProgress(step, false, null, "/proofs/new"));
            }
            case PROFESSIONAL -> {
                boolean passed = activity.careers().contains(path.getCareer().name());
                return new StepProgress(step, passed, passed ? "You're a Professional in this field" : null, "/professional");
            }
        }
        throw new IllegalStateException("Unknown step kind");
    }

    // ---- Helpers ----

    private void saveSteps(LearningPath path, List<PathRequest.Step> input) {
        long professionalSteps = input.stream().filter(s -> s.kind() == StepKind.PROFESSIONAL).count();
        if (professionalSteps > 1) throw new NotAllowedException("A path can only have one \"Become a Professional\" step.");

        Map<UUID, PathStep> existing = steps.findByPathIdOrderByPositionAsc(path.getId()).stream()
                .collect(Collectors.toMap(PathStep::getId, Function.identity()));
        Set<UUID> kept = new HashSet<>();
        int position = 0;
        List<PathStep> toSave = new ArrayList<>();
        for (PathRequest.Step in : input) {
            UUID challengeId = null;
            SessionFormat format = null;
            if (in.kind() == StepKind.CHALLENGE) {
                if (in.challengeId() == null) throw new NotAllowedException("Choose a challenge for “" + in.title().trim() + "”.");
                if (challenges.find(in.challengeId()) == null) {
                    throw new NotAllowedException("We couldn't find the challenge for “" + in.title().trim() + "”.");
                }
                challengeId = in.challengeId();
            }
            if (in.kind() == StepKind.SESSION) {
                if (in.format() == null) throw new NotAllowedException("Choose the kind of session for “" + in.title().trim() + "”.");
                format = in.format();
            }
            PathStep step = in.id() == null ? null : existing.get(in.id());
            if (step == null) {
                step = new PathStep(path.getId(), position, in.kind(), in.title(), in.detail(), challengeId, format);
            } else {
                step.revise(position, in.kind(), in.title(), in.detail(), challengeId, format);
                kept.add(step.getId());
            }
            toSave.add(step);
            position++;
        }
        List<UUID> dropped = existing.keySet().stream().filter(id -> !kept.contains(id)).toList();
        if (!dropped.isEmpty()) {
            evidence.deleteByStepIdIn(dropped);
            steps.deleteAllById(dropped);
        }
        steps.saveAll(toSave);
    }

    private List<LearningPath> counted(List<LearningPath> found) {
        if (found.isEmpty()) return found;
        Map<UUID, Long> stepCounts = toMap(steps.countByPath());
        Map<UUID, Long> followerCounts = toMap(follows.countByPath());
        return found.stream().map(p -> p.withCounts(stepCounts.getOrDefault(p.getId(), 0L).intValue(),
                followerCounts.getOrDefault(p.getId(), 0L).intValue())).toList();
    }

    private static Map<UUID, Long> toMap(List<Object[]> rows) {
        Map<UUID, Long> out = new HashMap<>();
        for (Object[] row : rows) out.put((UUID) row[0], ((Number) row[1]).longValue());
        return out;
    }

    private List<String> safeCareers(UUID userId) {
        try {
            return professionals.careersOf(userId);
        } catch (RuntimeException e) {
            return List.of();
        }
    }

    private LearningPath find(UUID pathId) {
        return paths.findById(pathId).orElseThrow(() -> new NotFoundException("We couldn't find that path."));
    }

    private static void requireExpert(Actor actor) {
        if (!"EXPERT".equals(actor.role())) {
            throw new NotAllowedException("Learning paths are made by Experts, who have proven themselves in the field.");
        }
    }

    private LearningPath requireCreator(UUID pathId, Actor actor) {
        LearningPath path = find(pathId);
        if (!path.getCreatorId().equals(actor.id())) throw new NotAllowedException("Only the Expert who made this path can change it.");
        return path;
    }
}
