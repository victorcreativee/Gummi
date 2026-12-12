package com.gummi.project.service;

import com.gummi.project.dto.*;
import com.gummi.project.model.*;
import com.gummi.project.repository.ProjectMemberRepository;
import com.gummi.project.repository.ProjectRepository;
import com.gummi.project.repository.TeammateRatingRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

@Service
public class ProjectService {

    private static final Set<String> STARTER_ROLES = Set.of("MEMBER", "EXPERT", "ORGANIZATION");
    private static final Set<String> JOINER_ROLES = Set.of("MEMBER", "EXPERT");

    private final ProjectRepository projects;
    private final ProjectMemberRepository members;
    private final TeammateRatingRepository ratings;
    private final Notifier notifier;
    private final ProfessionalClient professionals;
    private final MatchClient matchClient;

    public ProjectService(
            ProjectRepository projects,
            ProjectMemberRepository members,
            TeammateRatingRepository ratings,
            Notifier notifier,
            ProfessionalClient professionals,
            MatchClient matchClient
    ) {
        this.matchClient = matchClient;
        this.projects = projects;
        this.members = members;
        this.ratings = ratings;
        this.notifier = notifier;
        this.professionals = professionals;
    }

    /** Joining Gummi is free; taking part takes the evaluator's pass in a career. */
    private void requireProfessional(Actor actor, String action) {
        if ("MEMBER".equals(actor.role()) && professionals.careersOf(actor.id()).isEmpty()) {
            throw new NotAllowedException("Become a Professional first, then you can " + action + ".");
        }
    }

    @Transactional
    public Project createProject(CreateProjectRequest request) {
        Actor actor = request.actor();
        if (!STARTER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Projects are started by Members, Experts and Organizations.");
        }
        requireProfessional(actor, "start a project");
        refreshIdentity(actor);

        Project project = new Project();
        project.setTitle(request.title());
        project.setDescription(request.description());
        project.setNeededRoles(request.neededRoles());
        project.setCareers(careers(request.careers()));
        project.setTeamSize(request.teamSize());
        project.setOwnerId(actor.id());
        project.setOwnerName(actor.displayName());
        project.setOwnerRole(actor.role());
        projects.save(project);

        ProjectMember lead = new ProjectMember();
        lead.setProjectId(project.getId());
        lead.setUserId(actor.id());
        lead.setName(actor.displayName());
        lead.setUserRole(actor.role());
        lead.setTeamRole(request.leadRole() == null || request.leadRole().isBlank()
                ? ("ORGANIZATION".equals(actor.role()) ? "Sponsor" : "Lead")
                : request.leadRole());
        lead.accept();
        members.save(lead);

        return project.withMemberCount(1);
    }

    public List<Project> getProjects(ProjectStatus status) {
        List<Project> found = status == null
                ? projects.findAllByOrderByCreatedAtDesc()
                : projects.findByStatusOrderByCreatedAtDesc(status);
        return withCounts(found);
    }

    public Project getProject(UUID projectId) {
        Project project = projects.findById(projectId)
                .orElseThrow(() -> new NotFoundException("We couldn't find that project."));
        return project.withMemberCount((int) members.countByProjectIdAndStatus(projectId, MemberStatus.ACCEPTED));
    }

