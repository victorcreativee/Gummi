package com.gummi.project.service;

import com.gummi.project.dto.CollaborationRecord;
import com.gummi.project.model.*;
import com.gummi.project.repository.ProjectMemberRepository;
import com.gummi.project.repository.ProjectRepository;
import com.gummi.project.repository.ProjectTaskRepository;
import com.gummi.project.repository.TeammateRatingRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Builds a person's collaboration record from their projects, team-room tasks and teammate ratings. */
@Service
public class CollaborationRecords {

    static final ZoneId KIGALI = ZoneId.of("Africa/Kigali");
    /** Fewer dated tasks than this and an on-time rate says more about luck than habit. */
    static final int MIN_DATED_TASKS = 3;
    static final int MIN_RATED_PROJECTS_FOR_TREND = 3;
    /** How far a dimension must sit from the person's own average to count as a strength or a gap. */
    static final double STANDS_OUT = 0.3;

    private final ProjectRepository projects;
    private final ProjectMemberRepository members;
    private final ProjectTaskRepository tasks;
    private final TeammateRatingRepository ratings;

    public CollaborationRecords(ProjectRepository projects, ProjectMemberRepository members,
                                ProjectTaskRepository tasks, TeammateRatingRepository ratings) {
        this.projects = projects;
        this.members = members;
        this.tasks = tasks;
        this.ratings = ratings;
    }

    public CollaborationRecord of(UUID userId) {
        Set<UUID> mine = members.findByUserIdAndStatus(userId, MemberStatus.ACCEPTED).stream()
                .map(ProjectMember::getProjectId).collect(Collectors.toSet());
        List<Project> joined = mine.isEmpty() ? List.of() : projects.findByIdInOrderByCreatedAtDesc(mine);
        List<Project> completed = joined.stream().filter(p -> p.getStatus() == ProjectStatus.COMPLETED).toList();
        int led = (int) completed.stream().filter(p -> userId.equals(p.getOwnerId())).count();
        int active = (int) joined.stream().filter(p -> p.getStatus() != ProjectStatus.COMPLETED).count();

        // Teammates on finished projects, and how many of them came back for another one.
        Map<UUID, Long> sharedProjects = completed.isEmpty() ? Map.of()
                : members.findByProjectIdInAndStatus(completed.stream().map(Project::getId).toList(), MemberStatus.ACCEPTED).stream()
                .filter(m -> !m.getUserId().equals(userId))
                .collect(Collectors.groupingBy(ProjectMember::getUserId, Collectors.counting()));
        int workedAgain = (int) sharedProjects.values().stream().filter(n -> n >= 2).count();

        // Team-room work they finished, and whether it landed by its due date (Kigali time).
        List<ProjectTask> done = tasks.findByDoneById(userId).stream()
                .filter(t -> t.getStatus() == ProjectTask.Status.DONE && t.getDoneAt() != null).toList();
        List<ProjectTask> dated = done.stream().filter(t -> t.getDueOn() != null).toList();
        long onTime = dated.stream().filter(t -> !LocalDate.ofInstant(t.getDoneAt(), KIGALI).isAfter(t.getDueOn())).count();
        Double onTimeRate = dated.size() < MIN_DATED_TASKS ? null : round2((double) onTime / dated.size());

        List<TeammateRating> received = ratings.findByRateeId(userId);
        Double recent = null, earlier = null;
        Map<UUID, List<TeammateRating>> byProject = received.stream().collect(Collectors.groupingBy(TeammateRating::getProjectId));
        if (byProject.size() >= MIN_RATED_PROJECTS_FOR_TREND) {
            // Order rated projects by when their ratings arrived.
            List<List<TeammateRating>> ordered = byProject.values().stream()
                    .sorted(Comparator.comparing((List<TeammateRating> l) -> l.stream().map(TeammateRating::getCreatedAt).max(Instant::compareTo).orElseThrow()).reversed())
                    .toList();
            recent = round1(averageOverall(ordered.subList(0, 2).stream().flatMap(List::stream).toList()));
            earlier = round1(averageOverall(ordered.subList(2, ordered.size()).stream().flatMap(List::stream).toList()));
        }

        String strongest = null, weakest = null;
        if (received.size() >= 2) {
            Map<String, Double> dims = new LinkedHashMap<>();
            dims.put("reliability", avg(received, TeammateRating::getReliability));
            dims.put("contribution", avg(received, TeammateRating::getContribution));
            dims.put("communication", avg(received, TeammateRating::getCommunication));
            dims.put("delivery", avg(received, TeammateRating::getDelivery));
            double mean = dims.values().stream().mapToDouble(Double::doubleValue).average().orElse(0);
            var top = dims.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow();
            var low = dims.entrySet().stream().min(Map.Entry.comparingByValue()).orElseThrow();
            if (top.getValue() - mean >= STANDS_OUT) strongest = top.getKey();
            if (mean - low.getValue() >= STANDS_OUT) weakest = low.getKey();
        }

        return new CollaborationRecord(completed.size(), led, active, sharedProjects.size(), workedAgain,
                done.size(), dated.size(), onTimeRate, recent, earlier, strongest, weakest);
    }

    private static double averageOverall(List<TeammateRating> list) {
        return list.stream().mapToDouble(r -> (r.getReliability() + r.getContribution() + r.getCommunication() + r.getDelivery()) / 4.0)
                .average().orElse(0);
    }

    private static double avg(List<TeammateRating> list, Function<TeammateRating, Integer> f) {
        return list.stream().mapToInt(f::apply).average().orElse(0);
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
