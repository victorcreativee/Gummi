package com.gummi.proof.service;

import com.gummi.proof.model.ProofSubmission;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class DuplicateCheckTest {

    private static final String WRITE_UP = "We rebuilt the checkout for small shops so the cart total stays pinned "
            + "above the mobile money prompt, which removed the doubt that made people abandon at the payment step "
            + "and lifted completed orders in the first two weeks";

    private ProofSubmission proof(UUID owner, String link, String description) {
        ProofSubmission proof = new ProofSubmission();
        proof.setUserId(owner);
        proof.setProofLink(link);
        proof.setDescription(description);
        try {
            Field id = ProofSubmission.class.getDeclaredField("id");
            id.setAccessible(true);
            id.set(proof, UUID.randomUUID());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        return proof;
    }

    @Test
    void sameLinkFromSomeoneElseIsFlagged() {
        ProofSubmission theirs = proof(UUID.randomUUID(), "https://www.figma.com/file/abc/", "Theirs");
        ProofSubmission mine = proof(UUID.randomUUID(), "http://figma.com/file/abc", "Mine");
        DuplicateCheck.Match match = DuplicateCheck.find(mine, List.of(theirs)).orElseThrow();
        assertEquals(theirs.getId(), match.proofId());
        assertEquals(DuplicateCheck.SAME_LINK, match.reason());
    }

    @Test
    void reusingYourOwnLinkIsFine() {
        UUID me = UUID.randomUUID();
        ProofSubmission earlier = proof(me, "https://figma.com/file/abc", WRITE_UP);
        assertTrue(DuplicateCheck.find(proof(me, "https://figma.com/file/abc", WRITE_UP), List.of(earlier)).isEmpty());
    }

    @Test
    void nearCopyOfSomeoneElsesWriteUpIsFlagged() {
        ProofSubmission theirs = proof(UUID.randomUUID(), null, WRITE_UP);
        ProofSubmission mine = proof(UUID.randomUUID(), "https://mine.example", WRITE_UP.replace("two weeks", "month"));
        assertEquals(DuplicateCheck.SIMILAR_TEXT, DuplicateCheck.find(mine, List.of(theirs)).orElseThrow().reason());
    }

    @Test
    void differentWorkAndShortTextAreNotFlagged() {
        ProofSubmission theirs = proof(UUID.randomUUID(), null, WRITE_UP);
        ProofSubmission different = proof(UUID.randomUUID(), null, "A photo series on Kigali markets at dawn, shot on "
                + "one prime lens to keep the colours honest and the people unposed, printed small for a cafe wall.");
        ProofSubmission tiny = proof(UUID.randomUUID(), null, "A checkout redesign.");
        assertTrue(DuplicateCheck.find(different, List.of(theirs)).isEmpty());
        assertTrue(DuplicateCheck.find(tiny, List.of(proof(UUID.randomUUID(), null, "A checkout redesign."))).isEmpty());
    }
}
