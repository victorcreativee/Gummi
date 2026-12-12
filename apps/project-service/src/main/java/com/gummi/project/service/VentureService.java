package com.gummi.project.service;

import com.gummi.project.dto.Actor;
import com.gummi.project.dto.Reputation;
import com.gummi.project.dto.VentureRequest;
import com.gummi.project.model.*;
import com.gummi.project.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Ventures: startups and organizations that grew out of a completed Gummi project. The blueprint's
 * "Launch an Organization". A venture's credibility is its team's record here, shown as plain
 * signals, so Partners can find promising teams without knowing anyone.
 */
@Service
public class VentureService {

    private static final Set<String> FOUNDER_ROLES = Set.of("MEMBER", "EXPERT");
    private static final Set<String> SUPPORTER_ROLES = Set.of("PARTNER", "ORGANIZATION", "EXPERT");
    private static final Set<String> CURRENCIES = Set.of("USD", "RWF");

    private final VentureRepository ventures;
    private final VentureMemberRepository founders;
    private final VentureInterestRepository interests;
    private final ProjectRepository projects;
    private final ProjectMemberRepository projectMembers;
    private final ProjectService projectService;
    private final Notifier notifier;

    public VentureService(VentureRepository ventures, VentureMemberRepository founders, VentureInterestRepository interests,
                          ProjectRepository projects, ProjectMemberRepository projectMembers, ProjectService projectService,
                          Notifier notifier) {
        this.ventures = ventures;
        this.founders = founders;
        this.interests = interests;
        this.projects = projects;
        this.projectMembers = projectMembers;
        this.projectService = projectService;
        this.notifier = notifier;
    }

    /** What a Partner sees: the venture, who is behind it, and why the team can be trusted. */
    public record VentureCard(Venture venture, List<VentureMember> founders, String projectTitle, Double teamRating,
                              int ratingCount, int completedProjects, List<String> signals, int trust) {
    }

    /** What only some people see: founders see invites and interest, others their own place. */
    public record PrivateView(boolean founder, VentureMember mine, VentureInterest myInterest,
                              List<VentureMember> invited, List<VentureInterest> interest, List<ProjectMember> invitable) {
    }

    // ---- Reading ----

    public List<VentureCard> list(String career, boolean fundingOnly, String sort) {
        Map<UUID, Reputation> reputations = projectService.getReputations();
        Map<UUID, Set<UUID>> completed = completedProjectsByPerson();
        Comparator<VentureCard> order = "new".equals(sort)
                ? Comparator.comparing((VentureCard c) -> c.venture().getCreatedAt()).reversed()
                : Comparator.comparingInt(VentureCard::trust).reversed().thenComparing(c -> c.venture().getCreatedAt(), Comparator.reverseOrder());
        return ventures.findAllByOrderByCreatedAtDesc().stream()
                .filter(v -> career == null || career.isBlank() || v.getCareers().contains(career))
                .filter(v -> !fundingOnly || v.isSeekingFunding())
                .map(v -> card(v, reputations, completed))
                .sorted(order)
                .toList();
    }

    public VentureCard get(UUID ventureId) {
        return card(find(ventureId), projectService.getReputations(), completedProjectsByPerson());
    }

    public PrivateView privateView(UUID ventureId, Actor actor) {
        Venture venture = find(ventureId);
        boolean founder = venture.getFounderId().equals(actor.id());
        VentureMember mine = founders.findByVentureIdAndUserId(ventureId, actor.id()).orElse(null);
        VentureInterest myInterest = interests.findByVentureIdAndFromId(ventureId, actor.id()).orElse(null);
        if (!founder) {
            // Co-founders see who reached out; only the founder manages invites.
            boolean onTeam = mine != null && mine.getStatus() == VentureMember.Status.ACCEPTED;
            return new PrivateView(false, mine, myInterest, List.of(),
                    onTeam ? interests.findByVentureIdOrderBySentAtDesc(ventureId) : List.of(), List.of());
        }

        List<VentureMember> all = founders.findByVentureId(ventureId);
        Set<UUID> already = all.stream().map(VentureMember::getUserId).collect(Collectors.toSet());
        List<ProjectMember> invitable = projectMembers.findByProjectIdAndStatus(venture.getProjectId(), MemberStatus.ACCEPTED).stream()
                .filter(m -> !already.contains(m.getUserId()))
                .toList();
        return new PrivateView(true, mine, null,
                all.stream().filter(m -> m.getStatus() == VentureMember.Status.INVITED).toList(),
                interests.findByVentureIdOrderBySentAtDesc(ventureId), invitable);
    }

