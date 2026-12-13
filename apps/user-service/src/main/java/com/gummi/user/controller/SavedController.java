package com.gummi.user.controller;

import com.gummi.user.dto.SavedRequests;
import com.gummi.user.model.SavedItem;
import com.gummi.user.service.SavedService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Someone's own saved list. Private, so every route is POST. */
@RestController
@RequestMapping("/api/saved")
public class SavedController {

    private final SavedService saved;

    public SavedController(SavedService saved) {
        this.saved = saved;
    }

    @PostMapping
    public List<SavedItem> mine(@Valid @RequestBody SavedRequests.Mine request) {
        return saved.mine(request.userId());
    }

    @PostMapping("/status")
    public SavedRequests.Status status(@Valid @RequestBody SavedRequests.Item request) {
        return saved.status(request);
    }

    @PostMapping("/save")
    public SavedRequests.Status save(@Valid @RequestBody SavedRequests.Item request) {
        return saved.save(request);
    }

    @PostMapping("/remove")
    public SavedRequests.Status remove(@Valid @RequestBody SavedRequests.Item request) {
        return saved.remove(request);
    }
}
