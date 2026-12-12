package com.gummi.project.service;

import com.gummi.project.dto.Actor;
import com.gummi.project.dto.Reputation;
import com.gummi.project.model.*;
import com.gummi.project.repository.ProjectMemberRepository;
import com.gummi.project.repository.ProjectRepository;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Matches people and teams using only what Gummi already knows: who passed the evaluator in which
 * career, their reviewed work, and what teammates said about them. No outside AI. Every match
 * carries plain reasons, so nobody has to trust a number they can't see behind.
 */
@Service
public class TeamMatching {

    static final Map<String, String> CAREERS = Map.of(
            "SOFTWARE_ENGINEERING", "Software Engineering",
            "WEB_MOBILE_DEVELOPMENT", "Web & Mobile Development",
            "CREATIVE_DESIGN", "Creative & Visual Design",
            "GRAPHIC_DESIGN", "Graphic Design",
            "FILM_MAKING", "Film Making",
            "ANIMATION", "Animation",
            "MOTION_DESIGN", "Motion Design",
            "TECH_SCIENCE", "Science & Technology Innovation");

    private static final Set<String> COMMON_WORDS = Set.of(
            "and", "the", "for", "with", "our", "who", "you", "your", "will", "can", "are", "from", "that", "this",
            "into", "team", "project", "build", "make", "help", "someone", "person", "people", "need", "needs",
            "looking", "join", "work", "new", "one", "two", "all", "app", "lead", "member", "members", "role",
            "roles", "good", "great", "small", "simple", "using", "used", "use");

    private static final int SUGGESTIONS = 12;
    private static final int MATCHES = 12;

    public record WorkLine(UUID id, String title, boolean verified) {
    }

    public record Suggestion(UUID userId, String name, String career, boolean expert, int score,
                             List<String> reasons, List<WorkLine> work) {
    }

    public record Suggestions(List<String> careers, boolean careersGuessed, List<Suggestion> people,
                              List<ProjectMember> invited, int seatsLeft) {
    }

    public record TeamMatch(Project project, int score, List<String> reasons) {
    }

    public record Invite(Project project, ProjectMember invite) {
    }

    public record Matches(boolean professional, List<Invite> invites, List<TeamMatch> teams) {
    }

    private final ProjectRepository projects;
    private final ProjectMemberRepository members;
    private final ProjectService projectService;
    private final ProfessionalClient professionals;
    private final MatchClient client;

    public TeamMatching(ProjectRepository projects, ProjectMemberRepository members, ProjectService projectService,
                        ProfessionalClient professionals, MatchClient client) {
        this.projects = projects;
        this.members = members;
        this.projectService = projectService;
        this.professionals = professionals;
        this.client = client;
    }

    /** For the lead: proven people who fit the team, best first, and who they've already invited. */
    public Suggestions suggestionsFor(UUID projectId, Actor actor) {
        Project project = projectService.requireLeadOf(projectId, actor);
        List<ProjectMember> team = members.findByProjectId(projectId);
        List<ProjectMember> invited = team.stream().filter(m -> m.getStatus() == MemberStatus.INVITED).toList();
        int seatsLeft = Math.max(0, project.getTeamSize() - project.getMemberCount());
        boolean guessed = project.getCareers().isEmpty();
        List<String> careers = guessed ? professionals.careersOf(project.getOwnerId()) : project.getCareers();
        if (project.getStatus() != ProjectStatus.LOOKING_FOR_MEMBERS || careers.isEmpty()) {
            return new Suggestions(careers, guessed, List.of(), invited, seatsLeft);
        }

        Set<UUID> taken = team.stream().map(ProjectMember::getUserId).collect(Collectors.toSet());
        taken.add(project.getOwnerId());
        Map<UUID, List<MatchClient.Standing>> standings = client.professionals(careers).stream()
                .filter(s -> !taken.contains(s.userId()))
                .collect(Collectors.groupingBy(MatchClient.Standing::userId));
        if (standings.isEmpty()) return new Suggestions(careers, guessed, List.of(), invited, seatsLeft);

        Map<UUID, List<MatchClient.ProofLine>> work = client.proofs(standings.keySet()).stream()
                .collect(Collectors.groupingBy(MatchClient.ProofLine::userId));
        Map<UUID, Reputation> reputations = projectService.getReputations();
        Map<UUID, Long> busy = activeTeams();
        Set<String> wanted = terms(project.getNeededRoles() + " " + project.getTitle());

        List<Suggestion> people = new ArrayList<>();
        for (Map.Entry<UUID, List<MatchClient.Standing>> entry : standings.entrySet()) {
            UUID userId = entry.getKey();
            List<MatchClient.ProofLine> theirs = work.getOrDefault(userId, List.of());
            MatchClient.Standing best = entry.getValue().stream()
                    .max(Comparator.comparing(MatchClient.Standing::expert)).orElseThrow();
            people.add(score(userId, best, entry.getValue(), theirs, reputations.get(userId),
                    busy.getOrDefault(userId, 0L), wanted));
        }
        people.sort(Comparator.comparingInt(Suggestion::score).reversed().thenComparing(Suggestion::name));
        return new Suggestions(careers, guessed, people.stream().limit(SUGGESTIONS).toList(), invited, seatsLeft);
    }