    /** Completed projects this person led, with a real team, that don't have a venture yet. */
    public List<Project> launchable(Actor actor) {
        if (!FOUNDER_ROLES.contains(actor.role())) return List.of();
        return projects.findAllByOrderByCreatedAtDesc().stream()
                .filter(p -> actor.id().equals(p.getOwnerId()) && p.getStatus() == ProjectStatus.COMPLETED)
                .filter(p -> projectMembers.countByProjectIdAndStatus(p.getId(), MemberStatus.ACCEPTED) >= 2)
                .filter(p -> ventures.findByProjectId(p.getId()).isEmpty())
                .map(p -> projectService.getProject(p.getId()))
                .toList();
    }

    /** Ventures someone founded or was invited to, for their own pages. */
    public List<VentureCard> mine(Actor actor) {
        Set<UUID> ids = new LinkedHashSet<>();
        founders.findByUserIdAndStatus(actor.id(), VentureMember.Status.ACCEPTED).forEach(m -> ids.add(m.getVentureId()));
        founders.findByUserIdAndStatus(actor.id(), VentureMember.Status.INVITED).forEach(m -> ids.add(m.getVentureId()));
        Map<UUID, Reputation> reputations = projectService.getReputations();
        Map<UUID, Set<UUID>> completed = completedProjectsByPerson();
        return ventures.findAllById(ids).stream().map(v -> card(v, reputations, completed)).toList();
    }

    // ---- Founding ----

    @Transactional
    public VentureCard launch(VentureRequest request) {
        Actor actor = request.actor();
        if (!FOUNDER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Ventures grow out of projects built by Members and Experts.");
        }
        if (request.projectId() == null) throw new NotAllowedException("Choose the project this venture grows from.");
        Project project = projectService.getProject(request.projectId());
        if (!actor.id().equals(project.getOwnerId())) {
            throw new NotAllowedException("Only the project's lead can launch a venture from it.");
        }
        if (project.getStatus() != ProjectStatus.COMPLETED) {
            throw new NotAllowedException("Finish the project first. A venture grows from work the team has delivered.");
        }
        if (project.getMemberCount() < 2) throw new NotAllowedException("A venture needs a team: at least two people on the project.");
        if (ventures.findByProjectId(project.getId()).isPresent()) {
            throw new NotAllowedException("This project already has a venture.");
        }

        Venture venture = new Venture(project.getId(), actor.id(), actor.displayName());
        apply(venture, request);
        ventures.save(venture);
        founders.save(new VentureMember(venture.getId(), actor.id(), actor.displayName(), "Founder", VentureMember.Status.ACCEPTED));
        return get(venture.getId());
    }

    @Transactional
    public VentureCard update(UUID ventureId, VentureRequest request) {
        Venture venture = requireFounder(ventureId, request.actor());
        apply(venture, request);
        venture.setFounderName(request.actor().displayName());
        ventures.save(venture);
        return get(ventureId);
    }

    /** Only people who were on the project's team can be asked to be founders. */
    @Transactional
    public VentureMember invite(UUID ventureId, UUID userId, String role, Actor actor) {
        Venture venture = requireFounder(ventureId, actor);
        if (role == null || role.isBlank() || role.length() > 80) throw new NotAllowedException("Say what they do, in up to 80 characters.");
        ProjectMember teammate = projectMembers.findByProjectIdAndUserId(venture.getProjectId(), userId)
                .filter(m -> m.getStatus() == MemberStatus.ACCEPTED)
                .orElseThrow(() -> new NotAllowedException("Founders come from the team that built the project."));
        if (founders.findByVentureIdAndUserId(ventureId, userId).isPresent()) {
            throw new NotAllowedException("They're already invited or on the founding team.");
        }
        VentureMember invite = founders.save(new VentureMember(ventureId, userId, teammate.getName(), role, VentureMember.Status.INVITED));
        notifier.send(userId, actor.displayName() + " asked you to be a founder of “" + venture.getName() + "” as " + role.trim() + ".",
                "/ventures/" + ventureId);
        return invite;
    }