    /** The team first, in the order they joined, then open requests. Declined requests and invites aren't shown. */
    public List<ProjectMember> getMembers(UUID projectId) {
        getProject(projectId);
        return members.findByProjectId(projectId).stream()
                .filter(m -> m.getStatus() == MemberStatus.ACCEPTED || m.getStatus() == MemberStatus.REQUESTED)
                .sorted(Comparator
                        .comparing((ProjectMember m) -> m.getStatus() == MemberStatus.ACCEPTED ? 0 : 1)
                        .thenComparing(m -> Optional.ofNullable(m.getJoinedAt()).orElse(m.getRequestedAt()),
                                Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    public List<Project> getUserProjects(UUID userId) {
        Set<UUID> ids = members.findByUserIdAndStatus(userId, MemberStatus.ACCEPTED).stream()
                .map(ProjectMember::getProjectId)
                .collect(Collectors.toSet());
        return ids.isEmpty() ? List.of() : withCounts(projects.findByIdInOrderByCreatedAtDesc(ids));
    }

    @Transactional
    public ProjectMember requestToJoin(UUID projectId, JoinRequest request) {
        Actor actor = request.actor();
        Project project = getProject(projectId);

        if (!JOINER_ROLES.contains(actor.role())) {
            throw new NotAllowedException("Teams are joined by Members and Experts.");
        }
        if (project.getStatus() != ProjectStatus.LOOKING_FOR_MEMBERS) {
            throw new NotAllowedException("This team isn't taking new members.");
        }
        if (project.getMemberCount() >= project.getTeamSize()) {
            throw new NotAllowedException("This team is full.");
        }

        Optional<ProjectMember> existing = members.findByProjectIdAndUserId(projectId, actor.id());
        if (existing.isPresent()) {
            throw new NotAllowedException(switch (existing.get().getStatus()) {
                case ACCEPTED -> "You're already on this team.";
                case REQUESTED -> "You've already asked to join. The lead will reply.";
                case INVITED -> "The lead has already invited you. Answer the invite on this page.";
                case DECLINED -> existing.get().getJoinedAt() != null
                        ? "The lead took you off this team."
                        : "The lead has already answered your request.";
            });
        }
        requireProfessional(actor, "join a team");
        refreshIdentity(actor);

        ProjectMember member = new ProjectMember();
        member.setProjectId(projectId);
        member.setUserId(actor.id());
        member.setName(actor.displayName());
        member.setUserRole(actor.role());
        member.setTeamRole(request.teamRole());
        member.setNote(request.note());
        member.request();
        ProjectMember saved = members.save(member);
        notifier.send(project.getOwnerId(),
                actor.displayName() + " asked to join “" + project.getTitle() + "” as " + request.teamRole().trim() + ".",
                linkTo(project));
        return saved;
    }

    /** The lead can change the pitch and team size until the project is completed. */
    @Transactional
    public Project updateProject(UUID projectId, UpdateProjectRequest request) {
        Project project = requireLead(projectId, request.actor());
        if (project.getStatus() == ProjectStatus.COMPLETED) {
            throw new NotAllowedException("A completed project can't be edited.");
        }
        if (request.teamSize() < project.getMemberCount()) {
            throw new NotAllowedException("The team already has " + project.getMemberCount()
                    + " people, so the size can't be smaller than that.");
        }
        project.setTitle(request.title());
        project.setDescription(request.description());
        project.setNeededRoles(request.neededRoles());
        if (request.careers() != null) project.setCareers(careers(request.careers()));
        project.setTeamSize(request.teamSize());
        return projects.save(project).withMemberCount(project.getMemberCount());
    }

    /** The viewer's own place on a project, including a declined request, which the public team list hides. */
    public Optional<ProjectMember> getMembership(UUID projectId, UUID userId) {
        getProject(projectId);
        return members.findByProjectIdAndUserId(projectId, userId);
    }

    /**
     * Withdraw a request, or leave the team. Leaving is closed once the project is completed,
     * because teammate ratings depend on who was on it. The lead can't leave their own project.
     */
    @Transactional
    public void leave(UUID projectId, Actor actor) {
        Project project = getProject(projectId);
        if (actor.id().equals(project.getOwnerId())) {
            throw new NotAllowedException("The lead can't leave their own project.");
        }
        ProjectMember member = members.findByProjectIdAndUserId(projectId, actor.id())
                .filter(m -> m.getStatus() != MemberStatus.DECLINED)
                .orElseThrow(() -> new NotFoundException("You're not on this team."));
        if (member.getStatus() == MemberStatus.ACCEPTED && project.getStatus() == ProjectStatus.COMPLETED) {
            throw new NotAllowedException("This project is completed, so its team is final.");
        }
        if (member.getStatus() == MemberStatus.ACCEPTED) {
            notifier.send(project.getOwnerId(), actor.displayName() + " left “" + project.getTitle() + "”.", linkTo(project));
        }
        members.delete(member);
    }

    /** The lead can take someone off the team before the project is completed. */
    @Transactional
    public void removeMember(UUID projectId, UUID memberId, Actor actor) {
        Project project = requireLead(projectId, actor);
        ProjectMember member = members.findById(memberId)
                .filter(m -> m.getProjectId().equals(projectId)
                        && (m.getStatus() == MemberStatus.ACCEPTED || m.getStatus() == MemberStatus.INVITED))
                .orElseThrow(() -> new NotFoundException("We couldn't find that teammate."));
        if (member.getStatus() == MemberStatus.INVITED) {
            // Taking back an invite leaves no trace, so they can still ask to join later.
            members.delete(member);
            return;
        }
        if (member.getUserId().equals(project.getOwnerId())) {
            throw new NotAllowedException("The lead can't be removed.");
        }
        if (project.getStatus() == ProjectStatus.COMPLETED) {
            throw new NotAllowedException("This project is completed, so its team is final.");
        }
        member.remove();
        members.save(member);
        notifier.send(member.getUserId(), "You were taken off the team for “" + project.getTitle() + "”.", linkTo(project));
    }

    @Transactional
    public ProjectMember decide(UUID projectId, UUID memberId, DecisionRequest request) {
        Project project = requireLead(projectId, request.actor());
        ProjectMember member = members.findById(memberId)
                .filter(m -> m.getProjectId().equals(projectId))
                .orElseThrow(() -> new NotFoundException("We couldn't find that request."));

        if (member.getStatus() != MemberStatus.REQUESTED) {
            throw new NotAllowedException("This request has already been answered.");
        }
        if (request.accept()) {
            if (project.getMemberCount() >= project.getTeamSize()) {
                throw new NotAllowedException("The team is full. Raise the team size or decline.");
            }
            member.accept();
        } else {
            member.decline();
        }
        notifier.send(member.getUserId(), request.accept()
                        ? "You're on the team for “" + project.getTitle() + "”."
                        : "The lead didn't take your request for “" + project.getTitle() + "” this time.",
                linkTo(project));
        return members.save(member);
    }

    @Transactional
    public Project setStatus(UUID projectId, StatusRequest request) {
        Project project = requireLead(projectId, request.actor());

        if (project.getStatus() == ProjectStatus.COMPLETED) {
            throw new NotAllowedException("A completed project can't be reopened.");
        }
        if (request.status() == ProjectStatus.COMPLETED) {
            if (project.getMemberCount() < 2) {
                throw new NotAllowedException("A project needs at least two teammates to be completed.");
            }
            // Nobody else can join now; close any open requests.
            members.findByProjectIdAndStatus(projectId, MemberStatus.REQUESTED).forEach(ProjectMember::decline);
            members.deleteAll(members.findByProjectIdAndStatus(projectId, MemberStatus.INVITED));
            members.findByProjectIdAndStatus(projectId, MemberStatus.ACCEPTED).stream()
                    .filter(m -> !m.getUserId().equals(project.getOwnerId()))
                    .forEach(m -> notifier.send(m.getUserId(),
                            "“" + project.getTitle() + "” is complete. Rate your teammates.",
                            linkTo(project) + "#team"));
        }
        project.setStatus(request.status());
        return projects.save(project).withMemberCount(project.getMemberCount());
    }

    @Transactional
    public RatingPair rate(UUID projectId, RatingRequest request) {
        Actor actor = request.actor();
        Project project = getProject(projectId);

        if (project.getStatus() != ProjectStatus.COMPLETED) {
            throw new NotAllowedException("Teammates are rated once the project is completed.");
        }
        if (actor.id().equals(request.rateeId())) {
            throw new NotAllowedException("You can't rate yourself.");
        }
        if (!isTeammate(projectId, actor.id())) {
            throw new NotAllowedException("Only people on the team can rate teammates.");
        }
        if (!isTeammate(projectId, request.rateeId())) {
            throw new NotAllowedException("That person wasn't on this team.");
        }
        if (ratings.existsByProjectIdAndRaterIdAndRateeId(projectId, actor.id(), request.rateeId())) {
            throw new NotAllowedException("You've already rated this teammate.");
        }

        ratings.save(new TeammateRating(projectId, actor.id(), request.rateeId(),
                request.reliability(), request.contribution(), request.communication(), request.delivery()));
        return new RatingPair(actor.id(), request.rateeId());
    }

    public List<RatingPair> getRatingProgress(UUID projectId) {
        getProject(projectId);
        return ratings.findByProjectId(projectId).stream()
                .map(r -> new RatingPair(r.getRaterId(), r.getRateeId()))
                .toList();
    }

    public Reputation getReputation(UUID userId) {
        return reputationOf(ratings.findByRateeId(userId));
    }

    /** Everyone who has been rated, with their reputation, for Explore. */
    public Map<UUID, Reputation> getReputations() {
        return ratings.findAll().stream()
                .collect(Collectors.groupingBy(TeammateRating::getRateeId))
                .entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getKey, e -> reputationOf(e.getValue())));
    }

    static Reputation reputationOf(List<TeammateRating> received) {
        if (received.isEmpty()) {
            return new Reputation(0, 0, null, null, null, null, null);
        }
        double reliability = average(received, TeammateRating::getReliability);
        double contribution = average(received, TeammateRating::getContribution);
        double communication = average(received, TeammateRating::getCommunication);
        double delivery = average(received, TeammateRating::getDelivery);
        int projectCount = (int) received.stream().map(TeammateRating::getProjectId).distinct().count();

        return new Reputation(
                received.size(),
                projectCount,
                round(reliability),
                round(contribution),
                round(communication),
                round(delivery),
                round((reliability + contribution + communication + delivery) / 4)
        );
    }

    private static double average(List<TeammateRating> ratings, ToIntFunction<TeammateRating> score) {
        return ratings.stream().mapToInt(score).average().orElse(0);
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private static final int MAX_OPEN_INVITES = 5;

    /**
     * The lead asks a proven person to join. They must be a Professional in a field the team needs
     * (or any field, if the team hasn't said). Open invites are capped by the seats left, and at five.
     */
    @Transactional
    public ProjectMember invite(UUID projectId, InviteRequest request) {
        Project project = requireLead(projectId, request.actor());
        if (project.getStatus() != ProjectStatus.LOOKING_FOR_MEMBERS) {
            throw new NotAllowedException("Open the project to new members before inviting anyone.");
        }
        if (request.userId().equals(project.getOwnerId())) {
            throw new NotAllowedException("You're already leading this team.");
        }
        long open = members.countByProjectIdAndStatus(projectId, MemberStatus.INVITED);
        int seatsLeft = project.getTeamSize() - project.getMemberCount();
        if (seatsLeft <= 0) throw new NotAllowedException("The team is full. Raise the team size to invite someone.");
        if (open >= Math.min(seatsLeft, MAX_OPEN_INVITES)) {
            throw new NotAllowedException("You have " + open + " invites waiting for an answer. Wait for replies, or take one back.");
        }
        members.findByProjectIdAndUserId(projectId, request.userId()).ifPresent(existing -> {
            throw new NotAllowedException(switch (existing.getStatus()) {
                case ACCEPTED -> "They're already on the team.";
                case REQUESTED -> "They've already asked to join. Answer their request instead.";
                case INVITED -> "You've already invited them.";
                case DECLINED -> "They can't be invited again to this team.";
            });
        });
        List<String> theirs = professionals.careersOf(request.userId());
        boolean fits = project.getCareers().isEmpty() ? !theirs.isEmpty() : theirs.stream().anyMatch(project.getCareers()::contains);
        if (!fits) throw new NotAllowedException("Only Professionals in the fields this team needs can be invited.");

        ProjectMember invite = new ProjectMember();
        invite.setProjectId(projectId);
        invite.setUserId(request.userId());
        invite.setName(nameOf(request.userId()));
        invite.setUserRole("MEMBER");
        invite.setTeamRole(request.teamRole());
        invite.setNote(request.note());
        invite.invite();
        ProjectMember saved = members.save(invite);
        notifier.send(request.userId(), request.actor().displayName() + " invited you to join “" + project.getTitle()
                + "” as " + request.teamRole().trim() + ".", linkTo(project));
        return saved;
    }

    /** The invited person says yes, joining at once if there's still a seat, or no, which leaves no trace. */
    @Transactional
    public ProjectMember answerInvite(UUID projectId, DecisionRequest request) {
        Actor actor = request.actor();
        Project project = getProject(projectId);
        ProjectMember invite = members.findByProjectIdAndUserId(projectId, actor.id())
                .filter(m -> m.getStatus() == MemberStatus.INVITED)
                .orElseThrow(() -> new NotFoundException("This invite is no longer open."));
        refreshIdentity(actor);
        if (!request.accept()) {
            members.delete(invite);
            notifier.send(project.getOwnerId(), actor.displayName() + " said no thanks to joining “" + project.getTitle() + "”.",
                    linkTo(project));
            return invite;
        }
        if (project.getStatus() != ProjectStatus.LOOKING_FOR_MEMBERS) {
            throw new NotAllowedException("This team isn't taking new members any more.");
        }
        if (project.getMemberCount() >= project.getTeamSize()) {
            throw new NotAllowedException("The team filled up before you answered.");
        }
        invite.setName(actor.displayName());
        invite.setUserRole(actor.role());
        invite.accept();
        notifier.send(project.getOwnerId(), actor.displayName() + " accepted your invite and joined “" + project.getTitle() + "”.",
                linkTo(project));
        return members.save(invite);
    }

    /** For team matching, which only reads: the project, if this person leads it. */
    public Project requireLeadOf(UUID projectId, Actor actor) {
        Project project = getProject(projectId);
        if (!actor.id().equals(project.getOwnerId())) {
            throw new NotAllowedException("Only the project lead can do that.");
        }
        return project;
    }

    /** Their name as it appears on their work; it's refreshed from their login when they answer. */
    private String nameOf(UUID userId) {
        try {
            return matchClient.proofs(List.of(userId)).stream().map(MatchClient.ProofLine::ownerName)
                    .filter(Objects::nonNull).findFirst().orElse("Gummi member");
        } catch (RuntimeException e) {
            return "Gummi member";
        }
    }

    private static List<String> careers(List<String> chosen) {
        if (chosen == null) return List.of();
        List<String> clean = chosen.stream().filter(Objects::nonNull).map(String::trim).distinct().toList();
        for (String career : clean) {
            if (!TeamMatching.CAREERS.containsKey(career)) throw new NotAllowedException("Choose fields from the list.");
        }
        return clean;
    }

    private Project requireLead(UUID projectId, Actor actor) {
        Project project = getProject(projectId);
        if (!actor.id().equals(project.getOwnerId())) {
            throw new NotAllowedException("Only the project lead can do that.");
        }
        refreshIdentity(actor);
        // The bulk update above bypasses this already-loaded entity.
        project.setOwnerName(actor.displayName());
        return project;
    }

    private static String linkTo(Project project) {
        return "/projects/" + project.getId();
    }

    private boolean isTeammate(UUID projectId, UUID userId) {
        return members.findByProjectIdAndUserId(projectId, userId)
                .map(m -> m.getStatus() == MemberStatus.ACCEPTED)
                .orElse(false);
    }

    private void refreshIdentity(Actor actor) {
        if (actor.name() == null || actor.name().isBlank()) return;
        members.refreshIdentity(actor.id(), actor.displayName(), actor.role());
        projects.refreshOwnerName(actor.id(), actor.displayName());
    }

    private List<Project> withCounts(List<Project> found) {
        Map<UUID, Long> counts = members.countByProject(MemberStatus.ACCEPTED).stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> (Long) row[1]));
        found.forEach(p -> p.withMemberCount(counts.getOrDefault(p.getId(), 0L).intValue()));
        return found;
    }
}