    /** For a member: invites waiting for them, and open teams that need what they've proven. */
    public Matches matchesFor(Actor actor) {
        List<Invite> invites = members.findByUserIdAndStatus(actor.id(), MemberStatus.INVITED).stream()
                .flatMap(m -> projects.findById(m.getProjectId())
                        .filter(p -> p.getStatus() == ProjectStatus.LOOKING_FOR_MEMBERS)
                        .map(p -> new Invite(projectService.getProject(p.getId()), m)).stream())
                .toList();
        List<String> careers = professionals.careersOf(actor.id());
        if (careers.isEmpty()) return new Matches(false, invites, List.of());

        Set<UUID> involved = members.findByUserId(actor.id()).stream()
                .map(ProjectMember::getProjectId).collect(Collectors.toSet());
        List<MatchClient.ProofLine> mine = client.proofs(List.of(actor.id()));
        Set<String> myTerms = new HashSet<>();
        mine.forEach(p -> myTerms.addAll(terms(p.title() + " " + Objects.toString(p.tools(), ""))));
        Map<UUID, Reputation> reputations = projectService.getReputations();

        List<TeamMatch> teams = new ArrayList<>();
        for (Project project : projectService.getProjects(ProjectStatus.LOOKING_FOR_MEMBERS)) {
            if (involved.contains(project.getId()) || actor.id().equals(project.getOwnerId())) continue;
            int seatsLeft = project.getTeamSize() - project.getMemberCount();
            if (seatsLeft <= 0) continue;

            List<String> reasons = new ArrayList<>();
            int score = 0;
            List<String> shared = project.getCareers().stream().filter(careers::contains).toList();
            if (!shared.isEmpty()) {
                score += 30;
                reasons.add("Needs " + label(shared.get(0)) + ", which you're a Professional in");
            }
            List<String> overlap = terms(project.getNeededRoles() + " " + project.getTitle()).stream()
                    .filter(myTerms::contains).sorted().limit(3).toList();
            if (!overlap.isEmpty()) {
                score += 8 * overlap.size();
                reasons.add("Your work shows " + quoted(overlap));
            }
            if (score == 0) continue;

            Reputation lead = reputations.get(project.getOwnerId());
            if (lead != null && lead.overall() != null) {
                score += (int) Math.round((lead.overall() - 3) * 5);
                reasons.add(project.getOwnerName() + " is rated " + lead.overall() + " by past teammates");
            }
            if (project.getCreatedAt() != null && project.getCreatedAt().isAfter(Instant.now().minus(Duration.ofDays(14)))) {
                score += 5;
            }
            reasons.add(seatsLeft == 1 ? "1 seat left" : seatsLeft + " seats left");
            teams.add(new TeamMatch(project, score, reasons));
        }
        teams.sort(Comparator.comparingInt(TeamMatch::score).reversed()
                .thenComparing(t -> t.project().getCreatedAt(), Comparator.nullsLast(Comparator.reverseOrder())));
        return new Matches(true, invites, teams.stream().limit(MATCHES).toList());
    }