    @Transactional
    public VentureMember answer(UUID ventureId, boolean accept, Actor actor) {
        Venture venture = find(ventureId);
        VentureMember invite = founders.findByVentureIdAndUserId(ventureId, actor.id())
                .filter(m -> m.getStatus() == VentureMember.Status.INVITED)
                .orElseThrow(() -> new NotFoundException("This invite is no longer open."));
        if (!accept) {
            founders.delete(invite);
            notifier.send(venture.getFounderId(), actor.displayName() + " said no thanks to joining “" + venture.getName() + "”.",
                    "/ventures/" + ventureId);
            return invite;
        }
        invite.accept(actor.displayName());
        notifier.send(venture.getFounderId(), actor.displayName() + " joined “" + venture.getName() + "” as a founder.",
                "/ventures/" + ventureId);
        return founders.save(invite);
    }

    /** A founder leaves, or the founder takes back an invite or removes someone. The founder stays. */
    @Transactional
    public void removeFounder(UUID ventureId, UUID userId, Actor actor) {
        Venture venture = find(ventureId);
        boolean self = actor.id().equals(userId);
        if (!self && !venture.getFounderId().equals(actor.id())) throw new NotAllowedException("Only the founder can do that.");
        if (userId.equals(venture.getFounderId())) throw new NotAllowedException("The founder stays with their venture.");
        VentureMember member = founders.findByVentureIdAndUserId(ventureId, userId)
                .orElseThrow(() -> new NotFoundException("They're not on this venture."));
        founders.delete(member);
        if (!self && member.getStatus() == VentureMember.Status.ACCEPTED) {
            notifier.send(userId, "You were taken off the founding team of “" + venture.getName() + "”.", "/ventures/" + ventureId);
        }
    }

    // ---- Support ----

    /** A Partner, Organization or Expert tells the founders they'd like to help. Sending again updates it. */
    @Transactional
    public VentureInterest express(UUID ventureId, VentureInterest.Kind kind, String note, Actor actor) {
        Venture venture = find(ventureId);
        if (!SUPPORTER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Partners, Organizations and Experts can offer support to ventures.");
        }
        if (founders.findByVentureIdAndUserId(ventureId, actor.id()).filter(m -> m.getStatus() == VentureMember.Status.ACCEPTED).isPresent()) {
            throw new NotAllowedException("You're on this venture's team.");
        }
        if (kind == null) throw new NotAllowedException("Say how you'd like to help.");
        if (note == null || note.trim().length() < 20 || note.length() > 1000) {
            throw new NotAllowedException("Write a short note, 20 to 1000 characters, so the founders know who you are and why.");
        }
        VentureInterest interest = interests.findByVentureIdAndFromId(ventureId, actor.id())
                .orElseGet(() -> new VentureInterest(ventureId, actor.id()));
        boolean first = interest.getId() == null;
        interest.say(actor.displayName(), actor.role(), kind, note);
        VentureInterest saved = interests.save(interest);
        if (first) {
            String how = switch (kind) {
                case FUNDING -> "funding";
                case MENTORING -> "mentoring";
                case PARTNERSHIP -> "a partnership";
                case HIRING_THEM -> "hiring your team for work";
            };
            notifier.send(venture.getFounderId(), actor.displayName() + " is interested in " + how + " for “" + venture.getName() + "”.",
                    "/ventures/" + ventureId + "#interest");
        }
        return saved;
    }

    // ---- Helpers ----

