package com.gummi.learning.controller;

import com.gummi.learning.dto.ActorRequest;
import com.gummi.learning.dto.MentorRequests;
import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.MentorCheckIn;
import com.gummi.learning.model.Mentorship;
import com.gummi.learning.service.MentorService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/learn")
public class MentorController {

    private final MentorService mentors;

    public MentorController(MentorService mentors) {
        this.mentors = mentors;
    }

    @GetMapping("/mentors")
    public List<MentorService.OfferCard> list(@RequestParam(required = false) CareerCategory career) {
        return mentors.list(career);
    }

    @GetMapping("/mentors/{offerId}")
    public MentorService.OfferView offer(@PathVariable UUID offerId) {
        return mentors.offer(offerId);
    }

    @PostMapping("/mentors")
    public MentorService.OfferCard saveOffer(@Valid @RequestBody MentorRequests.Offer request) {
        return mentors.saveOffer(request);
    }

    @PostMapping("/mentors/{offerId}/ask")
    public Mentorship ask(@PathVariable UUID offerId, @Valid @RequestBody MentorRequests.Ask request) {
        return mentors.ask(offerId, request);
    }

    /** Private: the caller's mentoring, from both sides. */
    @PostMapping("/mentoring/mine")
    public MentorService.Mine mine(@Valid @RequestBody ActorRequest request) {
        return mentors.mine(request.actor());
    }

    @PostMapping("/mentoring/{id}")
    public MentorService.Detail detail(@PathVariable UUID id, @Valid @RequestBody ActorRequest request) {
        return mentors.detail(id, request.actorId());
    }

    @PostMapping("/mentoring/{id}/answer")
    public Mentorship answer(@PathVariable UUID id, @RequestBody Map<String, Object> body) {
        Object actorId = body.get("actorId");
        if (actorId == null) throw new com.gummi.learning.service.NotAllowedException("Log in again.");
        ActorRequest actor = new ActorRequest(UUID.fromString(actorId.toString()), (String) body.get("actorName"), (String) body.get("actorRole"));
        return mentors.answer(id, actor.actor(), Boolean.TRUE.equals(body.get("accept")));
    }

    @PostMapping("/mentoring/{id}/withdraw")
    public ResponseEntity<Void> withdraw(@PathVariable UUID id, @Valid @RequestBody ActorRequest request) {
        mentors.withdraw(id, request.actor());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/mentoring/{id}/checkins")
    public MentorCheckIn checkIn(@PathVariable UUID id, @Valid @RequestBody MentorRequests.Note request) {
        return mentors.checkIn(id, request);
    }

    @PostMapping("/mentoring/{id}/end")
    public Mentorship end(@PathVariable UUID id, @Valid @RequestBody MentorRequests.End request) {
        return mentors.end(id, request);
    }
}
