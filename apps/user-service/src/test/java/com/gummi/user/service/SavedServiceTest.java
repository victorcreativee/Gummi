package com.gummi.user.service;

import com.gummi.user.dto.SavedRequests;
import com.gummi.user.model.SavedItem;
import com.gummi.user.model.SavedKind;
import com.gummi.user.repository.SavedItemRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SavedServiceTest {

    private final UUID me = UUID.randomUUID();
    private final UUID target = UUID.randomUUID();
    private SavedItemRepository repo;
    private SavedService saved;

    @BeforeEach
    void setUp() {
        repo = mock(SavedItemRepository.class);
        saved = new SavedService(repo);
        when(repo.findByUserIdAndKindAndTargetId(any(), any(), any())).thenReturn(Optional.empty());
    }

    private SavedRequests.Item item(SavedKind kind, UUID id, String title) {
        return new SavedRequests.Item(me, kind, id, title);
    }

    @Test
    void theLinkIsBuiltFromTheKindAndIdAndTheTitleIsTidied() {
        saved.save(item(SavedKind.OPPORTUNITY, target, "  Junior   animator\n role "));
        verify(repo).save(argThat(s -> s.getTitle().equals("Junior animator role")
                && s.getLink().equals("/opportunities/" + target)));

        saved.save(item(SavedKind.PERSON, UUID.randomUUID(), "x".repeat(400)));
        verify(repo).save(argThat(s -> s.getTitle().length() == SavedService.MAX_TITLE && s.getTitle().endsWith("…")));
    }

    @Test
    void savingTwiceKeepsTheFirst() {
        when(repo.findByUserIdAndKindAndTargetId(me, SavedKind.CHALLENGE, target))
                .thenReturn(Optional.of(new SavedItem(me, SavedKind.CHALLENGE, target, "Logo sprint")));
        assertTrue(saved.save(item(SavedKind.CHALLENGE, target, "Other")).saved());
        verify(repo, never()).save(any());
    }

    @Test
    void thereIsACeilingAndNobodySavesThemselves() {
        when(repo.countByUserId(me)).thenReturn((long) SavedService.MAX_SAVED);
        assertThrows(IllegalArgumentException.class, () -> saved.save(item(SavedKind.PROOF, target, "Poster")));
        when(repo.countByUserId(me)).thenReturn(0L);
        assertThrows(IllegalArgumentException.class, () -> saved.save(item(SavedKind.PERSON, me, "Me")));
    }

    @Test
    void removingSomethingNotSavedIsFine() {
        assertFalse(saved.remove(item(SavedKind.VENTURE, target, null)).saved());
        verify(repo, never()).delete(any());
    }
}