    private VentureCard card(Venture venture, Map<UUID, Reputation> reputations, Map<UUID, Set<UUID>> completed) {
        List<VentureMember> team = founders.findByVentureId(venture.getId()).stream()
                .filter(m -> m.getStatus() == VentureMember.Status.ACCEPTED)
                .sorted(Comparator.comparing((VentureMember m) -> !m.getUserId().equals(venture.getFounderId()))
                        .thenComparing(VentureMember::getJoinedAt, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        String projectTitle = projects.findById(venture.getProjectId()).map(Project::getTitle).orElse(null);

        List<Reputation> rated = team.stream().map(m -> reputations.get(m.getUserId()))
                .filter(r -> r != null && r.overall() != null).toList();
        int ratingCount = rated.stream().mapToInt(Reputation::ratingCount).sum();
        Double teamRating = rated.isEmpty() ? null
                : Math.round(rated.stream().mapToDouble(r -> r.overall() * r.ratingCount()).sum() / ratingCount * 10) / 10.0;
        int done = (int) team.stream().flatMap(m -> completed.getOrDefault(m.getUserId(), Set.of()).stream()).distinct().count();

        List<String> signals = new ArrayList<>();
        if (projectTitle != null) signals.add("Grew from “" + projectTitle + "”, delivered on Gummi");
        if (teamRating != null) signals.add("Team rated " + teamRating + " by teammates (" + ratingCount + (ratingCount == 1 ? " rating)" : " ratings)"));
        signals.add(team.size() == 1 ? "1 founder" : team.size() + " founders");
        if (done > 0) signals.add(done == 1 ? "1 completed project between them" : done + " completed projects between them");

        int trust = (teamRating == null ? 0 : (int) Math.round((teamRating - 3) * 15)) + Math.min(ratingCount, 10)
                + Math.min(done, 10) * 3 + team.size() * 2 + venture.getStage().ordinal() * 3;
        return new VentureCard(venture, team, projectTitle, teamRating, ratingCount, done, signals, trust);
    }

    /** The completed projects each person was on the team of, so a shared project counts once. */
    private Map<UUID, Set<UUID>> completedProjectsByPerson() {
        Set<UUID> done = projects.findByStatusOrderByCreatedAtDesc(ProjectStatus.COMPLETED).stream()
                .map(Project::getId).collect(Collectors.toSet());
        return projectMembers.findByStatus(MemberStatus.ACCEPTED).stream()
                .filter(m -> done.contains(m.getProjectId()))
                .collect(Collectors.groupingBy(ProjectMember::getUserId, Collectors.mapping(ProjectMember::getProjectId, Collectors.toSet())));
    }

    private void apply(Venture venture, VentureRequest request) {
        List<String> careers = request.careers() == null ? List.of() : request.careers().stream().distinct().toList();
        for (String career : careers) {
            if (!TeamMatching.CAREERS.containsKey(career)) throw new NotAllowedException("Choose fields from the list.");
        }
        String website = request.website() == null ? null : request.website().trim();
        if (website != null && !website.isEmpty()) {
            try {
                URI uri = new URI(website);
                if (!"https".equalsIgnoreCase(uri.getScheme()) && !"http".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
                    throw new NotAllowedException("The website should start with https://");
                }
            } catch (java.net.URISyntaxException e) {
                throw new NotAllowedException("That website address doesn't look right.");
            }
        }
        String currency = request.fundingCurrency() == null ? "USD" : request.fundingCurrency().trim().toUpperCase();
        if (request.seekingFunding() && request.fundingAmount() != null && !CURRENCIES.contains(currency)) {
            throw new NotAllowedException("Ask in US dollars or Rwandan francs.");
        }
        venture.describe(request.name(), request.tagline(), request.story(), careers, request.stage(), website, request.lookingFor());
        venture.fundingAsk(request.seekingFunding(), request.fundingAmount(), currency, request.fundingUse());
    }

    private Venture find(UUID ventureId) {
        return ventures.findById(ventureId).orElseThrow(() -> new NotFoundException("We couldn't find that venture."));
    }

    private Venture requireFounder(UUID ventureId, Actor actor) {
        Venture venture = find(ventureId);
        if (!venture.getFounderId().equals(actor.id())) throw new NotAllowedException("Only the founder can change this venture.");
        return venture;
    }
}