    static Suggestion score(UUID userId, MatchClient.Standing best, List<MatchClient.Standing> standings,
                            List<MatchClient.ProofLine> work, Reputation reputation, long activeTeams, Set<String> wanted) {
        List<String> reasons = new ArrayList<>();
        int score = 20;
        Set<String> careers = standings.stream().map(MatchClient.Standing::career).collect(Collectors.toSet());

        if (best.expert()) {
            score += 15;
            reasons.add("Expert in " + label(best.career()));
        } else {
            reasons.add("Professional in " + label(best.career()));
        }

        long verified = work.stream().filter(p -> p.verified() && careers.contains(p.career())).count();
        if (verified > 0) {
            score += (int) Math.min(verified, 5) * 6;
            reasons.add(verified == 1 ? "1 reviewed proof in this field" : verified + " reviewed proofs in this field");
        }

        Set<String> shown = new HashSet<>();
        work.forEach(p -> shown.addAll(terms(p.title() + " " + Objects.toString(p.tools(), ""))));
        List<String> overlap = wanted.stream().filter(shown::contains).sorted().limit(3).toList();
        if (!overlap.isEmpty()) {
            score += 8 * overlap.size();
            reasons.add("Their work shows " + quoted(overlap));
        }

        if (reputation != null && reputation.overall() != null) {
            score += (int) Math.round((reputation.overall() - 3) * 8) + Math.min(reputation.projectCount(), 5) * 2;
            reasons.add("Rated " + reputation.overall() + " by teammates on " + reputation.projectCount()
                    + (reputation.projectCount() == 1 ? " project" : " projects"));
        } else {
            reasons.add("No team ratings yet");
        }

        if (activeTeams >= 3) {
            score -= 10 * (int) (activeTeams - 2);
            reasons.add("Already on " + activeTeams + " active teams");
        }

        String name = work.stream().map(MatchClient.ProofLine::ownerName).filter(Objects::nonNull).findFirst()
                .orElse("Gummi member");
        List<WorkLine> shownWork = work.stream()
                .sorted(Comparator.comparing(MatchClient.ProofLine::verified).reversed())
                .limit(3)
                .map(p -> new WorkLine(p.id(), p.title(), p.verified()))
                .toList();
        return new Suggestion(userId, name, best.career(), best.expert(), score, reasons, shownWork);
    }

    /** Teams someone is on that aren't finished yet: a busy person is still shown, just lower. */
    private Map<UUID, Long> activeTeams() {
        Set<UUID> open = projects.findAllByOrderByCreatedAtDesc().stream()
                .filter(p -> p.getStatus() != ProjectStatus.COMPLETED)
                .map(Project::getId).collect(Collectors.toSet());
        return members.findByStatus(MemberStatus.ACCEPTED).stream()
                .filter(m -> open.contains(m.getProjectId()))
                .collect(Collectors.groupingBy(ProjectMember::getUserId, Collectors.counting()));
    }

    /** The words that carry meaning, so "UI Designer, Backend dev" matches work titled "Banking app UI". */
    static Set<String> terms(String text) {
        if (text == null) return Set.of();
        Set<String> out = new LinkedHashSet<>();
        for (String word : text.toLowerCase(Locale.ROOT).split("[^a-z0-9+#.]+")) {
            String w = word.replaceAll("^[.]+|[.]+$", "");
            if (w.length() >= 2 && !COMMON_WORDS.contains(w) && !w.matches("\\d+")) out.add(w);
        }
        return out;
    }

    static String label(String career) {
        return CAREERS.getOrDefault(career, career);
    }

    private static String quoted(List<String> words) {
        return words.stream().map(w -> "“" + w + "”").collect(Collectors.joining(", "));
    }
}
