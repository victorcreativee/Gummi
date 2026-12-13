package com.gummi.project.controller;

import com.gummi.project.repository.ProjectRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** For the admin pulse only: when things happened, never who. The gateway has no public route to /internal. */
@RestController
public class InternalPulseController {

    private final ProjectRepository projects;

    public InternalPulseController(ProjectRepository projects) {
        this.projects = projects;
    }

    @GetMapping("/internal/pulse")
    public Map<String, List<Instant>> pulse(@RequestParam Instant since) {
        Map<String, List<Instant>> times = new LinkedHashMap<>();
        times.put("projectsStarted", projects.startedSince(since));
        times.put("projectsFinished", projects.finishedSince(since));
        return times;
    }
}
