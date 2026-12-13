package com.gummi.opportunity.controller;

import com.gummi.opportunity.dto.ActorRequest;
import com.gummi.opportunity.dto.DeskRequests;
import com.gummi.opportunity.dto.HiringDesk;
import com.gummi.opportunity.model.ApplicantNote;
import com.gummi.opportunity.service.HiringDeskService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** The poster's hiring desk. Everything here is private, so every route is POST. */
@RestController
@RequestMapping("/api/hiring")
public class HiringDeskController {

    private final HiringDeskService desk;

    public HiringDeskController(HiringDeskService desk) {
        this.desk = desk;
    }

    @PostMapping("/desk")
    public HiringDesk desk(@Valid @RequestBody ActorRequest request) {
        return desk.desk(request.actor());
    }

    @PostMapping("/opportunities/{opportunityId}/notes")
    public Map<UUID, ApplicantNote> notes(@PathVariable UUID opportunityId, @Valid @RequestBody ActorRequest request) {
        return desk.notesFor(opportunityId, request.actor());
    }

    @PostMapping("/applications/{applicationId}/note")
    public ApplicantNote saveNote(@PathVariable UUID applicationId, @Valid @RequestBody DeskRequests.Note request) {
        return desk.saveNote(applicationId, request);
    }
}
