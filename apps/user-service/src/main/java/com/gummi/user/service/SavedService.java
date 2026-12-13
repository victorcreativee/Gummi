package com.gummi.user.service;

import com.gummi.user.dto.SavedRequests;
import com.gummi.user.model.SavedItem;
import com.gummi.user.repository.SavedItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

/** A private list of things to come back to: roles, challenges, teams, sessions, proofs and people. */
@Service
public class SavedService {

    static final int MAX_SAVED = 300;
    static final int MAX_TITLE = 160;

    private final SavedItemRepository saved;

    public SavedService(SavedItemRepository saved) {
        this.saved = saved;
    }

    public List<SavedItem> mine(UUID userId) {
        return saved.findByUserIdOrderBySavedAtDesc(userId);
    }

    public SavedRequests.Status status(SavedRequests.Item request) {
        return new SavedRequests.Status(
                saved.findByUserIdAndKindAndTargetId(request.userId(), request.kind(), request.targetId()).isPresent());
    }

    /** Saving twice is harmless: it keeps the first. */
    @Transactional
    public SavedRequests.Status save(SavedRequests.Item request) {
        if (saved.findByUserIdAndKindAndTargetId(request.userId(), request.kind(), request.targetId()).isPresent()) {
            return new SavedRequests.Status(true);
        }
        if (request.kind() == com.gummi.user.model.SavedKind.PERSON && request.targetId().equals(request.userId())) {
            throw new IllegalArgumentException("You can't save yourself.");
        }
        if (saved.countByUserId(request.userId()) >= MAX_SAVED) {
            throw new IllegalArgumentException("You've saved " + MAX_SAVED + " things. Remove some to save more.");
        }
        saved.save(new SavedItem(request.userId(), request.kind(), request.targetId(), clean(request.title())));
        return new SavedRequests.Status(true);
    }

    @Transactional
    public SavedRequests.Status remove(SavedRequests.Item request) {
        saved.findByUserIdAndKindAndTargetId(request.userId(), request.kind(), request.targetId())
                .ifPresent(saved::delete);
        return new SavedRequests.Status(false);
    }

    private static String clean(String title) {
        String text = title == null ? "" : title.strip().replaceAll("\\s+", " ");
        if (text.isEmpty()) return "Untitled";
        return text.length() > MAX_TITLE ? text.substring(0, MAX_TITLE - 1) + "…" : text;
    }
}
