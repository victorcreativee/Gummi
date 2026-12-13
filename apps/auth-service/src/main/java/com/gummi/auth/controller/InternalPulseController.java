package com.gummi.auth.controller;

import com.gummi.auth.repository.UserRepository;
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

    private final UserRepository users;

    public InternalPulseController(UserRepository users) {
        this.users = users;
    }

    @GetMapping("/internal/pulse")
    public Map<String, List<Instant>> pulse(@RequestParam Instant since) {
        Map<String, List<Instant>> times = new LinkedHashMap<>();
        times.put("joined", users.joinedSince(since));
        return times;
    }
}
