package com.gummi.opportunity.controller;

import com.gummi.opportunity.dto.ActorRequest;
import com.gummi.opportunity.dto.MyTalent;
import com.gummi.opportunity.dto.TalentRequests;
import com.gummi.opportunity.model.TalentInvite;
import com.gummi.opportunity.model.TalentList;
import com.gummi.opportunity.model.TalentPick;
import com.gummi.opportunity.service.TalentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/** Every route is POST: the lists and invitations are private to the poster. */
@RestController
@RequestMapping("/api/hiring")
public class TalentController {

    private final TalentService talent;

    public TalentController(TalentService talent) {
        this.talent = talent;
    }

    @PostMapping("/mine")
    public MyTalent mine(@Valid @RequestBody ActorRequest request) {
        return talent.mine(request.actor());
    }

    @PostMapping("/lists")
    public TalentList createList(@Valid @RequestBody TalentRequests.NewList request) {
        return talent.createList(request);
    }

    @PostMapping("/lists/{listId}/remove")
    public Map<String, Boolean> removeList(@PathVariable UUID listId, @Valid @RequestBody ActorRequest request) {
        talent.removeList(listId, request.actor());
        return Map.of("removed", true);
    }

    @PostMapping("/lists/{listId}/picks")
    public TalentPick savePick(@PathVariable UUID listId, @Valid @RequestBody TalentRequests.Pick request) {
        return talent.savePick(listId, request);
    }

    @PostMapping("/lists/{listId}/picks/remove")
    public Map<String, Boolean> removePick(@PathVariable UUID listId, @Valid @RequestBody TalentRequests.Unpick request) {
        talent.removePick(listId, request);
        return Map.of("removed", true);
    }

    @PostMapping("/invites")
    public TalentInvite invite(@Valid @RequestBody TalentRequests.Invite request) {
        return talent.invite(request);
    }
}
