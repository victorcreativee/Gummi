package com.gummi.user.controller;

import com.gummi.user.service.DeadlineReminders;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/** For operators and tests only: the gateway has no route to /internal. Runs the hourly check now. */
@RestController
public class InternalReminderController {

    private final DeadlineReminders reminders;

    public InternalReminderController(DeadlineReminders reminders) {
        this.reminders = reminders;
    }

    @PostMapping("/internal/reminders/deadlines")
    public Map<String, Integer> run() {
        return Map.of("sent", reminders.remind());
    }
}
