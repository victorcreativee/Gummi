package com.gummi.learning.service;

import com.gummi.learning.dto.Actor;
import com.gummi.learning.dto.MentorRequests;
import com.gummi.learning.model.CareerCategory;
import com.gummi.learning.model.MentorOffer;
import com.gummi.learning.model.Mentorship;
import com.gummi.learning.model.Mentorship.Status;
import com.gummi.learning.repository.MentorCheckInRepository;
import com.gummi.learning.repository.MentorOfferRepository;
import com.gummi.learning.repository.MentorshipRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MentorServiceTest {

    private static final String GOAL = "I want to finish my first paid animation for a real client this year.";

    private final UUID expert = UUID.randomUUID();
    private final UUID member = UUID.randomUUID();

    private MentorOfferRepository offers;
    private MentorshipRepository mentorships;
    private MentorCheckInRepository checkIns;
    private ProfessionalClient professionals;
    private ProofClient proofs;
    private MentorService service;
    private MentorOffer offer;
    private final List<Mentorship> stored = new ArrayList<>();

    @BeforeEach
    void setUp() {
        offers = mock(MentorOfferRepository.class);
        mentorships = mock(MentorshipRepository.class);
        checkIns = mock(MentorCheckInRepository.class);
        professionals = mock(ProfessionalClient.class);
        proofs = mock(ProofClient.class);
        service = new MentorService(offers, mentorships, checkIns, professionals, proofs, mock(Notifier.class));

        offer = new MentorOffer(expert, CareerCategory.ANIMATION);
        offer.describe("Esther", "EXPERT", "Story, timing and getting your first clients in animation.", 1, true);
        ReflectionTestUtils.setField(offer, "id", UUID.randomUUID());
        when(offers.findById(offer.getId())).thenReturn(Optional.of(offer));
        when(offers.save(any())).thenAnswer(c -> c.getArgument(0));
        when(mentorships.save(any())).thenAnswer(c -> {
            Mentorship m = c.getArgument(0);
            if (m.getId() == null) ReflectionTestUtils.setField(m, "id", UUID.randomUUID());
            if (!stored.contains(m)) stored.add(m);
            when(mentorships.findById(m.getId())).thenReturn(Optional.of(m));
            return m;
        });
        when(mentorships.findByMenteeIdOrderByAskedAtDesc(any())).thenAnswer(c -> stored.stream()
                .filter(m -> m.getMenteeId().equals(c.getArgument(0))).toList());
        when(mentorships.findByOfferIdAndStatus(any(), any())).thenAnswer(c -> stored.stream()
                .filter(m -> m.getOfferId().equals(c.getArgument(0)) && m.getStatus() == c.getArgument(1)).toList());
        when(mentorships.findByMentorIdIn(any())).thenAnswer(c -> stored.stream()
                .filter(m -> ((Collection<?>) c.getArgument(0)).contains(m.getMentorId())).toList());
        when(professionals.careersOf(any())).thenReturn(List.of());
    }

    private MentorRequests.Ask ask(UUID who, String role) {
        return new MentorRequests.Ask(who, "Ines Uwase", role, GOAL, null);
    }

    private Actor actor(UUID id, String role) {
        return new Actor(id, "Someone", role);
    }

    @Test
    void onlyExpertsAndProfessionalsInTheFieldCanOffer() {
        var request = new MentorRequests.Offer(member, "Brian", "MEMBER", CareerCategory.ANIMATION,
                "I can help with timing and with finding your first clients.", 2, true);
        assertThrows(NotAllowedException.class, () -> service.saveOffer(request));

        when(professionals.careersOf(member)).thenReturn(List.of("ANIMATION"));
        when(offers.findByMentorIdAndCareer(member, CareerCategory.ANIMATION)).thenReturn(Optional.empty());
        assertEquals(2, service.saveOffer(request).spotsLeft());

        var partner = new MentorRequests.Offer(UUID.randomUUID(), "Fund", "PARTNER", CareerCategory.ANIMATION,
                "I can help with timing and with finding your first clients.", 2, true);
        assertThrows(NotAllowedException.class, () -> service.saveOffer(partner));
    }

    @Test
    void onlyMembersWhoArentYetProfessionalsCanAsk() {
        assertThrows(NotAllowedException.class, () -> service.ask(offer.getId(), ask(UUID.randomUUID(), "ORGANIZATION")));
        assertThrows(NotAllowedException.class, () -> service.ask(offer.getId(), ask(expert, "EXPERT")));
        when(professionals.careersOf(member)).thenReturn(List.of("ANIMATION"));
        var error = assertThrows(NotAllowedException.class, () -> service.ask(offer.getId(), ask(member, "MEMBER")));
        assertTrue(error.getMessage().contains("already a Professional"));
    }

    @Test
    void askingTwiceIsRefusedAndAClosedOfferTakesNobody() {
        service.ask(offer.getId(), ask(member, "MEMBER"));
        assertThrows(NotAllowedException.class, () -> service.ask(offer.getId(), ask(member, "MEMBER")));

        offer.describe("Esther", "EXPERT", offer.getAbout(), 1, false);
        assertThrows(NotAllowedException.class, () -> service.ask(offer.getId(), ask(UUID.randomUUID(), "MEMBER")));
    }

    @Test
    void aMentorNeverTakesMoreThanTheirSpots() {
        Mentorship first = service.ask(offer.getId(), ask(member, "MEMBER"));
        Mentorship second = service.ask(offer.getId(), ask(UUID.randomUUID(), "MEMBER"));
        service.answer(first.getId(), actor(expert, "EXPERT"), true);
        var error = assertThrows(NotAllowedException.class, () -> service.answer(second.getId(), actor(expert, "EXPERT"), true));
        assertTrue(error.getMessage().contains("spots are taken"));
        assertThrows(NotAllowedException.class, () -> service.answer(second.getId(), actor(member, "MEMBER"), true));
    }

    @Test
    void afterADeclineTheMemberWaitsBeforeAskingTheSameMentorAgain() {
        Mentorship m = service.ask(offer.getId(), ask(member, "MEMBER"));
        service.answer(m.getId(), actor(expert, "EXPERT"), false);
        assertEquals(Status.DECLINED, m.getStatus());
        var error = assertThrows(NotAllowedException.class, () -> service.ask(offer.getId(), ask(member, "MEMBER")));
        assertTrue(error.getMessage().contains("Try another mentor"));

        ReflectionTestUtils.setField(m, "endedAt", Instant.now().minus(MentorService.DECLINE_COOLDOWN).minusSeconds(60));
        assertNotNull(service.ask(offer.getId(), ask(member, "MEMBER")));
    }

    @Test
    void checkInsAreForTheTwoOfThemWhileItsGoingOn() {
        Mentorship m = service.ask(offer.getId(), ask(member, "MEMBER"));
        var note = new MentorRequests.Note(member, "Ines", "MEMBER", "We went through the storyboard and the next shot.");
        assertThrows(NotAllowedException.class, () -> service.checkIn(m.getId(), note));

        service.answer(m.getId(), actor(expert, "EXPERT"), true);
        when(checkIns.save(any())).thenAnswer(c -> c.getArgument(0));
        assertNotNull(service.checkIn(m.getId(), note));
        var stranger = new MentorRequests.Note(UUID.randomUUID(), "X", "MEMBER", "We went through the storyboard and the next shot.");
        assertThrows(NotFoundException.class, () -> service.checkIn(m.getId(), stranger));
    }

    @Test
    void theMemberSaysWhetherItHelpedEvenAfterTheMentorEndsIt() {
        Mentorship m = service.ask(offer.getId(), ask(member, "MEMBER"));
        service.answer(m.getId(), actor(expert, "EXPERT"), true);
        service.end(m.getId(), new MentorRequests.End(expert, "Esther", "EXPERT", true, "ignored", true));
        assertEquals(Status.ENDED, m.getStatus());
        assertNull(m.getHelpful(), "The mentor can't answer for the member");

        service.end(m.getId(), new MentorRequests.End(member, "Ines", "MEMBER", true, "Esther made me finish it.", true));
        assertTrue(m.getHelpful());
        assertTrue(m.isThanksPublic());
        assertThrows(NotAllowedException.class,
                () -> service.end(m.getId(), new MentorRequests.End(member, "Ines", "MEMBER", false, null, false)));

        when(offers.findByOpenTrue()).thenReturn(List.of(offer));
        var card = service.list(null);
        assertEquals(1, card.get(0).mentored());
        assertEquals(1, card.get(0).helped());
        assertEquals(1, card.get(0).spotsLeft(), "An ended mentorship frees the spot");
    }

    @Test
    void thePublicRecordUsesOnlyFirstNamesAndOnlyThanksSharedOnPurpose() {
        Mentorship shared = service.ask(offer.getId(), ask(member, "MEMBER"));
        service.answer(shared.getId(), actor(expert, "EXPERT"), true);
        service.end(shared.getId(), new MentorRequests.End(member, "Ines", "MEMBER", true, "Thank you for the push.", true));
        UUID other = UUID.randomUUID();
        offer.describe("Esther", "EXPERT", offer.getAbout(), 2, true);
        Mentorship kept = service.ask(offer.getId(), ask(other, "MEMBER"));
        service.answer(kept.getId(), actor(expert, "EXPERT"), true);
        service.end(kept.getId(), new MentorRequests.End(other, "Kalisa", "MEMBER", true, "Private thanks.", false));
        when(professionals.careersOf(member)).thenReturn(List.of("ANIMATION"));

        var view = service.offer(offer.getId());
        assertEquals(1, view.thanks().size());
        assertEquals("Ines", view.thanks().get(0).menteeName());
        assertEquals(1, view.wentOnToProfessional());
    }

    @Test
    void onlyTheTwoOfThemCanReadIt() {
        Mentorship m = service.ask(offer.getId(), ask(member, "MEMBER"));
        assertThrows(NotFoundException.class, () -> service.detail(m.getId(), UUID.randomUUID()));
        assertFalse(service.detail(m.getId(), member).mentor());
        assertTrue(service.detail(m.getId(), expert).mentor());
    }
}
